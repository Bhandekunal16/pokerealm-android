package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.PokeRealmApp
import com.example.data.local.SeedCatalog
import com.example.data.prefs.GameSettings
import com.example.data.repository.StarterStartOutcome
import com.example.data.worker.CatalogSyncScheduler
import com.example.domain.model.Achievement
import com.example.domain.model.AdventureBattleRequest
import com.example.domain.model.AuthSessionState
import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleState
import com.example.domain.model.BattleSubMenu
import com.example.domain.model.CatalogSyncState
import com.example.domain.model.ClassicStoryCatalog
import com.example.domain.model.InventoryItem
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokedexCatalogRow
import com.example.domain.model.PokedexDiscoveryFilter
import com.example.domain.model.PokedexEntry
import com.example.domain.model.PokedexFilterState
import com.example.domain.model.PokedexSortOrder
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.RegionEntryDecision
import com.example.domain.model.RegionProgressState
import com.example.domain.model.StarterCatalogConfig
import com.example.domain.model.StoryProgressionEngine
import com.example.domain.model.TileType
import com.example.domain.model.TrainerProfile
import com.example.domain.model.WorldZone
import com.example.ui.components.NatureBiome
import com.example.ui.components.biomeFromWorldZone
import com.example.world.InteractionKind
import com.example.world.NearbyInteraction
import com.example.world.PlayerCharacterState
import com.example.world.WorldCollisionEngine
import com.example.world.WorldInteractionManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModel(application: Application) : AndroidViewModel(application) {
  private val app = application as PokeRealmApp
  private val repo = app.repository
  private val catalogRepo = app.catalogRepository
  private val prefs = app.preferences
  private val authRepository = app.authRepository
  private val syncRepository = app.syncRepository
  private val haptics = app.hapticEngine
  private val sound = app.soundEngine
  private val notifier = app.achievementNotifier

  val isOnline: StateFlow<Boolean> = app.connectivityMonitor.isOnline

  val settings: StateFlow<GameSettings> =
    prefs.settingsFlow.stateIn(viewModelScope, SharingStarted.Eagerly, GameSettings())

  val trainerProfile: StateFlow<TrainerProfile?> =
    repo.trainerProfile.stateIn(viewModelScope, SharingStarted.Eagerly, null)

  val party: StateFlow<List<OwnedPokemon>> =
    repo.partyPokemon.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val allOwned: StateFlow<List<OwnedPokemon>> =
    repo.ownedPokemon.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val speciesCatalog: StateFlow<List<PokemonSpecies>> =
    repo.observeRelevantSpecies(
      allOwned.map { list -> list.map { it.speciesId }.toSet() }.distinctUntilChanged()
    )
      .distinctUntilChanged()
      .stateIn(viewModelScope, SharingStarted.Eagerly, SeedCatalog.initialSpecies)

  val starterOptions: StateFlow<List<PokemonSpecies>> =
    speciesCatalog
      .map { list ->
        val byId = SeedCatalog.initialSpecies.associateBy { it.id } + list.associateBy { it.id }
        StarterCatalogConfig.filterEligibleStarters(byId)
      }
      .distinctUntilChanged()
      .stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        StarterCatalogConfig.filterEligibleStarters(SeedCatalog.initialSpecies.associateBy { it.id }),
      )

  val inventory: StateFlow<List<InventoryItem>> =
    repo.inventory.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val pokedexEntries: StateFlow<Map<Int, PokedexEntry>> =
    repo.pokedexEntries.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

  val catalogSyncState: StateFlow<CatalogSyncState> =
    catalogRepo.syncState.stateIn(viewModelScope, SharingStarted.Eagerly, CatalogSyncState())

  private val _pokedexFilter = MutableStateFlow(PokedexFilterState())
  val pokedexFilter: StateFlow<PokedexFilterState> = _pokedexFilter.asStateFlow()

  val pagedPokedex: Flow<PagingData<PokedexCatalogRow>> =
    _pokedexFilter
      .flatMapLatest { filter -> catalogRepo.observePagedCatalog(filter) }
      .cachedIn(viewModelScope)

  private val _appStage = MutableStateFlow(AppStage.SPLASH)
  val appStage: StateFlow<AppStage> = _appStage.asStateFlow()

  private val _currentTab = MutableStateFlow(GameTab.WORLD)
  val currentTab: StateFlow<GameTab> = _currentTab.asStateFlow()

  val hasSavedGame: StateFlow<Boolean> =
    combine(trainerProfile, allOwned) { trainer, owned -> trainer != null && owned.isNotEmpty() }
      .distinctUntilChanged()
      .stateIn(viewModelScope, SharingStarted.Eagerly, false)

  private val _battleState = MutableStateFlow<BattleState?>(null)
  val battleState: StateFlow<BattleState?> = _battleState.asStateFlow()

  private val _adventureBattleCompleted =
    MutableSharedFlow<BattleCompletionEvent>(extraBufferCapacity = 4)
  val adventureBattleCompleted: SharedFlow<BattleCompletionEvent> =
    _adventureBattleCompleted.asSharedFlow()

  private val _activeModal = MutableStateFlow<ActiveModal?>(null)
  val activeModal: StateFlow<ActiveModal?> = _activeModal.asStateFlow()

  private val _activeSubPage = MutableStateFlow<ActiveSubPage?>(null)
  val activeSubPage: StateFlow<ActiveSubPage?> = _activeSubPage.asStateFlow()

  private val _houseInterior = MutableStateFlow<HouseInteriorState?>(null)
  val houseInterior: StateFlow<HouseInteriorState?> = _houseInterior.asStateFlow()

  private val _selectedPokedexSpecies = MutableStateFlow<PokemonSpecies?>(null)
  val selectedPokedexSpecies: StateFlow<PokemonSpecies?> = _selectedPokedexSpecies.asStateFlow()

  private val _syncState = MutableStateFlow<SyncUiState>(SyncUiState.Idle)
  val syncState: StateFlow<SyncUiState> = _syncState.asStateFlow()

  private val _bannerMessage = MutableStateFlow<String?>(null)
  val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

  private val _transferUiState = MutableStateFlow<PokemonTransferUiState?>(null)
  val transferUiState: StateFlow<PokemonTransferUiState?> = _transferUiState.asStateFlow()

  private val _playerCharacterState = MutableStateFlow(PlayerCharacterState())
  val playerCharacterState: StateFlow<PlayerCharacterState> = _playerCharacterState.asStateFlow()

  val regionProgressStates: StateFlow<List<RegionProgressState>> =
    trainerProfile
      .map { profile ->
        if (profile != null) {
          StoryProgressionEngine.buildRegionProgressStates(profile, SeedCatalog.zones)
        } else {
          emptyList()
        }
      }
      .distinctUntilChanged()
      .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val nearbyInteraction: StateFlow<NearbyInteraction?> =
    combine(trainerProfile, _playerCharacterState) { profile, charState ->
        profile?.let {
          val safeZoneId = StoryProgressionEngine.resolveSafeCurrentZoneId(it, SeedCatalog.zones)
          val zone = SeedCatalog.zoneById(safeZoneId)
          val isBossDefeated = StoryProgressionEngine.isRegionBossDefeated(it, zone.id)
          val isNextLocked =
            zone.nextZoneId != null && !StoryProgressionEngine.isZoneUnlocked(it, zone.nextZoneId)
          WorldInteractionManager.findNearbyInteraction(
            zone = zone,
            playerX = it.playerX,
            playerY = it.playerY,
            facing = charState.facing,
            isBossDefeated = isBossDefeated,
            isNextPortalLocked = isNextLocked,
          )
        }
      }
      .stateIn(viewModelScope, SharingStarted.Eagerly, null)

  private val _isStartingAdventure = MutableStateFlow(false)
  val isStartingAdventure: StateFlow<Boolean> = _isStartingAdventure.asStateFlow()

  private val _resolvedPendingMoveKeys = MutableStateFlow<Set<String>>(emptySet())
  private var autoSyncedOnce = false
  private var moveIdleResetJob: Job? = null
  private var starterResetAuthorized = false
  private var activeAuthSessionKey: String? = null
  private val starterMutex = Mutex()

  private val battleCoordinator =
    GameViewModelBattleCoordinator(
      repo = repo,
      catalogRepo = catalogRepo,
      haptics = haptics,
      sound = sound,
      scope = viewModelScope,
      party = party,
      inventory = inventory,
      isOnline = isOnline,
      trainerProfile = trainerProfile,
      battleState = _battleState,
      activeModal = _activeModal,
      adventureBattleCompleted = _adventureBattleCompleted,
      openModal = ::openModal,
      showBanner = ::showBanner,
      onAchievementUnlocked = ::onAchievementUnlocked,
      triggerBackgroundCloudBackup = ::triggerBackgroundCloudBackup,
      triggerHealingShrine = ::triggerHealingShrine,
    )

  private val inventoryCoordinator =
    GameViewModelInventoryCoordinator(
      repo = repo,
      haptics = haptics,
      sound = sound,
      scope = viewModelScope,
      allOwned = allOwned,
      speciesCatalog = speciesCatalog,
      inventory = inventory,
      battleState = battleState,
      activeModal = _activeModal,
      transferUiState = _transferUiState,
      openModal = ::openModal,
      showBanner = ::showBanner,
      onAchievementUnlocked = ::onAchievementUnlocked,
      triggerBackgroundCloudBackup = ::triggerBackgroundCloudBackup,
    )

  private fun pendingMoveKey(pokemonUid: Long, moveName: String): String =
    "$pokemonUid:${moveName.trim().lowercase()}"

  init {
    viewModelScope.launch {
      repo.ensureSeeded()
      val cacheValid = catalogRepo.isCatalogCacheValid()
      try {
        CatalogSyncScheduler.scheduleInitialAndPeriodicSync(
          context = app,
          shouldRunImmediateSync = !cacheValid,
          policy = catalogRepo.cachePolicy,
        )
      } catch (_: Exception) {
        // WorkManager may be uninitialized in Robolectric unit tests.
      }
    }
    viewModelScope.launch {
      settings.collectLatest { s ->
        haptics.enabled = s.hapticsEnabled
        sound.updateSettings(s.bgmEnabled, s.sfxEnabled, s.audioVolume)
      }
    }
    viewModelScope.launch {
      isOnline.collectLatest { online ->
        if (online && !autoSyncedOnce) {
          autoSyncedOnce = true
          syncFullCatalog(forceRefresh = false, silent = true)
        }
      }
    }
    viewModelScope.launch {
      combine(allOwned, _battleState, _activeModal, _appStage, _resolvedPendingMoveKeys) {
        owned,
        battle,
        modal,
        stage,
        resolvedKeys ->
        if (stage == AppStage.PLAYING && battle == null && modal == null) {
          owned
            .sortedWith(compareByDescending<OwnedPokemon> { it.isInParty }.thenBy { it.partySlot })
            .firstNotNullOfOrNull { mon ->
              val nextMove =
                mon.pendingMoves.firstOrNull { move ->
                  pendingMoveKey(mon.uid, move.name) !in resolvedKeys
                }
              nextMove?.let { mon to it }
            }
        } else {
          null
        }
      }.collectLatest { pendingPair ->
        if (pendingPair != null) {
          val (pendingOwner, nextMove) = pendingPair
          _activeModal.value =
            ActiveModal.MoveLearnPrompt(
              pokemonUid = pendingOwner.uid,
              pokemonName = pendingOwner.displayName,
              currentMoves = pendingOwner.moves,
              newMove = nextMove,
            )
        }
      }
    }
  }

  fun onAppResume() = sound.onAppResume()

  fun onAppPause() {
    sound.onAppPause()
    val currentBattle = _battleState.value
    if (currentBattle != null && currentBattle.isAnimating && currentBattle.outcome == BattleOutcome.ONGOING) {
      _battleState.value =
        currentBattle.copy(
          isAnimating = false,
          isThrowingBall = false,
          captureBallShakes = 0,
          isPlayerTurn = true,
        )
    }
    triggerBackgroundCloudBackup()
  }

  fun onAuthSessionKeyChanged(sessionKey: String) {
    if (activeAuthSessionKey == sessionKey) return
    activeAuthSessionKey = sessionKey
    resetNavigationToSplash()
  }

  fun clearAuthSessionKey() {
    activeAuthSessionKey = null
  }

  fun resetNavigationToSplash() {
    starterResetAuthorized = false
    _resolvedPendingMoveKeys.value = emptySet()
    _battleState.value = null
    _activeModal.value = null
    _activeSubPage.value = null
    _houseInterior.value = null
    _selectedPokedexSpecies.value = null
    _currentTab.value = GameTab.WORLD
    _appStage.value = AppStage.SPLASH
  }

  fun triggerAdventureCloudBackup() = triggerBackgroundCloudBackup()

  private fun triggerBackgroundCloudBackup() {
    val authUser = (authRepository.sessionState.value as? AuthSessionState.Authenticated)?.user ?: return
    viewModelScope.launch {
      if (isOnline.value) {
        syncRepository.pushLocalSaveToCloud(authUser)
      } else {
        prefs.markPendingCloudSync(true)
      }
    }
  }

  fun clearBanner() {
    _bannerMessage.value = null
  }

  fun showBanner(msg: String) {
    _bannerMessage.value = msg
  }

  fun continueAdventure() {
    haptics.tap()
    sound.onAppResume()
    _appStage.value = AppStage.PLAYING
    _currentTab.value = GameTab.WORLD
  }

  fun goToStarterSelect() {
    haptics.tap()
    if (hasSavedGame.value) {
      openModal(ActiveModal.NewAdventureResetConfirm)
    } else {
      starterResetAuthorized = false
      _appStage.value = AppStage.STARTER_SELECT
    }
  }

  fun confirmResetAdventureForStarter() {
    haptics.tap()
    starterResetAuthorized = true
    _activeModal.value = null
    _appStage.value = AppStage.STARTER_SELECT
  }

  fun startNewAdventure(trainerName: String, starterSpeciesId: Int) {
    if (_isStartingAdventure.value) return
    _isStartingAdventure.value = true
    haptics.captureSuccess()
    viewModelScope.launch {
      try {
        starterMutex.withLock {
          val hasSave = repo.hasActiveSave()
          when (
            val outcome =
              repo.tryStartNewGameSafely(
                trainerName = trainerName,
                starterSpeciesId = starterSpeciesId,
                explicitResetAuthorized = starterResetAuthorized || !hasSave,
              )
          ) {
            is StarterStartOutcome.Started -> {
              starterResetAuthorized = false
              _resolvedPendingMoveKeys.value = emptySet()
              _currentTab.value = GameTab.WORLD
              _appStage.value = AppStage.PLAYING
              sound.onAppResume()
              outcome.achievement?.let { onAchievementUnlocked(it) }
              triggerBackgroundCloudBackup()
              showBanner("Welcome to PokéRealm, ${trainerName.trim().ifBlank { "Ashwin" }}!")
            }
            is StarterStartOutcome.Rejected -> showBanner(outcome.message)
          }
        }
      } finally {
        _isStartingAdventure.value = false
      }
    }
  }

  fun selectTab(tab: GameTab) {
    haptics.tap()
    _activeSubPage.value = null
    _houseInterior.value = null
    _selectedPokedexSpecies.value = null
    _currentTab.value = tab
  }

  fun openSettings() {
    haptics.tap()
    _activeSubPage.value = ActiveSubPage.SETTINGS
  }

  fun openStore() {
    haptics.tap()
    _activeSubPage.value = ActiveSubPage.STORE
  }

  fun openHouseInterior(title: String, subtitle: String, biome: NatureBiome) {
    haptics.tap()
    sound.playStep()
    stopPlayerMovement()
    _houseInterior.value = HouseInteriorState(title = title, subtitle = subtitle, biome = biome)
    _activeSubPage.value = ActiveSubPage.HOUSE_INTERIOR
  }

  fun restInsideHouse() {
    haptics.captureSuccess()
    sound.playHeal()
    viewModelScope.launch {
      repo.healParty()
      showBanner("Rested comfortably! Your party's HP and move PP are fully restored.")
    }
  }

  fun closeSubPage() {
    haptics.tap()
    _activeSubPage.value = null
    _houseInterior.value = null
  }

  fun openModal(modal: ActiveModal) {
    haptics.tap()
    _activeModal.value = modal
  }

  fun dismissModal() {
    val current = _activeModal.value
    if (current is ActiveModal.MoveLearnPrompt) {
      declineMoveLearn(current.pokemonUid, current.newMove)
      return
    }
    _activeModal.value = null
  }

  fun confirmMoveReplacement(pokemonUid: Long, slotIndex: Int, newMove: PokemonMove) {
    haptics.captureSuccess()
    val key = pendingMoveKey(pokemonUid, newMove.name)
    _resolvedPendingMoveKeys.update { it + key }
    _activeModal.value = null
    viewModelScope.launch {
      val updated = repo.learnOrReplaceMove(pokemonUid, slotIndex, newMove)
      if (updated != null) {
        sound.playCaptureSuccess()
        triggerBackgroundCloudBackup()
        showBanner("${updated.displayName} learned ${newMove.name}!")
      } else {
        _resolvedPendingMoveKeys.update { it - key }
      }
    }
  }

  fun declineMoveLearn(pokemonUid: Long, newMove: PokemonMove) {
    haptics.tap()
    val key = pendingMoveKey(pokemonUid, newMove.name)
    _resolvedPendingMoveKeys.update { it + key }
    _activeModal.value = null
    viewModelScope.launch {
      val updated = repo.declinePendingMove(pokemonUid, newMove.name)
      if (updated != null) {
        triggerBackgroundCloudBackup()
        showBanner("${updated.displayName} did not learn ${newMove.name}.")
      } else {
        _resolvedPendingMoveKeys.update { it - key }
      }
    }
  }

  fun confirmEvolutionChoice(pokemonUid: Long, targetSpeciesId: Int, consumedItemId: String?) =
    inventoryCoordinator.confirmEvolutionChoice(pokemonUid, targetSpeciesId, consumedItemId)

  fun triggerManualEvolution(pokemonUid: Long) = inventoryCoordinator.triggerManualEvolution(pokemonUid)

  fun updatePokedexQuery(query: String) {
    _pokedexFilter.value = _pokedexFilter.value.copy(query = query)
  }

  fun updatePokedexTypeFilter(type: String?) {
    val current = _pokedexFilter.value.typeFilter
    _pokedexFilter.value = _pokedexFilter.value.copy(typeFilter = if (current == type) null else type)
  }

  fun updatePokedexDiscoveryFilter(filter: PokedexDiscoveryFilter) {
    _pokedexFilter.value = _pokedexFilter.value.copy(discoveryFilter = filter)
  }

  fun updatePokedexSortOrder(sort: PokedexSortOrder) {
    _pokedexFilter.value = _pokedexFilter.value.copy(sortOrder = sort)
  }

  fun openPokedexDetail(species: PokemonSpecies) {
    haptics.tap()
    _selectedPokedexSpecies.value = species
    viewModelScope.launch {
      val hydratedLocal = catalogRepo.hydrateMovesAndAbilities(species, allowNetwork = false)
      if (hydratedLocal != species && _selectedPokedexSpecies.value?.id == species.id) {
        _selectedPokedexSpecies.value = hydratedLocal
      }
      if (isOnline.value && catalogRepo.needsDetailOrCacheEnrichment(hydratedLocal)) {
        val enriched = catalogRepo.enrichSpeciesDetail(species.id)
        if (enriched != null && _selectedPokedexSpecies.value?.id == enriched.id) {
          _selectedPokedexSpecies.value = enriched
        }
      }
    }
  }

  fun refreshPokedexDetail(speciesId: Int) {
    if (!isOnline.value) {
      showBanner("Offline: cannot refresh details without internet connection.")
      return
    }
    haptics.tap()
    viewModelScope.launch {
      val enriched = catalogRepo.enrichSpeciesDetail(speciesId, forceRefresh = true)
      if (enriched != null && _selectedPokedexSpecies.value?.id == speciesId) {
        _selectedPokedexSpecies.value = enriched
        showBanner("Updated details for ${enriched.displayName}!")
      } else {
        showBanner("Could not fetch details right now. Cached entry preserved.")
      }
    }
  }

  fun closePokedexDetail() {
    _selectedPokedexSpecies.value = null
  }

  fun syncFullCatalog(forceRefresh: Boolean = true, silent: Boolean = false) {
    if (!isOnline.value) {
      if (!silent) showBanner("Offline mode: browsing cached Pokédex catalog.")
      return
    }
    if (_syncState.value is SyncUiState.Syncing) return
    viewModelScope.launch {
      if (!forceRefresh && catalogRepo.isCatalogCacheValid()) return@launch
      _syncState.value = SyncUiState.Syncing
      val res = catalogRepo.syncFullCatalog(forceRefresh = forceRefresh)
      res
        .onSuccess { count ->
          _syncState.value = SyncUiState.Success(count)
          if (!silent) showBanner("Synchronized $count Pokémon from catalog!")
        }
        .onFailure { err ->
          _syncState.value = SyncUiState.Error(err.message ?: "Sync failed")
          if (!silent) showBanner("Offline fallback active (${err.message ?: "network error"})")
        }
    }
  }

  fun stopPlayerMovement() {
    moveIdleResetJob?.cancel()
    moveIdleResetJob = null
    _playerCharacterState.value = _playerCharacterState.value.copy(isMoving = false)
  }

  fun movePlayer(dx: Int, dy: Int) {
    if (_battleState.value != null || _activeModal.value != null || battleCoordinator.battleLaunchInFlight) {
      stopPlayerMovement()
      return
    }
    val profile = trainerProfile.value ?: return
    val safeZoneId = StoryProgressionEngine.resolveSafeCurrentZoneId(profile, SeedCatalog.zones)
    val zone = SeedCatalog.zoneById(safeZoneId)
    val newFacing = WorldCollisionEngine.directionFromDelta(dx, dy, _playerCharacterState.value.facing)
    val nx = profile.playerX + dx
    val ny = profile.playerY + dy

    if (!WorldCollisionEngine.canMoveTo(zone, nx, ny)) {
      _playerCharacterState.value = _playerCharacterState.value.copy(facing = newFacing, isMoving = false)
      haptics.tap()
      return
    }

    _playerCharacterState.value =
      PlayerCharacterState(
        facing = newFacing,
        isMoving = true,
        walkStepToggle = !_playerCharacterState.value.walkStepToggle,
      )
    moveIdleResetJob?.cancel()
    moveIdleResetJob =
      viewModelScope.launch {
        delay(230L)
        _playerCharacterState.value = _playerCharacterState.value.copy(isMoving = false)
      }

    val targetTile = zone.grid[ny][nx]
    sound.playStep()

    when (targetTile) {
      TileType.PORTAL_NEXT -> {
        zone.nextZoneId?.let { nextZoneId ->
          stopPlayerMovement()
          enterPortalZone(nextZoneId, spawnX = 1, spawnY = 4, isForward = true)
          return
        }
      }
      TileType.PORTAL_PREV -> {
        zone.prevZoneId?.let { prevZoneId ->
          stopPlayerMovement()
          enterPortalZone(prevZoneId, spawnX = 8, spawnY = 7, isForward = false)
          return
        }
      }
      else -> Unit
    }

    viewModelScope.launch {
      repo.saveTrainerPosition(zone.id, nx, ny, addSteps = 1)
      if (targetTile == TileType.GRASS && Random.nextFloat() < 0.28f) {
        stopPlayerMovement()
        triggerWildEncounter(zone)
      }
    }
  }

  fun switchZone(zoneId: String) {
    val profile = trainerProfile.value ?: return
    stopPlayerMovement()
    haptics.tap()
    when (val decision = StoryProgressionEngine.evaluateZoneEntry(profile, zoneId, SeedCatalog.zones)) {
      is RegionEntryDecision.Locked -> showBanner(decision.message)
      is RegionEntryDecision.Allowed -> {
        viewModelScope.launch {
          when (val persisted = repo.switchClassicRegion(decision.zone.id, spawnX = 4, spawnY = 4, addSteps = 0)) {
            is RegionEntryDecision.Allowed -> showBanner("Fast-traveled to ${persisted.zone.name}")
            is RegionEntryDecision.Locked -> showBanner(persisted.message)
          }
        }
      }
    }
  }

  private fun enterPortalZone(zoneId: String, spawnX: Int, spawnY: Int, isForward: Boolean) {
    val profile = trainerProfile.value ?: return
    stopPlayerMovement()
    haptics.tap()
    when (val decision = StoryProgressionEngine.evaluateZoneEntry(profile, zoneId, SeedCatalog.zones)) {
      is RegionEntryDecision.Locked -> showBanner(decision.message)
      is RegionEntryDecision.Allowed -> {
        viewModelScope.launch {
          when (val persisted = repo.switchClassicRegion(decision.zone.id, spawnX = spawnX, spawnY = spawnY, addSteps = 1)) {
            is RegionEntryDecision.Allowed -> {
              val verb = if (isForward) "Entered" else "Returned to"
              showBanner("$verb ${persisted.zone.name}!")
            }
            is RegionEntryDecision.Locked -> showBanner(persisted.message)
          }
        }
      }
    }
  }

  fun faceAndInteract(targetX: Int, targetY: Int) {
    val profile = trainerProfile.value ?: return
    val facing =
      WorldCollisionEngine.directionFromDelta(
        targetX - profile.playerX,
        targetY - profile.playerY,
        _playerCharacterState.value.facing,
      )
    _playerCharacterState.value = _playerCharacterState.value.copy(facing = facing, isMoving = false)
    interactAtCurrentTile()
  }

  fun interactAtCurrentTile() {
    val profile = trainerProfile.value ?: return
    val safeZoneId = StoryProgressionEngine.resolveSafeCurrentZoneId(profile, SeedCatalog.zones)
    val zone = SeedCatalog.zoneById(safeZoneId)
    val isBossDefeated = StoryProgressionEngine.isRegionBossDefeated(profile, zone.id)
    val isNextLocked = zone.nextZoneId != null && !StoryProgressionEngine.isZoneUnlocked(profile, zone.nextZoneId)
    val interaction =
      WorldInteractionManager.findNearbyInteraction(
        zone = zone,
        playerX = profile.playerX,
        playerY = profile.playerY,
        facing = _playerCharacterState.value.facing,
        isBossDefeated = isBossDefeated,
        isNextPortalLocked = isNextLocked,
      ) ?: return

    stopPlayerMovement()
    when (interaction.kind) {
      InteractionKind.SHRINE -> triggerHealingShrine()
      InteractionKind.MART -> openStore()
      InteractionKind.HOUSE ->
        openHouseInterior("${zone.name} Cottage", "Cozy Trainer Lodge", biomeFromWorldZone(zone.id))
      InteractionKind.RIVAL -> startBossBattle(zone)
      InteractionKind.SIGN -> showZoneSign(zone)
      InteractionKind.TALL_GRASS -> triggerWildEncounter(zone)
      InteractionKind.PORTAL_NEXT -> zone.nextZoneId?.let { enterPortalZone(it, spawnX = 1, spawnY = 4, isForward = true) }
      InteractionKind.PORTAL_PREV -> zone.prevZoneId?.let { enterPortalZone(it, spawnX = 8, spawnY = 7, isForward = false) }
      else -> Unit
    }
  }

  fun searchTallGrass() {
    val profile = trainerProfile.value ?: return
    val zone = SeedCatalog.zoneById(StoryProgressionEngine.resolveSafeCurrentZoneId(profile, SeedCatalog.zones))
    stopPlayerMovement()
    triggerWildEncounter(zone)
  }

  private fun showZoneSign(zone: WorldZone) {
    val profile = trainerProfile.value
    val meta = ClassicStoryCatalog.metadataFor(zone.id)
    val bossCleared = profile != null && StoryProgressionEngine.isRegionBossDefeated(profile, zone.id)
    val nextZoneName = zone.nextZoneId?.let { SeedCatalog.zoneById(it).name }
    viewModelScope.launch {
      val wildNames = repo.getZoneWildPreviewNames(zone, limit = 6)
      val typeLabels = zone.preferredTypes.joinToString(", ") { t -> t.replaceFirstChar { it.uppercase() } }
      val bossLine =
        if (bossCleared) {
          "Status: ${zone.bossTrainerName} defeated • ${meta?.badgeName ?: "Badge"} earned!"
        } else {
          val unlockNote = nextZoneName?.let { " and unlock $it" }.orEmpty()
          "Challenge ${zone.bossTrainerName} (Lv.${zone.bossLevel}) to earn the ${meta?.badgeName ?: "Regional Badge"}$unlockNote!"
        }
      openModal(
        ActiveModal.SignInfo(
          title = zone.name,
          message = "${zone.subtitle}\n\nHabitats: $typeLabels\nWild Pokémon spotted: ${wildNames.joinToString(", ")}.\n\n$bossLine",
        )
      )
    }
  }

  private fun triggerHealingShrine() {
    haptics.captureSuccess()
    sound.playHeal()
    viewModelScope.launch {
      repo.healParty()
      openModal(ActiveModal.ShrineHeal("Your entire party's HP and move PP have been fully restored!"))
    }
  }

  fun triggerWildEncounter(zone: WorldZone) = battleCoordinator.triggerWildEncounter(zone)
  fun startBossBattle(zone: WorldZone) = battleCoordinator.startBossBattle(zone)
  fun startAdventureBattle(request: AdventureBattleRequest) = battleCoordinator.startAdventureBattle(request)
  fun setBattleSubMenu(menu: BattleSubMenu) = battleCoordinator.setBattleSubMenu(menu)
  fun useMove(moveIndex: Int) = battleCoordinator.useMove(moveIndex)
  fun throwBall(ballItemId: String) = battleCoordinator.throwBall(ballItemId)
  fun usePotionInBattle(potionItemId: String) = battleCoordinator.usePotionInBattle(potionItemId)
  fun switchBattlePokemon(partyIndex: Int) = battleCoordinator.switchBattlePokemon(partyIndex)
  fun attemptRunBattle() = battleCoordinator.attemptRunBattle()
  fun closeBattle() = battleCoordinator.closeBattle()

  fun setPartyLead(uid: Long) {
    haptics.tap()
    viewModelScope.launch {
      repo.setPartyLead(uid)
      showBanner("Updated Lead Pokémon!")
    }
  }

  fun togglePartyMembership(uid: Long) {
    haptics.tap()
    viewModelScope.launch {
      val msg = repo.togglePartyMembership(uid)
      if (msg != null) showBanner(msg)
    }
  }

  fun requestTransferPokemon(uid: Long) = inventoryCoordinator.requestTransferPokemon(uid)
  fun selectTransferRecipient(recipientUid: Long) = inventoryCoordinator.selectTransferRecipient(recipientUid)
  fun confirmTransferPokemon() = inventoryCoordinator.confirmTransferPokemon()
  fun dismissTransferModal() = inventoryCoordinator.dismissTransferModal()
  fun useItemOnPokemon(itemId: String, pokemonUid: Long) = inventoryCoordinator.useItemOnPokemon(itemId, pokemonUid)
  fun buyItem(itemId: String, quantity: Int = 1) = inventoryCoordinator.buyItem(itemId, quantity)

  fun setBgmEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setBgmEnabled(enabled) }
  fun setSfxEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setSfxEnabled(enabled) }
  fun setAudioVolume(volume: Float) = viewModelScope.launch { prefs.setAudioVolume(volume) }
  fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setHapticsEnabled(enabled) }
  fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setNotificationsEnabled(enabled) }
  fun setImmersiveMode(enabled: Boolean) = viewModelScope.launch { prefs.setImmersiveMode(enabled) }
  fun setSidebarCollapsed(collapsed: Boolean) = viewModelScope.launch { prefs.setSidebarCollapsed(collapsed) }
  fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { prefs.setDarkTheme(enabled) }

  fun saveGameManually() {
    val profile = trainerProfile.value ?: return
    haptics.captureSuccess()
    viewModelScope.launch {
      repo.saveTrainerPosition(profile.currentZoneId, profile.playerX, profile.playerY, addSteps = 0)
      val authUser = (authRepository.sessionState.value as? AuthSessionState.Authenticated)?.user
      if (authUser != null && isOnline.value) {
        syncRepository.pushLocalSaveToCloud(authUser)
          .onSuccess { v -> showBanner("Saved & synced to Cloud (v$v)!") }
          .onFailure { showBanner("Saved locally. Cloud sync queued for reconnect.") }
      } else if (authUser != null) {
        prefs.markPendingCloudSync(true)
        showBanner("Saved locally. Will sync when online.")
      } else {
        showBanner("Game saved locally!")
      }
    }
  }

  fun notifyAchievementUnlocked(achievement: Achievement) = onAchievementUnlocked(achievement)

  private fun onAchievementUnlocked(achievement: Achievement) {
    showBanner("Achievement Unlocked: ${achievement.title}!")
    notifier.notifyAchievement(
      title = achievement.title,
      message = achievement.description,
      enabled = settings.value.notificationsEnabled,
    )
  }

  fun handleBackPress(): Boolean {
    if (_activeModal.value != null) {
      dismissModal()
      return true
    }
    if (_activeSubPage.value != null) {
      _activeSubPage.value = null
      _houseInterior.value = null
      return true
    }
    val battle = _battleState.value
    if (battle != null) {
      if (battle.outcome != BattleOutcome.ONGOING) {
        closeBattle()
        return true
      }
      if (battle.subMenu != BattleSubMenu.MAIN) {
        setBattleSubMenu(BattleSubMenu.MAIN)
        return true
      }
      _activeModal.value = ActiveModal.BattleRunConfirm
      return true
    }
    if (_selectedPokedexSpecies.value != null) {
      _selectedPokedexSpecies.value = null
      return true
    }
    return when (_appStage.value) {
      AppStage.SPLASH -> false
      AppStage.STARTER_SELECT -> {
        starterResetAuthorized = false
        _appStage.value = AppStage.SPLASH
        true
      }
      AppStage.PLAYING -> {
        if (_currentTab.value != GameTab.WORLD) {
          _currentTab.value = GameTab.WORLD
          true
        } else {
          _activeModal.value = ActiveModal.ExitConfirm
          true
        }
      }
    }
  }
}
