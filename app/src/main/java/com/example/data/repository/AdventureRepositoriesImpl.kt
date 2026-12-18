package com.example.data.repository

import com.example.data.local.AdventureCatalog
import com.example.data.local.AdventureProgressEntity
import com.example.data.local.AdventureQuestStateEntity
import com.example.data.local.CaughtLegendaryEntity
import com.example.data.local.CollectedTreasureEntity
import com.example.data.local.DiscoveredLocationEntity
import com.example.data.local.PokeRealmDatabase
import com.example.data.local.SeedCatalog
import com.example.data.local.SolvedPuzzleEntity
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureMap
import com.example.domain.model.AdventureQuest
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.TimeOfDay
import com.example.domain.model.UnlockRequirement
import com.example.domain.model.WeatherState
import com.example.domain.repository.AdventureProgressRepository
import com.example.domain.repository.AdventureRepository
import com.example.domain.world.AdventureEncounterEngine
import com.example.domain.world.GameClockState
import com.example.domain.world.WeatherEngine
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import kotlin.random.Random

class AdventureRepositoryImpl(
  private val db: PokeRealmDatabase,
  private val catalogRepository: PokemonCatalogRepository,
) : AdventureRepository {
  private val speciesDao = db.speciesDao()

  override fun getAdventureMap(): AdventureMap = AdventureCatalog.map

  override fun getLocation(locationId: String): AdventureLocation? =
    AdventureCatalog.map.byId(locationId)

  override fun getAllQuests(): List<AdventureQuest> = AdventureCatalog.quests

  override fun evaluateUnlockedLocations(
    progress: ExplorationProgress,
    trainerBadges: Int,
  ): Set<String> {
    return buildSet {
      addAll(progress.unlockedLocationIds)
      AdventureCatalog.locations.forEach { location ->
        if (checkRequirement(location.unlockRequirement, progress, trainerBadges)) {
          add(location.id)
        }
      }
    }
  }

  override fun isLocationUnlocked(
    location: AdventureLocation,
    progress: ExplorationProgress,
    trainerBadges: Int,
  ): Boolean {
    if (location.id in progress.unlockedLocationIds) return true
    return checkRequirement(location.unlockRequirement, progress, trainerBadges)
  }

  private fun checkRequirement(
    requirement: UnlockRequirement,
    progress: ExplorationProgress,
    trainerBadges: Int,
  ): Boolean =
    when (requirement) {
      UnlockRequirement.AlwaysUnlocked -> true
      is UnlockRequirement.RequiresBadges -> trainerBadges >= requirement.minBadges
      is UnlockRequirement.RequiresLocationDiscovered ->
        requirement.locationId in progress.discoveredLocationIds
      is UnlockRequirement.RequiresPuzzleSolved ->
        requirement.puzzleId in progress.solvedPuzzleIds
      is UnlockRequirement.RequiresQuestCompleted ->
        requirement.questId in progress.completedQuestIds
      is UnlockRequirement.RequiresDiscoveredCount ->
        progress.discoveredLocationIds.size >= requirement.count
      is UnlockRequirement.RequiresAll ->
        requirement.requirements.all { checkRequirement(it, progress, trainerBadges) }
      is UnlockRequirement.RequiresAny ->
        requirement.requirements.any { checkRequirement(it, progress, trainerBadges) }
    }

  override fun chooseWeatherForLocation(
    location: AdventureLocation,
    previousWeather: WeatherState?,
    timeOfDay: TimeOfDay,
    random: Random,
  ): WeatherState =
    WeatherEngine.chooseWeatherForLocation(
      location = location,
      previousWeather = previousWeather,
      timeOfDay = timeOfDay,
      random = random,
    ).weather

  override suspend fun pickScheduledAdventureEncounter(
    location: AdventureLocation,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    progress: ExplorationProgress?,
    enrichOnline: Boolean,
    random: Random,
  ): Pair<PokemonSpecies, Int>? =
    withContext(Dispatchers.IO) {
      val selected =
        AdventureEncounterEngine.selectForLocation(
          location = location,
          timeOfDay = timeOfDay,
          weather = weather,
          progress = progress,
          random = random,
        ) ?: return@withContext null
      val species = resolveSpeciesForEncounter(selected.speciesId, enrichOnline = enrichOnline)
      species to selected.level
    }

  override suspend fun pickAdventureEncounter(
    location: AdventureLocation,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    enrichOnline: Boolean,
  ): PokemonSpecies =
    withContext(Dispatchers.IO) {
      // Prefer strict catalog encounter table when configured for this location
      if (location.encounterTable.isNotEmpty()) {
        val scheduled =
          pickScheduledAdventureEncounter(
            location = location,
            timeOfDay = timeOfDay,
            weather = weather,
            progress = null,
            enrichOnline = enrichOnline,
          )
        if (scheduled != null) return@withContext scheduled.first
      }

      val timeBoost =
        when (timeOfDay) {
          TimeOfDay.NIGHT, TimeOfDay.DUSK -> location.nightBonusTypes
          TimeOfDay.DAWN, TimeOfDay.DAY -> location.dayBonusTypes
        }
      val combinedTypes =
        (location.preferredTypes + timeBoost + weather.boostedTypes + timeOfDay.boostedTypes)
          .map { it.lowercase() }
          .distinct()

      val excludeIds = listOfNotNull(location.bossSpeciesId, location.legendarySpeciesId)
      val candidates =
        speciesDao.getWildCandidatesForZone(
          preferredTypes = combinedTypes,
          maxStatTotal = location.maxBaseStatTotal,
          excludeIds = excludeIds,
          limit = 100,
        )

      val picked =
        if (candidates.isNotEmpty()) {
          val boostedSet = (timeBoost + weather.boostedTypes).map { it.lowercase() }.toSet()
          val prioritized =
            candidates.filter {
              it.primaryType?.lowercase() in boostedSet ||
                it.secondaryType?.lowercase() in boostedSet
            }
          val pool = if (prioritized.isNotEmpty() && Random.nextFloat() < 0.55f) prioritized else candidates
          pool.random().toDomain()
        } else {
          val fallbackId = location.fallbackPoolIds.randomOrNull() ?: 16
          resolveSpeciesForEncounter(fallbackId, enrichOnline = enrichOnline)
        }

      if (enrichOnline && (!picked.isDetailSynced || catalogRepository.needsDetailOrCacheEnrichment(picked))) {
        catalogRepository.enrichSpeciesDetail(picked.id)
          ?: catalogRepository.hydrateMovesAndAbilities(picked, allowNetwork = false)
      } else {
        catalogRepository.hydrateMovesAndAbilities(picked, allowNetwork = false)
      }
    }

  override suspend fun getAdventureEncounterPreviewNames(
    location: AdventureLocation,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    limit: Int,
  ): List<String> =
    withContext(Dispatchers.IO) {
      if (location.encounterTable.isNotEmpty()) {
        val eligible =
          AdventureEncounterEngine.eligibleEntriesForLocation(
            location = location,
            timeOfDay = timeOfDay,
            weather = weather,
          )
            .sortedByDescending { AdventureEncounterEngine.effectiveWeight(it, timeOfDay, weather) }
            .map { it.speciesId }
            .distinct()
            .take(limit)
        return@withContext eligible.mapNotNull { id ->
          speciesDao.getSpeciesById(id)?.toDomain()?.displayName
            ?: SeedCatalog.initialSpecies.firstOrNull { it.id == id }?.displayName
        }
      }

      val timeBoost =
        if (timeOfDay == TimeOfDay.NIGHT || timeOfDay == TimeOfDay.DUSK) location.nightBonusTypes
        else location.dayBonusTypes
      val combinedTypes =
        (location.preferredTypes + timeBoost + weather.boostedTypes).distinct()
      val excludeIds = listOfNotNull(location.bossSpeciesId, location.legendarySpeciesId)
      val candidates =
        speciesDao.getWildCandidatesForZone(
          preferredTypes = combinedTypes,
          maxStatTotal = location.maxBaseStatTotal,
          excludeIds = excludeIds,
          limit = limit,
        )
      if (candidates.isNotEmpty()) {
        candidates.map { it.toDomain().displayName }
      } else {
        location.fallbackPoolIds.take(limit).mapNotNull { id ->
          speciesDao.getSpeciesById(id)?.toDomain()?.displayName
            ?: SeedCatalog.initialSpecies.firstOrNull { it.id == id }?.displayName
        }
      }
    }

  override suspend fun resolveSpeciesForEncounter(
    speciesId: Int,
    enrichOnline: Boolean,
  ): PokemonSpecies =
    withContext(Dispatchers.IO) {
      val local =
        speciesDao.getSpeciesById(speciesId)?.toDomain()
          ?: SeedCatalog.initialSpecies.firstOrNull { it.id == speciesId }

      if (enrichOnline && (local == null || !local.isDetailSynced || catalogRepository.needsDetailOrCacheEnrichment(local))) {
        val fetched = catalogRepository.enrichSpeciesDetail(speciesId)
        if (fetched != null) return@withContext fetched
      }

      if (local != null) {
        return@withContext catalogRepository.hydrateMovesAndAbilities(local, allowNetwork = false)
      }

      // Graceful offline fallback to real seeded catalog Pokémon if API catalog hasn't synced yet
      val fallbackSeedId =
        when (speciesId) {
          146 -> 6 // Charizard as Fire/Flying guardian fallback when offline/unsynced
          150 -> 64 // Kadabra as Psychic guardian fallback when offline/unsynced
          else -> 16
        }
      speciesDao.getSpeciesById(fallbackSeedId)?.toDomain()
        ?: SeedCatalog.initialSpecies.first { it.id == fallbackSeedId }
    }
}

class AdventureProgressRepositoryImpl(
  private val db: PokeRealmDatabase,
  private val onLocalProgressChanged: suspend () -> Unit = {},
) : AdventureProgressRepository {
  private val dao = db.adventureDao()

  override val progressFlow: Flow<ExplorationProgress> =
    combine(
      combine(dao.observeProgress(), dao.observeLocations(), dao.observeSolvedPuzzles()) {
        prog,
        locs,
        puzzles ->
        Triple(prog, locs, puzzles)
      },
      combine(
        dao.observeCollectedTreasures(),
        dao.observeQuestStates(),
        dao.observeCaughtLegendaries(),
      ) { treasures, quests, legendaries ->
        Triple(treasures, quests, legendaries)
      },
    ) { (prog, locs, puzzles), (treasures, quests, legendaries) ->
      assembleProgress(prog, locs, puzzles, treasures, quests, legendaries)
    }

  override suspend fun getProgressOnce(): ExplorationProgress =
    withContext(Dispatchers.IO) {
      assembleProgress(
        prog = dao.getProgressOnce(),
        locs = dao.getLocationsOnce(),
        puzzles = dao.getSolvedPuzzlesOnce(),
        treasures = dao.getCollectedTreasuresOnce(),
        quests = dao.getQuestStatesOnce(),
        legendaries = dao.getCaughtLegendariesOnce(),
      )
    }

  private fun assembleProgress(
    prog: AdventureProgressEntity?,
    locs: List<DiscoveredLocationEntity>,
    puzzles: List<SolvedPuzzleEntity>,
    treasures: List<CollectedTreasureEntity>,
    quests: List<AdventureQuestStateEntity>,
    legendaries: List<CaughtLegendaryEntity>,
  ): ExplorationProgress {
    val defaultDiscovered = setOf("whispering_woods")
    val defaultUnlocked = setOf("whispering_woods", "crystal_cavern", "sunlit_cove")

    val discoveredIds =
      locs.filter { it.discovered }.map { it.locationId }.toSet().ifEmpty { defaultDiscovered }
    val unlockedIds =
      (locs.filter { it.unlocked }.map { it.locationId }.toSet() + defaultUnlocked)
    val defeatedBossIds = locs.filter { it.bossDefeated }.map { it.locationId }.toSet()

    val collectedKeys = treasures.mapNotNull { it.grantedKeyId }.toSet()
    val activeQuests = quests.filter { it.status == "ACTIVE" }.map { it.questId }.toSet()
    val completedQuests = quests.filter { it.status == "COMPLETED" }.map { it.questId }.toSet()
    val weather =
      prog?.currentWeather?.let { raw ->
        runCatching { WeatherState.valueOf(raw) }.getOrDefault(WeatherState.CLEAR)
      } ?: WeatherState.CLEAR

    return ExplorationProgress(
      currentLocationId = prog?.currentLocationId ?: "whispering_woods",
      playerX = prog?.playerX ?: 4,
      playerY = prog?.playerY ?: 5,
      discoveredLocationIds = discoveredIds,
      unlockedLocationIds = unlockedIds,
      collectedTreasureIds = treasures.map { it.treasureId }.toSet(),
      solvedPuzzleIds = puzzles.map { it.puzzleId }.toSet(),
      activeQuestIds = activeQuests,
      completedQuestIds = completedQuests,
      defeatedBossLocationIds = defeatedBossIds,
      caughtLegendaryIds = legendaries.map { it.speciesId }.toSet(),
      collectedKeys = collectedKeys,
      activeCheckpointLocationId = prog?.activeCheckpointLocationId,
      activeCheckpointX = prog?.activeCheckpointX,
      activeCheckpointY = prog?.activeCheckpointY,
      currentWeather = weather,
      weatherRemainingMinutes =
        (prog?.weatherRemainingMinutes ?: WeatherEngine.DEFAULT_DURATION_MINUTES).coerceIn(5, 1440),
      gameDay = (prog?.gameDay ?: GameClockState.LEGACY_DEFAULT_DAY).coerceAtLeast(1),
      gameMinuteOfDay =
        (prog?.gameMinuteOfDay ?: GameClockState.LEGACY_DEFAULT_MINUTE_OF_DAY)
          .coerceIn(0, GameClockState.MINUTES_PER_DAY - 1),
      stepsInAdventure = prog?.stepsInAdventure ?: 0,
      eventsTriggeredCount = prog?.eventsTriggeredCount ?: 0,
      lastUpdatedAt = prog?.lastUpdatedAt ?: System.currentTimeMillis(),
    )
  }

  override suspend fun saveProgress(progress: ExplorationProgress) =
    withContext(Dispatchers.IO) {
      restoreProgress(progress)
    }

  override suspend fun updatePosition(
    locationId: String,
    x: Int,
    y: Int,
    addSteps: Int,
    weather: WeatherState,
    weatherRemainingMinutes: Int?,
  ) =
    withContext(Dispatchers.IO) {
      val current = dao.getProgressOnce()
      val now = System.currentTimeMillis()
      dao.upsertProgress(
        AdventureProgressEntity(
          id = 1,
          currentLocationId = locationId,
          playerX = x,
          playerY = y,
          currentWeather = weather.name,
          activeCheckpointLocationId = current?.activeCheckpointLocationId,
          activeCheckpointX = current?.activeCheckpointX,
          activeCheckpointY = current?.activeCheckpointY,
          stepsInAdventure = (current?.stepsInAdventure ?: 0) + addSteps,
          eventsTriggeredCount = current?.eventsTriggeredCount ?: 0,
          gameDay = current?.gameDay ?: GameClockState.LEGACY_DEFAULT_DAY,
          gameMinuteOfDay = current?.gameMinuteOfDay ?: GameClockState.LEGACY_DEFAULT_MINUTE_OF_DAY,
          weatherRemainingMinutes =
            (weatherRemainingMinutes
                ?: current?.weatherRemainingMinutes
                ?: WeatherEngine.DEFAULT_DURATION_MINUTES)
              .coerceIn(5, 1440),
          lastUpdatedAt = now,
        )
      )
      onLocalProgressChanged()
    }

  override suspend fun updateWeatherState(
    weather: WeatherState,
    weatherRemainingMinutes: Int,
    markDirty: Boolean,
  ) =
    withContext(Dispatchers.IO) {
      val current = dao.getProgressOnce()
      val safeRemaining = weatherRemainingMinutes.coerceIn(5, 1440)
      val changed =
        current == null ||
          current.currentWeather != weather.name ||
          current.weatherRemainingMinutes != safeRemaining
      if (!changed) return@withContext
      dao.upsertProgress(
        AdventureProgressEntity(
          id = 1,
          currentLocationId = current?.currentLocationId ?: "whispering_woods",
          playerX = current?.playerX ?: 4,
          playerY = current?.playerY ?: 5,
          currentWeather = weather.name,
          activeCheckpointLocationId = current?.activeCheckpointLocationId,
          activeCheckpointX = current?.activeCheckpointX,
          activeCheckpointY = current?.activeCheckpointY,
          stepsInAdventure = current?.stepsInAdventure ?: 0,
          eventsTriggeredCount = current?.eventsTriggeredCount ?: 0,
          // Preserve legacy clock columns untouched; never overwrite with simulated time
          gameDay = current?.gameDay ?: GameClockState.LEGACY_DEFAULT_DAY,
          gameMinuteOfDay = current?.gameMinuteOfDay ?: GameClockState.LEGACY_DEFAULT_MINUTE_OF_DAY,
          weatherRemainingMinutes = safeRemaining,
          lastUpdatedAt = System.currentTimeMillis(),
        )
      )
      if (markDirty) {
        onLocalProgressChanged()
      }
    }

  override suspend fun updateWorldClockAndWeather(
    gameDay: Int,
    gameMinuteOfDay: Int,
    weather: WeatherState,
    weatherRemainingMinutes: Int,
    markDirty: Boolean,
  ) =
    withContext(Dispatchers.IO) {
      val current = dao.getProgressOnce()
      val safeDay = gameDay.coerceAtLeast(1)
      val safeMinute = gameMinuteOfDay.coerceIn(0, GameClockState.MINUTES_PER_DAY - 1)
      val safeRemaining = weatherRemainingMinutes.coerceIn(5, 1440)
      val changed =
        current == null ||
          current.gameDay != safeDay ||
          current.gameMinuteOfDay != safeMinute ||
          current.currentWeather != weather.name ||
          current.weatherRemainingMinutes != safeRemaining
      if (!changed) return@withContext
      dao.upsertProgress(
        AdventureProgressEntity(
          id = 1,
          currentLocationId = current?.currentLocationId ?: "whispering_woods",
          playerX = current?.playerX ?: 4,
          playerY = current?.playerY ?: 5,
          currentWeather = weather.name,
          activeCheckpointLocationId = current?.activeCheckpointLocationId,
          activeCheckpointX = current?.activeCheckpointX,
          activeCheckpointY = current?.activeCheckpointY,
          stepsInAdventure = current?.stepsInAdventure ?: 0,
          eventsTriggeredCount = current?.eventsTriggeredCount ?: 0,
          gameDay = safeDay,
          gameMinuteOfDay = safeMinute,
          weatherRemainingMinutes = safeRemaining,
          lastUpdatedAt = System.currentTimeMillis(),
        )
      )
      if (markDirty) {
        onLocalProgressChanged()
      }
    }

  override suspend fun recordDiscoveryAndUnlocks(
    locationId: String,
    unlockedLocationIds: Set<String>,
  ): Boolean =
    withContext(Dispatchers.IO) {
      val now = System.currentTimeMillis()
      val existing = dao.getLocationOnce(locationId)
      val wasAlreadyDiscovered = existing?.discovered == true || locationId == "whispering_woods"

      val allIds = (unlockedLocationIds + locationId).toSet()
      val existingById = dao.getLocationsOnce().associateBy { it.locationId }
      val updates =
        allIds.map { id ->
          val prev = existingById[id]
          DiscoveredLocationEntity(
            locationId = id,
            discovered = (prev?.discovered == true) || id == locationId || id == "whispering_woods",
            unlocked = (prev?.unlocked == true) || id in unlockedLocationIds,
            bossDefeated = prev?.bossDefeated == true,
            discoveredAt = prev?.discoveredAt ?: if (id == locationId) now else null,
          )
        }
      dao.upsertLocations(updates)
      onLocalProgressChanged()
      !wasAlreadyDiscovered && existing?.discovered != true
    }

  override suspend fun markTreasureCollected(
    treasureId: String,
    locationId: String,
    grantedKeyId: String?,
  ) =
    withContext(Dispatchers.IO) {
      dao.upsertCollectedTreasure(
        CollectedTreasureEntity(
          treasureId = treasureId,
          locationId = locationId,
          grantedKeyId = grantedKeyId,
          collectedAt = System.currentTimeMillis(),
        )
      )
      onLocalProgressChanged()
    }

  override suspend fun markPuzzleSolved(
    puzzleId: String,
    locationId: String,
    unlockedLocationIds: Set<String>,
  ) =
    withContext(Dispatchers.IO) {
      db.withTransaction {
        dao.upsertSolvedPuzzle(
          SolvedPuzzleEntity(
            puzzleId = puzzleId,
            locationId = locationId,
            solvedAt = System.currentTimeMillis(),
          )
        )
        syncUnlockedLocations(unlockedLocationIds)
      }
      onLocalProgressChanged()
    }

  override suspend fun activateQuest(questId: String) =
    withContext(Dispatchers.IO) {
      val existing = dao.getQuestStatesOnce().firstOrNull { it.questId == questId }
      if (existing?.status == "COMPLETED") return@withContext
      dao.upsertQuestState(
        AdventureQuestStateEntity(
          questId = questId,
          status = "ACTIVE",
          updatedAt = System.currentTimeMillis(),
        )
      )
      onLocalProgressChanged()
    }

  override suspend fun completeQuest(
    questId: String,
    unlockedLocationIds: Set<String>,
  ) =
    withContext(Dispatchers.IO) {
      db.withTransaction {
        dao.upsertQuestState(
          AdventureQuestStateEntity(
            questId = questId,
            status = "COMPLETED",
            updatedAt = System.currentTimeMillis(),
          )
        )
        syncUnlockedLocations(unlockedLocationIds)
      }
      onLocalProgressChanged()
    }

  override suspend fun markBossDefeated(
    locationId: String,
    unlockedLocationIds: Set<String>,
  ) =
    withContext(Dispatchers.IO) {
      val prev = dao.getLocationOnce(locationId)
      db.withTransaction {
        dao.upsertLocation(
          DiscoveredLocationEntity(
            locationId = locationId,
            discovered = true,
            unlocked = true,
            bossDefeated = true,
            discoveredAt = prev?.discoveredAt ?: System.currentTimeMillis(),
          )
        )
        syncUnlockedLocations(unlockedLocationIds)
      }
      onLocalProgressChanged()
    }

  override suspend fun markLegendaryCaught(speciesId: Int, locationId: String) =
    withContext(Dispatchers.IO) {
      dao.upsertCaughtLegendary(
        CaughtLegendaryEntity(
          speciesId = speciesId,
          locationId = locationId,
          caughtAt = System.currentTimeMillis(),
        )
      )
      onLocalProgressChanged()
    }

  override suspend fun setCheckpoint(locationId: String, x: Int, y: Int) =
    withContext(Dispatchers.IO) {
      val current = dao.getProgressOnce()
      dao.upsertProgress(
        AdventureProgressEntity(
          id = 1,
          currentLocationId = current?.currentLocationId ?: locationId,
          playerX = current?.playerX ?: x,
          playerY = current?.playerY ?: y,
          currentWeather = current?.currentWeather ?: WeatherState.CLEAR.name,
          activeCheckpointLocationId = locationId,
          activeCheckpointX = x,
          activeCheckpointY = y,
          stepsInAdventure = current?.stepsInAdventure ?: 0,
          eventsTriggeredCount = current?.eventsTriggeredCount ?: 0,
          gameDay = current?.gameDay ?: GameClockState.LEGACY_DEFAULT_DAY,
          gameMinuteOfDay = current?.gameMinuteOfDay ?: GameClockState.LEGACY_DEFAULT_MINUTE_OF_DAY,
          weatherRemainingMinutes =
            current?.weatherRemainingMinutes ?: WeatherEngine.DEFAULT_DURATION_MINUTES,
          lastUpdatedAt = System.currentTimeMillis(),
        )
      )
      onLocalProgressChanged()
    }

  override suspend fun incrementEventsTriggered() =
    withContext(Dispatchers.IO) {
      val current = dao.getProgressOnce()
      dao.upsertProgress(
        AdventureProgressEntity(
          id = 1,
          currentLocationId = current?.currentLocationId ?: "whispering_woods",
          playerX = current?.playerX ?: 4,
          playerY = current?.playerY ?: 5,
          currentWeather = current?.currentWeather ?: WeatherState.CLEAR.name,
          activeCheckpointLocationId = current?.activeCheckpointLocationId,
          activeCheckpointX = current?.activeCheckpointX,
          activeCheckpointY = current?.activeCheckpointY,
          stepsInAdventure = current?.stepsInAdventure ?: 0,
          eventsTriggeredCount = (current?.eventsTriggeredCount ?: 0) + 1,
          gameDay = current?.gameDay ?: GameClockState.LEGACY_DEFAULT_DAY,
          gameMinuteOfDay = current?.gameMinuteOfDay ?: GameClockState.LEGACY_DEFAULT_MINUTE_OF_DAY,
          weatherRemainingMinutes =
            current?.weatherRemainingMinutes ?: WeatherEngine.DEFAULT_DURATION_MINUTES,
          lastUpdatedAt = System.currentTimeMillis(),
        )
      )
      onLocalProgressChanged()
    }

  override suspend fun restoreProgress(progress: ExplorationProgress) =
    withContext(Dispatchers.IO) {
      val now = System.currentTimeMillis()
      val allLocationIds =
        (progress.discoveredLocationIds +
            progress.unlockedLocationIds +
            progress.defeatedBossLocationIds)
          .toSet()
      val puzzlesById = AdventureCatalog.locations.flatMap { it.puzzles }.associateBy { it.id }
      val treasuresById = AdventureCatalog.locations.flatMap { it.treasures }.associateBy { it.id }
      val questEntities =
        progress.completedQuestIds.map { qid ->
          AdventureQuestStateEntity(questId = qid, status = "COMPLETED", updatedAt = now)
        } +
          progress.activeQuestIds
            .filter { it !in progress.completedQuestIds }
            .map { qid ->
              AdventureQuestStateEntity(questId = qid, status = "ACTIVE", updatedAt = now)
            }
      val legendLocBySpecies =
        AdventureCatalog.locations
          .mapNotNull { loc -> loc.legendarySpeciesId?.let { speciesId -> speciesId to loc.id } }
          .toMap()

      db.withTransaction {
        dao.clearAllAdventureData()
        dao.upsertProgress(
          AdventureProgressEntity(
            id = 1,
            currentLocationId = progress.currentLocationId,
            playerX = progress.playerX,
            playerY = progress.playerY,
            currentWeather = progress.currentWeather.name,
            activeCheckpointLocationId = progress.activeCheckpointLocationId,
            activeCheckpointX = progress.activeCheckpointX,
            activeCheckpointY = progress.activeCheckpointY,
            stepsInAdventure = progress.stepsInAdventure,
            eventsTriggeredCount = progress.eventsTriggeredCount,
            gameDay = progress.gameDay.coerceAtLeast(1),
            gameMinuteOfDay = progress.gameMinuteOfDay.coerceIn(0, GameClockState.MINUTES_PER_DAY - 1),
            weatherRemainingMinutes = progress.weatherRemainingMinutes.coerceIn(5, 1440),
            lastUpdatedAt = progress.lastUpdatedAt.takeIf { it > 0 } ?: now,
          )
        )
        dao.upsertLocations(
          allLocationIds.map { id ->
            DiscoveredLocationEntity(
              locationId = id,
              discovered = id in progress.discoveredLocationIds,
              unlocked = id in progress.unlockedLocationIds,
              bossDefeated = id in progress.defeatedBossLocationIds,
              discoveredAt = if (id in progress.discoveredLocationIds) now else null,
            )
          }
        )
        dao.upsertSolvedPuzzles(
          progress.solvedPuzzleIds.map { pid ->
            SolvedPuzzleEntity(
              puzzleId = pid,
              locationId = puzzlesById[pid]?.locationId ?: progress.currentLocationId,
              solvedAt = now,
            )
          }
        )
        dao.upsertCollectedTreasures(
          progress.collectedTreasureIds.map { tid ->
            val t = treasuresById[tid]
            CollectedTreasureEntity(
              treasureId = tid,
              locationId = t?.locationId ?: progress.currentLocationId,
              grantedKeyId = t?.keyId,
              collectedAt = now,
            )
          }
        )
        dao.upsertQuestStates(questEntities)
        dao.upsertCaughtLegendaries(
          progress.caughtLegendaryIds.map { spId ->
            CaughtLegendaryEntity(
              speciesId = spId,
              locationId = legendLocBySpecies[spId] ?: progress.currentLocationId,
              caughtAt = now,
            )
          }
        )
      }
    }

  override suspend fun resetProgress() =
    withContext(Dispatchers.IO) {
      dao.clearAllAdventureData()
    }

  private suspend fun syncUnlockedLocations(unlockedLocationIds: Set<String>) {
    val existingById = dao.getLocationsOnce().associateBy { it.locationId }
    val now = System.currentTimeMillis()
    val merged =
      unlockedLocationIds.map { id ->
        val prev = existingById[id]
        DiscoveredLocationEntity(
          locationId = id,
          discovered = (prev?.discovered == true) || id == "whispering_woods",
          unlocked = true,
          bossDefeated = prev?.bossDefeated == true,
          discoveredAt = prev?.discoveredAt ?: if (id == "whispering_woods") now else null,
        )
      }
    dao.upsertLocations(merged)
  }
}
