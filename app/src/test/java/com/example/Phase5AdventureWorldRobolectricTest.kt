package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AdventureCatalog
import com.example.data.local.PokeRealmDatabase
import com.example.data.local.SeedCatalog
import com.example.data.remote.PokemonApiService
import com.example.data.repository.AdventureProgressRepositoryImpl
import com.example.data.repository.AdventureRepositoryImpl
import com.example.data.repository.GameRepository
import com.example.data.repository.PokemonCatalogRepository
import com.example.domain.model.AdventureBattleRequest
import com.example.domain.model.AdventureProgressJsonCodec
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.TimeOfDay
import com.example.domain.model.WeatherState
import com.example.domain.usecase.TriggerAdventureEventUseCase
import com.example.ui.viewmodel.AdventureDialog
import com.example.ui.viewmodel.AdventureViewModel
import com.example.ui.viewmodel.GameViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import android.content.Intent
import com.example.domain.world.GameClockManager
import com.example.domain.world.NpcAvailability
import com.example.nativefeatures.SystemClockBroadcastObserver
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = PokeRealmApp::class)
class Phase5AdventureWorldRobolectricTest {

  private lateinit var context: Context
  private lateinit var db: PokeRealmDatabase
  private var localDirtyCallbacks = 0

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    localDirtyCallbacks = 0
    db =
      Room.inMemoryDatabaseBuilder(context, PokeRealmDatabase::class.java)
        .allowMainThreadQueries()
        .build()
  }

  @After
  fun tearDown() {
    (context as? PokeRealmApp)?.gameClockManager?.let {
      it.stop()
      it.resetTimeSourceToSystem()
    }
    db.close()
  }

  private fun epochOf(
    year: Int,
    month: Int,
    day: Int,
    hour: Int,
    minute: Int,
    zone: String = "UTC",
  ): Long = ZonedDateTime.of(year, month, day, hour, minute, 0, 0, ZoneId.of(zone)).toInstant().toEpochMilli()

  private fun pumpMainLooper(rounds: Int = 5, sleepMs: Long = 35L) {
    repeat(rounds) {
      Thread.sleep(sleepMs)
      Shadows.shadowOf(Looper.getMainLooper()).idle()
    }
  }

  @Test
  fun `MIGRATION_6_7 preserves existing v6 adventure data and backfills clock and weather defaults`() =
    runBlocking {
      val dbName = "migration_6_7_test_${UUID.randomUUID()}.db"
      val dbFile = context.getDatabasePath(dbName)
      dbFile.parentFile?.mkdirs()
      dbFile.delete()

      // First bootstrap authentic Room tables, then downgrade adventure_progress to exact v6 schema
      val bootstrap =
        Room.databaseBuilder(context, PokeRealmDatabase::class.java, dbName)
          .allowMainThreadQueries()
          .build()
      bootstrap.openHelper.writableDatabase
      bootstrap.close()

      val raw = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)
      try {
        raw.execSQL("DROP TABLE `adventure_progress`")
        raw.execSQL(
          """
          CREATE TABLE `adventure_progress` (
            `id` INTEGER NOT NULL,
            `currentLocationId` TEXT NOT NULL,
            `playerX` INTEGER NOT NULL,
            `playerY` INTEGER NOT NULL,
            `currentWeather` TEXT NOT NULL,
            `activeCheckpointLocationId` TEXT,
            `activeCheckpointX` INTEGER,
            `activeCheckpointY` INTEGER,
            `stepsInAdventure` INTEGER NOT NULL,
            `eventsTriggeredCount` INTEGER NOT NULL,
            `lastUpdatedAt` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        raw.execSQL(
          """
          INSERT INTO `adventure_progress`
          VALUES (1, 'frostpeak_ridge', 3, 4, 'MIST', 'crystal_cavern', 4, 4, 42, 7, 1700000000000)
          """.trimIndent()
        )
        raw.execSQL(
          "INSERT INTO `adventure_treasures` VALUES ('treasure_woods_supply', 'whispering_woods', NULL, 1700000000000)"
        )
        raw.version = 6
      } finally {
        raw.close()
      }

      val migrated =
        Room.databaseBuilder(context, PokeRealmDatabase::class.java, dbName)
          .addMigrations(
            PokeRealmDatabase.MIGRATION_1_2,
            PokeRealmDatabase.MIGRATION_2_3,
            PokeRealmDatabase.MIGRATION_3_4,
            PokeRealmDatabase.MIGRATION_4_5,
            PokeRealmDatabase.MIGRATION_5_6,
            PokeRealmDatabase.MIGRATION_6_7,
          )
          .allowMainThreadQueries()
          .build()

      try {
        val repo = AdventureProgressRepositoryImpl(migrated)
        val prog = repo.getProgressOnce()
        assertEquals("frostpeak_ridge", prog.currentLocationId)
        assertEquals(3, prog.playerX)
        assertEquals(4, prog.playerY)
        assertEquals(WeatherState.MIST, prog.currentWeather)
        assertEquals(42, prog.stepsInAdventure)
        assertEquals(7, prog.eventsTriggeredCount)
        assertEquals(1, prog.gameDay)
        assertEquals(480, prog.gameMinuteOfDay)
        assertEquals(180, prog.weatherRemainingMinutes)
        assertTrue("treasure_woods_supply" in prog.collectedTreasureIds)
      } finally {
        migrated.close()
        dbFile.delete()
      }
    }

  @Test
  fun `cloud JSON codec preserves backward compatibility and round-trips Phase 5 fields`() {
    val legacyJson =
      """
      {
        "currentLocationId": "sunlit_cove",
        "playerX": 2,
        "playerY": 6,
        "currentWeather": "RAIN",
        "stepsInAdventure": 19,
        "eventsTriggeredCount": 3
      }
      """.trimIndent()
    val decodedLegacy = AdventureProgressJsonCodec.decodeStrict(legacyJson).getOrThrow()
    assertEquals("sunlit_cove", decodedLegacy.currentLocationId)
    assertEquals(WeatherState.RAIN, decodedLegacy.currentWeather)
    assertEquals(1, decodedLegacy.gameDay)
    assertEquals(480, decodedLegacy.gameMinuteOfDay)
    assertEquals(180, decodedLegacy.weatherRemainingMinutes)

    val modern =
      ExplorationProgress(
        currentLocationId = "frostpeak_ridge",
        playerX = 5,
        playerY = 5,
        currentWeather = WeatherState.SNOW,
        weatherRemainingMinutes = 135,
        gameDay = 4,
        gameMinuteOfDay = 21 * 60 + 15,
        collectedTreasureIds = setOf("treasure_frost_candy"),
      )
    val roundTripped = AdventureProgressJsonCodec.decodeStrict(AdventureProgressJsonCodec.encode(modern)).getOrThrow()
    assertEquals(WeatherState.SNOW, roundTripped.currentWeather)
    assertEquals(135, roundTripped.weatherRemainingMinutes)
    assertEquals(4, roundTripped.gameDay)
    assertEquals(21 * 60 + 15, roundTripped.gameMinuteOfDay)
    assertTrue("treasure_frost_candy" in roundTripped.collectedTreasureIds)
  }

  @Test
  fun `restoreProgress does NOT mark local dirty while updateWorldClockAndWeather preserves other tables`() =
    runBlocking {
      val repo = AdventureProgressRepositoryImpl(db, onLocalProgressChanged = { localDirtyCallbacks++ })

      val cloudSnapshot =
        ExplorationProgress(
          currentLocationId = "aether_ruins",
          playerX = 4,
          playerY = 5,
          currentWeather = WeatherState.MIST,
          weatherRemainingMinutes = 95,
          gameDay = 3,
          gameMinuteOfDay = 18 * 60 + 30,
          collectedTreasureIds = setOf("treasure_ruins_relic"),
          solvedPuzzleIds = setOf("puzzle_ruins_runes"),
        )
      repo.restoreProgress(cloudSnapshot)
      assertEquals("Cloud restore MUST NOT trigger onLocalProgressChanged", 0, localDirtyCallbacks)

      val restored = repo.getProgressOnce()
      assertEquals(3, restored.gameDay)
      assertEquals(18 * 60 + 30, restored.gameMinuteOfDay)
      assertEquals(95, restored.weatherRemainingMinutes)

      // Targeted update changes clock & weather without wiping treasures or puzzles
      repo.updateWorldClockAndWeather(
        gameDay = 3,
        gameMinuteOfDay = 20 * 60,
        weather = WeatherState.STORM,
        weatherRemainingMinutes = 110,
        markDirty = true,
      )
      assertEquals(1, localDirtyCallbacks)
      val after = repo.getProgressOnce()
      assertEquals(WeatherState.STORM, after.currentWeather)
      assertEquals(20 * 60, after.gameMinuteOfDay)
      assertTrue("treasure_ruins_relic" in after.collectedTreasureIds)
      assertTrue("puzzle_ruins_runes" in after.solvedPuzzleIds)

      // No-op clock update should not trigger extra dirty callbacks
      repo.updateWorldClockAndWeather(
        gameDay = 3,
        gameMinuteOfDay = 20 * 60,
        weather = WeatherState.STORM,
        weatherRemainingMinutes = 110,
        markDirty = true,
      )
      assertEquals(1, localDirtyCallbacks)
    }

  @Test
  fun `AdventureViewModel blocks unavailable NPC at night with feedback and allows interaction during day`() =
    runBlocking {
      val app = context as PokeRealmApp
      val woods = AdventureCatalog.map.byId("whispering_woods")!!
      val rowan = woods.npcs.first { it.id == "npc_ranger_rowan" }
      app.adventureProgressRepository.restoreProgress(
        ExplorationProgress(
          currentLocationId = "whispering_woods",
          playerX = rowan.x,
          playerY = rowan.y + 1,
          currentWeather = WeatherState.CLEAR,
          gameDay = 1,
          gameMinuteOfDay = 22 * 60, // 22:00 Night -> Rowan rests at Mistveil Hamlet
        )
      )

      val vm = AdventureViewModel(app)
      pumpMainLooper()
      // 22:00 UTC Night -> Rowan rests at Mistveil Hamlet
      app.gameClockManager.setTimeSourceForTesting(
        epochMillisProvider = { epochOf(2026, 12, 3, 22, 0, "UTC") },
        zoneIdProvider = { "UTC" },
      )
      pumpMainLooper()

      val banners = mutableListOf<String>()
      val bannerJob = launch { vm.bannerEvents.collect { banners.add(it) } }
      delay(20L)

      vm.faceAndInteract(rowan.x, rowan.y, trainerBadges = 0)
      pumpMainLooper()
      delay(20L)
      assertNull("Unavailable NPC MUST NOT open dialogue at night", vm.activeDialog.value)
      assertTrue(
        "Expected banner explaining relocation/unavailability, got $banners",
        banners.any { it.contains("Rowan", ignoreCase = true) && it.contains("Mistveil", ignoreCase = true) },
      )

      // Shift device clock to Morning (06:00 UTC) -> Rowan returns on Morning Patrol
      app.gameClockManager.setTimeSourceForTesting(
        epochMillisProvider = { epochOf(2026, 12, 4, 6, 0, "UTC") },
        zoneIdProvider = { "UTC" },
      )
      pumpMainLooper()
      vm.faceAndInteract(rowan.x, rowan.y, trainerBadges = 0)
      pumpMainLooper()
      val dialog = vm.activeDialog.value as? AdventureDialog.NpcDialogue
      assertNotNull("NPC MUST open dialogue during scheduled Morning window", dialog)
      assertEquals("Morning Patrol", dialog!!.statusLabel)
      assertTrue(dialog.resolvedDialogue?.contains("morning", ignoreCase = true) == true)

      bannerJob.cancel()
      app.gameClockManager.stop()
    }

  @Test
  fun `adventure battle request carries active weather into GameViewModel BattleState`() =
    runBlocking {
      val app = context as PokeRealmApp
      app.repository.startNewGame("Tester", starterSpeciesId = 1)
      val gvm = GameViewModel(app)
      pumpMainLooper(rounds = 8, sleepMs = 40L)

      val pikachu = SeedCatalog.initialSpecies.first { it.id == 25 }
      gvm.startAdventureBattle(
        AdventureBattleRequest(
          species = pikachu,
          level = 12,
          locationId = "frostpeak_ridge",
          locationName = "Frostpeak Ridge",
          weather = WeatherState.SNOW,
        )
      )
      pumpMainLooper(rounds = 8, sleepMs = 40L)
      val battle = gvm.battleState.value
      assertNotNull(battle)
      assertEquals(WeatherState.SNOW, battle!!.weather)
    }

  @Test
  fun `TriggerAdventureEventUseCase weather shift preserves treasures and puzzles`() =
    runBlocking {
      val api = PokemonApiService.create()
      val catalogRepo = PokemonCatalogRepository(db, api)
      val advRepo = AdventureRepositoryImpl(db, catalogRepo)
      val progRepo = AdventureProgressRepositoryImpl(db)
      val gameRepo = GameRepository(db, api, catalogRepo)
      gameRepo.startNewGame("Tester", starterSpeciesId = 4)

      progRepo.restoreProgress(
        ExplorationProgress(
          currentLocationId = "whispering_woods",
          currentWeather = WeatherState.CLEAR,
          collectedTreasureIds = setOf("treasure_woods_supply"),
          solvedPuzzleIds = setOf("puzzle_woods_secret"),
        )
      )

      val useCase = TriggerAdventureEventUseCase(advRepo, progRepo, gameRepo)
      val woods = AdventureCatalog.map.byId("whispering_woods")!!
      var shifted = false
      for (seed in 0..200) {
        val out =
          useCase.rollRandomStepEvent(
            location = woods,
            timeOfDay = TimeOfDay.DAY,
            weather = WeatherState.CLEAR,
            enrichOnline = false,
            random = Random(seed),
          )
        if (out?.event?.newWeather != null) {
          shifted = true
          break
        }
      }
      assertTrue("Expected at least one deterministic WEATHER_SHIFT roll", shifted)
      val persisted = progRepo.getProgressOnce()
      assertTrue("treasure_woods_supply" in persisted.collectedTreasureIds)
      assertTrue("puzzle_woods_secret" in persisted.solvedPuzzleIds)
    }

  @Test
  fun `SystemClockBroadcastObserver refreshes on time, timezone, and date broadcasts and avoids duplicates`() {
    var fakeEpoch = epochOf(2026, 12, 3, 10, 0, "UTC")
    var fakeZone = "UTC"
    val clock = GameClockManager(epochMillisProvider = { fakeEpoch }, zoneIdProvider = { fakeZone })
    val observer = SystemClockBroadcastObserver(context, clock)

    assertTrue(observer.register())
    assertFalse("Duplicate register() must return false", observer.register())
    assertTrue(observer.isRegistered)

    // ACTION_TIME_CHANGED -> 12:11 Day
    fakeEpoch = epochOf(2026, 12, 3, 12, 11, "UTC")
    context.sendBroadcast(Intent(Intent.ACTION_TIME_CHANGED))
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals("12:11 • Day", clock.state.value.formattedClockLabel)

    // ACTION_TIMEZONE_CHANGED -> Asia/Tokyo (+9h -> 21:11 Night)
    fakeZone = "Asia/Tokyo"
    context.sendBroadcast(Intent(Intent.ACTION_TIMEZONE_CHANGED))
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals("Asia/Tokyo", clock.state.value.zoneId)
    assertEquals("21:11 • Night", clock.state.value.formattedClockLabel)

    // ACTION_DATE_CHANGED -> 2026-12-04 00:01 Night
    fakeEpoch = epochOf(2026, 12, 4, 0, 1, "Asia/Tokyo")
    context.sendBroadcast(Intent(Intent.ACTION_DATE_CHANGED))
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals("2026-12-04", clock.state.value.localDateIso)
    assertEquals("00:01 • Night", clock.state.value.formattedClockLabel)

    // Unregister stops listening and is safe to call repeatedly
    assertTrue(observer.unregister())
    assertFalse(observer.unregister())
    assertFalse(observer.isRegistered)

    fakeEpoch = epochOf(2026, 12, 4, 15, 30, "Asia/Tokyo")
    context.sendBroadcast(Intent(Intent.ACTION_TIME_CHANGED))
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals("00:01 • Night", clock.state.value.formattedClockLabel)
  }

  @Test
  fun `clock jump and timezone change keep weather independent, avoid dirty sync flag, and update NPC and encounters`() =
    runBlocking {
      val app = context as PokeRealmApp
      var fakeEpoch = epochOf(2026, 12, 3, 9, 0, "UTC") // Morning (DAWN)
      var fakeZone = "UTC"
      app.gameClockManager.setTimeSourceForTesting({ fakeEpoch }, { fakeZone })

      app.adventureProgressRepository.restoreProgress(
        ExplorationProgress(
          currentLocationId = "whispering_woods",
          playerX = 4,
          playerY = 4,
          currentWeather = WeatherState.RAIN,
          weatherRemainingMinutes = 140,
          gameDay = 3,
          gameMinuteOfDay = 540,
        )
      )
      app.preferences.markPendingCloudSync(false)
      assertFalse(app.preferences.getCurrentSettings().pendingCloudSync)

      val vm = AdventureViewModel(app)
      val npcJob = launch { vm.npcAvailabilityById.collect { } }
      val todJob = launch { vm.timeOfDay.collect { } }
      pumpMainLooper()

      assertEquals(TimeOfDay.DAWN, vm.timeOfDay.value)
      assertTrue(vm.npcAvailabilityById.value["npc_ranger_rowan"] is NpcAvailability.Available)
      val morningEncounters = vm.encounterPreviewNames.value

      // Jump forward +13 hours (22:00 UTC Night) AND change timezone to Europe/London
      fakeEpoch = epochOf(2026, 12, 3, 22, 0, "UTC")
      fakeZone = "Europe/London"
      app.gameClockManager.refreshNow()
      pumpMainLooper()

      assertEquals(TimeOfDay.NIGHT, vm.timeOfDay.value)
      assertTrue(vm.npcAvailabilityById.value["npc_ranger_rowan"] is NpcAvailability.Relocated)
      assertTrue(vm.encounterPreviewNames.value.isNotEmpty())
      // Verify Whispering Woods encounter preview reacts or stays valid for NIGHT
      assertTrue(
        morningEncounters.isNotEmpty() && vm.encounterPreviewNames.value.isNotEmpty(),
      )

      // Weather & legacy persisted clock fields MUST remain untouched, and cloud sync MUST NOT be marked dirty
      val afterClockJump = app.adventureProgressRepository.getProgressOnce()
      assertEquals(WeatherState.RAIN, afterClockJump.currentWeather)
      assertEquals(140, afterClockJump.weatherRemainingMinutes)
      assertEquals(3, afterClockJump.gameDay)
      assertEquals(540, afterClockJump.gameMinuteOfDay)
      assertFalse(
        "Real-world clock updates MUST NOT mark local progress dirty",
        app.preferences.getCurrentSettings().pendingCloudSync,
      )

      // Independent weather countdown decrements weatherRemainingMinutes while keeping legacy clock untouched
      vm.advanceWeatherCountdown(elapsedMinutes = 25)
      val afterWeatherTick = app.adventureProgressRepository.getProgressOnce()
      assertEquals(WeatherState.RAIN, afterWeatherTick.currentWeather)
      assertEquals(115, afterWeatherTick.weatherRemainingMinutes)
      assertEquals(3, afterWeatherTick.gameDay)
      assertEquals(540, afterWeatherTick.gameMinuteOfDay)

      // Pause -> device clock moves +3 hours (01:00 next day) -> resume immediately refreshes
      vm.onAppPause()
      fakeEpoch = epochOf(2026, 12, 4, 1, 0, "UTC")
      assertEquals("22:00 • Night", app.gameClockManager.state.value.formattedClockLabel)
      vm.onAppResume()
      pumpMainLooper()
      assertEquals("01:00 • Night", app.gameClockManager.state.value.formattedClockLabel)
      assertEquals("2026-12-04", app.gameClockManager.state.value.localDateIso)

      npcJob.cancel()
      todJob.cancel()
      app.gameClockManager.stop()
    }
}
