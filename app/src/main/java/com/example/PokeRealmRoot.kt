package com.example

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.domain.model.AuthSessionState
import com.example.feature.auth.AuthUiState
import com.example.feature.auth.AuthViewModel
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StarterSelectionScreen
import com.example.ui.viewmodel.AdventureViewModel
import com.example.ui.viewmodel.AppStage
import com.example.ui.viewmodel.GameTab
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.PvpBattleViewModel
import com.example.ui.viewmodel.SyncUiState
import com.example.ui.viewmodel.WorldExplorationMode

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
  val pvpUiState by pvpBattleViewModel.uiState.collectAsStateWithLifecycle()
  val hasAlivePartyMember = remember(party) { party.any { !it.isFainted } }
  val latestTrainerBadges by rememberUpdatedState(trainerProfile?.badges ?: 0)
  val authenticatedUid = (sessionState as? AuthSessionState.Authenticated)?.user?.uid
  LaunchedEffect(authenticatedUid) {
    if (authenticatedUid == null) {
      pvpBattleViewModel.leaveRoomLocally()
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
  LaunchedEffect(Unit) { adventureViewModel.bannerEvents.collect { msg -> viewModel.showBanner(msg) } }
  LaunchedEffect(Unit) { adventureViewModel.unlockedAchievements.collect { ach -> viewModel.notifyAchievementUnlocked(ach) } }
  LaunchedEffect(Unit) { adventureViewModel.openMartRequested.collect { viewModel.openStore() } }
  LaunchedEffect(Unit) {
    adventureViewModel.openHouseRequested.collect { req ->
      viewModel.openHouseInterior(req.title, req.subtitle, req.biome)
    }
  }
  LaunchedEffect(Unit) { adventureViewModel.cloudSyncRequested.collect { viewModel.triggerAdventureCloudBackup() } }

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
        PokeRealmPlayingStage(
          context = context,
          viewModel = viewModel,
          adventureViewModel = adventureViewModel,
          authViewModel = authViewModel,
          sessionState = sessionState,
          authUiState = authUiState,
          currentTab = currentTab,
          trainerProfile = trainerProfile,
          party = party,
          allOwned = allOwned,
          speciesCatalog = speciesCatalog,
          inventory = inventory,
          pagedPokedex = pagedPokedex,
          pokedexEntries = pokedexEntries,
          pokedexFilter = pokedexFilter,
          catalogSyncState = catalogSyncState,
          selectedPokedexSpecies = selectedPokedexSpecies,
          battleState = battleState,
          activeSubPage = activeSubPage,
          houseInterior = houseInterior,
          syncState = syncState,
          cloudSyncStatus = cloudSyncStatus,
          isOnline = isOnline,
          settings = settings,
          characterState = characterState,
          nearbyInteraction = nearbyInteraction,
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
          snackbarHostState = snackbarHostState,
          onRequestLogout = { showLogoutConfirm = true },
          onRequestDeleteAccount = { showDeleteAccountConfirm = true },
          onOpenPvpBattle = { showPvpBattle = true },
        )
      }
    }

    PokeRealmOverlaysHost(
      context = context,
      activity = activity,
      viewModel = viewModel,
      adventureViewModel = adventureViewModel,
      authViewModel = authViewModel,
      pvpBattleViewModel = pvpBattleViewModel,
      sessionState = sessionState,
      authUiState = authUiState,
      authenticatedUid = authenticatedUid,
      trainerProfile = trainerProfile,
      party = party,
      activeModal = activeModal,
      activeAdvDialog = activeAdvDialog,
      transferUiState = transferUiState,
      pvpUiState = pvpUiState,
      immersiveMode = settings.immersiveMode,
      showLogoutConfirm = showLogoutConfirm,
      showDeleteAccountConfirm = showDeleteAccountConfirm,
      showPvpBattle = showPvpBattle,
      onDismissLogoutConfirm = { showLogoutConfirm = false },
      onDismissDeleteConfirm = { showDeleteAccountConfirm = false },
      onClosePvpBattle = { showPvpBattle = false },
    )
  }
}
