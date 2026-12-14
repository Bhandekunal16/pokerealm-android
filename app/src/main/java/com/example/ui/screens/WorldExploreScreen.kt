package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.local.SeedCatalog
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.RegionProgressState
import com.example.domain.model.StoryProgressionEngine
import com.example.domain.model.TileType
import com.example.domain.model.TrainerProfile
import com.example.domain.model.WorldZone
import com.example.ui.components.ConnectivityBadge
import com.example.ui.components.ContextualActionCluster
import com.example.ui.components.FloatingHudColors
import com.example.ui.components.FloatingSecondaryCircleButton
import com.example.ui.components.HpProgressBar
import com.example.ui.components.VirtualJoystickPad
import com.example.ui.components.biomeFromWorldZone
import com.example.ui.components.computeOverworldCamera
import com.example.ui.components.drawClassicPixelOverworld
import com.example.ui.components.resolvePrimaryHudAction
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.DeepNavyBg
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.OverworldControlSurface
import com.example.ui.theme.OverworldGlassSurface
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.VignetteNavy
import com.example.world.InteractionKind
import com.example.world.NearbyInteraction
import com.example.world.PlayerCharacterState
import com.example.world.WorldCollisionEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    // Compact collapsible top status strip + Story Region selector matching Open Adventure HUD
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

    // Maximized Full-Viewport Interactive Map + Floating Overlay Controls
    BoxWithConstraints(
      modifier =
        Modifier.weight(1f)
          .fillMaxSize()
          .padding(bottom = 2.dp),
    ) {
      val joystickSize = if (maxWidth < 360.dp) 108.dp else 124.dp

      // LAYER 0: Full-viewport 2.5D pixel-art Classic Story overworld map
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

      // LAYER 1 (Top-Left): Compact zone pill when HUD is collapsed in immersive mode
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

      // LAYER 1 (Top-Right): Floating Map Controls (Zoom, Expand/Collapse, Boss, Mart, Settings)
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
        }

        // Regional Boss quick-challenge circular button
        FloatingSecondaryCircleButton(
          icon = if (isBossDefeated) Icons.Filled.CheckCircle else Icons.Filled.EmojiEvents,
          contentDescription =
            if (isBossDefeated) "${currentRegionState?.badgeName ?: "Badge"} earned"
            else "Battle ${zone.bossTrainerName} level ${zone.bossLevel}",
          tag = "challenge_boss_button",
          tint = if (isBossDefeated) EmeraldMeadow else GoldenCompass,
          containerColor = FloatingHudColors.NavyGlass,
          borderColor =
            if (isBossDefeated) EmeraldMeadow.copy(alpha = 0.65f)
            else GoldenCompass.copy(alpha = 0.72f),
          showAlertDot = !isBossDefeated,
          onClick = { if (!isBossDefeated) onChallengeBoss(zone) },
        )

        // Quick Poké Mart button
        FloatingSecondaryCircleButton(
          icon = Icons.Filled.Storefront,
          contentDescription = "Open Poké Mart",
          tag = "quick_mart_button",
          tint = SapphireSky,
          containerColor = FloatingHudColors.NavyGlass,
          borderColor = FloatingHudColors.NavyBorder,
          onClick = onOpenMart,
        )

        // 2-Device PvP Battle quick button
        FloatingSecondaryCircleButton(
          icon = Icons.Filled.SportsEsports,
          contentDescription = "2-Device PvP Battle",
          tag = "world_pvp_button",
          tint = CrimsonOrb,
          containerColor = FloatingHudColors.NavyGlass,
          borderColor = FloatingHudColors.NavyBorder,
          onClick = onOpenPvpBattle,
        )

        // Settings button
        FloatingSecondaryCircleButton(
          icon = Icons.Filled.Settings,
          contentDescription = "Settings",
          tag = "world_settings_button",
          containerColor = FloatingHudColors.NavyGlass,
          borderColor = FloatingHudColors.NavyBorder,
          onClick = onOpenSettings,
        )
      }

      // LAYER 2 (Bottom-Left): Floating Translucent Virtual Joystick (matches Open Adventure)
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

@Composable
private fun CompactClassicTopBar(
  zone: WorldZone,
  leadPokemon: OwnedPokemon?,
  coins: Int,
  badges: Int,
  totalRegions: Int,
  isOnline: Boolean,
  isSyncing: Boolean,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = OverworldGlassSurface.copy(alpha = 0.92f),
    border = BorderStroke(1.dp, EmeraldMeadow.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = zone.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = zone.subtitle,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = Color.White.copy(alpha = 0.7f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = EmeraldMeadow.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, EmeraldMeadow.copy(alpha = 0.5f)),
          ) {
            Text(
              text = "$badges/$totalRegions Badges",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              fontWeight = FontWeight.Bold,
              color = EmeraldMeadow,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            )
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = GoldenCompass.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.MonetizationOn,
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

      if (leadPokemon != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "${leadPokemon.displayName} Lv.${leadPokemon.level}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Box(modifier = Modifier.weight(1f)) {
            HpProgressBar(
              currentHp = leadPokemon.currentHp,
              maxHp = leadPokemon.maxHp,
              height = 6.dp,
              showLabel = false,
            )
          }
          Text(
            text = "${leadPokemon.currentHp}/${leadPokemon.maxHp}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = Color.White.copy(alpha = 0.78f),
          )
        }
      }
    }
  }
}

@Composable
private fun StoryRegionPill(
  regionState: RegionProgressState,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  val accent =
    when {
      !regionState.isUnlocked -> Color.White.copy(alpha = 0.45f)
      isSelected -> CrimsonOrb
      regionState.isCompleted -> EmeraldMeadow
      else -> SapphireSky
    }
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color =
      when {
        isSelected -> CrimsonOrb.copy(alpha = 0.24f)
        regionState.isCompleted -> EmeraldMeadow.copy(alpha = 0.14f)
        !regionState.isUnlocked -> OverworldGlassSurface.copy(alpha = 0.55f)
        else -> OverworldGlassSurface.copy(alpha = 0.85f)
      },
    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, accent.copy(alpha = 0.7f)),
    modifier = Modifier.testTag("zone_chip_${regionState.zone.id}"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      when {
        !regionState.isUnlocked ->
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = "Locked region",
            tint = accent,
            modifier = Modifier.size(13.dp).testTag("zone_lock_${regionState.zone.id}"),
          )
        regionState.isCompleted ->
          Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = "Completed region",
            tint = EmeraldMeadow,
            modifier = Modifier.size(13.dp).testTag("zone_completed_${regionState.zone.id}"),
          )
        else ->
          Icon(
            imageVector = Icons.Filled.Explore,
            contentDescription = "Unlocked region",
            tint = accent,
            modifier = Modifier.size(13.dp),
          )
      }
      Text(
        text = regionState.zone.name,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
        color = if (regionState.isUnlocked) Color.White else Color.White.copy(alpha = 0.55f),
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
internal fun HoldableDPadButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  description: String,
  tag: String,
  onStep: () -> Unit,
  onRelease: () -> Unit,
) {
  val scope = rememberCoroutineScope()
  val currentStep by rememberUpdatedState(onStep)
  val currentRelease by rememberUpdatedState(onRelease)
  var isPressed by remember { mutableStateOf(false) }

  Surface(
    shape = CircleShape,
    color =
      if (isPressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
      else MaterialTheme.colorScheme.surfaceVariant,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (isPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
      ),
    modifier =
      Modifier.size(52.dp)
        .minimumInteractiveComponentSize()
        .testTag(tag)
        .pointerInput(Unit) {
          awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            isPressed = true
            val repeatJob =
              scope.launch {
                currentStep()
                delay(200L)
                while (true) {
                  currentStep()
                  delay(165L)
                }
              }
            waitForUpOrCancellation()
            repeatJob.cancel()
            isPressed = false
            currentRelease()
          }
        },
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = description,
        tint = if (isPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(28.dp),
      )
    }
  }
}

@Composable
fun WorldTileGridCanvas(
  zone: WorldZone,
  playerX: Int,
  playerY: Int,
  characterState: PlayerCharacterState,
  nearbyInteraction: NearbyInteraction?,
  isBossDefeated: Boolean = false,
  isNextPortalLocked: Boolean = false,
  onTapTile: (Int, Int) -> Unit,
  modifier: Modifier = Modifier.fillMaxWidth().aspectRatio(1f),
  externalZoom: Float? = null,
  showBuiltInZoomToggle: Boolean = true,
  preserveSquareTiles: Boolean = false,
) {
  val rows = zone.grid.size
  val cols = zone.grid.firstOrNull()?.size ?: 10

  val animPlayerX by animateFloatAsState(
    targetValue = playerX.toFloat(),
    animationSpec = spring(stiffness = 460f, dampingRatio = 0.88f),
    label = "player_x",
  )
  val animPlayerY by animateFloatAsState(
    targetValue = playerY.toFloat(),
    animationSpec = spring(stiffness = 460f, dampingRatio = 0.88f),
    label = "player_y",
  )

  val shimmer = rememberInfiniteTransition(label = "world_idle")
  val pulseAlpha by shimmer.animateFloat(
    initialValue = 0.55f,
    targetValue = 0.95f,
    animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
    label = "pulse_alpha",
  )
  val idleBobPx by shimmer.animateFloat(
    initialValue = 0f,
    targetValue = -2.2f,
    animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
    label = "idle_bob",
  )
  val windSway by shimmer.animateFloat(
    initialValue = -1f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "wind_sway",
  )

  val animCycle by shimmer.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
    label = "world_pixel_cycle",
  )
  val waterFrame = ((animCycle * 4f).toInt()) % 4
  val grassFrame = ((animCycle * 3f).toInt()) % 3
  val portalFrame = ((animCycle * 3f).toInt()) % 3

  var internalZoom by rememberSaveable { mutableFloatStateOf(1.0f) }
  val desiredZoom = externalZoom ?: internalZoom
  val animZoom by animateFloatAsState(
    targetValue = desiredZoom,
    animationSpec = spring(stiffness = 380f, dampingRatio = 0.86f),
    label = "world_camera_zoom",
  )
  val latestFocusX by rememberUpdatedState(animPlayerX)
  val latestFocusY by rememberUpdatedState(animPlayerY)
  val latestZoom by rememberUpdatedState(animZoom)
  val latestOnTapTile by rememberUpdatedState(onTapTile)

  val biome = remember(zone.id) { biomeFromWorldZone(zone.id) }

  Card(
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.5.dp, EmeraldMeadow.copy(alpha = 0.55f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    modifier = modifier,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Canvas(
        modifier =
          Modifier.fillMaxSize()
            .testTag("world_map_canvas")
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
        drawClassicPixelOverworld(
          zone = zone,
          characterState = characterState,
          nearbyInteraction = nearbyInteraction,
          isBossDefeated = isBossDefeated,
          isNextPortalLocked = isNextPortalLocked,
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
        )
      }

      if (showBuiltInZoomToggle) {
        val isZoomedIn = internalZoom > 1.05f
        Surface(
          onClick = { internalZoom = if (isZoomedIn) 1.0f else 1.35f },
          shape = RoundedCornerShape(10.dp),
          color = OverworldControlSurface.copy(alpha = 0.72f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
          modifier =
            Modifier.align(Alignment.TopEnd)
              .padding(6.dp)
              .minimumInteractiveComponentSize()
              .testTag("world_camera_zoom_toggle"),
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
