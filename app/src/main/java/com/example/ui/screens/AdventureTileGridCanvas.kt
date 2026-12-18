package com.example.ui.screens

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureTileType
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.TimeOfDay
import com.example.domain.model.WeatherState
import com.example.domain.world.NpcAvailability
import com.example.ui.components.biomeFromAdventureEnvironment
import com.example.ui.components.computeOverworldCamera
import com.example.ui.components.drawAdventurePixelOverworld
import com.example.ui.theme.OverworldControlSurface
import com.example.ui.viewmodel.AdventureViewModel
import com.example.world.AdventureWorldEngine
import com.example.world.NearbyInteraction
import com.example.world.PlayerCharacterState
import kotlin.math.abs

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
  fillViewport: Boolean = false,
  fullBleed: Boolean = false,
) {
  val rows = location.grid.size
  val cols = location.grid.firstOrNull()?.size ?: 10

  val animPlayerXState = animateFloatAsState(
    targetValue = progress.playerX.toFloat(),
    animationSpec = spring(stiffness = 460f, dampingRatio = 0.88f),
    label = "adv_player_x",
  )
  val animPlayerYState = animateFloatAsState(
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
  val pulseAlphaState = shimmer.animateFloat(
    initialValue = 0.5f,
    targetValue = 0.98f,
    animationSpec = infiniteRepeatable(tween(1050), RepeatMode.Reverse),
    label = "adv_pulse",
  )
  val idleBobPxState = shimmer.animateFloat(
    initialValue = 0f,
    targetValue = -2.2f,
    animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
    label = "adv_bob",
  )
  val windSwayState = shimmer.animateFloat(
    initialValue = -1f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "adv_wind_sway",
  )
  val animCycleState = shimmer.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
    label = "adv_pixel_cycle",
  )

  var internalZoom by rememberSaveable { mutableFloatStateOf(1.0f) }
  val desiredZoom = externalZoom ?: internalZoom
  val animZoomState = animateFloatAsState(
    targetValue = desiredZoom,
    animationSpec = spring(stiffness = 380f, dampingRatio = 0.86f),
    label = "adv_camera_zoom",
  )
  val latestOnTapTile by rememberUpdatedState(onTapTile)

  val biome = remember(location.environment) { biomeFromAdventureEnvironment(location.environment) }
  val borderColor = remember(location.environment) {
    environmentAccentColor(location.environment).copy(alpha = 0.58f)
  }

  Card(
    shape = RoundedCornerShape(if (fullBleed) 0.dp else 16.dp),
    border = if (fullBleed) null else BorderStroke(1.5.dp, borderColor),
    elevation = CardDefaults.cardElevation(defaultElevation = if (fullBleed) 0.dp else 3.dp),
    modifier = modifier,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Canvas(
        modifier =
          Modifier.fillMaxSize()
            .testTag("adventure_map_canvas")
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
        val animZoom = animZoomState.value
        val animCycle = animCycleState.value
        val waterFrame = ((animCycle * 4f).toInt()) % 4
        val grassFrame = ((animCycle * 3f).toInt()) % 3
        val portalFrame = ((animCycle * 3f).toInt()) % 3
        val particlePhase = if (progress.currentWeather != WeatherState.CLEAR) animCycle else 0f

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
            fillViewport = fillViewport,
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
          windSway = windSwayState.value,
          pulseAlpha = pulseAlphaState.value,
          idleBobPx = idleBobPxState.value,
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
    val treasure = location.findTreasureAt(x, y)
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
