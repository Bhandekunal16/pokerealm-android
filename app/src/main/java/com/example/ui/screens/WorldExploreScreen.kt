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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SeedCatalog
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.RegionProgressState
import com.example.domain.model.StoryProgressionEngine
import com.example.domain.model.TileType
import com.example.domain.model.TrainerProfile
import com.example.domain.model.WorldZone
import com.example.ui.components.ContextualActionCluster
import com.example.ui.components.FloatingHudColors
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
  onChallengeBoss: (WorldZone) -> Unit,
  onOpenBag: () -> Unit = {},
  onOpenPvpBattle: () -> Unit = {},
) {
  val safeZoneId = StoryProgressionEngine.resolveSafeCurrentZoneId(trainer, SeedCatalog.zones)
  val zone = SeedCatalog.zoneById(safeZoneId)
  val leadPokemon = remember(party) { party.firstOrNull { !it.isFainted } ?: party.firstOrNull() }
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
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CompactClassicTopBar(
          zone = zone,
          leadPokemon = leadPokemon,
          coins = trainer.coins,
          badges = trainer.badges,
          totalRegions = resolvedRegionStates.size,
          isOnline = isOnline,
          isSyncing = isSyncing,
        )

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          resolvedRegionStates.forEach { regionState ->
            StoryRegionPill(
              regionState = regionState,
              isSelected = regionState.zone.id == zone.id,
              onClick = { onSwitchZone(regionState.zone.id) },
            )
          }
        }
      }
    }

    BoxWithConstraints(
      modifier =
        Modifier.weight(1f)
          .fillMaxSize()
          .padding(bottom = 2.dp),
    ) {
      val joystickSize = if (maxWidth < 360.dp) 108.dp else 124.dp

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
            .defaultMinSize(minHeight = 96.dp)
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, VignetteNavy.copy(alpha = 0.56f)),
              ),
            ),
      )

      if (immersiveMode) {
        Surface(
          shape = RoundedCornerShape(50),
          color = FloatingHudColors.NavyGlass,
          border = BorderStroke(1.dp, EmeraldMeadow.copy(alpha = 0.6f)),
          modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
        ) {
          Text(
            text = "${zone.name} • ${trainer.badges}/${resolvedRegionStates.size}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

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
            modifier = Modifier.minimumInteractiveComponentSize().testTag("world_camera_zoom_toggle"),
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
            tag = "immersive_toggle",
            containerColor = FloatingHudColors.NavyGlass,
            borderColor = FloatingHudColors.NavyBorder,
            onClick = onToggleImmersive,
          )

          FloatingSecondaryCircleButton(
            icon = if (showWorldTools) Icons.Filled.Close else Icons.Filled.MoreVert,
            contentDescription = if (showWorldTools) "Hide world tools" else "More world tools",
            tag = "world_hud_menu_toggle",
            tint = if (!isBossDefeated && !showWorldTools) GoldenCompass else Color.White,
            containerColor = FloatingHudColors.NavyGlass,
            borderColor =
              if (!isBossDefeated && !showWorldTools) GoldenCompass.copy(alpha = 0.72f)
              else FloatingHudColors.NavyBorder,
            showAlertDot = !isBossDefeated && !showWorldTools,
            onClick = { showWorldTools = !showWorldTools },
          )
        }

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
            primaryAction.triggersSearchWild -> onSearchGrass()
            nearbyInteraction?.kind == InteractionKind.MART -> onOpenMart()
            else -> onInteract()
          }
        },
        onSearchClick = onSearchGrass,
        onOpenBag = onOpenBag,
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .padding(end = 12.dp, bottom = 12.dp),
      )
    }
  }
}
