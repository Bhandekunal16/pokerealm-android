package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.domain.model.WeatherState
import com.example.ui.theme.GoldenCompass
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private val InteractionBracketShadowColor = Color(0xFF1E1408).copy(alpha = 0.65f)
private val StormDropColor = Color(0xFF93C5FD).copy(alpha = 0.48f)
private val RainDropColor = Color(0xFF93C5FD).copy(alpha = 0.34f)
private val LightningFlashColor = Color.White.copy(alpha = 0.08f)
private val AshParticleColor = Color(0xFFFB923C).copy(alpha = 0.48f)
private val SnowParticleColor = Color(0xFFF8FAFC).copy(alpha = 0.78f)
private val SunlightGlowBase = Color(0xFFFDE68A)
private val MistOverlayBase = Color(0xFFE2E8F0)

/**
 * Computed camera transform and visible tile culling bounds for a zoomable 2.5D tile overworld.
 */
data class OverworldCamera(
  val tileW: Float,
  val tileH: Float,
  val offsetX: Float,
  val offsetY: Float,
  val minCol: Int,
  val maxCol: Int,
  val minRow: Int,
  val maxRow: Int,
) {
  /** Inverse-projects a canvas tap coordinate back to a clamped `(col, row)` grid tile. */
  fun screenToTile(tapX: Float, tapY: Float, cols: Int, rows: Int): Pair<Int, Int> {
    if (tileW <= 0f || tileH <= 0f || cols <= 0 || rows <= 0) return 0 to 0
    val tx = floor((tapX - offsetX) / tileW).toInt().coerceIn(0, cols - 1)
    val ty = floor((tapY - offsetY) / tileH).toInt().coerceIn(0, rows - 1)
    return tx to ty
  }

  fun tileLeft(col: Int): Float = offsetX + col * tileW
  fun tileTop(row: Int): Float = offsetY + row * tileH
}

/**
 * Smooth follow camera clamped to map edges. At `zoom == 1f`, shows the full map centered.
 * At `zoom > 1f` (e.g. `1.4f`), tracks `(focusX, focusY)` smoothly with 1-tile canopy culling margin.
 */
fun computeOverworldCamera(
  canvasW: Float,
  canvasH: Float,
  cols: Int,
  rows: Int,
  focusX: Float,
  focusY: Float,
  zoom: Float,
  preserveSquareTiles: Boolean = false,
  fillViewport: Boolean = false,
): OverworldCamera {
  val safeCols = cols.coerceAtLeast(1)
  val safeRows = rows.coerceAtLeast(1)
  val clampedZoom = zoom.coerceIn(1f, 2.2f)
  val baseTileW: Float
  val baseTileH: Float
  if (preserveSquareTiles && canvasW > 0f && canvasH > 0f) {
    val fitMin = minOf(canvasW / safeCols.toFloat(), canvasH / safeRows.toFloat())
    val fitFill = maxOf(canvasW / safeCols.toFloat(), canvasH / safeRows.toFloat())
    val squareBase =
      when {
        fillViewport -> fitFill * clampedZoom.coerceAtLeast(1f)
        clampedZoom <= 1.05f -> fitMin
        else -> fitFill * (clampedZoom / 1.35f).coerceAtLeast(1f)
      }
    baseTileW = squareBase
    baseTileH = squareBase
  } else {
    baseTileW = (canvasW / safeCols.toFloat()) * clampedZoom
    baseTileH = (canvasH / safeRows.toFloat()) * clampedZoom
  }
  val tileW = baseTileW
  val tileH = baseTileH
  val worldW = tileW * safeCols
  val worldH = tileH * safeRows

  val offsetX =
    if (worldW <= canvasW) {
      (canvasW - worldW) * 0.5f
    } else {
      val desiredX = canvasW * 0.5f - (focusX + 0.5f) * tileW
      desiredX.coerceIn(canvasW - worldW, 0f)
    }
  val offsetY =
    if (worldH <= canvasH) {
      (canvasH - worldH) * 0.5f
    } else {
      val desiredY = canvasH * 0.5f - (focusY + 0.5f) * tileH
      desiredY.coerceIn(canvasH - worldH, 0f)
    }

  val minCol = (floor(-offsetX / tileW).toInt() - 1).coerceIn(0, safeCols - 1)
  val maxCol = (floor((canvasW - offsetX) / tileW).toInt() + 1).coerceIn(0, safeCols - 1)
  val minRow = (floor(-offsetY / tileH).toInt() - 1).coerceIn(0, safeRows - 1)
  val maxRow = (floor((canvasH - offsetY) / tileH).toInt() + 1).coerceIn(0, safeRows - 1)

  return OverworldCamera(
    tileW = tileW,
    tileH = tileH,
    offsetX = offsetX,
    offsetY = offsetY,
    minCol = minCol,
    maxCol = maxCol,
    minRow = minRow,
    maxRow = maxRow,
  )
}

/** Shared nearest-neighbor crisp pixel blit with +1px optional seam bleed for tiled terrain. */
internal fun DrawScope.drawCrispSprite(
  image: ImageBitmap,
  left: Float,
  top: Float,
  width: Float,
  height: Float,
  seamPad: Int = 0,
) {
  val dstX = left.roundToInt()
  val dstY = top.roundToInt()
  val dstW = (width.roundToInt() + seamPad).coerceAtLeast(1)
  val dstH = (height.roundToInt() + seamPad).coerceAtLeast(1)
  drawImage(
    image = image,
    dstOffset = IntOffset(dstX, dstY),
    dstSize = IntSize(dstW, dstH),
    filterQuality = FilterQuality.None,
  )
}

/** Draws a 2.5D pixel-art tree sprite anchored to the bottom of its tile. */
internal fun DrawScope.drawPixelTree(
  sprite: ImageBitmap,
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  swayPx: Float = 0f,
) {
  val w = tileW * 1.38f
  val h = w * (PixelArtNaturePropsAtlas.TREE_H.toFloat() / PixelArtNaturePropsAtlas.TREE_W.toFloat())
  val dstLeft = left + (tileW - w) * 0.5f + swayPx
  val dstTop = top + tileH * 1.06f - h
  drawCrispSprite(sprite, dstLeft, dstTop, w, h)
}

/** Draws a 2.5D pixel-art RPG building (36x40) slightly taller than its tile for authentic depth. */
internal fun DrawScope.drawPixelBuilding(
  sprite: ImageBitmap,
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
) {
  val w = tileW * 1.24f
  val h = w * (40f / 36f)
  val dstLeft = left + (tileW - w) * 0.5f
  val dstTop = top + tileH * 1.02f - h
  drawCrispSprite(sprite, dstLeft, dstTop, w, h)
}

/** Auto-tiles raised earth/sand shoreline banks and animated foam pixels along non-water neighbors. */
internal fun DrawScope.drawWaterShorelineEdges(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  palette: BiomeTerrainPalette,
  northLand: Boolean,
  southLand: Boolean,
  westLand: Boolean,
  eastLand: Boolean,
  waterFrame: Int,
) {
  val bankDark = Color(palette.bankDark)
  val bankLight = Color(palette.bankLight)
  val foam = Color(palette.waterFoam).copy(alpha = 0.72f)
  val lip = (tileH * 0.14f).coerceAtLeast(2f)
  val foamW = (tileH * 0.08f).coerceAtLeast(1.5f)
  val pulseShift = if (waterFrame % 2 == 0) 0f else foamW * 0.55f

  if (northLand) {
    drawRect(bankLight, Offset(left, top), Size(tileW + 1f, lip * 0.65f))
    drawRect(bankDark, Offset(left, top + lip * 0.65f), Size(tileW + 1f, lip * 0.55f))
    drawRect(foam, Offset(left + tileW * 0.12f, top + lip * 1.2f + pulseShift), Size(tileW * 0.76f, foamW))
  }
  if (southLand) {
    drawRect(bankDark, Offset(left, top + tileH - lip * 0.75f), Size(tileW + 1f, lip * 0.85f))
    drawRect(foam, Offset(left + tileW * 0.15f, top + tileH - lip - pulseShift), Size(tileW * 0.7f, foamW))
  }
  if (westLand) {
    drawRect(bankDark, Offset(left, top), Size(lip * 0.72f, tileH + 1f))
    drawRect(foam, Offset(left + lip * 0.75f + pulseShift, top + tileH * 0.16f), Size(foamW, tileH * 0.68f))
  }
  if (eastLand) {
    drawRect(bankDark, Offset(left + tileW - lip * 0.72f, top), Size(lip * 0.82f, tileH + 1f))
    drawRect(foam, Offset(left + tileW - lip - pulseShift, top + tileH * 0.16f), Size(foamW, tileH * 0.68f))
  }
}

/** Auto-tiles soft organic grass overhang borders along edges where a dirt path meets grass/nature. */
internal fun DrawScope.drawPathTransitions(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  palette: BiomeTerrainPalette,
  northGrass: Boolean,
  southGrass: Boolean,
  westGrass: Boolean,
  eastGrass: Boolean,
) {
  val border = Color(palette.pathBorder).copy(alpha = 0.55f)
  val overhang = Color(palette.grassMid)
  val tip = Color(palette.grassBright)
  val edge = (tileH * 0.11f).coerceAtLeast(1.8f)

  if (northGrass) {
    drawRect(overhang, Offset(left, top), Size(tileW + 1f, edge * 0.6f))
    drawRect(border, Offset(left, top + edge * 0.6f), Size(tileW + 1f, edge * 0.45f))
  }
  if (southGrass) {
    drawRect(border, Offset(left, top + tileH - edge * 0.9f), Size(tileW + 1f, edge * 0.4f))
    drawRect(tip, Offset(left, top + tileH - edge * 0.5f), Size(tileW + 1f, edge * 0.6f))
  }
  if (westGrass) {
    drawRect(overhang, Offset(left, top), Size(edge * 0.6f, tileH + 1f))
    drawRect(border, Offset(left + edge * 0.6f, top), Size(edge * 0.4f, tileH + 1f))
  }
  if (eastGrass) {
    drawRect(overhang, Offset(left + tileW - edge * 0.6f, top), Size(edge * 0.7f, tileH + 1f))
    drawRect(border, Offset(left + tileW - edge, top), Size(edge * 0.4f, tileH + 1f))
  }
}

/** Crisp 16-bit pixel corner-bracket indicator for the active nearby interactable tile. */
internal fun DrawScope.drawPixelInteractionBrackets(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  pulseAlpha: Float,
) {
  val color = GoldenCompass.copy(alpha = (0.55f + pulseAlpha * 0.45f).coerceIn(0f, 1f))
  val shadow = InteractionBracketShadowColor
  val arm = (tileW * 0.24f).coerceAtLeast(4f)
  val thick = (tileW * 0.085f).coerceAtLeast(2.2f)
  val pad = 1.5f

  drawRect(shadow, Offset(left + pad + 1f, top + pad + 1f), Size(arm, thick))
  drawRect(color, Offset(left + pad, top + pad), Size(arm, thick))
  drawRect(color, Offset(left + pad, top + pad), Size(thick, arm))
  drawRect(color, Offset(left + tileW - pad - arm, top + pad), Size(arm, thick))
  drawRect(color, Offset(left + tileW - pad - thick, top + pad), Size(thick, arm))
  drawRect(color, Offset(left + pad, top + tileH - pad - thick), Size(arm, thick))
  drawRect(color, Offset(left + pad, top + tileH - pad - arm), Size(thick, arm))
  drawRect(color, Offset(left + tileW - pad - arm, top + tileH - pad - thick), Size(arm, thick))
  drawRect(color, Offset(left + tileW - pad - thick, top + tileH - pad - arm), Size(thick, arm))
}

/** Draws subtle pixel smoke puffs rising from a house chimney. */
internal fun DrawScope.drawChimneySmoke(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  phase: Float,
) {
  val baseX = left + tileW * 0.72f
  val baseY = top - tileH * 0.24f
  for (i in 0 until 3) {
    val t = (phase + i * 0.33f) % 1f
    val px = baseX + sin((t * 6.28f + i).toDouble()).toFloat() * tileW * 0.08f + t * tileW * 0.14f
    val py = baseY - t * tileH * 0.38f
    val r = (tileW * (0.055f + t * 0.05f)).coerceAtLeast(1.8f)
    drawRect(
      color = Color.White.copy(alpha = (1f - t) * 0.42f),
      topLeft = Offset(px - r, py - r),
      size = Size(r * 2f, r * 2f),
    )
  }
}

/** Draws deterministic decorative ground flora/mushrooms/stumps on walkable edges without cluttering paths. */
internal fun DrawScope.drawNaturalGroundDetail(
  x: Int,
  y: Int,
  seed: Int,
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  nearTree: Boolean,
) {
  val h = pixelHash(x, y, seed)
  val mod = h % 29
  val detail: ImageBitmap? =
    when {
      nearTree && mod == 0 -> PixelArtTerrainAtlas.redMushrooms
      nearTree && mod == 1 -> PixelArtTerrainAtlas.brownMushrooms
      nearTree && mod == 2 -> PixelArtTerrainAtlas.mossyPebbles
      mod == 4 -> PixelArtTerrainAtlas.wildflowersYellow
      mod == 7 -> PixelArtTerrainAtlas.wildflowersWhite
      mod == 11 -> PixelArtTerrainAtlas.wildflowersPink
      else -> null
    }
  if (detail != null) {
    val sz = tileW * 0.56f
    val ox = ((h ushr 4) % 3) * tileW * 0.12f
    val oy = ((h ushr 7) % 3) * tileH * 0.12f
    drawCrispSprite(detail, left + tileW * 0.10f + ox, top + tileH * 0.12f + oy, sz, sz)
  }
}

/**
 * Draws a subtle tall-grass footstep rustle parting burst when the player stands inside tall grass.
 */
internal fun DrawScope.drawGrassRustle(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  palette: BiomeTerrainPalette,
  isMoving: Boolean,
  pulseAlpha: Float,
) {
  val spread = if (isMoving) 0.14f else 0.06f
  val bladeColor = Color(palette.tallGrassTip).copy(alpha = 0.85f)
  val darkColor = Color(palette.tallGrassLight).copy(alpha = 0.78f)
  val bx = left + tileW * 0.5f
  val by = top + tileH * 0.78f
  val p = (tileW * 0.075f).coerceAtLeast(2f)
  val lift = pulseAlpha * tileH * 0.05f
  drawRect(darkColor, Offset(bx - tileW * (0.28f + spread), by - lift), Size(p * 1.4f, p))
  drawRect(bladeColor, Offset(bx - tileW * (0.34f + spread), by - p - lift), Size(p, p))
  drawRect(darkColor, Offset(bx + tileW * (0.20f + spread), by - lift), Size(p * 1.4f, p))
  drawRect(bladeColor, Offset(bx + tileW * (0.28f + spread), by - p - lift), Size(p, p))
}

internal fun DrawScope.drawWeatherParticlesOverlay(
  weather: WeatherState,
  particlePhase: Float,
  pulseAlpha: Float,
) {
  when (weather) {
    WeatherState.RAIN, WeatherState.STORM -> {
      val isStorm = weather == WeatherState.STORM
      val dropColor = if (isStorm) StormDropColor else RainDropColor
      val count = if (isStorm) 24 else 16
      for (i in 0 until count) {
        val baseX = ((i * 73) % 100) / 100f
        val baseY = ((i * 41) % 100) / 100f
        val rx = ((baseX - particlePhase * (if (isStorm) 0.45f else 0.25f) + 1f) % 1f) * size.width
        val ry = ((baseY + particlePhase * (if (isStorm) 1.35f else 1.0f)) % 1f) * size.height
        drawLine(
          dropColor,
          Offset(rx, ry),
          Offset(rx - (if (isStorm) 11f else 7f), ry + (if (isStorm) 22f else 16f)),
          strokeWidth = if (isStorm) 2.4f else 1.8f,
        )
      }
      if (isStorm && particlePhase in 0.78f..0.82f) {
        drawRect(LightningFlashColor, size = size)
      }
    }
    WeatherState.SUNLIGHT -> {
      drawRect(SunlightGlowBase.copy(alpha = 0.06f * pulseAlpha), size = size)
    }
    WeatherState.MIST -> {
      drawRect(MistOverlayBase.copy(alpha = 0.12f * pulseAlpha), size = size)
    }
    WeatherState.ASHFALL -> {
      val ash = AshParticleColor
      for (i in 0..14) {
        val baseX = ((i * 67) % 100) / 100f
        val baseY = ((i * 53) % 100) / 100f
        val ax = ((baseX + particlePhase * 0.18f) % 1f) * size.width
        val ay = ((baseY + particlePhase * 0.65f) % 1f) * size.height
        drawRect(ash, Offset(ax, ay), Size(4f, 4f))
      }
    }
    WeatherState.SNOW -> {
      val snow = SnowParticleColor
      for (i in 0..19) {
        val baseX = ((i * 59) % 100) / 100f
        val baseY = ((i * 37) % 100) / 100f
        val drift = sin((particlePhase * 6.28f + i).toDouble()).toFloat() * 0.025f
        val sx = ((baseX + drift + 1f) % 1f) * size.width
        val sy = ((baseY + particlePhase * 0.55f) % 1f) * size.height
        val sz = if (i % 3 == 0) 5f else 3.5f
        drawRect(snow, Offset(sx, sy), Size(sz, sz))
      }
    }
    WeatherState.CLEAR -> Unit
  }
}
