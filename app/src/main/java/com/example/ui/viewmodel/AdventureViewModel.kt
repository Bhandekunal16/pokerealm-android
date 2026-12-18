package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PokeRealmApp
import com.example.domain.model.Achievement
import com.example.domain.model.AdventureBattleRequest
import com.example.domain.model.AdventureEvent
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureNpc
import com.example.domain.model.AdventurePuzzle
import com.example.domain.model.AdventureQuest
import com.example.domain.model.AdventureTileType
import com.example.domain.model.BattleOutcome
import com.example.domain.model.ChestRarity
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.ItemCategory
import com.example.data.local.AdventureCatalog
import com.example.domain.model.TimeOfDay
import com.example.domain.model.Treasure
import com.example.domain.world.AdventureInteractionValidator
import com.example.domain.world.EnvironmentalEffectsEngine
import com.example.domain.world.EnvironmentalModifiers
import com.example.domain.world.GameClockState
import com.example.domain.world.InteractionValidationResult
import com.example.domain.world.NpcAvailability
import com.example.domain.world.NpcScheduleEngine
import com.example.domain.world.WeatherEngine
import com.example.domain.world.periodDisplayName
import com.example.world.AdventureWorldEngine
import com.example.world.InteractionKind
import com.example.world.NearbyInteraction
import com.example.world.PlayerCharacterState
import com.example.world.WorldCollisionEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class WorldExplorationMode(val label: String) {
  ADVENTURE("Open Adventure"),
  CLASSIC("Classic Story"),
}

enum class AdventureSubScreen {
  EXPLORE,
  WORLD_MAP,
  QUEST_LOG,
}

sealed interface AdventureDialog {
  data class NpcDialogue(
    val npc: AdventureNpc,
    val quest: AdventureQuest?,
    val questActive: Boolean,
    val questCompleted: Boolean,
    val canClaimReward: Boolean,
    val resolvedDialogue: String? = null,
    val statusLabel: String? = null,
    val trainerProfile: com.example.domain.battle.NpcTrainerBattleProfile? = null,
    val trainerLeadSpecies: com.example.domain.model.PokemonSpecies? = null,
  ) : AdventureDialog

  data class PuzzleChallenge(
    val puzzle: AdventurePuzzle,
    val hasRequiredKey: Boolean,
    val isSolved: Boolean,
  ) : AdventureDialog

  data class TreasureOpened(
    val treasure: Treasure,
    val message: String,
    val itemName: String? = null,
    val itemCategory: ItemCategory? = null,
    val itemQuantity: Int = 0,
    val coinsGranted: Int = 0,
    val keyName: String? = null,
  ) : AdventureDialog

  data class EventTriggered(
    val event: AdventureEvent,
  ) : AdventureDialog

  data class CheckpointPrompt(
    val locationName: String,
    val x: Int,
    val y: Int,
  ) : AdventureDialog

  data class SignPost(
    val title: String,
    val message: String,
  ) : AdventureDialog

  data class ShrineRestored(
    val message: String,
  ) : AdventureDialog

  data class LegendaryConfrontation(
    val location: AdventureLocation,
    val speciesId: Int,
    val level: Int,
  ) : AdventureDialog
}

class AdventureViewModel(application: Application) : AndroidViewModel(application) {
  private val app = application as PokeRealmApp
  private val adventureRepo = app.adventureRepository
  private val progressRepo = app.adventureProgressRepository
  private val gameRepo = app.repository
  private val exploreUseCase = app.exploreLocationUseCase
  private val discoverUseCase = app.discoverLocationUseCase
  private val collectTreasureUseCase = app.collectTreasureUseCase
  private val resolvePuzzleUseCase = app.resolvePuzzleUseCase
  private val completeQuestUseCase = app.completeAdventureQuestUseCase
  private val triggerEventUseCase = app.triggerAdventureEventUseCase
  private val haptics = app.hapticEngine
  private val sound = app.soundEngine
  private val isOnline = app.connectivityMonitor.isOnline

  val allLocations: List<AdventureLocation> = adventureRepo.getAdventureMap().locations
  val allQuests: List<AdventureQuest> = adventureRepo.getAllQuests()
  private val questsById: Map<String, AdventureQuest> = allQuests.associateBy { it.id }

  private val _worldMode = MutableStateFlow(WorldExplorationMode.ADVENTURE)
  val worldMode: StateFlow<WorldExplorationMode> = _worldMode.asStateFlow()

  private val _subScreen = MutableStateFlow(AdventureSubScreen.EXPLORE)
  val subScreen: StateFlow<AdventureSubScreen> = _subScreen.asStateFlow()

  val progress: StateFlow<ExplorationProgress> =
    progressRepo.progressFlow.stateIn(
      viewModelScope,
      SharingStarted.Eagerly,
      ExplorationProgress(),
    )

  val currentLocation: StateFlow<AdventureLocation> =
    progress
      .map { prog ->
        adventureRepo.getLocation(prog.currentLocationId)
          ?: adventureRepo.getAdventureMap().defaultLocation()
      }
      .distinctUntilChanged()
      .stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        adventureRepo.getAdventureMap().defaultLocation(),
      )

  private val clockManager = app.gameClockManager

  val clockState: StateFlow<GameClockState> = clockManager.state

  val timeOfDay: StateFlow<TimeOfDay> =
    clockState
      .map { it.timeOfDay }
      .distinctUntilChanged()
      .stateIn(viewModelScope, SharingStarted.Eagerly, clockState.value.timeOfDay)

  private val _trainerBadges = MutableStateFlow(0)

  private val currentWeatherFlow = progress.map { it.currentWeather }.distinctUntilChanged()

  val environmentalModifiers: StateFlow<EnvironmentalModifiers> =
    combine(currentLocation, currentWeatherFlow, timeOfDay) { loc, weather, tod ->
      EnvironmentalEffectsEngine.evaluate(
        timeOfDay = tod,
        weather = weather,
        environment = loc.environment,
      )
    }
      .distinctUntilChanged()
      .stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        EnvironmentalEffectsEngine.evaluate(
          timeOfDay = clockState.value.timeOfDay,
          weather = ExplorationProgress().currentWeather,
          environment = adventureRepo.getAdventureMap().defaultLocation().environment,
        ),
      )

  private val npcRelevantProgress =
    progress.distinctUntilChanged { old, new ->
      old.currentLocationId == new.currentLocationId &&
        old.currentWeather == new.currentWeather &&
        old.activeQuestIds == new.activeQuestIds &&
        old.completedQuestIds == new.completedQuestIds &&
        old.discoveredLocationIds == new.discoveredLocationIds &&
        old.solvedPuzzleIds == new.solvedPuzzleIds &&
        old.collectedTreasureIds == new.collectedTreasureIds &&
        old.defeatedBossLocationIds == new.defeatedBossLocationIds &&
        old.caughtLegendaryIds == new.caughtLegendaryIds
    }

  val npcAvailabilityById: StateFlow<Map<String, NpcAvailability>> =
    combine(currentLocation, npcRelevantProgress, timeOfDay, _trainerBadges) { loc, prog, tod, badges ->
      loc.npcs.associate { npc ->
        val quest = npc.questId?.let { qid -> questsById[qid] }
        val questReady =
          quest != null &&
            quest.id !in prog.completedQuestIds &&
            completeQuestUseCase.isQuestObjectiveMet(quest, prog)
        npc.id to
          NpcScheduleEngine.evaluateAvailability(
            npc = npc,
            locationId = loc.id,
            schedule = AdventureCatalog.npcScheduleFor(npc.id),
            timeOfDay = tod,
            weather = prog.currentWeather,
            progress = prog,
            trainerBadges = badges,
            locationNameLookup = { id -> adventureRepo.getLocation(id)?.name ?: id },
            isQuestObjectiveReady = questReady,
          )
      }
    }
      .distinctUntilChanged()
      .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

  private val _encounterPreviewNames = MutableStateFlow<List<String>>(emptyList())
  val encounterPreviewNames: StateFlow<List<String>> = _encounterPreviewNames.asStateFlow()

  private val _characterState = MutableStateFlow(PlayerCharacterState())
  val characterState: StateFlow<PlayerCharacterState> = _characterState.asStateFlow()

  val nearbyInteraction: StateFlow<NearbyInteraction?> =
    combine(currentLocation, progress, _characterState, npcAvailabilityById, timeOfDay) {
      loc,
      prog,
      charState,
      npcAvailability,
      tod ->
      AdventureWorldEngine.findNearbyInteraction(
        location = loc,
        playerX = prog.playerX,
        playerY = prog.playerY,
        facing = charState.facing,
        progress = prog,
        npcAvailabilityById = npcAvailability,
        timeOfDay = tod,
        weather = prog.currentWeather,
      )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

  private val _activeDialog = MutableStateFlow<AdventureDialog?>(null)
  val activeDialog: StateFlow<AdventureDialog?> = _activeDialog.asStateFlow()

  private val _pendingBattleRequest = MutableStateFlow<AdventureBattleRequest?>(null)
  val pendingBattleRequest: StateFlow<AdventureBattleRequest?> = _pendingBattleRequest.asStateFlow()

  private val _bannerEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val bannerEvents: SharedFlow<String> = _bannerEvents.asSharedFlow()

  private val _unlockedAchievements = MutableSharedFlow<Achievement>(extraBufferCapacity = 4)
  val unlockedAchievements: SharedFlow<Achievement> = _unlockedAchievements.asSharedFlow()

  private val _openMartRequested = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
  val openMartRequested: SharedFlow<Unit> = _openMartRequested.asSharedFlow()

  data class OpeningChestState(
    val treasureId: String,
    val tileX: Int,
    val tileY: Int,
    val rarity: ChestRarity,
  )

  private val _openingChest = MutableStateFlow<OpeningChestState?>(null)
  val openingChest: StateFlow<OpeningChestState?> = _openingChest.asStateFlow()

  data class HouseInteriorRequest(
    val title: String,
    val subtitle: String,
    val biome: com.example.ui.components.NatureBiome,
  )

  private val _openHouseRequested = MutableSharedFlow<HouseInteriorRequest>(extraBufferCapacity = 2)
  val openHouseRequested: SharedFlow<HouseInteriorRequest> = _openHouseRequested.asSharedFlow()

  private val _cloudSyncRequested = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
  val cloudSyncRequested: SharedFlow<Unit> = _cloudSyncRequested.asSharedFlow()

  private var moveIdleResetJob: Job? = null
  private var weatherTimerJob: Job? = null
  @Volatile private var weatherTimerPaused: Boolean = false
  private val questClaimMutex = kotlinx.coroutines.sync.Mutex()

  init {
    clockManager.start(viewModelScope)
    startWeatherTimer()

    // Keep live encounter preview synchronized with location, real-world time of day, and weather
    viewModelScope.launch {
      combine(currentLocation, timeOfDay, currentWeatherFlow) { loc, tod, weather ->
        Triple(loc, tod, weather)
      }
        .distinctUntilChanged()
        .collectLatest { (loc, tod, weather) ->
          _encounterPreviewNames.value =
            adventureRepo.getAdventureEncounterPreviewNames(
              location = loc,
              timeOfDay = tod,
              weather = weather,
              limit = 4,
            )
        }
    }
  }

  /**
   * Independent game-world weather countdown running strictly on active gameplay time.
   * Changing the Android device clock or timezone NEVER advances or alters weather state.
   */
  private fun startWeatherTimer() {
    if (weatherTimerJob?.isActive == true) return
    weatherTimerJob =
      viewModelScope.launch {
        while (true) {
          delay(WEATHER_TICK_INTERVAL_MS)
          if (!weatherTimerPaused) {
            advanceWeatherCountdown(WEATHER_MINUTES_PER_TICK)
          }
        }
      }
  }

  internal suspend fun advanceWeatherCountdown(elapsedMinutes: Int) {
    if (elapsedMinutes <= 0) return
    val prog = progressRepo.getProgressOnce()
    val loc =
      adventureRepo.getLocation(prog.currentLocationId)
        ?: adventureRepo.getAdventureMap().defaultLocation()
    val weatherDecision =
      WeatherEngine.advanceWeatherTimer(
        currentWeather = prog.currentWeather,
        remainingGameMinutes = prog.weatherRemainingMinutes,
        elapsedGameMinutes = elapsedMinutes,
        location = loc,
        timeOfDay = timeOfDay.value,
      )
    progressRepo.updateWeatherState(
      weather = weatherDecision.weather,
      weatherRemainingMinutes = weatherDecision.durationGameMinutes,
      markDirty = weatherDecision.changed,
    )
    if (weatherDecision.changed) {
      _bannerEvents.tryEmit(
        "Weather in ${loc.name} shifted to ${weatherDecision.weather.label}!"
      )
    }
  }

  fun updateTrainerBadges(badges: Int) {
    if (_trainerBadges.value != badges) {
      _trainerBadges.value = badges
    }
  }

  fun onAppResume() {
    weatherTimerPaused = false
    clockManager.start(viewModelScope)
    clockManager.resume()
    startWeatherTimer()
  }

  fun onAppPause() {
    weatherTimerPaused = true
    weatherTimerJob?.cancel()
    weatherTimerJob = null
    clockManager.pause()
  }

  fun setWorldMode(mode: WorldExplorationMode) {
    haptics.tap()
    _worldMode.value = mode
    if (mode == WorldExplorationMode.CLASSIC) {
      _subScreen.value = AdventureSubScreen.EXPLORE
      _activeDialog.value = null
    }
  }

  fun openSubScreen(screen: AdventureSubScreen) {
    haptics.tap()
    _subScreen.value = screen
  }

  fun dismissDialog() {
    _activeDialog.value = null
  }

  fun clearPendingBattleRequest() {
    _pendingBattleRequest.value = null
  }

  fun refreshClockAndShowInfo() {
    haptics.tap()
    val current = clockManager.refreshNow()
    val tod = current.timeOfDay
    val boostLabel = tod.boostedTypes.joinToString("/") { it.replaceFirstChar { c -> c.uppercase() } }
    _bannerEvents.tryEmit(
      "Local time ${current.formattedClockLabel} (${current.localDateIso} • ${current.zoneId}) — $boostLabel boosted"
    )
  }

  fun stopPlayerMovement() {
    moveIdleResetJob?.cancel()
    moveIdleResetJob = null
    _characterState.value = _characterState.value.copy(isMoving = false)
  }

  fun movePlayer(
    dx: Int,
    dy: Int,
    trainerBadges: Int,
    hasAlivePartyMember: Boolean,
  ) {
    if (_activeDialog.value != null || _pendingBattleRequest.value != null || _openingChest.value != null) {
      stopPlayerMovement()
      return
    }
    val loc = currentLocation.value
    val prog = progress.value
    val newFacing = WorldCollisionEngine.directionFromDelta(dx, dy, _characterState.value.facing)
    val nx = prog.playerX + dx
    val ny = prog.playerY + dy

    if (!AdventureWorldEngine.isTilePassable(loc, nx, ny, prog)) {
      _characterState.value = _characterState.value.copy(facing = newFacing, isMoving = false)
      haptics.tap()
      return
    }

    _characterState.value =
      PlayerCharacterState(
        facing = newFacing,
        isMoving = true,
        walkStepToggle = !_characterState.value.walkStepToggle,
      )
    moveIdleResetJob?.cancel()
    moveIdleResetJob =
      viewModelScope.launch {
        delay(230L)
        _characterState.value = _characterState.value.copy(isMoving = false)
      }

    sound.playStep()
    updateTrainerBadges(trainerBadges)

    val tile = loc.grid[ny][nx]
    if (tile == AdventureTileType.DUNGEON_ENTRANCE || tile == AdventureTileType.EXIT_PORTAL) {
      val portal = loc.findPortalAt(nx, ny)
      if (portal != null) {
        stopPlayerMovement()
        viewModelScope.launch {
          enterPortalInternal(portal.destinationLocationId, portal.destinationX, portal.destinationY, portal.requiresPuzzleId, trainerBadges)
        }
        return
      }
    }

    val activeTimeOfDay = timeOfDay.value
    val activeModifiers =
      EnvironmentalEffectsEngine.evaluate(activeTimeOfDay, prog.currentWeather, loc.environment)

    viewModelScope.launch {
      progressRepo.updatePosition(
        locationId = loc.id,
        x = nx,
        y = ny,
        addSteps = 1,
        weather = prog.currentWeather,
      )

      val grassRate = activeModifiers.effectiveGrassEncounterRate()
      if (tile == AdventureTileType.GRASS && hasAlivePartyMember && Random.nextFloat() < grassRate) {
        stopPlayerMovement()
        triggerAdventureWildEncounter(loc, prog)
      } else if ((tile == AdventureTileType.PATH || tile == AdventureTileType.SAND) && hasAlivePartyMember) {
        val evtOutcome =
          triggerEventUseCase.rollRandomStepEvent(
            location = loc,
            timeOfDay = activeTimeOfDay,
            weather = prog.currentWeather,
            enrichOnline = isOnline.value,
          )
        if (evtOutcome != null) {
          stopPlayerMovement()
          if (evtOutcome.encounterSpecies != null && evtOutcome.encounterLevel != null) {
            _bannerEvents.tryEmit(evtOutcome.event.description)
            _pendingBattleRequest.value =
              AdventureBattleRequest(
                species = evtOutcome.encounterSpecies,
                level = evtOutcome.encounterLevel,
                locationId = loc.id,
                locationName = loc.name,
                weather = prog.currentWeather,
              )
          } else {
            _activeDialog.value = AdventureDialog.EventTriggered(evtOutcome.event)
          }
        }
      }
    }
  }

  fun faceAndInteract(targetX: Int, targetY: Int, trainerBadges: Int) {
    val prog = progress.value
    val facing =
      WorldCollisionEngine.directionFromDelta(
        targetX - prog.playerX,
        targetY - prog.playerY,
        _characterState.value.facing,
      )
    _characterState.value = _characterState.value.copy(facing = facing, isMoving = false)
    interactAtCurrentTile(trainerBadges)
  }

  fun interactAtCurrentTile(trainerBadges: Int) {
    if (_openingChest.value != null || _activeDialog.value != null) return
    val interaction = nearbyInteraction.value ?: return
    val loc = currentLocation.value
    val prog = progress.value
    stopPlayerMovement()
    haptics.tap()

    when (interaction.kind) {
      InteractionKind.SHRINE -> healAtShrine()
      InteractionKind.MART -> _openMartRequested.tryEmit(Unit)
      InteractionKind.HOUSE ->
        _openHouseRequested.tryEmit(
          HouseInteriorRequest(
            title = "${loc.name} House",
            subtitle = "${loc.environment.label} Cottage",
            biome = com.example.ui.components.biomeFromAdventureEnvironment(loc.environment),
          )
        )
      InteractionKind.CHECKPOINT -> activateCheckpoint(loc, interaction.tileX, interaction.tileY)
      InteractionKind.SIGN -> openSignPost(loc, interaction.tileX, interaction.tileY, prog)
      InteractionKind.NPC -> openNpcDialog(loc, interaction.tileX, interaction.tileY, prog, trainerBadges)
      InteractionKind.CHEST -> openTreasure(loc, interaction.tileX, interaction.tileY)
      InteractionKind.PUZZLE_SWITCH,
      InteractionKind.LOCKED_DOOR,
      InteractionKind.MOVABLE_BOULDER,
      InteractionKind.SECRET_PASSAGE -> openPuzzleDialog(loc, interaction.targetId, prog)
      InteractionKind.RIVAL -> startDungeonBossBattle(loc)
      InteractionKind.LEGENDARY_ALTAR -> {
        val validation = AdventureInteractionValidator.validateLegendaryAltar(loc, prog)
        if (validation is InteractionValidationResult.Blocked) {
          _bannerEvents.tryEmit(validation.message)
          return
        }
        val spId = loc.legendarySpeciesId ?: return
        val lvl = loc.legendaryLevel ?: loc.maxLevel
        _activeDialog.value = AdventureDialog.LegendaryConfrontation(loc, spId, lvl)
      }
      InteractionKind.ADVENTURE_PORTAL -> {
        val portal = loc.findPortalAt(interaction.tileX, interaction.tileY) ?: return
        viewModelScope.launch {
          enterPortalInternal(
            portal.destinationLocationId,
            portal.destinationX,
            portal.destinationY,
            portal.requiresPuzzleId,
            trainerBadges,
          )
        }
      }
      InteractionKind.TALL_GRASS -> searchArea()
      InteractionKind.PORTAL_NEXT,
      InteractionKind.PORTAL_PREV -> Unit
    }
  }

  fun searchArea() {
    stopPlayerMovement()
    val loc = currentLocation.value
    val prog = progress.value
    viewModelScope.launch {
      triggerAdventureWildEncounter(loc, prog)
    }
  }

  private suspend fun triggerAdventureWildEncounter(
    loc: AdventureLocation,
    prog: ExplorationProgress,
  ) {
    val activeTod = timeOfDay.value
    val scheduled =
      if (loc.encounterTable.isNotEmpty()) {
        adventureRepo.pickScheduledAdventureEncounter(
          location = loc,
          timeOfDay = activeTod,
          weather = prog.currentWeather,
          progress = prog,
          enrichOnline = isOnline.value,
        )
      } else {
        val sp =
          adventureRepo.pickAdventureEncounter(
            location = loc,
            timeOfDay = activeTod,
            weather = prog.currentWeather,
            enrichOnline = isOnline.value,
          )
        sp to Random.nextInt(loc.minLevel, loc.maxLevel + 1)
      }
    if (scheduled == null) {
      _bannerEvents.tryEmit(
        "It's quiet in ${loc.name} during ${activeTod.periodDisplayName()} (${prog.currentWeather.label}). Try another time or weather!"
      )
      return
    }
    val (species, level) = scheduled
    _pendingBattleRequest.value =
      AdventureBattleRequest(
        species = species,
        level = level,
        locationId = loc.id,
        locationName = loc.name,
        weather = prog.currentWeather,
      )
  }

  private fun healAtShrine() {
    haptics.captureSuccess()
    sound.playHeal()
    viewModelScope.launch {
      gameRepo.healParty()
      _activeDialog.value =
        AdventureDialog.ShrineRestored("Your entire party's HP and move PP are fully restored!")
    }
  }

  private fun activateCheckpoint(loc: AdventureLocation, x: Int, y: Int) {
    haptics.captureSuccess()
    sound.playHeal()
    viewModelScope.launch {
      gameRepo.healParty()
      progressRepo.setCheckpoint(loc.id, x, y)
      _cloudSyncRequested.tryEmit(Unit)
      _activeDialog.value =
        AdventureDialog.CheckpointPrompt(
          locationName = loc.name,
          x = x,
          y = y,
        )
    }
  }

  private fun openSignPost(
    loc: AdventureLocation,
    x: Int,
    y: Int,
    prog: ExplorationProgress,
  ) {
    val sign = loc.findSignAt(x, y)
    val activeClock = clockState.value
    val activeTod = activeClock.timeOfDay
    val modifiers =
      EnvironmentalEffectsEngine.evaluate(activeTod, prog.currentWeather, loc.environment)
    viewModelScope.launch {
      val wildPreview =
        adventureRepo.getAdventureEncounterPreviewNames(
          location = loc,
          timeOfDay = activeTod,
          weather = prog.currentWeather,
          limit = 5,
        )
      val body =
        buildString {
          append(sign?.message ?: loc.subtitle)
          append("\n\nEnvironment: ${loc.environment.label}")
          append("\nClock: ${activeClock.formattedClockLabel}")
          append("\nWeather: ${prog.currentWeather.label} (${modifiers.effectSummary})")
          if (wildPreview.isNotEmpty()) {
            append("\nActive Pokémon: ${wildPreview.joinToString(", ")}")
          } else {
            append("\nActive Pokémon: None spotted right now")
          }
        }
      _activeDialog.value =
        AdventureDialog.SignPost(
          title = sign?.title ?: loc.name,
          message = body,
        )
    }
  }

  private fun openNpcDialog(
    loc: AdventureLocation,
    x: Int,
    y: Int,
    prog: ExplorationProgress,
    trainerBadges: Int,
  ) {
    val npc = loc.findNpcAt(x, y) ?: return
    val quest = npc.questId?.let { qid -> questsById[qid] }
    val active = quest != null && quest.id in prog.activeQuestIds
    val completed = quest != null && quest.id in prog.completedQuestIds
    val readyToClaim =
      quest != null && !completed && completeQuestUseCase.isQuestObjectiveMet(quest, prog)
    val activeTod = timeOfDay.value
    val schedule = AdventureCatalog.npcScheduleFor(npc.id)
    val availability =
      NpcScheduleEngine.evaluateAvailability(
        npc = npc,
        locationId = loc.id,
        schedule = schedule,
        timeOfDay = activeTod,
        weather = prog.currentWeather,
        progress = prog,
        trainerBadges = trainerBadges,
        locationNameLookup = { id -> adventureRepo.getLocation(id)?.name ?: id },
        isQuestObjectiveReady = readyToClaim,
      )
    if (availability !is NpcAvailability.Available) {
      val blockedMsg =
        when (availability) {
          is NpcAvailability.Relocated -> "${availability.reason} ${availability.nextAvailableHint}"
          is NpcAvailability.Unavailable -> "${availability.reason} ${availability.nextAvailableHint}"
          else -> "${npc.name} is currently unavailable."
        }
      _bannerEvents.tryEmit(blockedMsg)
      return
    }

    val dialogueText =
      NpcScheduleEngine.resolveDialogue(
        npc = npc,
        availability = availability,
        progress = prog,
        timeOfDay = activeTod,
        weather = prog.currentWeather,
        trainerBadges = trainerBadges,
      )

    val trainerProfile = com.example.domain.battle.TrainerBattleManager.npcTrainerProfile(npc.id)
    val leadSpecies =
      trainerProfile?.let { profile ->
        com.example.data.local.SeedCatalog.initialSpecies.firstOrNull {
          it.id == profile.leadSlot.speciesId
        }
      }

    _activeDialog.value =
      AdventureDialog.NpcDialogue(
        npc = npc,
        quest = quest,
        questActive = active,
        questCompleted = completed,
        canClaimReward = readyToClaim,
        resolvedDialogue = dialogueText,
        statusLabel = availability.statusLabel,
        trainerProfile = trainerProfile,
        trainerLeadSpecies = leadSpecies,
      )
  }

  fun challengeNpcTrainer(dialog: AdventureDialog.NpcDialogue) {
    val profile = dialog.trainerProfile ?: return
    val loc = currentLocation.value
    val activeWeather = progress.value.currentWeather
    haptics.tap()
    _activeDialog.value = null
    viewModelScope.launch {
      val lead =
        adventureRepo.resolveSpeciesForEncounter(
          speciesId = profile.leadSlot.speciesId,
          enrichOnline = isOnline.value,
        )
      _pendingBattleRequest.value =
        AdventureBattleRequest(
          species = lead,
          level = profile.leadSlot.level,
          locationId = loc.id,
          locationName = loc.name,
          isTrainerBattle = true,
          trainerName = dialog.npc.name,
          weather = activeWeather,
          customIntroLog = "${dialog.npc.name} wants to battle! \"${profile.introLine}\" Sent out ${lead.displayName}!",
          customRosterSpeciesLevels = profile.team.map { it.speciesId to it.level },
        )
    }
  }

  fun acceptQuestFromNpc(questId: String) {
    haptics.tap()
    viewModelScope.launch {
      progressRepo.activateQuest(questId)
      _cloudSyncRequested.tryEmit(Unit)
      _activeDialog.value = null
      val qTitle = questsById[questId]?.title ?: "Adventure Quest"
      _bannerEvents.tryEmit("Quest Accepted: $qTitle")
    }
  }

  fun claimQuestReward(quest: AdventureQuest, trainerBadges: Int) {
    haptics.captureSuccess()
    viewModelScope.launch {
      if (!questClaimMutex.tryLock()) return@launch
      try {
        completeQuestUseCase(quest, trainerBadges)
          .onSuccess { result ->
            sound.playCaptureSuccess()
            _activeDialog.value = null
            _bannerEvents.tryEmit(result.rewardMessage)
            if (result.unlockedLocationNames.isNotEmpty()) {
              _bannerEvents.tryEmit("Unlocked: ${result.unlockedLocationNames.joinToString(", ")}")
            }
            result.unlockedAchievement?.let { _unlockedAchievements.tryEmit(it) }
            _cloudSyncRequested.tryEmit(Unit)
          }
          .onFailure { err ->
            _bannerEvents.tryEmit(err.message ?: "Quest cannot be claimed yet.")
          }
      } finally {
        questClaimMutex.unlock()
      }
    }
  }

  private fun openTreasure(loc: AdventureLocation, x: Int, y: Int) {
    if (_openingChest.value != null || _activeDialog.value != null) return
    val treasure = loc.findTreasureAt(x, y) ?: return
    val prog = progress.value
    val activeTod = timeOfDay.value
    val validation =
      AdventureInteractionValidator.validateTreasureInteraction(
        treasure = treasure,
        progress = prog,
        timeOfDay = activeTod,
        weather = prog.currentWeather,
      )
    if (validation is InteractionValidationResult.Blocked) {
      haptics.tap()
      _bannerEvents.tryEmit(validation.message)
      return
    }

    viewModelScope.launch {
      _openingChest.value =
        OpeningChestState(
          treasureId = treasure.id,
          tileX = x,
          tileY = y,
          rarity = treasure.rarity,
        )
      haptics.tap()
      delay(780L)
      collectTreasureUseCase(treasure, timeOfDay = activeTod, weather = prog.currentWeather)
        .onSuccess { result ->
          haptics.captureSuccess()
          sound.playCaptureSuccess()
          result.unlockedAchievement?.let { _unlockedAchievements.tryEmit(it) }
          _cloudSyncRequested.tryEmit(Unit)
          _activeDialog.value =
            AdventureDialog.TreasureOpened(
              treasure = treasure,
              message = result.message,
              itemName = result.itemName,
              itemCategory = result.itemCategory,
              itemQuantity = result.itemQuantity,
              coinsGranted = result.coinsGranted,
              keyName = result.keyName,
            )
        }
        .onFailure { err ->
          _bannerEvents.tryEmit(err.message ?: "Cannot open chest right now.")
        }
      _openingChest.value = null
    }
  }

  private fun openPuzzleDialog(
    loc: AdventureLocation,
    puzzleId: String?,
    prog: ExplorationProgress,
  ) {
    val puzzle =
      loc.puzzles.firstOrNull { it.id == puzzleId } ?: loc.puzzles.firstOrNull() ?: return
    val hasKey = puzzle.requiredKeyId == null || puzzle.requiredKeyId in prog.collectedKeys
    val solved = puzzle.id in prog.solvedPuzzleIds
    _activeDialog.value = AdventureDialog.PuzzleChallenge(puzzle, hasKey, solved)
  }

  fun confirmSolvePuzzle(puzzle: AdventurePuzzle, trainerBadges: Int) {
    viewModelScope.launch {
      resolvePuzzleUseCase(puzzle, trainerBadges)
        .onSuccess { result ->
          haptics.captureSuccess()
          sound.playCaptureSuccess()
          _activeDialog.value = null
          _bannerEvents.tryEmit(result.message)
          if (result.unlockedLocationNames.isNotEmpty()) {
            _bannerEvents.tryEmit("Unlocked Region: ${result.unlockedLocationNames.joinToString(", ")}")
          }
          result.unlockedAchievement?.let { _unlockedAchievements.tryEmit(it) }
          _cloudSyncRequested.tryEmit(Unit)
        }
        .onFailure { err ->
          _bannerEvents.tryEmit(err.message ?: "Puzzle locked.")
        }
    }
  }

  private fun startDungeonBossBattle(loc: AdventureLocation) {
    val speciesId = loc.bossSpeciesId ?: return
    val level = loc.bossLevel ?: loc.maxLevel
    val activeWeather = progress.value.currentWeather
    viewModelScope.launch {
      val species = adventureRepo.resolveSpeciesForEncounter(speciesId, enrichOnline = isOnline.value)
      _pendingBattleRequest.value =
        AdventureBattleRequest(
          species = species,
          level = level,
          locationId = loc.id,
          locationName = loc.name,
          isTrainerBattle = true,
          trainerName = loc.bossTrainerName ?: "Dungeon Boss",
          isDungeonBoss = true,
          weather = activeWeather,
        )
    }
  }

  fun confirmChallengeLegendary(dialog: AdventureDialog.LegendaryConfrontation) {
    _activeDialog.value = null
    val activeWeather = progress.value.currentWeather
    viewModelScope.launch {
      val species =
        adventureRepo.resolveSpeciesForEncounter(dialog.speciesId, enrichOnline = isOnline.value)
      _pendingBattleRequest.value =
        AdventureBattleRequest(
          species = species,
          level = dialog.level,
          locationId = dialog.location.id,
          locationName = dialog.location.name,
          isTrainerBattle = false,
          trainerName = null,
          isLegendaryEncounter = true,
          weather = activeWeather,
        )
    }
  }

  private suspend fun enterPortalInternal(
    destId: String,
    destX: Int,
    destY: Int,
    requiresPuzzleId: String?,
    trainerBadges: Int,
  ) {
    val portal =
      com.example.domain.model.LocationPortal(
        x = 0,
        y = 0,
        destinationLocationId = destId,
        destinationX = destX,
        destinationY = destY,
        label = "",
        requiresPuzzleId = requiresPuzzleId,
      )
    exploreUseCase.enterPortal(portal, trainerBadges, timeOfDay = timeOfDay.value)
      .onSuccess { res ->
        haptics.tap()
        val discoveryTag = if (res.newlyDiscovered) " (New Discovery!)" else ""
        _bannerEvents.tryEmit("Entered ${res.enteredLocation.name}$discoveryTag")
        if (res.newlyUnlockedLocationNames.isNotEmpty()) {
          _bannerEvents.tryEmit("Unlocked: ${res.newlyUnlockedLocationNames.joinToString(", ")}")
        }
        res.unlockedAchievements.forEach { _unlockedAchievements.tryEmit(it) }
        _cloudSyncRequested.tryEmit(Unit)
      }
      .onFailure { err ->
        _bannerEvents.tryEmit(err.message ?: "Passage is currently sealed.")
      }
  }

  fun fastTravelToLocation(locationId: String, trainerBadges: Int) {
    viewModelScope.launch {
      exploreUseCase.travelToLocation(
        destinationLocationId = locationId,
        trainerBadges = trainerBadges,
        timeOfDay = timeOfDay.value,
      )
        .onSuccess { res ->
          haptics.tap()
          _subScreen.value = AdventureSubScreen.EXPLORE
          _bannerEvents.tryEmit(
            if (res.newlyDiscovered) "Discovered ${res.enteredLocation.name}!"
            else "Arrived at ${res.enteredLocation.name}"
          )
          res.unlockedAchievements.forEach { _unlockedAchievements.tryEmit(it) }
          _cloudSyncRequested.tryEmit(Unit)
        }
        .onFailure { err ->
          _bannerEvents.tryEmit(err.message ?: "Region is locked.")
        }
    }
  }

  fun handleBattleConcluded(event: BattleCompletionEvent, trainerBadges: Int) {
    viewModelScope.launch {
      val currentProg = progressRepo.getProgressOnce()
      when {
        event.isDungeonBoss && event.outcome == BattleOutcome.VICTORY -> {
          val tentative =
            currentProg.copy(
              defeatedBossLocationIds = currentProg.defeatedBossLocationIds + event.adventureLocationId
            )
          val unlocked = adventureRepo.evaluateUnlockedLocations(tentative, trainerBadges)
          progressRepo.markBossDefeated(event.adventureLocationId, unlocked)
          gameRepo.grantAdventureReward(coins = 250)
          _bannerEvents.tryEmit("Dungeon Boss defeated! Earned +250 bonus PokéCoins!")
          if (tentative.defeatedBossLocationIds.size >= 2) {
            gameRepo.unlockAdventureAchievement(
              id = "adv_boss_slayer",
              title = "Dungeon Conqueror",
              description = "Defeat 2 Dungeon Bosses in Open Adventure.",
            )?.let { _unlockedAchievements.tryEmit(it) }
          }
          _cloudSyncRequested.tryEmit(Unit)
        }
        event.isLegendaryEncounter && event.outcome == BattleOutcome.CAPTURED -> {
          val canonicalLegendId =
            adventureRepo.getLocation(event.adventureLocationId)?.legendarySpeciesId ?: event.speciesId
          progressRepo.markLegendaryCaught(canonicalLegendId, event.adventureLocationId)
          gameRepo.unlockAdventureAchievement(
            id = "adv_mythic_tamer",
            title = "Guardian Binder",
            description = "Capture a Legendary Pokémon inside its Shrine.",
          )?.let { _unlockedAchievements.tryEmit(it) }
          _bannerEvents.tryEmit("Legendary Pokémon registered in your Adventure Atlas!")
          _cloudSyncRequested.tryEmit(Unit)
        }
        event.isLegendaryEncounter && event.outcome == BattleOutcome.VICTORY -> {
          _bannerEvents.tryEmit("The Shrine Guardian withdrew for now. Revisit the altar to try capturing it!")
        }
        event.outcome == BattleOutcome.DEFEAT -> {
          val cpLoc = currentProg.activeCheckpointLocationId
          val cpX = currentProg.activeCheckpointX
          val cpY = currentProg.activeCheckpointY
          if (cpLoc != null && cpX != null && cpY != null) {
            progressRepo.updatePosition(cpLoc, cpX, cpY, addSteps = 0, weather = currentProg.currentWeather)
            _bannerEvents.tryEmit("Returned safely to your active Dungeon Checkpoint.")
          }
        }
        else -> Unit
      }
    }
  }

  fun isLocationUnlocked(location: AdventureLocation, prog: ExplorationProgress, trainerBadges: Int): Boolean =
    adventureRepo.isLocationUnlocked(location, prog, trainerBadges)

  fun isQuestObjectiveMet(quest: AdventureQuest, prog: ExplorationProgress): Boolean =
    completeQuestUseCase.isQuestObjectiveMet(quest, prog)

  fun handleBackPress(): Boolean {
    if (_activeDialog.value != null) {
      _activeDialog.value = null
      return true
    }
    if (_subScreen.value != AdventureSubScreen.EXPLORE) {
      _subScreen.value = AdventureSubScreen.EXPLORE
      return true
    }
    return false
  }

  companion object {
    /** Independent weather countdown cadence (10s active play = 5 weather minutes). */
    private const val WEATHER_TICK_INTERVAL_MS: Long = 10_000L
    private const val WEATHER_MINUTES_PER_TICK: Int = 5
  }
}
