package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AdventureCatalog
import com.example.data.local.PokeRealmDatabase
import com.example.data.remote.PokemonApiService
import com.example.data.repository.AdventureProgressRepositoryImpl
import com.example.data.repository.AdventureRepositoryImpl
import com.example.data.repository.GameRepository
import com.example.data.repository.PokemonCatalogRepository
import com.example.domain.model.AdventureEnvironmentType
import com.example.domain.model.AdventureProgressJsonCodec
import com.example.domain.model.ChestRarity
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.TimeOfDay
import com.example.domain.model.WeatherState
import com.example.domain.usecase.CollectTreasureUseCase
import com.example.domain.usecase.CompleteAdventureQuestUseCase
import com.example.domain.usecase.DiscoverLocationUseCase
import com.example.domain.usecase.ExploreLocationUseCase
import com.example.domain.usecase.ResolvePuzzleUseCase
import com.example.world.AdventureWorldEngine
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AdventureRobolectricTest {

  private lateinit var context: Context
  private lateinit var db: PokeRealmDatabase
  private lateinit var gameRepo: GameRepository
  private lateinit var catalogRepo: PokemonCatalogRepository
  private lateinit var adventureRepo: AdventureRepositoryImpl
  private lateinit var progressRepo: AdventureProgressRepositoryImpl
  private lateinit var discoverUseCase: DiscoverLocationUseCase
  private lateinit var exploreUseCase: ExploreLocationUseCase
  private lateinit var collectTreasureUseCase: CollectTreasureUseCase
  private lateinit var resolvePuzzleUseCase: ResolvePuzzleUseCase
  private lateinit var completeQuestUseCase: CompleteAdventureQuestUseCase

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    db =
      Room.inMemoryDatabaseBuilder(context, PokeRealmDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    val api = PokemonApiService.create()
    gameRepo = GameRepository(db, api)
    catalogRepo = PokemonCatalogRepository(db, api)
    adventureRepo = AdventureRepositoryImpl(db, catalogRepo)
    progressRepo = AdventureProgressRepositoryImpl(db)
    discoverUseCase = DiscoverLocationUseCase(adventureRepo, progressRepo, gameRepo)
    exploreUseCase = ExploreLocationUseCase(adventureRepo, progressRepo, discoverUseCase)
    collectTreasureUseCase = CollectTreasureUseCase(progressRepo, gameRepo)
    resolvePuzzleUseCase = ResolvePuzzleUseCase(adventureRepo, progressRepo, gameRepo)
    completeQuestUseCase = CompleteAdventureQuestUseCase(adventureRepo, progressRepo, gameRepo)
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `adventure catalog covers all ten environment types, multi-stage dungeons, and legendary shrines`() {
    val locations = AdventureCatalog.locations
    assertEquals(11, locations.size)

    val coveredEnvs = locations.map { it.environment }.toSet()
    assertEquals(AdventureEnvironmentType.entries.toSet(), coveredEnvs)

    // Multi-stage dungeons have stages 1/2 -> 2/2
    val crystalCavern = adventureRepo.getLocation("crystal_cavern")!!
    val abyssalTunnels = adventureRepo.getLocation("abyssal_tunnels")!!
    assertTrue(crystalCavern.isDungeon && crystalCavern.stageNumber == 1 && crystalCavern.totalStages == 2)
    assertTrue(abyssalTunnels.isDungeon && abyssalTunnels.stageNumber == 2 && abyssalTunnels.totalStages == 2)

    // Legendary shrines house #146 Moltres and #150 Mewtwo
    assertEquals(146, adventureRepo.getLocation("solaris_sanctum")?.legendarySpeciesId)
    assertEquals(150, adventureRepo.getLocation("celestial_vault")?.legendarySpeciesId)
  }

  @Test
  fun `world engine blocks secret wall and locked doors until puzzles are solved`() {
    val woods = adventureRepo.getLocation("whispering_woods")!!
    // Secret thicket tile at (2, 1)
    assertFalse(AdventureWorldEngine.isTilePassable(woods, 2, 1, ExplorationProgress()))

    val solvedProgress = ExplorationProgress(solvedPuzzleIds = setOf("puzzle_woods_secret"))
    assertTrue(AdventureWorldEngine.isTilePassable(woods, 2, 1, solvedProgress))

    val abyss = adventureRepo.getLocation("abyssal_tunnels")!!
    // Locked gate tile at (5, 4)
    assertFalse(AdventureWorldEngine.isTilePassable(abyss, 5, 4, ExplorationProgress()))
    val unlockedDoorProgress = ExplorationProgress(solvedPuzzleIds = setOf("puzzle_abyss_door"))
    assertTrue(AdventureWorldEngine.isTilePassable(abyss, 5, 4, unlockedDoorProgress))
  }

  @Test
  fun `puzzles, key gates, hidden chests, progressive unlocks, and quests persist cleanly`() =
    runTest {
      gameRepo.startNewGame("Ashwin", starterSpeciesId = 4)

      val woods = adventureRepo.getLocation("whispering_woods")!!
      val woodsPuzzle = woods.puzzles.first { it.id == "puzzle_woods_secret" }
      val hollowChest = woods.treasures.first { it.id == "treasure_woods_hollow" }

      // Secret hollow chest is gated until switch puzzle is solved
      assertTrue(collectTreasureUseCase(hollowChest).isFailure)

      val solveRes = resolvePuzzleUseCase(woodsPuzzle, trainerBadges = 0)
      assertTrue(solveRes.isSuccess)
      val progAfterSolve = progressRepo.getProgressOnce()
      assertTrue("puzzle_woods_secret" in progAfterSolve.solvedPuzzleIds)
      // Mistveil Hamlet unlocks upon solving puzzle_woods_secret
      assertTrue("mistveil_hamlet" in progAfterSolve.unlockedLocationIds)

      // Now chest can be opened and quest completed
      assertTrue(collectTreasureUseCase(hollowChest).isSuccess)
      val woodsQuest = adventureRepo.getAllQuests().first { it.id == "quest_woods_secret" }
      assertTrue(completeQuestUseCase.isQuestObjectiveMet(woodsQuest, progressRepo.getProgressOnce()))
      assertTrue(completeQuestUseCase(woodsQuest, trainerBadges = 0).isSuccess)
      assertTrue("quest_woods_secret" in progressRepo.getProgressOnce().completedQuestIds)

      // Discover Crystal Cavern, push cavern boulder, then descend to Abyssal Tunnels
      assertTrue(exploreUseCase.travelToLocation("crystal_cavern", trainerBadges = 0).isSuccess)
      val boulderPuzzle = adventureRepo.getLocation("crystal_cavern")!!.puzzles.first()
      assertTrue(resolvePuzzleUseCase(boulderPuzzle, trainerBadges = 0).isSuccess)
      assertTrue(exploreUseCase.travelToLocation("abyssal_tunnels", trainerBadges = 0).isSuccess)

      val abyss = adventureRepo.getLocation("abyssal_tunnels")!!
      val abyssDoor = abyss.puzzles.first { it.id == "puzzle_abyss_door" }
      val abyssKeyChest = abyss.treasures.first { it.id == "treasure_abyss_key" }

      // Locked door rejects without abyssal_key
      assertTrue(resolvePuzzleUseCase(abyssDoor, trainerBadges = 0).isFailure)

      // Collect key chest, then unlock door + mark hyper_potion quest reward support
      assertTrue(collectTreasureUseCase(abyssKeyChest).isSuccess)
      assertTrue("abyssal_key" in progressRepo.getProgressOnce().collectedKeys)
      assertTrue(resolvePuzzleUseCase(abyssDoor, trainerBadges = 0).isSuccess)
      // Defeating boss in Abyssal Tunnels unlocks Frostpeak Ridge
      progressRepo.markBossDefeated(
        locationId = "abyssal_tunnels",
        unlockedLocationIds = adventureRepo.evaluateUnlockedLocations(
          progressRepo.getProgressOnce().copy(defeatedBossLocationIds = setOf("abyssal_tunnels")),
          trainerBadges = 0,
        ),
      )
      assertTrue("frostpeak_ridge" in progressRepo.getProgressOnce().unlockedLocationIds)

      // Verify Hyper Potion reward template works end-to-end when claiming quest_cavern_descent
      val cavernQuest = adventureRepo.getAllQuests().first { it.id == "quest_cavern_descent" }
      val cavernRes = completeQuestUseCase(cavernQuest, trainerBadges = 0)
      assertTrue(cavernRes.isSuccess)
      val bag = gameRepo.inventory.first()
      assertTrue(bag.any { it.itemId == "hyper_potion" && it.quantity >= 2 })
    }

  @Test
  fun `legendary fallback resolution works offline when full api catalog is not yet synced`() =
    runTest {
      val moltresFallback = adventureRepo.resolveSpeciesForEncounter(146, enrichOnline = false)
      assertNotNull(moltresFallback)
      assertTrue(moltresFallback.resolvedPrimaryType.equals("fire", ignoreCase = true))

      val weatherEncounter =
        adventureRepo.pickAdventureEncounter(
          location = adventureRepo.getLocation("whispering_woods")!!,
          timeOfDay = TimeOfDay.NIGHT,
          weather = WeatherState.RAIN,
          enrichOnline = false,
        )
      assertNotNull(weatherEncounter)
    }

  @Test
  fun `adventure progress json codec round-trips all fields accurately`() {
    val sample =
      ExplorationProgress(
        currentLocationId = "aether_ruins",
        playerX = 5,
        playerY = 7,
        discoveredLocationIds = setOf("whispering_woods", "crystal_cavern", "aether_ruins"),
        unlockedLocationIds = setOf("whispering_woods", "crystal_cavern", "sunlit_cove", "aether_ruins"),
        solvedPuzzleIds = setOf("puzzle_woods_secret", "puzzle_ruins_runes"),
        collectedTreasureIds = setOf("treasure_woods_hollow"),
        collectedKeys = setOf("abyssal_key"),
        activeQuestIds = setOf("quest_legend_moltres"),
        completedQuestIds = setOf("quest_woods_secret"),
        defeatedBossLocationIds = setOf("abyssal_tunnels"),
        caughtLegendaryIds = setOf(146),
        activeCheckpointLocationId = "crystal_cavern",
        activeCheckpointX = 4,
        activeCheckpointY = 4,
        currentWeather = WeatherState.STORM,
        stepsInAdventure = 42,
        eventsTriggeredCount = 6,
      )
    val json = AdventureProgressJsonCodec.encode(sample)
    val decoded = AdventureProgressJsonCodec.decode(json)
    assertEquals(sample, decoded)
  }

  @Test
  fun `chest rarities cover all four tiers and concurrent collection grants rewards only once`() =
    runTest {
      val rarities = AdventureCatalog.locations.flatMap { it.treasures }.map { it.rarity }.toSet()
      assertEquals(ChestRarity.entries.toSet(), rarities)

      gameRepo.startNewGame("Ashwin", starterSpeciesId = 4)
      val initialCoins = gameRepo.trainerProfile.first()!!.coins
      val initialPokeBalls = gameRepo.inventory.first().first { it.itemId == "poke_ball" }.quantity

      val woods = adventureRepo.getLocation("whispering_woods")!!
      val supplyChest = woods.treasures.first { it.id == "treasure_woods_supply" }

      // Fire 4 concurrent collection attempts; Mutex + collectedTreasureIds ensures strictly 1 succeeds
      val results =
        coroutineScope {
          List(4) { async { collectTreasureUseCase(supplyChest) } }.awaitAll()
        }
      assertEquals(1, results.count { it.isSuccess })
      assertEquals(3, results.count { it.isFailure })

      val successRes = results.first { it.isSuccess }.getOrThrow()
      assertEquals("Poké Ball", successRes.itemName)
      assertEquals(3, successRes.itemQuantity)
      assertEquals(100, successRes.coinsGranted)

      val afterCoins = gameRepo.trainerProfile.first()!!.coins
      val afterPokeBalls = gameRepo.inventory.first().first { it.itemId == "poke_ball" }.quantity
      assertEquals(initialCoins + 100, afterCoins)
      assertEquals(initialPokeBalls + 3, afterPokeBalls)
    }
}
