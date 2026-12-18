package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp

private val BuildingScratchPath: ThreadLocal<Path> = ThreadLocal.withInitial { Path() }

internal fun acquireScratchPath(): Path =
  (BuildingScratchPath.get() ?: Path()).apply { rewind() }

private data class PaverSpec(
  val xRatio: Float,
  val yRatio: Float,
  val widthRatio: Float,
  val heightRatio: Float,
)

private val ApproachPaverSpecs =
  arrayOf(
    PaverSpec(0.24f, 0.14f, 0.24f, 0.18f),
    PaverSpec(0.54f, 0.16f, 0.22f, 0.17f),
    PaverSpec(0.22f, 0.40f, 0.27f, 0.19f),
    PaverSpec(0.53f, 0.42f, 0.25f, 0.18f),
    PaverSpec(0.26f, 0.68f, 0.22f, 0.17f),
    PaverSpec(0.54f, 0.67f, 0.24f, 0.18f),
  )

/**
 * Draws charming cobblestone garden pavers and edge grass tufts on walkable path tiles that
 * lead directly up to a House, Poké Mart, or Healing Sanctuary entrance.
 */
fun DrawScope.drawBuildingApproachPath(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  pathColor: Color,
  hasBuildingNorth: Boolean,
  hasBuildingSouth: Boolean,
  hasBuildingEast: Boolean,
  hasBuildingWest: Boolean,
) {
  if (!hasBuildingNorth && !hasBuildingSouth && !hasBuildingEast && !hasBuildingWest) return

  val stoneBase = lerp(pathColor, Color(0xFFCBD5E1), 0.36f)
  val stoneHighlight = lerp(stoneBase, Color(0xFFF8FAFC), 0.25f)
  val mortar = lerp(pathColor, Color(0xFF1E293B), 0.35f)

  for (spec in ApproachPaverSpecs) {
    val px = spec.xRatio
    val py = spec.yRatio
    val pw = tileW * spec.widthRatio
    val ph = tileH * spec.heightRatio
    val pSize = Size(pw, ph)
    drawRoundRect(
      color = mortar.copy(alpha = 0.42f),
      topLeft = Offset(left + tileW * px + 1.5f, top + tileH * py + 2f),
      size = pSize,
      cornerRadius = CornerRadius(4f, 4f),
    )
    drawRoundRect(
      color = stoneBase.copy(alpha = 0.86f),
      topLeft = Offset(left + tileW * px, top + tileH * py),
      size = pSize,
      cornerRadius = CornerRadius(4f, 4f),
    )
    drawLine(
      color = stoneHighlight.copy(alpha = 0.48f),
      start = Offset(left + tileW * px + 2f, top + tileH * py + 1.5f),
      end = Offset(left + tileW * px + pSize.width - 2f, top + tileH * py + 1.5f),
      strokeWidth = 1.5f,
    )
  }

  val edgeTuft = Color(0xFF22C55E).copy(alpha = 0.42f)
  drawCircle(edgeTuft, radius = tileW * 0.045f, center = Offset(left + tileW * 0.14f, top + tileH * 0.30f))
  drawCircle(edgeTuft, radius = tileW * 0.040f, center = Offset(left + tileW * 0.86f, top + tileH * 0.56f))
}

/**
 * Pass-1 ground lawn, garden shrubs, and cast ground shadow under a House, Mart, or Shrine
 * so buildings sit naturally on the ground with zero floating or clipping.
 */
fun DrawScope.drawBuildingYardGround(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  biome: NatureBiome,
  pathColor: Color,
  grassColor: Color,
) {
  val lawnBase =
    when (biome) {
      NatureBiome.COASTAL_PALM -> lerp(pathColor, Color(0xFFE7D3A3), 0.45f)
      NatureBiome.CAVE_GLOW -> lerp(pathColor, Color(0xFF272244), 0.35f)
      NatureBiome.EMBER_VOLCANIC -> lerp(pathColor, Color(0xFF3A2220), 0.35f)
      else -> lerp(grassColor, pathColor, 0.42f)
    }

  drawRect(
    color = lawnBase,
    topLeft = Offset(left, top),
    size = Size(tileW + 0.5f, tileH + 0.5f),
  )

  drawRoundRect(
    color = Color.Black.copy(alpha = 0.30f),
    topLeft = Offset(left + tileW * 0.10f, top + tileH * 0.30f),
    size = Size(tileW * 0.84f, tileH * 0.62f),
    cornerRadius = CornerRadius(8f, 8f),
  )

  drawRoundRect(
    color = lerp(pathColor, Color(0xFFCBD5E1), 0.42f),
    topLeft = Offset(left + tileW * 0.32f, top + tileH * 0.84f),
    size = Size(tileW * 0.32f, tileH * 0.16f),
    cornerRadius = CornerRadius(3f, 3f),
  )
}

internal fun DrawScope.drawYardBush(
  cx: Float,
  cy: Float,
  radius: Float,
  flowerColor: Color,
) {
  drawCircle(Color(0xFF14532D), radius, Offset(cx, cy))
  drawCircle(Color(0xFF22C55E), radius * 0.72f, Offset(cx - radius * 0.20f, cy - radius * 0.20f))
  drawCircle(flowerColor, radius * 0.26f, Offset(cx + radius * 0.18f, cy - radius * 0.14f))
}

internal data class HousePalette(
  val roofHighlight: Color,
  val roofMid: Color,
  val roofShadow: Color,
  val roofDeepShadow: Color,
  val wallLight: Color,
  val wallShade: Color,
  val wallSideShadow: Color,
  val timberLight: Color,
  val timberMid: Color,
  val timberDark: Color,
  val stoneLight: Color,
  val stoneMid: Color,
  val stoneDark: Color,
  val shutterColor: Color,
  val flowerAccent: Color,
)

internal fun housePaletteForBiome(biome: NatureBiome): HousePalette =
  when (biome) {
    NatureBiome.COASTAL_PALM ->
      HousePalette(
        roofHighlight = Color(0xFF38BDF8),
        roofMid = Color(0xFF0284C7),
        roofShadow = Color(0xFF0369A1),
        roofDeepShadow = Color(0xFF075985),
        wallLight = Color(0xFFFFFBEB),
        wallShade = Color(0xFFFEF3C7),
        wallSideShadow = Color(0xFFE2D4B7),
        timberLight = Color(0xFFD6B88D),
        timberMid = Color(0xFF9C7A54),
        timberDark = Color(0xFF6B4F35),
        stoneLight = Color(0xFFE2E8F0),
        stoneMid = Color(0xFF94A3B8),
        stoneDark = Color(0xFF64748B),
        shutterColor = Color(0xFF0EA5E9),
        flowerAccent = Color(0xFFFB7185),
      )
    NatureBiome.MYSTIC_RUINS, NatureBiome.CAVE_GLOW ->
      HousePalette(
        roofHighlight = Color(0xFFA855F7),
        roofMid = Color(0xFF7E22CE),
        roofShadow = Color(0xFF581C87),
        roofDeepShadow = Color(0xFF3B0764),
        wallLight = Color(0xFFE2E8F0),
        wallShade = Color(0xFFCBD5E1),
        wallSideShadow = Color(0xFF94A3B8),
        timberLight = Color(0xFF94A3B8),
        timberMid = Color(0xFF475569),
        timberDark = Color(0xFF334155),
        stoneLight = Color(0xFFCBD5E1),
        stoneMid = Color(0xFF64748B),
        stoneDark = Color(0xFF475569),
        shutterColor = Color(0xFF6D28D9),
        flowerAccent = Color(0xFFE879F9),
      )
    NatureBiome.ALPINE_MOUNTAIN ->
      HousePalette(
        roofHighlight = Color(0xFF5EEAD4),
        roofMid = Color(0xFF0F766E),
        roofShadow = Color(0xFF115E59),
        roofDeepShadow = Color(0xFF134E4A),
        wallLight = Color(0xFFFDE68A),
        wallShade = Color(0xFFF59E0B),
        wallSideShadow = Color(0xFFB45309),
        timberLight = Color(0xFFB45309),
        timberMid = Color(0xFF78350F),
        timberDark = Color(0xFF451A03),
        stoneLight = Color(0xFFE2E8F0),
        stoneMid = Color(0xFF94A3B8),
        stoneDark = Color(0xFF475569),
        shutterColor = Color(0xFF0D9488),
        flowerAccent = Color(0xFF38BDF8),
      )
    NatureBiome.EMBER_VOLCANIC ->
      HousePalette(
        roofHighlight = Color(0xFFF97316),
        roofMid = Color(0xFFC2410C),
        roofShadow = Color(0xFF9A3412),
        roofDeepShadow = Color(0xFF7C2D12),
        wallLight = Color(0xFFE7E5E4),
        wallShade = Color(0xFFD6D3D1),
        wallSideShadow = Color(0xFFA8A29E),
        timberLight = Color(0xFF78716C),
        timberMid = Color(0xFF57534E),
        timberDark = Color(0xFF292524),
        stoneLight = Color(0xFFA8A29E),
        stoneMid = Color(0xFF57534E),
        stoneDark = Color(0xFF292524),
        shutterColor = Color(0xFFB45309),
        flowerAccent = Color(0xFFFBBF24),
      )
    NatureBiome.LUSH_FOREST ->
      HousePalette(
        roofHighlight = Color(0xFFF87171),
        roofMid = Color(0xFFDC2626),
        roofShadow = Color(0xFFB91C1C),
        roofDeepShadow = Color(0xFF7F1D1D),
        wallLight = Color(0xFFFEF9EF),
        wallShade = Color(0xFFFDE8C8),
        wallSideShadow = Color(0xFFD9C2A3),
        timberLight = Color(0xFFD97706),
        timberMid = Color(0xFF92400E),
        timberDark = Color(0xFF5C2D0C),
        stoneLight = Color(0xFFE2E8F0),
        stoneMid = Color(0xFF94A3B8),
        stoneDark = Color(0xFF64748B),
        shutterColor = Color(0xFF15803D),
        flowerAccent = Color(0xFFFACC15),
      )
  }
