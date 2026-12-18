package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.example.domain.model.ChestRarity

/**
 * Detailed 2.5D/3D-projected Treasure Chest with:
 * - Oblique front & right-side wooden plank geometry with grain, trim & rivets
 * - Rarity-tiered materials (Common oak/iron, Rare mahogany/gold, Epic ironwood/amethyst, Legendary gilded/crimson gem)
 * - Barrel-curved arched lid rotating smoothly around its rear brass hinge axis (`openProgress` 0f..1f)
 * - Front metallic clasp, keyhole & rarity gem (plus arcane padlock seal when puzzle-locked)
 * - Volumetric light beam cone & radial particle sparkles while opening or highlighting
 */
fun DrawScope.drawTreasureChest(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  rarity: ChestRarity,
  openProgress: Float,
  openedIdle: Boolean = false,
  isSealed: Boolean = false,
  isHighlighted: Boolean = false,
  pulseAlpha: Float = 0.85f,
  particlePhase: Float = 0f,
) {
  val palette = chestPaletteForRarity(rarity)
  val clampedOpen = openProgress.coerceIn(0f, 1f)
  val dimFactor = if (openedIdle) 0.26f else 0f
  fun tone(c: Color): Color = if (dimFactor > 0f) lerp(c, Color(0xFF334155), dimFactor) else c

  val tones =
    ChestTones(
      woodLight = tone(palette.woodLight),
      woodMid = tone(palette.woodMid),
      woodDark = tone(palette.woodDark),
      woodGrain = tone(palette.woodGrain),
      metalHi = tone(palette.metalHighlight),
      metalMid = tone(palette.metalMid),
      metalDark = tone(palette.metalDark),
      liningColor = tone(palette.interiorLining),
      glowColor = tone(palette.interiorGlow),
    )

  val frontLeft = left + tileW * 0.13f
  val frontRight = left + tileW * 0.74f
  val depthDx = tileW * 0.15f
  val depthDy = -tileH * 0.10f
  val sideRight = frontRight + depthDx
  val seamY = top + tileH * 0.46f
  val baseBottomY = top + tileH * 0.78f
  val sideBottomY = baseBottomY + depthDy
  val sideSeamY = seamY + depthDy

  val g =
    ChestGeometry(
      left = left,
      top = top,
      tileW = tileW,
      tileH = tileH,
      frontLeft = frontLeft,
      frontRight = frontRight,
      depthDx = depthDx,
      depthDy = depthDy,
      sideRight = sideRight,
      seamY = seamY,
      baseBottomY = baseBottomY,
      sideBottomY = sideBottomY,
      sideSeamY = sideSeamY,
      boxW = frontRight - frontLeft,
      boxH = baseBottomY - seamY,
      hingeLeftX = frontLeft + depthDx * 0.78f,
      hingeRightX = frontRight + depthDx * 0.78f,
      hingeY = seamY + depthDy * 0.78f,
      strapW = tileW * 0.058f,
      strapFracs = listOf(0.27f, 0.73f),
    )

  // 1. Rear hinges
  listOf(0.24f, 0.76f).forEach { t ->
    val hx = g.hingeLeftX + (g.hingeRightX - g.hingeLeftX) * t
    drawRoundRect(
      color = tones.metalDark,
      topLeft = Offset(hx - tileW * 0.045f, g.hingeY - tileH * 0.03f),
      size = Size(tileW * 0.09f, tileH * 0.055f),
      cornerRadius = CornerRadius(2f, 2f),
    )
    drawLine(
      color = tones.metalHi.copy(alpha = 0.7f),
      start = Offset(hx - tileW * 0.035f, g.hingeY - tileH * 0.01f),
      end = Offset(hx + tileW * 0.035f, g.hingeY - tileH * 0.01f),
      strokeWidth = 1.4f,
    )
  }

  // 2. Lower box interior & rim
  if (clampedOpen > 0.04f) {
    val topRimPath =
      acquireChestPathA().apply {
        moveTo(g.frontLeft, g.seamY)
        lineTo(g.frontLeft + g.depthDx, g.sideSeamY)
        lineTo(g.sideRight, g.sideSeamY)
        lineTo(g.frontRight, g.seamY)
        close()
      }
    drawPath(topRimPath, color = tones.metalMid)

    val inset = tileW * 0.045f
    val cavityPath =
      acquireChestPathA().apply {
        moveTo(g.frontLeft + inset, g.seamY - tileH * 0.01f)
        lineTo(g.frontLeft + g.depthDx * 0.85f + inset, g.sideSeamY + tileH * 0.015f)
        lineTo(g.sideRight - inset, g.sideSeamY + tileH * 0.015f)
        lineTo(g.frontRight - inset, g.seamY - tileH * 0.01f)
        close()
      }
    drawPath(cavityPath, color = tones.liningColor)

    val innerWallPath =
      acquireChestPathA().apply {
        moveTo(g.frontLeft + inset, g.seamY - tileH * 0.01f)
        lineTo(g.frontLeft + g.depthDx * 0.85f + inset, g.sideSeamY + tileH * 0.015f)
        lineTo(g.sideRight - inset, g.sideSeamY + tileH * 0.015f)
        lineTo(g.sideRight - inset, g.sideSeamY + tileH * 0.05f)
        lineTo(g.frontLeft + g.depthDx * 0.85f + inset, g.sideSeamY + tileH * 0.05f)
        close()
      }
    drawPath(innerWallPath, color = Color.Black.copy(alpha = 0.45f))

    if (!openedIdle) {
      val lootAlpha = ((clampedOpen - 0.06f) / 0.35f).coerceIn(0f, 1f)
      val lootCenterX = (g.frontLeft + g.sideRight) * 0.50f
      val lootCenterY = (g.seamY + g.sideSeamY) * 0.50f + tileH * 0.01f
      drawOval(
        brush =
          Brush.radialGradient(
            colors = listOf(tones.glowColor.copy(alpha = 0.95f * lootAlpha), palette.auraGlow.copy(alpha = 0.5f * lootAlpha), Color.Transparent),
            center = Offset(lootCenterX, lootCenterY),
            radius = tileW * 0.28f,
          ),
        topLeft = Offset(g.frontLeft + inset * 1.4f, g.sideSeamY),
        size = Size((g.sideRight - g.frontLeft) - inset * 2.8f, tileH * 0.09f),
      )
      listOf(-0.12f, -0.04f, 0.05f, 0.13f).forEachIndexed { idx, ox ->
        val cyOff = if (idx % 2 == 0) -0.005f else 0.012f
        drawCircle(
          color = Color(0xFFFDE047).copy(alpha = lootAlpha),
          radius = tileW * 0.036f,
          center = Offset(lootCenterX + tileW * ox, lootCenterY + tileH * cyOff),
        )
      }
      drawCircle(
        color = palette.lockGem.copy(alpha = lootAlpha),
        radius = tileW * 0.044f,
        center = Offset(lootCenterX, lootCenterY - tileH * 0.006f),
      )
    }
  }

  // 3. Lower chest body
  drawRect(
    brush = Brush.verticalGradient(listOf(tones.woodLight, tones.woodMid, tones.woodDark), startY = g.seamY, endY = g.baseBottomY),
    topLeft = Offset(g.frontLeft, g.seamY),
    size = Size(g.boxW, g.boxH),
  )
  for (p in 1..2) {
    val py = g.seamY + g.boxH * (p / 3f)
    drawLine(tones.woodGrain.copy(alpha = 0.72f), Offset(g.frontLeft + 2f, py), Offset(g.frontRight - 2f, py), 1.6f)
    drawLine(tones.woodLight.copy(alpha = 0.36f), Offset(g.frontLeft + 2f, py + 1.5f), Offset(g.frontRight - 2f, py + 1.5f), 1.0f)
  }
  drawLine(tones.woodGrain.copy(alpha = 0.35f), Offset(g.frontLeft + g.boxW * 0.22f, g.seamY + g.boxH * 0.18f), Offset(g.frontLeft + g.boxW * 0.42f, g.seamY + g.boxH * 0.18f), 1.1f)
  drawLine(tones.woodGrain.copy(alpha = 0.35f), Offset(g.frontLeft + g.boxW * 0.56f, g.seamY + g.boxH * 0.80f), Offset(g.frontLeft + g.boxW * 0.80f, g.seamY + g.boxH * 0.80f), 1.1f)

  val sideFacePath =
    acquireChestPathA().apply {
      moveTo(g.frontRight, g.seamY)
      lineTo(g.sideRight, g.sideSeamY)
      lineTo(g.sideRight, g.sideBottomY)
      lineTo(g.frontRight, g.baseBottomY)
      close()
    }
  drawPath(
    path = sideFacePath,
    brush = Brush.verticalGradient(listOf(tones.woodMid, tones.woodDark, tones.woodGrain), startY = g.sideSeamY, endY = g.baseBottomY),
  )
  for (p in 1..2) {
    val frac = p / 3f
    drawLine(tones.woodGrain.copy(alpha = 0.78f), Offset(g.frontRight + 1f, g.seamY + g.boxH * frac), Offset(g.sideRight - 1f, g.sideSeamY + g.boxH * frac), 1.4f)
  }

  val sideBottomBand =
    acquireChestPathA().apply {
      moveTo(g.frontRight, g.baseBottomY - tileH * 0.055f)
      lineTo(g.sideRight, g.sideBottomY - tileH * 0.055f)
      lineTo(g.sideRight, g.sideBottomY)
      lineTo(g.frontRight, g.baseBottomY)
      close()
    }
  drawPath(sideBottomBand, color = tones.metalDark)

  val ringCx = (g.frontRight + g.sideRight) * 0.50f
  val ringCy = (g.seamY + g.sideSeamY) * 0.50f + g.boxH * 0.44f
  drawCircle(color = tones.metalMid, radius = tileW * 0.048f, center = Offset(ringCx, ringCy), style = Stroke(width = 2.0f))
  drawCircle(color = tones.metalHi, radius = tileW * 0.018f, center = Offset(ringCx, ringCy - tileW * 0.036f))

  val bandThickness = tileW * 0.068f
  drawRect(
    brush = Brush.horizontalGradient(listOf(tones.metalHi, tones.metalMid, tones.metalDark), g.frontLeft, g.frontLeft + bandThickness),
    topLeft = Offset(g.frontLeft, g.seamY),
    size = Size(bandThickness, g.boxH),
  )
  drawRect(
    brush = Brush.horizontalGradient(listOf(tones.metalDark, tones.metalMid, tones.metalHi), g.frontRight - bandThickness, g.frontRight),
    topLeft = Offset(g.frontRight - bandThickness, g.seamY),
    size = Size(bandThickness, g.boxH),
  )
  drawRect(
    brush = Brush.verticalGradient(listOf(tones.metalMid, tones.metalDark), g.baseBottomY - tileH * 0.055f, g.baseBottomY),
    topLeft = Offset(g.frontLeft, g.baseBottomY - tileH * 0.055f),
    size = Size(g.boxW, tileH * 0.055f),
  )
  drawRect(
    brush = Brush.verticalGradient(listOf(tones.metalHi, tones.metalMid), g.seamY, g.seamY + tileH * 0.052f),
    topLeft = Offset(g.frontLeft, g.seamY),
    size = Size(g.boxW, tileH * 0.052f),
  )

  g.strapFracs.forEach { frac ->
    val sx = g.frontLeft + g.boxW * frac - g.strapW * 0.5f
    drawRect(
      brush = Brush.horizontalGradient(listOf(tones.metalDark, tones.metalHi, tones.metalDark), sx, sx + g.strapW),
      topLeft = Offset(sx, g.seamY),
      size = Size(g.strapW, g.boxH),
    )
    drawCircle(tones.metalHi, radius = 1.25f, center = Offset(sx + g.strapW * 0.5f, g.seamY + g.boxH * 0.30f))
    drawCircle(tones.metalHi, radius = 1.25f, center = Offset(sx + g.strapW * 0.5f, g.seamY + g.boxH * 0.72f))
  }

  val cornerSize = tileW * 0.105f
  listOf(
    Offset(g.frontLeft, g.seamY),
    Offset(g.frontRight - cornerSize, g.seamY),
    Offset(g.frontLeft, g.baseBottomY - cornerSize * 0.85f),
    Offset(g.frontRight - cornerSize, g.baseBottomY - cornerSize * 0.85f),
  ).forEach { cPos ->
    drawRoundRect(color = tones.metalMid, topLeft = cPos, size = Size(cornerSize, cornerSize * 0.85f), cornerRadius = CornerRadius(2f, 2f))
    drawCircle(tones.metalHi, radius = 1.3f, center = Offset(cPos.x + cornerSize * 0.5f, cPos.y + cornerSize * 0.42f))
  }

  if (rarity == ChestRarity.EPIC || rarity == ChestRarity.LEGENDARY) {
    val crestColor = if (rarity == ChestRarity.EPIC) palette.lockGem else tones.metalHi
    drawLine(crestColor.copy(alpha = 0.55f), Offset(g.frontLeft + g.boxW * 0.14f, g.seamY + g.boxH * 0.52f), Offset(g.frontLeft + g.boxW * 0.22f, g.seamY + g.boxH * 0.52f), 1.6f)
    drawLine(crestColor.copy(alpha = 0.55f), Offset(g.frontLeft + g.boxW * 0.78f, g.seamY + g.boxH * 0.52f), Offset(g.frontLeft + g.boxW * 0.86f, g.seamY + g.boxH * 0.52f), 1.6f)
  }

  drawChestVolumetricBeam(g, palette, clampedOpen, openedIdle)
  val (theta, frontLipY) = drawChestLid(g, tones, clampedOpen)
  drawChestLockAndSparkles(
    g = g,
    palette = palette,
    tones = tones,
    rarity = rarity,
    theta = theta,
    frontLipY = frontLipY,
    clampedOpen = clampedOpen,
    openedIdle = openedIdle,
    isSealed = isSealed,
    isHighlighted = isHighlighted,
    pulseAlpha = pulseAlpha,
    particlePhase = particlePhase,
    tone = ::tone,
  )
}
