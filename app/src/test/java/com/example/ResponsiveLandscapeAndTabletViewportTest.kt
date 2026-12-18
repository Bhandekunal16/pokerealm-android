package com.example

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.data.local.AdventureCatalog
import com.example.data.local.SeedCatalog
import com.example.domain.model.CatalogSyncState
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.PokedexCatalogRow
import com.example.domain.model.PokedexEntry
import com.example.domain.model.PokedexFilterState
import com.example.domain.model.TimeOfDay
import com.example.domain.model.TrainerProfile
import com.example.domain.world.GameClockState
import com.example.feature.auth.AuthUiState
import com.example.feature.auth.WelcomeAuthScreen
import com.example.feature.profile.SyncConflictDialog
import com.example.ui.components.HealingSanctuaryDialog
import com.example.ui.components.NatureBiome
import com.example.ui.components.PokemonInfoDialog
import com.example.ui.screens.AdventureExploreView
import com.example.ui.screens.AdventureWorldMapScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.HouseInteriorScreen
import com.example.ui.screens.PokedexScreen
import com.example.ui.screens.PvpBattleScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WorldExploreScreen
import com.example.ui.theme.PokeRealmTheme
import com.example.ui.viewmodel.PvpUiState
import com.example.world.PlayerCharacterState
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w667dp-h375dp-xxhdpi", application = PokeRealmApp::class)
class ResponsiveLandscapeAndTabletViewportTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `SplashScreen and WelcomeAuthScreen render two-column landscape cleanly on 667x375`() {
    composeTestRule.mainClock.autoAdvance = false
    var step by mutableIntStateOf(0)

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        if (step == 0) {
          SplashScreen(
            hasSavedGame = true,
            trainerProfile = TrainerProfile(name = "RowdyHero", badges = 2, pokemonCaught = 26, coins = 2806),
            isOnline = true,
            isSyncing = false,
            onContinue = {},
            onStartNew = {},
          )
        } else {
          WelcomeAuthScreen(
            uiState = AuthUiState(),
            isOnline = true,
            onGoogleSignIn = {},
            onPlayAsGuest = {},
            onDismissError = {},
          )
        }
      }
    }
    composeTestRule.mainClock.advanceTimeBy(150L)

    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithText("PokéRealm"),
    )
    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithTag("continue_adventure_button"),
    )

    step = 1
    composeTestRule.mainClock.advanceTimeBy(150L)
    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithText("Play as Guest", substring = true),
    )
  }

  @Test
  fun `Modals keep header, body, and pinned footer inside 667x375 short landscape`() {
    val mon = ResponsiveTestFixtures.sampleOwned(speciesId = 6, uid = 8L)
    val species = SeedCatalog.initialSpecies.first { it.id == 6 }
    var step by mutableIntStateOf(0)

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = step != 1) {
        when (step) {
          0 ->
            SyncConflictDialog(
              conflict = ResponsiveTestFixtures.sampleConflict(),
              onChooseResolution = {},
            )
          1 ->
            HealingSanctuaryDialog(
              title = "Healing Sanctuary",
              subtitle = "Verdant Meadow Center",
              message = "Your Pokémon have been restored to full health!",
              confirmLabel = "Back to Adventure",
              testTagPrefix = "heal_short",
              onDismiss = {},
            )
          else ->
            PokemonInfoDialog(
              mon = mon,
              species = species,
              onDismiss = {},
              onEvolveNow = {},
              onTransfer = {},
            )
        }
      }
    }
    composeTestRule.waitForIdle()
    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithTag("conflict_use_cloud_button"),
    )
    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithTag("conflict_upload_local_button"),
    )

    step = 1
    composeTestRule.waitForIdle()
    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithTag("heal_short_confirm_button"),
    )

    step = 2
    composeTestRule.waitForIdle()
    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithTag("close_pokemon_info_button"),
    )
  }

  @Test
  fun `Battle, PvP, and HouseInterior adapt to two-pane layout on 667x375 landscape`() {
    val mon = ResponsiveTestFixtures.sampleOwned(speciesId = 4, uid = 3L)
    var step by mutableIntStateOf(0)

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = step != 1) {
        when (step) {
          0 ->
            BattleScreen(
              battle = ResponsiveTestFixtures.sampleBattle(),
              party = listOf(mon),
              inventory = SeedCatalog.initialInventory,
              onSelectSubMenu = {},
              onUseMove = {},
              onThrowBall = {},
              onUsePotion = {},
              onSwitchPokemon = {},
              onRun = {},
              onFinishBattle = {},
            )
          1 ->
            PvpBattleScreen(
              uiState = PvpUiState(room = ResponsiveTestFixtures.samplePvpRoom()),
              currentUid = "host-1",
              isAuthBusy = false,
              trainerName = "Ashwin",
              party = listOf(mon),
              onSignInWithGoogle = {},
              onJoinCodeChanged = {},
              onCreateRoom = {},
              onJoinRoom = {},
              onSubmitMove = {},
              onSubmitSwitch = {},
              onCancelWaitingRoom = {},
              onForfeitBattle = {},
              onLeaveRoomToLobby = {},
              onClearError = {},
              onClose = {},
            )
          else ->
            HouseInteriorScreen(
              title = "Trainer House",
              subtitle = "Whispering Woods",
              biome = NatureBiome.LUSH_FOREST,
              trainerName = "Ashwin",
              party = listOf(mon),
              badges = 2,
              snackbarHostState = SnackbarHostState(),
              onRestAndHeal = {},
              onShowMessage = {},
              onExit = {},
            )
        }
      }
    }
    composeTestRule.waitForIdle()
    ResponsiveTestFixtures.assertContainedInRoot(composeTestRule, composeTestRule.onNodeWithTag("trainer_roster_indicator"))
    ResponsiveTestFixtures.assertContainedInRoot(composeTestRule, composeTestRule.onNodeWithTag("battle_fight_button"))

    step = 1
    composeTestRule.waitForIdle()
    assertTrue(composeTestRule.onAllNodesWithTag("pvp_roster_dots").fetchSemanticsNodes().isNotEmpty())
    ResponsiveTestFixtures.assertContainedInRoot(composeTestRule, composeTestRule.onNodeWithTag("pvp_forfeit_button"))

    step = 2
    composeTestRule.waitForIdle()
    ResponsiveTestFixtures.assertContainedInRoot(composeTestRule, composeTestRule.onNodeWithTag("house_interior_canvas"))
    ResponsiveTestFixtures.assertContainedInRoot(composeTestRule, composeTestRule.onNodeWithTag("house_interact_button"))
  }

  @Test
  @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi", application = PokeRealmApp::class)
  fun `World, Adventure, and WorldMap fit modern 844x390 phone landscape`() {
    composeTestRule.mainClock.autoAdvance = false
    val lead = ResponsiveTestFixtures.sampleOwned(speciesId = 25, uid = 1L)
    val location = AdventureCatalog.map.byId("whispering_woods")!!
    val epoch = ZonedDateTime.of(2026, 12, 18, 12, 15, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
    val clockState = GameClockState.fromEpochMillis(epoch, "UTC")
    var step by mutableIntStateOf(0)

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = step != 2) {
        when (step) {
          0 ->
            WorldExploreScreen(
              trainer = TrainerProfile(name = "RowdyHero", badges = 2),
              party = listOf(lead),
              characterState = PlayerCharacterState(),
              nearbyInteraction = null,
              isOnline = true,
              isSyncing = false,
              immersiveMode = true,
              onMove = { _, _ -> },
              onStopMoving = {},
              onInteract = {},
              onTapInteractiveTile = { _, _ -> },
              onSearchGrass = {},
              onSwitchZone = {},
              onOpenMart = {},
              onOpenSettings = {},
              onToggleImmersive = {},
              onChallengeBoss = {},
            )
          1 ->
            AdventureExploreView(
              trainer = TrainerProfile(name = "RowdyHero", coins = 2806, badges = 2),
              party = listOf(lead),
              location = location,
              totalLocationsCount = AdventureCatalog.map.locations.size,
              hasClaimableQuest = true,
              progress = ExplorationProgress(currentLocationId = location.id),
              timeOfDay = TimeOfDay.DAY,
              clockState = clockState,
              characterState = PlayerCharacterState(),
              nearbyInteraction = null,
              isOnline = true,
              isSyncing = false,
              immersiveMode = true,
              onMove = { _, _ -> },
              onStopMoving = {},
              onInteract = {},
              onTapTile = { _, _ -> },
              onSearchArea = {},
              onOpenWorldMap = {},
              onOpenQuestLog = {},
              onRefreshClock = {},
              onOpenMart = {},
              onOpenSettings = {},
              onToggleImmersive = {},
            )
          else ->
            AdventureWorldMapScreen(
              locations = AdventureCatalog.map.locations,
              progress = ExplorationProgress(currentLocationId = location.id, discoveredLocationIds = setOf(location.id)),
              trainerBadges = 2,
              isLocationUnlocked = { true },
              onFastTravel = {},
              onBack = {},
            )
        }
      }
    }
    composeTestRule.mainClock.advanceTimeBy(150L)
    ResponsiveTestFixtures.assertContainedInRoot(composeTestRule, composeTestRule.onNodeWithTag("world_map_canvas"))
    ResponsiveTestFixtures.assertContainedInRoot(composeTestRule, composeTestRule.onNodeWithTag("world_compact_zone_pill"))

    step = 1
    composeTestRule.mainClock.advanceTimeBy(150L)
    ResponsiveTestFixtures.assertContainedInRoot(composeTestRule, composeTestRule.onNodeWithTag("adventure_map_canvas"))
    ResponsiveTestFixtures.assertContainedInRoot(composeTestRule, composeTestRule.onNodeWithTag("time_of_day_chip"))

    step = 2
    composeTestRule.mainClock.advanceTimeBy(150L)
    composeTestRule.onNodeWithTag("map_canvas_node_${location.id}")
      .assertIsDisplayed()
      .assertHeightIsAtLeast(48.dp)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w1280dp-h800dp-xhdpi", application = PokeRealmApp::class)
  fun `Tablet 1280x800 renders Pokedex List-Detail and two-pane Battle cleanly`() {
    val charmander = SeedCatalog.initialSpecies.first { it.id == 4 }
    val pagingFlow = flowOf(PagingData.from(listOf(PokedexCatalogRow(charmander, seen = true, caught = true))))
    val mon = ResponsiveTestFixtures.sampleOwned(speciesId = 4, uid = 9L)
    var step by mutableIntStateOf(0)

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = step == 1) {
        if (step == 0) {
          val paged = pagingFlow.collectAsLazyPagingItems()
          PokedexScreen(
            pagedItems = paged,
            entries = mapOf(4 to PokedexEntry(4, seen = true, caught = true)),
            filterState = PokedexFilterState(),
            catalogSyncState = CatalogSyncState(syncedListCount = 1, totalApiCount = 151),
            selectedSpecies = charmander,
            isOnline = true,
            onQueryChange = {},
            onToggleTypeFilter = {},
            onSelectDiscoveryFilter = {},
            onCycleSortOrder = {},
            onSelectSpecies = {},
            onRefreshSpeciesDetail = {},
            onCloseDetail = {},
            onSyncFullCatalog = {},
          )
        } else {
          BattleScreen(
            battle = ResponsiveTestFixtures.sampleBattle(),
            party = listOf(mon),
            inventory = SeedCatalog.initialInventory,
            onSelectSubMenu = {},
            onUseMove = {},
            onThrowBall = {},
            onUsePotion = {},
            onSwitchPokemon = {},
            onRun = {},
            onFinishBattle = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    ResponsiveTestFixtures.assertContainedInRoot(composeTestRule, composeTestRule.onNodeWithTag("pokedex_detail_pane"))

    step = 1
    composeTestRule.waitForIdle()
    ResponsiveTestFixtures.assertContainedInRoot(composeTestRule, composeTestRule.onNodeWithTag("battle_fight_button"))
  }
}
