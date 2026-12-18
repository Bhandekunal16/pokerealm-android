package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.NatureBiome
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.adaptiveAccent

internal fun DrawScope.drawInteriorFloorAndWalls(
  roomGrid: List<String>,
  biome: NatureBiome,
  tw: Float,
  th: Float,
  pulse: Float,
) {
  val wallTopColor =
    when (biome) {
      NatureBiome.COASTAL_PALM -> Color(0xFFE0F2FE)
      NatureBiome.MYSTIC_RUINS, NatureBiome.CAVE_GLOW -> Color(0xFF334155)
      NatureBiome.ALPINE_MOUNTAIN -> Color(0xFFFEF3C7)
      NatureBiome.EMBER_VOLCANIC -> Color(0xFF44403C)
      NatureBiome.LUSH_FOREST -> Color(0xFFFEF3C7)
    }

  for (y in roomGrid.indices) {
    for (x in roomGrid[y].indices) {
      val left = x * tw
      val top = y * th
      val ch = roomGrid[y][x]
      if (ch == 'W' && (y == 0 || y == 7 || x == 0 || x == 7)) {
        if (y == 0) {
          drawRect(wallTopColor, Offset(left, top), Size(tw + 0.5f, th * 0.72f))
          drawRect(Color(0xFF92400E), Offset(left, top + th * 0.72f), Size(tw + 0.5f, th * 0.28f))
          drawLine(Color(0xFF451A03), Offset(left, top + th * 0.72f), Offset(left + tw, top + th * 0.72f), 2f)
        } else {
          drawRect(Color(0xFF3F2312), Offset(left, top), Size(tw + 0.5f, th + 0.5f))
          drawRect(Color(0xFF5C341C), Offset(left + 2f, top + 2f), Size(tw - 4f, th - 4f))
        }
      } else {
        val plankLight = if ((x + y) % 2 == 0) Color(0xFFD6A876) else Color(0xFFC99763)
        drawRect(plankLight, Offset(left, top), Size(tw + 0.5f, th + 0.5f))
        drawLine(Color(0xFF9C6B3B).copy(alpha = 0.45f), Offset(left, top + th * 0.5f), Offset(left + tw, top + th * 0.5f), 1.3f)
        drawLine(Color(0xFF9C6B3B).copy(alpha = 0.35f), Offset(left + tw * 0.5f, top), Offset(left + tw * 0.5f, top + th), 1f)
      }
    }
  }

  listOf(2, 5).forEach { wx ->
    val wLeft = wx * tw + tw * 0.16f
    val wTop = th * 0.14f
    val wW = tw * 0.68f
    val wH = th * 0.48f
    drawRoundRect(Color(0xFF5C2D0C), Offset(wLeft - 2f, wTop - 2f), Size(wW + 4f, wH + 4f), CornerRadius(3f, 3f))
    drawRect(Color(0xFFBAE6FD), Offset(wLeft, wTop), Size(wW, wH))
    drawLine(Color(0xFF5C2D0C), Offset(wLeft + wW * 0.5f, wTop), Offset(wLeft + wW * 0.5f, wTop + wH), 1.5f)
    val beam =
      Path().apply {
        moveTo(wLeft, th)
        lineTo(wLeft + wW, th)
        lineTo(wLeft + wW + tw * 0.35f, th * 2.5f)
        lineTo(wLeft + tw * 0.25f, th * 2.5f)
        close()
      }
    drawPath(beam, Color(0xFFFEF08A).copy(alpha = 0.18f))
  }

  val eLeft = 3 * tw
  val eTop = 7 * th
  drawRect(Color(0xFFC99763), Offset(eLeft, eTop), Size(tw, th))
  drawRoundRect(CrimsonOrb, Offset(eLeft + tw * 0.10f, eTop + th * 0.18f), Size(tw * 0.80f, th * 0.64f), CornerRadius(5f, 5f))
  drawRoundRect(
    color = GoldenCompass.copy(alpha = pulse),
    topLeft = Offset(eLeft + tw * 0.10f, eTop + th * 0.18f),
    size = Size(tw * 0.80f, th * 0.64f),
    cornerRadius = CornerRadius(5f, 5f),
    style = Stroke(2.2f),
  )
}

internal fun DrawScope.drawCentralPokeballRug(tw: Float, th: Float) {
  val left = 2.15f * tw
  val top = 3.15f * th
  val w = 3.7f * tw
  val h = 2.7f * th
  drawRoundRect(Color(0xFF991B1B), Offset(left, top), Size(w, h), CornerRadius(12f, 12f))
  drawRoundRect(Color(0xFFDC2626), Offset(left + 4f, top + 4f), Size(w - 8f, h - 8f), CornerRadius(10f, 10f))
  val cx = left + w / 2f
  val cy = top + h / 2f
  drawCircle(Color.White, tw * 0.42f, Offset(cx, cy))
  drawArc(CrimsonOrb, startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = Offset(cx - tw * 0.42f, cy - tw * 0.42f), size = Size(tw * 0.84f, tw * 0.84f))
  drawLine(Color(0xFF1E293B), Offset(cx - tw * 0.42f, cy), Offset(cx + tw * 0.42f, cy), 3.5f)
  drawCircle(Color.White, tw * 0.14f, Offset(cx, cy))
  drawCircle(Color(0xFF1E293B), tw * 0.14f, Offset(cx, cy), style = Stroke(2.4f))
}

internal fun DrawScope.drawInteriorFurniture(
  roomGrid: List<String>,
  biome: NatureBiome,
  tw: Float,
  th: Float,
  highlightedCoord: Pair<Int, Int>?,
  pulse: Float,
) {
  for (y in roomGrid.indices) {
    for (x in roomGrid[y].indices) {
      val left = x * tw
      val top = y * th
      val isHi = highlightedCoord != null && highlightedCoord.first == x && highlightedCoord.second == y
      when (roomGrid[y][x]) {
        'B' -> {
          drawRoundRect(Color(0xFF78350F), Offset(left + tw * 0.12f, top + th * 0.08f), Size(tw * 0.76f, th * 0.86f), CornerRadius(6f, 6f))
          if (y == 2) {
            drawRoundRect(Color(0xFFF8FAFC), Offset(left + tw * 0.22f, top + th * 0.18f), Size(tw * 0.56f, th * 0.36f), CornerRadius(5f, 5f))
            drawRect(CrimsonOrb, Offset(left + tw * 0.16f, top + th * 0.58f), Size(tw * 0.68f, th * 0.38f))
          } else {
            drawRoundRect(CrimsonOrb, Offset(left + tw * 0.16f, top + th * 0.04f), Size(tw * 0.68f, th * 0.80f), CornerRadius(5f, 5f))
          }
        }
        'K' -> {
          drawRoundRect(Color(0xFF5C2D0C), Offset(left + tw * 0.08f, top + th * 0.10f), Size(tw * 0.84f, th * 0.82f), CornerRadius(4f, 4f))
          drawRect(Color(0xFFEF4444), Offset(left + tw * 0.16f, top + th * 0.20f), Size(tw * 0.14f, th * 0.22f))
          drawRect(Color(0xFF3B82F6), Offset(left + tw * 0.34f, top + th * 0.20f), Size(tw * 0.14f, th * 0.22f))
          drawRect(Color(0xFF22C55E), Offset(left + tw * 0.52f, top + th * 0.20f), Size(tw * 0.14f, th * 0.22f))
          drawRect(Color(0xFFFACC15), Offset(left + tw * 0.20f, top + th * 0.56f), Size(tw * 0.48f, th * 0.20f))
        }
        'T' -> {
          drawRoundRect(Color(0xFF334155), Offset(left + tw * 0.12f, top + th * 0.16f), Size(tw * 0.76f, th * 0.64f), CornerRadius(5f, 5f))
          drawRect(
            brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8))),
            topLeft = Offset(left + tw * 0.20f, top + th * 0.24f),
            size = Size(tw * 0.60f, th * 0.38f),
          )
          drawCircle(EmeraldMeadow.copy(alpha = pulse), tw * 0.05f, Offset(left + tw * 0.76f, top + th * 0.70f))
        }
        'D' -> {
          drawRoundRect(Color(0xFF78350F), Offset(left + tw * 0.06f, top + th * 0.16f), Size(tw * 0.88f, th * 0.70f), CornerRadius(6f, 6f))
          drawRoundRect(Color(0xFFB45309), Offset(left + tw * 0.12f, top + th * 0.20f), Size(tw * 0.76f, th * 0.44f), CornerRadius(4f, 4f))
        }
        'P' -> {
          drawRoundRect(Color(0xFFB45309), Offset(left + tw * 0.28f, top + th * 0.56f), Size(tw * 0.44f, th * 0.30f), CornerRadius(4f, 4f))
          drawCircle(Color(0xFF15803D), tw * 0.24f, Offset(left + tw * 0.50f, top + th * 0.40f))
          drawCircle(Color(0xFF4ADE80), tw * 0.16f, Offset(left + tw * 0.44f, top + th * 0.34f))
        }
      }
      if (isHi) {
        drawRoundRect(
          color = GoldenCompass.copy(alpha = pulse),
          topLeft = Offset(left + 2f, top + 2f),
          size = Size(tw - 4f, th - 4f),
          cornerRadius = CornerRadius(6f, 6f),
          style = Stroke(2.8f),
        )
      }
    }
  }
}

@Composable
internal fun HouseDialogueCard(dialogueNote: String) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = dialogueNote,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.padding(12.dp),
    )
  }
}

@Composable
internal fun HouseControlsPanel(
  nearbyLabel: String?,
  nearbyEnabled: Boolean,
  narrow: Boolean,
  onMove: (Int, Int) -> Unit,
  onRelease: () -> Unit,
  onInteract: () -> Unit,
  onRest: () -> Unit,
  onExit: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(if (narrow) 2.dp else 4.dp),
    ) {
      HoldableDPadButton(Icons.Filled.KeyboardArrowUp, "Up", "house_dpad_up", { onMove(0, -1) }, onRelease)
      Row(horizontalArrangement = Arrangement.spacedBy(if (narrow) 2.dp else 4.dp)) {
        HoldableDPadButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Left", "house_dpad_left", { onMove(-1, 0) }, onRelease)
        Box(
          modifier = Modifier.size(if (narrow) 44.dp else 50.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Filled.Home, contentDescription = null, tint = adaptiveAccent(GoldenCompass), modifier = Modifier.size(20.dp))
        }
        HoldableDPadButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Right", "house_dpad_right", { onMove(1, 0) }, onRelease)
      }
      HoldableDPadButton(Icons.Filled.KeyboardArrowDown, "Down", "house_dpad_down", { onMove(0, 1) }, onRelease)
    }

    Column(
      modifier = Modifier.weight(1f).padding(start = if (narrow) 10.dp else 16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Button(
        onClick = onInteract,
        enabled = nearbyEnabled,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("house_interact_button"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
      ) {
        Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = nearbyLabel ?: "Interact",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Button(
        onClick = onRest,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("house_rest_button"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldMeadow, contentColor = Color(0xFF06201D)),
      ) {
        Icon(Icons.Filled.Bed, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Rest & Heal", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
      }

      OutlinedButton(
        onClick = onExit,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("house_exit_button"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        shape = MaterialTheme.shapes.medium,
      ) {
        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Exit House", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}
