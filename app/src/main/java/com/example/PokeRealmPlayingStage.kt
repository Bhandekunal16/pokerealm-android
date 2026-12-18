package com.example

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import com.example.data.prefs.GameSettings
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AuthSessionState
import com.example.domain.model.BattleState
import com.example.domain.model.CatalogSyncState
import com.example.domain.model.CloudSyncStatus
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.InventoryItem
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokedexCatalogRow
import com.example.domain.model.PokedexEntry
import com.example.domain.model.PokedexFilterState
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.RegionProgressState
import com.example.domain.model.TimeOfDay
import com.example.domain.model.TrainerProfile
import com.example.domain.world.EnvironmentalModifiers
import com.example.domain.world.GameClockState
import com.example.domain.world.NpcAvailability
import com.example.feature.auth.AuthUiState
import com.example.feature.auth.AuthViewModel
import com.example.ui.components.CollapsibleNavigationRail
import com.example.ui.components.FloatingSidebarExpandButton
import com.example.ui.components.NatureBiome
import com.example.ui.components.RailNavDestination
import com.example.ui.screens.BagScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.HouseInteriorScreen
import com.example.ui.screens.PartyScreen
import com.example.ui.screens.PokedexScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.screens.TrainerProfileScreen
import com.example.ui.theme.rememberAdaptiveLayoutMetrics
import com.example.ui.viewmodel.ActiveSubPage
import com.example.ui.viewmodel.AdventureSubScreen
import com.example.ui.viewmodel.AdventureViewModel
import com.example.ui.viewmodel.GameTab
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.HouseInteriorState
import com.example.ui.viewmodel.SyncUiState
import com.example.ui.viewmodel.WorldExplorationMode
import com.example.world.NearbyInteraction
import com.example.world.PlayerCharacterState

private val navDestinations = listOf(
  RailNavDestination(GameTab.WORLD, R.string.nav_world, Icons.Filled.Explore, Icons.Outlined.Explore),
  RailNavDestination(GameTab.PARTY, R.string.nav_party, Icons.Filled.Group, Icons.Outlined.Group),
  RailNavDestination(
    GameTab.POKEDEX,
    R.string.nav_pokedex,
    Icons.Filled.CatchingPokemon,
    Icons.Outlined.CatchingPokemon,
  ),
  RailNavDestination(GameTab.BAG, R.string.nav_bag, Icons.Filled.Backpack, Icons.Outlined.Backpack),
  RailNavDestination(GameTab.TRAINER, R.string.nav_trainer, Icons.Filled.Person, Icons.Outlined.Person),
)

@Composable
internal fun PokeRealmPlayingStage(
  context: Context,
  viewModel: GameViewModel,
  adventureViewModel: AdventureViewModel,
  authViewModel: AuthViewModel,
  sessionState: AuthSessionState,
  authUiState: AuthUiState,
  currentTab: GameTab,
  trainerProfile: TrainerProfile?,
  party: List<OwnedPokemon>,
  allOwned: List<OwnedPokemon>,
  speciesCatalog: List<PokemonSpecies>,
  inventory: List<InventoryItem>,
  pagedPokedex: LazyPagingItems<PokedexCatalogRow>,
  pokedexEntries: Map<Int, PokedexEntry>,
  pokedexFilter: PokedexFilterState,
  catalogSyncState: CatalogSyncState,
  selectedPokedexSpecies: PokemonSpecies?,
  battleState: BattleState?,
  activeSubPage: ActiveSubPage?,
  houseInterior: HouseInteriorState?,
  syncState: SyncUiState,
  cloudSyncStatus: CloudSyncStatus,
  isOnline: Boolean,
  settings: GameSettings,
  characterState: PlayerCharacterState,
  nearbyInteraction: NearbyInteraction?,
  regionProgressStates: List<RegionProgressState>,
  worldMode: WorldExplorationMode,
  advSubScreen: AdventureSubScreen,
  advProgress: ExplorationProgress,
  hasAlivePartyMember: Boolean,
  advClockState: GameClockState,
  timeOfDay: TimeOfDay,
  advEnvModifiers: EnvironmentalModifiers,
  advNpcAvailability: Map<String, NpcAvailability>,
  advEncounterPreview: List<String>,
  currentAdvLocation: AdventureLocation,
  advCharacterState: PlayerCharacterState,
  advNearbyInteraction: NearbyInteraction?,
  advOpeningChest: AdventureViewModel.OpeningChestState?,
  snackbarHostState: SnackbarHostState,
  onRequestLogout: () -> Unit,
  onRequestDeleteAccount: () -> Unit,
  onOpenPvpBattle: () -> Unit,
) {
  if (battleState != null) {
    BattleScreen(
      battle = battleState,
      party = party,
      inventory = inventory,
      onSelectSubMenu = viewModel::setBattleSubMenu,
      onUseMove = viewModel::useMove,
      onThrowBall = viewModel::throwBall,
      onUsePotion = viewModel::usePotionInBattle,
      onSwitchPokemon = viewModel::switchBattlePokemon,
      onRun = viewModel::attemptRunBattle,
      onFinishBattle = viewModel::closeBattle,
    )
    return
  }

  AnimatedContent(targetState = activeSubPage, label = "sub_page_transition") { subPage ->
    when (subPage) {
      ActiveSubPage.SETTINGS -> {
        SettingsScreen(
          settings = settings,
          trainerName = trainerProfile?.name,
          trainerBadges = trainerProfile?.badges ?: 0,
          isOnline = isOnline,
          isCloudAccount = sessionState is AuthSessionState.Authenticated,
          snackbarHostState = snackbarHostState,
          onBack = viewModel::closeSubPage,
          onSetBgm = viewModel::setBgmEnabled,
          onSetSfx = viewModel::setSfxEnabled,
          onSetVolume = viewModel::setAudioVolume,
          onSetHaptics = viewModel::setHapticsEnabled,
          onSetNotifications = viewModel::setNotificationsEnabled,
          onSetImmersive = viewModel::setImmersiveMode,
          onSetDarkTheme = viewModel::setDarkTheme,
          onSaveGame = viewModel::saveGameManually,
        )
      }

      ActiveSubPage.STORE -> {
        StoreScreen(
          inventory = inventory,
          trainerName = trainerProfile?.name,
          trainerCoins = trainerProfile?.coins ?: 0,
          snackbarHostState = snackbarHostState,
          onBack = viewModel::closeSubPage,
          onBuyItem = viewModel::buyItem,
        )
      }

      ActiveSubPage.HOUSE_INTERIOR -> {
        val room = houseInterior
        HouseInteriorScreen(
          title = room?.title ?: "Trainer House",
          subtitle = room?.subtitle ?: "Cozy Cottage",
          biome = room?.biome ?: NatureBiome.LUSH_FOREST,
          trainerName = trainerProfile?.name ?: "Trainer",
          party = party,
          badges = trainerProfile?.badges ?: 0,
          snackbarHostState = snackbarHostState,
          onRestAndHeal = viewModel::restInsideHouse,
          onShowMessage = viewModel::showBanner,
          onExit = viewModel::closeSubPage,
        )
      }

      null -> {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
          val metrics = rememberAdaptiveLayoutMetrics()
          val useBottomNav = metrics.useBottomNavigationBar
          val baseSafeInsets =
            if (settings.immersiveMode) WindowInsets.displayCutout else WindowInsets.safeDrawing
          val isExploringWorldMap =
            currentTab == GameTab.WORLD &&
              (worldMode == WorldExplorationMode.CLASSIC ||
                (worldMode == WorldExplorationMode.ADVENTURE &&
                  advSubScreen == AdventureSubScreen.EXPLORE))

          val contentSafeSides =
            when {
              useBottomNav -> WindowInsetsSides.Top + WindowInsetsSides.Horizontal
              settings.sidebarCollapsed -> WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal
              else -> WindowInsetsSides.Vertical + WindowInsetsSides.End
            }
          val worldHudInsets = baseSafeInsets.only(contentSafeSides)
          val standardTabInsets = WindowInsets.safeDrawing.only(contentSafeSides)

          Scaffold(
            contentWindowInsets = WindowInsets(0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
              if (useBottomNav) {
                NavigationBar(
                  windowInsets = NavigationBarDefaults.windowInsets,
                  modifier = Modifier.testTag("bottom_navigation_bar"),
                ) {
                  navDestinations.forEach { item ->
                    val selected = currentTab == item.tab
                    val label = stringResource(item.labelRes)
                    NavigationBarItem(
                      selected = selected,
                      onClick = { viewModel.selectTab(item.tab) },
                      icon = {
                        Icon(
                          imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                          contentDescription = label,
                        )
                      },
                      label = {
                        Text(
                          text = label,
                          maxLines = 1,
                          softWrap = false,
                          overflow = TextOverflow.Ellipsis,
                        )
                      },
                      modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}"),
                    )
                  }
                }
              }
            },
          ) { innerPadding ->
            Row(
              modifier =
                Modifier.fillMaxSize()
                  .padding(bottom = innerPadding.calculateBottomPadding()),
            ) {
              if (!useBottomNav) {
                CollapsibleNavigationRail(
                  destinations = navDestinations,
                  currentTab = currentTab,
                  isCollapsed = settings.sidebarCollapsed,
                  onSelectTab = viewModel::selectTab,
                  onCollapse = { viewModel.setSidebarCollapsed(true) },
                  windowInsets =
                    baseSafeInsets.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
                )
              }

              Box(
                modifier =
                  Modifier.weight(1f)
                    .fillMaxSize()
                    .then(
                      if (isExploringWorldMap) Modifier
                      else Modifier.windowInsetsPadding(standardTabInsets),
                    ),
              ) {
                val trainer = trainerProfile
                if (trainer != null) {
                  AnimatedContent(targetState = currentTab, label = "tab_switch") { tab ->
                    when (tab) {
                      GameTab.WORLD ->
                        PokeRealmWorldTabHost(
                          viewModel = viewModel,
                          adventureViewModel = adventureViewModel,
                          trainer = trainer,
                          party = party,
                          characterState = characterState,
                          nearbyInteraction = nearbyInteraction,
                          isOnline = isOnline,
                          isSyncing = catalogSyncState.isSyncing || syncState is SyncUiState.Syncing,
                          immersiveMode = settings.immersiveMode,
                          hudWindowInsets = worldHudInsets,
                          regionProgressStates = regionProgressStates,
                          worldMode = worldMode,
                          advSubScreen = advSubScreen,
                          advProgress = advProgress,
                          hasAlivePartyMember = hasAlivePartyMember,
                          advClockState = advClockState,
                          timeOfDay = timeOfDay,
                          advEnvModifiers = advEnvModifiers,
                          advNpcAvailability = advNpcAvailability,
                          advEncounterPreview = advEncounterPreview,
                          currentAdvLocation = currentAdvLocation,
                          advCharacterState = advCharacterState,
                          advNearbyInteraction = advNearbyInteraction,
                          advOpeningChest = advOpeningChest,
                          onOpenPvpBattle = onOpenPvpBattle,
                        )

                      GameTab.PARTY ->
                        PartyScreen(
                          party = party,
                          allOwned = allOwned,
                          speciesCatalog = speciesCatalog,
                          inventory = inventory,
                          onSetLead = viewModel::setPartyLead,
                          onToggleParty = viewModel::togglePartyMembership,
                          onUseItemOnPokemon = viewModel::useItemOnPokemon,
                          onTriggerEvolution = viewModel::triggerManualEvolution,
                          onTransferPokemon = viewModel::requestTransferPokemon,
                        )

                      GameTab.POKEDEX ->
                        PokedexScreen(
                          pagedItems = pagedPokedex,
                          entries = pokedexEntries,
                          filterState = pokedexFilter,
                          catalogSyncState = catalogSyncState,
                          selectedSpecies = selectedPokedexSpecies,
                          isOnline = isOnline,
                          onQueryChange = viewModel::updatePokedexQuery,
                          onToggleTypeFilter = viewModel::updatePokedexTypeFilter,
                          onSelectDiscoveryFilter = viewModel::updatePokedexDiscoveryFilter,
                          onCycleSortOrder = viewModel::updatePokedexSortOrder,
                          onSelectSpecies = viewModel::openPokedexDetail,
                          onRefreshSpeciesDetail = viewModel::refreshPokedexDetail,
                          onCloseDetail = viewModel::closePokedexDetail,
                          onSyncFullCatalog = { viewModel.syncFullCatalog(forceRefresh = true) },
                        )

                      GameTab.BAG ->
                        BagScreen(
                          inventory = inventory,
                          party = party,
                          trainerCoins = trainer.coins,
                          onOpenMart = viewModel::openStore,
                          onUseItemOnPokemon = viewModel::useItemOnPokemon,
                        )

                      GameTab.TRAINER ->
                        TrainerProfileScreen(
                          trainer = trainer,
                          partyCount = party.size,
                          totalOwned = allOwned.size,
                          sessionState = sessionState,
                          syncStatus = cloudSyncStatus,
                          isOnline = isOnline,
                          isAuthBusy = authUiState.isBusy,
                          onSaveGame = viewModel::saveGameManually,
                          onOpenSettings = viewModel::openSettings,
                          onStartNewGame = viewModel::goToStarterSelect,
                          onSyncNow = authViewModel::syncNow,
                          onLinkGoogle = { authViewModel.signInWithGoogle(context) },
                          onRequestLogout = onRequestLogout,
                          onRequestDeleteAccount = onRequestDeleteAccount,
                          onOpenPvpBattle = onOpenPvpBattle,
                        )
                    }
                  }
                }

                if (!useBottomNav) {
                  FloatingSidebarExpandButton(
                    visible = settings.sidebarCollapsed,
                    onExpand = { viewModel.setSidebarCollapsed(false) },
                    modifier =
                      Modifier.align(Alignment.CenterStart)
                        .windowInsetsPadding(
                          baseSafeInsets.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
                        )
                        .padding(start = 6.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
