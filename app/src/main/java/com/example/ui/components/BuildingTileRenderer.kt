package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky

private val BuildingScratchPath: ThreadLocal<Path> = ThreadLocal.withInitial { Path() }

private fun acquireScratchPath(): Path =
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

  // Soft edge turf flecks bordering the stone walkway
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

  // Soft ambient occlusion cast ground shadow shifted slightly bottom-right
  drawRoundRect(
    color = Color.Black.copy(alpha = 0.30f),
    topLeft = Offset(left + tileW * 0.10f, top + tileH * 0.30f),
    size = Size(tileW * 0.84f, tileH * 0.62f),
    cornerRadius = CornerRadius(8f, 8f),
  )

  // Stone entryway landing pad leading from steps to south path
  drawRoundRect(
    color = lerp(pathColor, Color(0xFFCBD5E1), 0.42f),
    topLeft = Offset(left + tileW * 0.32f, top + tileH * 0.84f),
    size = Size(tileW * 0.32f, tileH * 0.16f),
    cornerRadius = CornerRadius(3f, 3f),
  )
}

/**
 * Pass-2 detailed 2.5D Pokémon-style Trainer House / Village Cottage featuring:
 * - Pitched shingled roof with 3D right slope, ridge beam, fascia trim & eave ambient occlusion
 * - Brick chimney with animated drifting smoke
 * - Textured clapboard walls, timber corner beams, and stone masonry foundation
 * - Covered front porch with wooden pillars, warm lantern, welcome mat & stone steps
 * - Interactive paneled front door with frame, brass knob & entrance indicator highlight
 * - Shuttered windows with glass sky reflection (or warm dusk/night glow) and flower boxes
 * - Yard bushes, flowers, and mailbox post
 */
fun DrawScope.drawPokemonHouse(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  tileY: Int,
  biome: NatureBiome,
  windSway: Float,
  pulseAlpha: Float,
  isNightOrDusk: Boolean,
  isEntranceHighlighted: Boolean,
) {
  val palette = housePaletteForBiome(biome)
  // Slight 2.5D upward roof overhang (clamped at row 0 so top border never clips awkwardly)
  val overhangUp = if (tileY > 0) tileH * 0.14f else 0f
  val bTop = top - overhangUp
  val bHeight = tileH + overhangUp

  val wallLeft = left + tileW * 0.10f
  val wallRight = left + tileW * 0.78f
  val sideRight = left + tileW * 0.90f
  val wallWidth = wallRight - wallLeft

  val roofPeakY = bTop + bHeight * 0.04f
  val eaveY = bTop + bHeight * 0.44f
  val baseBottom = top + tileH * 0.88f
  val foundationTop = top + tileH * 0.77f

  // 1. Stone Masonry Foundation Plinth (front + 2.5D right side)
  val scratchPath = acquireScratchPath()
  scratchPath.apply {
    moveTo(wallLeft, foundationTop)
    lineTo(wallRight, foundationTop)
    lineTo(wallRight, baseBottom)
    lineTo(wallLeft, baseBottom)
    close()
  }
  drawPath(scratchPath, color = palette.stoneMid)
  scratchPath.rewind()
  scratchPath.apply {
    moveTo(wallRight, foundationTop)
    lineTo(sideRight, foundationTop - tileH * 0.05f)
    lineTo(sideRight, baseBottom - tileH * 0.05f)
    lineTo(wallRight, baseBottom)
    close()
  }
  drawPath(scratchPath, color = palette.stoneDark)
  // Stone block mortar seams
  for (i in 1..3) {
    val sx = wallLeft + wallWidth * (i * 0.25f)
    drawLine(
      color = palette.stoneDark.copy(alpha = 0.65f),
      start = Offset(sx, foundationTop + 1f),
      end = Offset(sx, baseBottom - 1f),
      strokeWidth = 1.4f,
    )
  }

  // 2. Textured Front Wall + Shaded 2.5D Side Wall
  drawRect(
    brush =
      Brush.verticalGradient(
        colors = listOf(palette.wallShade, palette.wallLight),
        startY = eaveY,
        endY = foundationTop,
      ),
    topLeft = Offset(wallLeft, eaveY),
    size = Size(wallWidth, foundationTop - eaveY),
  )
  scratchPath.rewind()
  scratchPath.apply {
    moveTo(wallRight, eaveY)
    lineTo(sideRight, eaveY - tileH * 0.05f)
    lineTo(sideRight, foundationTop - tileH * 0.05f)
    lineTo(wallRight, foundationTop)
    close()
  }
  drawPath(scratchPath, color = palette.wallSideShadow)

  // Horizontal clapboard siding lines
  val sidingCount = 4
  for (i in 1..sidingCount) {
    val sy = eaveY + (foundationTop - eaveY) * (i / (sidingCount + 1f))
    drawLine(
      color = palette.timberDark.copy(alpha = 0.16f),
      start = Offset(wallLeft + 2f, sy),
      end = Offset(wallRight - 2f, sy),
      strokeWidth = 1.2f,
    )
  }

  // Timber corner pilasters
  val beamW = (tileW * 0.042f).coerceAtLeast(2f)
  drawRect(palette.timberMid, Offset(wallLeft, eaveY), Size(beamW, foundationTop - eaveY))
  drawRect(palette.timberMid, Offset(wallRight - beamW, eaveY), Size(beamW, foundationTop - eaveY))

  // Ambient occlusion shadow band right beneath roof eaves
  drawRect(
    color = Color.Black.copy(alpha = 0.24f),
    topLeft = Offset(wallLeft, eaveY),
    size = Size(wallWidth, tileH * 0.055f),
  )

  // 3. Side Window on 2.5D wall for multi-angle architectural continuity
  scratchPath.rewind()
  scratchPath.apply {
    moveTo(wallRight + tileW * 0.03f, eaveY + tileH * 0.10f)
    lineTo(sideRight - tileW * 0.025f, eaveY + tileH * 0.07f)
    lineTo(sideRight - tileW * 0.025f, eaveY + tileH * 0.22f)
    lineTo(wallRight + tileW * 0.03f, eaveY + tileH * 0.25f)
    close()
  }
  drawPath(
    scratchPath,
    color = if (isNightOrDusk) Color(0xFFFDE047).copy(alpha = 0.85f) else Color(0xFF38BDF8).copy(alpha = 0.80f),
  )
  drawPath(scratchPath, color = palette.timberDark, style = Stroke(width = 1.6f))

  // 4. Brick Chimney with Stone Cap & Gentle Smoke Puff
  val chimX = wallLeft + wallWidth * 0.72f
  val chimW = tileW * 0.12f
  val chimTop = roofPeakY + bHeight * 0.01f
  val chimBottom = eaveY - bHeight * 0.08f
  drawRect(
    brush =
      Brush.horizontalGradient(
        colors = listOf(Color(0xFFB45309), Color(0xFF7C2D12)),
        startX = chimX,
        endX = chimX + chimW,
      ),
    topLeft = Offset(chimX, chimTop),
    size = Size(chimW, chimBottom - chimTop),
  )
  // Chimney stone rim cap
  drawRoundRect(
    color = palette.stoneMid,
    topLeft = Offset(chimX - tileW * 0.015f, chimTop - tileH * 0.025f),
    size = Size(chimW + tileW * 0.03f, tileH * 0.045f),
    cornerRadius = CornerRadius(2f, 2f),
  )
  // Animated rising smoke wisps
  val smokeAlpha = (0.28f + 0.14f * pulseAlpha)
  drawCircle(
    color = Color(0xFFF8FAFC).copy(alpha = smokeAlpha),
    radius = tileW * 0.035f,
    center = Offset(chimX + chimW * 0.5f + windSway * tileW * 0.025f, chimTop - tileH * 0.06f),
  )
  drawCircle(
    color = Color(0xFFF8FAFC).copy(alpha = smokeAlpha * 0.65f),
    radius = tileW * 0.046f,
    center = Offset(chimX + chimW * 0.65f + windSway * tileW * 0.055f, chimTop - tileH * 0.115f),
  )

  // 5. Pitched Shingled Roof (Front Slope + 3D Shaded Right Gable Slope)
  scratchPath.rewind()
  scratchPath.apply {
    moveTo(wallLeft + wallWidth * 0.14f, roofPeakY)
    lineTo(wallRight - wallWidth * 0.12f, roofPeakY)
    lineTo(wallRight + tileW * 0.04f, eaveY + tileH * 0.015f)
    lineTo(wallLeft - tileW * 0.05f, eaveY + tileH * 0.015f)
    close()
  }
  drawPath(
    path = scratchPath,
    brush =
      Brush.verticalGradient(
        colors = listOf(palette.roofHighlight, palette.roofMid, palette.roofShadow),
        startY = roofPeakY,
        endY = eaveY,
      ),
  )

  scratchPath.rewind()
  scratchPath.apply {
    moveTo(wallRight - wallWidth * 0.12f, roofPeakY)
    lineTo(sideRight + tileW * 0.03f, eaveY - tileH * 0.045f)
    lineTo(wallRight + tileW * 0.04f, eaveY + tileH * 0.015f)
    close()
  }
  drawPath(path = scratchPath, color = palette.roofDeepShadow)

  // Staggered roof tile shingle courses on front slope
  val tileRows = 3
  for (r in 1..tileRows) {
    val frac = r / (tileRows + 1f)
    val ry = roofPeakY + (eaveY - roofPeakY) * frac
    val leftEdge = (wallLeft + wallWidth * 0.14f) - tileW * 0.12f * frac
    val rightEdge = (wallRight - wallWidth * 0.12f) + tileW * 0.10f * frac
    drawLine(
      color = palette.roofDeepShadow.copy(alpha = 0.50f),
      start = Offset(leftEdge, ry),
      end = Offset(rightEdge, ry),
      strokeWidth = 1.5f,
    )
    // Vertical tile seam ticks
    val segs = 4 + r
    for (s in 1 until segs) {
      val sx = leftEdge + (rightEdge - leftEdge) * (s / segs.toFloat())
      drawLine(
        color = palette.roofDeepShadow.copy(alpha = 0.38f),
        start = Offset(sx, ry - (eaveY - roofPeakY) * 0.16f),
        end = Offset(sx, ry),
        strokeWidth = 1.2f,
      )
    }
  }

  // Visible roof ridge beam & eave fascia edge
  drawLine(
    color = palette.roofHighlight.copy(alpha = 0.95f),
    start = Offset(wallLeft + wallWidth * 0.13f, roofPeakY),
    end = Offset(wallRight - wallWidth * 0.11f, roofPeakY),
    strokeWidth = (tileH * 0.038f).coerceAtLeast(2.2f),
  )
  drawLine(
    color = palette.timberLight,
    start = Offset(wallLeft - tileW * 0.05f, eaveY + tileH * 0.015f),
    end = Offset(wallRight + tileW * 0.04f, eaveY + tileH * 0.015f),
    strokeWidth = (tileH * 0.032f).coerceAtLeast(2f),
  )

  // 6. Left Multi-Pane Window with Shutters, Glass Reflection & Flower Box
  val winX = wallLeft + wallWidth * 0.13f
  val winY = eaveY + tileH * 0.10f
  val winW = tileW * 0.19f
  val winH = tileH * 0.17f

  // Wooden shutters
  val shutterW = tileW * 0.048f
  drawRect(palette.shutterColor, Offset(winX - shutterW - 1f, winY), Size(shutterW, winH))
  drawRect(palette.shutterColor, Offset(winX + winW + 1f, winY), Size(shutterW, winH))

  // Window frame & glass
  drawRoundRect(palette.timberDark, Offset(winX - 1.5f, winY - 1.5f), Size(winW + 3f, winH + 3f), CornerRadius(2f, 2f))
  drawRect(
    brush =
      Brush.linearGradient(
        colors =
          if (isNightOrDusk) listOf(Color(0xFFFEF08A), Color(0xFFF59E0B))
          else listOf(Color(0xFFBAE6FD), Color(0xFF0284C7)),
        start = Offset(winX, winY),
        end = Offset(winX + winW, winY + winH),
      ),
    topLeft = Offset(winX, winY),
    size = Size(winW, winH),
  )
  // Glass specular glint
  drawLine(
    color = Color.White.copy(alpha = 0.72f),
    start = Offset(winX + winW * 0.18f, winY + winH * 0.80f),
    end = Offset(winX + winW * 0.56f, winY + winH * 0.18f),
    strokeWidth = 1.6f,
  )
  // Window cross mullions
  drawLine(palette.timberLight, Offset(winX + winW * 0.5f, winY), Offset(winX + winW * 0.5f, winY + winH), 1.4f)
  drawLine(palette.timberLight, Offset(winX, winY + winH * 0.5f), Offset(winX + winW, winY + winH * 0.5f), 1.4f)

  // Window flower box + blossoms
  drawRect(
    color = palette.timberMid,
    topLeft = Offset(winX - tileW * 0.02f, winY + winH + 1f),
    size = Size(winW + tileW * 0.04f, tileH * 0.055f),
  )
  drawCircle(Color(0xFF22C55E), tileW * 0.030f, Offset(winX + winW * 0.25f, winY + winH))
  drawCircle(Color(0xFF22C55E), tileW * 0.032f, Offset(winX + winW * 0.75f, winY + winH))
  drawCircle(palette.flowerAccent, tileW * 0.024f, Offset(winX + winW * 0.28f, winY + winH - 1f))
  drawCircle(Color(0xFFF472B6), tileW * 0.024f, Offset(winX + winW * 0.72f, winY + winH - 1f))

  // 7. Covered Front Porch, Pillars, Lantern & Interactive Front Door
  val doorCenterX = wallLeft + wallWidth * 0.63f
  val doorW = tileW * 0.19f
  val doorH = tileH * 0.27f
  val doorLeft = doorCenterX - doorW / 2f
  val doorTop = foundationTop - doorH
  val porchSpan = doorW + tileW * 0.16f
  val porchLeft = doorCenterX - porchSpan / 2f

  // Entrance glow halo when player is near doorway
  if (isEntranceHighlighted) {
    drawRoundRect(
      color = GoldenCompass.copy(alpha = 0.35f + 0.35f * pulseAlpha),
      topLeft = Offset(doorLeft - 4f, doorTop - 4f),
      size = Size(doorW + 8f, doorH + tileH * 0.14f),
      cornerRadius = CornerRadius(6f, 6f),
    )
  }

  // Porch canopy roof overhang above doorway
  scratchPath.rewind()
  scratchPath.apply {
    moveTo(porchLeft - tileW * 0.02f, doorTop - tileH * 0.02f)
    lineTo(doorCenterX, doorTop - tileH * 0.11f)
    lineTo(porchLeft + porchSpan + tileW * 0.02f, doorTop - tileH * 0.02f)
    close()
  }
  drawPath(scratchPath, color = palette.roofMid)
  drawPath(scratchPath, color = palette.timberLight, style = Stroke(width = 1.5f))

  // Door recess & oak frame
  drawRoundRect(
    color = palette.timberDark,
    topLeft = Offset(doorLeft - 2f, doorTop - 2f),
    size = Size(doorW + 4f, doorH + 2f),
    cornerRadius = CornerRadius(3f, 3f),
  )
  drawRoundRect(
    brush =
      Brush.verticalGradient(
        colors = listOf(Color(0xFF9A5B2F), Color(0xFF6B3A19)),
        startY = doorTop,
        endY = foundationTop,
      ),
    topLeft = Offset(doorLeft, doorTop),
    size = Size(doorW, doorH),
    cornerRadius = CornerRadius(2f, 2f),
  )
  // Upper door glass transom + handle
  drawRect(
    color = if (isNightOrDusk || isEntranceHighlighted) Color(0xFFFEF08A) else Color(0xFFBAE6FD),
    topLeft = Offset(doorLeft + doorW * 0.22f, doorTop + doorH * 0.14f),
    size = Size(doorW * 0.56f, doorH * 0.24f),
  )
  drawCircle(
    color = GoldenCompass,
    radius = (tileW * 0.022f).coerceAtLeast(1.8f),
    center = Offset(doorLeft + doorW * 0.78f, doorTop + doorH * 0.56f),
  )

  // Porch timber pillars flanking the doorway
  val pillarW = (tileW * 0.036f).coerceAtLeast(2f)
  drawRect(
    color = palette.timberLight,
    topLeft = Offset(porchLeft, doorTop - tileH * 0.02f),
    size = Size(pillarW, foundationTop - (doorTop - tileH * 0.02f)),
  )
  drawRect(
    color = palette.timberLight,
    topLeft = Offset(porchLeft + porchSpan - pillarW, doorTop - tileH * 0.02f),
    size = Size(pillarW, foundationTop - (doorTop - tileH * 0.02f)),
  )

  // Warm porch lantern hanging beside door
  drawCircle(
    color = GoldenCompass.copy(alpha = if (isNightOrDusk || isEntranceHighlighted) 0.95f else 0.72f),
    radius = (tileW * 0.032f).coerceAtLeast(2.2f),
    center = Offset(porchLeft + porchSpan - pillarW - tileW * 0.015f, doorTop + tileH * 0.05f),
  )

  // Stepped Stone Entrance Steps & Welcome Mat
  drawRect(
    color = palette.stoneLight,
    topLeft = Offset(doorLeft - tileW * 0.03f, foundationTop),
    size = Size(doorW + tileW * 0.06f, tileH * 0.065f),
  )
  drawRect(
    color = palette.stoneMid,
    topLeft = Offset(doorLeft - tileW * 0.055f, foundationTop + tileH * 0.065f),
    size = Size(doorW + tileW * 0.11f, tileH * 0.055f),
  )
  drawRoundRect(
    color = CrimsonOrb,
    topLeft = Offset(doorLeft + tileW * 0.01f, foundationTop + tileH * 0.01f),
    size = Size(doorW - tileW * 0.02f, tileH * 0.042f),
    cornerRadius = CornerRadius(2f, 2f),
  )

  // 8. Front Yard Garden Bushes, Flowers & Mailbox
  drawYardBush(left + tileW * 0.16f, baseBottom + tileH * 0.01f, tileW * 0.11f, palette.flowerAccent)
  drawYardBush(wallRight + tileW * 0.05f, baseBottom - tileH * 0.02f, tileW * 0.10f, Color(0xFFF472B6))
  // Cute wooden mailbox beside the steps
  val boxX = left + tileW * 0.25f
  drawRect(palette.timberDark, Offset(boxX, baseBottom - tileH * 0.09f), Size(tileW * 0.03f, tileH * 0.11f))
  drawRoundRect(CrimsonOrb, Offset(boxX - tileW * 0.02f, baseBottom - tileH * 0.14f), Size(tileW * 0.08f, tileH * 0.06f), CornerRadius(2f, 2f))

  // Interactive floating threshold arrow when player is standing right in front of the house
  if (isEntranceHighlighted) {
    val arrowY = roofPeakY - tileH * 0.04f - pulseAlpha * 3f
    scratchPath.rewind()
    scratchPath.apply {
      moveTo(doorCenterX, arrowY + tileH * 0.08f)
      lineTo(doorCenterX - tileW * 0.07f, arrowY)
      lineTo(doorCenterX + tileW * 0.07f, arrowY)
      close()
    }
    drawPath(scratchPath, color = GoldenCompass)
  }
}

/**
 * Upgraded 2.5D Poké Mart shop building with cobalt tiled roof, awning fascia, reflective panoramic
 * glass display windows, double sliding doors, stone entrance apron, and potted entry shrubs.
 */
fun DrawScope.drawPokemonMart(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  tileY: Int,
  isNightOrDusk: Boolean,
  pulseAlpha: Float,
  isHighlighted: Boolean,
) {
  val overhangUp = if (tileY > 0) tileH * 0.12f else 0f
  val bTop = top - overhangUp
  val bHeight = tileH + overhangUp

  val wallLeft = left + tileW * 0.10f
  val wallRight = left + tileW * 0.80f
  val sideRight = left + tileW * 0.90f
  val eaveY = bTop + bHeight * 0.42f
  val foundationTop = top + tileH * 0.79f
  val baseBottom = top + tileH * 0.88f

  // Stone base
  val scratchPath = acquireScratchPath()
  drawRect(Color(0xFF94A3B8), Offset(wallLeft, foundationTop), Size(wallRight - wallLeft, baseBottom - foundationTop))
  scratchPath.apply {
    moveTo(wallRight, foundationTop)
    lineTo(sideRight, foundationTop - tileH * 0.04f)
    lineTo(sideRight, baseBottom - tileH * 0.04f)
    lineTo(wallRight, baseBottom)
    close()
  }
  drawPath(scratchPath, Color(0xFF64748B))

  // Front crisp storefront wall + shaded right wall
  drawRect(
    brush =
      Brush.verticalGradient(
        colors = listOf(Color(0xFFCBD5E1), Color(0xFFF8FAFC)),
        startY = eaveY,
        endY = foundationTop,
      ),
    topLeft = Offset(wallLeft, eaveY),
    size = Size(wallRight - wallLeft, foundationTop - eaveY),
  )
  scratchPath.rewind()
  scratchPath.apply {
    moveTo(wallRight, eaveY)
    lineTo(sideRight, eaveY - tileH * 0.04f)
    lineTo(sideRight, foundationTop - tileH * 0.04f)
    lineTo(wallRight, foundationTop)
    close()
  }
  drawPath(scratchPath, Color(0xFFCBD5E1))

  // Ambient occlusion under roof awning
  drawRect(Color.Black.copy(alpha = 0.20f), Offset(wallLeft, eaveY), Size(wallRight - wallLeft, tileH * 0.05f))

  // Cobalt-blue pitched mansard roof + 3D side roof
  val roofTopY = bTop + bHeight * 0.08f
  scratchPath.rewind()
  scratchPath.apply {
    moveTo(wallLeft + tileW * 0.08f, roofTopY)
    lineTo(wallRight - tileW * 0.06f, roofTopY)
    lineTo(wallRight + tileW * 0.03f, eaveY)
    lineTo(wallLeft - tileW * 0.04f, eaveY)
    close()
  }
  drawPath(
    scratchPath,
    brush =
      Brush.verticalGradient(
        colors = listOf(Color(0xFF60A5FA), SapphireSky, Color(0xFF1D4ED8)),
        startY = roofTopY,
        endY = eaveY,
      ),
  )
  scratchPath.rewind()
  scratchPath.apply {
    moveTo(wallRight - tileW * 0.06f, roofTopY)
    lineTo(sideRight + tileW * 0.02f, eaveY - tileH * 0.04f)
    lineTo(wallRight + tileW * 0.03f, eaveY)
    close()
  }
  drawPath(scratchPath, Color(0xFF1E40AF))

  // White storefront fascia trim + "M" Poké Mart emblem badge on roof
  drawRect(
    color = Color(0xFFF8FAFC),
    topLeft = Offset(wallLeft - tileW * 0.03f, eaveY - tileH * 0.045f),
    size = Size((wallRight - wallLeft) + tileW * 0.05f, tileH * 0.05f),
  )
  val badgeCx = (wallLeft + wallRight) / 2f
  val badgeCy = (roofTopY + eaveY) * 0.48f
  drawCircle(Color.White, tileW * 0.095f, Offset(badgeCx, badgeCy))
  drawCircle(SapphireSky, tileW * 0.072f, Offset(badgeCx, badgeCy))
  drawCircle(GoldenCompass, tileW * 0.030f, Offset(badgeCx, badgeCy))

  // Display window on left + reflective glass
  val winX = wallLeft + tileW * 0.07f
  val winY = eaveY + tileH * 0.09f
  val winW = tileW * 0.23f
  val winH = tileH * 0.19f
  drawRect(Color(0xFF334155), Offset(winX - 1f, winY - 1f), Size(winW + 2f, winH + 2f))
  drawRect(
    color = if (isNightOrDusk) Color(0xFFFDE68A) else Color(0xFF7DD3FC),
    topLeft = Offset(winX, winY),
    size = Size(winW, winH),
  )
  drawLine(
    color = Color.White.copy(alpha = 0.78f),
    start = Offset(winX + winW * 0.15f, winY + winH * 0.85f),
    end = Offset(winX + winW * 0.60f, winY + winH * 0.15f),
    strokeWidth = 1.8f,
  )

  // Automatic double glass sliding entrance door
  val doorW = tileW * 0.24f
  val doorH = tileH * 0.26f
  val doorLeft = wallRight - doorW - tileW * 0.09f
  val doorTop = foundationTop - doorH
  if (isHighlighted) {
    drawRoundRect(
      color = GoldenCompass.copy(alpha = 0.35f + 0.30f * pulseAlpha),
      topLeft = Offset(doorLeft - 3f, doorTop - 3f),
      size = Size(doorW + 6f, doorH + 6f),
      cornerRadius = CornerRadius(4f, 4f),
    )
  }
  drawRect(Color(0xFF1E3A8A), Offset(doorLeft - 1.5f, doorTop - 1.5f), Size(doorW + 3f, doorH + 1.5f))
  drawRect(Color(0xFF38BDF8), Offset(doorLeft, doorTop), Size(doorW, doorH))
  drawLine(Color(0xFF0F172A), Offset(doorLeft + doorW * 0.5f, doorTop), Offset(doorLeft + doorW * 0.5f, foundationTop), 1.6f)
  // Blue Mart entrance mat + potted bush
  drawRect(SapphireSky, Offset(doorLeft + 2f, foundationTop + 1f), Size(doorW - 4f, tileH * 0.055f))
  drawYardBush(wallLeft + tileW * 0.05f, baseBottom, tileW * 0.085f, ExpCyan)
}

/**
 * Upgraded 2.5D Healing Sanctuary Pavilion with stepped stone plinth, columns, emerald tiled
 * pitched roof, glowing Poké-heal crest, and entrance steps.
 */
fun DrawScope.drawHealingPavilion(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  tileY: Int,
  pulseAlpha: Float,
  isHighlighted: Boolean,
) {
  val overhangUp = if (tileY > 0) tileH * 0.11f else 0f
  val bTop = top - overhangUp
  val bHeight = tileH + overhangUp

  val wallLeft = left + tileW * 0.11f
  val wallRight = left + tileW * 0.81f
  val sideRight = left + tileW * 0.90f
  val eaveY = bTop + bHeight * 0.44f
  val foundationTop = top + tileH * 0.78f
  val baseBottom = top + tileH * 0.88f

  // Stepped pearl-stone base
  val scratchPath = acquireScratchPath()
  drawRect(Color(0xFF94A3B8), Offset(wallLeft, foundationTop), Size(wallRight - wallLeft, baseBottom - foundationTop))
  scratchPath.apply {
    moveTo(wallRight, foundationTop)
    lineTo(sideRight, foundationTop - tileH * 0.04f)
    lineTo(sideRight, baseBottom - tileH * 0.04f)
    lineTo(wallRight, baseBottom)
    close()
  }
  drawPath(scratchPath, Color(0xFF64748B))

  // Sanctuary walls & shaded right wall
  drawRect(Color(0xFFF1F5F9), Offset(wallLeft, eaveY), Size(wallRight - wallLeft, foundationTop - eaveY))
  scratchPath.rewind()
  scratchPath.apply {
    moveTo(wallRight, eaveY)
    lineTo(sideRight, eaveY - tileH * 0.04f)
    lineTo(sideRight, foundationTop - tileH * 0.04f)
    lineTo(wallRight, foundationTop)
    close()
  }
  drawPath(scratchPath, Color(0xFFCBD5E1))

  // Emerald sanctuary roof
  val roofTopY = bTop + bHeight * 0.08f
  scratchPath.rewind()
  scratchPath.apply {
    moveTo(wallLeft + tileW * 0.12f, roofTopY)
    lineTo(wallRight - tileW * 0.10f, roofTopY)
    lineTo(wallRight + tileW * 0.03f, eaveY)
    lineTo(wallLeft - tileW * 0.04f, eaveY)
    close()
  }
  drawPath(
    scratchPath,
    brush =
      Brush.verticalGradient(
        colors = listOf(Color(0xFF5EEAD4), EmeraldMeadow, Color(0xFF0F766E)),
        startY = roofTopY,
        endY = eaveY,
      ),
  )
  scratchPath.rewind()
  scratchPath.apply {
    moveTo(wallRight - tileW * 0.10f, roofTopY)
    lineTo(sideRight + tileW * 0.02f, eaveY - tileH * 0.04f)
    lineTo(wallRight + tileW * 0.03f, eaveY)
    close()
  }
  drawPath(scratchPath, Color(0xFF115E59))

  // Glowing healing crest medallion
  val cx = (wallLeft + wallRight) / 2f
  val crestY = (roofTopY + eaveY) * 0.50f
  drawCircle(Color.White, tileW * 0.105f, Offset(cx, crestY))
  drawCircle(EmeraldMeadow.copy(alpha = 0.72f + 0.25f * pulseAlpha), tileW * 0.082f, Offset(cx, crestY))
  drawLine(Color.White, Offset(cx - tileW * 0.048f, crestY), Offset(cx + tileW * 0.048f, crestY), 2.8f)
  drawLine(Color.White, Offset(cx, crestY - tileH * 0.048f), Offset(cx, crestY + tileH * 0.048f), 2.8f)

  // Arched sanctuary entrance & flanking columns
  val doorW = tileW * 0.24f
  val doorH = tileH * 0.25f
  val doorLeft = cx - doorW / 2f
  val doorTop = foundationTop - doorH
  if (isHighlighted) {
    drawRoundRect(
      color = GoldenCompass.copy(alpha = 0.35f + 0.30f * pulseAlpha),
      topLeft = Offset(doorLeft - 4f, doorTop - 4f),
      size = Size(doorW + 8f, doorH + 6f),
      cornerRadius = CornerRadius(6f, 6f),
    )
  }
  drawRoundRect(Color(0xFF0F766E), Offset(doorLeft, doorTop), Size(doorW, doorH), CornerRadius(6f, 6f))
  drawRoundRect(
    color = EmeraldMeadow.copy(alpha = 0.55f + 0.35f * pulseAlpha),
    topLeft = Offset(doorLeft + 3f, doorTop + 3f),
    size = Size(doorW - 6f, doorH - 3f),
    cornerRadius = CornerRadius(4f, 4f),
  )
  // Twin columns
  drawRect(Color(0xFFE2E8F0), Offset(wallLeft + tileW * 0.06f, eaveY), Size(tileW * 0.055f, foundationTop - eaveY))
  drawRect(Color(0xFFE2E8F0), Offset(wallRight - tileW * 0.115f, eaveY), Size(tileW * 0.055f, foundationTop - eaveY))
  drawYardBush(wallLeft + tileW * 0.03f, baseBottom, tileW * 0.075f, EmeraldMeadow)
  drawYardBush(wallRight - tileW * 0.03f, baseBottom, tileW * 0.075f, EmeraldMeadow)
}

private fun DrawScope.drawYardBush(
  cx: Float,
  cy: Float,
  radius: Float,
  flowerColor: Color,
) {
  drawCircle(Color(0xFF14532D), radius, Offset(cx, cy))
  drawCircle(Color(0xFF22C55E), radius * 0.72f, Offset(cx - radius * 0.20f, cy - radius * 0.20f))
  drawCircle(flowerColor, radius * 0.26f, Offset(cx + radius * 0.18f, cy - radius * 0.14f))
}

private data class HousePalette(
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

private fun housePaletteForBiome(biome: NatureBiome): HousePalette =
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
