package com.example

import com.example.data.local.AdventureCatalog
import com.example.domain.battle.AbilityEffectEngine
import com.example.domain.model.AdventureEncounterEntry
import com.example.domain.model.AdventureEnvironmentType
import com.example.domain.model.AdventureNpc
import com.example.domain.model.ChestRarity
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.NpcRole
import com.example.domain.model.TimeOfDay
import com.example.domain.model.Treasure
import com.example.domain.model.TreasureRewardType
import com.example.domain.model.WeatherState
import com.example.domain.world.AdventureEncounterEngine
import com.example.domain.world.AdventureInteractionValidator
import com.example.domain.world.EnvironmentalEffectsEngine
import com.example.domain.world.GameClockManager
import com.example.domain.world.InteractionValidationResult
import com.example.domain.world.NpcAvailability
import com.example.domain.world.NpcSchedule
import com.example.domain.world.NpcScheduleEngine
import com.example.domain.world.NpcScheduleSlot
import com.example.domain.world.WeatherEngine
import com.example.domain.world.periodDisplayName
import com.example.world.AdventureWorldEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class Phase5AdventureWorldUnitTest {

  @Test
  fun `real-world clock converts device instant to local wall time and formats HUD labels`() {
    fun epochOf(year: Int, month: Int, day: Int, hour: Int, minute: Int, zone: String = "UTC"): Long =
      java.time.ZonedDateTime.of(year, month, day, hour, minute, 0, 0, java.time.ZoneId.of(zone))
        .toInstant()
        .toEpochMilli()

    val morning = com.example.domain.world.GameClockState.fromEpochMillis(epochOf(2026, 12, 3, 5, 0), "UTC")
    assertEquals("05:00 • Morning", morning.formattedClockLabel)
    assertEquals(TimeOfDay.DAWN, morning.timeOfDay)
    assertEquals("2026-12-03", morning.localDateIso)

    val noon = com.example.domain.world.GameClockState.fromEpochMillis(epochOf(2026, 12, 3, 12, 11), "UTC")
    assertEquals("12:11 • Day", noon.formattedClockLabel)
    assertEquals(TimeOfDay.DAY, noon.timeOfDay)

    val evening = com.example.domain.world.GameClockState.fromEpochMillis(epochOf(2026, 12, 3, 18, 35), "UTC")
    assertEquals("18:35 • Evening", evening.formattedClockLabel)
    assertEquals(TimeOfDay.DUSK, evening.timeOfDay)

    val night = com.example.domain.world.GameClockState.fromEpochMillis(epochOf(2026, 12, 3, 22, 15), "UTC")
    assertEquals("22:15 • Night", night.formattedClockLabel)
    assertEquals(TimeOfDay.NIGHT, night.timeOfDay)
  }

  @Test
  fun `TimeOfDay fromHour enforces exact real-world boundaries across midnight`() {
    val expectations =
      listOf(
        0 to TimeOfDay.NIGHT,
        4 to TimeOfDay.NIGHT,
        5 to TimeOfDay.DAWN,
        11 to TimeOfDay.DAWN,
        12 to TimeOfDay.DAY,
        16 to TimeOfDay.DAY,
        17 to TimeOfDay.DUSK,
        19 to TimeOfDay.DUSK,
        20 to TimeOfDay.NIGHT,
        23 to TimeOfDay.NIGHT,
        24 to TimeOfDay.NIGHT,
        -1 to TimeOfDay.NIGHT,
      )
    for ((hour, expected) in expectations) {
      assertEquals("Unexpected TimeOfDay for hour $hour", expected, TimeOfDay.fromHour(hour))
    }

    fun stateAt(hour: Int, minute: Int) =
      com.example.domain.world.GameClockState.fromEpochMillis(
        java.time.ZonedDateTime.of(2026, 12, 3, hour, minute, 0, 0, java.time.ZoneId.of("UTC"))
          .toInstant()
          .toEpochMilli(),
        "UTC",
      )

    assertEquals(TimeOfDay.NIGHT, stateAt(4, 59).timeOfDay)
    assertEquals(TimeOfDay.DAWN, stateAt(5, 0).timeOfDay)
    assertEquals(TimeOfDay.DAWN, stateAt(11, 59).timeOfDay)
    assertEquals(TimeOfDay.DAY, stateAt(12, 0).timeOfDay)
    assertEquals(TimeOfDay.DAY, stateAt(16, 59).timeOfDay)
    assertEquals(TimeOfDay.DUSK, stateAt(17, 0).timeOfDay)
    assertEquals(TimeOfDay.DUSK, stateAt(19, 59).timeOfDay)
    assertEquals(TimeOfDay.NIGHT, stateAt(20, 0).timeOfDay)
    assertEquals(TimeOfDay.NIGHT, stateAt(23, 59).timeOfDay)
    assertEquals(TimeOfDay.NIGHT, stateAt(0, 0).timeOfDay)
  }

  @Test
  fun `game clock handles periodic refresh, pause-resume, duplicate start guard, midnight rollover, timezone change, and deduplication`() =
    runTest {
      var fakeEpoch =
        java.time.ZonedDateTime.of(2026, 12, 3, 23, 59, 0, 0, java.time.ZoneId.of("America/Los_Angeles"))
          .toInstant()
          .toEpochMilli()
      var fakeZone = "America/Los_Angeles"

      val clock =
        GameClockManager(
          epochMillisProvider = { fakeEpoch },
          zoneIdProvider = { fakeZone },
          refreshIntervalMs = 500L,
        )
      val events = mutableListOf<com.example.domain.world.ClockTickEvent>()
      val collectJob =
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) {
          clock.tickEvents.collect { events.add(it) }
        }

      assertEquals("2026-12-03", clock.state.value.localDateIso)
      assertEquals("23:59 • Night", clock.state.value.formattedClockLabel)

      // Duplicate start guard
      assertTrue(clock.start(backgroundScope))
      assertFalse(clock.start(backgroundScope))
      assertTrue(clock.isRunning)

      // Same wall-time minute emits NO redundant ClockTickEvent
      fakeEpoch += 15_000L // 23:59:15
      clock.refreshNow()
      assertTrue("Unchanged minute must not emit redundant tick event", events.isEmpty())

      // Advance fake clock across midnight -> 2026-12-04 00:00 via periodic refresh
      fakeEpoch += 60_000L // 00:00:15 next day
      advanceTimeBy(550L)
      assertEquals("2026-12-04", clock.state.value.localDateIso)
      assertEquals("00:00 • Night", clock.state.value.formattedClockLabel)
      assertEquals(1, events.size)
      assertTrue(events.last().dateChanged)
      assertFalse(events.last().timeOfDayChanged)
      assertFalse(events.last().timezoneChanged)

      // Pause suppresses periodic refresh; resume immediately syncs to jumped forward clock (12:15 Day)
      clock.pause()
      assertTrue(clock.state.value.isPaused)
      fakeEpoch =
        java.time.ZonedDateTime.of(2026, 12, 4, 12, 15, 0, 0, java.time.ZoneId.of("America/Los_Angeles"))
          .toInstant()
          .toEpochMilli()
      advanceTimeBy(2_000L)
      assertEquals("00:00 • Night", clock.state.value.formattedClockLabel)

      clock.resume()
      assertFalse(clock.state.value.isPaused)
      assertEquals("12:15 • Day", clock.state.value.formattedClockLabel)
      assertEquals(2, events.size)
      assertTrue(events.last().timeOfDayChanged)

      // Timezone change (America/Los_Angeles UTC-8 -> Asia/Tokyo UTC+9 = +17 hours -> 2026-12-05 05:15 Morning)
      fakeZone = "Asia/Tokyo"
      clock.refreshNow()
      assertEquals("Asia/Tokyo", clock.state.value.zoneId)
      assertEquals("2026-12-05", clock.state.value.localDateIso)
      assertEquals("05:15 • Morning", clock.state.value.formattedClockLabel)
      assertEquals(TimeOfDay.DAWN, clock.state.value.timeOfDay)
      assertEquals(3, events.size)
      assertTrue(events.last().timezoneChanged)
      assertTrue(events.last().dateChanged)
      assertTrue(events.last().timeOfDayChanged)

      // Backward clock jump (to 2026-12-04 18:40 Evening) applies cleanly
      fakeEpoch =
        java.time.ZonedDateTime.of(2026, 12, 4, 18, 40, 0, 0, java.time.ZoneId.of("Asia/Tokyo"))
          .toInstant()
          .toEpochMilli()
      clock.refreshNow()
      assertEquals("2026-12-04", clock.state.value.localDateIso)
      assertEquals("18:40 • Evening", clock.state.value.formattedClockLabel)
      assertEquals(TimeOfDay.DUSK, clock.state.value.timeOfDay)

      collectJob.cancel()
      clock.stop()
      assertFalse(clock.isRunning)
    }

  @Test
  fun `encounter engine strictly enforces time, weather, quest availability, determinism, and empty tables`() {
    val entries =
      listOf(
        AdventureEncounterEntry(12, 5, 7, weight = 20, allowedTimes = setOf(TimeOfDay.DAWN, TimeOfDay.DAY)),
        AdventureEncounterEntry(92, 5, 7, weight = 20, allowedTimes = setOf(TimeOfDay.NIGHT)),
        AdventureEncounterEntry(
          speciesId = 134,
          minLevel = 12,
          maxLevel = 14,
          weight = 30,
          allowedTimes = setOf(TimeOfDay.DAY),
          allowedWeathers = setOf(WeatherState.RAIN),
        ),
        AdventureEncounterEntry(
          speciesId = 133,
          minLevel = 10,
          maxLevel = 12,
          weight = 25,
          allowedTimes = setOf(TimeOfDay.DUSK),
          requiresQuestId = "quest_special",
        ),
      )

    // Nocturnal Gastly (#92) NEVER spawns during DAY
    repeat(30) { idx ->
      val picked =
        AdventureEncounterEngine.selectEncounter(
          entries = entries,
          timeOfDay = TimeOfDay.DAY,
          weather = WeatherState.CLEAR,
          random = Random(idx),
        )
      assertNotNull(picked)
      assertEquals(12, picked!!.speciesId)
    }

    // Butterfree (#12) NEVER spawns at NIGHT
    repeat(30) { idx ->
      val picked =
        AdventureEncounterEngine.selectEncounter(
          entries = entries,
          timeOfDay = TimeOfDay.NIGHT,
          weather = WeatherState.CLEAR,
          random = Random(idx + 100),
        )
      assertNotNull(picked)
      assertEquals(92, picked!!.speciesId)
    }

    // Empty / no eligible species during DUSK without required quest returns null gracefully
    val emptyResult =
      AdventureEncounterEngine.selectEncounter(
        entries = entries,
        timeOfDay = TimeOfDay.DUSK,
        weather = WeatherState.CLEAR,
        completedQuestIds = emptySet(),
        random = Random(42),
      )
    assertNull(emptyResult)

    // Completing quest unlocks DUSK Eevee (#133)
    val unlockedResult =
      AdventureEncounterEngine.selectEncounter(
        entries = entries,
        timeOfDay = TimeOfDay.DUSK,
        weather = WeatherState.CLEAR,
        completedQuestIds = setOf("quest_special"),
        random = Random(42),
      )
    assertEquals(133, unlockedResult?.speciesId)

    // Seeded determinism produces identical sequence
    val runA =
      (1..10).map {
        AdventureEncounterEngine.selectEncounter(entries, TimeOfDay.DAY, WeatherState.RAIN, random = Random(999 + it))
      }
    val runB =
      (1..10).map {
        AdventureEncounterEngine.selectEncounter(entries, TimeOfDay.DAY, WeatherState.RAIN, random = Random(999 + it))
      }
    assertEquals(runA, runB)
  }

  @Test
  fun `all 11 adventure locations have non-empty eligible encounter entries for every configured time and weather`() {
    val allLocations = AdventureCatalog.map.locations
    assertEquals(11, allLocations.size)
    assertEquals(10, allLocations.map { it.environment }.toSet().size)

    for (loc in allLocations) {
      assertTrue("Location ${loc.id} must have explicit encounterTable", loc.encounterTable.isNotEmpty())
      for (tod in TimeOfDay.entries) {
        for (weather in loc.weatherPool) {
          val eligible =
            AdventureEncounterEngine.eligibleEntriesForLocation(
              location = loc,
              timeOfDay = tod,
              weather = weather,
            )
          assertTrue(
            "Location ${loc.id} has no eligible encounters at $tod / $weather",
            eligible.isNotEmpty(),
          )
        }
      }
    }
  }

  @Test
  fun `npc schedule engine supports availability, relocation, weather shelter, badge gates, and quest safety`() {
    val woods = AdventureCatalog.map.byId("whispering_woods")!!
    val rowan = woods.npcs.first { it.id == "npc_ranger_rowan" }
    val rowanSchedule = AdventureCatalog.npcScheduleFor(rowan.id)!!
    val baseProgress = ExplorationProgress()

    // Morning: available with morning patrol override dialogue
    val dawnAvail =
      NpcScheduleEngine.evaluateAvailability(
        npc = rowan,
        locationId = "whispering_woods",
        schedule = rowanSchedule,
        timeOfDay = TimeOfDay.DAWN,
        weather = WeatherState.CLEAR,
        progress = baseProgress,
        trainerBadges = 0,
      )
    assertTrue(dawnAvail is NpcAvailability.Available)
    assertEquals("Morning Patrol", (dawnAvail as NpcAvailability.Available).statusLabel)

    // Night: relocated to mistveil_hamlet
    val nightAvail =
      NpcScheduleEngine.evaluateAvailability(
        npc = rowan,
        locationId = "whispering_woods",
        schedule = rowanSchedule,
        timeOfDay = TimeOfDay.NIGHT,
        weather = WeatherState.CLEAR,
        progress = baseProgress,
        trainerBadges = 0,
        locationNameLookup = { id -> AdventureCatalog.map.byId(id)?.name ?: id },
      )
    assertTrue(nightAvail is NpcAvailability.Relocated)
    assertEquals("mistveil_hamlet", (nightAvail as NpcAvailability.Relocated).currentLocationId)
    assertTrue(nightAvail.reason.contains("Mistveil Hamlet"))

    // Quest objective ready overrides absence so player is never soft-locked
    val readyAvail =
      NpcScheduleEngine.evaluateAvailability(
        npc = rowan,
        locationId = "whispering_woods",
        schedule = rowanSchedule,
        timeOfDay = TimeOfDay.NIGHT,
        weather = WeatherState.CLEAR,
        progress = baseProgress,
        trainerBadges = 0,
        isQuestObjectiveReady = true,
      )
    assertTrue(readyAvail is NpcAvailability.Available)

    // Badge-gated custom NPC
    val veteran = AdventureNpc("npc_vet", "Master Jin", NpcRole.GUARDIAN, 2, 2, "Hi", "Done")
    val badgeSchedule =
      NpcSchedule(
        npcId = veteran.id,
        slots = listOf(NpcScheduleSlot(locationId = "aether_ruins", minBadges = 3)),
        unavailableMessage = "Come back stronger.",
      )
    val locked =
      NpcScheduleEngine.evaluateAvailability(
        veteran, "aether_ruins", badgeSchedule, TimeOfDay.DAY, WeatherState.CLEAR, baseProgress, trainerBadges = 1
      )
    assertTrue(locked is NpcAvailability.Unavailable)
    val unlocked =
      NpcScheduleEngine.evaluateAvailability(
        veteran, "aether_ruins", badgeSchedule, TimeOfDay.DAY, WeatherState.CLEAR, baseProgress, trainerBadges = 3
      )
    assertTrue(unlocked is NpcAvailability.Available)
  }

  @Test
  fun `weather engine validates transitions, respects location pools, timers, snow ability, and safe fallbacks`() {
    val frostpeak = AdventureCatalog.map.byId("frostpeak_ridge")!!
    assertTrue(WeatherState.SNOW in frostpeak.weatherPool)
    assertEquals(2.0f, AbilityEffectEngine.speedMultiplier("Slush Rush", WeatherState.SNOW), 0.001f)
    assertEquals(1.0f, AbilityEffectEngine.speedMultiplier("Slush Rush", WeatherState.CLEAR), 0.001f)

    // Valid & invalid transitions
    assertTrue(WeatherEngine.isTransitionAllowed(WeatherState.RAIN, WeatherState.STORM))
    assertFalse(WeatherEngine.isTransitionAllowed(WeatherState.ASHFALL, WeatherState.SNOW))
    assertFalse(
      WeatherEngine.isTransitionAllowed(
        from = WeatherState.CLEAR,
        to = WeatherState.ASHFALL,
        allowedPool = frostpeak.weatherPool,
      )
    )

    // Safe fallback parsing
    assertEquals(WeatherState.CLEAR, WeatherEngine.parseOrFallback("UNKNOWN_WEATHER"))
    assertEquals(WeatherState.SNOW, WeatherEngine.parseOrFallback("snow"))

    // Countdown ticks down without changing weather until reaching 0
    val tickMid =
      WeatherEngine.advanceWeatherTimer(
        currentWeather = WeatherState.SNOW,
        remainingGameMinutes = 90,
        elapsedGameMinutes = 30,
        location = frostpeak,
        timeOfDay = TimeOfDay.NIGHT,
        random = Random(7),
      )
    assertFalse(tickMid.changed)
    assertEquals(WeatherState.SNOW, tickMid.weather)
    assertEquals(60, tickMid.durationGameMinutes)

    // When timer expires, transitions deterministically within frostpeak pool
    val expiredA =
      WeatherEngine.advanceWeatherTimer(
        currentWeather = WeatherState.SNOW,
        remainingGameMinutes = 15,
        elapsedGameMinutes = 20,
        location = frostpeak,
        timeOfDay = TimeOfDay.DAY,
        random = Random(1234),
      )
    val expiredB =
      WeatherEngine.advanceWeatherTimer(
        currentWeather = WeatherState.SNOW,
        remainingGameMinutes = 15,
        elapsedGameMinutes = 20,
        location = frostpeak,
        timeOfDay = TimeOfDay.DAY,
        random = Random(1234),
      )
    assertEquals(expiredA, expiredB)
    assertTrue(expiredA.weather in frostpeak.weatherPool)
    assertTrue(expiredA.durationGameMinutes > 0)
  }

  @Test
  fun `environmental effects compose time, weather, and environment modifiers`() {
    val calmVillage =
      EnvironmentalEffectsEngine.evaluate(
        timeOfDay = TimeOfDay.DAY,
        weather = WeatherState.CLEAR,
        environment = AdventureEnvironmentType.HIDDEN_VILLAGE,
      )
    val stormyNightCave =
      EnvironmentalEffectsEngine.evaluate(
        timeOfDay = TimeOfDay.NIGHT,
        weather = WeatherState.STORM,
        environment = AdventureEnvironmentType.CAVE,
      )
    assertTrue(stormyNightCave.encounterRateMultiplier > calmVillage.encounterRateMultiplier)
    assertTrue(stormyNightCave.effectiveGrassEncounterRate() > calmVillage.effectiveGrassEncounterRate())
    assertEquals(2, stormyNightCave.wildLevelBonus)
    assertEquals(0, calmVillage.wildLevelBonus)
    assertTrue("electric" in stormyNightCave.boostedTypes)
    assertTrue("ghost" in stormyNightCave.boostedTypes)
    assertTrue("rock" in stormyNightCave.boostedTypes)
  }

  @Test
  fun `aether ruins secret wall at 4,7 becomes passable once puzzle_ruins_runes is solved`() {
    val ruins = AdventureCatalog.map.byId("aether_ruins")!!
    val unsolved = ExplorationProgress(currentLocationId = "aether_ruins")
    assertFalse(AdventureWorldEngine.isTilePassable(ruins, 4, 7, unsolved))

    val solved = unsolved.copy(solvedPuzzleIds = setOf("puzzle_ruins_runes"))
    assertTrue(AdventureWorldEngine.isTilePassable(ruins, 4, 7, solved))
  }

  @Test
  fun `interaction validator enforces time and weather locks on treasures`() {
    val lunarChest =
      Treasure(
        id = "chest_lunar",
        locationId = "aether_ruins",
        x = 3,
        y = 3,
        name = "Lunar Coffer",
        description = "Appears under mystic mist at night.",
        rewardType = TreasureRewardType.COINS,
        rarity = ChestRarity.EPIC,
        coins = 500,
        requiredTimes = setOf(TimeOfDay.NIGHT),
        requiredWeathers = setOf(WeatherState.MIST),
      )
    val prog = ExplorationProgress()
    assertTrue(
      AdventureInteractionValidator.validateTreasureInteraction(
        lunarChest, prog, TimeOfDay.DAY, WeatherState.MIST
      ) is InteractionValidationResult.Blocked
    )
    assertTrue(
      AdventureInteractionValidator.validateTreasureInteraction(
        lunarChest, prog, TimeOfDay.NIGHT, WeatherState.CLEAR
      ) is InteractionValidationResult.Blocked
    )
    assertTrue(
      AdventureInteractionValidator.validateTreasureInteraction(
        lunarChest, prog, TimeOfDay.NIGHT, WeatherState.MIST
      ) is InteractionValidationResult.Allowed
    )
  }
}
