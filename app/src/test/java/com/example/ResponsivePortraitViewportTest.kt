package com.example

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.data.local.AdventureCatalog
import com.example.data.local.SeedCatalog
import com.example.domain.model.AuthSessionState
import com.example.domain.model.CatalogSyncState
import com.example.domain.model.CloudSyncStatus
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
import com.example.ui.components.PokemonTransferFlowDialog
import com.example.ui.screens.AdventureExploreView
import com.example.ui.screens.AdventureWorldMapScreen
import com.example.ui.screens.BagScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.HouseInteriorScreen
import com.example.ui.screens.PartyScreen
import com.example.ui.screens.PokedexScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TrainerProfileScreen
import com.example.ui.screens.WorldExploreScreen
import com.example.ui.theme.PokeRealmTheme
import com.example.ui.viewmodel.PokemonTransferUiState
import com.example.world.PlayerCharacterState
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h568dp-mdpi", application = PokeRealmApp::class)
class ResponsivePortraitViewportTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `SplashScreen fits narrow 320x568 portrait with clickable buttons`() {
    composeTestRule.mainClock.autoAdvance = false
    var continued = false

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        SplashScreen(
          hasSavedGame = true,
          trainerProfile = TrainerProfile(name = "RowdyHero", badges = 2, pokemonCaught = 26, coins = 2806),
          isOnline = true,
          isSyncing = false,
          onContinue = { continued = true },
          onStartNew = {},
        )
      }
    }
    composeTestRule.mainClock.advanceTimeBy(150L)

    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithTag("continue_adventure_button"),
    )
    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithTag("start_new_journey_button"),
    )
    composeTestRule.onNodeWithTag("continue_adventure_button").performClick()
    assertTrue(continued)
  }

  @Test
  fun `WelcomeAuthScreen fits 320x568 portrait and keeps guest CTA accessible`() {
    var guestClicked = false
    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        WelcomeAuthScreen(
          uiState = AuthUiState(),
          isOnline = true,
          onGoogleSignIn = {},
          onPlayAsGuest = { guestClicked = true },
          onDismissError = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithText("Play as Guest", substring = true),
    )
    composeTestRule.onNodeWithText("Play as Guest", substring = true).performClick()
    assertTrue(guestClicked)
  }

  @Test
  fun `SyncConflictDialog pins actions cleanly on narrow 320x568 portrait`() {
    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        SyncConflictDialog(
          conflict = ResponsiveTestFixtures.sampleConflict(),
          onChooseResolution = {},
        )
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
  }

  @Test
  fun `HealingSanctuaryDialog and TransferConfirmationDialog fit 320x568 portrait`() {
    val target = ResponsiveTestFixtures.sampleOwned(speciesId = 25, uid = 2L, inParty = false)
    val dup = ResponsiveTestFixtures.sampleOwned(speciesId = 25, uid = 3L, inParty = true)
    var step by mutableIntStateOf(0)

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = step == 1) {
        if (step == 0) {
          HealingSanctuaryDialog(
            title = "Healing Sanctuary",
            subtitle = "Verdant Meadow Center",
            message = "Your Pokémon have been restored to full health!",
            confirmLabel = "Back to Adventure",
            testTagPrefix = "heal_test",
            onDismiss = {},
          )
        } else {
          PokemonTransferFlowDialog(
            state =
              PokemonTransferUiState.Confirm(
                target = target,
                duplicates = listOf(dup),
                selectedRecipientUid = dup.uid,
                xpReward = 120,
              ),
            onSelectRecipient = {},
            onConfirmTransfer = {},
            onDismiss = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithTag("heal_test_confirm_button"),
    )

    step = 1
    composeTestRule.waitForIdle()
    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithTag("confirm_transfer_button"),
    )
    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithTag("cancel_transfer_button"),
    )
  }

  @Test
  fun `PokemonInfoDialog fits 320x568 portrait with large fontScale`() {
    val mon = ResponsiveTestFixtures.sampleOwned(speciesId = 6, uid = 4L)
    val species = SeedCatalog.initialSpecies.first { it.id == 6 }
    composeTestRule.setContent {
      val current = LocalDensity.current
      CompositionLocalProvider(LocalDensity provides Density(current.density, fontScale = 1.3f)) {
        PokeRealmTheme(darkTheme = true) {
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
      composeTestRule.onNodeWithTag("close_pokemon_info_button"),
    )
    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithTag("transfer_pokemon_info_button"),
    )
  }

  @Test
  @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi", application = PokeRealmApp::class)
  fun `BattleScreen and HouseInteriorScreen fit 360x640 portrait without overflow`() {
    val mon = ResponsiveTestFixtures.sampleOwned(speciesId = 4, uid = 10L)
    var step by mutableIntStateOf(0)

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = step == 0) {
        if (step == 0) {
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
        } else {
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

    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithTag("trainer_roster_indicator"),
    )
    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithTag("battle_fight_button"),
    )

    step = 1
    composeTestRule.waitForIdle()
    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithTag("house_interior_canvas"),
    )
    ResponsiveTestFixtures.assertContainedInRoot(
      composeTestRule,
      composeTestRule.onNodeWithTag("house_exit_button"),
    )
  }

  @Test
  @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi", application = PokeRealmApp::class)
  fun `World, Adventure, Party, Bag, Trainer, Pokedex, and WorldMap fit 390x844 portrait`() {
    composeTestRule.mainClock.autoAdvance = false
    val lead = ResponsiveTestFixtures.sampleOwned(speciesId = 25, uid = 1L)
    val location = AdventureCatalog.map.byId("whispering_woods")!!
    val epoch = ZonedDateTime.of(2026, 12, 18, 12, 15, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
    val clockState = GameClockState.fromEpochMillis(epoch, "UTC")
    val charmander = SeedCatalog.initialSpecies.first { it.id == 4 }
    val pagingFlow = flowOf(PagingData.from(listOf(PokedexCatalogRow(charmander, seen = true, caught = true))))
    var step by mutableIntStateOf(0)

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = step in listOf(0, 1, 4, 5)) {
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
          2 -> {
            val paged = pagingFlow.collectAsLazyPagingItems()
            PokedexScreen(
              pagedItems = paged,
              entries = mapOf(4 to PokedexEntry(4, seen = true, caught = true)),
              filterState = PokedexFilterState(),
              catalogSyncState = CatalogSyncState(syncedListCount = 1, totalApiCount = 151),
              selectedSpecies = null,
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
          }
          3 ->
            AdventureWorldMapScreen(
              locations = AdventureCatalog.map.locations,
              progress = ExplorationProgress(currentLocationId = location.id, discoveredLocationIds = setOf(location.id)),
              trainerBadges = 2,
              isLocationUnlocked = { true },
              onFastTravel = {},
              onBack = {},
            )
          4 ->
            PartyScreen(
              party = listOf(lead),
              allOwned = listOf(lead),
              speciesCatalog = SeedCatalog.initialSpecies,
              inventory = SeedCatalog.initialInventory,
              onSetLead = {},
              onToggleParty = {},
              onUseItemOnPokemon = { _, _ -> },
            )
          5 ->
            BagScreen(
              inventory = SeedCatalog.initialInventory,
              party = listOf(lead),
              trainerCoins = 2806,
              onOpenMart = {},
              onUseItemOnPokemon = { _, _ -> },
            )
          else ->
            TrainerProfileScreen(
              trainer = TrainerProfile(name = "RowdyHero", coins = 2806, badges = 2),
              partyCount = 1,
              totalOwned = 1,
              sessionState = AuthSessionState.Guest,
              syncStatus = CloudSyncStatus.Idle,
              isOnline = true,
              isAuthBusy = false,
              onSaveGame = {},
              onOpenSettings = {},
              onStartNewGame = {},
              onSyncNow = {},
              onLinkGoogle = {},
              onRequestLogout = {},
              onRequestDeleteAccount = {},
              onOpenPvpBattle = {},
            )
        }
      }
    }

    composeTestRule.mainClock.advanceTimeBy(150L)
    ResponsiveTestFixtures.assertContainedInRoot(composeTestRule, composeTestRule.onNodeWithTag("world_map_canvas"))
    ResponsiveTestFixtures.assertContainedInRoot(composeTestRule, composeTestRule.onNodeWithTag("world_compact_zone_pill"))
    assertEquals(0, composeTestRule.onAllNodesWithTag("left_navigation_rail").fetchSemanticsNodes().size)

    step = 1
    composeTestRule.mainClock.advanceTimeBy(150L)
    ResponsiveTestFixtures.assertContainedInRoot(composeTestRule, composeTestRule.onNodeWithTag("adventure_map_canvas"))
    ResponsiveTestFixtures.assertContainedInRoot(composeTestRule, composeTestRule.onNodeWithTag("time_of_day_chip"))

    step = 2
    composeTestRule.mainClock.autoAdvance = true
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pokedex_sort_chip").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    assertEquals(0, composeTestRule.onAllNodesWithTag("pokedex_detail_pane").fetchSemanticsNodes().size)

    step = 3
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("map_canvas_node_${location.id}")
      .assertWidthIsAtLeast(48.dp)
      .assertHeightIsAtLeast(48.dp)

    step = 4
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Pikachu", substring = true).assertIsDisplayed()

    step = 5
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("2806", substring = true).assertIsDisplayed()

    step = 6
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("trainer_pvp_battle_button").assertIsDisplayed()
  }
}
