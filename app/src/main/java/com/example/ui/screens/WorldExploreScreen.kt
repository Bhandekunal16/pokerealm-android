package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SeedCatalog
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.RegionProgressState
import com.example.domain.model.StoryProgressionEngine
import com.example.domain.model.TileType
import com.example.domain.model.TrainerProfile
import com.example.domain.model.WorldZone
import com.example.ui.components.ContextualActionCluster
import com.example.ui.components.FloatingHudColors
import com.example.ui.components.FloatingMapControlsRow
import com.example.ui.components.FloatingSecondaryCircleButton
import com.example.ui.components.VirtualJoystickPad
import com.example.ui.components.resolvePrimaryHudAction
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.DeepNavyBg
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.VignetteNavy
import com.example.world.InteractionKind
import com.example.world.NearbyInteraction
import com.example.world.PlayerCharacterState
import com.example.world.WorldCollisionEngine
import kotlin.math.abs

@Composable
fun WorldExploreScreen(
  trainer: TrainerProfile,
  party: List<OwnedPokemon>,
  characterState: PlayerCharacterState,
  nearbyInteraction: NearbyInteraction?,
  isOnline: Boolean,
  isSyncing: Boolean,
  immersiveMode: Boolean,
  hudWindowInsets: WindowInsets = WindowInsets.safeDrawing,
  regionProgressStates: List<RegionProgressState> =
    remember(trainer) {
      StoryProgressionEngine.buildRegionProgressStates(trainer, SeedCatalog.zones)
    },
  onMove: (dx: Int, dy: Int) -> Unit,
  onStopMoving: () -> Unit,
  onInteract: () -> Unit,
  onTapInteractiveTile: (x: Int, y: Int) -> Unit,
  onSearchGrass: () -> Unit,
  onSwitchZone: (String) -> Unit,
  onOpenMart: () -> Unit,
  onOpenSettings: () -> Unit,
  onToggleImmersive: () -> Unit,
  onSwitchWorldMode: (() -> Unit)? = null,
  onChallengeBoss: (WorldZone) -> Unit,
  onOpenBag: () -> Unit = {},
  onOpenPvpBattle: () -> Unit = {},
) {
  val safeZoneId = StoryProgressionEngine.resolveSafeCurrentZoneId(trainer, SeedCatalog.zones)
  val zone = SeedCatalog.zoneById(safeZoneId)
  val resolvedRegionStates =
    regionProgressStates.ifEmpty {
      StoryProgressionEngine.buildRegionProgressStates(trainer, SeedCatalog.zones)
    }
  val currentRegionState = resolvedRegionStates.firstOrNull { it.zone.id == zone.id }
  val isBossDefeated = currentRegionState?.bossDefeated == true
  val isNextPortalLocked =
    zone.nextZoneId != null &&
      resolvedRegionStates.firstOrNull { it.zone.id == zone.nextZoneId }?.isUnlocked != true

  var targetZoom by rememberSaveable { mutableFloatStateOf(1.0f) }
  var showWorldTools by rememberSaveable { mutableStateOf(false) }
  var showLandscapeRegions by rememberSaveable { mutableStateOf(false) }

  val isStandingInGrass =
    remember(zone.id, trainer.playerX, trainer.playerY) {
      zone.grid.getOrNull(trainer.playerY)?.getOrNull(trainer.playerX) == TileType.GRASS
    }
  val isAdjacentToGrass =
    remember(zone.id, trainer.playerX, trainer.playerY) {
      val dirs = arrayOf(0 to -1, 0 to 1, -1 to 0, 1 to 0)
      dirs.any { (dx, dy) ->
        zone.grid.getOrNull(trainer.playerY + dy)?.getOrNull(trainer.playerX + dx) == TileType.GRASS
      }
    }

  val primaryAction =
    remember(nearbyInteraction, isStandingInGrass) {
      resolvePrimaryHudAction(
        nearbyInteraction = nearbyInteraction,
        isStandingInGrass = isStandingInGrass,
        isBusy = false,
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

    WorldTileGridCanvas(
      zone = zone,
      playerX = trainer.playerX,
      playerY = trainer.playerY,
      characterState = characterState,
      nearbyInteraction = nearbyInteraction,
      isBossDefeated = isBossDefeated,
      isNextPortalLocked = isNextPortalLocked,
      modifier = Modifier.fillMaxSize(),
      externalZoom = targetZoom,
      showBuiltInZoomToggle = false,
      preserveSquareTiles = true,
      fillViewport = false,
      fullBleed = true,
      onTapTile = { tx, ty ->
        val dx = tx - trainer.playerX
        val dy = ty - trainer.playerY
        val isAdjacentInteractive =
          (abs(dx) + abs(dy) == 1) &&
            WorldCollisionEngine.isWithinBounds(zone, tx, ty) &&
            !WorldCollisionEngine.isTileWalkable(zone.grid[ty][tx]) &&
            zone.grid[ty][tx] in
              setOf(
                TileType.SHRINE,
                TileType.MART,
                TileType.HOUSE,
                TileType.NPC_RIVAL,
                TileType.SIGN,
              )

        when {
          dx == 0 && dy == 0 -> onInteract()
          isAdjacentInteractive -> onTapInteractiveTile(tx, ty)
          abs(dx) >= abs(dy) -> onMove(if (dx > 0) 1 else -1, 0)
          else -> onMove(0, if (dy > 0) 1 else -1)
        }
      },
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
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            onClick = { showLandscapeRegions = !showLandscapeRegions },
            shape = RoundedCornerShape(50),
            color = FloatingHudColors.NavyGlass,
            border = BorderStroke(1.dp, EmeraldMeadow.copy(alpha = 0.6f)),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("world_compact_zone_pill"),
          ) {
            Text(
              text = "${zone.name} • ${trainer.badges}/${resolvedRegionStates.size}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            )
          }
          AnimatedVisibility(
            visible = showLandscapeRegions,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              resolvedRegionStates.forEach { regionState ->
                StoryRegionPill(
                  regionState = regionState,
                  isSelected = regionState.zone.id == zone.id,
                  onClick = {
                    showLandscapeRegions = false
                    onSwitchZone(regionState.zone.id)
                  },
                )
              }
            }
          }
        }

        Column(
          verticalArrangement = Arrangement.spacedBy(6.dp),
          horizontalAlignment = Alignment.End,
        ) {
          FloatingMapControlsRow(
            isZoomedIn = isZoomedIn,
            zoomTag = "world_camera_zoom_toggle",
            onToggleZoom = { targetZoom = if (isZoomedIn) 1.0f else 1.35f },
            immersiveMode = immersiveMode,
            immersiveTag = "immersive_toggle",
            onToggleImmersive = onToggleImmersive,
            showTools = showWorldTools,
            menuTag = "world_hud_menu_toggle",
            menuClosedDesc = "More world tools",
            menuOpenDesc = "Hide world tools",
            showMenuAlertDot = !isBossDefeated,
            onToggleTools = { showWorldTools = !showWorldTools },
          )

          AnimatedVisibility(
            visible = showWorldTools,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            Column(
              verticalArrangement = Arrangement.spacedBy(6.dp),
              horizontalAlignment = Alignment.End,
            ) {
              FloatingSecondaryCircleButton(
                icon = if (isBossDefeated) Icons.Filled.CheckCircle else Icons.Filled.EmojiEvents,
                contentDescription =
                  if (isBossDefeated) "${currentRegionState.badgeName} earned"
                  else "Battle ${zone.bossTrainerName} level ${zone.bossLevel}",
                tag = "challenge_boss_button",
                tint = if (isBossDefeated) EmeraldMeadow else GoldenCompass,
                containerColor = FloatingHudColors.NavyGlass,
                borderColor =
                  if (isBossDefeated) EmeraldMeadow.copy(alpha = 0.65f)
                  else GoldenCompass.copy(alpha = 0.72f),
                showAlertDot = !isBossDefeated,
                onClick = {
                  showWorldTools = false
                  if (!isBossDefeated) onChallengeBoss(zone)
                },
              )

              FloatingSecondaryCircleButton(
                icon = Icons.Filled.Storefront,
                contentDescription = "Open Poké Mart",
                tag = "quick_mart_button",
                tint = SapphireSky,
                containerColor = FloatingHudColors.NavyGlass,
                borderColor = FloatingHudColors.NavyBorder,
                onClick = {
                  showWorldTools = false
                  onOpenMart()
                },
              )

              FloatingSecondaryCircleButton(
                icon = Icons.Filled.SportsEsports,
                contentDescription = "2-Device PvP Battle",
                tag = "world_pvp_button",
                tint = CrimsonOrb,
                containerColor = FloatingHudColors.NavyGlass,
                borderColor = FloatingHudColors.NavyBorder,
                onClick = {
                  showWorldTools = false
                  onOpenPvpBattle()
                },
              )

              if (onSwitchWorldMode != null) {
                FloatingSecondaryCircleButton(
                  icon = Icons.Filled.SwapHoriz,
                  contentDescription = stringResource(R.string.world_mode_switch_adventure),
                  tag = "world_switch_mode_button",
                  tint = EmeraldMeadow,
                  containerColor = FloatingHudColors.NavyGlass,
                  borderColor = FloatingHudColors.NavyBorder,
                  onClick = {
                    showWorldTools = false
                    onSwitchWorldMode()
                  },
                )
              }

              FloatingSecondaryCircleButton(
                icon = Icons.Filled.Settings,
                contentDescription = "Settings",
                tag = "world_settings_button",
                containerColor = FloatingHudColors.NavyGlass,
                borderColor = FloatingHudColors.NavyBorder,
                onClick = {
                  showWorldTools = false
                  onOpenSettings()
                },
              )
            }
          }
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
            primaryAction.triggersSearchWild -> onSearchGrass()
            nearbyInteraction?.kind == InteractionKind.MART -> onOpenMart()
            else -> onInteract()
          }
        },
        onSearchClick = onSearchGrass,
        onOpenBag = onOpenBag,
        modifier = Modifier.align(Alignment.BottomEnd).padding(end = controlCornerPad, bottom = controlCornerPad),
      )
    }
  }
}
