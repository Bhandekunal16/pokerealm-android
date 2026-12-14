package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureTileType
import com.example.domain.model.ExplorationProgress
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky
import com.example.world.InteractionKind
import com.example.world.NearbyInteraction
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Dark translucent navy palette matching the PokéRealm mobile RPG HUD aesthetic. */
object FloatingHudColors {
  val NavyGlass = Color(0xFF0E162B).copy(alpha = 0.72f)
  val NavyGlassPressed = Color(0xFF1A284A).copy(alpha = 0.88f)
  val NavyBorder = Color(0xFFE2E8F0).copy(alpha = 0.24f)
  val SecondaryBlueGlass = Color(0xFF1D3B78).copy(alpha = 0.80f)
  val SecondaryBlueBorder = Color(0xFF60A5FA).copy(alpha = 0.48f)
  val PrimaryRed = Color(0xFFE11D48)
  val PrimaryRedBright = Color(0xFFFB7185)
  val PrimaryRedDisabled = Color(0xFF1E293B).copy(alpha = 0.62f)
  val LabelShadowBg = Color(0xFF060B17).copy(alpha = 0.70f)
}

/**
 * Pure directional deadzone quantizer for the 4-way virtual joystick.
 * Returns `(dx, dy)` in `{-1, 0, 1}` with at most one non-zero axis, or `0 to 0` inside deadzone.
 */
fun quantizeJoystickDirection(
  deltaX: Float,
  deltaY: Float,
  deadzonePx: Float,
): Pair<Int, Int> {
  val dist = hypot(deltaX.toDouble(), deltaY.toDouble()).toFloat()
  if (dist < deadzonePx) return 0 to 0
  return if (abs(deltaX) >= abs(deltaY)) {
    (if (deltaX > 0f) 1 else -1) to 0
  } else {
    0 to (if (deltaY > 0f) 1 else -1)
  }
}

/** Resolved descriptor for the floating primary contextual action button. */
data class PrimaryHudActionSpec(
  val label: String,
  val contentDescription: String,
  val icon: ImageVector,
  val enabled: Boolean,
  val triggersSearchWild: Boolean = false,
)

/**
 * Resolves the single dynamic primary contextual action based on player proximity.
 * Never shows irrelevant interactions simultaneously.
 */
fun resolvePrimaryHudAction(
  nearbyInteraction: NearbyInteraction?,
  isStandingInGrass: Boolean,
  isBusy: Boolean = false,
): PrimaryHudActionSpec {
  if (isBusy) {
    return PrimaryHudActionSpec(
      label = "Opening...",
      contentDescription = "Opening treasure chest",
      icon = Icons.Filled.Inventory2,
      enabled = false,
    )
  }
  if (nearbyInteraction != null) {
    val available = nearbyInteraction.isAvailable
    return when (nearbyInteraction.kind) {
      InteractionKind.SHRINE ->
        PrimaryHudActionSpec("Heal Party", "Heal party at Pokémon Center", Icons.Filled.Favorite, available)
      InteractionKind.MART ->
        PrimaryHudActionSpec("Open Shop", "Open Poké Mart shop", Icons.Filled.Storefront, available)
      InteractionKind.NPC ->
        PrimaryHudActionSpec("Talk", "Talk to nearby trainer", Icons.Filled.ChatBubble, available)
      InteractionKind.CHEST ->
        PrimaryHudActionSpec("Open", "Open treasure chest", Icons.Filled.Inventory2, available)
      InteractionKind.ADVENTURE_PORTAL,
      InteractionKind.PORTAL_NEXT,
      InteractionKind.PORTAL_PREV ->
        PrimaryHudActionSpec("Enter", "Enter portal", Icons.Filled.AutoAwesome, available)
      InteractionKind.HOUSE ->
        PrimaryHudActionSpec("Enter", "Enter building", Icons.Filled.Home, available)
      InteractionKind.RIVAL ->
        PrimaryHudActionSpec("Battle", "Challenge rival or boss", Icons.Filled.Bolt, available)
      InteractionKind.LEGENDARY_ALTAR ->
        PrimaryHudActionSpec("Challenge", "Interact with legendary altar", Icons.Filled.AutoAwesome, available)
      InteractionKind.SIGN ->
        PrimaryHudActionSpec("Read", "Read signpost", Icons.Filled.Info, available)
      InteractionKind.PUZZLE_SWITCH ->
        PrimaryHudActionSpec("Activate", "Activate switch", Icons.Filled.Bolt, available)
      InteractionKind.LOCKED_DOOR ->
        PrimaryHudActionSpec("Unlock", "Unlock door", Icons.Filled.Key, available)
      InteractionKind.MOVABLE_BOULDER ->
        PrimaryHudActionSpec("Push", "Push boulder", Icons.Filled.PanTool, available)
      InteractionKind.SECRET_PASSAGE ->
        PrimaryHudActionSpec("Inspect", "Inspect secret wall", Icons.Filled.Search, available)
      InteractionKind.CHECKPOINT ->
        PrimaryHudActionSpec("Checkpoint", "Activate checkpoint", Icons.Filled.Flag, available)
      InteractionKind.TALL_GRASS ->
        PrimaryHudActionSpec("Search", "Search wild tall grass", Icons.Filled.Grass, true, triggersSearchWild = true)
    }
  }
  if (isStandingInGrass) {
    return PrimaryHudActionSpec(
      label = "Search",
      contentDescription = "Search wild tall grass",
      icon = Icons.Filled.Grass,
      enabled = true,
      triggersSearchWild = true,
    )
  }
  return PrimaryHudActionSpec(
    label = "Interact",
    contentDescription = "No nearby interaction",
    icon = Icons.Filled.TouchApp,
    enabled = false,
  )
}

/**
 * Translucent PUBG-style floating circular virtual joystick with smooth continuous 4-way
 * movement while pressed and spring return-to-center on release.
 */
@Composable
fun VirtualJoystickPad(
  onStep: (dx: Int, dy: Int) -> Unit,
  onRelease: () -> Unit,
  modifier: Modifier = Modifier,
  outerSize: Dp = 122.dp,
  stepIntervalMs: Long = 160L,
) {
  val density = LocalDensity.current
  val maxTravelPx = with(density) { (outerSize * 0.29f).toPx() }
  val deadzonePx = with(density) { (outerSize * 0.12f).toPx() }

  val latestOnStep by rememberUpdatedState(onStep)
  val latestOnRelease by rememberUpdatedState(onRelease)
  val scope = rememberCoroutineScope()

  var rawKnobOffset by remember { mutableStateOf(Offset.Zero) }
  var activeDir by remember { mutableStateOf(0 to 0) }
  var isPressed by remember { mutableStateOf(false) }
  var repeatJob by remember { mutableStateOf<Job?>(null) }

  DisposableEffect(Unit) {
    onDispose {
      repeatJob?.cancel()
    }
  }

  val animatedKnob by animateOffsetAsState(
    targetValue = rawKnobOffset,
    animationSpec = spring(stiffness = if (isPressed) 900f else 420f, dampingRatio = 0.78f),
    label = "joystick_knob_offset",
  )

  fun updateDirection(newDir: Pair<Int, Int>) {
    if (newDir == activeDir) return
    activeDir = newDir
    repeatJob?.cancel()
    if (newDir.first != 0 || newDir.second != 0) {
      latestOnStep(newDir.first, newDir.second)
      repeatJob =
        scope.launch {
          delay(stepIntervalMs)
          while (isActive) {
            latestOnStep(newDir.first, newDir.second)
            delay(stepIntervalMs)
          }
        }
    } else {
      latestOnRelease()
    }
  }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier,
  ) {
    Surface(
      shape = RoundedCornerShape(50),
      color = FloatingHudColors.LabelShadowBg,
    ) {
      Text(
        text = "Move",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        fontWeight = FontWeight.SemiBold,
        color = Color.White.copy(alpha = 0.85f),
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.size(outerSize)
          .clip(CircleShape)
          .testTag("adv_virtual_joystick")
          .semantics { contentDescription = "Virtual movement joystick. Drag in 4 directions to walk." }
          .pointerInput(maxTravelPx, deadzonePx) {
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false)
              down.consume()
              isPressed = true
              val center = Offset(size.width * 0.5f, size.height * 0.5f)

              fun processPointer(pos: Offset) {
                val delta = pos - center
                val dist = hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
                rawKnobOffset =
                  if (dist > maxTravelPx && dist > 0f) {
                    Offset(delta.x / dist * maxTravelPx, delta.y / dist * maxTravelPx)
                  } else {
                    delta
                  }
                updateDirection(quantizeJoystickDirection(delta.x, delta.y, deadzonePx))
              }

              processPointer(down.position)

              while (true) {
                val event = awaitPointerEvent()
                val active = event.changes.firstOrNull { it.id == down.id }
                if (active == null || !active.pressed) {
                  break
                }
                active.consume()
                processPointer(active.position)
              }

              isPressed = false
              rawKnobOffset = Offset.Zero
              repeatJob?.cancel()
              activeDir = 0 to 0
              latestOnRelease()
            }
          },
    ) {
      // Translucent outer movement pad & directional glow arcs
      Canvas(modifier = Modifier.fillMaxSize()) {
        val radius = size.minDimension * 0.48f
        val c = Offset(size.width * 0.5f, size.height * 0.5f)
        drawCircle(
          color = if (isPressed) FloatingHudColors.NavyGlassPressed else FloatingHudColors.NavyGlass,
          radius = radius,
          center = c,
        )
        drawCircle(
          color = if (isPressed) SapphireSky.copy(alpha = 0.55f) else FloatingHudColors.NavyBorder,
          radius = radius,
          center = c,
          style = Stroke(width = 2.dp.toPx()),
        )
        // Inner guide ring
        drawCircle(
          color = Color.White.copy(alpha = 0.10f),
          radius = radius * 0.58f,
          center = c,
          style = Stroke(width = 1.dp.toPx()),
        )
      }

      // 4-way directional chevrons (highlight active axis)
      Icon(
        imageVector = Icons.Filled.KeyboardArrowUp,
        contentDescription = null,
        tint = if (activeDir == (0 to -1)) SapphireSky else Color.White.copy(alpha = 0.42f),
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 7.dp).size(18.dp),
      )
      Icon(
        imageVector = Icons.Filled.KeyboardArrowDown,
        contentDescription = null,
        tint = if (activeDir == (0 to 1)) SapphireSky else Color.White.copy(alpha = 0.42f),
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp).size(18.dp),
      )
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
        contentDescription = null,
        tint = if (activeDir == (-1 to 0)) SapphireSky else Color.White.copy(alpha = 0.42f),
        modifier = Modifier.align(Alignment.CenterStart).padding(start = 7.dp).size(18.dp),
      )
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = if (activeDir == (1 to 0)) SapphireSky else Color.White.copy(alpha = 0.42f),
        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 7.dp).size(18.dp),
      )

      // Floating thumbstick puck
      val puckSize = outerSize * 0.40f
      Surface(
        shape = CircleShape,
        color = if (isPressed) Color(0xFF2B4C8C).copy(alpha = 0.92f) else Color(0xFF1E2B4D).copy(alpha = 0.88f),
        border =
          BorderStroke(
            width = 1.6.dp,
            color = if (isPressed) Color(0xFF93C5FD) else Color.White.copy(alpha = 0.48f),
          ),
        shadowElevation = if (isPressed) 6.dp else 2.dp,
        modifier =
          Modifier.offset { IntOffset(animatedKnob.x.roundToInt(), animatedKnob.y.roundToInt()) }
            .size(puckSize),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.OpenWith,
            contentDescription = null,
            tint = Color.White.copy(alpha = if (isPressed) 1f else 0.85f),
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

/**
 * Floating bottom-right PUBG-style contextual action cluster:
 * - Large circular crimson primary action button (adapts dynamically to nearby world object)
 * - Compact circular semi-transparent blue secondary action buttons (Bag + contextual Search when applicable)
 */
@Composable
fun ContextualActionCluster(
  primarySpec: PrimaryHudActionSpec,
  showSecondarySearch: Boolean,
  onPrimaryClick: () -> Unit,
  onSearchClick: () -> Unit,
  onOpenBag: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val primaryInteractionSource = remember { MutableInteractionSource() }
  val isPrimaryPressed by primaryInteractionSource.collectIsPressedAsState()
  val primaryScale by animateFloatAsState(
    targetValue = if (isPrimaryPressed && primarySpec.enabled) 0.91f else 1f,
    animationSpec = spring(stiffness = 700f, dampingRatio = 0.7f),
    label = "primary_action_scale",
  )

  Column(
    horizontalAlignment = Alignment.End,
    verticalArrangement = Arrangement.spacedBy(8.dp),
    modifier = modifier,
  ) {
    // Secondary circular action row fanned above primary button
    Row(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AnimatedVisibility(
        visible = showSecondarySearch,
        enter = fadeIn() + scaleIn(initialScale = 0.8f),
        exit = fadeOut() + scaleOut(targetScale = 0.8f),
      ) {
        FloatingSecondaryCircleButton(
          icon = Icons.Filled.Grass,
          contentDescription = "Search wild area",
          tag = "adv_search_area_button",
          tint = Color(0xFF6EE7B7),
          containerColor = Color(0xFF0F3D34).copy(alpha = 0.82f),
          borderColor = EmeraldMeadow.copy(alpha = 0.58f),
          onClick = onSearchClick,
        )
      }

      FloatingSecondaryCircleButton(
        icon = Icons.Filled.Backpack,
        contentDescription = "Open bag",
        tag = "adv_bag_button",
        onClick = onOpenBag,
      )
    }

    // Large circular crimson contextual primary action button
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.scale(primaryScale)
            .size(72.dp)
            .clip(CircleShape)
            .background(
              brush =
                if (primarySpec.enabled) {
                  Brush.radialGradient(
                    colors = listOf(FloatingHudColors.PrimaryRedBright, FloatingHudColors.PrimaryRed),
                  )
                } else {
                  Brush.radialGradient(
                    colors = listOf(FloatingHudColors.PrimaryRedDisabled, FloatingHudColors.PrimaryRedDisabled),
                  )
                },
            )
            .clickable(
              enabled = primarySpec.enabled,
              interactionSource = primaryInteractionSource,
              indication = null,
              onClick = onPrimaryClick,
            )
            .alpha(if (primarySpec.enabled) 1f else 0.62f)
            .testTag("adv_interact_button")
            .semantics { contentDescription = primarySpec.contentDescription },
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawCircle(
            color =
              if (primarySpec.enabled) Color.White.copy(alpha = 0.52f)
              else Color.White.copy(alpha = 0.18f),
            radius = size.minDimension * 0.47f,
            style = Stroke(width = 2.dp.toPx()),
          )
        }
        AnimatedContent(
          targetState = primarySpec.icon,
          transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.82f)) togetherWith fadeOut() },
          label = "primary_action_icon",
        ) { icon ->
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(30.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(4.dp))
      Surface(
        shape = RoundedCornerShape(50),
        color = FloatingHudColors.LabelShadowBg,
      ) {
        Text(
          text = primarySpec.label,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
          fontWeight = FontWeight.Bold,
          color = if (primarySpec.enabled) Color.White else Color.White.copy(alpha = 0.62f),
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
        )
      }
    }
  }
}

/** Compact circular translucent navy-blue HUD button with 48.dp touch target compliance. */
@Composable
fun FloatingSecondaryCircleButton(
  icon: ImageVector,
  contentDescription: String,
  tag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  size: Dp = 48.dp,
  iconSize: Dp = 21.dp,
  tint: Color = Color.White,
  containerColor: Color = FloatingHudColors.SecondaryBlueGlass,
  borderColor: Color = FloatingHudColors.SecondaryBlueBorder,
  showAlertDot: Boolean = false,
) {
  Box(modifier = modifier.minimumInteractiveComponentSize()) {
    Surface(
      onClick = onClick,
      shape = CircleShape,
      color = containerColor,
      border = BorderStroke(1.2.dp, borderColor),
      shadowElevation = 3.dp,
      modifier = Modifier.size(size).testTag(tag),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = tint,
          modifier = Modifier.size(iconSize),
        )
      }
    }
    if (showAlertDot) {
      Box(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(2.dp)
            .size(10.dp)
            .clip(CircleShape)
            .background(GoldenCompass),
      )
    }
  }
}

/**
 * Compact translucent toggleable minimap widget rendered over the overworld corner,
 * with live player marker, POIs, and a quick tap to open the full World Atlas.
 */
@Composable
fun FloatingMiniMapCard(
  location: AdventureLocation,
  progress: ExplorationProgress,
  onOpenWorldMap: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val rows = location.grid.size
  val cols = location.grid.firstOrNull()?.size ?: 1
  Surface(
    onClick = onOpenWorldMap,
    shape = RoundedCornerShape(12.dp),
    color = Color(0xFF0A1124).copy(alpha = 0.84f),
    border = BorderStroke(1.2.dp, GoldenCompass.copy(alpha = 0.55f)),
    shadowElevation = 4.dp,
    modifier = modifier.testTag("adv_minimap_overlay"),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(6.dp),
    ) {
      Canvas(modifier = Modifier.size(88.dp)) {
        val tw = size.width / cols.toFloat()
        val th = size.height / rows.toFloat()
        for (y in 0 until rows) {
          for (x in 0 until cols) {
            val c =
              when (location.grid[y][x]) {
                AdventureTileType.TREE -> Color(0xFF14532D)
                AdventureTileType.GRASS -> Color(0xFF22C55E).copy(alpha = 0.72f)
                AdventureTileType.WATER -> Color(0xFF0284C7)
                AdventureTileType.SAND -> Color(0xFFEBD49A)
                AdventureTileType.ROCK_WALL, AdventureTileType.SECRET_WALL -> Color(0xFF475569)
                AdventureTileType.LAVA_ROCK -> Color(0xFFEA580C)
                AdventureTileType.HOUSE, AdventureTileType.MART, AdventureTileType.SHRINE -> Color(0xFFF43F5E)
                AdventureTileType.CHEST -> GoldenCompass
                AdventureTileType.NPC -> EmeraldMeadow
                AdventureTileType.BOSS, AdventureTileType.LEGENDARY_ALTAR -> CrimsonOrb
                AdventureTileType.EXIT_PORTAL, AdventureTileType.DUNGEON_ENTRANCE -> Color(0xFFC084FC)
                else -> Color(0xFF64748B).copy(alpha = 0.55f)
              }
            drawRect(c, Offset(x * tw, y * th), Size(tw + 0.5f, th + 0.5f))
          }
        }
        // Highlighted player marker
        val px = (progress.playerX + 0.5f) * tw
        val py = (progress.playerY + 0.5f) * th
        drawCircle(Color.Black, radius = (tw * 0.65f).coerceAtLeast(3.5f), center = Offset(px, py))
        drawCircle(Color.White, radius = (tw * 0.45f).coerceAtLeast(2.4f), center = Offset(px, py))
      }
      Spacer(modifier = Modifier.height(3.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(Icons.Filled.Map, contentDescription = null, tint = GoldenCompass, modifier = Modifier.size(11.dp))
        Text(
          text = "Atlas",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
          fontWeight = FontWeight.Bold,
          color = GoldenCompass,
        )
      }
    }
  }
}

/**
 * Convenience helper for the circular compass/minimap toggle button on the map's left edge.
 */
@Composable
fun FloatingCompassToggleButton(
  expanded: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  FloatingSecondaryCircleButton(
    icon = Icons.Filled.Explore,
    contentDescription = if (expanded) "Hide minimap" else "Show minimap",
    tag = "adv_minimap_toggle",
    tint = GoldenCompass,
    containerColor = if (expanded) Color(0xFF1E293B).copy(alpha = 0.90f) else FloatingHudColors.NavyGlass,
    borderColor = if (expanded) GoldenCompass.copy(alpha = 0.72f) else FloatingHudColors.NavyBorder,
    size = 48.dp,
    iconSize = 23.dp,
    onClick = onClick,
    modifier = modifier,
  )
}

/** Quick quest-log circular overlay icon helper using AutoMirrored icon. */
@Composable
fun FloatingQuestCircleButton(
  hasClaimableQuest: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  FloatingSecondaryCircleButton(
    icon = Icons.AutoMirrored.Filled.Assignment,
    contentDescription = if (hasClaimableQuest) "Open quests, reward available" else "Open quest log",
    tag = "adventure_quests_button",
    tint = if (hasClaimableQuest) GoldenCompass else Color.White,
    containerColor = FloatingHudColors.NavyGlass,
    borderColor = if (hasClaimableQuest) GoldenCompass.copy(alpha = 0.7f) else FloatingHudColors.NavyBorder,
    size = 48.dp,
    iconSize = 20.dp,
    showAlertDot = hasClaimableQuest,
    onClick = onClick,
    modifier = modifier,
  )
}
