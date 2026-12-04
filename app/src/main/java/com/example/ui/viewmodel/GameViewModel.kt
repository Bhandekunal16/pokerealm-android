package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.PokeRealmApp
import com.example.data.local.PokedexEntryEntity
import com.example.data.local.SeedCatalog
import com.example.data.prefs.GameSettings
import com.example.data.worker.CatalogSyncScheduler
import com.example.data.repository.EvolutionItemUseResult
import com.example.data.repository.StarterStartOutcome
import com.example.domain.battle.BattleAction
import com.example.domain.battle.BattleEngine
import com.example.domain.battle.TrainerBattleManager
import com.example.domain.model.Achievement
import com.example.domain.model.AdventureBattleRequest
import com.example.domain.model.AuthSessionState
import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleState
import com.example.domain.model.BattleSubMenu
import com.example.domain.model.BossChallengeDecision
import com.example.domain.model.CatalogSyncState
import com.example.domain.model.ClassicStoryCatalog
import com.example.domain.model.EvolutionRequirement
import com.example.domain.model.InventoryItem
import com.example.domain.model.ItemCategory
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokedexCatalogRow
import com.example.domain.model.PokedexDiscoveryFilter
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
import com.example.domain.progression.EvolutionEngine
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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.roundToInt
import kotlin.random.Random

enum class AppStage {
  SPLASH,
  STARTER_SELECT,
  PLAYING,
}

enum class GameTab {
  WORLD,
  PARTY,
  POKEDEX,
  BAG,
  TRAINER,
}

sealed interface ActiveModal {
  data class ShrineHeal(val message: String) : ActiveModal
  data class SignInfo(val title: String, val message: String) : ActiveModal
  data class Evolution(val beforeName: String, val afterSpecies: PokemonSpecies) : ActiveModal
  data class MoveLearnPrompt(
    val pokemonUid: Long,
    val pokemonName: String,
    val currentMoves: List<PokemonMove>,
    val newMove: PokemonMove,
  ) : ActiveModal
  data class EvolutionChoice(
    val pokemonUid: Long,
    val pokemonName: String,
    val options: List<EvolutionRequirement>,
    val consumedItemId: String?,
  ) : ActiveModal
  data object NewAdventureResetConfirm : ActiveModal
  data object ExitConfirm : ActiveModal
  data object BattleRunConfirm : ActiveModal
}

enum class ActiveSubPage {
  SETTINGS,
  STORE,
  HOUSE_INTERIOR,
}

data class HouseInteriorState(
  val title: String,
  val subtitle: String,
  val biome: com.example.ui.components.NatureBiome,
)

sealed interface SyncUiState {
  data object Idle : SyncUiState
  data object Syncing : SyncUiState
  data class Success(val syncedCount: Int) : SyncUiState
  data class Error(val message: String) : SyncUiState
}

data class BattleCompletionEvent(
  val outcome: BattleOutcome,
  val speciesId: Int,
  val isDungeonBoss: Boolean,
  val isLegendaryEncounter: Boolean,
  val adventureLocationId: String,
)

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
    repo.allSpecies.stateIn(viewModelScope, SharingStarted.Eagerly, SeedCatalog.initialSpecies)

  val starterOptions: StateFlow<List<PokemonSpecies>> =
    speciesCatalog
      .map { list ->
        val byId = SeedCatalog.initialSpecies.associateBy { it.id } + list.associateBy { it.id }
        StarterCatalogConfig.filterEligibleStarters(byId)
      }
      .stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        StarterCatalogConfig.filterEligibleStarters(SeedCatalog.initialSpecies.associateBy { it.id }),
      )

  val inventory: StateFlow<List<InventoryItem>> =
    repo.inventory.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val pokedexEntries: StateFlow<Map<Int, PokedexEntryEntity>> =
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
  private var battleLaunchInFlight = false
  private var starterResetAuthorized = false
  private val starterMutex = Mutex()
  private val battleEngine = BattleEngine()
  private val battleTurnMutex = Mutex()
  private val itemActionMutex = Mutex()

  private fun pendingMoveKey(pokemonUid: Long, moveName: String): String =
    "$pokemonUid:${moveName.trim().lowercase()}"

  init {
    viewModelScope.launch {
      repo.ensureSeeded()
      val cacheValid = catalogRepo.isCatalogCacheValid()
      runCatching {
        CatalogSyncScheduler.scheduleInitialAndPeriodicSync(
          context = app,
          shouldRunImmediateSync = !cacheValid,
          policy = catalogRepo.cachePolicy,
        )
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
    triggerBackgroundCloudBackup()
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
            is StarterStartOutcome.Rejected -> {
              showBanner(outcome.message)
            }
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

  fun openHouseInterior(
    title: String,
    subtitle: String,
    biome: com.example.ui.components.NatureBiome,
  ) {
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

  fun confirmEvolutionChoice(pokemonUid: Long, targetSpeciesId: Int, consumedItemId: String?) {
    haptics.tap()
    viewModelScope.launch {
      itemActionMutex.withLock {
        val beforeName = allOwned.value.firstOrNull { it.uid == pokemonUid }?.displayName ?: "Pokémon"
        when (val res = repo.evolvePokemonWithTarget(pokemonUid, targetSpeciesId, consumedItemId)) {
          is EvolutionItemUseResult.Evolved -> {
            res.achievements.forEach { onAchievementUnlocked(it) }
            haptics.evolve()
            sound.playCaptureSuccess()
            _activeModal.value = ActiveModal.Evolution(beforeName, res.targetSpecies)
            triggerBackgroundCloudBackup()
          }
          is EvolutionItemUseResult.Rejected -> {
            _activeModal.value = null
            showBanner(res.message)
          }
          is EvolutionItemUseResult.NeedsBranchChoice -> Unit
        }
      }
    }
  }

  fun triggerManualEvolution(pokemonUid: Long) {
    val mon = allOwned.value.firstOrNull { it.uid == pokemonUid } ?: return
    val species = speciesCatalog.value.firstOrNull { it.id == mon.speciesId } ?: return
    val eligible = EvolutionEngine.eligibleLevelOrFriendshipEvolutions(mon, species)
    when {
      eligible.isEmpty() -> {
        showBanner("${mon.displayName} is not ready to evolve yet.")
      }
      eligible.size == 1 -> {
        confirmEvolutionChoice(mon.uid, eligible.first().targetSpeciesId, consumedItemId = null)
      }
      else -> {
        openModal(
          ActiveModal.EvolutionChoice(
            pokemonUid = mon.uid,
            pokemonName = mon.displayName,
            options = eligible,
            consumedItemId = null,
          )
        )
      }
    }
  }

  // --- Pokédex Filtering & Catalog Sync ---
  fun updatePokedexQuery(query: String) {
    _pokedexFilter.value = _pokedexFilter.value.copy(query = query)
  }

  fun updatePokedexTypeFilter(type: String?) {
    val current = _pokedexFilter.value.typeFilter
    _pokedexFilter.value =
      _pokedexFilter.value.copy(typeFilter = if (current == type) null else type)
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
      if (!forceRefresh && catalogRepo.isCatalogCacheValid()) {
        return@launch
      }
      _syncState.value = SyncUiState.Syncing
      val res = catalogRepo.syncFullCatalog(forceRefresh = forceRefresh)
      res
        .onSuccess { count ->
          _syncState.value = SyncUiState.Success(count)
          if (!silent) showBanner("Synchronized $count Pokémon from catalog!")
        }
        .onFailure { err ->
          _syncState.value = SyncUiState.Error(err.message ?: "Sync failed")
          if (!silent) {
            showBanner("Offline fallback active (${err.message ?: "network error"})")
          }
        }
    }
  }

  // --- World Navigation ---
  fun stopPlayerMovement() {
    moveIdleResetJob?.cancel()
    moveIdleResetJob = null
    _playerCharacterState.value = _playerCharacterState.value.copy(isMoving = false)
  }

  fun movePlayer(dx: Int, dy: Int) {
    if (_battleState.value != null || _activeModal.value != null || battleLaunchInFlight) {
      stopPlayerMovement()
      return
    }
    val profile = trainerProfile.value ?: return
    val safeZoneId = StoryProgressionEngine.resolveSafeCurrentZoneId(profile, SeedCatalog.zones)
    val zone = SeedCatalog.zoneById(safeZoneId)
    val newFacing =
      WorldCollisionEngine.directionFromDelta(dx, dy, _playerCharacterState.value.facing)

    val nx = profile.playerX + dx
    val ny = profile.playerY + dy

    if (!WorldCollisionEngine.canMoveTo(zone, nx, ny)) {
      _playerCharacterState.value =
        _playerCharacterState.value.copy(facing = newFacing, isMoving = false)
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
        val nextZoneId = zone.nextZoneId
        if (nextZoneId != null) {
          stopPlayerMovement()
          when (val decision = StoryProgressionEngine.evaluateZoneEntry(profile, nextZoneId, SeedCatalog.zones)) {
            is RegionEntryDecision.Locked -> {
              haptics.tap()
              showBanner(decision.message)
            }
            is RegionEntryDecision.Allowed -> {
              viewModelScope.launch {
                when (val persistedDecision = repo.switchClassicRegion(nextZoneId, spawnX = 1, spawnY = 4, addSteps = 1)) {
                  is RegionEntryDecision.Allowed -> showBanner("Entered ${persistedDecision.zone.name}!")
                  is RegionEntryDecision.Locked -> showBanner(persistedDecision.message)
                }
              }
            }
          }
          return
        }
      }
      TileType.PORTAL_PREV -> {
        val prevZoneId = zone.prevZoneId
        if (prevZoneId != null) {
          stopPlayerMovement()
          viewModelScope.launch {
            when (val decision = repo.switchClassicRegion(prevZoneId, spawnX = 8, spawnY = 7, addSteps = 1)) {
              is RegionEntryDecision.Allowed -> showBanner("Returned to ${decision.zone.name}!")
              is RegionEntryDecision.Locked -> showBanner(decision.message)
            }
          }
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
      is RegionEntryDecision.Locked -> {
        showBanner(decision.message)
      }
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
    val dx = targetX - profile.playerX
    val dy = targetY - profile.playerY
    val facing =
      WorldCollisionEngine.directionFromDelta(dx, dy, _playerCharacterState.value.facing)
    _playerCharacterState.value =
      _playerCharacterState.value.copy(facing = facing, isMoving = false)
    interactAtCurrentTile()
  }

  fun interactAtCurrentTile() {
    val profile = trainerProfile.value ?: return
    val safeZoneId = StoryProgressionEngine.resolveSafeCurrentZoneId(profile, SeedCatalog.zones)
    val zone = SeedCatalog.zoneById(safeZoneId)
    val isBossDefeated = StoryProgressionEngine.isRegionBossDefeated(profile, zone.id)
    val isNextLocked =
      zone.nextZoneId != null && !StoryProgressionEngine.isZoneUnlocked(profile, zone.nextZoneId)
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
        openHouseInterior(
          title = "${zone.name} Cottage",
          subtitle = "Cozy Trainer Lodge",
          biome = com.example.ui.components.biomeFromWorldZone(zone.id),
        )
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
    val safeZoneId = StoryProgressionEngine.resolveSafeCurrentZoneId(profile, SeedCatalog.zones)
    val zone = SeedCatalog.zoneById(safeZoneId)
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
      val typeLabels =
        zone.preferredTypes.joinToString(", ") { t -> t.replaceFirstChar { it.uppercase() } }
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
          message =
            "${zone.subtitle}\n\nHabitats: $typeLabels\nWild Pokémon spotted: ${wildNames.joinToString(", ")}.\n\n$bossLine",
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

  fun triggerWildEncounter(zone: WorldZone) {
    if (_battleState.value != null || battleLaunchInFlight) return
    val activeParty = party.value
    val firstAliveIdx = activeParty.indexOfFirst { !it.isFainted }
    if (firstAliveIdx < 0) {
      triggerHealingShrine()
      return
    }
    battleLaunchInFlight = true
    viewModelScope.launch {
      try {
        val species = repo.pickWildEncounterSpecies(zone, enrichOnline = isOnline.value)
        repo.markPokedexSeenAndCaught(species.id, caught = false)
        val level = Random.nextInt(zone.minLevel, zone.maxLevel + 1)
        startBattle(
          species = species,
          level = level,
          zoneName = zone.name,
          isTrainerBattle = false,
          trainerName = null,
          activeIndex = firstAliveIdx,
        )
      } finally {
        battleLaunchInFlight = false
      }
    }
  }

  fun startBossBattle(zone: WorldZone) {
    if (_battleState.value != null || _activeModal.value != null || battleLaunchInFlight) return
    val profile = trainerProfile.value ?: return
    when (val decision = StoryProgressionEngine.evaluateBossChallenge(profile, zone, SeedCatalog.zones)) {
      is BossChallengeDecision.LockedRegion -> {
        haptics.tap()
        showBanner(decision.message)
        return
      }
      is BossChallengeDecision.AlreadyDefeated -> {
        haptics.tap()
        showBanner(decision.message)
        return
      }
      is BossChallengeDecision.Allowed -> Unit
    }

    val activeParty = party.value
    val firstAliveIdx = activeParty.indexOfFirst { !it.isFainted }
    if (firstAliveIdx < 0) {
      triggerHealingShrine()
      return
    }
    battleLaunchInFlight = true
    viewModelScope.launch {
      try {
        val roster =
          TrainerBattleManager.buildClassicBossRoster(zone) { id ->
            val raw = repo.getSpecies(id) ?: return@buildClassicBossRoster null
            if (isOnline.value && catalogRepo.needsDetailOrCacheEnrichment(raw)) {
              catalogRepo.enrichSpeciesDetail(raw.id) ?: raw
            } else {
              catalogRepo.hydrateMovesAndAbilities(raw, allowNetwork = false)
            }
          }
        roster.forEach { member -> repo.markPokedexSeenAndCaught(member.species.id, caught = false) }
        val aceSpecies =
          roster.lastOrNull()?.species
            ?: repo.getSpecies(zone.bossSpeciesId)
            ?: SeedCatalog.initialSpecies.first { it.id == 17 }
        val badgeName = ClassicStoryCatalog.metadataFor(zone.id)?.badgeName ?: "Regional Badge"
        startBattle(
          species = aceSpecies,
          level = zone.bossLevel,
          zoneName = zone.name,
          isTrainerBattle = true,
          trainerName = zone.bossTrainerName,
          activeIndex = firstAliveIdx,
          classicBossZoneId = zone.id,
          trainerRoster = roster,
          customIntroLog = "${zone.bossTrainerName} challenges you for the $badgeName!",
        )
      } finally {
        battleLaunchInFlight = false
      }
    }
  }

  fun startAdventureBattle(request: AdventureBattleRequest) {
    if (_battleState.value != null || battleLaunchInFlight) return
    val activeParty = party.value
    val firstAliveIdx = activeParty.indexOfFirst { !it.isFainted }
    if (firstAliveIdx < 0) {
      triggerHealingShrine()
      return
    }
    battleLaunchInFlight = true
    viewModelScope.launch {
      try {
        val roster =
          TrainerBattleManager.buildAdventureTrainerRoster(request) { id ->
            val raw = repo.getSpecies(id) ?: return@buildAdventureTrainerRoster null
            catalogRepo.hydrateMovesAndAbilities(raw, allowNetwork = false)
          }
        if (roster.isNotEmpty()) {
          roster.forEach { repo.markPokedexSeenAndCaught(it.species.id, caught = false) }
        } else {
          repo.markPokedexSeenAndCaught(request.species.id, caught = false)
        }
        haptics.encounter()
        sound.playEncounter()
        sound.setBattleMode(true)
        val intro =
          when {
            request.isLegendaryEncounter ->
              "A Legendary ${request.species.displayName} descended to defend ${request.locationName}!"
            request.isDungeonBoss ->
              "${request.trainerName ?: "Dungeon Boss"} challenges you with ${roster.firstOrNull()?.species?.displayName ?: request.species.displayName}!"
            else -> null
          }
        val baseState =
          battleEngine.startBattle(
            species = request.species,
            level = request.level,
            zoneName = request.locationName,
            isTrainerBattle = request.isTrainerBattle,
            trainerName = request.trainerName,
            party = activeParty,
            activePartyIndex = firstAliveIdx,
            trainerRoster = roster,
            weather = request.weather,
            customIntroLog = intro,
          )
        _battleState.value =
          baseState.copy(
            adventureLocationId = request.locationId,
            isDungeonBoss = request.isDungeonBoss,
            isLegendaryEncounter = request.isLegendaryEncounter,
          )
      } finally {
        battleLaunchInFlight = false
      }
    }
  }

  private fun startBattle(
    species: PokemonSpecies,
    level: Int,
    zoneName: String,
    isTrainerBattle: Boolean,
    trainerName: String?,
    activeIndex: Int,
    classicBossZoneId: String? = null,
    trainerRoster: List<com.example.domain.battle.TrainerBattleMember> = emptyList(),
    customIntroLog: String? = null,
  ) {
    haptics.encounter()
    sound.playEncounter()
    sound.setBattleMode(true)
    _battleState.value =
      battleEngine.startBattle(
        species = species,
        level = level,
        zoneName = zoneName,
        isTrainerBattle = isTrainerBattle,
        trainerName = trainerName,
        party = party.value,
        activePartyIndex = activeIndex,
        trainerRoster = trainerRoster,
        classicBossZoneId = classicBossZoneId,
        customIntroLog = customIntroLog,
      )
  }

  private suspend fun persistPartyChanges(before: List<OwnedPokemon>, after: List<OwnedPokemon>) {
    val beforeByUid = before.associateBy { it.uid }
    after.forEach { updated ->
      val prev = beforeByUid[updated.uid]
      if (prev == null ||
        prev.currentHp != updated.currentHp ||
        prev.statusCondition != updated.statusCondition ||
        prev.moves != updated.moves
      ) {
        repo.updateOwnedPokemon(updated)
      }
    }
  }

  // --- Battle Controls ---
  fun setBattleSubMenu(menu: BattleSubMenu) {
    haptics.tap()
    _battleState.value = _battleState.value?.copy(subMenu = menu)
  }

  fun useMove(moveIndex: Int) {
    val initialBattle = _battleState.value ?: return
    if (!initialBattle.isPlayerTurn || initialBattle.isAnimating || initialBattle.outcome != BattleOutcome.ONGOING) return

    viewModelScope.launch {
      battleTurnMutex.withLock {
        val battle = _battleState.value ?: return@withLock
        if (!battle.isPlayerTurn || battle.isAnimating || battle.outcome != BattleOutcome.ONGOING) return@withLock

        val currentParty = party.value
        val turn = battleEngine.executeTurn(battle, currentParty, BattleAction.UseMove(moveIndex))
        if (!turn.turnAccepted) {
          _battleState.value = turn.updatedBattle
          return@withLock
        }

        if (turn.playerAttacked || turn.enemyAttacked) {
          haptics.hit(turn.superEffectiveHit)
          sound.playAttack(turn.superEffectiveHit)
        }
        persistPartyChanges(currentParty, turn.updatedParty)

        if (turn.updatedBattle.outcome == BattleOutcome.VICTORY) {
          val activeMon =
            turn.updatedParty.getOrNull(turn.updatedBattle.activePartyIndex)
              ?: turn.updatedParty.firstOrNull { !it.isFainted }
              ?: currentParty.getOrNull(battle.activePartyIndex)
              ?: return@withLock
          handleBattleVictory(turn.updatedBattle, activeMon)
        } else {
          _battleState.value = turn.updatedBattle
        }
      }
    }
  }

  private suspend fun handleBattleVictory(resolvedBattle: BattleState, activeMon: OwnedPokemon) {
    val liveState = _battleState.value
    if (liveState != null && liveState.outcome != BattleOutcome.ONGOING) return

    val expGain =
      if (resolvedBattle.enemyRoster.isNotEmpty()) {
        resolvedBattle.enemyRoster
          .sumOf { member ->
            val baseExp = PlayablePokemonMapper.baseExp(member.species)
            ((baseExp * member.level) / 4f).roundToInt().coerceAtLeast(18)
          }
          .coerceAtLeast(24)
      } else {
        val enemyBaseExp = PlayablePokemonMapper.baseExp(resolvedBattle.enemySpecies)
        ((enemyBaseExp * resolvedBattle.enemyLevel) / 4f).roundToInt().coerceAtLeast(18)
      }

    val baseCoinsGain =
      if (resolvedBattle.isTrainerBattle) {
        val teamFactor = resolvedBattle.enemyRoster.size.coerceAtLeast(1)
        resolvedBattle.enemyLevel * 28 + (teamFactor - 1) * 35
      } else {
        resolvedBattle.enemyLevel * 12
      }

    val expOutcome = repo.grantExpDetailed(activeMon.uid, expGain)
    val afterExpMon = expOutcome.updatedPokemon
    val evolvedTo = expOutcome.evolvedTo
    val evolveAchievements = expOutcome.achievements

    val classicBossZoneId = resolvedBattle.classicBossZoneId
    val totalCoinsEarned: Int
    val winAchievements: List<Achievement>
    val progressionSummary: String

    if (classicBossZoneId != null && resolvedBattle.adventureLocationId == null) {
      val bossOutcome = repo.recordClassicBossVictory(classicBossZoneId, baseCoinsGain)
      if (bossOutcome != null && bossOutcome.wasFirstTimeClear) {
        totalCoinsEarned = baseCoinsGain + bossOutcome.bonusCoinsAwarded
        winAchievements = bossOutcome.unlockedAchievements
        val badgeText = bossOutcome.newlyAwardedBadgeName?.let { " Earned $it!" }.orEmpty()
        val unlockText =
          bossOutcome.newlyUnlockedRegionId?.let { nextId ->
            " ${SeedCatalog.zoneById(nextId).name} unlocked!"
          }.orEmpty()
        progressionSummary = "$badgeText$unlockText"
      } else {
        totalCoinsEarned = 0
        winAchievements = emptyList()
        progressionSummary = " Boss already cleared (no duplicate badge awarded)."
      }
    } else {
      totalCoinsEarned = baseCoinsGain
      winAchievements = repo.recordBattleWin(baseCoinsGain, isBoss = false)
      progressionSummary = ""
    }

    (evolveAchievements + winAchievements).forEach { onAchievementUnlocked(it) }

    val levelMsg =
      if (afterExpMon.level > activeMon.level) " ${afterExpMon.displayName} grew to Lv.${afterExpMon.level}!"
      else ""
    val learnedNote =
      if (expOutcome.autoLearnedMoves.isNotEmpty()) {
        " Learned ${expOutcome.autoLearnedMoves.joinToString { it.name }}!"
      } else ""
    val queueNote =
      if (expOutcome.newlyQueuedMoves.isNotEmpty()) {
        " Wants to learn ${expOutcome.newlyQueuedMoves.joinToString { it.name }}!"
      } else ""

    sound.playCaptureSuccess()
    _battleState.value =
      resolvedBattle.copy(
        outcome = BattleOutcome.VICTORY,
        isAnimating = false,
        isPlayerTurn = false,
        earnedExp = expGain,
        earnedCoins = totalCoinsEarned,
        battleLog =
          "${resolvedBattle.battleLog} Gained $expGain EXP & $totalCoinsEarned PokéCoins!$levelMsg$learnedNote$queueNote$progressionSummary",
      )

    if (evolvedTo != null) {
      haptics.evolve()
      openModal(ActiveModal.Evolution(activeMon.displayName, evolvedTo))
    } else if (expOutcome.branchingEvolutions.isNotEmpty()) {
      openModal(
        ActiveModal.EvolutionChoice(
          pokemonUid = afterExpMon.uid,
          pokemonName = afterExpMon.displayName,
          options = expOutcome.branchingEvolutions,
          consumedItemId = null,
        )
      )
    }
    triggerBackgroundCloudBackup()
  }

  fun throwBall(ballItemId: String) {
    val initialBattle = _battleState.value ?: return
    if (!initialBattle.isPlayerTurn || initialBattle.isAnimating || initialBattle.outcome != BattleOutcome.ONGOING) return
    if (initialBattle.isTrainerBattle) {
      _battleState.value = initialBattle.copy(battleLog = "You can't catch another Trainer's Pokémon!")
      return
    }
    val item = inventory.value.firstOrNull { it.itemId == ballItemId } ?: return
    if (item.quantity <= 0) return

    viewModelScope.launch {
      battleTurnMutex.withLock {
        val battle = _battleState.value ?: return@withLock
        if (!battle.isPlayerTurn || battle.isAnimating || battle.outcome != BattleOutcome.ONGOING) return@withLock
        val consumed = repo.consumeItem(ballItemId, 1)
        if (!consumed) return@withLock

        val ballMultiplier =
          when (ballItemId) {
            "ultra_ball" -> 2.2f
            "great_ball" -> 1.55f
            else -> 1.0f
          }

        _battleState.value =
          battle.copy(
            subMenu = BattleSubMenu.MAIN,
            isPlayerTurn = false,
            isAnimating = true,
            isThrowingBall = true,
            captureBallShakes = 1,
            battleLog = "Threw a ${item.name}!",
          )

        for (shake in 1..3) {
          haptics.ballShake()
          _battleState.value = _battleState.value?.copy(captureBallShakes = shake)
          delay(280)
        }

        val currentParty = party.value
        val result = battleEngine.executeCatchAttempt(battle, currentParty, ballMultiplier, item.name)
        persistPartyChanges(currentParty, result.updatedParty)

        if (result.caught) {
          haptics.captureSuccess()
          sound.playCaptureSuccess()
          val (capturedMon, achievements) =
            repo.addCapturedPokemon(
              species = battle.enemySpecies,
              level = battle.enemyLevel,
              currentHp = battle.enemyCurrentHp,
              biome = battle.zoneName,
            )
          achievements.forEach { onAchievementUnlocked(it) }
          val storageNote =
            if (capturedMon.isInParty) "Added to your active Party!" else "Sent to PC Storage Box!"
          _battleState.value =
            result.updatedBattle.copy(
              battleLog = "${result.updatedBattle.battleLog} $storageNote",
            )
          triggerBackgroundCloudBackup()
        } else {
          if (result.updatedBattle.playerHitTrigger > battle.playerHitTrigger) {
            haptics.hit(false)
            sound.playAttack(false)
          }
          _battleState.value = result.updatedBattle
        }
      }
    }
  }

  fun usePotionInBattle(potionItemId: String) {
    val initialBattle = _battleState.value ?: return
    if (!initialBattle.isPlayerTurn || initialBattle.isAnimating || initialBattle.outcome != BattleOutcome.ONGOING) return
    val initialMon = party.value.getOrNull(initialBattle.activePartyIndex) ?: return
    val potion = inventory.value.firstOrNull { it.itemId == potionItemId } ?: return
    if (potion.quantity <= 0) return
    if (initialMon.currentHp >= initialMon.maxHp) {
      _battleState.value = initialBattle.copy(battleLog = "${initialMon.displayName} is already at full HP!")
      return
    }

    viewModelScope.launch {
      battleTurnMutex.withLock {
        val battle = _battleState.value ?: return@withLock
        if (!battle.isPlayerTurn || battle.isAnimating || battle.outcome != BattleOutcome.ONGOING) return@withLock
        if (!repo.consumeItem(potionItemId, 1)) return@withLock

        val currentParty = party.value
        val turn = battleEngine.executePotionTurn(battle, currentParty, potion.name, potion.power)
        sound.playHeal()
        haptics.tap()
        persistPartyChanges(currentParty, turn.updatedParty)
        if (turn.enemyAttacked) {
          haptics.hit(false)
          sound.playAttack(false)
        }
        _battleState.value = turn.updatedBattle
      }
    }
  }

  fun switchBattlePokemon(partyIndex: Int) {
    val initialBattle = _battleState.value ?: return
    if (!initialBattle.isPlayerTurn || initialBattle.isAnimating || initialBattle.outcome != BattleOutcome.ONGOING) return
    val target = party.value.getOrNull(partyIndex) ?: return
    if (target.isFainted || partyIndex == initialBattle.activePartyIndex) return

    haptics.tap()
    viewModelScope.launch {
      battleTurnMutex.withLock {
        val battle = _battleState.value ?: return@withLock
        if (!battle.isPlayerTurn || battle.isAnimating || battle.outcome != BattleOutcome.ONGOING) return@withLock
        val currentParty = party.value
        val turn = battleEngine.executeTurn(battle, currentParty, BattleAction.SwitchPokemon(partyIndex))
        persistPartyChanges(currentParty, turn.updatedParty)
        if (turn.enemyAttacked) {
          haptics.hit(false)
          sound.playAttack(false)
        }
        _battleState.value = turn.updatedBattle
      }
    }
  }

  fun attemptRunBattle() {
    val initialBattle = _battleState.value ?: return
    if (initialBattle.outcome != BattleOutcome.ONGOING) {
      closeBattle()
      return
    }
    if (!initialBattle.isPlayerTurn || initialBattle.isAnimating) return

    viewModelScope.launch {
      battleTurnMutex.withLock {
        val battle = _battleState.value ?: return@withLock
        if (battle.outcome != BattleOutcome.ONGOING) {
          closeBattle()
          return@withLock
        }
        val currentParty = party.value
        val escapeRes = battleEngine.attemptEscape(battle, currentParty)
        persistPartyChanges(currentParty, escapeRes.updatedParty)
        haptics.tap()
        _battleState.value = escapeRes.updatedBattle
        if (escapeRes.escaped) {
          delay(450)
          closeBattle()
        }
      }
    }
  }

  fun closeBattle() {
    val closing = _battleState.value ?: return
    val wasDefeat = closing.outcome == BattleOutcome.DEFEAT
    _battleState.value = null
    sound.setBattleMode(false)
    if (wasDefeat) {
      viewModelScope.launch {
        repo.healParty()
        showBanner("Restored your party safely at the Healing Shrine.")
      }
    }
    val advLocId = closing.adventureLocationId
    if (advLocId != null && closing.outcome != BattleOutcome.ONGOING) {
      _adventureBattleCompleted.tryEmit(
        BattleCompletionEvent(
          outcome = closing.outcome,
          speciesId = closing.enemySpecies.id,
          isDungeonBoss = closing.isDungeonBoss,
          isLegendaryEncounter = closing.isLegendaryEncounter,
          adventureLocationId = advLocId,
        )
      )
    }
  }

  // --- Party & Inventory ---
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

  fun useItemOnPokemon(itemId: String, pokemonUid: Long) {
    viewModelScope.launch {
      itemActionMutex.withLock {
        val item = inventory.value.firstOrNull { it.itemId == itemId } ?: return@withLock
        val mon = allOwned.value.firstOrNull { it.uid == pokemonUid } ?: return@withLock
        if (item.quantity <= 0) return@withLock

        when (item.category) {
          ItemCategory.POTION -> {
            when (val heal = repo.healPokemonWithPotion(itemId, pokemonUid)) {
              is com.example.data.repository.PotionHealResult.Healed -> {
                sound.playHeal()
                haptics.tap()
                showBanner("Healed ${heal.pokemonName}!")
              }
              is com.example.data.repository.PotionHealResult.AlreadyFull -> {
                showBanner("${heal.pokemonName} already has full HP.")
              }
              com.example.data.repository.PotionHealResult.Unavailable -> Unit
            }
          }
        ItemCategory.STONE -> {
          if (itemId == "rare_candy") {
            if (repo.consumeItem(itemId, 1)) {
              val neededExp = (mon.expForNextLevel - mon.exp).coerceAtLeast(10)
              val expOutcome = repo.grantExpDetailed(mon.uid, neededExp)
              expOutcome.achievements.forEach { onAchievementUnlocked(it) }
              sound.playCaptureSuccess()
              haptics.captureSuccess()
              val learnedSuffix =
                if (expOutcome.autoLearnedMoves.isNotEmpty()) {
                  " Learned ${expOutcome.autoLearnedMoves.joinToString { it.name }}!"
                } else ""
              when {
                expOutcome.evolvedTo != null -> {
                  haptics.evolve()
                  openModal(ActiveModal.Evolution(mon.displayName, expOutcome.evolvedTo))
                }
                expOutcome.branchingEvolutions.isNotEmpty() -> {
                  openModal(
                    ActiveModal.EvolutionChoice(
                      pokemonUid = expOutcome.updatedPokemon.uid,
                      pokemonName = expOutcome.updatedPokemon.displayName,
                      options = expOutcome.branchingEvolutions,
                      consumedItemId = null,
                    )
                  )
                }
                else -> {
                  showBanner("${expOutcome.updatedPokemon.displayName} leveled up to Lv.${expOutcome.updatedPokemon.level}!$learnedSuffix")
                }
              }
              triggerBackgroundCloudBackup()
            }
          } else {
            when (val evoResult = repo.useEvolutionItemOnPokemon(itemId, mon.uid)) {
              is EvolutionItemUseResult.Evolved -> {
                evoResult.achievements.forEach { onAchievementUnlocked(it) }
                haptics.evolve()
                sound.playCaptureSuccess()
                openModal(ActiveModal.Evolution(mon.displayName, evoResult.targetSpecies))
                triggerBackgroundCloudBackup()
              }
              is EvolutionItemUseResult.NeedsBranchChoice -> {
                openModal(
                  ActiveModal.EvolutionChoice(
                    pokemonUid = mon.uid,
                    pokemonName = mon.displayName,
                    options = evoResult.options,
                    consumedItemId = itemId,
                  )
                )
              }
              is EvolutionItemUseResult.Rejected -> {
                showBanner(evoResult.message)
              }
            }
          }
        }
          ItemCategory.BALL -> {
            showBanner("Poké Balls can only be thrown during wild Pokémon battles!")
          }
        }
      }
    }
  }

  fun buyItem(itemId: String, quantity: Int = 1) {
    val count = quantity.coerceAtLeast(1)
    viewModelScope.launch {
      if (repo.buyItem(itemId, count)) {
        haptics.tap()
        sound.playHeal()
        triggerBackgroundCloudBackup()
        showBanner(if (count > 1) "Purchased ${count}x item!" else "Purchased item!")
      } else {
        showBanner("Not enough PokéCoins!")
      }
    }
  }

  // --- Preferences ---
  fun setBgmEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setBgmEnabled(enabled) }

  fun setSfxEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setSfxEnabled(enabled) }

  fun setAudioVolume(volume: Float) = viewModelScope.launch { prefs.setAudioVolume(volume) }

  fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setHapticsEnabled(enabled) }

  fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setNotificationsEnabled(enabled) }

  fun setImmersiveMode(enabled: Boolean) = viewModelScope.launch { prefs.setImmersiveMode(enabled) }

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

  /** Handles Android hardware/gesture back navigation deterministically. */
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
