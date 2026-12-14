package com.example.ui.viewmodel

import com.example.data.repository.EvolutionItemUseResult
import com.example.data.repository.GameRepository
import com.example.data.repository.PotionHealResult
import com.example.domain.model.Achievement
import com.example.domain.model.BattleState
import com.example.domain.model.InventoryItem
import com.example.domain.model.ItemCategory
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokemonSpecies
import com.example.domain.progression.EvolutionEngine
import com.example.domain.usecase.TransferPokemonResult
import com.example.domain.usecase.TransferPokemonUseCase
import com.example.domain.usecase.TransferValidationResult
import com.example.domain.usecase.validatePokemonTransfer
import com.example.nativefeatures.HapticEngine
import com.example.nativefeatures.SoundEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class GameViewModelInventoryCoordinator(
  private val repo: GameRepository,
  private val haptics: HapticEngine,
  private val sound: SoundEngine,
  private val scope: CoroutineScope,
  private val allOwned: StateFlow<List<OwnedPokemon>>,
  private val speciesCatalog: StateFlow<List<PokemonSpecies>>,
  private val inventory: StateFlow<List<InventoryItem>>,
  private val battleState: StateFlow<BattleState?>,
  private val activeModal: MutableStateFlow<ActiveModal?>,
  private val transferUiState: MutableStateFlow<PokemonTransferUiState?>,
  private val openModal: (ActiveModal) -> Unit,
  private val showBanner: (String) -> Unit,
  private val onAchievementUnlocked: (Achievement) -> Unit,
  private val triggerBackgroundCloudBackup: () -> Unit,
) {
  private val transferMutex = Mutex()
  private val itemActionMutex = Mutex()
  private val transferPokemonUseCase by lazy { TransferPokemonUseCase(gateway = repo) }

  fun confirmEvolutionChoice(pokemonUid: Long, targetSpeciesId: Int, consumedItemId: String?) {
    haptics.tap()
    scope.launch {
      itemActionMutex.withLock {
        val beforeName = allOwned.value.firstOrNull { it.uid == pokemonUid }?.displayName ?: "Pokémon"
        when (val res = repo.evolvePokemonWithTarget(pokemonUid, targetSpeciesId, consumedItemId)) {
          is EvolutionItemUseResult.Evolved -> {
            res.achievements.forEach { onAchievementUnlocked(it) }
            haptics.evolve()
            sound.playCaptureSuccess()
            activeModal.value = ActiveModal.Evolution(beforeName, res.targetSpecies)
            triggerBackgroundCloudBackup()
          }
          is EvolutionItemUseResult.Rejected -> {
            activeModal.value = null
            showBanner(res.message)
          }
          is EvolutionItemUseResult.NeedsBranchChoice -> Unit
        }
      }
    }
  }

  fun triggerManualEvolution(pokemonUid: Long) {
    val mon = allOwned.value.firstOrNull { it.uid == pokemonUid } ?: return
    val species = speciesCatalog.value.firstOrNull { it.id == mon.speciesId } ?: return
    val eligible = EvolutionEngine.eligibleLevelOrFriendshipEvolutions(mon, species)
    when {
      eligible.isEmpty() -> showBanner("${mon.displayName} is not ready to evolve yet.")
      eligible.size == 1 -> confirmEvolutionChoice(mon.uid, eligible.first().targetSpeciesId, consumedItemId = null)
      else -> {
        openModal(
          ActiveModal.EvolutionChoice(
            pokemonUid = mon.uid,
            pokemonName = mon.displayName,
            options = eligible,
            consumedItemId = null,
          )
        )
      }
    }
  }

  fun requestTransferPokemon(uid: Long) {
    haptics.tap()
    val owned = allOwned.value
    val target = owned.firstOrNull { it.uid == uid }
    val validation =
      validatePokemonTransfer(
        target = target,
        allOwned = owned,
        recipientUid = null,
        isInActiveBattle = battleState.value != null,
      )
    if (validation is TransferValidationResult.Blocked) {
      showBanner(validation.reason)
      return
    }
    val safeTarget = target ?: return
    val duplicates = transferPokemonUseCase.previewDuplicates(safeTarget, owned)
    val xpReward = transferPokemonUseCase.previewXpReward(safeTarget)
    transferUiState.value =
      PokemonTransferUiState.Confirm(
        target = safeTarget,
        duplicates = duplicates,
        selectedRecipientUid = if (duplicates.size == 1) duplicates.first().uid else duplicates.firstOrNull()?.uid,
        xpReward = xpReward,
      )
  }

  fun selectTransferRecipient(recipientUid: Long) {
    val current = transferUiState.value as? PokemonTransferUiState.Confirm ?: return
    if (current.isSubmitting) return
    if (current.duplicates.none { it.uid == recipientUid }) return
    haptics.tap()
    transferUiState.value = current.copy(selectedRecipientUid = recipientUid)
  }

  fun confirmTransferPokemon() {
    val snapshot = transferUiState.value as? PokemonTransferUiState.Confirm ?: return
    if (snapshot.isSubmitting) return
    if (snapshot.duplicates.isNotEmpty() && snapshot.selectedRecipientUid == null) {
      showBanner("Select which matching Pokémon should receive the bonus XP.")
      return
    }
    transferUiState.value = snapshot.copy(isSubmitting = true)
    scope.launch {
      transferMutex.withLock {
        val result =
          transferPokemonUseCase(
            targetUid = snapshot.target.uid,
            transferredLevel = snapshot.target.level,
            recipientUid = if (snapshot.duplicates.isNotEmpty()) snapshot.selectedRecipientUid else null,
            isInActiveBattle = battleState.value != null,
          )
        when (result) {
          is TransferPokemonResult.Success -> {
            result.achievements.forEach { onAchievementUnlocked(it) }
            if (result.levelsGained > 0) {
              sound.playCaptureSuccess()
              haptics.captureSuccess()
            } else {
              haptics.tap()
            }
            transferUiState.value = PokemonTransferUiState.Success(result)
            triggerBackgroundCloudBackup()
          }
          is TransferPokemonResult.Rejected -> {
            transferUiState.value = null
            showBanner(result.reason)
          }
        }
      }
    }
  }

  fun dismissTransferModal() {
    val current = transferUiState.value
    if (current is PokemonTransferUiState.Confirm && current.isSubmitting) return
    transferUiState.value = null
    if (current is PokemonTransferUiState.Success) {
      val res = current.result
      val recipientName = res.recipientBefore?.displayName ?: return
      when {
        res.evolvedTo != null -> {
          haptics.evolve()
          openModal(ActiveModal.Evolution(recipientName, res.evolvedTo))
        }
        res.branchingEvolutions.isNotEmpty() && res.recipientAfter != null -> {
          openModal(
            ActiveModal.EvolutionChoice(
              pokemonUid = res.recipientAfter.uid,
              pokemonName = res.recipientAfter.displayName,
              options = res.branchingEvolutions,
              consumedItemId = null,
            ),
          )
        }
      }
    }
  }

  fun useItemOnPokemon(itemId: String, pokemonUid: Long) {
    scope.launch {
      itemActionMutex.withLock {
        val item = inventory.value.firstOrNull { it.itemId == itemId } ?: return@withLock
        val mon = allOwned.value.firstOrNull { it.uid == pokemonUid } ?: return@withLock
        if (item.quantity <= 0) return@withLock

        when (item.category) {
          ItemCategory.POTION -> {
            when (val heal = repo.healPokemonWithPotion(itemId, pokemonUid)) {
              is PotionHealResult.Healed -> {
                sound.playHeal()
                haptics.tap()
                showBanner("Healed ${heal.pokemonName}!")
              }
              is PotionHealResult.AlreadyFull -> showBanner("${heal.pokemonName} already has full HP.")
              PotionHealResult.Unavailable -> Unit
            }
          }
          ItemCategory.STONE -> handleStoneOrCandyUse(itemId, mon)
          ItemCategory.BALL -> showBanner("Poké Balls can only be thrown during wild Pokémon battles!")
        }
      }
    }
  }

  private suspend fun handleStoneOrCandyUse(itemId: String, mon: OwnedPokemon) {
    if (itemId == "rare_candy") {
      if (repo.consumeItem(itemId, 1)) {
        val neededExp = (mon.expForNextLevel - mon.exp).coerceAtLeast(10)
        val expOutcome = repo.grantExpDetailed(mon.uid, neededExp)
        expOutcome.achievements.forEach { onAchievementUnlocked(it) }
        sound.playCaptureSuccess()
        haptics.captureSuccess()
        val learnedSuffix =
          if (expOutcome.autoLearnedMoves.isNotEmpty()) {
            " Learned ${expOutcome.autoLearnedMoves.joinToString { it.name }}!"
          } else ""
        when {
          expOutcome.evolvedTo != null -> {
            haptics.evolve()
            openModal(ActiveModal.Evolution(mon.displayName, expOutcome.evolvedTo))
          }
          expOutcome.branchingEvolutions.isNotEmpty() -> {
            openModal(
              ActiveModal.EvolutionChoice(
                pokemonUid = expOutcome.updatedPokemon.uid,
                pokemonName = expOutcome.updatedPokemon.displayName,
                options = expOutcome.branchingEvolutions,
                consumedItemId = null,
              )
            )
          }
          else -> {
            showBanner("${expOutcome.updatedPokemon.displayName} leveled up to Lv.${expOutcome.updatedPokemon.level}!$learnedSuffix")
          }
        }
        triggerBackgroundCloudBackup()
      }
    } else {
      when (val evoResult = repo.useEvolutionItemOnPokemon(itemId, mon.uid)) {
        is EvolutionItemUseResult.Evolved -> {
          evoResult.achievements.forEach { onAchievementUnlocked(it) }
          haptics.evolve()
          sound.playCaptureSuccess()
          openModal(ActiveModal.Evolution(mon.displayName, evoResult.targetSpecies))
          triggerBackgroundCloudBackup()
        }
        is EvolutionItemUseResult.NeedsBranchChoice -> {
          openModal(
            ActiveModal.EvolutionChoice(
              pokemonUid = mon.uid,
              pokemonName = mon.displayName,
              options = evoResult.options,
              consumedItemId = itemId,
            )
          )
        }
        is EvolutionItemUseResult.Rejected -> showBanner(evoResult.message)
      }
    }
  }

  fun buyItem(itemId: String, quantity: Int = 1) {
    val count = quantity.coerceAtLeast(1)
    scope.launch {
      if (repo.buyItem(itemId, count)) {
        haptics.tap()
        sound.playHeal()
        triggerBackgroundCloudBackup()
        showBanner(if (count > 1) "Purchased ${count}x item!" else "Purchased item!")
      } else {
        showBanner("Not enough PokéCoins!")
      }
    }
  }
}
