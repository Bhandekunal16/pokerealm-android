package com.example.domain.world

import android.os.Build
import com.example.domain.model.TimeOfDay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Abstraction for reading the current epoch instant and device timezone ID so production code
 * uses the Android device clock while tests can inject deterministic clocks and timezones.
 */
fun interface EpochMillisProvider {
  fun nowMillis(): Long
}

fun interface TimeZoneIdProvider {
  fun currentZoneId(): String
}

object SystemClockProviders {
  val epochMillis: EpochMillisProvider = EpochMillisProvider { System.currentTimeMillis() }

  val zoneId: TimeZoneIdProvider = TimeZoneIdProvider {
    if (canUseJavaTime()) {
      ZoneId.systemDefault().id
    } else {
      TimeZone.getDefault().id
    }
  }
}

data class GameClockState(
  val year: Int,
  val month: Int,
  val dayOfMonth: Int,
  val hour: Int,
  val minute: Int,
  val zoneId: String,
  val isPaused: Boolean = false,
) {
  val minuteOfDay: Int
    get() = (hour.coerceIn(0, 23) * 60) + minute.coerceIn(0, 59)

  val timeOfDay: TimeOfDay
    get() = TimeOfDay.fromHour(hour)

  val localDateIso: String
    get() = String.format(Locale.US, "%04d-%02d-%02d", year, month, dayOfMonth)

  val formattedTime: String
    get() = String.format(Locale.US, "%02d:%02d", hour, minute)

  val formattedClockLabel: String
    get() = "$formattedTime • ${timeOfDay.periodDisplayName()}"

  fun hasSameWallTime(other: GameClockState): Boolean =
    year == other.year &&
      month == other.month &&
      dayOfMonth == other.dayOfMonth &&
      hour == other.hour &&
      minute == other.minute &&
      zoneId == other.zoneId

  companion object {
    const val MINUTES_PER_DAY: Int = 24 * 60
    /** Legacy persistence defaults retained only for backward compatibility with older saves. */
    const val LEGACY_DEFAULT_DAY: Int = 1
    const val LEGACY_DEFAULT_MINUTE_OF_DAY: Int = 8 * 60

    fun fromEpochMillis(
      epochMillis: Long,
      zoneId: String = SystemClockProviders.zoneId.currentZoneId(),
      isPaused: Boolean = false,
    ): GameClockState {
      val safeZoneId = sanitizeZoneId(zoneId)
      return if (canUseJavaTime()) {
        val zoned = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.of(safeZoneId))
        GameClockState(
          year = zoned.year,
          month = zoned.monthValue,
          dayOfMonth = zoned.dayOfMonth,
          hour = zoned.hour,
          minute = zoned.minute,
          zoneId = zoned.zone.id,
          isPaused = isPaused,
        )
      } else {
        val tz = TimeZone.getTimeZone(safeZoneId)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = epochMillis }
        GameClockState(
          year = cal.get(Calendar.YEAR),
          month = cal.get(Calendar.MONTH) + 1,
          dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
          hour = cal.get(Calendar.HOUR_OF_DAY),
          minute = cal.get(Calendar.MINUTE),
          zoneId = tz.id,
          isPaused = isPaused,
        )
      }
    }

    private fun sanitizeZoneId(raw: String): String {
      if (raw.isBlank()) return SystemClockProviders.zoneId.currentZoneId()
      return if (canUseJavaTime()) {
        runCatching { ZoneId.of(raw).id }.getOrElse { ZoneId.systemDefault().id }
      } else {
        TimeZone.getTimeZone(raw).id
      }
    }
  }
}

fun TimeOfDay.periodDisplayName(): String =
  when (this) {
    TimeOfDay.DAWN -> "Morning"
    TimeOfDay.DAY -> "Day"
    TimeOfDay.DUSK -> "Evening"
    TimeOfDay.NIGHT -> "Night"
  }

data class ClockTickEvent(
  val previousState: GameClockState,
  val currentState: GameClockState,
) {
  val timeOfDayChanged: Boolean
    get() = previousState.timeOfDay != currentState.timeOfDay

  val dateChanged: Boolean
    get() = previousState.localDateIso != currentState.localDateIso

  val timezoneChanged: Boolean
    get() = previousState.zoneId != currentState.zoneId
}

/**
 * Centralized, lifecycle-safe real-world clock synchronized to the Android device's local date,
 * time, and timezone (including DST rules).
 *
 * Uses `java.time.Instant` / `ZonedDateTime` / `ZoneId.systemDefault()` on API 26+ and JVM tests,
 * with a timezone-aware `java.util.Calendar` fallback on API 24–25 so `minSdk = 24` runs safely
 * without extra desugaring dependencies.
 *
 * **Weather Independence:** Weather is a separate game-world system and MUST NOT consume
 * real-world clock jumps as weather countdown progression.
 *
 * **Concurrency & Duplication Guard:** Calling [start] multiple times while an active refresh job
 * exists is a safe no-op, ensuring only one background coroutine polls the device clock.
 */
class GameClockManager(
  epochMillisProvider: EpochMillisProvider = SystemClockProviders.epochMillis,
  zoneIdProvider: TimeZoneIdProvider = SystemClockProviders.zoneId,
  val refreshIntervalMs: Long = DEFAULT_REFRESH_INTERVAL_MS,
) {
  private val lock = Any()
  private var clockJob: Job? = null
  @Volatile private var timeProvider: EpochMillisProvider = epochMillisProvider
  @Volatile private var zoneProvider: TimeZoneIdProvider = zoneIdProvider

  private val _state =
    MutableStateFlow(
      readCurrentState(isPaused = false)
    )
  val state: StateFlow<GameClockState> = _state.asStateFlow()

  private val _tickEvents =
    MutableSharedFlow<ClockTickEvent>(extraBufferCapacity = 64)
  val tickEvents: SharedFlow<ClockTickEvent> = _tickEvents.asSharedFlow()

  val isRunning: Boolean
    get() = synchronized(lock) { clockJob?.isActive == true }

  /**
   * Starts periodic real-world clock refresh on [scope]. Safe to call repeatedly; if a refresh
   * job is already active, returns `false` without spawning a duplicate coroutine.
   */
  fun start(scope: CoroutineScope): Boolean {
    synchronized(lock) {
      if (clockJob?.isActive == true) return false
      val interval = refreshIntervalMs.coerceAtLeast(100L)
      clockJob =
        scope.launch {
          while (isActive) {
            delay(interval)
            if (!_state.value.isPaused) {
              refreshNow()
            }
          }
        }
    }
    refreshNow()
    return true
  }

  fun stop() {
    synchronized(lock) {
      clockJob?.cancel()
      clockJob = null
    }
  }

  fun pause() {
    synchronized(lock) {
      val current = _state.value
      if (!current.isPaused) {
        _state.value = current.copy(isPaused = true)
      }
    }
  }

  /**
   * Resumes periodic refreshes and immediately syncs with the current device clock so returning
   * from background never displays stale time.
   */
  fun resume(): GameClockState {
    synchronized(lock) {
      val current = _state.value
      if (current.isPaused) {
        _state.value = current.copy(isPaused = false)
      }
    }
    return refreshNow()
  }

  /**
   * Reads the device's current local date, time, and timezone. Updates [state] and emits a
   * [ClockTickEvent] only when the local date, hour, minute, or timezone actually changed,
   * preventing redundant Compose recompositions.
   */
  fun refreshNow(): GameClockState {
    var emittedEvent: ClockTickEvent? = null
    val result: GameClockState
    synchronized(lock) {
      val prev = _state.value
      val fresh = readCurrentState(isPaused = prev.isPaused)
      if (!prev.hasSameWallTime(fresh)) {
        _state.value = fresh
        emittedEvent = ClockTickEvent(previousState = prev, currentState = fresh)
      }
      result = _state.value
    }
    emittedEvent?.let { _tickEvents.tryEmit(it) }
    return result
  }

  /**
   * Replaces the underlying time/timezone providers for deterministic unit & Robolectric testing
   * and immediately refreshes [state].
   */
  fun setTimeSourceForTesting(
    epochMillisProvider: EpochMillisProvider,
    zoneIdProvider: TimeZoneIdProvider = this.zoneProvider,
  ): GameClockState {
    synchronized(lock) {
      this.timeProvider = epochMillisProvider
      this.zoneProvider = zoneIdProvider
    }
    return refreshNow()
  }

  fun resetTimeSourceToSystem(): GameClockState =
    setTimeSourceForTesting(
      epochMillisProvider = SystemClockProviders.epochMillis,
      zoneIdProvider = SystemClockProviders.zoneId,
    )

  private fun readCurrentState(isPaused: Boolean): GameClockState =
    GameClockState.fromEpochMillis(
      epochMillis = timeProvider.nowMillis(),
      zoneId = zoneProvider.currentZoneId(),
      isPaused = isPaused,
    )

  companion object {
    /** Refresh every 20 seconds while active (within 15–30s guidance). */
    const val DEFAULT_REFRESH_INTERVAL_MS: Long = 20_000L
  }
}

private fun canUseJavaTime(): Boolean =
  // On pure JVM tests Build.VERSION.SDK_INT is 0; on Android API 26+ java.time is built in.
  Build.VERSION.SDK_INT == 0 || Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
