package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureTileType
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.TimeOfDay
import com.example.domain.model.TrainerProfile
import com.example.domain.world.EnvironmentalModifiers
import com.example.domain.world.GameClockState
import com.example.domain.world.NpcAvailability
import com.example.ui.components.ContextualActionCluster
import com.example.ui.components.FloatingCompassToggleButton
import com.example.ui.components.FloatingHudColors
import com.example.ui.components.FloatingMapControlsRow
import com.example.ui.components.FloatingMiniMapCard
import com.example.ui.components.FloatingQuestCircleButton
import com.example.ui.components.FloatingSecondaryCircleButton
import com.example.ui.components.VirtualJoystickPad
import com.example.ui.components.resolvePrimaryHudAction
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.DeepNavyBg
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.VignetteNavy
import com.example.ui.viewmodel.AdventureViewModel
import com.example.ui.viewmodel.WorldExplorationMode
import com.example.world.InteractionKind
import com.example.world.NearbyInteraction
import com.example.world.PlayerCharacterState

@Composable
fun WorldModeSwitcherBar(
  selectedMode: WorldExplorationMode,
  onSelectMode: (WorldExplorationMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(3.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      WorldExplorationMode.entries.forEach { mode ->
        val selected = selectedMode == mode
        Surface(
          shape = RoundedCornerShape(11.dp),
          color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .defaultMinSize(minHeight = 48.dp)
              .clip(RoundedCornerShape(11.dp))
              .clickable { onSelectMode(mode) }
              .testTag("world_mode_${mode.name.lowercase()}"),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
          ) {
            Text(
              text = mode.label,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              color =
                if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

/**
 * Full-viewport Open Adventure screen with responsive floating RPG HUD controls
 * supporting portrait phones, landscape phones, and tablets with safe cutout insets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdventureExploreView(
  trainer: TrainerProfile,
  party: List<OwnedPokemon>,
  location: AdventureLocation,
  totalLocationsCount: Int,
  hasClaimableQuest: Boolean,
  progress: ExplorationProgress,
  timeOfDay: TimeOfDay,
  clockState: GameClockState,
  environmentalModifiers: EnvironmentalModifiers? = null,
  npcAvailabilityById: Map<String, NpcAvailability> = emptyMap(),
  encounterPreviewNames: List<String> = emptyList(),
  characterState: PlayerCharacterState,
  nearbyInteraction: NearbyInteraction?,
  openingChest: AdventureViewModel.OpeningChestState? = null,
  isOnline: Boolean,
  isSyncing: Boolean,
  immersiveMode: Boolean,
  hudWindowInsets: WindowInsets = WindowInsets.safeDrawing,
  onMove: (dx: Int, dy: Int) -> Unit,
  onStopMoving: () -> Unit,
  onInteract: () -> Unit,
  onTapTile: (Int, Int) -> Unit,
  onSearchArea: () -> Unit,
  onOpenWorldMap: () -> Unit,
  onOpenQuestLog: () -> Unit,
  onRefreshClock: () -> Unit,
  onOpenMart: () -> Unit,
  onOpenSettings: () -> Unit,
  onToggleImmersive: () -> Unit,
  onSwitchWorldMode: (() -> Unit)? = null,
  onOpenBag: () -> Unit = {},
  onOpenPvpBattle: () -> Unit = {},
) {
  val envAccent = remember(location.environment) { environmentAccentColor(location.environment) }

  var targetZoom by rememberSaveable { mutableFloatStateOf(1.0f) }
  var showMiniMap by rememberSaveable { mutableStateOf(false) }
  var showHudTools by rememberSaveable { mutableStateOf(false) }

  val isStandingInGrass =
    remember(location.id, progress.playerX, progress.playerY) {
      val row = location.grid.getOrNull(progress.playerY)
      row?.getOrNull(progress.playerX) == AdventureTileType.GRASS
    }
  val isAdjacentToGrass =
    remember(location.id, progress.playerX, progress.playerY) {
      val dirs = arrayOf(0 to -1, 0 to 1, -1 to 0, 1 to 0)
      dirs.any { (dx, dy) ->
        location.grid.getOrNull(progress.playerY + dy)?.getOrNull(progress.playerX + dx) ==
          AdventureTileType.GRASS
      }
    }

  val primaryAction =
    remember(nearbyInteraction, isStandingInGrass, openingChest) {
      resolvePrimaryHudAction(
        nearbyInteraction = nearbyInteraction,
        isStandingInGrass = isStandingInGrass,
        isBusy = openingChest != null,
      )
    }

  val showSecondarySearch =
    !primaryAction.triggersSearchWild && (isStandingInGrass || isAdjacentToGrass)

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(DeepNavyBg)) {
    val isCompactHeight = maxHeight < 440.dp
    val isCompactWidth = maxWidth < 360.dp

    val joystickSize =
      when {
        isCompactWidth -> 92.dp
        isCompactHeight -> 98.dp
        maxWidth < 500.dp -> 108.dp
        else -> 122.dp
      }
    val primaryButtonSize = if (isCompactWidth || isCompactHeight) 62.dp else 72.dp
    val hudPad = 8.dp
    val controlCornerPad = 8.dp

    AdventureTileGridCanvas(
      location = location,
      progress = progress,
      timeOfDay = timeOfDay,
      npcAvailabilityById = npcAvailabilityById,
      characterState = characterState,
      nearbyInteraction = nearbyInteraction,
      openingChest = openingChest,
      onTapTile = onTapTile,
      modifier = Modifier.fillMaxSize(),
      externalZoom = targetZoom,
      showBuiltInZoomToggle = false,
      preserveSquareTiles = true,
      fillViewport = false,
      fullBleed = true,
    )

    Box(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .fillMaxWidth()
          .defaultMinSize(minHeight = if (isCompactHeight) 76.dp else 96.dp)
          .background(
            Brush.verticalGradient(
              colors = listOf(Color.Transparent, VignetteNavy.copy(alpha = 0.56f)),
            ),
          ),
    )

    Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(hudWindowInsets)) {
      val isZoomedIn = targetZoom > 1.05f
      Row(
        modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(hudPad),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Column(
          verticalArrangement = Arrangement.spacedBy(6.dp),
          horizontalAlignment = Alignment.Start,
          modifier = Modifier.weight(1f),
        ) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = FloatingHudColors.NavyGlass,
              border = BorderStroke(1.dp, envAccent.copy(alpha = 0.6f)),
            ) {
              Text(
                text = location.name,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
            ClockChip(
              timeOfDay = timeOfDay,
              formattedClockLabel = clockState.formattedClockLabel,
              onClick = onRefreshClock,
            )
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
          ) {
            FloatingCompassToggleButton(
              expanded = showMiniMap,
              onClick = { showMiniMap = !showMiniMap },
            )

            AnimatedVisibility(
              visible = showMiniMap,
              enter = fadeIn() + scaleIn(initialScale = 0.85f),
              exit = fadeOut() + scaleOut(targetScale = 0.85f),
            ) {
              FloatingMiniMapCard(
                location = location,
                progress = progress,
                onOpenWorldMap = onOpenWorldMap,
              )
            }
          }
        }

        Column(
          verticalArrangement = Arrangement.spacedBy(6.dp),
          horizontalAlignment = Alignment.End,
        ) {
          FloatingMapControlsRow(
            isZoomedIn = isZoomedIn,
            zoomTag = "adv_camera_zoom_toggle",
            onToggleZoom = { targetZoom = if (isZoomedIn) 1.0f else 1.35f },
            immersiveMode = immersiveMode,
            immersiveTag = "adv_immersive_toggle",
            onToggleImmersive = onToggleImmersive,
            showTools = showHudTools,
            menuTag = "adv_hud_menu_toggle",
            menuClosedDesc = "More map tools",
            menuOpenDesc = "Hide map tools",
            showMenuAlertDot = hasClaimableQuest,
            onToggleTools = { showHudTools = !showHudTools },
          )

          AnimatedVisibility(
            visible = showHudTools,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            Column(
              verticalArrangement = Arrangement.spacedBy(6.dp),
              horizontalAlignment = Alignment.End,
            ) {
              FloatingSecondaryCircleButton(
                icon = Icons.Filled.Map,
                contentDescription = "Open world map",
                tag = "adventure_map_button",
                containerColor = FloatingHudColors.NavyGlass,
                borderColor = FloatingHudColors.NavyBorder,
                onClick = {
                  showHudTools = false
                  onOpenWorldMap()
                },
              )

              FloatingQuestCircleButton(
                hasClaimableQuest = hasClaimableQuest,
                onClick = {
                  showHudTools = false
                  onOpenQuestLog()
                },
              )

              FloatingSecondaryCircleButton(
                icon = Icons.Filled.SportsEsports,
                contentDescription = "2-Device PvP Battle",
                tag = "adventure_pvp_button",
                tint = CrimsonOrb,
                containerColor = FloatingHudColors.NavyGlass,
                borderColor = FloatingHudColors.NavyBorder,
                onClick = {
                  showHudTools = false
                  onOpenPvpBattle()
                },
              )

              if (onSwitchWorldMode != null) {
                FloatingSecondaryCircleButton(
                  icon = Icons.Filled.SwapHoriz,
                  contentDescription = stringResource(R.string.world_mode_switch_classic),
                  tag = "adv_switch_mode_button",
                  tint = EmeraldMeadow,
                  containerColor = FloatingHudColors.NavyGlass,
                  borderColor = FloatingHudColors.NavyBorder,
                  onClick = {
                    showHudTools = false
                    onSwitchWorldMode()
                  },
                )
              }

              FloatingSecondaryCircleButton(
                icon = Icons.Filled.Settings,
                contentDescription = "Settings",
                tag = "adv_settings_button",
                containerColor = FloatingHudColors.NavyGlass,
                borderColor = FloatingHudColors.NavyBorder,
                onClick = {
                  showHudTools = false
                  onOpenSettings()
                },
              )
            }
          }
        }
      }

      val unavailableHint = nearbyInteraction?.takeIf { !it.isAvailable }?.unavailableReason
      AnimatedVisibility(
        visible = !unavailableHint.isNullOrBlank(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = FloatingHudColors.NavyGlass,
          border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.55f)),
        ) {
          Text(
            text = unavailableHint.orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            color = GoldenCompass,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }
      }

      VirtualJoystickPad(
        onStep = onMove,
        onRelease = onStopMoving,
        outerSize = joystickSize,
        modifier = Modifier.align(Alignment.BottomStart).padding(start = controlCornerPad, bottom = controlCornerPad),
      )

      ContextualActionCluster(
        primarySpec = primaryAction,
        showSecondarySearch = showSecondarySearch,
        primaryButtonSize = primaryButtonSize,
        onPrimaryClick = {
          when {
            primaryAction.triggersSearchWild -> onSearchArea()
            nearbyInteraction?.kind == InteractionKind.MART -> onOpenMart()
            else -> onInteract()
          }
        },
        onSearchClick = onSearchArea,
        onOpenBag = onOpenBag,
        modifier = Modifier.align(Alignment.BottomEnd).padding(end = controlCornerPad, bottom = controlCornerPad),
      )
    }
  }
}
