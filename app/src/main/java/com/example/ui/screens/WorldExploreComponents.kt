package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.RegionProgressState
import com.example.domain.model.TileType
import com.example.domain.model.WorldZone
import com.example.ui.components.ConnectivityBadge
import com.example.ui.components.HpProgressBar
import com.example.ui.components.biomeFromWorldZone
import com.example.ui.components.computeOverworldCamera
import com.example.ui.components.drawClassicPixelOverworld
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.OverworldControlSurface
import com.example.ui.theme.OverworldGlassSurface
import com.example.ui.theme.SapphireSky
import com.example.world.NearbyInteraction
import com.example.world.PlayerCharacterState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun CompactClassicTopBar(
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
          ConnectivityBadge(isOnline = isOnline, isSyncing = isSyncing, onDarkContainer = true)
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
internal fun StoryRegionPill(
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
  icon: ImageVector,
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
  fillViewport: Boolean = false,
  fullBleed: Boolean = false,
) {
  val rows = zone.grid.size
  val cols = zone.grid.firstOrNull()?.size ?: 10

  val animPlayerXState = animateFloatAsState(
    targetValue = playerX.toFloat(),
    animationSpec = spring(stiffness = 460f, dampingRatio = 0.88f),
    label = "player_x",
  )
  val animPlayerYState = animateFloatAsState(
    targetValue = playerY.toFloat(),
    animationSpec = spring(stiffness = 460f, dampingRatio = 0.88f),
    label = "player_y",
  )

  val shimmer = rememberInfiniteTransition(label = "world_idle")
  val pulseAlphaState = shimmer.animateFloat(
    initialValue = 0.55f,
    targetValue = 0.95f,
    animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
    label = "pulse_alpha",
  )
  val idleBobPxState = shimmer.animateFloat(
    initialValue = 0f,
    targetValue = -2.2f,
    animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
    label = "idle_bob",
  )
  val windSwayState = shimmer.animateFloat(
    initialValue = -1f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "wind_sway",
  )

  val animCycleState = shimmer.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
    label = "world_pixel_cycle",
  )

  var internalZoom by rememberSaveable { mutableFloatStateOf(1.0f) }
  val desiredZoom = externalZoom ?: internalZoom
  val animZoomState = animateFloatAsState(
    targetValue = desiredZoom,
    animationSpec = spring(stiffness = 380f, dampingRatio = 0.86f),
    label = "world_camera_zoom",
  )
  val latestOnTapTile by rememberUpdatedState(onTapTile)

  val biome = remember(zone.id) { biomeFromWorldZone(zone.id) }

  Card(
    shape = RoundedCornerShape(if (fullBleed) 0.dp else 16.dp),
    border = if (fullBleed) null else BorderStroke(1.5.dp, EmeraldMeadow.copy(alpha = 0.55f)),
    elevation = CardDefaults.cardElevation(defaultElevation = if (fullBleed) 0.dp else 3.dp),
    modifier = modifier,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Canvas(
        modifier =
          Modifier.fillMaxSize()
            .testTag("world_map_canvas")
            .pointerInput(rows, cols, preserveSquareTiles, fillViewport) {
              detectTapGestures { offset ->
                val cam =
                  computeOverworldCamera(
                    canvasW = size.width.toFloat(),
                    canvasH = size.height.toFloat(),
                    cols = cols,
                    rows = rows,
                    focusX = animPlayerXState.value,
                    focusY = animPlayerYState.value,
                    zoom = animZoomState.value,
                    preserveSquareTiles = preserveSquareTiles,
                    fillViewport = fillViewport,
                  )
                val (tx, ty) = cam.screenToTile(offset.x, offset.y, cols, rows)
                latestOnTapTile(tx, ty)
              }
            }
      ) {
        val animPlayerX = animPlayerXState.value
        val animPlayerY = animPlayerYState.value
        val animCycle = animCycleState.value
        val waterFrame = ((animCycle * 4f).toInt()) % 4
        val grassFrame = ((animCycle * 3f).toInt()) % 3
        val portalFrame = ((animCycle * 3f).toInt()) % 3

        val cam =
          computeOverworldCamera(
            canvasW = size.width,
            canvasH = size.height,
            cols = cols,
            rows = rows,
            focusX = animPlayerX,
            focusY = animPlayerY,
            zoom = animZoomState.value,
            preserveSquareTiles = preserveSquareTiles,
            fillViewport = fillViewport,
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
          windSway = windSwayState.value,
          pulseAlpha = pulseAlphaState.value,
          idleBobPx = idleBobPxState.value,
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
