package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.model.AdventureLocation
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.RegionProgressState
import com.example.domain.model.TimeOfDay
import com.example.domain.model.TrainerProfile
import com.example.domain.world.EnvironmentalModifiers
import com.example.domain.world.GameClockState
import com.example.domain.world.NpcAvailability
import com.example.ui.screens.AdventureExploreView
import com.example.ui.screens.AdventureQuestLogScreen
import com.example.ui.screens.AdventureWorldMapScreen
import com.example.ui.screens.WorldExploreScreen
import com.example.ui.screens.WorldModeSwitcherBar
import com.example.ui.screens.adventureTileCanDirectInteract
import com.example.ui.screens.adventureTileTapDelta
import com.example.ui.viewmodel.AdventureSubScreen
import com.example.ui.viewmodel.AdventureViewModel
import com.example.ui.viewmodel.GameTab
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.WorldExplorationMode
import com.example.world.NearbyInteraction
import com.example.world.PlayerCharacterState
import kotlin.math.abs

@Composable
internal fun PokeRealmWorldTabHost(
  viewModel: GameViewModel,
  adventureViewModel: AdventureViewModel,
  trainer: TrainerProfile,
  party: List<OwnedPokemon>,
  characterState: PlayerCharacterState,
  nearbyInteraction: NearbyInteraction?,
  isOnline: Boolean,
  isSyncing: Boolean,
  immersiveMode: Boolean,
  hudWindowInsets: WindowInsets = WindowInsets(0),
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
  onOpenPvpBattle: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxSize()) {
    val isExploringMap =
      worldMode == WorldExplorationMode.CLASSIC ||
        (worldMode == WorldExplorationMode.ADVENTURE && advSubScreen == AdventureSubScreen.EXPLORE)
    if (!isExploringMap) {
      WorldModeSwitcherBar(
        selectedMode = worldMode,
        onSelectMode = adventureViewModel::setWorldMode,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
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
            isSyncing = isSyncing,
            immersiveMode = immersiveMode,
            hudWindowInsets = hudWindowInsets,
            regionProgressStates = regionProgressStates,
            onMove = viewModel::movePlayer,
            onStopMoving = viewModel::stopPlayerMovement,
            onInteract = viewModel::interactAtCurrentTile,
            onTapInteractiveTile = viewModel::faceAndInteract,
            onSearchGrass = viewModel::searchTallGrass,
            onSwitchZone = viewModel::switchZone,
            onOpenMart = viewModel::openStore,
            onOpenSettings = viewModel::openSettings,
            onToggleImmersive = { viewModel.setImmersiveMode(!immersiveMode) },
            onSwitchWorldMode = { adventureViewModel.setWorldMode(WorldExplorationMode.ADVENTURE) },
            onChallengeBoss = viewModel::startBossBattle,
            onOpenBag = { viewModel.selectTab(GameTab.BAG) },
            onOpenPvpBattle = onOpenPvpBattle,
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
                isSyncing = isSyncing,
                immersiveMode = immersiveMode,
                hudWindowInsets = hudWindowInsets,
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
                  val dist = abs(dx) + abs(dy)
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
                onToggleImmersive = { viewModel.setImmersiveMode(!immersiveMode) },
                onSwitchWorldMode = { adventureViewModel.setWorldMode(WorldExplorationMode.CLASSIC) },
                onOpenBag = { viewModel.selectTab(GameTab.BAG) },
                onOpenPvpBattle = onOpenPvpBattle,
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
}
