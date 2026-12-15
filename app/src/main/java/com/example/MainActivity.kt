package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.domain.model.AuthSessionState
import com.example.feature.auth.AuthRestoringScreen
import com.example.feature.auth.AuthUiState
import com.example.feature.auth.AuthViewModel
import com.example.feature.auth.WelcomeAuthScreen
import com.example.feature.profile.DeleteAccountConfirmationDialog
import com.example.feature.profile.LogoutConfirmationDialog
import com.example.feature.profile.SignOutBackupFailedDialog
import com.example.feature.profile.SyncConflictDialog
import com.example.ui.components.PokemonTransferFlowDialog
import com.example.ui.screens.AdventureExploreView
import com.example.ui.screens.AdventureModalsHost
import com.example.ui.screens.AdventureQuestLogScreen
import com.example.ui.screens.AdventureWorldMapScreen
import com.example.ui.screens.BagScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.GameModalsHost
import com.example.ui.screens.HouseInteriorScreen
import com.example.ui.screens.PartyScreen
import com.example.ui.screens.PokedexScreen
import com.example.ui.screens.PvpBattleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StarterSelectionScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.screens.TrainerProfileScreen
import com.example.ui.screens.WorldExploreScreen
import com.example.ui.screens.WorldModeSwitcherBar
import com.example.ui.screens.adventureTileCanDirectInteract
import com.example.ui.screens.adventureTileTapDelta
import com.example.ui.theme.PokeRealmTheme
import com.example.ui.viewmodel.ActiveModal
import com.example.ui.viewmodel.ActiveSubPage
import com.example.ui.viewmodel.AdventureSubScreen
import com.example.ui.viewmodel.AdventureViewModel
import com.example.ui.viewmodel.AppStage
import com.example.ui.viewmodel.GameTab
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.PvpBattleViewModel
import com.example.ui.viewmodel.SyncUiState
import com.example.ui.viewmodel.WorldExplorationMode

private data class NavDestination(
  val tab: GameTab,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val navDestinations = listOf(
  NavDestination(GameTab.WORLD, R.string.nav_world, Icons.Filled.Explore, Icons.Outlined.Explore),
  NavDestination(GameTab.PARTY, R.string.nav_party, Icons.Filled.Group, Icons.Outlined.Group),
  NavDestination(
    GameTab.POKEDEX,
    R.string.nav_pokedex,
    Icons.Filled.CatchingPokemon,
    Icons.Outlined.CatchingPokemon,
  ),
  NavDestination(GameTab.BAG, R.string.nav_bag, Icons.Filled.Backpack, Icons.Outlined.Backpack),
  NavDestination(GameTab.TRAINER, R.string.nav_trainer, Icons.Filled.Person, Icons.Outlined.Person),
)

class MainActivity : ComponentActivity() {
  private val gameViewModel: GameViewModel by viewModels()
  private val adventureViewModel: AdventureViewModel by viewModels()
  private val authViewModel: AuthViewModel by viewModels()
  private val pvpBattleViewModel: PvpBattleViewModel by viewModels {
    PvpBattleViewModel.factory(applicationContext)
  }
  private val clockBroadcastObserver by lazy {
    com.example.nativefeatures.SystemClockBroadcastObserver(
      context = this,
      clockManager = (application as PokeRealmApp).gameClockManager,
    )
  }

  
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    enableEdgeToEdge()

    setContent {
        val settings by gameViewModel.settings.collectAsStateWithLifecycle()
        val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
        val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
        val isOnline by authViewModel.isOnline.collectAsStateWithLifecycle()
        val context = LocalContext.current

        val onGoogleSignIn = remember(context, authViewModel) {
            { authViewModel.signInWithGoogle(context)}
        }

        LaunchedEffect(settings.immersiveMode) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

            if (settings.immersiveMode) { controller.hide(WindowInsetsCompat.Type.systemBars())} 
            else { controller.show(WindowInsetsCompat.Type.systemBars())}
        }

        PokeRealmTheme(darkTheme = settings.darkTheme) {
            when (val session = sessionState) {

                AuthSessionState.Restoring -> { AuthRestoringScreen()}
                AuthSessionState.Unauthenticated -> {
                    WelcomeAuthScreen(
                      uiState = authUiState, 
                      isOnline = isOnline, 
                      onGoogleSignIn = onGoogleSignIn, 
                      onPlayAsGuest = authViewModel::playAsGuest, 
                      onDismissError = authViewModel::dismissMessages
                    )
                }

                AuthSessionState.Guest,
                is AuthSessionState.Authenticated -> {

                    val sessionKey = when (session) {
                        is AuthSessionState.Authenticated -> session.user.uid
                        AuthSessionState.Guest -> "guest"
                        else -> return@PokeRealmTheme
                    }

                    LaunchedEffect(sessionKey) { gameViewModel.resetNavigationToSplash()}

                    key(sessionKey) {
                        PokeRealmRoot(
                            viewModel = gameViewModel,
                            adventureViewModel = adventureViewModel,
                            authViewModel = authViewModel,
                            pvpBattleViewModel = pvpBattleViewModel,
                            sessionState = session,
                            authUiState = authUiState
                        )
                    }

                    authUiState.pendingConflict?.let { conflict ->
                        SyncConflictDialog(conflict = conflict, onChooseResolution = authViewModel::resolveConflict)
                    }

                    authUiState.pendingSignOutBackupFailure?.let { warning ->
                        SignOutBackupFailedDialog(
                            warning = warning,
                            onRetryBackup = authViewModel::retryBackupAndSignOut,
                            onSignOutWithoutBackup = authViewModel::confirmSignOutWithoutBackup,
                            onDismiss = authViewModel::dismissSignOutBackupWarning
                        )
                    }
                }
            }
        }
    }
}


  override fun onResume() {
    super.onResume()
    clockBroadcastObserver.register()
    gameViewModel.onAppResume()
    adventureViewModel.onAppResume()
  }

  override fun onPause() {
    super.onPause()
    clockBroadcastObserver.unregister()
    gameViewModel.onAppPause()
    adventureViewModel.onAppPause()
  }
}

@Composable
fun PokeRealmRoot(
  viewModel: GameViewModel,
  adventureViewModel: AdventureViewModel,
  authViewModel: AuthViewModel,
  pvpBattleViewModel: PvpBattleViewModel,
  sessionState: AuthSessionState,
  authUiState: AuthUiState,
) {
  val context = LocalContext.current
  val activity = context as? Activity
  val appStage by viewModel.appStage.collectAsStateWithLifecycle()
  val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
  val hasSavedGame by viewModel.hasSavedGame.collectAsStateWithLifecycle()
  val trainerProfile by viewModel.trainerProfile.collectAsStateWithLifecycle()
  val party by viewModel.party.collectAsStateWithLifecycle()
  val allOwned by viewModel.allOwned.collectAsStateWithLifecycle()
  val speciesCatalog by viewModel.speciesCatalog.collectAsStateWithLifecycle()
  val starterOptions by viewModel.starterOptions.collectAsStateWithLifecycle()
  val inventory by viewModel.inventory.collectAsStateWithLifecycle()
  val pokedexEntries by viewModel.pokedexEntries.collectAsStateWithLifecycle()
  val pokedexFilter by viewModel.pokedexFilter.collectAsStateWithLifecycle()
  val catalogSyncState by viewModel.catalogSyncState.collectAsStateWithLifecycle()
  val pagedPokedex = viewModel.pagedPokedex.collectAsLazyPagingItems()
  val battleState by viewModel.battleState.collectAsStateWithLifecycle()
  val activeModal by viewModel.activeModal.collectAsStateWithLifecycle()
  val transferUiState by viewModel.transferUiState.collectAsStateWithLifecycle()
  val activeSubPage by viewModel.activeSubPage.collectAsStateWithLifecycle()
  val houseInterior by viewModel.houseInterior.collectAsStateWithLifecycle()
  val selectedPokedexSpecies by viewModel.selectedPokedexSpecies.collectAsStateWithLifecycle()
  val syncState by viewModel.syncState.collectAsStateWithLifecycle()
  val cloudSyncStatus by authViewModel.syncStatus.collectAsStateWithLifecycle()
  val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
  val characterState by viewModel.playerCharacterState.collectAsStateWithLifecycle()
  val nearbyInteraction by viewModel.nearbyInteraction.collectAsStateWithLifecycle()
  val regionProgressStates by viewModel.regionProgressStates.collectAsStateWithLifecycle()
  val isStartingAdventure by viewModel.isStartingAdventure.collectAsStateWithLifecycle()

  // Adventure Mode states
  val worldMode by adventureViewModel.worldMode.collectAsStateWithLifecycle()
  val advSubScreen by adventureViewModel.subScreen.collectAsStateWithLifecycle()
  val advProgress by adventureViewModel.progress.collectAsStateWithLifecycle()
  val currentAdvLocation by adventureViewModel.currentLocation.collectAsStateWithLifecycle()
  val advClockState by adventureViewModel.clockState.collectAsStateWithLifecycle()
  val timeOfDay by adventureViewModel.timeOfDay.collectAsStateWithLifecycle()
  val advEnvModifiers by adventureViewModel.environmentalModifiers.collectAsStateWithLifecycle()
  val advNpcAvailability by adventureViewModel.npcAvailabilityById.collectAsStateWithLifecycle()
  val advEncounterPreview by adventureViewModel.encounterPreviewNames.collectAsStateWithLifecycle()
  val advCharacterState by adventureViewModel.characterState.collectAsStateWithLifecycle()
  val advNearbyInteraction by adventureViewModel.nearbyInteraction.collectAsStateWithLifecycle()
  val advOpeningChest by adventureViewModel.openingChest.collectAsStateWithLifecycle()
  val activeAdvDialog by adventureViewModel.activeDialog.collectAsStateWithLifecycle()
  val pendingAdvBattle by adventureViewModel.pendingBattleRequest.collectAsStateWithLifecycle()

  LaunchedEffect(trainerProfile?.badges) {
    adventureViewModel.updateTrainerBadges(trainerProfile?.badges ?: 0)
  }

  var showLogoutConfirm by remember { mutableStateOf(false) }
  var showPvpBattle by remember { mutableStateOf(false) }
  val pvpViewModel = pvpBattleViewModel
  val pvpUiState by pvpViewModel.uiState.collectAsStateWithLifecycle()
  val hasAlivePartyMember = remember(party) { party.any { !it.isFainted } }
  val latestTrainerBadges by rememberUpdatedState(trainerProfile?.badges ?: 0)
  val authenticatedUid = (sessionState as? AuthSessionState.Authenticated)?.user?.uid
  LaunchedEffect(authenticatedUid) {
    if (authenticatedUid == null) {
      pvpViewModel.leaveRoomLocally()
    }
  }
  var showDeleteAccountConfirm by remember { mutableStateOf(false) }

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(bannerMessage) {
    bannerMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearBanner()
    }
  }

  LaunchedEffect(authUiState.statusMessage, authUiState.errorMessage) {
    val msg = authUiState.errorMessage ?: authUiState.statusMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      authViewModel.dismissMessages()
    }
  }

  LaunchedEffect(pendingAdvBattle) {
    val req = pendingAdvBattle ?: return@LaunchedEffect
    viewModel.startAdventureBattle(req)
    adventureViewModel.clearPendingBattleRequest()
  }

  LaunchedEffect(Unit) {
    viewModel.adventureBattleCompleted.collect { event ->
      adventureViewModel.handleBattleConcluded(event, latestTrainerBadges)
    }
  }

  LaunchedEffect(Unit) {
    adventureViewModel.bannerEvents.collect { msg ->
      viewModel.showBanner(msg)
    }
  }

  LaunchedEffect(Unit) {
    adventureViewModel.unlockedAchievements.collect { ach ->
      viewModel.notifyAchievementUnlocked(ach)
    }
  }

  LaunchedEffect(Unit) {
    adventureViewModel.openMartRequested.collect {
      viewModel.openStore()
    }
  }

  LaunchedEffect(Unit) {
    adventureViewModel.openHouseRequested.collect { req ->
      viewModel.openHouseInterior(req.title, req.subtitle, req.biome)
    }
  }

  LaunchedEffect(Unit) {
    adventureViewModel.cloudSyncRequested.collect {
      viewModel.triggerAdventureCloudBackup()
    }
  }

  BackHandler(enabled = appStage != AppStage.SPLASH) {
    val advHandled =
      activeSubPage == null &&
        activeModal == null &&
        battleState == null &&
        appStage == AppStage.PLAYING &&
        currentTab == GameTab.WORLD &&
        worldMode == WorldExplorationMode.ADVENTURE &&
        adventureViewModel.handleBackPress()
    if (!advHandled) {
      val handled = viewModel.handleBackPress()
      if (!handled) {
        activity?.finish()
      }
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    when (appStage) {
      AppStage.SPLASH -> {
        SplashScreen(
          hasSavedGame = hasSavedGame,
          trainerProfile = trainerProfile,
          isOnline = isOnline,
          isSyncing = catalogSyncState.isSyncing || syncState is SyncUiState.Syncing,
          onContinue = viewModel::continueAdventure,
          onStartNew = viewModel::goToStarterSelect,
        )
      }

      AppStage.STARTER_SELECT -> {
        StarterSelectionScreen(
          starters = starterOptions,
          isSubmitting = isStartingAdventure,
          onBack = { viewModel.handleBackPress() },
          onBeginJourney = viewModel::startNewAdventure,
        )
      }

      AppStage.PLAYING -> {
        val activeBattle = battleState
        if (activeBattle != null) {
          BattleScreen(
            battle = activeBattle,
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
        } else {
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
                  biome = room?.biome ?: com.example.ui.components.NatureBiome.LUSH_FOREST,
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
            val useRail = maxWidth >= 600.dp

            Scaffold(
              contentWindowInsets = WindowInsets.safeDrawing,
              snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
              bottomBar = {
                if (!useRail) {
                  NavigationBar {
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
                        label = { Text(label) },
                        modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}"),
                      )
                    }
                  }
                }
              },
            ) { innerPadding ->
              Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                  NavigationRail(modifier = Modifier.fillMaxHeight()) {
                    navDestinations.forEach { item ->
                      val selected = currentTab == item.tab
                      val label = stringResource(item.labelRes)
                      NavigationRailItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(item.tab) },
                        icon = {
                          Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = label,
                          )
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("rail_${item.tab.name.lowercase()}"),
                      )
                    }
                  }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                  val trainer = trainerProfile
                  if (trainer != null) {
                    AnimatedContent(targetState = currentTab, label = "tab_switch") { tab ->
                      when (tab) {
                        GameTab.WORLD ->
                          Column(modifier = Modifier.fillMaxSize()) {
                            if (!(worldMode == WorldExplorationMode.ADVENTURE && advSubScreen == AdventureSubScreen.EXPLORE && settings.immersiveMode)) {
                              WorldModeSwitcherBar(
                                selectedMode = worldMode,
                                onSelectMode = adventureViewModel::setWorldMode,
                                modifier =
                                  Modifier.padding(
                                    horizontal = 6.dp,
                                    vertical = 3.dp,
                                  ),
                              )
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                              when (worldMode) {
                                WorldExplorationMode.CLASSIC -> {
                                  WorldExploreScreen(
                                    trainer = trainer,
                                    party = party,
                                    characterState = characterState,
                                    nearbyInteraction = nearbyInteraction,
                                    isOnline = isOnline,
                                    isSyncing = catalogSyncState.isSyncing || syncState is SyncUiState.Syncing,
                                    immersiveMode = settings.immersiveMode,
                                    regionProgressStates = regionProgressStates,
                                    onMove = viewModel::movePlayer,
                                    onStopMoving = viewModel::stopPlayerMovement,
                                    onInteract = viewModel::interactAtCurrentTile,
                                    onTapInteractiveTile = viewModel::faceAndInteract,
                                    onSearchGrass = viewModel::searchTallGrass,
                                    onSwitchZone = viewModel::switchZone,
                                    onOpenMart = viewModel::openStore,
                                    onOpenSettings = viewModel::openSettings,
                                    onToggleImmersive = { viewModel.setImmersiveMode(!settings.immersiveMode) },
                                    onChallengeBoss = viewModel::startBossBattle,
                                    onOpenBag = { viewModel.selectTab(GameTab.BAG) },
                                    onOpenPvpBattle = { showPvpBattle = true },
                                  )
                                }

                                WorldExplorationMode.ADVENTURE -> {
                                  when (advSubScreen) {
                                    AdventureSubScreen.EXPLORE -> {
                                      val hasClaimableQuest =
                                        remember(advProgress) {
                                          adventureViewModel.allQuests.any { q ->
                                            q.id !in advProgress.completedQuestIds &&
                                              adventureViewModel.isQuestObjectiveMet(q, advProgress)
                                          }
                                        }
                                      AdventureExploreView(
                                        trainer = trainer,
                                        party = party,
                                        location = currentAdvLocation,
                                        totalLocationsCount = adventureViewModel.allLocations.size,
                                        hasClaimableQuest = hasClaimableQuest,
                                        progress = advProgress,
                                        timeOfDay = timeOfDay,
                                        clockState = advClockState,
                                        environmentalModifiers = advEnvModifiers,
                                        npcAvailabilityById = advNpcAvailability,
                                        encounterPreviewNames = advEncounterPreview,
                                        characterState = advCharacterState,
                                        nearbyInteraction = advNearbyInteraction,
                                        openingChest = advOpeningChest,
                                        isOnline = isOnline,
                                        isSyncing = catalogSyncState.isSyncing || syncState is SyncUiState.Syncing,
                                        immersiveMode = settings.immersiveMode,
                                        onMove = { dx, dy ->
                                          adventureViewModel.movePlayer(
                                            dx = dx,
                                            dy = dy,
                                            trainerBadges = trainer.badges,
                                            hasAlivePartyMember = hasAlivePartyMember,
                                          )
                                        },
                                        onStopMoving = adventureViewModel::stopPlayerMovement,
                                        onInteract = { adventureViewModel.interactAtCurrentTile(trainer.badges) },
                                        onTapTile = { tx, ty ->
                                          val dx = tx - advProgress.playerX
                                          val dy = ty - advProgress.playerY
                                          val dist = kotlin.math.abs(dx) + kotlin.math.abs(dy)
                                          if (dist <= 1 &&
                                            adventureTileCanDirectInteract(currentAdvLocation, tx, ty, advProgress)
                                          ) {
                                            adventureViewModel.faceAndInteract(tx, ty, trainer.badges)
                                          } else if (dist > 0) {
                                            val (stepX, stepY) = adventureTileTapDelta(dx, dy)
                                            adventureViewModel.movePlayer(
                                              dx = stepX,
                                              dy = stepY,
                                              trainerBadges = trainer.badges,
                                              hasAlivePartyMember = hasAlivePartyMember,
                                            )
                                          }
                                        },
                                        onSearchArea = adventureViewModel::searchArea,
                                        onOpenWorldMap = { adventureViewModel.openSubScreen(AdventureSubScreen.WORLD_MAP) },
                                        onOpenQuestLog = { adventureViewModel.openSubScreen(AdventureSubScreen.QUEST_LOG) },
                                        onRefreshClock = adventureViewModel::refreshClockAndShowInfo,
                                        onOpenMart = viewModel::openStore,
                                        onOpenSettings = viewModel::openSettings,
                                        onToggleImmersive = { viewModel.setImmersiveMode(!settings.immersiveMode) },
                                        onOpenBag = { viewModel.selectTab(GameTab.BAG) },
                                        onOpenPvpBattle = { showPvpBattle = true },
                                      )
                                    }

                                    AdventureSubScreen.WORLD_MAP -> {
                                      AdventureWorldMapScreen(
                                        locations = adventureViewModel.allLocations,
                                        progress = advProgress,
                                        trainerBadges = trainer.badges,
                                        isLocationUnlocked = { loc ->
                                          adventureViewModel.isLocationUnlocked(loc, advProgress, trainer.badges)
                                        },
                                        onFastTravel = { locId ->
                                          adventureViewModel.fastTravelToLocation(locId, trainer.badges)
                                        },
                                        onBack = { adventureViewModel.openSubScreen(AdventureSubScreen.EXPLORE) },
                                      )
                                    }

                                    AdventureSubScreen.QUEST_LOG -> {
                                      AdventureQuestLogScreen(
                                        quests = adventureViewModel.allQuests,
                                        locationsCount = adventureViewModel.allLocations.size,
                                        progress = advProgress,
                                        trainerBadges = trainer.badges,
                                        isObjectiveMet = { quest ->
                                          adventureViewModel.isQuestObjectiveMet(quest, advProgress)
                                        },
                                        onClaimQuest = { quest ->
                                          adventureViewModel.claimQuestReward(quest, trainer.badges)
                                        },
                                        onBack = { adventureViewModel.openSubScreen(AdventureSubScreen.EXPLORE) },
                                      )
                                    }
                                  }
                                }
                              }
                            }
                          }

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
                            onRequestLogout = { showLogoutConfirm = true },
                            onRequestDeleteAccount = { showDeleteAccountConfirm = true },
                            onOpenPvpBattle = { showPvpBattle = true },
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
        }
      }
    }
    }

    GameModalsHost(
      modal = activeModal,
      onDismiss = viewModel::dismissModal,
      onConfirmExit = {
        viewModel.saveGameManually()
        viewModel.dismissModal()
        activity?.finish()
      },
      onConfirmRunBattle = viewModel::attemptRunBattle,
      onConfirmResetAdventure = viewModel::confirmResetAdventureForStarter,
      onReplaceMove = viewModel::confirmMoveReplacement,
      onDeclineMove = viewModel::declineMoveLearn,
      onSelectEvolutionTarget = viewModel::confirmEvolutionChoice,
    )

    AdventureModalsHost(
      dialog = activeAdvDialog,
      trainerBadges = trainerProfile?.badges ?: 0,
      onDismiss = adventureViewModel::dismissDialog,
      onAcceptQuest = adventureViewModel::acceptQuestFromNpc,
      onClaimQuest = adventureViewModel::claimQuestReward,
      onSolvePuzzle = adventureViewModel::confirmSolvePuzzle,
      onChallengeLegendary = adventureViewModel::confirmChallengeLegendary,
      onChallengeNpcTrainer = adventureViewModel::challengeNpcTrainer,
    )

    transferUiState?.let { state ->
      PokemonTransferFlowDialog(
        state = state,
        onSelectRecipient = viewModel::selectTransferRecipient,
        onConfirmTransfer = viewModel::confirmTransferPokemon,
        onDismiss = viewModel::dismissTransferModal,
      )
    }

    if (showLogoutConfirm) {
      LogoutConfirmationDialog(
        isGuest = sessionState is AuthSessionState.Guest,
        onConfirm = {
          showLogoutConfirm = false
          authViewModel.signOut()
        },
        onDismiss = { showLogoutConfirm = false },
      )
    }

    if (showDeleteAccountConfirm) {
      DeleteAccountConfirmationDialog(
        onConfirm = {
          showDeleteAccountConfirm = false
          authViewModel.deleteAccount(context)
        },
        onDismiss = { showDeleteAccountConfirm = false },
      )
    }

    if (showPvpBattle) {
      val currentTrainerName = trainerProfile?.name?.takeIf { it.isNotBlank() } ?: "Trainer"
      PvpBattleScreen(
        uiState = pvpUiState,
        currentUid = authenticatedUid,
        isAuthBusy = authUiState.isBusy,
        trainerName = currentTrainerName,
        party = party,
        onSignInWithGoogle = { authViewModel.signInWithGoogle(context) },
        onJoinCodeChanged = pvpViewModel::onJoinCodeChanged,
        onCreateRoom = { pvpViewModel.createRoom(currentTrainerName, party) },
        onJoinRoom = { pvpViewModel.joinRoom(currentTrainerName, party) },
        onSubmitMove = pvpViewModel::submitMove,
        onSubmitSwitch = pvpViewModel::submitSwitch,
        onCancelWaitingRoom = pvpViewModel::cancelWaitingRoom,
        onForfeitBattle = pvpViewModel::forfeitBattle,
        onLeaveRoomToLobby = pvpViewModel::leaveRoomLocally,
        onClearError = pvpViewModel::clearError,
        restoreImmersiveOnExit = settings.immersiveMode,
        onClose = {
          pvpViewModel.leaveRoomLocally()
          showPvpBattle = false
        },
      )
    }
  }
}
