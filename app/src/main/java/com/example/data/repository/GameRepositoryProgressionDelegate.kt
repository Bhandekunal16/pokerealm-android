package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.InventoryItemEntity
import com.example.data.local.OwnedPokemonEntity
import com.example.data.local.PokeRealmDatabase
import com.example.data.local.TrainerProfileEntity
import com.example.domain.model.Achievement
import com.example.domain.model.EvolutionRequirement
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies
import com.example.domain.progression.EvolutionEngine
import com.example.domain.progression.MoveLearningEngine
import com.example.domain.usecase.FindDuplicateSpeciesUseCase
import com.example.domain.usecase.TransferPokemonResult
import com.example.domain.usecase.TransferValidationResult
import com.example.domain.usecase.validatePokemonTransfer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class GameRepositoryProgressionDelegate(
  private val db: PokeRealmDatabase,
  private val catalogRepository: PokemonCatalogRepository,
  private val progressionMutex: Mutex,
  private val getSpecies: suspend (Int) -> PokemonSpecies?,
  private val markPokedexSeenAndCaught: suspend (Int, Boolean) -> Unit,
  private val onLocalProgressChanged: suspend () -> Unit,
  private val unlockAchievement: (List<Achievement>, String) -> Pair<Achievement, List<Achievement>>?,
) {
  private val ownedDao = db.ownedPokemonDao()
  private val inventoryDao = db.inventoryDao()
  private val trainerDao = db.trainerDao()

  suspend fun grantExpDetailed(
    pokemonUid: Long,
    gainedExp: Int,
  ): ExpGrantOutcome =
    withContext(Dispatchers.IO) {
      progressionMutex.withLock {
        val outcome =
          db.withTransaction {
            val current = ownedDao.getByUid(pokemonUid)?.toDomain() ?: error("Pokemon missing")
            applyExpProgressionInTransaction(current, gainedExp)
          }
        onLocalProgressChanged()
        outcome
      }
    }

  suspend fun transferPokemonAtomically(
    targetUid: Long,
    recipientUid: Long?,
    xpRewardIfDuplicate: Int,
    isInActiveBattle: Boolean,
  ): TransferPokemonResult =
    withContext(Dispatchers.IO) {
      progressionMutex.withLock {
        val txResult =
          db.withTransaction {
            val allOwned = ownedDao.getAllOwnedOnce().map { it.toDomain() }
            val target = allOwned.firstOrNull { it.uid == targetUid }
            val validation =
              validatePokemonTransfer(
                target = target,
                allOwned = allOwned,
                recipientUid = recipientUid,
                isInActiveBattle = isInActiveBattle,
              )
            if (validation is TransferValidationResult.Blocked) {
              return@withTransaction TransferPokemonResult.Rejected(validation.reason)
            }
            val safeTarget =
              target
                ?: return@withTransaction TransferPokemonResult.Rejected(
                  "This Pokémon could not be found.",
                )
            val duplicates = FindDuplicateSpeciesUseCase().invoke(safeTarget, allOwned)

            val chosenRecipient: OwnedPokemon? =
              when {
                recipientUid != null -> duplicates.firstOrNull { it.uid == recipientUid }
                  ?: return@withTransaction TransferPokemonResult.Rejected(
                    "The selected recipient Pokémon could not be found.",
                  )
                duplicates.size == 1 -> duplicates.first()
                duplicates.size > 1 ->
                  return@withTransaction TransferPokemonResult.Rejected(
                    "Please select which matching ${safeTarget.displayName} should receive the bonus XP.",
                  )
                else -> null
              }

            val deletedRows = ownedDao.deleteByUid(safeTarget.uid)
            if (deletedRows != 1) {
              return@withTransaction TransferPokemonResult.Rejected(
                "This Pokémon has already been transferred.",
              )
            }

            var recipientForXp = chosenRecipient
            if (safeTarget.isInParty) {
              val remainingParty =
                allOwned
                  .filter { it.isInParty && it.uid != safeTarget.uid }
                  .sortedBy { it.partySlot }
                  .mapIndexed { idx, mon -> mon.copy(partySlot = idx) }
              if (remainingParty.isNotEmpty()) {
                ownedDao.updateAll(remainingParty.map { OwnedPokemonEntity.fromDomain(it) })
              }
              recipientForXp?.let { currentRecipient ->
                recipientForXp =
                  remainingParty.firstOrNull { it.uid == currentRecipient.uid } ?: currentRecipient
              }
            }

            val awardedXp = if (recipientForXp != null) xpRewardIfDuplicate.coerceAtLeast(0) else 0
            val expOutcome =
              if (recipientForXp != null && awardedXp > 0) {
                applyExpProgressionInTransaction(recipientForXp, awardedXp)
              } else {
                null
              }

            TransferPokemonResult.Success(
              transferredUid = safeTarget.uid,
              transferredName = safeTarget.displayName,
              transferredSpeciesName = safeTarget.speciesName,
              transferredLevel = safeTarget.level,
              transferredArtworkUrl = safeTarget.artworkUrl,
              transferredPrimaryType = safeTarget.primaryType,
              recipientBefore = recipientForXp,
              recipientAfter = expOutcome?.updatedPokemon,
              xpAwarded = awardedXp,
              evolvedTo = expOutcome?.evolvedTo,
              branchingEvolutions = expOutcome?.branchingEvolutions.orEmpty(),
              autoLearnedMoves = expOutcome?.autoLearnedMoves.orEmpty(),
              newlyQueuedMoves = expOutcome?.newlyQueuedMoves.orEmpty(),
              achievements = expOutcome?.achievements.orEmpty(),
            )
          }

        if (txResult is TransferPokemonResult.Success) {
          onLocalProgressChanged()
        }
        txResult
      }
    }

  private suspend fun applyExpProgressionInTransaction(
    current: OwnedPokemon,
    gainedExp: Int,
  ): ExpGrantOutcome {
    val species =
      getSpecies(current.speciesId)?.let {
        catalogRepository.hydrateMovesAndAbilities(it, allowNetwork = false)
      }
    var level = current.level
    var exp = current.exp + gainedExp.coerceAtLeast(0)
    var leveledUp = false
    while (exp >= level * level * 14 && level < 100) {
      exp -= level * level * 14
      level++
      leveledUp = true
    }

    val friendshipGain = if (leveledUp) 6 else 2
    var updated =
      if (leveledUp && species != null) {
        val newMaxHp = PlayablePokemonMapper.calcStat(PlayablePokemonMapper.baseHp(species), level, isHp = true)
        val hpDelta = (newMaxHp - current.maxHp).coerceAtLeast(0)
        current.copy(
          level = level,
          exp = exp,
          maxHp = newMaxHp,
          currentHp =
            if (current.isFainted) 0
            else (current.currentHp + hpDelta).coerceIn(1, newMaxHp),
          attack = PlayablePokemonMapper.calcStat(PlayablePokemonMapper.baseAttack(species), level, isHp = false),
          defense = PlayablePokemonMapper.calcStat(PlayablePokemonMapper.baseDefense(species), level, isHp = false),
          specialAttack = PlayablePokemonMapper.calcStat(PlayablePokemonMapper.baseSpecialAttack(species), level, isHp = false),
          specialDefense = PlayablePokemonMapper.calcStat(PlayablePokemonMapper.baseSpecialDefense(species), level, isHp = false),
          speed = PlayablePokemonMapper.calcStat(PlayablePokemonMapper.baseSpeed(species), level, isHp = false),
          friendship = (current.friendship + friendshipGain).coerceIn(0, EvolutionEngine.MAX_FRIENDSHIP),
        )
      } else {
        current.copy(
          level = level,
          exp = exp,
          friendship = (current.friendship + friendshipGain).coerceIn(0, EvolutionEngine.MAX_FRIENDSHIP),
        )
      }

    val autoLearned = mutableListOf<PokemonMove>()
    val newlyQueued = mutableListOf<PokemonMove>()
    if (leveledUp && species != null) {
      val moveRes =
        MoveLearningEngine.processLevelProgression(
          pokemon = updated,
          species = species,
          previousLevel = current.level,
          newLevel = level,
        )
      updated = moveRes.updatedPokemon
      autoLearned.addAll(moveRes.autoLearnedMoves)
      newlyQueued.addAll(moveRes.newlyQueuedMoves)
    }

    var evolvedTo: PokemonSpecies? = null
    var branchingChoices: List<EvolutionRequirement> = emptyList()
    val unlocked = mutableListOf<Achievement>()

    if (species != null) {
      val eligibleEvolutions = EvolutionEngine.eligibleLevelOrFriendshipEvolutions(updated, species)
      if (eligibleEvolutions.size == 1) {
        val targetId = eligibleEvolutions.first().targetSpeciesId
        val nextSpecies =
          getSpecies(targetId)?.let {
            catalogRepository.hydrateMovesAndAbilities(it, allowNetwork = false)
          }
        if (nextSpecies != null) {
          val evoResult = EvolutionEngine.applyEvolution(updated, nextSpecies)
          updated = evoResult.evolvedPokemon
          evolvedTo = nextSpecies
          autoLearned.addAll(evoResult.autoLearnedMoves)
          newlyQueued.addAll(evoResult.newlyQueuedMoves)
          markPokedexSeenAndCaught(nextSpecies.id, true)
          unlockFirstEvolveAchievement()?.let { unlocked.add(it) }
        }
      } else if (eligibleEvolutions.size > 1) {
        branchingChoices = eligibleEvolutions
      }
    }

    ownedDao.insert(OwnedPokemonEntity.fromDomain(updated))
    return ExpGrantOutcome(
      updatedPokemon = updated,
      previousLevel = current.level,
      newLevel = updated.level,
      evolvedTo = evolvedTo,
      branchingEvolutions = branchingChoices,
      autoLearnedMoves = autoLearned,
      newlyQueuedMoves = newlyQueued,
      achievements = unlocked,
    )
  }

  suspend fun useEvolutionItemOnPokemon(
    itemId: String,
    pokemonUid: Long,
  ): EvolutionItemUseResult =
    withContext(Dispatchers.IO) {
      progressionMutex.withLock {
        val item = inventoryDao.getItem(itemId)?.toDomain()
        if (item == null || item.quantity <= 0) {
          return@withLock EvolutionItemUseResult.Rejected("You don't have any ${item?.name ?: itemId} left.")
        }
        val pokemon =
          ownedDao.getByUid(pokemonUid)?.toDomain()
            ?: return@withLock EvolutionItemUseResult.Rejected("Pokémon not found.")
        val species =
          getSpecies(pokemon.speciesId)?.let {
            catalogRepository.hydrateMovesAndAbilities(it, allowNetwork = false)
          } ?: return@withLock EvolutionItemUseResult.Rejected("Species metadata unavailable.")

        val matching = EvolutionEngine.eligibleItemEvolutions(pokemon, species, itemId)
        if (matching.isEmpty()) {
          return@withLock EvolutionItemUseResult.Rejected(
            "${item.name} has no effect on ${pokemon.displayName}."
          )
        }
        if (matching.size > 1) {
          return@withLock EvolutionItemUseResult.NeedsBranchChoice(
            pokemon = pokemon,
            options = matching,
            itemId = itemId,
          )
        }
        executeEvolutionLocked(
          pokemon = pokemon,
          currentSpecies = species,
          targetSpeciesId = matching.first().targetSpeciesId,
          consumedItemId = itemId,
        )
      }
    }

  suspend fun evolvePokemonWithTarget(
    pokemonUid: Long,
    targetSpeciesId: Int,
    consumedItemId: String? = null,
  ): EvolutionItemUseResult =
    withContext(Dispatchers.IO) {
      progressionMutex.withLock {
        val pokemon =
          ownedDao.getByUid(pokemonUid)?.toDomain()
            ?: return@withLock EvolutionItemUseResult.Rejected("Pokémon not found.")
        val species =
          getSpecies(pokemon.speciesId)?.let {
            catalogRepository.hydrateMovesAndAbilities(it, allowNetwork = false)
          } ?: return@withLock EvolutionItemUseResult.Rejected("Species metadata unavailable.")
        executeEvolutionLocked(
          pokemon = pokemon,
          currentSpecies = species,
          targetSpeciesId = targetSpeciesId,
          consumedItemId = consumedItemId,
        )
      }
    }

  private suspend fun executeEvolutionLocked(
    pokemon: OwnedPokemon,
    currentSpecies: PokemonSpecies,
    targetSpeciesId: Int,
    consumedItemId: String?,
  ): EvolutionItemUseResult {
    val allowedTargets =
      if (consumedItemId != null) {
        EvolutionEngine.eligibleItemEvolutions(pokemon, currentSpecies, consumedItemId)
      } else {
        EvolutionEngine.eligibleLevelOrFriendshipEvolutions(pokemon, currentSpecies)
      }
    if (allowedTargets.none { it.targetSpeciesId == targetSpeciesId }) {
      return EvolutionItemUseResult.Rejected(
        "${pokemon.displayName} does not meet the evolution requirements."
      )
    }

    if (consumedItemId != null) {
      val item = inventoryDao.getItem(consumedItemId)?.toDomain()
      if (item == null || item.quantity <= 0) {
        return EvolutionItemUseResult.Rejected("Required item is no longer in your bag.")
      }
      inventoryDao.upsert(InventoryItemEntity.fromDomain(item.copy(quantity = item.quantity - 1)))
    }

    val nextSpecies =
      getSpecies(targetSpeciesId)?.let {
        catalogRepository.hydrateMovesAndAbilities(it, allowNetwork = false)
      } ?: return EvolutionItemUseResult.Rejected("Evolved species #$targetSpeciesId unavailable.")

    val evoResult = EvolutionEngine.applyEvolution(pokemon, nextSpecies)
    ownedDao.insert(OwnedPokemonEntity.fromDomain(evoResult.evolvedPokemon))
    markPokedexSeenAndCaught(nextSpecies.id, true)
    val unlocked = listOfNotNull(unlockFirstEvolveAchievement())
    onLocalProgressChanged()

    return EvolutionItemUseResult.Evolved(
      updatedPokemon = evoResult.evolvedPokemon,
      targetSpecies = nextSpecies,
      autoLearnedMoves = evoResult.autoLearnedMoves,
      newlyQueuedMoves = evoResult.newlyQueuedMoves,
      achievements = unlocked,
    )
  }

  suspend fun learnOrReplaceMove(
    pokemonUid: Long,
    slotIndex: Int,
    newMove: PokemonMove,
  ): OwnedPokemon? =
    withContext(Dispatchers.IO) {
      progressionMutex.withLock {
        val current = ownedDao.getByUid(pokemonUid)?.toDomain() ?: return@withLock null
        val updated = MoveLearningEngine.replaceMove(current, slotIndex, newMove) ?: return@withLock null
        ownedDao.insert(OwnedPokemonEntity.fromDomain(updated))
        onLocalProgressChanged()
        updated
      }
    }

  suspend fun declinePendingMove(
    pokemonUid: Long,
    moveName: String,
  ): OwnedPokemon? =
    withContext(Dispatchers.IO) {
      progressionMutex.withLock {
        val current = ownedDao.getByUid(pokemonUid)?.toDomain() ?: return@withLock null
        val updated = MoveLearningEngine.declinePendingMove(current, moveName)
        ownedDao.insert(OwnedPokemonEntity.fromDomain(updated))
        onLocalProgressChanged()
        updated
      }
    }

  private suspend fun unlockFirstEvolveAchievement(): Achievement? {
    val trainer = trainerDao.getTrainerOnce()?.toDomain() ?: return null
    val unlocked = unlockAchievement(trainer.achievements, "first_evolve") ?: return null
    trainerDao.upsertTrainer(
      TrainerProfileEntity.fromDomain(
        trainer.copy(achievements = unlocked.second, lastSavedAt = System.currentTimeMillis())
      )
    )
    return unlocked.first
  }
}
