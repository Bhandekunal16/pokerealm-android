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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.ui.components.FloatingMiniMapCard
import com.example.ui.components.FloatingQuestCircleButton
import com.example.ui.components.FloatingSecondaryCircleButton
import com.example.ui.components.VirtualJoystickPad
import com.example.ui.components.resolvePrimaryHudAction
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.DeepNavyBg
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
 * Full-viewport Open Adventure screen with PUBG-style floating RPG HUD controls:
 * - Maximized 2.5D pixel-art overworld map (~80–90% of available gameplay area)
 * - Compact collapsible top telemetry strip
 * - Floating bottom-left translucent virtual joystick (continuous 4-way movement)
 * - Floating bottom-right dynamic contextual primary action + secondary actions & Bag shortcut
 * - Floating top-left compass/minimap toggle & top-right map zoom / expand / quick-access controls
 */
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
  onOpenBag: () -> Unit = {},
  onOpenPvpBattle: () -> Unit = {},
) {
  val leadPokemon = remember(party) { party.firstOrNull { !it.isFainted } ?: party.firstOrNull() }
  val envAccent = remember(location.environment) { environmentAccentColor(location.environment) }

  var targetZoom by rememberSaveable { mutableFloatStateOf(1.0f) }
  var showMiniMap by rememberSaveable { mutableStateOf(false) }
  var showHudTools by rememberSaveable { mutableStateOf(false) }

  // Determine proximity to tall grass so "Search Wild Area" appears only when contextually relevant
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

  // Show secondary Search button only when player is near/in tall grass and primary isn't already Search
  val showSecondarySearch =
    !primaryAction.triggersSearchWild && (isStandingInGrass || isAdjacentToGrass)

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(DeepNavyBg)
        .padding(horizontal = 6.dp, vertical = 2.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    AnimatedVisibility(
      visible = !immersiveMode,
      enter = expandVertically() + fadeIn(),
      exit = shrinkVertically() + fadeOut(),
    ) {
      CompactAdventureTopBar(
        location = location,
        envAccent = envAccent,
        totalLocationsCount = totalLocationsCount,
        progress = progress,
        timeOfDay = timeOfDay,
        clockState = clockState,
        leadPokemon = leadPokemon,
        coins = trainer.coins,
        isOnline = isOnline,
        isSyncing = isSyncing,
        onRefreshClock = onRefreshClock,
      )
    }

    BoxWithConstraints(
      modifier =
        Modifier.weight(1f)
          .fillMaxSize()
          .padding(bottom = 2.dp),
    ) {
      val joystickSize = if (maxWidth < 360.dp) 108.dp else 124.dp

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
      )

      Box(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .fillMaxWidth()
            .defaultMinSize(minHeight = 96.dp)
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, VignetteNavy.copy(alpha = 0.56f)),
              ),
            ),
      )

      // Top-Left: Compact location pill (in immersive mode) + Compass / Minimap toggle
      Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.Start,
        modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
      ) {
        if (immersiveMode) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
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

      // Top-Right: Floating Map Controls (Zoom, Expand/Collapse, Quick Menu)
      val isZoomedIn = targetZoom > 1.05f
      Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.End,
        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            onClick = { targetZoom = if (isZoomedIn) 1.0f else 1.35f },
            shape = RoundedCornerShape(50),
            color = FloatingHudColors.NavyGlass,
            border = BorderStroke(1.2.dp, FloatingHudColors.NavyBorder),
            shadowElevation = 3.dp,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("adv_camera_zoom_toggle"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
              Icon(
                imageVector = if (isZoomedIn) Icons.Filled.ZoomOut else Icons.Filled.ZoomIn,
                contentDescription = if (isZoomedIn) "Zoom out to full map" else "Zoom in RPG camera",
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = if (isZoomedIn) "1.4×" else "1.0×",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
            }
          }

          FloatingSecondaryCircleButton(
            icon = if (immersiveMode) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
            contentDescription = if (immersiveMode) "Collapse map HUD" else "Expand map",
            tag = "adv_immersive_toggle",
            containerColor = FloatingHudColors.NavyGlass,
            borderColor = FloatingHudColors.NavyBorder,
            onClick = onToggleImmersive,
          )

          FloatingSecondaryCircleButton(
            icon = if (showHudTools) Icons.Filled.Close else Icons.Filled.MoreVert,
            contentDescription = if (showHudTools) "Hide map tools" else "More map tools",
            tag = "adv_hud_menu_toggle",
            tint = if (hasClaimableQuest && !showHudTools) GoldenCompass else Color.White,
            containerColor = FloatingHudColors.NavyGlass,
            borderColor =
              if (hasClaimableQuest && !showHudTools) GoldenCompass.copy(alpha = 0.72f)
              else FloatingHudColors.NavyBorder,
            showAlertDot = hasClaimableQuest && !showHudTools,
            onClick = { showHudTools = !showHudTools },
          )
        }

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

      val unavailableHint = nearbyInteraction?.takeIf { !it.isAvailable }?.unavailableReason
      androidx.compose.animation.AnimatedVisibility(
        visible = !unavailableHint.isNullOrBlank(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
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
        modifier =
          Modifier.align(Alignment.BottomStart)
            .padding(start = 12.dp, bottom = 12.dp),
      )

      ContextualActionCluster(
        primarySpec = primaryAction,
        showSecondarySearch = showSecondarySearch,
        onPrimaryClick = {
          when {
            primaryAction.triggersSearchWild -> onSearchArea()
            nearbyInteraction?.kind == InteractionKind.MART -> onOpenMart()
            else -> onInteract()
          }
        },
        onSearchClick = onSearchArea,
        onOpenBag = onOpenBag,
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .padding(end = 12.dp, bottom = 12.dp),
      )
    }
  }
}
