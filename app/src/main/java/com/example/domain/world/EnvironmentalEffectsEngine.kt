package com.example.domain.world

import com.example.domain.model.AdventureEnvironmentType
import com.example.domain.model.TimeOfDay
import com.example.domain.model.WeatherState

/**
 * Composable environmental modifiers derived from the active [TimeOfDay], [WeatherState], and
 * [AdventureEnvironmentType]. Applied consistently to wild encounter frequency, event rolls,
 * type weighting, wild level scaling, battle weather, and HUD cues.
 */
data class EnvironmentalModifiers(
  val timeOfDay: TimeOfDay,
  val weather: WeatherState,
  val environment: AdventureEnvironmentType,
  val encounterRateMultiplier: Float,
  val rareEventChanceBonus: Float,
  val boostedTypes: Set<String>,
  val wildLevelBonus: Int,
  val battleWeather: WeatherState,
  val visibilityNote: String,
  val effectSummary: String,
) {
  fun effectiveGrassEncounterRate(baseRate: Float = BASE_GRASS_ENCOUNTER_RATE): Float =
    (baseRate * encounterRateMultiplier).coerceIn(0.08f, 0.55f)

  fun effectiveStepEventRate(baseRate: Float = BASE_STEP_EVENT_RATE): Float =
    (baseRate + rareEventChanceBonus).coerceIn(0.05f, 0.32f)

  companion object {
    const val BASE_GRASS_ENCOUNTER_RATE: Float = 0.24f
    const val BASE_STEP_EVENT_RATE: Float = 0.12f
  }
}

object EnvironmentalEffectsEngine {

  fun evaluate(
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    environment: AdventureEnvironmentType,
  ): EnvironmentalModifiers {
    val timeRateMult =
      when (timeOfDay) {
        TimeOfDay.DAWN -> 1.05f
        TimeOfDay.DAY -> 1.00f
        TimeOfDay.DUSK -> 1.12f
        TimeOfDay.NIGHT -> 1.18f
      }
    val weatherRateMult =
      when (weather) {
        WeatherState.CLEAR -> 1.00f
        WeatherState.SUNLIGHT -> 1.04f
        WeatherState.RAIN -> 1.15f
        WeatherState.STORM -> 1.25f
        WeatherState.MIST -> 1.10f
        WeatherState.ASHFALL -> 1.14f
        WeatherState.SNOW -> 1.12f
      }
    val envRateMult =
      when (environment) {
        AdventureEnvironmentType.HIDDEN_VILLAGE -> 0.55f
        AdventureEnvironmentType.LEGENDARY_SHRINE -> 0.85f
        AdventureEnvironmentType.CAVE,
        AdventureEnvironmentType.UNDERGROUND_TUNNEL -> 1.15f
        AdventureEnvironmentType.ABANDONED_LAB -> 1.10f
        AdventureEnvironmentType.FOREST,
        AdventureEnvironmentType.MOUNTAIN,
        AdventureEnvironmentType.BEACH,
        AdventureEnvironmentType.ISLAND,
        AdventureEnvironmentType.ANCIENT_RUINS -> 1.00f
      }

    val combinedMult = (timeRateMult * weatherRateMult * envRateMult).coerceIn(0.50f, 1.65f)

    val eventBonus =
      (when (timeOfDay) {
        TimeOfDay.DAWN -> 0.02f
        TimeOfDay.DAY -> 0.00f
        TimeOfDay.DUSK -> 0.03f
        TimeOfDay.NIGHT -> 0.04f
      }) +
        (when (weather) {
          WeatherState.CLEAR -> 0.00f
          WeatherState.SUNLIGHT -> 0.01f
          WeatherState.RAIN -> 0.02f
          WeatherState.STORM -> 0.05f
          WeatherState.MIST -> 0.04f
          WeatherState.ASHFALL -> 0.03f
          WeatherState.SNOW -> 0.03f
        })

    val envBoostedTypes =
      when (environment) {
        AdventureEnvironmentType.FOREST -> listOf("grass", "bug")
        AdventureEnvironmentType.CAVE -> listOf("rock", "ground")
        AdventureEnvironmentType.MOUNTAIN -> listOf("ice", "rock", "flying")
        AdventureEnvironmentType.BEACH -> listOf("water")
        AdventureEnvironmentType.ISLAND -> listOf("water", "grass", "dragon")
        AdventureEnvironmentType.ANCIENT_RUINS -> listOf("psychic", "ghost")
        AdventureEnvironmentType.ABANDONED_LAB -> listOf("electric", "steel")
        AdventureEnvironmentType.UNDERGROUND_TUNNEL -> listOf("dark", "rock", "ghost")
        AdventureEnvironmentType.LEGENDARY_SHRINE -> listOf("fire", "psychic", "dragon")
        AdventureEnvironmentType.HIDDEN_VILLAGE -> listOf("fairy", "grass")
      }

    val boosted =
      (weather.boostedTypes + timeOfDay.boostedTypes + envBoostedTypes)
        .map { it.lowercase() }
        .toSet()

    val levelBonus =
      when {
        weather == WeatherState.STORM && timeOfDay == TimeOfDay.NIGHT -> 2
        weather == WeatherState.STORM || weather == WeatherState.ASHFALL || weather == WeatherState.SNOW -> 1
        timeOfDay == TimeOfDay.NIGHT && environment in setOf(
          AdventureEnvironmentType.ANCIENT_RUINS,
          AdventureEnvironmentType.UNDERGROUND_TUNNEL,
          AdventureEnvironmentType.ABANDONED_LAB,
        ) -> 1
        else -> 0
      }

    val visibilityNote =
      when {
        weather == WeatherState.MIST -> "Low mist conceals rare Ghost & Psychic Pokémon"
        weather == WeatherState.STORM -> "Storm surges boost Electric & Swift Swim speed"
        weather == WeatherState.RAIN -> "Rainfall empowers Water Pokémon & Swift Swim"
        weather == WeatherState.SUNLIGHT -> "Bright sun empowers Fire, Grass & Chlorophyll"
        weather == WeatherState.ASHFALL -> "Volcanic ash draws resilient Fire & Rock Pokémon"
        weather == WeatherState.SNOW -> "Alpine snowfall draws Ice & Steel Pokémon"
        timeOfDay == TimeOfDay.NIGHT -> "Nocturnal Pokémon prowl under starlight"
        timeOfDay == TimeOfDay.DAWN -> "Morning dew stirs early Grass & Flying species"
        timeOfDay == TimeOfDay.DUSK -> "Twilight attracts Psychic & Dragon wanderers"
        else -> "Calm conditions across ${environment.label.lowercase()}"
      }

    val topTypesLabel =
      weather.boostedTypes
        .take(2)
        .joinToString("/") { it.replaceFirstChar { c -> c.uppercase() } }
    val ratePct = ((combinedMult - 1f) * 100f).toInt()
    val rateTag =
      when {
        ratePct > 0 -> "+$ratePct% spawns"
        ratePct < 0 -> "$ratePct% spawns"
        else -> "Normal spawns"
      }
    val levelTag = if (levelBonus > 0) " • +$levelBonus Lv" else ""
    val summary = "$topTypesLabel boost • $rateTag$levelTag"

    return EnvironmentalModifiers(
      timeOfDay = timeOfDay,
      weather = weather,
      environment = environment,
      encounterRateMultiplier = combinedMult,
      rareEventChanceBonus = eventBonus,
      boostedTypes = boosted,
      wildLevelBonus = levelBonus,
      battleWeather = weather,
      visibilityNote = visibilityNote,
      effectSummary = summary,
    )
  }
}
