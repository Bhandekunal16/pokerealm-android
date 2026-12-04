package com.example.domain.world

import com.example.domain.model.AdventureEncounterEntry
import com.example.domain.model.AdventureLocation
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.TimeOfDay
import com.example.domain.model.WeatherState
import kotlin.random.Random

data class SelectedEncounter(
  val entry: AdventureEncounterEntry,
  val speciesId: Int,
  val level: Int,
  val effectiveWeight: Int,
)

/**
 * Deterministic, availability-strict wild encounter resolver for Adventure Mode.
 *
 * Strictly enforces configured [AdventureEncounterEntry.allowedTimes],
 * [AdventureEncounterEntry.allowedWeathers], and optional quest prerequisites so Pokémon never
 * spawn outside their configured window. When no entries match the active world conditions,
 * returns `null` rather than silently spawning an ineligible species.
 */
object AdventureEncounterEngine {

  fun eligibleEntries(
    entries: List<AdventureEncounterEntry>,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    completedQuestIds: Set<String> = emptySet(),
  ): List<AdventureEncounterEntry> {
    if (entries.isEmpty()) return emptyList()
    return entries.filter { entry ->
      entry.weight > 0 &&
        (entry.allowedTimes.isEmpty() || timeOfDay in entry.allowedTimes) &&
        (entry.allowedWeathers.isEmpty() || weather in entry.allowedWeathers) &&
        (entry.requiresQuestId == null || entry.requiresQuestId in completedQuestIds)
    }
  }

  fun eligibleEntriesForLocation(
    location: AdventureLocation,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    progress: ExplorationProgress? = null,
  ): List<AdventureEncounterEntry> =
    eligibleEntries(
      entries = location.encounterTable,
      timeOfDay = timeOfDay,
      weather = weather,
      completedQuestIds = progress?.completedQuestIds.orEmpty(),
    )

  /**
   * Computes an entry's effective weighted selection value based on time/weather specialization.
   * Entries restricted to the current weather or time receive a slight priority boost to make
   * world transitions feel immediately rewarding while keeping all eligible weights positive.
   */
  fun effectiveWeight(
    entry: AdventureEncounterEntry,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
  ): Int {
    var weight = entry.weight.coerceAtLeast(1)
    if (entry.allowedWeathers.isNotEmpty() && weather in entry.allowedWeathers) {
      weight = (weight * 1.35f).toInt().coerceAtLeast(weight + 1)
    }
    if (entry.allowedTimes.size in 1..2 && timeOfDay in entry.allowedTimes) {
      weight = (weight * 1.25f).toInt().coerceAtLeast(weight + 1)
    }
    return weight
  }

  /**
   * Deterministically selects one [SelectedEncounter] from [entries] under [random], or returns
   * `null` if no entry is valid for the current [timeOfDay], [weather], and quest state.
   */
  fun selectEncounter(
    entries: List<AdventureEncounterEntry>,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    completedQuestIds: Set<String> = emptySet(),
    levelBonus: Int = 0,
    maxLevelCap: Int = 50,
    random: Random = Random.Default,
  ): SelectedEncounter? {
    val eligible = eligibleEntries(entries, timeOfDay, weather, completedQuestIds)
    if (eligible.isEmpty()) return null

    val weighted = eligible.map { it to effectiveWeight(it, timeOfDay, weather) }
    val totalWeight = weighted.sumOf { it.second }
    if (totalWeight <= 0) return null

    var roll = random.nextInt(totalWeight)
    var chosenPair = weighted.last()
    for (pair in weighted) {
      roll -= pair.second
      if (roll < 0) {
        chosenPair = pair
        break
      }
    }

    val entry = chosenPair.first
    val safeMin = entry.minLevel.coerceAtLeast(1)
    val safeMax = entry.maxLevel.coerceAtLeast(safeMin)
    val baseLevel = if (safeMin == safeMax) safeMin else random.nextInt(safeMin, safeMax + 1)
    val finalLevel = (baseLevel + levelBonus).coerceIn(1, maxLevelCap)

    return SelectedEncounter(
      entry = entry,
      speciesId = entry.speciesId,
      level = finalLevel,
      effectiveWeight = chosenPair.second,
    )
  }

  fun selectForLocation(
    location: AdventureLocation,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    progress: ExplorationProgress? = null,
    random: Random = Random.Default,
  ): SelectedEncounter? {
    val modifiers = EnvironmentalEffectsEngine.evaluate(timeOfDay, weather, location.environment)
    return selectEncounter(
      entries = location.encounterTable,
      timeOfDay = timeOfDay,
      weather = weather,
      completedQuestIds = progress?.completedQuestIds.orEmpty(),
      levelBonus = modifiers.wildLevelBonus,
      random = random,
    )
  }
}
