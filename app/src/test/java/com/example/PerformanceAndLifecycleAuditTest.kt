package com.example

import android.app.Activity
import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AdventureCatalog
import com.example.data.local.PokedexEntryEntity
import com.example.data.local.PokeRealmDatabase
import com.example.data.remote.PokemonApiService
import com.example.data.repository.GameRepository
import com.example.data.repository.PokemonCatalogRepository
import com.example.domain.model.AdventurePuzzle
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.PokedexEntry
import com.example.domain.model.PuzzleType
import com.example.domain.model.StarterCatalogConfig
import com.example.domain.world.GameClockManager
import com.example.nativefeatures.SoundEngine
import com.example.nativefeatures.SystemClockBroadcastObserver
import com.example.ui.viewmodel.AdventureViewModel
import com.example.ui.viewmodel.AppStage
import com.example.ui.viewmodel.GameTab
import com.example.ui.viewmodel.GameViewModel
import com.example.world.AdventureWorldEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.lang.ref.WeakReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = PokeRealmApp::class)
class PerformanceAndLifecycleAuditTest {

  private lateinit var context: Context
  private lateinit var db: PokeRealmDatabase

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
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

  private fun pumpMainLooper(rounds: Int = 5, sleepMs: Long = 25L) {
    repeat(rounds) {
      Thread.sleep(sleepMs)
      Shadows.shadowOf(Looper.getMainLooper()).idle()
    }
  }

  @Test
  fun `SystemClockBroadcastObserver holds applicationContext instead of Activity reference`() {
    val controller = Robolectric.buildActivity(Activity::class.java).setup()
    var activityRef: WeakReference<Activity>?
    val observer =
      run {
        val act = controller.get()
        activityRef = WeakReference(act)
        SystemClockBroadcastObserver(act, GameClockManager())
      }
    assertTrue(observer.register())
    assertFalse("Duplicate register() must return false", observer.register())

    val heldContextField = SystemClockBroadcastObserver::class.java.getDeclaredField("appContext")
    heldContextField.isAccessible = true
    val heldContext = heldContextField.get(observer) as Context
    assertFalse("Observer must not hold an Activity instance", heldContext is Activity)
    assertSame(context.applicationContext, heldContext)

    assertTrue(observer.unregister())
    assertFalse("Duplicate unregister() must return false", observer.unregister())
    controller.pause().stop().destroy()
    assertNotNull(activityRef)
  }

  @Test
  fun `GameClockManager deduplicates start calls and transitions cleanly on pause resume stop`() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    var fakeMillis = 1_764_756_000_000L
    val manager =
      GameClockManager(
        epochMillisProvider = { fakeMillis },
        zoneIdProvider = { "UTC" },
        refreshIntervalMs = 5_000L,
      )

    assertTrue(manager.start(scope))
    assertTrue(manager.isRunning)
    assertFalse("Second start() while active must be ignored", manager.start(scope))

    manager.pause()
    assertTrue(manager.state.value.isPaused)

    fakeMillis += 3_600_000L
    val resumed = manager.resume()
    assertFalse(resumed.isPaused)
    assertFalse(manager.state.value.isPaused)

    manager.stop()
    assertFalse(manager.isRunning)
    scope.cancel()
  }

  @Test
  fun `AdventureLocation spatial indices match linear scan across all locations and preserve equality`() {
    val locations = AdventureCatalog.locations
    assertTrue("Expected non-empty AdventureCatalog locations", locations.isNotEmpty())

    for (location in locations) {
      val copyBefore = location.copy()

      for (y in location.grid.indices) {
        for (x in location.grid[y].indices) {
          assertEquals(
            "NPC mismatch at ${location.id} ($x,$y)",
            location.npcs.firstOrNull { it.x == x && it.y == y },
            location.findNpcAt(x, y),
          )
          assertEquals(
            "Treasure mismatch at ${location.id} ($x,$y)",
            location.treasures.firstOrNull { it.x == x && it.y == y },
            location.findTreasureAt(x, y),
          )
          assertEquals(
            "Portal mismatch at ${location.id} ($x,$y)",
            location.portals.firstOrNull { it.x == x && it.y == y },
            location.findPortalAt(x, y),
          )
          assertEquals(
            "Sign mismatch at ${location.id} ($x,$y)",
            location.signs.firstOrNull { it.x == x && it.y == y },
            location.findSignAt(x, y),
          )
          assertEquals(
            "Puzzle trigger mismatch at ${location.id} ($x,$y)",
            location.puzzles.firstOrNull { it.triggerX == x && it.triggerY == y },
            location.findPuzzleByTrigger(x, y),
          )
          assertEquals(
            "Puzzle target mismatch at ${location.id} ($x,$y)",
            location.puzzles.firstOrNull { it.targetX == x && it.targetY == y },
            location.findPuzzleByTarget(x, y),
          )
          assertEquals(
            "Puzzle affecting-tile mismatch at ${location.id} ($x,$y)",
            location.puzzles.firstOrNull { p ->
              (p.targetX == x && p.targetY == y) ||
                (p.triggerX == x && p.triggerY == y) ||
                (x to y) in p.extraTargetCoords
            },
            AdventureWorldEngine.findPuzzleAffectingTile(location, x, y),
          )
        }
      }

      // Verify lazy index initialization never alters structural equality/hashCode
      assertEquals(copyBefore, location)
      assertEquals(copyBefore.hashCode(), location.hashCode())
    }

    // Explicitly verify extraTargetCoords lookup on a synthetic puzzle location
    val extraPuzzle =
      AdventurePuzzle(
        id = "test_extra_puzzle",
        locationId = locations.first().id,
        title = "Twin Gate",
        description = "Multi-tile puzzle target",
        puzzleType = PuzzleType.KEY_DOOR,
        triggerX = 1,
        triggerY = 1,
        targetX = 2,
        targetY = 2,
        hint = "Use key",
        rewardSummary = "Opens twin passage",
        extraTargetCoords = listOf(3 to 2, 4 to 2),
      )
    val customLoc = locations.first().copy(puzzles = listOf(extraPuzzle))
    assertSame(extraPuzzle, AdventureWorldEngine.findPuzzleAffectingTile(customLoc, 3, 2))
    assertSame(extraPuzzle, AdventureWorldEngine.findPuzzleAffectingTile(customLoc, 4, 2))
    assertNull(AdventureWorldEngine.findPuzzleAffectingTile(customLoc, 5, 5))
  }

  @Test
  fun `GameViewModel onAuthSessionKeyChanged preserves gameplay on recreation and resets on switch or signout`() {
    val app = context as PokeRealmApp
    val vm = GameViewModel(app)

    vm.onAuthSessionKeyChanged("user-alpha")
    assertEquals(AppStage.SPLASH, vm.appStage.value)

    // Simulate switching to the Bag tab during gameplay
    vm.selectTab(GameTab.BAG)
    vm.onAuthSessionKeyChanged("user-alpha")
    assertEquals(
      "Same auth session key after Activity recreation must preserve current tab",
      GameTab.BAG,
      vm.currentTab.value,
    )

    // Account switch resets navigation cleanly to Splash / World
    vm.onAuthSessionKeyChanged("user-beta")
    assertEquals(AppStage.SPLASH, vm.appStage.value)
    assertEquals(GameTab.WORLD, vm.currentTab.value)

    // Sign out clears session key so re-signing into the previous user resets to Splash
    vm.selectTab(GameTab.PARTY)
    vm.clearAuthSessionKey()
    vm.onAuthSessionKeyChanged("user-beta")
    assertEquals(AppStage.SPLASH, vm.appStage.value)
    assertEquals(GameTab.WORLD, vm.currentTab.value)

    // Pause/resume lifecycle hooks execute safely without throwing
    vm.onAppPause()
    vm.onAppResume()
  }

  @Test
  fun `GameRepository observeRelevantSpecies scopes rows and restoreFromSnapshot writes batch atomically`() =
    runBlocking {
      val catalogRepo = PokemonCatalogRepository(db, PokemonApiService.create())
      val repo = GameRepository(db, PokemonApiService.create(), catalogRepo)
      repo.ensureSeeded()

      val ownedIdsFlow = MutableStateFlow(setOf(25))
      val relevant = repo.observeRelevantSpecies(ownedIdsFlow).first()
      val ids = relevant.map { it.id }.toSet()
      assertTrue(
        "Scoped species query must contain all default starter IDs",
        StarterCatalogConfig.defaultStarterIds.all { it in ids },
      )
      assertTrue("Scoped species query must include owned species ID 25", 25 in ids)

      repo.startNewGame("AuditTrainer", starterSpeciesId = 4)
      db.pokedexDao().upsertEntries(
        listOf(
          PokedexEntryEntity.fromDomain(PokedexEntry(speciesId = 1, seen = true, caught = false)),
          PokedexEntryEntity.fromDomain(PokedexEntry(speciesId = 25, seen = true, caught = true)),
        )
      )
      val snapshot = repo.getFullLocalSnapshot()
      assertNotNull(snapshot)

      repo.clearUserProgress()
      assertFalse(repo.hasActiveSave())
      assertTrue(repo.pokedexEntries.first().isEmpty())

      repo.restoreFromSnapshot(snapshot!!)
      val restoredEntries = repo.pokedexEntries.first()
      assertTrue(restoredEntries.size >= 3)
      assertTrue(restoredEntries[25]?.caught == true)
      assertEquals("AuditTrainer", repo.trainerProfile.first()?.name)

      repo.clearUserProgress()
      assertFalse(repo.hasActiveSave())
      assertTrue(repo.pokedexEntries.first().isEmpty())
    }

  @Test
  fun `AdventureViewModel steps do not reset NPC schedule or weather and pause-resume controls clock`() =
    runBlocking {
      val app = context as PokeRealmApp
      val progRepo = app.adventureProgressRepository
      progRepo.restoreProgress(
        ExplorationProgress(
          currentLocationId = "whispering_woods",
          playerX = 4,
          playerY = 4,
          stepsInAdventure = 0,
        )
      )

      val vm = AdventureViewModel(app)
      val npcJob = launch { vm.npcAvailabilityById.collect { } }
      pumpMainLooper()

      val initialNpcMap = vm.npcAvailabilityById.value
      vm.onAppPause()
      assertTrue(app.gameClockManager.state.value.isPaused)

      vm.onAppResume()
      assertFalse(app.gameClockManager.state.value.isPaused)

      // Move 1 step inside location without changing quest/weather state
      vm.movePlayer(dx = 1, dy = 0, trainerBadges = 0, hasAlivePartyMember = false)
      pumpMainLooper()
      assertSame(initialNpcMap, vm.npcAvailabilityById.value)

      npcJob.cancel()
      app.gameClockManager.stop()
    }

  @Test
  fun `SoundEngine handles mute pause resume and battle mode safely without throwing`() {
    val engine = SoundEngine()
    engine.updateSettings(bgm = true, sfx = true, vol = 0f)
    engine.playStep()
    engine.playEncounter()
    engine.playAttack(superEffective = true)
    engine.onAppPause()
    engine.setBattleMode(true)
    engine.onAppResume()
    engine.updateSettings(bgm = false, sfx = false, vol = 0.5f)
  }
}
