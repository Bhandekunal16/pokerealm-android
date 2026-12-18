package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import com.example.domain.model.AdventureEnvironmentType
import kotlin.math.PI
import kotlin.math.cos

enum class NatureBiome {
  LUSH_FOREST,
  COASTAL_PALM,
  ALPINE_MOUNTAIN,
  MYSTIC_RUINS,
  CAVE_GLOW,
  EMBER_VOLCANIC,
}

private val natureScratchPathA: ThreadLocal<Path> = ThreadLocal.withInitial { Path() }
private val natureScratchPathB: ThreadLocal<Path> = ThreadLocal.withInitial { Path() }

internal fun acquireNaturePathA(): Path = (natureScratchPathA.get() ?: Path()).apply { rewind() }
internal fun acquireNaturePathB(): Path = (natureScratchPathB.get() ?: Path()).apply { rewind() }

internal fun tileHash(x: Int, y: Int): Int {
  var h = x * 374761393 + y * 668265263
  h = (h xor (h ushr 13)) * 1274126177
  return (h xor (h ushr 16)) and 0x7FFFFFFF
}

fun biomeFromWorldZone(zoneId: String): NatureBiome =
  when (zoneId) {
    "sapphire_coast" -> NatureBiome.COASTAL_PALM
    "mystic_ruins" -> NatureBiome.MYSTIC_RUINS
    "ember_ridge" -> NatureBiome.EMBER_VOLCANIC
    else -> NatureBiome.LUSH_FOREST
  }

fun biomeFromAdventureEnvironment(env: AdventureEnvironmentType): NatureBiome =
  when (env) {
    AdventureEnvironmentType.BEACH,
    AdventureEnvironmentType.ISLAND -> NatureBiome.COASTAL_PALM
    AdventureEnvironmentType.MOUNTAIN -> NatureBiome.ALPINE_MOUNTAIN
    AdventureEnvironmentType.CAVE,
    AdventureEnvironmentType.UNDERGROUND_TUNNEL -> NatureBiome.CAVE_GLOW
    AdventureEnvironmentType.ANCIENT_RUINS,
    AdventureEnvironmentType.ABANDONED_LAB -> NatureBiome.MYSTIC_RUINS
    AdventureEnvironmentType.LEGENDARY_SHRINE -> NatureBiome.EMBER_VOLCANIC
    AdventureEnvironmentType.FOREST,
    AdventureEnvironmentType.HIDDEN_VILLAGE -> NatureBiome.LUSH_FOREST
  }

/**
 * Draws the natural ground base beneath a tree tile so trees blend organically into the terrain
 * rather than sitting inside a flat dark square.
 */
fun DrawScope.drawTreeGroundBase(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  biome: NatureBiome,
  pathColor: Color,
  grassColor: Color,
) {
  val turfColor =
    when (biome) {
      NatureBiome.COASTAL_PALM -> pathColor
      NatureBiome.CAVE_GLOW -> lerp(pathColor, Color(0xFF1E1B3A), 0.45f)
      NatureBiome.ALPINE_MOUNTAIN -> lerp(pathColor, grassColor, 0.35f)
      NatureBiome.EMBER_VOLCANIC -> lerp(pathColor, Color(0xFF3B1D1B), 0.40f)
      NatureBiome.MYSTIC_RUINS -> lerp(pathColor, grassColor, 0.40f)
      NatureBiome.LUSH_FOREST -> lerp(grassColor, Color(0xFF194B2F), 0.30f)
    }

  drawRect(
    color = turfColor,
    topLeft = Offset(left, top),
    size = Size(tileW + 0.5f, tileH + 0.5f),
  )

  val patchColor = lerp(turfColor, Color(0xFF0F172A), 0.22f)
  drawOval(
    color = patchColor.copy(alpha = 0.42f),
    topLeft = Offset(left + tileW * 0.16f, top + tileH * 0.68f),
    size = Size(tileW * 0.68f, tileH * 0.24f),
  )
}

/**
 * Draws lush, multi-layered, wind-swaying tall grass with tapered curved blades, root shadow,
 * sunlit edge highlights, and deterministic wildflower/dew details.
 */
fun DrawScope.drawRealisticTallGrass(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  tileX: Int,
  tileY: Int,
  biome: NatureBiome,
  baseGrassColor: Color,
  windSway: Float,
) {
  val seed = tileHash(tileX, tileY)
  val phaseOffset = ((seed % 100) / 100f) * 2f * PI.toFloat()
  val localSway = windSway * cos(phaseOffset)

  val (deepBlade, midBlade, tipHighlight, blossomColor) =
    when (biome) {
      NatureBiome.COASTAL_PALM ->
        GrassPalette(Color(0xFF166534), Color(0xFF22C55E), Color(0xFFBEF264), Color(0xFFFDE047))
      NatureBiome.ALPINE_MOUNTAIN ->
        GrassPalette(Color(0xFF115E59), Color(0xFF2DD4BF), Color(0xFFCCFBF1), Color(0xFFE0F2FE))
      NatureBiome.CAVE_GLOW ->
        GrassPalette(Color(0xFF3B2F63), Color(0xFF7C3AED), Color(0xFFC4B5FD), Color(0xFF67E8F9))
      NatureBiome.MYSTIC_RUINS ->
        GrassPalette(Color(0xFF1E4D44), Color(0xFF34D399), Color(0xFFA7F3D0), Color(0xFFF0ABFC))
      NatureBiome.EMBER_VOLCANIC ->
        GrassPalette(Color(0xFF5C2418), Color(0xFFB45309), Color(0xFFFBBF24), Color(0xFFFB7185))
      NatureBiome.LUSH_FOREST ->
        GrassPalette(
          deep = lerp(baseGrassColor, Color(0xFF0A2E1A), 0.55f),
          mid = lerp(baseGrassColor, Color(0xFF22C55E), 0.55f),
          tip = Color(0xFF86EFAC),
          accent = if (seed % 2 == 0) Color(0xFFFEF08A) else Color(0xFFF8FAFC),
        )
    }

  clipRect(left = left, top = top, right = left + tileW + 0.5f, bottom = top + tileH + 0.5f) {
    drawRect(
      brush =
        Brush.verticalGradient(
          colors = listOf(Color.Transparent, deepBlade.copy(alpha = 0.55f)),
          startY = top + tileH * 0.45f,
          endY = top + tileH,
        ),
      topLeft = Offset(left, top + tileH * 0.45f),
      size = Size(tileW, tileH * 0.55f),
    )

    drawOval(
      color = deepBlade.copy(alpha = 0.65f),
      topLeft = Offset(left + tileW * 0.12f, top + tileH * 0.72f),
      size = Size(tileW * 0.76f, tileH * 0.22f),
    )

    BACK_GRASS_BLADES.forEachIndexed { idx, spec ->
      val jitter = (((seed shr (idx * 2)) and 3) - 1.5f) * 0.018f
      drawTaperedGrassBlade(
        left = left,
        top = top,
        tileW = tileW,
        tileH = tileH,
        baseX = spec.baseX + jitter,
        baseY = spec.baseY,
        tipX = spec.tipX + jitter + localSway * 0.035f,
        tipY = spec.tipY,
        ctrlX = spec.ctrlX + jitter + localSway * 0.015f,
        ctrlY = spec.ctrlY,
        halfWidth = tileW * 0.068f,
        color = deepBlade,
      )
    }

    MID_GRASS_BLADES.forEachIndexed { idx, spec ->
      val jitter = (((seed shr (idx + 3)) and 3) - 1.5f) * 0.015f
      drawTaperedGrassBlade(
        left = left,
        top = top,
        tileW = tileW,
        tileH = tileH,
        baseX = spec.baseX + jitter,
        baseY = spec.baseY,
        tipX = spec.tipX + jitter + localSway * 0.045f,
        tipY = spec.tipY,
        ctrlX = spec.ctrlX + jitter + localSway * 0.02f,
        ctrlY = spec.ctrlY,
        halfWidth = tileW * 0.062f,
        color = midBlade,
      )
    }

    FRONT_GRASS_BLADES.forEach { spec ->
      drawTaperedGrassBlade(
        left = left,
        top = top,
        tileW = tileW,
        tileH = tileH,
        baseX = spec.baseX,
        baseY = spec.baseY,
        tipX = spec.tipX + localSway * 0.055f,
        tipY = spec.tipY,
        ctrlX = spec.ctrlX + localSway * 0.022f,
        ctrlY = spec.ctrlY,
        halfWidth = tileW * 0.046f,
        color = tipHighlight.copy(alpha = 0.92f),
      )
    }

    if (seed % 3 == 0) {
      val fx = left + tileW * (0.28f + (seed % 5) * 0.09f)
      val fy = top + tileH * (0.48f + (seed % 3) * 0.07f)
      drawCircle(color = blossomColor.copy(alpha = 0.88f), radius = tileW * 0.042f, center = Offset(fx, fy))
      if (seed % 2 == 0) {
        drawCircle(
          color = blossomColor.copy(alpha = 0.75f),
          radius = tileW * 0.030f,
          center = Offset(fx + tileW * 0.15f, fy + tileH * 0.11f),
        )
      }
    }
  }
}

private fun DrawScope.drawTaperedGrassBlade(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  baseX: Float,
  baseY: Float,
  tipX: Float,
  tipY: Float,
  ctrlX: Float,
  ctrlY: Float,
  halfWidth: Float,
  color: Color,
) {
  val bx = left + tileW * baseX
  val by = top + tileH * baseY
  val tx = left + tileW * tipX
  val ty = top + tileH * tipY
  val cx = left + tileW * ctrlX
  val cy = top + tileH * ctrlY

  val path =
    acquireNaturePathA().apply {
      moveTo(bx - halfWidth, by)
      quadraticTo(cx - halfWidth * 0.35f, cy, tx, ty)
      quadraticTo(cx + halfWidth * 0.45f, cy, bx + halfWidth, by)
      close()
    }
  drawPath(path = path, color = color)
}

private data class BladeSpec(
  val baseX: Float,
  val baseY: Float,
  val tipX: Float,
  val tipY: Float,
  val ctrlX: Float,
  val ctrlY: Float,
)

private val BACK_GRASS_BLADES =
  arrayOf(
    BladeSpec(0.18f, 0.80f, 0.10f, 0.34f, 0.13f, 0.56f),
    BladeSpec(0.36f, 0.82f, 0.31f, 0.22f, 0.33f, 0.50f),
    BladeSpec(0.55f, 0.83f, 0.61f, 0.20f, 0.57f, 0.48f),
    BladeSpec(0.72f, 0.81f, 0.81f, 0.30f, 0.76f, 0.53f),
    BladeSpec(0.84f, 0.80f, 0.92f, 0.42f, 0.87f, 0.60f),
  )

private val MID_GRASS_BLADES =
  arrayOf(
    BladeSpec(0.24f, 0.85f, 0.16f, 0.36f, 0.20f, 0.58f),
    BladeSpec(0.43f, 0.86f, 0.39f, 0.25f, 0.41f, 0.53f),
    BladeSpec(0.58f, 0.86f, 0.64f, 0.27f, 0.61f, 0.54f),
    BladeSpec(0.76f, 0.84f, 0.84f, 0.38f, 0.80f, 0.59f),
  )

private val FRONT_GRASS_BLADES =
  arrayOf(
    BladeSpec(0.32f, 0.88f, 0.27f, 0.43f, 0.29f, 0.64f),
    BladeSpec(0.51f, 0.89f, 0.54f, 0.35f, 0.52f, 0.60f),
    BladeSpec(0.68f, 0.88f, 0.74f, 0.46f, 0.71f, 0.65f),
  )

private data class GrassPalette(
  val deep: Color,
  val mid: Color,
  val tip: Color,
  val accent: Color,
)
