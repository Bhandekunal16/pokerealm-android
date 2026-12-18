package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Backpack
import androidx.compose.material.icons.outlined.CatchingPokemon
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Person
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AdventureCatalog
import com.example.data.local.SeedCatalog
import com.example.data.prefs.GamePreferencesRepository
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.TimeOfDay
import com.example.domain.model.TrainerProfile
import com.example.domain.model.WeatherState
import com.example.domain.world.GameClockState
import com.example.ui.components.CollapsibleNavigationRail
import com.example.ui.components.FloatingSidebarExpandButton
import com.example.ui.components.LandscapeRecommendationBanner
import com.example.ui.components.RailNavDestination
import com.example.ui.screens.AdventureExploreView
import com.example.ui.screens.WorldExploreScreen
import com.example.ui.theme.PokeRealmTheme
import com.example.ui.viewmodel.GameTab
import com.example.world.PlayerCharacterState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w840dp-h400dp-xxhdpi", application = PokeRealmApp::class)
class ResponsiveLandscapeLayoutTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun sampleLead(): OwnedPokemon {
    val pikachu = SeedCatalog.initialSpecies.first { it.id == 25 }
    return PlayablePokemonMapper.toOwnedPokemon(
      species = pikachu,
      level = 14,
      inParty = true,
      slot = 0,
      biome = "Verdant Meadow",
    ).copy(uid = 25L)
  }

  private val destinations = listOf(
    RailNavDestination(GameTab.WORLD, R.string.nav_world, Icons.Filled.Explore, Icons.Outlined.Explore),
    RailNavDestination(GameTab.PARTY, R.string.nav_party, Icons.Filled.Group, Icons.Outlined.Group),
    RailNavDestination(GameTab.POKEDEX, R.string.nav_pokedex, Icons.Filled.CatchingPokemon, Icons.Outlined.CatchingPokemon),
    RailNavDestination(GameTab.BAG, R.string.nav_bag, Icons.Filled.Backpack, Icons.Outlined.Backpack),
    RailNavDestination(GameTab.TRAINER, R.string.nav_trainer, Icons.Filled.Person, Icons.Outlined.Person),
  )

  @Test
  fun collapsibleSidebarHidesRailAndGivesMapFullHorizontalWidth() {
    composeTestRule.mainClock.autoAdvance = false
    var mapWidthExpandedSidebar = 0f
    var mapWidthCollapsedSidebar = 0f
    var collapsedState = false

    composeTestRule.setContent {
      var currentTab by remember { mutableStateOf(GameTab.WORLD) }
      var isCollapsed by remember { mutableStateOf(false) }

      PokeRealmTheme(darkTheme = true) {
        Row(modifier = Modifier.fillMaxSize()) {
          CollapsibleNavigationRail(
            destinations = destinations,
            currentTab = currentTab,
            isCollapsed = isCollapsed,
            onSelectTab = { currentTab = it },
            onCollapse = {
              isCollapsed = true
              collapsedState = true
            },
          )

          Box(
            modifier =
              Modifier.weight(1f).fillMaxHeight().onGloballyPositioned { coords ->
                val width = coords.boundsInRoot().width
                if (isCollapsed) mapWidthCollapsedSidebar = width
                else mapWidthExpandedSidebar = width
              },
          ) {
            WorldExploreScreen(
              trainer = TrainerProfile(name = "Ashwin", badges = 1, playerX = 4, playerY = 4),
              party = listOf(sampleLead()),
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

            FloatingSidebarExpandButton(
              visible = isCollapsed,
              onExpand = {
                isCollapsed = false
                collapsedState = false
              },
              modifier = Modifier.align(Alignment.CenterStart),
            )
          }
        }
      }
    }
    composeTestRule.mainClock.advanceTimeBy(150L)

    composeTestRule.onNodeWithTag("left_navigation_rail").assertIsDisplayed()
    composeTestRule.onNodeWithTag("rail_world").assertIsDisplayed()
    composeTestRule.onNodeWithTag("rail_party").assertIsDisplayed()
    composeTestRule.onNodeWithTag("rail_pokedex").assertIsDisplayed()
    composeTestRule.onNodeWithTag("rail_bag").assertIsDisplayed()
    composeTestRule.onNodeWithTag("rail_trainer").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sidebar_collapse_button")
      .assertIsDisplayed()
      .assertWidthIsAtLeast(48.dp)
      .assertHeightIsAtLeast(48.dp)
      .performClick()

    composeTestRule.mainClock.advanceTimeBy(300L)
    assertTrue(collapsedState)
    assertEquals(0, composeTestRule.onAllNodesWithTag("left_navigation_rail").fetchSemanticsNodes().size)
    assertTrue(
      "Collapsing sidebar should expand map container width ($mapWidthCollapsedSidebar > $mapWidthExpandedSidebar)",
      mapWidthCollapsedSidebar > mapWidthExpandedSidebar,
    )

    composeTestRule.onNodeWithTag("sidebar_expand_button")
      .assertIsDisplayed()
      .assertWidthIsAtLeast(48.dp)
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    composeTestRule.mainClock.advanceTimeBy(300L)

    assertEquals(false, collapsedState)
    composeTestRule.onNodeWithTag("left_navigation_rail").assertIsDisplayed()
    composeTestRule.onNodeWithTag("rail_pokedex").assertIsDisplayed()
  }

  @Test
  fun permanentLandscapeClassicWorldShowsFullMapWithoutPortraitToggle() {
    composeTestRule.mainClock.autoAdvance = false

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        WorldExploreScreen(
          trainer = TrainerProfile(name = "Red", badges = 2, playerX = 3, playerY = 5),
          party = listOf(sampleLead()),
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
          onSwitchWorldMode = {},
          onChallengeBoss = {},
        )
      }
    }
    composeTestRule.mainClock.advanceTimeBy(150L)

    composeTestRule.onNodeWithTag("world_map_canvas").assertIsDisplayed()
    composeTestRule.onNodeWithTag("world_compact_zone_pill").assertIsDisplayed()
    composeTestRule.onNodeWithText("1.0×").assertIsDisplayed()
    assertEquals(0, composeTestRule.onAllNodesWithTag("landscape_mode_toggle").fetchSemanticsNodes().size)
    assertEquals(0, composeTestRule.onAllNodesWithTag("nav_world").fetchSemanticsNodes().size)

    composeTestRule.onNodeWithTag("world_camera_zoom_toggle").performClick()
    composeTestRule.mainClock.advanceTimeBy(150L)
    composeTestRule.onNodeWithText("1.4×").assertIsDisplayed()

    composeTestRule.onNodeWithTag("world_hud_menu_toggle").performClick()
    composeTestRule.mainClock.advanceTimeBy(250L)
    composeTestRule.onNodeWithTag("world_switch_mode_button").assertIsDisplayed()
  }

  @Test
  fun adventureLandscapeViewShowsLegibleClockAndFullMapControls() {
    composeTestRule.mainClock.autoAdvance = false
    val location = AdventureCatalog.map.byId("whispering_woods")!!
    val epoch =
      ZonedDateTime.of(2026, 12, 3, 12, 11, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
    val clockState = GameClockState.fromEpochMillis(epoch, "UTC")

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        AdventureExploreView(
          trainer = TrainerProfile(name = "Ashwin", coins = 500, badges = 1),
          party = listOf(sampleLead()),
          location = location,
          totalLocationsCount = AdventureCatalog.map.locations.size,
          hasClaimableQuest = false,
          progress = ExplorationProgress(currentLocationId = location.id, currentWeather = WeatherState.CLEAR),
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
          onSwitchWorldMode = {},
        )
      }
    }
    composeTestRule.mainClock.advanceTimeBy(150L)

    composeTestRule.onNodeWithTag("adventure_map_canvas").assertIsDisplayed()
    composeTestRule.onNodeWithTag("time_of_day_chip").assertIsDisplayed()
    composeTestRule.onNodeWithTag("adv_minimap_toggle").assertIsDisplayed()
    composeTestRule.onNodeWithText("1.0×").assertIsDisplayed()
    composeTestRule.onNodeWithTag("adv_immersive_toggle").assertIsDisplayed()
    assertEquals(0, composeTestRule.onAllNodesWithTag("adv_landscape_mode_toggle").fetchSemanticsNodes().size)
  }

  @Test
  fun portraitFallbackBannerDisplaysRecommendationAndDismissesCleanly() {
    composeTestRule.mainClock.autoAdvance = false

    composeTestRule.setContent {
      var dismissed by remember { mutableStateOf(false) }
      PokeRealmTheme(darkTheme = true) {
        Box(modifier = Modifier.fillMaxSize()) {
          if (!dismissed) {
            LandscapeRecommendationBanner(
              onDismiss = { dismissed = true },
              modifier = Modifier.align(Alignment.TopCenter),
            )
          }
        }
      }
    }
    composeTestRule.mainClock.advanceTimeBy(120L)

    composeTestRule.onNodeWithTag("landscape_recommendation_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dismiss_landscape_recommendation")
      .assertIsDisplayed()
      .assertWidthIsAtLeast(48.dp)
      .assertHeightIsAtLeast(48.dp)
      .performClick()
    composeTestRule.mainClock.advanceTimeBy(120L)

    assertEquals(0, composeTestRule.onAllNodesWithTag("landscape_recommendation_banner").fetchSemanticsNodes().size)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun preferencesRepositoryDefaultsImmersiveAndPersistsSidebarState() = runTest {
    val context = ApplicationProvider.getApplicationContext<PokeRealmApp>()
    val testFile = File.createTempFile("responsive_prefs_", ".preferences_pb").apply {
      deleteOnExit()
    }
    val dataStore =
      PreferenceDataStoreFactory.create(
        scope = TestScope(UnconfinedTestDispatcher(testScheduler)),
        produceFile = { testFile },
      )
    val repo = GamePreferencesRepository(context = context, dataStoreOverride = dataStore)

    val initial = repo.getCurrentSettings()
    assertEquals(true, initial.immersiveMode)
    assertEquals(false, initial.sidebarCollapsed)

    repo.setSidebarCollapsed(true)
    val updated = repo.getCurrentSettings()
    assertEquals(true, updated.sidebarCollapsed)
  }
}
