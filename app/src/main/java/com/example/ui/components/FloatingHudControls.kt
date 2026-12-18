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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.SapphireSky
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt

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
        drawCircle(
          color = Color.White.copy(alpha = 0.10f),
          radius = radius * 0.58f,
          center = c,
          style = Stroke(width = 1.dp.toPx()),
        )
      }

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
  primaryButtonSize: Dp = 72.dp,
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

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.scale(primaryScale)
            .size(primaryButtonSize)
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
              indication = ripple(bounded = true),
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
            modifier = Modifier.size((primaryButtonSize * 0.42f).coerceAtLeast(24.dp)),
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
