package com.example.domain.repository

import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureMap
import com.example.domain.model.AdventureQuest
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.TimeOfDay
import com.example.domain.model.TrainerProfile
import com.example.domain.model.WeatherState
import kotlinx.coroutines.flow.Flow
import kotlin.random.Random

interface AdventureRepository {
  fun getAdventureMap(): AdventureMap

  fun getLocation(locationId: String): AdventureLocation?

  fun getAllQuests(): List<AdventureQuest>

  fun evaluateUnlockedLocations(
    progress: ExplorationProgress,
    trainerBadges: Int,
  ): Set<String>

  fun isLocationUnlocked(
    location: AdventureLocation,
    progress: ExplorationProgress,
    trainerBadges: Int,
  ): Boolean

  fun chooseWeatherForLocation(
    location: AdventureLocation,
    previousWeather: WeatherState? = null,
    timeOfDay: TimeOfDay = TimeOfDay.DAY,
    random: Random = Random.Default,
  ): WeatherState

  suspend fun pickAdventureEncounter(
    location: AdventureLocation,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    enrichOnline: Boolean,
  ): PokemonSpecies

  suspend fun pickScheduledAdventureEncounter(
    location: AdventureLocation,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    progress: ExplorationProgress? = null,
    enrichOnline: Boolean = false,
    random: Random = Random.Default,
  ): Pair<PokemonSpecies, Int>?

  suspend fun getAdventureEncounterPreviewNames(
    location: AdventureLocation,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    limit: Int = 5,
  ): List<String>

  suspend fun resolveSpeciesForEncounter(speciesId: Int, enrichOnline: Boolean): PokemonSpecies
}

interface AdventureProgressRepository {
  val progressFlow: Flow<ExplorationProgress>

  suspend fun getProgressOnce(): ExplorationProgress

  suspend fun saveProgress(progress: ExplorationProgress)

  suspend fun updatePosition(
    locationId: String,
    x: Int,
    y: Int,
    addSteps: Int,
    weather: WeatherState,
    weatherRemainingMinutes: Int? = null,
  )

  suspend fun updateWeatherState(
    weather: WeatherState,
    weatherRemainingMinutes: Int,
    markDirty: Boolean = true,
  )

  suspend fun updateWorldClockAndWeather(
    gameDay: Int,
    gameMinuteOfDay: Int,
    weather: WeatherState,
    weatherRemainingMinutes: Int,
    markDirty: Boolean = true,
  )

  suspend fun recordDiscoveryAndUnlocks(
    locationId: String,
    unlockedLocationIds: Set<String>,
  ): Boolean

  suspend fun markTreasureCollected(
    treasureId: String,
    locationId: String,
    grantedKeyId: String?,
  )

  suspend fun markPuzzleSolved(
    puzzleId: String,
    locationId: String,
    unlockedLocationIds: Set<String>,
  )

  suspend fun activateQuest(questId: String)

  suspend fun completeQuest(
    questId: String,
    unlockedLocationIds: Set<String>,
  )

  suspend fun markBossDefeated(
    locationId: String,
    unlockedLocationIds: Set<String>,
  )

  suspend fun markLegendaryCaught(
    speciesId: Int,
    locationId: String,
  )

  suspend fun setCheckpoint(locationId: String, x: Int, y: Int)

  suspend fun incrementEventsTriggered()

  suspend fun restoreProgress(progress: ExplorationProgress)

  suspend fun resetProgress()
}
