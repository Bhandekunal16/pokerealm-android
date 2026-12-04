package com.example.domain.world

import com.example.domain.model.AdventureLocation
import com.example.domain.model.TimeOfDay
import com.example.domain.model.WeatherState
import kotlin.random.Random

data class WeatherTransitionDecision(
  val weather: WeatherState,
  val durationGameMinutes: Int,
  val changed: Boolean,
)

/**
 * Centralized, deterministic weather transition engine for Adventure Mode.
 *
 * Governs allowed weather transitions, location-specific weather pools, weather duration in
 * in-game minutes, and safe fallbacks for invalid or unsupported conditions.
 */
object WeatherEngine {

  const val DEFAULT_DURATION_MINUTES: Int = 180

  /**
   * Default allowed transitions from each [WeatherState]. Self-transitions are always valid when
   * a location's weather pool contains only one state or weather persists across a cycle.
   */
  private val transitionMatrix: Map<WeatherState, Set<WeatherState>> =
    mapOf(
      WeatherState.CLEAR to setOf(
        WeatherState.CLEAR,
        WeatherState.SUNLIGHT,
        WeatherState.RAIN,
        WeatherState.MIST,
        WeatherState.SNOW,
        WeatherState.ASHFALL,
      ),
      WeatherState.SUNLIGHT to setOf(
        WeatherState.SUNLIGHT,
        WeatherState.CLEAR,
        WeatherState.RAIN,
        WeatherState.ASHFALL,
        WeatherState.MIST,
      ),
      WeatherState.RAIN to setOf(
        WeatherState.RAIN,
        WeatherState.CLEAR,
        WeatherState.STORM,
        WeatherState.MIST,
        WeatherState.SUNLIGHT,
      ),
      WeatherState.STORM to setOf(
        WeatherState.STORM,
        WeatherState.RAIN,
        WeatherState.CLEAR,
        WeatherState.MIST,
        WeatherState.SNOW,
      ),
      WeatherState.MIST to setOf(
        WeatherState.MIST,
        WeatherState.CLEAR,
        WeatherState.RAIN,
        WeatherState.STORM,
        WeatherState.SNOW,
        WeatherState.SUNLIGHT,
      ),
      WeatherState.ASHFALL to setOf(
        WeatherState.ASHFALL,
        WeatherState.SUNLIGHT,
        WeatherState.CLEAR,
      ),
      WeatherState.SNOW to setOf(
        WeatherState.SNOW,
        WeatherState.CLEAR,
        WeatherState.MIST,
        WeatherState.STORM,
      ),
    )

  /** Duration range (inclusive) in in-game minutes per weather state. */
  fun durationRangeMinutes(weather: WeatherState): IntRange =
    when (weather) {
      WeatherState.CLEAR -> 150..240
      WeatherState.SUNLIGHT -> 120..210
      WeatherState.RAIN -> 90..180
      WeatherState.STORM -> 60..120
      WeatherState.MIST -> 90..150
      WeatherState.ASHFALL -> 90..150
      WeatherState.SNOW -> 120..210
    }

  fun rollDurationMinutes(weather: WeatherState, random: Random = Random.Default): Int {
    val range = durationRangeMinutes(weather)
    return random.nextInt(range.first, range.last + 1)
  }

  /**
   * Returns true if transitioning from [from] to [to] is allowed both by the global weather
   * transition matrix and by [allowedPool] (when non-empty).
   */
  fun isTransitionAllowed(
    from: WeatherState,
    to: WeatherState,
    allowedPool: List<WeatherState> = emptyList(),
  ): Boolean {
    if (allowedPool.isNotEmpty() && to !in allowedPool) return false
    if (from == to) return true
    val allowedTargets = transitionMatrix[from].orEmpty()
    return to in allowedTargets
  }

  /**
   * Safely parses a persisted/external weather string with fallback to [fallback].
   */
  fun parseOrFallback(raw: String?, fallback: WeatherState = WeatherState.CLEAR): WeatherState {
    if (raw.isNullOrBlank()) return fallback
    return WeatherState.entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
      ?: fallback
  }

  /**
   * Normalizes [weather] so it is always valid for [location]. If [location.weatherPool] is empty,
   * returns [WeatherState.CLEAR].
   */
  fun sanitizeForLocation(weather: WeatherState, location: AdventureLocation): WeatherState {
    val pool = location.weatherPool.distinct()
    if (pool.isEmpty()) return WeatherState.CLEAR
    return if (weather in pool) weather else pool.first()
  }

  /**
   * Selects an initial weather condition when entering [location], preserving [previousWeather]
   * if it is compatible with the destination and the roll favors continuity.
   */
  fun chooseWeatherForLocation(
    location: AdventureLocation,
    previousWeather: WeatherState? = null,
    timeOfDay: TimeOfDay = TimeOfDay.DAY,
    random: Random = Random.Default,
  ): WeatherTransitionDecision {
    val pool = location.weatherPool.distinct()
    if (pool.isEmpty()) {
      return WeatherTransitionDecision(
        weather = WeatherState.CLEAR,
        durationGameMinutes = rollDurationMinutes(WeatherState.CLEAR, random),
        changed = previousWeather != null && previousWeather != WeatherState.CLEAR,
      )
    }
    if (previousWeather != null && previousWeather in pool && random.nextFloat() < 0.45f) {
      return WeatherTransitionDecision(
        weather = previousWeather,
        durationGameMinutes = rollDurationMinutes(previousWeather, random),
        changed = false,
      )
    }
    val chosen = weightedPick(pool, timeOfDay, random)
    return WeatherTransitionDecision(
      weather = chosen,
      durationGameMinutes = rollDurationMinutes(chosen, random),
      changed = previousWeather != null && previousWeather != chosen,
    )
  }

  /**
   * Advances the weather countdown by [elapsedGameMinutes]. When the remaining duration reaches 0,
   * selects the next valid weather state in [location.weatherPool] using [transitionMatrix].
   */
  fun advanceWeatherTimer(
    currentWeather: WeatherState,
    remainingGameMinutes: Int,
    elapsedGameMinutes: Int,
    location: AdventureLocation,
    timeOfDay: TimeOfDay,
    random: Random = Random.Default,
  ): WeatherTransitionDecision {
    val sanitized = sanitizeForLocation(currentWeather, location)
    if (sanitized != currentWeather) {
      return WeatherTransitionDecision(
        weather = sanitized,
        durationGameMinutes = rollDurationMinutes(sanitized, random),
        changed = true,
      )
    }
    val safeElapsed = elapsedGameMinutes.coerceAtLeast(0)
    val nextRemaining = remainingGameMinutes - safeElapsed
    if (nextRemaining > 0) {
      return WeatherTransitionDecision(
        weather = sanitized,
        durationGameMinutes = nextRemaining,
        changed = false,
      )
    }
    return nextWeather(
      currentWeather = sanitized,
      location = location,
      timeOfDay = timeOfDay,
      preferChange = true,
      random = random,
    )
  }

  /**
   * Computes the next weather state for [location] following transition rules.
   */
  fun nextWeather(
    currentWeather: WeatherState,
    location: AdventureLocation,
    timeOfDay: TimeOfDay = TimeOfDay.DAY,
    preferChange: Boolean = true,
    random: Random = Random.Default,
  ): WeatherTransitionDecision {
    val pool = location.weatherPool.distinct()
    if (pool.isEmpty()) {
      return WeatherTransitionDecision(
        weather = WeatherState.CLEAR,
        durationGameMinutes = rollDurationMinutes(WeatherState.CLEAR, random),
        changed = currentWeather != WeatherState.CLEAR,
      )
    }
    val validTargets =
      pool.filter { candidate -> isTransitionAllowed(currentWeather, candidate, pool) }
        .ifEmpty { pool }

    val candidatePool =
      if (preferChange) {
        validTargets.filter { it != currentWeather }.ifEmpty { validTargets }
      } else {
        validTargets
      }

    val picked = weightedPick(candidatePool, timeOfDay, random)
    return WeatherTransitionDecision(
      weather = picked,
      durationGameMinutes = rollDurationMinutes(picked, random),
      changed = picked != currentWeather,
    )
  }

  private fun weightedPick(
    candidates: List<WeatherState>,
    timeOfDay: TimeOfDay,
    random: Random,
  ): WeatherState {
    if (candidates.size == 1) return candidates.first()
    val weights =
      candidates.map { weather ->
        var w = 10
        when {
          timeOfDay == TimeOfDay.DAWN && weather == WeatherState.MIST -> w += 6
          timeOfDay == TimeOfDay.DAY && weather == WeatherState.SUNLIGHT -> w += 6
          timeOfDay == TimeOfDay.DAY && weather == WeatherState.CLEAR -> w += 4
          timeOfDay == TimeOfDay.DUSK && weather == WeatherState.MIST -> w += 4
          timeOfDay == TimeOfDay.NIGHT && weather == WeatherState.STORM -> w += 4
          timeOfDay == TimeOfDay.NIGHT && weather == WeatherState.SNOW -> w += 4
          timeOfDay == TimeOfDay.NIGHT && weather == WeatherState.SUNLIGHT -> w = 3
        }
        w.coerceAtLeast(1)
      }
    val total = weights.sum()
    var roll = random.nextInt(total)
    for (i in candidates.indices) {
      roll -= weights[i]
      if (roll < 0) return candidates[i]
    }
    return candidates.last()
  }
}
