package com.example.ui.viewmodel

import com.example.data.local.SeedCatalog
import com.example.data.repository.GameRepository
import com.example.data.repository.PokemonCatalogRepository
import com.example.domain.battle.BattleAction
import com.example.domain.battle.BattleEngine
import com.example.domain.battle.TrainerBattleManager
import com.example.domain.battle.TrainerBattleMember
import com.example.domain.model.Achievement
import com.example.domain.model.AdventureBattleRequest
import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleState
import com.example.domain.model.BattleSubMenu
import com.example.domain.model.BossChallengeDecision
import com.example.domain.model.ClassicStoryCatalog
import com.example.domain.model.InventoryItem
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.StoryProgressionEngine
import com.example.domain.model.TrainerProfile
import com.example.domain.model.WorldZone
import com.example.domain.usecase.CalculateBattleRewardsUseCase
import com.example.domain.usecase.ExecuteBattleTurnUseCase
import com.example.domain.usecase.SwitchBattlePokemonUseCase
import com.example.domain.usecase.UseBattleItemUseCase
import com.example.nativefeatures.HapticEngine
import com.example.nativefeatures.SoundEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

internal class GameViewModelBattleCoordinator(
  private val repo: GameRepository,
  private val catalogRepo: PokemonCatalogRepository,
  private val haptics: HapticEngine,
  private val sound: SoundEngine,
  private val scope: CoroutineScope,
  private val party: StateFlow<List<OwnedPokemon>>,
  private val inventory: StateFlow<List<InventoryItem>>,
  private val isOnline: StateFlow<Boolean>,
  private val trainerProfile: StateFlow<TrainerProfile?>,
  private val battleState: MutableStateFlow<BattleState?>,
  private val activeModal: StateFlow<ActiveModal?>,
  private val adventureBattleCompleted: MutableSharedFlow<BattleCompletionEvent>,
  private val openModal: (ActiveModal) -> Unit,
  private val showBanner: (String) -> Unit,
  private val onAchievementUnlocked: (Achievement) -> Unit,
  private val triggerBackgroundCloudBackup: () -> Unit,
  private val triggerHealingShrine: () -> Unit,
) {
  private val battleEngine = BattleEngine()
  private val executeBattleTurnUseCase = ExecuteBattleTurnUseCase(battleEngine)
  private val switchBattlePokemonUseCase = SwitchBattlePokemonUseCase(battleEngine)
  private val useBattleItemUseCase = UseBattleItemUseCase(battleEngine)
  private val calculateBattleRewardsUseCase = CalculateBattleRewardsUseCase()
  private val claimedBattleRewardIds = mutableSetOf<String>()
  private val battleTurnMutex = Mutex()

  @Volatile
  var battleLaunchInFlight: Boolean = false
    private set

  fun triggerWildEncounter(zone: WorldZone) {
    if (battleState.value != null || battleLaunchInFlight) return
    val activeParty = party.value
    val firstAliveIdx = activeParty.indexOfFirst { !it.isFainted }
    if (firstAliveIdx < 0) {
      triggerHealingShrine()
      return
    }
    battleLaunchInFlight = true
    scope.launch {
      try {
        val species = repo.pickWildEncounterSpecies(zone, enrichOnline = isOnline.value)
        repo.markPokedexSeenAndCaught(species.id, caught = false)
        val level = Random.nextInt(zone.minLevel, zone.maxLevel + 1)
        startBattle(
          species = species,
          level = level,
          zoneName = zone.name,
          isTrainerBattle = false,
          trainerName = null,
          activeIndex = firstAliveIdx,
        )
      } finally {
        battleLaunchInFlight = false
      }
    }
  }

  fun startBossBattle(zone: WorldZone) {
    if (battleState.value != null || activeModal.value != null || battleLaunchInFlight) return
    val profile = trainerProfile.value ?: return
    when (val decision = StoryProgressionEngine.evaluateBossChallenge(profile, zone, SeedCatalog.zones)) {
      is BossChallengeDecision.LockedRegion -> {
        haptics.tap()
        showBanner(decision.message)
        return
      }
      is BossChallengeDecision.AlreadyDefeated -> {
        haptics.tap()
        showBanner(decision.message)
        return
      }
      is BossChallengeDecision.Allowed -> Unit
    }

    val activeParty = party.value
    val firstAliveIdx = activeParty.indexOfFirst { !it.isFainted }
    if (firstAliveIdx < 0) {
      triggerHealingShrine()
      return
    }
    battleLaunchInFlight = true
    scope.launch {
      try {
        val roster =
          TrainerBattleManager.buildClassicBossRoster(zone) { id ->
            val raw = repo.getSpecies(id) ?: return@buildClassicBossRoster null
            if (isOnline.value && catalogRepo.needsDetailOrCacheEnrichment(raw)) {
              catalogRepo.enrichSpeciesDetail(raw.id) ?: raw
            } else {
              catalogRepo.hydrateMovesAndAbilities(raw, allowNetwork = false)
            }
          }
        roster.forEach { member -> repo.markPokedexSeenAndCaught(member.species.id, caught = false) }
        val aceSpecies =
          roster.lastOrNull()?.species
            ?: repo.getSpecies(zone.bossSpeciesId)
            ?: SeedCatalog.initialSpecies.first { it.id == 17 }
        val badgeName = ClassicStoryCatalog.metadataFor(zone.id)?.badgeName ?: "Regional Badge"
        startBattle(
          species = aceSpecies,
          level = zone.bossLevel,
          zoneName = zone.name,
          isTrainerBattle = true,
          trainerName = zone.bossTrainerName,
          activeIndex = firstAliveIdx,
          classicBossZoneId = zone.id,
          trainerRoster = roster,
          customIntroLog = "${zone.bossTrainerName} challenges you for the $badgeName!",
        )
      } finally {
        battleLaunchInFlight = false
      }
    }
  }

  fun startAdventureBattle(request: AdventureBattleRequest) {
    if (battleState.value != null || battleLaunchInFlight) return
    val activeParty = party.value
    val firstAliveIdx = activeParty.indexOfFirst { !it.isFainted }
    if (firstAliveIdx < 0) {
      triggerHealingShrine()
      return
    }
    battleLaunchInFlight = true
    scope.launch {
      try {
        val roster =
          TrainerBattleManager.buildAdventureTrainerRoster(request) { id ->
            val raw = repo.getSpecies(id) ?: return@buildAdventureTrainerRoster null
            catalogRepo.hydrateMovesAndAbilities(raw, allowNetwork = false)
          }
        if (roster.isNotEmpty()) {
          roster.forEach { repo.markPokedexSeenAndCaught(it.species.id, caught = false) }
        } else {
          repo.markPokedexSeenAndCaught(request.species.id, caught = false)
        }
        haptics.encounter()
        sound.playEncounter()
        sound.setBattleMode(true)
        val intro =
          request.customIntroLog
            ?: when {
              request.isLegendaryEncounter ->
                "A Legendary ${request.species.displayName} descended to defend ${request.locationName}!"
              request.isDungeonBoss ->
                "${request.trainerName ?: "Dungeon Boss"} challenges you with ${roster.firstOrNull()?.species?.displayName ?: request.species.displayName}!"
              request.isTrainerBattle ->
                "${request.trainerName ?: "Trainer"} wants to battle! Sent out ${roster.firstOrNull()?.species?.displayName ?: request.species.displayName}!"
              else -> null
            }
        val baseState =
          battleEngine.startBattle(
            species = request.species,
            level = request.level,
            zoneName = request.locationName,
            isTrainerBattle = request.isTrainerBattle,
            trainerName = request.trainerName,
            party = activeParty,
            activePartyIndex = firstAliveIdx,
            trainerRoster = roster,
            weather = request.weather,
            customIntroLog = intro,
          )
        battleState.value =
          baseState.copy(
            adventureLocationId = request.locationId,
            isDungeonBoss = request.isDungeonBoss,
            isLegendaryEncounter = request.isLegendaryEncounter,
          )
      } finally {
        battleLaunchInFlight = false
      }
    }
  }

  private fun startBattle(
    species: PokemonSpecies,
    level: Int,
    zoneName: String,
    isTrainerBattle: Boolean,
    trainerName: String?,
    activeIndex: Int,
    classicBossZoneId: String? = null,
    trainerRoster: List<TrainerBattleMember> = emptyList(),
    customIntroLog: String? = null,
  ) {
    haptics.encounter()
    sound.playEncounter()
    sound.setBattleMode(true)
    battleState.value =
      battleEngine.startBattle(
        species = species,
        level = level,
        zoneName = zoneName,
        isTrainerBattle = isTrainerBattle,
        trainerName = trainerName,
        party = party.value,
        activePartyIndex = activeIndex,
        trainerRoster = trainerRoster,
        classicBossZoneId = classicBossZoneId,
        customIntroLog = customIntroLog,
      )
  }

  private suspend fun persistPartyChanges(before: List<OwnedPokemon>, after: List<OwnedPokemon>) {
    val beforeByUid = before.associateBy { it.uid }
    after.forEach { updated ->
      val prev = beforeByUid[updated.uid]
      if (prev == null ||
        prev.currentHp != updated.currentHp ||
        prev.statusCondition != updated.statusCondition ||
        prev.moves != updated.moves
      ) {
        repo.updateOwnedPokemon(updated)
      }
    }
  }

  fun setBattleSubMenu(menu: BattleSubMenu) {
    val current = battleState.value ?: return
    if (current.requiresForcedSwitch && menu != BattleSubMenu.PARTY) return
    haptics.tap()
    battleState.value = current.copy(subMenu = menu)
  }

  fun useMove(moveIndex: Int) {
    val initialBattle = battleState.value ?: return
    if (!initialBattle.isPlayerTurn || initialBattle.isAnimating || initialBattle.outcome != BattleOutcome.ONGOING) return
    if (initialBattle.requiresForcedSwitch) {
      battleState.value = initialBattle.copy(subMenu = BattleSubMenu.PARTY, battleLog = "Choose your next Pokémon!")
      return
    }

    scope.launch {
      battleTurnMutex.withLock {
        val battle = battleState.value ?: return@withLock
        if (!battle.isPlayerTurn || battle.isAnimating || battle.outcome != BattleOutcome.ONGOING) return@withLock
        if (battle.requiresForcedSwitch) return@withLock

        val currentParty = party.value
        val turn =
          executeBattleTurnUseCase(
            battle = battle,
            party = currentParty,
            playerAction = BattleAction.UseMove(moveIndex),
            requireManualFaintSwitch = true,
          )
        if (!turn.turnAccepted) {
          battleState.value = turn.updatedBattle
          return@withLock
        }

        if (turn.playerAttacked || turn.enemyAttacked) {
          haptics.hit(turn.superEffectiveHit)
          sound.playAttack(turn.superEffectiveHit)
        }
        persistPartyChanges(currentParty, turn.updatedParty)

        if (turn.updatedBattle.outcome == BattleOutcome.VICTORY) {
          val activeMon =
            turn.updatedParty.getOrNull(turn.updatedBattle.activePartyIndex)
              ?: turn.updatedParty.firstOrNull { !it.isFainted }
              ?: currentParty.getOrNull(battle.activePartyIndex)
              ?: return@withLock
          handleBattleVictory(turn.updatedBattle, activeMon)
        } else {
          battleState.value = turn.updatedBattle
        }
      }
    }
  }

  private suspend fun handleBattleVictory(resolvedBattle: BattleState, activeMon: OwnedPokemon) {
    val liveState = battleState.value
    if (liveState != null && (liveState.outcome != BattleOutcome.ONGOING || liveState.rewardsClaimed)) return
    if (resolvedBattle.rewardsClaimed) return
    val token = resolvedBattle.battleId
    if (token.isNotBlank() && !claimedBattleRewardIds.add(token)) return

    val rewards = calculateBattleRewardsUseCase(resolvedBattle)
    val expGain = rewards.expGain
    val baseCoinsGain = rewards.coinsGain

    val expOutcome = repo.grantExpDetailed(activeMon.uid, expGain)
    val afterExpMon = expOutcome.updatedPokemon
    val evolvedTo = expOutcome.evolvedTo
    val evolveAchievements = expOutcome.achievements

    val classicBossZoneId = resolvedBattle.classicBossZoneId
    val totalCoinsEarned: Int
    val winAchievements: List<Achievement>
    val progressionSummary: String

    if (classicBossZoneId != null && resolvedBattle.adventureLocationId == null) {
      val bossOutcome = repo.recordClassicBossVictory(classicBossZoneId, baseCoinsGain)
      if (bossOutcome != null && bossOutcome.wasFirstTimeClear) {
        totalCoinsEarned = baseCoinsGain + bossOutcome.bonusCoinsAwarded
        winAchievements = bossOutcome.unlockedAchievements
        val badgeText = bossOutcome.newlyAwardedBadgeName?.let { " Earned $it!" }.orEmpty()
        val unlockText =
          bossOutcome.newlyUnlockedRegionId?.let { nextId ->
            " ${SeedCatalog.zoneById(nextId).name} unlocked!"
          }.orEmpty()
        progressionSummary = "$badgeText$unlockText"
      } else {
        totalCoinsEarned = 0
        winAchievements = emptyList()
        progressionSummary = " Boss already cleared (no duplicate badge awarded)."
      }
    } else {
      totalCoinsEarned = baseCoinsGain
      winAchievements = repo.recordBattleWin(baseCoinsGain, isBoss = false)
      progressionSummary = ""
    }

    (evolveAchievements + winAchievements).forEach { onAchievementUnlocked(it) }

    val levelMsg =
      if (afterExpMon.level > activeMon.level) " ${afterExpMon.displayName} grew to Lv.${afterExpMon.level}!"
      else ""
    val learnedNote =
      if (expOutcome.autoLearnedMoves.isNotEmpty()) {
        " Learned ${expOutcome.autoLearnedMoves.joinToString { it.name }}!"
      } else ""
    val queueNote =
      if (expOutcome.newlyQueuedMoves.isNotEmpty()) {
        " Wants to learn ${expOutcome.newlyQueuedMoves.joinToString { it.name }}!"
      } else ""

    sound.playCaptureSuccess()
    battleState.value =
      resolvedBattle.copy(
        outcome = BattleOutcome.VICTORY,
        rewardsClaimed = true,
        playerLeveledUp = afterExpMon.level > activeMon.level,
        isAnimating = false,
        isPlayerTurn = false,
        earnedExp = expGain,
        earnedCoins = totalCoinsEarned,
        battleLog =
          "${resolvedBattle.battleLog} Gained $expGain EXP & $totalCoinsEarned PokéCoins!$levelMsg$learnedNote$queueNote$progressionSummary",
      )

    if (evolvedTo != null) {
      haptics.evolve()
      openModal(ActiveModal.Evolution(activeMon.displayName, evolvedTo))
    } else if (expOutcome.branchingEvolutions.isNotEmpty()) {
      openModal(
        ActiveModal.EvolutionChoice(
          pokemonUid = afterExpMon.uid,
          pokemonName = afterExpMon.displayName,
          options = expOutcome.branchingEvolutions,
          consumedItemId = null,
        )
      )
    }
    triggerBackgroundCloudBackup()
  }

  fun throwBall(ballItemId: String) {
    val initialBattle = battleState.value ?: return
    if (!initialBattle.isPlayerTurn || initialBattle.isAnimating || initialBattle.outcome != BattleOutcome.ONGOING) return
    if (initialBattle.isTrainerBattle) {
      battleState.value = initialBattle.copy(battleLog = "You can't catch another Trainer's Pokémon!")
      return
    }
    val item = inventory.value.firstOrNull { it.itemId == ballItemId } ?: return
    if (item.quantity <= 0) return

    scope.launch {
      battleTurnMutex.withLock {
        val battle = battleState.value ?: return@withLock
        if (!battle.isPlayerTurn || battle.isAnimating || battle.outcome != BattleOutcome.ONGOING) return@withLock
        val consumed = repo.consumeItem(ballItemId, 1)
        if (!consumed) return@withLock

        val ballMultiplier =
          when (ballItemId) {
            "ultra_ball" -> 2.2f
            "great_ball" -> 1.55f
            else -> 1.0f
          }

        battleState.value =
          battle.copy(
            subMenu = BattleSubMenu.MAIN,
            isPlayerTurn = false,
            isAnimating = true,
            isThrowingBall = true,
            captureBallShakes = 1,
            battleLog = "Threw a ${item.name}!",
          )

        for (shake in 1..3) {
          haptics.ballShake()
          battleState.value = battleState.value?.copy(captureBallShakes = shake)
          delay(280)
        }

        val currentParty = party.value
        val result = battleEngine.executeCatchAttempt(battle, currentParty, ballMultiplier, item.name)
        persistPartyChanges(currentParty, result.updatedParty)

        if (result.caught) {
          haptics.captureSuccess()
          sound.playCaptureSuccess()
          val (capturedMon, achievements) =
            repo.addCapturedPokemon(
              species = battle.enemySpecies,
              level = battle.enemyLevel,
              currentHp = battle.enemyCurrentHp,
              biome = battle.zoneName,
            )
          achievements.forEach { onAchievementUnlocked(it) }
          val storageNote =
            if (capturedMon.isInParty) "Added to your active Party!" else "Sent to PC Storage Box!"
          battleState.value =
            result.updatedBattle.copy(
              battleLog = "${result.updatedBattle.battleLog} $storageNote",
            )
          triggerBackgroundCloudBackup()
        } else {
          if (result.updatedBattle.playerHitTrigger > battle.playerHitTrigger) {
            haptics.hit(false)
            sound.playAttack(false)
          }
          battleState.value = result.updatedBattle
        }
      }
    }
  }

  fun usePotionInBattle(potionItemId: String) {
    val initialBattle = battleState.value ?: return
    if (!initialBattle.isPlayerTurn || initialBattle.isAnimating || initialBattle.outcome != BattleOutcome.ONGOING) return
    if (initialBattle.requiresForcedSwitch) return
    val item = inventory.value.firstOrNull { it.itemId == potionItemId } ?: return
    if (item.quantity <= 0) return

    scope.launch {
      battleTurnMutex.withLock {
        val battle = battleState.value ?: return@withLock
        if (!battle.isPlayerTurn || battle.isAnimating || battle.outcome != BattleOutcome.ONGOING) return@withLock
        if (battle.requiresForcedSwitch) return@withLock

        val currentParty = party.value
        val preview =
          useBattleItemUseCase(
            battle = battle,
            party = currentParty,
            item = item,
            requireManualFaintSwitch = true,
          )
        if (!preview.turnAccepted) {
          battleState.value = preview.updatedBattle
          return@withLock
        }
        if (!repo.consumeItem(potionItemId, 1)) return@withLock

        sound.playHeal()
        haptics.tap()
        persistPartyChanges(currentParty, preview.updatedParty)
        if (preview.enemyAttacked) {
          haptics.hit(false)
          sound.playAttack(false)
        }
        battleState.value = preview.updatedBattle
      }
    }
  }

  fun switchBattlePokemon(partyIndex: Int) {
    val initialBattle = battleState.value ?: return
    if (!initialBattle.isPlayerTurn || initialBattle.isAnimating || initialBattle.outcome != BattleOutcome.ONGOING) return
    val target = party.value.getOrNull(partyIndex) ?: return
    if (target.isFainted || (!initialBattle.requiresForcedSwitch && partyIndex == initialBattle.activePartyIndex)) return

    haptics.tap()
    scope.launch {
      battleTurnMutex.withLock {
        val battle = battleState.value ?: return@withLock
        if (!battle.isPlayerTurn || battle.isAnimating || battle.outcome != BattleOutcome.ONGOING) return@withLock
        val currentParty = party.value
        val turn = switchBattlePokemonUseCase(battle, currentParty, partyIndex)
        if (!turn.turnAccepted) {
          battleState.value = turn.updatedBattle
          return@withLock
        }
        persistPartyChanges(currentParty, turn.updatedParty)
        if (turn.enemyAttacked) {
          haptics.hit(false)
          sound.playAttack(false)
        }
        battleState.value = turn.updatedBattle
      }
    }
  }

  fun attemptRunBattle() {
    val initialBattle = battleState.value ?: return
    if (initialBattle.outcome != BattleOutcome.ONGOING) {
      closeBattle()
      return
    }
    if (!initialBattle.isPlayerTurn || initialBattle.isAnimating) return

    scope.launch {
      battleTurnMutex.withLock {
        val battle = battleState.value ?: return@withLock
        if (battle.outcome != BattleOutcome.ONGOING) {
          closeBattle()
          return@withLock
        }
        val currentParty = party.value
        val escapeRes = battleEngine.attemptEscape(battle, currentParty)
        persistPartyChanges(currentParty, escapeRes.updatedParty)
        haptics.tap()
        battleState.value = escapeRes.updatedBattle
        if (escapeRes.escaped) {
          delay(450)
          closeBattle()
        }
      }
    }
  }

  fun closeBattle() {
    val closing = battleState.value ?: return
    val wasDefeat = closing.outcome == BattleOutcome.DEFEAT
    battleState.value = null
    sound.setBattleMode(false)
    if (wasDefeat) {
      scope.launch {
        repo.healParty()
        showBanner("Restored your party safely at the Healing Shrine.")
      }
    }
    val advLocId = closing.adventureLocationId
    if (advLocId != null && closing.outcome != BattleOutcome.ONGOING) {
      adventureBattleCompleted.tryEmit(
        BattleCompletionEvent(
          outcome = closing.outcome,
          speciesId = closing.enemySpecies.id,
          isDungeonBoss = closing.isDungeonBoss,
          isLegendaryEncounter = closing.isLegendaryEncounter,
          adventureLocationId = advLocId,
        )
      )
    }
  }
}
