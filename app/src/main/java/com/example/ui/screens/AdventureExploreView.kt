package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AdventureEnvironmentType
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureTileType
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.TimeOfDay
import com.example.domain.model.TrainerProfile
import com.example.domain.model.WeatherState
import com.example.domain.world.EnvironmentalModifiers
import com.example.domain.world.GameClockState
import com.example.domain.world.NpcAvailability
import com.example.ui.components.ConnectivityBadge
import com.example.ui.components.ContextualActionCluster
import com.example.ui.components.FloatingCompassToggleButton
import com.example.ui.components.FloatingHudColors
import com.example.ui.components.FloatingMiniMapCard
import com.example.ui.components.FloatingQuestCircleButton
import com.example.ui.components.FloatingSecondaryCircleButton
import com.example.ui.components.HpProgressBar
import com.example.ui.components.VirtualJoystickPad
import com.example.ui.components.biomeFromAdventureEnvironment
import com.example.ui.components.computeOverworldCamera
import com.example.ui.components.drawAdventurePixelOverworld
import com.example.ui.components.resolvePrimaryHudAction
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.DeepNavyBg
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.OverworldControlSurface
import com.example.ui.theme.OverworldGlassSurface
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.VignetteNavy
import com.example.ui.viewmodel.AdventureViewModel
import com.example.ui.viewmodel.WorldExplorationMode
import com.example.world.AdventureWorldEngine
import com.example.world.InteractionKind
import com.example.world.NearbyInteraction
import com.example.world.PlayerCharacterState
import kotlin.math.abs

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
              .defaultMinSize(minHeight = 36.dp)
              .clip(RoundedCornerShape(11.dp))
              .clickable { onSelectMode(mode) }
              .testTag("world_mode_${mode.name.lowercase()}"),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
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
    // Sleek compact top status strip (preserves clock chip, coins, weather, lead HP without bloating map)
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

    // Maximized Full-Viewport Interactive Map + Floating Overlay Controls
    BoxWithConstraints(
      modifier =
        Modifier.weight(1f)
          .fillMaxSize()
          .padding(bottom = 2.dp),
    ) {
      val joystickSize = if (maxWidth < 360.dp) 108.dp else 124.dp

      // LAYER 0 (Background): Existing 8-layer crisp 16-bit pixel-art overworld map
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

      // Subtle bottom edge vignette so floating HUD labels read crisply over bright grass/sand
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

      // LAYER 1 (Top-Left): Compact location pill (in immersive mode) + Compass / Minimap toggle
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

      // LAYER 1 (Top-Right): Floating Map Controls (Zoom, Expand/Collapse, Atlas, Quests, Settings)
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
          // Zoom toggle pill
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

          // Expand / Collapse map (fullscreen / immersive)
          FloatingSecondaryCircleButton(
            icon = if (immersiveMode) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
            contentDescription = if (immersiveMode) "Collapse map HUD" else "Expand map",
            tag = "adv_immersive_toggle",
            containerColor = FloatingHudColors.NavyGlass,
            borderColor = FloatingHudColors.NavyBorder,
            onClick = onToggleImmersive,
          )
        }

        // Compact secondary utility icons stacked cleanly on right edge
        FloatingSecondaryCircleButton(
          icon = Icons.Filled.Map,
          contentDescription = "Open world map",
          tag = "adventure_map_button",
          containerColor = FloatingHudColors.NavyGlass,
          borderColor = FloatingHudColors.NavyBorder,
          onClick = onOpenWorldMap,
        )

        FloatingQuestCircleButton(
          hasClaimableQuest = hasClaimableQuest,
          onClick = onOpenQuestLog,
        )

        FloatingSecondaryCircleButton(
          icon = Icons.Filled.SportsEsports,
          contentDescription = "2-Device PvP Battle",
          tag = "adventure_pvp_button",
          tint = com.example.ui.theme.CrimsonOrb,
          containerColor = FloatingHudColors.NavyGlass,
          borderColor = FloatingHudColors.NavyBorder,
          onClick = onOpenPvpBattle,
        )

        FloatingSecondaryCircleButton(
          icon = Icons.Filled.Settings,
          contentDescription = "Settings",
          tag = "adv_settings_button",
          containerColor = FloatingHudColors.NavyGlass,
          borderColor = FloatingHudColors.NavyBorder,
          onClick = onOpenSettings,
        )
      }

      // Subtle floating contextual notice when an NPC is unavailable / away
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

      // LAYER 2 (Bottom-Left): Floating Translucent Virtual Joystick
      VirtualJoystickPad(
        onStep = onMove,
        onRelease = onStopMoving,
        outerSize = joystickSize,
        modifier =
          Modifier.align(Alignment.BottomStart)
            .padding(start = 12.dp, bottom = 12.dp),
      )

      // LAYER 2 (Bottom-Right): Floating Dynamic Contextual Primary & Secondary Action Cluster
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

@Composable
private fun CompactAdventureTopBar(
  location: AdventureLocation,
  envAccent: Color,
  totalLocationsCount: Int,
  progress: ExplorationProgress,
  timeOfDay: TimeOfDay,
  clockState: GameClockState,
  leadPokemon: OwnedPokemon?,
  coins: Int,
  isOnline: Boolean,
  isSyncing: Boolean,
  onRefreshClock: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = OverworldGlassSurface.copy(alpha = 0.92f),
    border = BorderStroke(1.dp, envAccent.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = location.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (location.isDungeon) {
            HudStatusBadge(
              label = "F${location.stageNumber}/${location.totalStages}",
              tint = envAccent,
            )
          }
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ClockChip(
            timeOfDay = timeOfDay,
            formattedClockLabel = clockState.formattedClockLabel,
            onClick = onRefreshClock,
          )
          Surface(
            shape = RoundedCornerShape(50),
            color = GoldenCompass.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                Icons.Filled.MonetizationOn,
                contentDescription = "PokéCoins",
                tint = GoldenCompass,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = "$coins",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                fontWeight = FontWeight.Bold,
                color = GoldenCompass,
              )
            }
          }
          ConnectivityBadge(isOnline = isOnline, isSyncing = isSyncing)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (leadPokemon != null) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "${leadPokemon.displayName} Lv.${leadPokemon.level}",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = Color.White.copy(alpha = 0.85f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            HpProgressBar(
              currentHp = leadPokemon.currentHp,
              maxHp = leadPokemon.maxHp,
              height = 6.dp,
              showLabel = false,
              modifier = Modifier.weight(1f),
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          HudStatusBadge(label = progress.currentWeather.label, tint = SapphireSky)
          HudStatusBadge(
            label = "${progress.discoveredLocationIds.size}/$totalLocationsCount",
            tint = EmeraldMeadow,
          )
          if (progress.collectedKeys.isNotEmpty()) {
            Surface(shape = RoundedCornerShape(50), color = CrimsonOrb.copy(alpha = 0.22f)) {
              Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Icon(Icons.Filled.Key, contentDescription = null, tint = CrimsonOrb, modifier = Modifier.size(10.dp))
                Text(
                  text = "${progress.collectedKeys.size}",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  color = CrimsonOrb,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ClockChip(
  timeOfDay: TimeOfDay,
  formattedClockLabel: String,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = GoldenCompass.copy(alpha = 0.16f),
    modifier =
      Modifier.clip(RoundedCornerShape(50))
        .clickable(onClick = onClick)
        .testTag("time_of_day_chip"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Icon(
        imageVector =
          if (timeOfDay == TimeOfDay.NIGHT || timeOfDay == TimeOfDay.DUSK) Icons.Filled.Brightness4
          else Icons.Filled.WbSunny,
        contentDescription = null,
        tint = GoldenCompass,
        modifier = Modifier.size(11.dp),
      )
      Text(
        text = formattedClockLabel,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        color = GoldenCompass,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
private fun HudStatusBadge(label: String, tint: Color) {
  Surface(
    shape = RoundedCornerShape(50),
    color = tint.copy(alpha = 0.16f),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
      color = tint,
      maxLines = 1,
      softWrap = false,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

@Composable
fun AdventureTileGridCanvas(
  location: AdventureLocation,
  progress: ExplorationProgress,
  timeOfDay: TimeOfDay,
  npcAvailabilityById: Map<String, NpcAvailability> = emptyMap(),
  characterState: PlayerCharacterState,
  nearbyInteraction: NearbyInteraction?,
  openingChest: AdventureViewModel.OpeningChestState? = null,
  onTapTile: (Int, Int) -> Unit,
  modifier: Modifier = Modifier.fillMaxWidth().aspectRatio(1f),
  externalZoom: Float? = null,
  showBuiltInZoomToggle: Boolean = true,
  preserveSquareTiles: Boolean = false,
) {
  val rows = location.grid.size
  val cols = location.grid.firstOrNull()?.size ?: 10

  val animPlayerX by animateFloatAsState(
    targetValue = progress.playerX.toFloat(),
    animationSpec = spring(stiffness = 460f, dampingRatio = 0.88f),
    label = "adv_player_x",
  )
  val animPlayerY by animateFloatAsState(
    targetValue = progress.playerY.toFloat(),
    animationSpec = spring(stiffness = 460f, dampingRatio = 0.88f),
    label = "adv_player_y",
  )

  val chestOpenAnim = remember { Animatable(0f) }
  LaunchedEffect(openingChest?.treasureId) {
    if (openingChest != null) {
      chestOpenAnim.snapTo(0f)
      chestOpenAnim.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
      )
    } else {
      chestOpenAnim.snapTo(0f)
    }
  }

  val shimmer = rememberInfiniteTransition(label = "adv_idle")
  val pulseAlpha by shimmer.animateFloat(
    initialValue = 0.5f,
    targetValue = 0.98f,
    animationSpec = infiniteRepeatable(tween(1050), RepeatMode.Reverse),
    label = "adv_pulse",
  )
  val idleBobPx by shimmer.animateFloat(
    initialValue = 0f,
    targetValue = -2.2f,
    animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
    label = "adv_bob",
  )
  val windSway by shimmer.animateFloat(
    initialValue = -1f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "adv_wind_sway",
  )
  val animCycle by shimmer.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
    label = "adv_pixel_cycle",
  )
  val waterFrame = ((animCycle * 4f).toInt()) % 4
  val grassFrame = ((animCycle * 3f).toInt()) % 3
  val portalFrame = ((animCycle * 3f).toInt()) % 3
  val particlePhase = if (progress.currentWeather != WeatherState.CLEAR) animCycle else 0f

  var internalZoom by rememberSaveable { mutableFloatStateOf(1.0f) }
  val desiredZoom = externalZoom ?: internalZoom
  val animZoom by animateFloatAsState(
    targetValue = desiredZoom,
    animationSpec = spring(stiffness = 380f, dampingRatio = 0.86f),
    label = "adv_camera_zoom",
  )
  val latestFocusX by rememberUpdatedState(animPlayerX)
  val latestFocusY by rememberUpdatedState(animPlayerY)
  val latestZoom by rememberUpdatedState(animZoom)
  val latestOnTapTile by rememberUpdatedState(onTapTile)

  val biome = remember(location.environment) { biomeFromAdventureEnvironment(location.environment) }

  Card(
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.5.dp, environmentAccentColor(location.environment).copy(alpha = 0.58f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    modifier = modifier,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Canvas(
        modifier =
          Modifier.fillMaxSize()
            .testTag("adventure_map_canvas")
            .pointerInput(rows, cols, preserveSquareTiles) {
              detectTapGestures { offset ->
                val cam =
                  computeOverworldCamera(
                    canvasW = size.width.toFloat(),
                    canvasH = size.height.toFloat(),
                    cols = cols,
                    rows = rows,
                    focusX = latestFocusX,
                    focusY = latestFocusY,
                    zoom = latestZoom,
                    preserveSquareTiles = preserveSquareTiles,
                  )
                val (tx, ty) = cam.screenToTile(offset.x, offset.y, cols, rows)
                latestOnTapTile(tx, ty)
              }
            }
      ) {
        val cam =
          computeOverworldCamera(
            canvasW = size.width,
            canvasH = size.height,
            cols = cols,
            rows = rows,
            focusX = animPlayerX,
            focusY = animPlayerY,
            zoom = animZoom,
            preserveSquareTiles = preserveSquareTiles,
          )
        drawAdventurePixelOverworld(
          location = location,
          progress = progress,
          timeOfDay = timeOfDay,
          npcAvailabilityById = npcAvailabilityById,
          characterState = characterState,
          nearbyInteraction = nearbyInteraction,
          openingChestTile = openingChest?.let { it.tileX to it.tileY },
          chestOpenProgress = chestOpenAnim.value,
          animPlayerX = animPlayerX,
          animPlayerY = animPlayerY,
          camera = cam,
          biome = biome,
          waterFrame = waterFrame,
          grassFrame = grassFrame,
          portalFrame = portalFrame,
          smokePhase = animCycle,
          windSway = windSway,
          pulseAlpha = pulseAlpha,
          idleBobPx = idleBobPx,
          particlePhase = particlePhase,
        )
      }

      if (showBuiltInZoomToggle) {
        val isZoomedIn = desiredZoom > 1.05f
        Surface(
          onClick = { internalZoom = if (isZoomedIn) 1.0f else 1.35f },
          shape = RoundedCornerShape(10.dp),
          color = OverworldControlSurface.copy(alpha = 0.72f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
          modifier =
            Modifier.align(Alignment.TopEnd)
              .padding(6.dp)
              .minimumInteractiveComponentSize()
              .testTag("adv_camera_zoom_toggle"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Icon(
              imageVector = if (isZoomedIn) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
              contentDescription = if (isZoomedIn) "Show full map" else "Zoom RPG camera",
              tint = Color.White,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = if (isZoomedIn) "1.4×" else "1.0×",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
          }
        }
      }
    }
  }
}

fun adventureTileCanDirectInteract(
  location: AdventureLocation,
  x: Int,
  y: Int,
  progress: ExplorationProgress,
): Boolean {
  if (!AdventureWorldEngine.isWithinBounds(location, x, y)) return false
  val tile = location.grid[y][x]
  if (tile == AdventureTileType.CHEST) {
    val treasure = location.treasures.firstOrNull { it.x == x && it.y == y }
    return treasure == null || treasure.id !in progress.collectedTreasureIds
  }
  return !AdventureWorldEngine.isTilePassable(location, x, y, progress) &&
    tile in
      setOf(
        AdventureTileType.SHRINE,
        AdventureTileType.MART,
        AdventureTileType.HOUSE,
        AdventureTileType.NPC,
        AdventureTileType.BOSS,
        AdventureTileType.SIGN,
        AdventureTileType.CHEST,
        AdventureTileType.SWITCH,
        AdventureTileType.LOCKED_DOOR,
        AdventureTileType.MOVABLE_BOULDER,
        AdventureTileType.SECRET_WALL,
        AdventureTileType.LEGENDARY_ALTAR,
      )
}

fun adventureTileTapDelta(dx: Int, dy: Int): Pair<Int, Int> =
  if (abs(dx) >= abs(dy)) (if (dx > 0) 1 else -1) to 0
  else 0 to (if (dy > 0) 1 else -1)
