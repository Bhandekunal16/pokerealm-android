package com.example.data.repository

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
import com.example.domain.model.InventoryItem
import com.example.domain.model.ItemCategory
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokedexEntry
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.RegionEntryDecision
import com.example.domain.model.StarterCatalogConfig
import com.example.domain.model.StoryProgressionEngine
import com.example.domain.model.TrainerProfile
import com.example.domain.model.WorldZone
import com.example.domain.progression.EvolutionEngine
import com.example.domain.progression.StarterSelectionDecision
import com.example.domain.progression.StarterSelectionEngine
import com.example.domain.repository.AdventureRewardGateway
import com.example.domain.usecase.PokemonTransferGateway
import com.example.domain.usecase.TransferPokemonResult
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class GameRepository(
  private val db: PokeRealmDatabase,
  private val api: PokemonApiService,
  private val catalogRepository: PokemonCatalogRepository = PokemonCatalogRepository(db, api),
  private val onLocalProgressChanged: suspend () -> Unit = {},
) : PokemonTransferGateway, AdventureRewardGateway {
  private val speciesDao = db.speciesDao()
  private val ownedDao = db.ownedPokemonDao()
  private val inventoryDao = db.inventoryDao()
  private val trainerDao = db.trainerDao()
  private val pokedexDao = db.pokedexDao()
  private val progressionMutex = Mutex()
  private val itemEconomyMutex = Mutex()

  private val progressionDelegate =
    GameRepositoryProgressionDelegate(
      db = db,
      catalogRepository = catalogRepository,
      progressionMutex = progressionMutex,
      getSpecies = ::getSpecies,
      markPokedexSeenAndCaught = ::markPokedexSeenAndCaught,
      onLocalProgressChanged = onLocalProgressChanged,
      unlockAchievement = ::unlockAchievement,
    )

  private val economyDelegate =
    GameRepositoryEconomyDelegate(
      db = db,
      itemEconomyMutex = itemEconomyMutex,
      onLocalProgressChanged = onLocalProgressChanged,
    )

  val allSpecies: Flow<List<PokemonSpecies>> =
    speciesDao.observeAllSpecies().map { list -> list.map { it.toDomain() } }

  @OptIn(ExperimentalCoroutinesApi::class)
  fun observeRelevantSpecies(ownedSpeciesIds: Flow<Set<Int>>): Flow<List<PokemonSpecies>> {
    val baselineIds =
      (StarterCatalogConfig.defaultStarterIds + SeedCatalog.initialSpecies.map { it.id }).toSet()
    return ownedSpeciesIds
      .map { ownedIds -> (baselineIds + ownedIds).sorted() }
      .distinctUntilChanged()
      .flatMapLatest { ids ->
        if (ids.size <= 900) {
          speciesDao.observeSpeciesByIds(ids).distinctUntilChanged().map { list ->
            list.map { it.toDomain() }
          }
        } else {
          speciesDao.observeAllSpecies().map { list -> list.map { it.toDomain() } }
        }
      }
  }

  val ownedPokemon: Flow<List<OwnedPokemon>> =
    ownedDao.observeAllOwned().map { list -> list.map { it.toDomain() } }

  val partyPokemon: Flow<List<OwnedPokemon>> =
    ownedDao.observeParty().map { list -> list.map { it.toDomain() } }

  val inventory: Flow<List<InventoryItem>> =
    inventoryDao.observeInventory().map { list -> list.map { it.toDomain() } }

  val trainerProfile: Flow<TrainerProfile?> =
    trainerDao.observeTrainer().map { it?.toDomain() }

  val pokedexEntries: Flow<Map<Int, PokedexEntry>> =
    pokedexDao.observeEntries().map { entries ->
      entries.map { it.toDomain() }.associateBy { it.speciesId }
    }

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
    val pokedexEntries: List<PokedexEntry>,
  )

  suspend fun getFullLocalSnapshot(): LocalSaveSnapshot? =
    withContext(Dispatchers.IO) {
      val trainer = trainerDao.getTrainerOnce()?.toDomain() ?: return@withContext null
      val owned = ownedDao.getAllOwnedOnce().map { it.toDomain() }
      if (owned.isEmpty()) return@withContext null
      val inv = inventoryDao.observeInventory().firstOrNull().orEmpty().map { it.toDomain() }
      val dex = pokedexDao.observeEntries().firstOrNull().orEmpty().map { it.toDomain() }
      LocalSaveSnapshot(
        trainer = trainer,
        ownedPokemon = owned,
        inventory = inv,
        pokedexEntries = dex,
      )
    }

  internal fun validateAndSanitizeSnapshot(snapshot: LocalSaveSnapshot): LocalSaveSnapshot {
    val fallbackMove =
      PokemonMove(
        name = "Tackle",
        type = "normal",
        power = 40,
        accuracy = 100,
        maxPp = 35,
        currentPp = 35,
        category = "Physical",
      )
    val seenPositiveUids = HashSet<Long>()
    val validPokemonRaw =
      snapshot.ownedPokemon
        .filter { it.speciesId > 0 && it.speciesName.isNotBlank() }
        .map { mon ->
          val dedupedUid =
            if (mon.uid > 0L && seenPositiveUids.add(mon.uid)) mon.uid else 0L
          val safeMaxHp = mon.maxHp.coerceAtLeast(1)
          val safeMoves =
            mon.moves
              .take(4)
              .map { m ->
                val maxPp = m.maxPp.coerceAtLeast(1)
                m.copy(
                  name = m.name.ifBlank { "Tackle" },
                  type = m.type.ifBlank { "normal" },
                  power = m.power.coerceAtLeast(0),
                  accuracy = m.accuracy.coerceIn(0, 100),
                  maxPp = maxPp,
                  currentPp = m.currentPp.coerceIn(0, maxPp),
                )
              }
              .ifEmpty { listOf(fallbackMove) }
          mon.copy(
            uid = dedupedUid,
            speciesName = mon.speciesName.trim(),
            nickname = mon.nickname?.trim()?.takeIf { it.isNotBlank() }?.take(24),
            level = mon.level.coerceIn(1, 100),
            exp = mon.exp.coerceAtLeast(0),
            maxHp = safeMaxHp,
            currentHp = mon.currentHp.coerceIn(0, safeMaxHp),
            attack = mon.attack.coerceAtLeast(1),
            defense = mon.defense.coerceAtLeast(1),
            specialAttack = mon.specialAttack.coerceAtLeast(1),
            specialDefense = mon.specialDefense.coerceAtLeast(1),
            speed = mon.speed.coerceAtLeast(1),
            primaryType = mon.primaryType.ifBlank { "normal" },
            friendship = mon.friendship.coerceIn(0, 255),
            moves = safeMoves,
          )
        }
    if (validPokemonRaw.isEmpty()) {
      throw com.example.domain.model.CloudDataCorruptedException(
        "Snapshot contains no valid Pokémon to restore."
      )
    }

    val partyMembers =
      validPokemonRaw
        .filter { it.isInParty }
        .sortedBy { if (it.partySlot in 0..5) it.partySlot else Int.MAX_VALUE }
        .take(6)
        .ifEmpty { listOf(validPokemonRaw.first()) }
    val slotByIdentity = HashMap<Int, Int>(partyMembers.size)
    validPokemonRaw.forEachIndexed { idx, mon ->
      val partyIndex = partyMembers.indexOfFirst { it === mon }
      if (partyIndex >= 0) slotByIdentity[idx] = partyIndex
    }
    val sanitizedPokemon =
      validPokemonRaw.mapIndexed { idx, mon ->
        val slot = slotByIdentity[idx]
        if (slot != null) mon.copy(isInParty = true, partySlot = slot)
        else mon.copy(isInParty = false, partySlot = -1)
      }

    val rawTrainer = snapshot.trainer
    val safeZoneId =
      StoryProgressionEngine.resolveSafeCurrentZoneId(rawTrainer, SeedCatalog.zones)
    val sanitizedTrainer =
      StoryProgressionEngine.reconcile(
        rawTrainer.copy(
          name = rawTrainer.name.trim().ifBlank { "Ashwin" }.take(24),
          coins = rawTrainer.coins.coerceIn(0, 100_000_000),
          badges = rawTrainer.badges.coerceIn(0, 4),
          stepsWalked = rawTrainer.stepsWalked.coerceAtLeast(0),
          battlesWon = rawTrainer.battlesWon.coerceAtLeast(0),
          pokemonCaught = maxOf(rawTrainer.pokemonCaught.coerceAtLeast(1), sanitizedPokemon.size),
          currentZoneId = safeZoneId,
          playerX = rawTrainer.playerX.coerceIn(0, 20),
          playerY = rawTrainer.playerY.coerceIn(0, 20),
        )
      )

    val sanitizedInventory =
      snapshot.inventory
        .filter { it.itemId.isNotBlank() }
        .distinctBy { it.itemId }
        .map { item ->
          item.copy(
            name = item.name.trim().ifBlank { item.itemId },
            quantity = item.quantity.coerceAtLeast(0),
            price = item.price.coerceAtLeast(0),
            power = item.power.coerceAtLeast(0),
          )
        }
        .ifEmpty { SeedCatalog.initialInventory }

    val sanitizedDex =
      snapshot.pokedexEntries
        .filter { it.speciesId > 0 }
        .distinctBy { it.speciesId }
        .map { entry -> entry.copy(seen = entry.seen || entry.caught) }

    return LocalSaveSnapshot(
      trainer = sanitizedTrainer,
      ownedPokemon = sanitizedPokemon,
      inventory = sanitizedInventory,
      pokedexEntries = sanitizedDex,
    )
  }

  suspend fun restoreFromSnapshot(snapshot: LocalSaveSnapshot) =
    withContext(Dispatchers.IO) {
      val validated = validateAndSanitizeSnapshot(snapshot)
      ensureSeeded()
      db.withTransaction {
        ownedDao.clearAll()
        inventoryDao.clearAll()
        pokedexDao.clearAll()
        trainerDao.clearTrainer()

        trainerDao.upsertTrainer(TrainerProfileEntity.fromDomain(validated.trainer))
        ownedDao.updateAll(validated.ownedPokemon.map { OwnedPokemonEntity.fromDomain(it) })
        inventoryDao.upsertAll(validated.inventory.map { InventoryItemEntity.fromDomain(it) })
        if (validated.pokedexEntries.isNotEmpty()) {
          pokedexDao.upsertEntries(
            validated.pokedexEntries.map { PokedexEntryEntity.fromDomain(it) }
          )
        }
      }
    }

  suspend fun clearUserProgress() =
    withContext(Dispatchers.IO) {
      db.withTransaction {
        ownedDao.clearAll()
        inventoryDao.clearAll()
        pokedexDao.clearAll()
        trainerDao.clearTrainer()
        db.adventureDao().clearAllAdventureData()
      }
    }

  suspend fun getEligibleStarters(
    starterIds: List<Int> = StarterCatalogConfig.defaultStarterIds,
  ): List<PokemonSpecies> =
    withContext(Dispatchers.IO) {
      ensureSeeded()
      getEligibleStartersLocked(starterIds)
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
    val resolvedStarterId =
      if (starterSpeciesId in StarterCatalogConfig.defaultStarterIds) starterSpeciesId
      else StarterCatalogConfig.defaultStarterIds.first()

    val starterSpecies =
      (speciesDao.getSpeciesById(resolvedStarterId)?.toDomain()
        ?: SeedCatalog.initialSpecies.first { it.id == resolvedStarterId })
        .let { catalogRepository.hydrateMovesAndAbilities(it, allowNetwork = false) }

    val starterOwned =
      createOwnedPokemon(starterSpecies, level = 5, inParty = true, slot = 0, biome = "Professor's Lab")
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
    val now = System.currentTimeMillis()
    db.withTransaction {
      ownedDao.clearAll()
      inventoryDao.clearAll()
      pokedexDao.clearAll()
      trainerDao.clearTrainer()
      db.adventureDao().clearAllAdventureData()

      ownedDao.insert(OwnedPokemonEntity.fromDomain(starterOwned))
      val existingEntry = pokedexDao.getEntry(starterSpecies.id)
      pokedexDao.upsertEntry(
        PokedexEntryEntity(
          speciesId = starterSpecies.id,
          seen = true,
          caught = true,
          firstSeenAt = existingEntry?.firstSeenAt ?: now,
          caughtAt = existingEntry?.caughtAt ?: now,
        )
      )
      inventoryDao.upsertAll(SeedCatalog.initialInventory.map { InventoryItemEntity.fromDomain(it) })
      trainerDao.upsertTrainer(TrainerProfileEntity.fromDomain(profile))
    }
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

  override suspend fun healParty(): Unit =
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

  override suspend fun awardPokemonXp(pokemonUid: Long, gainedExp: Int): OwnedPokemon =
    grantExpDetailed(pokemonUid, gainedExp).updatedPokemon

  suspend fun grantExpDetailed(pokemonUid: Long, gainedExp: Int): ExpGrantOutcome =
    progressionDelegate.grantExpDetailed(pokemonUid, gainedExp)

  override suspend fun transferPokemonAtomically(
    targetUid: Long,
    recipientUid: Long?,
    xpRewardIfDuplicate: Int,
    isInActiveBattle: Boolean,
  ): TransferPokemonResult =
    progressionDelegate.transferPokemonAtomically(targetUid, recipientUid, xpRewardIfDuplicate, isInActiveBattle)

  suspend fun useEvolutionItemOnPokemon(itemId: String, pokemonUid: Long): EvolutionItemUseResult =
    progressionDelegate.useEvolutionItemOnPokemon(itemId, pokemonUid)

  suspend fun evolvePokemonWithTarget(
    pokemonUid: Long,
    targetSpeciesId: Int,
    consumedItemId: String? = null,
  ): EvolutionItemUseResult =
    progressionDelegate.evolvePokemonWithTarget(pokemonUid, targetSpeciesId, consumedItemId)

  suspend fun learnOrReplaceMove(pokemonUid: Long, slotIndex: Int, newMove: PokemonMove): OwnedPokemon? =
    progressionDelegate.learnOrReplaceMove(pokemonUid, slotIndex, newMove)

  suspend fun declinePendingMove(pokemonUid: Long, moveName: String): OwnedPokemon? =
    progressionDelegate.declinePendingMove(pokemonUid, moveName)

  suspend fun consumeItem(itemId: String, amount: Int = 1): Boolean =
    economyDelegate.consumeItem(itemId, amount)

  suspend fun healPokemonWithPotion(itemId: String, pokemonUid: Long): PotionHealResult =
    economyDelegate.healPokemonWithPotion(itemId, pokemonUid)

  suspend fun buyItem(itemId: String, quantity: Int = 1): Boolean =
    economyDelegate.buyItem(itemId, quantity)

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

  override fun resolveItemDisplayMetadata(itemId: String): Pair<String, ItemCategory>? =
    economyDelegate.resolveItemDisplayMetadata(itemId)

  override suspend fun grantAdventureReward(coins: Int, itemId: String?, itemQty: Int) =
    economyDelegate.grantAdventureReward(coins, itemId, itemQty)

  override suspend fun unlockAdventureAchievement(
    id: String,
    title: String,
    description: String,
  ): Achievement? =
    economyDelegate.unlockAdventureAchievement(id, title, description)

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
