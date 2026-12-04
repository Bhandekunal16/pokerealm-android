package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.InventoryItemEntity
import com.example.data.local.OwnedPokemonEntity
import com.example.data.local.PokeRealmDatabase
import com.example.data.local.PokedexEntryEntity
import com.example.data.local.PokemonSpeciesEntity
import com.example.data.local.SeedCatalog
import com.example.data.local.TrainerProfileEntity
import com.example.data.remote.PokemonApiService
import com.example.domain.battle.StatusCondition
import com.example.domain.model.Achievement
import com.example.domain.model.BossVictoryOutcome
import com.example.domain.model.ClassicStoryCatalog
import com.example.domain.model.EvolutionRequirement
import com.example.domain.model.InventoryItem
import com.example.domain.model.ItemCategory
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.RegionEntryDecision
import com.example.domain.model.StarterCatalogConfig
import com.example.domain.model.StoryProgressionEngine
import com.example.domain.model.TrainerProfile
import com.example.domain.model.WorldZone
import com.example.domain.progression.EvolutionEngine
import com.example.domain.progression.EvolutionExecutionResult
import com.example.domain.progression.MoveLearningEngine
import com.example.domain.progression.StarterSelectionDecision
import com.example.domain.progression.StarterSelectionEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface StarterStartOutcome {
  data class Started(val achievement: Achievement?) : StarterStartOutcome

  data class Rejected(val message: String) : StarterStartOutcome
}

data class ExpGrantOutcome(
  val updatedPokemon: OwnedPokemon,
  val previousLevel: Int,
  val newLevel: Int,
  val evolvedTo: PokemonSpecies? = null,
  val branchingEvolutions: List<EvolutionRequirement> = emptyList(),
  val autoLearnedMoves: List<PokemonMove> = emptyList(),
  val newlyQueuedMoves: List<PokemonMove> = emptyList(),
  val achievements: List<Achievement> = emptyList(),
)

sealed interface EvolutionItemUseResult {
  data class Evolved(
    val updatedPokemon: OwnedPokemon,
    val targetSpecies: PokemonSpecies,
    val autoLearnedMoves: List<PokemonMove>,
    val newlyQueuedMoves: List<PokemonMove>,
    val achievements: List<Achievement>,
  ) : EvolutionItemUseResult

  data class NeedsBranchChoice(
    val pokemon: OwnedPokemon,
    val options: List<EvolutionRequirement>,
    val itemId: String,
  ) : EvolutionItemUseResult

  data class Rejected(val message: String) : EvolutionItemUseResult
}

sealed interface PotionHealResult {
  data class Healed(val pokemonName: String, val currentHp: Int, val maxHp: Int) : PotionHealResult

  data class AlreadyFull(val pokemonName: String) : PotionHealResult

  data object Unavailable : PotionHealResult
}

class GameRepository(
  private val db: PokeRealmDatabase,
  private val api: PokemonApiService,
  private val catalogRepository: PokemonCatalogRepository = PokemonCatalogRepository(db, api),
  private val onLocalProgressChanged: suspend () -> Unit = {},
) {
  private val speciesDao = db.speciesDao()
  private val ownedDao = db.ownedPokemonDao()
  private val inventoryDao = db.inventoryDao()
  private val trainerDao = db.trainerDao()
  private val pokedexDao = db.pokedexDao()
  private val progressionMutex = Mutex()
  private val itemEconomyMutex = Mutex()

  val allSpecies: Flow<List<PokemonSpecies>> =
    speciesDao.observeAllSpecies().map { list -> list.map { it.toDomain() } }

  val ownedPokemon: Flow<List<OwnedPokemon>> =
    ownedDao.observeAllOwned().map { list -> list.map { it.toDomain() } }

  val partyPokemon: Flow<List<OwnedPokemon>> =
    ownedDao.observeParty().map { list -> list.map { it.toDomain() } }

  val inventory: Flow<List<InventoryItem>> =
    inventoryDao.observeInventory().map { list -> list.map { it.toDomain() } }

  val trainerProfile: Flow<TrainerProfile?> =
    trainerDao.observeTrainer().map { it?.toDomain() }

  val pokedexEntries: Flow<Map<Int, PokedexEntryEntity>> =
    pokedexDao.observeEntries().map { entries -> entries.associateBy { it.speciesId } }

  suspend fun ensureSeeded() =
    withContext(Dispatchers.IO) {
      if (speciesDao.countSpecies() == 0) {
        speciesDao.upsertAllSpecies(
          SeedCatalog.initialSpecies.map { PokemonSpeciesEntity.fromDomain(it) }
        )
      }
    }

  suspend fun hasActiveSave(): Boolean =
    withContext(Dispatchers.IO) {
      trainerDao.getTrainerOnce() != null && ownedDao.getAllOwnedOnce().isNotEmpty()
    }

  data class LocalSaveSnapshot(
    val trainer: TrainerProfile,
    val ownedPokemon: List<OwnedPokemon>,
    val inventory: List<InventoryItem>,
    val pokedexEntries: List<PokedexEntryEntity>,
  )

  suspend fun getFullLocalSnapshot(): LocalSaveSnapshot? =
    withContext(Dispatchers.IO) {
      val trainer = trainerDao.getTrainerOnce()?.toDomain() ?: return@withContext null
      val owned = ownedDao.getAllOwnedOnce().map { it.toDomain() }
      if (owned.isEmpty()) return@withContext null
      val inv = inventoryDao.observeInventory().firstOrNull().orEmpty().map { it.toDomain() }
      val dex = pokedexDao.observeEntries().firstOrNull().orEmpty()
      LocalSaveSnapshot(
        trainer = trainer,
        ownedPokemon = owned,
        inventory = inv,
        pokedexEntries = dex,
      )
    }

  suspend fun restoreFromSnapshot(snapshot: LocalSaveSnapshot) =
    withContext(Dispatchers.IO) {
      ensureSeeded()
      ownedDao.clearAll()
      inventoryDao.clearAll()
      pokedexDao.clearAll()
      trainerDao.clearTrainer()

      trainerDao.upsertTrainer(TrainerProfileEntity.fromDomain(snapshot.trainer))
      ownedDao.updateAll(snapshot.ownedPokemon.map { OwnedPokemonEntity.fromDomain(it) })
      val restoredInventory = snapshot.inventory.ifEmpty { SeedCatalog.initialInventory }
      inventoryDao.upsertAll(restoredInventory.map { InventoryItemEntity.fromDomain(it) })
      snapshot.pokedexEntries.forEach { pokedexDao.upsertEntry(it) }
    }

  suspend fun clearUserProgress() =
    withContext(Dispatchers.IO) {
      ownedDao.clearAll()
      inventoryDao.clearAll()
      pokedexDao.clearAll()
      trainerDao.clearTrainer()
      db.adventureDao().clearAllAdventureData()
    }

  suspend fun getEligibleStarters(
    starterIds: List<Int> = StarterCatalogConfig.defaultStarterIds,
  ): List<PokemonSpecies> =
    withContext(Dispatchers.IO) {
      ensureSeeded()
      val fromDb = speciesDao.getSpeciesByIds(starterIds).map { it.toDomain() }.associateBy { it.id }
      val fromSeed = SeedCatalog.initialSpecies.associateBy { it.id }
      val combined = fromSeed + fromDb
      StarterCatalogConfig.filterEligibleStarters(combined, starterIds)
    }

  suspend fun pickWildEncounterSpecies(
    zone: WorldZone,
    enrichOnline: Boolean = true,
  ): PokemonSpecies =
    withContext(Dispatchers.IO) {
      ensureSeeded()
      val candidates =
        speciesDao.getWildCandidatesForZone(
          preferredTypes = zone.preferredTypes,
          maxStatTotal = zone.maxBaseStatTotal,
          excludeIds = listOf(zone.bossSpeciesId),
          limit = 100,
        )

      val picked =
        if (candidates.isNotEmpty()) {
          candidates.random().toDomain()
        } else {
          val fallbackId = zone.wildPoolIds.randomOrNull() ?: 16
          getSpecies(fallbackId) ?: SeedCatalog.initialSpecies.first { it.id == 16 }
        }

      if (enrichOnline && (!picked.isDetailSynced || catalogRepository.needsDetailOrCacheEnrichment(picked))) {
        catalogRepository.enrichSpeciesDetail(picked.id)
          ?: catalogRepository.hydrateMovesAndAbilities(picked, allowNetwork = false)
      } else {
        catalogRepository.hydrateMovesAndAbilities(picked, allowNetwork = false)
      }
    }

  suspend fun getZoneWildPreviewNames(zone: WorldZone, limit: Int = 6): List<String> =
    withContext(Dispatchers.IO) {
      val candidates =
        speciesDao.getWildCandidatesForZone(
          preferredTypes = zone.preferredTypes,
          maxStatTotal = zone.maxBaseStatTotal,
          excludeIds = listOf(zone.bossSpeciesId),
          limit = limit,
        )
      if (candidates.isNotEmpty()) {
        candidates.map { it.toDomain().displayName }
      } else {
        zone.wildPoolIds.mapNotNull { id -> getSpecies(id)?.displayName }
      }
    }

  suspend fun tryStartNewGameSafely(
    trainerName: String,
    starterSpeciesId: Int,
    explicitResetAuthorized: Boolean,
  ): StarterStartOutcome =
    withContext(Dispatchers.IO) {
      progressionMutex.withLock {
        ensureSeeded()
        val existingTrainer = trainerDao.getTrainerOnce()?.toDomain()
        val existingOwned = ownedDao.getAllOwnedOnce()
        val hasSave = existingTrainer != null && existingOwned.isNotEmpty()
        val eligible = getEligibleStartersLocked()
        when (
          val decision =
            StarterSelectionEngine.evaluateInitialSelection(
              hasActiveSave = hasSave,
              starterAlreadyChosen = existingTrainer?.starterChosen == true && hasSave,
              explicitResetAuthorized = explicitResetAuthorized,
              rawTrainerName = trainerName,
              starterSpeciesId = starterSpeciesId,
              eligibleStarters = eligible,
            )
        ) {
          is StarterSelectionDecision.BlockedAlreadyStarted ->
            StarterStartOutcome.Rejected(decision.message)
          is StarterSelectionDecision.InvalidStarter ->
            StarterStartOutcome.Rejected(decision.message)
          is StarterSelectionDecision.Allowed -> {
            val achievement = executeNewGameSeedLocked(decision.trainerName, decision.species.id)
            StarterStartOutcome.Started(achievement)
          }
        }
      }
    }

  suspend fun startNewGame(trainerName: String, starterSpeciesId: Int): Achievement? =
    withContext(Dispatchers.IO) {
      progressionMutex.withLock {
        executeNewGameSeedLocked(trainerName, starterSpeciesId)
      }
    }

  private suspend fun getEligibleStartersLocked(
    starterIds: List<Int> = StarterCatalogConfig.defaultStarterIds,
  ): List<PokemonSpecies> {
    val fromDb = speciesDao.getSpeciesByIds(starterIds).map { it.toDomain() }.associateBy { it.id }
    val fromSeed = SeedCatalog.initialSpecies.associateBy { it.id }
    val combined = fromSeed + fromDb
    return StarterCatalogConfig.filterEligibleStarters(combined, starterIds)
  }

  private suspend fun executeNewGameSeedLocked(
    trainerName: String,
    starterSpeciesId: Int,
  ): Achievement? {
    ensureSeeded()
    ownedDao.clearAll()
    inventoryDao.clearAll()
    pokedexDao.clearAll()
    trainerDao.clearTrainer()
    db.adventureDao().clearAllAdventureData()

    val resolvedStarterId =
      if (starterSpeciesId in StarterCatalogConfig.defaultStarterIds) starterSpeciesId
      else StarterCatalogConfig.defaultStarterIds.first()

    val starterSpecies =
      (speciesDao.getSpeciesById(resolvedStarterId)?.toDomain()
        ?: SeedCatalog.initialSpecies.first { it.id == resolvedStarterId })
        .let { catalogRepository.hydrateMovesAndAbilities(it, allowNetwork = false) }

    val starterOwned =
      createOwnedPokemon(starterSpecies, level = 5, inParty = true, slot = 0, biome = "Professor's Lab")
    ownedDao.insert(OwnedPokemonEntity.fromDomain(starterOwned))
    markPokedexSeenAndCaught(starterSpecies.id, caught = true)

    inventoryDao.upsertAll(SeedCatalog.initialInventory.map { InventoryItemEntity.fromDomain(it) })

    val achievements =
      SeedCatalog.initialAchievements.map {
        if (it.id == "first_partner") it.copy(unlocked = true, unlockedAt = System.currentTimeMillis())
        else it
      }
    val profile =
      TrainerProfile(
        name = trainerName.trim().ifBlank { "Ashwin" },
        coins = 500,
        badges = 0,
        stepsWalked = 0,
        battlesWon = 0,
        pokemonCaught = 1,
        currentZoneId = ClassicStoryCatalog.STARTER_REGION_ID,
        playerX = 4,
        playerY = 5,
        achievements = achievements,
        lastSavedAt = System.currentTimeMillis(),
        unlockedRegionIds = StoryProgressionEngine.initialUnlockedRegionIds(),
        completedRegionIds = emptySet(),
        defeatedBossIds = emptySet(),
        earnedBadgeIds = emptySet(),
        starterChosen = true,
      )
    trainerDao.upsertTrainer(TrainerProfileEntity.fromDomain(profile))
    onLocalProgressChanged()
    return achievements.firstOrNull { it.id == "first_partner" }
  }

  fun createOwnedPokemon(
    species: PokemonSpecies,
    level: Int,
    inParty: Boolean,
    slot: Int,
    biome: String,
  ): OwnedPokemon = PlayablePokemonMapper.toOwnedPokemon(species, level, inParty, slot, biome)

  fun calcStat(base: Int, level: Int, isHp: Boolean): Int =
    PlayablePokemonMapper.calcStat(base, level, isHp)

  suspend fun getSpecies(id: Int): PokemonSpecies? =
    withContext(Dispatchers.IO) {
      speciesDao.getSpeciesById(id)?.toDomain()
        ?: SeedCatalog.initialSpecies.firstOrNull { it.id == id }
    }

  suspend fun markPokedexSeenAndCaught(speciesId: Int, caught: Boolean) =
    withContext(Dispatchers.IO) {
      val existing = pokedexDao.getEntry(speciesId)
      val now = System.currentTimeMillis()
      pokedexDao.upsertEntry(
        PokedexEntryEntity(
          speciesId = speciesId,
          seen = true,
          caught = (existing?.caught == true) || caught,
          firstSeenAt = existing?.firstSeenAt ?: now,
          caughtAt = existing?.caughtAt ?: if (caught) now else null,
        )
      )
      onLocalProgressChanged()
    }

  suspend fun saveTrainerPosition(zoneId: String, x: Int, y: Int, addSteps: Int = 1) =
    withContext(Dispatchers.IO) {
      progressionMutex.withLock {
        val current = trainerDao.getTrainerOnce()?.toDomain() ?: return@withLock
        val entryDecision = StoryProgressionEngine.evaluateZoneEntry(current, zoneId, SeedCatalog.zones)
        val resolvedZoneId =
          when (entryDecision) {
            is RegionEntryDecision.Allowed -> entryDecision.zone.id
            is RegionEntryDecision.Locked ->
              StoryProgressionEngine.resolveSafeCurrentZoneId(current, SeedCatalog.zones)
          }
        val resolvedX = if (resolvedZoneId == zoneId) x else current.playerX
        val resolvedY = if (resolvedZoneId == zoneId) y else current.playerY
        val updated =
          current.copy(
            currentZoneId = resolvedZoneId,
            playerX = resolvedX,
            playerY = resolvedY,
            stepsWalked = current.stepsWalked + addSteps,
            lastSavedAt = System.currentTimeMillis(),
          )
        trainerDao.upsertTrainer(TrainerProfileEntity.fromDomain(updated))
        onLocalProgressChanged()
      }
    }

  suspend fun switchClassicRegion(
    targetZoneId: String,
    spawnX: Int = 4,
    spawnY: Int = 4,
    addSteps: Int = 0,
  ): RegionEntryDecision =
    withContext(Dispatchers.IO) {
      progressionMutex.withLock {
        val current = trainerDao.getTrainerOnce()?.toDomain()
          ?: return@withLock RegionEntryDecision.Allowed(SeedCatalog.zoneById(ClassicStoryCatalog.STARTER_REGION_ID))
        val decision = StoryProgressionEngine.evaluateZoneEntry(current, targetZoneId, SeedCatalog.zones)
        if (decision is RegionEntryDecision.Allowed) {
          val updated =
            current.copy(
              currentZoneId = decision.zone.id,
              playerX = spawnX,
              playerY = spawnY,
              stepsWalked = current.stepsWalked + addSteps,
              lastSavedAt = System.currentTimeMillis(),
            )
          trainerDao.upsertTrainer(TrainerProfileEntity.fromDomain(updated))
          onLocalProgressChanged()
        }
        decision
      }
    }

  suspend fun healParty(): Unit =
    withContext(Dispatchers.IO) {
      val all = ownedDao.getAllOwnedOnce().map { it.toDomain() }
      val healed =
        all.map { mon ->
          if (mon.isInParty) {
            mon.copy(
              currentHp = mon.maxHp,
              statusCondition = StatusCondition.NONE,
              friendship = (mon.friendship + 3).coerceIn(0, EvolutionEngine.MAX_FRIENDSHIP),
              moves = mon.moves.map { it.copy(currentPp = it.maxPp) },
            )
          } else mon
        }
      ownedDao.updateAll(healed.map { OwnedPokemonEntity.fromDomain(it) })
      onLocalProgressChanged()
    }

  suspend fun updateOwnedPokemon(pokemon: OwnedPokemon) =
    withContext(Dispatchers.IO) {
      ownedDao.insert(OwnedPokemonEntity.fromDomain(pokemon))
      onLocalProgressChanged()
    }

  suspend fun addCapturedPokemon(
    species: PokemonSpecies,
    level: Int,
    currentHp: Int,
    biome: String,
  ): Pair<OwnedPokemon, List<Achievement>> =
    withContext(Dispatchers.IO) {
      val party = ownedDao.getPartyOnce()
      val inParty = party.size < 6
      val slot = if (inParty) party.size else -1
      val mon =
        createOwnedPokemon(species, level, inParty, slot, biome).copy(
          currentHp = currentHp.coerceAtLeast(1)
        )
      val newUid = ownedDao.insert(OwnedPokemonEntity.fromDomain(mon))
      markPokedexSeenAndCaught(species.id, caught = true)

      val trainer = trainerDao.getTrainerOnce()?.toDomain()
      val unlockedNow = mutableListOf<Achievement>()
      if (trainer != null) {
        val totalCaught = trainer.pokemonCaught + 1
        var updatedAchievements = trainer.achievements
        unlockAchievement(updatedAchievements, "first_catch")?.also {
          unlockedNow.add(it.first)
          updatedAchievements = it.second
        }
        if (totalCaught >= 5) {
          unlockAchievement(updatedAchievements, "collector_5")?.also {
            unlockedNow.add(it.first)
            updatedAchievements = it.second
          }
        }
        trainerDao.upsertTrainer(
          TrainerProfileEntity.fromDomain(
            trainer.copy(
              pokemonCaught = totalCaught,
              coins = trainer.coins + 45,
              achievements = updatedAchievements,
              lastSavedAt = System.currentTimeMillis(),
            )
          )
        )
      }
      mon.copy(uid = newUid).also { onLocalProgressChanged() } to unlockedNow
    }

  suspend fun recordClassicBossVictory(
    zoneId: String,
    baseCoinsEarned: Int,
  ): BossVictoryOutcome? =
    withContext(Dispatchers.IO) {
      progressionMutex.withLock {
        val trainer = trainerDao.getTrainerOnce()?.toDomain() ?: return@withLock null
        val outcome =
          StoryProgressionEngine.applyBossVictory(
            profile = trainer,
            zoneId = zoneId,
            baseCoinsEarned = baseCoinsEarned,
          )
        if (outcome.wasFirstTimeClear) {
          trainerDao.upsertTrainer(TrainerProfileEntity.fromDomain(outcome.updatedProfile))
          onLocalProgressChanged()
        }
        outcome
      }
    }

  suspend fun recordBattleWin(coinsEarned: Int, isBoss: Boolean): List<Achievement> =
    withContext(Dispatchers.IO) {
      progressionMutex.withLock {
        val trainer = trainerDao.getTrainerOnce()?.toDomain() ?: return@withLock emptyList()
        val reconciled = StoryProgressionEngine.reconcile(trainer)
        val unlockedNow = mutableListOf<Achievement>()
        var achievements = reconciled.achievements
        unlockAchievement(achievements, "first_win")?.let {
          unlockedNow.add(it.first)
          achievements = it.second
        }
        if (reconciled.badges >= 1) {
          unlockAchievement(achievements, "badge_1")?.let {
            unlockedNow.add(it.first)
            achievements = it.second
          }
        }
        if (reconciled.badges >= ClassicStoryCatalog.orderedRegions.size) {
          unlockAchievement(achievements, "badge_4")?.let {
            unlockedNow.add(it.first)
            achievements = it.second
          }
        }
        trainerDao.upsertTrainer(
          TrainerProfileEntity.fromDomain(
            reconciled.copy(
              coins = reconciled.coins + coinsEarned.coerceAtLeast(0),
              battlesWon = reconciled.battlesWon + 1,
              achievements = achievements,
              lastSavedAt = System.currentTimeMillis(),
            )
          )
        )
        onLocalProgressChanged()
        unlockedNow
      }
    }

  suspend fun grantExpAndCheckEvolution(
    pokemonUid: Long,
    gainedExp: Int,
  ): Triple<OwnedPokemon, PokemonSpecies?, List<Achievement>> {
    val outcome = grantExpDetailed(pokemonUid, gainedExp)
    return Triple(outcome.updatedPokemon, outcome.evolvedTo, outcome.achievements)
  }

  suspend fun grantExpDetailed(
    pokemonUid: Long,
    gainedExp: Int,
  ): ExpGrantOutcome =
    withContext(Dispatchers.IO) {
      progressionMutex.withLock {
        val current = ownedDao.getByUid(pokemonUid)?.toDomain() ?: error("Pokemon missing")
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
            val newMaxHp = calcStat(PlayablePokemonMapper.baseHp(species), level, isHp = true)
            val hpDelta = (newMaxHp - current.maxHp).coerceAtLeast(0)
            current.copy(
              level = level,
              exp = exp,
              maxHp = newMaxHp,
              currentHp =
                if (current.isFainted) 0
                else (current.currentHp + hpDelta).coerceIn(1, newMaxHp),
              attack = calcStat(PlayablePokemonMapper.baseAttack(species), level, isHp = false),
              defense = calcStat(PlayablePokemonMapper.baseDefense(species), level, isHp = false),
              specialAttack = calcStat(PlayablePokemonMapper.baseSpecialAttack(species), level, isHp = false),
              specialDefense = calcStat(PlayablePokemonMapper.baseSpecialDefense(species), level, isHp = false),
              speed = calcStat(PlayablePokemonMapper.baseSpeed(species), level, isHp = false),
              friendship = (current.friendship + friendshipGain).coerceIn(0, EvolutionEngine.MAX_FRIENDSHIP),
            )
          } else {
            current.copy(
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
              markPokedexSeenAndCaught(nextSpecies.id, caught = true)
              unlockFirstEvolveAchievement()?.let { unlocked.add(it) }
            }
          } else if (eligibleEvolutions.size > 1) {
            branchingChoices = eligibleEvolutions
          }
        }

        ownedDao.insert(OwnedPokemonEntity.fromDomain(updated))
        onLocalProgressChanged()
        ExpGrantOutcome(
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
    markPokedexSeenAndCaught(nextSpecies.id, caught = true)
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

  suspend fun consumeItem(itemId: String, amount: Int = 1): Boolean =
    withContext(Dispatchers.IO) {
      if (amount <= 0) return@withContext false
      itemEconomyMutex.withLock {
        val consumed =
          db.withTransaction {
            val item = inventoryDao.getItem(itemId)?.toDomain() ?: return@withTransaction false
            if (item.quantity < amount) return@withTransaction false
            inventoryDao.upsert(InventoryItemEntity.fromDomain(item.copy(quantity = item.quantity - amount)))
            true
          }
        if (consumed) {
          onLocalProgressChanged()
        }
        consumed
      }
    }

  /**
   * Atomically validates current Room HP and potion inventory, consumes 1 potion, and heals the
   * Pokémon inside a single transaction so rapid taps never overwrite HP from stale StateFlow data.
   *
   * Returns:
   * - `Healed` (`displayName`) when applied
   * - `AlreadyFull` (`displayName`) when HP is already at max (no potion consumed)
   * - `Unavailable` when item/quantity/Pokémon is missing
   */
  suspend fun healPokemonWithPotion(itemId: String, pokemonUid: Long): PotionHealResult =
    withContext(Dispatchers.IO) {
      itemEconomyMutex.withLock {
        val result =
          db.withTransaction {
            val item = inventoryDao.getItem(itemId)?.toDomain() ?: return@withTransaction PotionHealResult.Unavailable
            if (item.category != ItemCategory.POTION || item.quantity <= 0) {
              return@withTransaction PotionHealResult.Unavailable
            }
            val mon = ownedDao.getByUid(pokemonUid)?.toDomain() ?: return@withTransaction PotionHealResult.Unavailable
            if (mon.currentHp >= mon.maxHp) {
              return@withTransaction PotionHealResult.AlreadyFull(mon.displayName)
            }
            inventoryDao.upsert(InventoryItemEntity.fromDomain(item.copy(quantity = item.quantity - 1)))
            val healed =
              mon.copy(
                currentHp = (mon.currentHp.toLong() + item.power.toLong()).coerceAtMost(mon.maxHp.toLong()).toInt(),
                friendship = (mon.friendship + 4).coerceIn(0, EvolutionEngine.MAX_FRIENDSHIP),
              )
            ownedDao.insert(OwnedPokemonEntity.fromDomain(healed))
            PotionHealResult.Healed(healed.displayName, healed.currentHp, healed.maxHp)
          }
        if (result is PotionHealResult.Healed) {
          onLocalProgressChanged()
        }
        result
      }
    }

  suspend fun buyItem(itemId: String, quantity: Int = 1): Boolean =
    withContext(Dispatchers.IO) {
      itemEconomyMutex.withLock {
        val count = quantity.coerceIn(1, 999)
        val purchased =
          db.withTransaction {
            val item = inventoryDao.getItem(itemId)?.toDomain() ?: return@withTransaction false
            if (item.price < 0) return@withTransaction false
            val trainer = trainerDao.getTrainerOnce()?.toDomain() ?: return@withTransaction false
            val totalCostLong = item.price.toLong() * count.toLong()
            if (totalCostLong > trainer.coins.toLong()) return@withTransaction false
            val newQty = (item.quantity.toLong() + count.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            trainerDao.upsertTrainer(
              TrainerProfileEntity.fromDomain(
                trainer.copy(
                  coins = (trainer.coins.toLong() - totalCostLong).toInt(),
                  lastSavedAt = System.currentTimeMillis(),
                )
              )
            )
            inventoryDao.upsert(InventoryItemEntity.fromDomain(item.copy(quantity = newQty)))
            true
          }
        if (purchased) {
          onLocalProgressChanged()
        }
        purchased
      }
    }

  suspend fun setPartyLead(uid: Long) =
    withContext(Dispatchers.IO) {
      val all = ownedDao.getAllOwnedOnce().map { it.toDomain() }
      val target = all.firstOrNull { it.uid == uid } ?: return@withContext
      val party = all.filter { it.isInParty }.sortedBy { it.partySlot }.toMutableList()
      if (target.isInParty) {
        party.removeAll { it.uid == uid }
        party.add(0, target)
      } else {
        if (party.size >= 6) {
          party.removeAt(party.lastIndex)
        }
        party.add(0, target.copy(isInParty = true))
      }
      val partyIds = party.map { it.uid }.toSet()
      val updated =
        all.map { mon ->
          if (mon.uid in partyIds) {
            mon.copy(isInParty = true, partySlot = party.indexOfFirst { it.uid == mon.uid })
          } else {
            mon.copy(isInParty = false, partySlot = -1)
          }
        }
      ownedDao.updateAll(updated.map { OwnedPokemonEntity.fromDomain(it) })
      onLocalProgressChanged()
    }

  suspend fun togglePartyMembership(uid: Long): String? =
    withContext(Dispatchers.IO) {
      val all = ownedDao.getAllOwnedOnce().map { it.toDomain() }
      val target = all.firstOrNull { it.uid == uid } ?: return@withContext "Pokémon not found"
      val party = all.filter { it.isInParty }.sortedBy { it.partySlot }.toMutableList()
      if (target.isInParty) {
        if (party.size <= 1) return@withContext "You must keep at least 1 Pokémon in your party!"
        party.removeAll { it.uid == uid }
      } else {
        if (party.size >= 6) return@withContext "Party is full (max 6). Swap or move one to PC first."
        party.add(target.copy(isInParty = true))
      }
      val partyIds = party.map { it.uid }.toSet()
      val updated =
        all.map { mon ->
          if (mon.uid in partyIds) {
            mon.copy(isInParty = true, partySlot = party.indexOfFirst { it.uid == mon.uid })
          } else {
            mon.copy(isInParty = false, partySlot = -1)
          }
        }
      ownedDao.updateAll(updated.map { OwnedPokemonEntity.fromDomain(it) })
      onLocalProgressChanged()
      null
    }

  /** Fetches & caches live Pokémon, move, and ability details from free-api-server.vercel.app when online. */
  suspend fun enrichSpeciesFromApi(species: PokemonSpecies): PokemonSpecies =
    catalogRepository.enrichSpeciesDetail(species.id) ?: species

  suspend fun grantAdventureReward(
    coins: Int = 0,
    itemId: String? = null,
    itemQty: Int = 1,
  ) =
    withContext(Dispatchers.IO) {
      val grantCoins = coins.coerceAtLeast(0)
      val grantItem = !itemId.isNullOrBlank() && itemQty > 0
      if (grantCoins == 0 && !grantItem) return@withContext
      itemEconomyMutex.withLock {
        db.withTransaction {
          if (grantCoins > 0) {
            val trainer = trainerDao.getTrainerOnce()?.toDomain()
            if (trainer != null) {
              val cappedCoins = (trainer.coins.toLong() + grantCoins.toLong()).coerceAtMost(100_000_000L).toInt()
              trainerDao.upsertTrainer(
                TrainerProfileEntity.fromDomain(
                  trainer.copy(
                    coins = cappedCoins,
                    lastSavedAt = System.currentTimeMillis(),
                  )
                )
              )
            }
          }
          if (grantItem && itemId != null) {
            val existing = inventoryDao.getItem(itemId)?.toDomain()
            if (existing != null) {
              val cappedQty = (existing.quantity.toLong() + itemQty.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
              inventoryDao.upsert(
                InventoryItemEntity.fromDomain(
                  existing.copy(quantity = cappedQty)
                )
              )
            } else {
              val template =
                SeedCatalog.initialInventory.firstOrNull { it.itemId == itemId }
                  ?: defaultAdventureItemTemplate(itemId)
              inventoryDao.upsert(
                InventoryItemEntity.fromDomain(template.copy(quantity = itemQty))
              )
            }
          }
        }
        onLocalProgressChanged()
      }
    }

  suspend fun unlockAdventureAchievement(
    id: String,
    title: String,
    description: String,
  ): Achievement? =
    withContext(Dispatchers.IO) {
      val trainer = trainerDao.getTrainerOnce()?.toDomain() ?: return@withContext null
      val existing = trainer.achievements.firstOrNull { it.id == id }
      if (existing != null) {
        if (existing.unlocked) return@withContext null
        val unlockedItem = existing.copy(unlocked = true, unlockedAt = System.currentTimeMillis())
        val updatedList = trainer.achievements.map { if (it.id == id) unlockedItem else it }
        trainerDao.upsertTrainer(
          TrainerProfileEntity.fromDomain(
            trainer.copy(
              achievements = updatedList,
              lastSavedAt = System.currentTimeMillis(),
            )
          )
        )
        onLocalProgressChanged()
        unlockedItem
      } else {
        val unlockedItem =
          Achievement(
            id = id,
            title = title,
            description = description,
            unlocked = true,
            unlockedAt = System.currentTimeMillis(),
          )
        trainerDao.upsertTrainer(
          TrainerProfileEntity.fromDomain(
            trainer.copy(
              achievements = trainer.achievements + unlockedItem,
              lastSavedAt = System.currentTimeMillis(),
            )
          )
        )
        onLocalProgressChanged()
        unlockedItem
      }
    }

  private fun defaultAdventureItemTemplate(itemId: String): InventoryItem =
    when (itemId) {
      "hyper_potion" ->
        InventoryItem(
          itemId = "hyper_potion",
          name = "Hyper Potion",
          category = ItemCategory.POTION,
          quantity = 0,
          description = "Restores 150 HP to one Pokémon in battle or party.",
          price = 550,
          power = 150,
        )
      "fire_stone",
      "water_stone",
      "thunder_stone",
      "linking_cord" ->
        InventoryItem(
          itemId = itemId,
          name = itemId.replace("_", " ").split(" ").joinToString(" ") { p -> p.replaceFirstChar { it.uppercase() } },
          category = ItemCategory.STONE,
          quantity = 0,
          description = "Evolution item found on expeditions.",
          price = 800,
          power = 1,
        )
      else ->
        InventoryItem(
          itemId = itemId,
          name = itemId.replace("_", " ").split(" ").joinToString(" ") { p -> p.replaceFirstChar { it.uppercase() } },
          category = ItemCategory.POTION,
          quantity = 0,
          description = "Adventure expedition supply item.",
          price = 250,
          power = 60,
        )
    }

  private fun unlockAchievement(
    list: List<Achievement>,
    id: String,
  ): Pair<Achievement, List<Achievement>>? {
    val target = list.firstOrNull { it.id == id } ?: return null
    if (target.unlocked) return null
    val unlockedItem = target.copy(unlocked = true, unlockedAt = System.currentTimeMillis())
    val updatedList = list.map { if (it.id == id) unlockedItem else it }
    return unlockedItem to updatedList
  }
}
