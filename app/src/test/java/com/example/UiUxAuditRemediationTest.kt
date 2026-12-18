package com.example

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.data.local.AdventureCatalog
import com.example.data.local.SeedCatalog
import com.example.domain.battle.PvpBattleRoom
import com.example.domain.battle.PvpBattleStatus
import com.example.domain.battle.PvpPokemonSlot
import com.example.domain.model.Achievement
import com.example.domain.model.AdventureQuest
import com.example.domain.model.AdventureQuestType
import com.example.domain.model.AuthSessionState
import com.example.domain.model.CatalogSyncState
import com.example.domain.model.CloudSyncStatus
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokedexCatalogRow
import com.example.domain.model.PokedexDiscoveryFilter
import com.example.domain.model.PokedexEntry
import com.example.domain.model.PokedexFilterState
import com.example.domain.model.TimeOfDay
import com.example.domain.model.TrainerProfile
import com.example.domain.world.GameClockState
import com.example.ui.components.NatureBiome
import com.example.ui.screens.AdventureExploreView
import com.example.ui.screens.AdventureQuestLogScreen
import com.example.ui.screens.AdventureWorldMapScreen
import com.example.ui.screens.BagScreen
import com.example.ui.screens.HouseInteriorScreen
import com.example.ui.screens.PartyScreen
import com.example.ui.screens.PokedexScreen
import com.example.ui.screens.PvpBattleScreen
import com.example.ui.screens.TrainerProfileScreen
import com.example.ui.screens.WorldExploreScreen
import com.example.ui.screens.WorldModeSwitcherBar
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpAmber
import com.example.ui.theme.HpGreen
import com.example.ui.theme.LightSurface
import com.example.ui.theme.PokeRealmTheme
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccentOn
import com.example.ui.theme.pokemonTypeColor
import com.example.ui.viewmodel.PvpUiState
import com.example.ui.viewmodel.WorldExplorationMode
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
import kotlin.math.max
import kotlin.math.min

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi", application = PokeRealmApp::class)
class UiUxAuditRemediationTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun sampleOwned(speciesId: Int = 25, uid: Long = 1L): OwnedPokemon {
    val species = SeedCatalog.initialSpecies.first { it.id == speciesId }
    return PlayablePokemonMapper.toOwnedPokemon(
      species = species,
      level = 12,
      inParty = true,
      slot = 0,
      biome = "Verdant Meadow",
    ).copy(uid = uid)
  }

  private fun wcagContrast(foreground: Color, background: Color): Float {
    val l1 = foreground.luminance()
    val l2 = background.luminance()
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
  }

  @Test
  fun `adaptiveAccentOn guarantees WCAG AA readable contrast on LightSurface`() {
    val accents =
      listOf(
        GoldenCompass,
        EmeraldMeadow,
        SapphireSky,
        HpGreen,
        HpAmber,
        ExpCyan,
        pokemonTypeColor("electric"),
        pokemonTypeColor("grass"),
        pokemonTypeColor("bug"),
        pokemonTypeColor("ice"),
      )
    accents.forEach { accent ->
      val adapted = adaptiveAccentOn(LightSurface, accent)
      val ratio = wcagContrast(adapted, LightSurface)
      assertTrue(
        "Expected contrast >= 4.5 for $accent -> $adapted, actual=$ratio",
        ratio >= 4.5f,
      )
    }
  }

  @Test
  fun `world mode switcher and world map nodes meet 48dp minimum touch targets`() {
    val locations = AdventureCatalog.map.locations
    val firstLoc = locations.first()
    val progress =
      ExplorationProgress(
        currentLocationId = firstLoc.id,
        discoveredLocationIds = setOf(firstLoc.id),
      )

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = false) {
        androidx.compose.foundation.layout.Column {
          WorldModeSwitcherBar(
            selectedMode = WorldExplorationMode.CLASSIC,
            onSelectMode = {},
          )
          AdventureWorldMapScreen(
            locations = locations,
            progress = progress,
            trainerBadges = 1,
            isLocationUnlocked = { true },
            onFastTravel = {},
            onBack = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("world_mode_classic").assertHeightIsAtLeast(48.dp)
    composeTestRule.onNodeWithTag("world_mode_adventure").assertHeightIsAtLeast(48.dp)
    composeTestRule.onNodeWithTag("map_canvas_node_${firstLoc.id}")
      .assertWidthIsAtLeast(48.dp)
      .assertHeightIsAtLeast(48.dp)
  }

  @Test
  fun `quest claim button meets 48dp minimum touch target`() {
    val firstLoc = AdventureCatalog.map.locations.first()
    val readyQuest =
      AdventureQuest(
        id = "q_ready",
        title = "Meadow Scout",
        description = "Explore the meadow clearing.",
        questType = AdventureQuestType.DISCOVER_LOCATION,
        targetLocationId = firstLoc.id,
        rewardCoins = 300,
      )
    val progress =
      ExplorationProgress(
        currentLocationId = firstLoc.id,
        discoveredLocationIds = setOf(firstLoc.id),
        activeQuestIds = setOf(readyQuest.id),
      )

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = false) {
        AdventureQuestLogScreen(
          quests = listOf(readyQuest),
          locationsCount = AdventureCatalog.map.locations.size,
          progress = progress,
          trainerBadges = 1,
          isObjectiveMet = { true },
          onClaimQuest = {},
          onBack = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("claim_quest_q_ready").assertHeightIsAtLeast(48.dp)
  }

  @Test
  fun `WorldExploreScreen collapses secondary HUD actions behind quick menu toggle`() {
    composeTestRule.mainClock.autoAdvance = false
    val lead = sampleOwned(speciesId = 1, uid = 1L)
    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        WorldExploreScreen(
          trainer = TrainerProfile(name = "Red", badges = 1),
          party = listOf(lead),
          characterState = PlayerCharacterState(),
          nearbyInteraction = null,
          isOnline = true,
          isSyncing = false,
          immersiveMode = false,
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
      }
    }
    composeTestRule.mainClock.advanceTimeBy(120L)

    assertEquals(
      0,
      composeTestRule.onAllNodesWithTag("world_settings_button").fetchSemanticsNodes().size,
    )
    composeTestRule.onNodeWithTag("world_hud_menu_toggle").assertIsDisplayed().performClick()
    composeTestRule.mainClock.advanceTimeBy(220L)
    composeTestRule.onNodeWithTag("world_settings_button").assertIsDisplayed()
  }

  @Test
  fun `AdventureExploreView collapses secondary HUD actions behind quick menu toggle`() {
    composeTestRule.mainClock.autoAdvance = false
    val location = AdventureCatalog.map.byId("whispering_woods")!!
    val lead = sampleOwned(speciesId = 25, uid = 2L)
    val epoch =
      ZonedDateTime.of(2026, 12, 3, 12, 11, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
    val clockState = GameClockState.fromEpochMillis(epoch, "UTC")

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = false) {
        AdventureExploreView(
          trainer = TrainerProfile(name = "Ashwin", coins = 500, badges = 1),
          party = listOf(lead),
          location = location,
          totalLocationsCount = AdventureCatalog.map.locations.size,
          hasClaimableQuest = true,
          progress = ExplorationProgress(currentLocationId = location.id),
          timeOfDay = TimeOfDay.DAY,
          clockState = clockState,
          encounterPreviewNames = listOf("Pikachu"),
          characterState = PlayerCharacterState(),
          nearbyInteraction = null,
          isOnline = true,
          isSyncing = false,
          immersiveMode = false,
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
      }
    }
    composeTestRule.mainClock.advanceTimeBy(120L)

    assertEquals(
      0,
      composeTestRule.onAllNodesWithTag("adv_settings_button").fetchSemanticsNodes().size,
    )
    composeTestRule.onNodeWithTag("adv_hud_menu_toggle").assertIsDisplayed().performClick()
    composeTestRule.mainClock.advanceTimeBy(220L)
    composeTestRule.onNodeWithTag("adv_settings_button").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [35], qualifiers = "w960dp-h800dp-xxhdpi", application = PokeRealmApp::class)
  fun `PokedexScreen supports progressive type filter disclosure and expanded List-Detail layout`() {
    val charmander = SeedCatalog.initialSpecies.first { it.id == 4 }
    val rows = listOf(PokedexCatalogRow(species = charmander, seen = true, caught = true))
    val pagingFlow = flowOf(PagingData.from(rows))

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = false) {
        val paged = pagingFlow.collectAsLazyPagingItems()
        PokedexScreen(
          pagedItems = paged,
          entries = mapOf(charmander.id to PokedexEntry(speciesId = charmander.id, seen = true, caught = true)),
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
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("pokedex_detail_pane").assertIsDisplayed()
    composeTestRule.onNodeWithTag("pokedex_sort_chip").assertHeightIsAtLeast(48.dp)
    composeTestRule.onNodeWithTag("pokedex_type_filter_toggle").assertHeightIsAtLeast(48.dp)
    assertEquals(
      0,
      composeTestRule.onAllNodesWithTag("pokedex_type_chip_fire").fetchSemanticsNodes().size,
    )
    composeTestRule.onNodeWithTag("pokedex_type_filter_toggle").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pokedex_type_chip_fire").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `PartyScreen renders helpful empty state when trainer has no Pokemon`() {
    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = false) {
        PartyScreen(
          party = emptyList(),
          allOwned = emptyList(),
          speciesCatalog = SeedCatalog.initialSpecies,
          inventory = emptyList(),
          onSetLead = {},
          onToggleParty = {},
          onUseItemOnPokemon = { _, _ -> },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("party_empty_state").assertIsDisplayed()
  }

  @Test
  fun `BagScreen empty state triggers Open Mart recovery CTA`() {
    var openedMart = false
    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = false) {
        BagScreen(
          inventory = emptyList(),
          party = emptyList(),
          trainerCoins = 100,
          onOpenMart = { openedMart = true },
          onUseItemOnPokemon = { _, _ -> },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("bag_empty_state").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bag_empty_mart_button").assertIsDisplayed().performClick()
    assertTrue(openedMart)
  }

  @Test
  fun `PokedexScreen empty state triggers Clear Filters CTA`() {
    val emptyPaging =
      flowOf(
        PagingData.empty<PokedexCatalogRow>(
          sourceLoadStates =
            LoadStates(
              refresh = LoadState.NotLoading(endOfPaginationReached = true),
              prepend = LoadState.NotLoading(endOfPaginationReached = true),
              append = LoadState.NotLoading(endOfPaginationReached = true),
            )
        )
      )
    var clearedFilters = false

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = true) {
        val paged = emptyPaging.collectAsLazyPagingItems()
        PokedexScreen(
          pagedItems = paged,
          entries = emptyMap(),
          filterState = PokedexFilterState(query = "missingno", discoveryFilter = PokedexDiscoveryFilter.CAPTURED),
          catalogSyncState = CatalogSyncState(),
          selectedSpecies = null,
          isOnline = false,
          onQueryChange = { clearedFilters = true },
          onToggleTypeFilter = {},
          onSelectDiscoveryFilter = {},
          onCycleSortOrder = {},
          onSelectSpecies = {},
          onRefreshSpeciesDetail = {},
          onCloseDetail = {},
          onSyncFullCatalog = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("pokedex_empty_state").assertIsDisplayed()
    composeTestRule.onNodeWithTag("pokedex_clear_filters_button").assertIsDisplayed().performClick()
    assertTrue(clearedFilters)
  }

  @Test
  fun `Light theme renders PvpBattleScreen active battle and accessible roster dots`() {
    val lead = sampleOwned(speciesId = 25, uid = 5L)
    val slot = PvpPokemonSlot.fromOwnedPokemonHealed(lead)
    val activeRoom =
      PvpBattleRoom(
        roomCode = "ABC234",
        hostUid = "host-1",
        hostName = "Ashwin",
        guestUid = "guest-2",
        guestName = "Rival",
        memberUids = listOf("host-1", "guest-2"),
        status = PvpBattleStatus.ACTIVE,
        turnNumber = 1,
        hostTeam = listOf(slot),
        guestTeam = listOf(slot),
        hostActiveIndex = 0,
        guestActiveIndex = 0,
        hostAction = "",
        guestAction = "",
        hostNeedsSwitch = false,
        guestNeedsSwitch = false,
        winnerUid = "",
        battleLog = "PvP Battle Started!",
        lastTurnSummary = null,
      )

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = false) {
        PvpBattleScreen(
          uiState = PvpUiState(room = activeRoom),
          currentUid = "host-1",
          isAuthBusy = false,
          trainerName = "Ashwin",
          party = listOf(lead),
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
      }
    }
    composeTestRule.waitForIdle()
    assertTrue(
      composeTestRule.onAllNodesWithTag("pvp_roster_dots").fetchSemanticsNodes().isNotEmpty(),
    )
    assertTrue(
      composeTestRule.onAllNodesWithTag("pvp_roster_dot_0").fetchSemanticsNodes().isNotEmpty(),
    )
  }

  @Test
  fun `Light theme renders TrainerProfileScreen with achievement testTags`() {
    val trainer =
      TrainerProfile(
        name = "Ashwin",
        coins = 900,
        badges = 2,
        achievements = listOf(Achievement("ach_1", "First Catch", "Caught your first Pokémon.", unlocked = true)),
      )

    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = false) {
        TrainerProfileScreen(
          trainer = trainer,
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
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("trainer_pvp_battle_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("trainer_achievement_ach_1").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `Light theme renders HouseInteriorScreen canvas cleanly`() {
    val lead = sampleOwned(speciesId = 25, uid = 6L)
    composeTestRule.setContent {
      PokeRealmTheme(darkTheme = false) {
        HouseInteriorScreen(
          title = "Home",
          subtitle = "Pallet Town",
          biome = NatureBiome.LUSH_FOREST,
          trainerName = "Ashwin",
          party = listOf(lead),
          badges = 2,
          snackbarHostState = SnackbarHostState(),
          onRestAndHeal = {},
          onShowMessage = {},
          onExit = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("house_interior_canvas").assertIsDisplayed()
  }
}
