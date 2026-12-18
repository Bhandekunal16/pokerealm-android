package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.GoldenCompass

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

  // 1. Stone Masonry Foundation Plinth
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

  val beamW = (tileW * 0.042f).coerceAtLeast(2f)
  drawRect(palette.timberMid, Offset(wallLeft, eaveY), Size(beamW, foundationTop - eaveY))
  drawRect(palette.timberMid, Offset(wallRight - beamW, eaveY), Size(beamW, foundationTop - eaveY))

  drawRect(
    color = Color.Black.copy(alpha = 0.24f),
    topLeft = Offset(wallLeft, eaveY),
    size = Size(wallWidth, tileH * 0.055f),
  )

  // 3. Side Window on 2.5D wall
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
  drawRoundRect(
    color = palette.stoneMid,
    topLeft = Offset(chimX - tileW * 0.015f, chimTop - tileH * 0.025f),
    size = Size(chimW + tileW * 0.03f, tileH * 0.045f),
    cornerRadius = CornerRadius(2f, 2f),
  )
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

  // 5. Pitched Shingled Roof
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

  val shutterW = tileW * 0.048f
  drawRect(palette.shutterColor, Offset(winX - shutterW - 1f, winY), Size(shutterW, winH))
  drawRect(palette.shutterColor, Offset(winX + winW + 1f, winY), Size(shutterW, winH))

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
  drawLine(
    color = Color.White.copy(alpha = 0.72f),
    start = Offset(winX + winW * 0.18f, winY + winH * 0.80f),
    end = Offset(winX + winW * 0.56f, winY + winH * 0.18f),
    strokeWidth = 1.6f,
  )
  drawLine(palette.timberLight, Offset(winX + winW * 0.5f, winY), Offset(winX + winW * 0.5f, winY + winH), 1.4f)
  drawLine(palette.timberLight, Offset(winX, winY + winH * 0.5f), Offset(winX + winW, winY + winH * 0.5f), 1.4f)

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

  if (isEntranceHighlighted) {
    drawRoundRect(
      color = GoldenCompass.copy(alpha = 0.35f + 0.35f * pulseAlpha),
      topLeft = Offset(doorLeft - 4f, doorTop - 4f),
      size = Size(doorW + 8f, doorH + tileH * 0.14f),
      cornerRadius = CornerRadius(6f, 6f),
    )
  }

  scratchPath.rewind()
  scratchPath.apply {
    moveTo(porchLeft - tileW * 0.02f, doorTop - tileH * 0.02f)
    lineTo(doorCenterX, doorTop - tileH * 0.11f)
    lineTo(porchLeft + porchSpan + tileW * 0.02f, doorTop - tileH * 0.02f)
    close()
  }
  drawPath(scratchPath, color = palette.roofMid)
  drawPath(scratchPath, color = palette.timberLight, style = Stroke(width = 1.5f))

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

  drawCircle(
    color = GoldenCompass.copy(alpha = if (isNightOrDusk || isEntranceHighlighted) 0.95f else 0.72f),
    radius = (tileW * 0.032f).coerceAtLeast(2.2f),
    center = Offset(porchLeft + porchSpan - pillarW - tileW * 0.015f, doorTop + tileH * 0.05f),
  )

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
  val boxX = left + tileW * 0.25f
  drawRect(palette.timberDark, Offset(boxX, baseBottom - tileH * 0.09f), Size(tileW * 0.03f, tileH * 0.11f))
  drawRoundRect(CrimsonOrb, Offset(boxX - tileW * 0.02f, baseBottom - tileH * 0.14f), Size(tileW * 0.08f, tileH * 0.06f), CornerRadius(2f, 2f))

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
