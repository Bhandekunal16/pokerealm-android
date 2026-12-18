package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.domain.model.ChestRarity
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal data class ChestGeometry(
  val left: Float,
  val top: Float,
  val tileW: Float,
  val tileH: Float,
  val frontLeft: Float,
  val frontRight: Float,
  val depthDx: Float,
  val depthDy: Float,
  val sideRight: Float,
  val seamY: Float,
  val baseBottomY: Float,
  val sideBottomY: Float,
  val sideSeamY: Float,
  val boxW: Float,
  val boxH: Float,
  val hingeLeftX: Float,
  val hingeRightX: Float,
  val hingeY: Float,
  val strapW: Float,
  val strapFracs: List<Float>,
)

internal data class ChestTones(
  val woodLight: Color,
  val woodMid: Color,
  val woodDark: Color,
  val woodGrain: Color,
  val metalHi: Color,
  val metalMid: Color,
  val metalDark: Color,
  val liningColor: Color,
  val glowColor: Color,
)

internal fun DrawScope.drawChestVolumetricBeam(
  g: ChestGeometry,
  palette: ChestPalette,
  clampedOpen: Float,
  openedIdle: Boolean,
) {
  if (clampedOpen <= 0.12f || openedIdle) return
  val beamStrength = ((clampedOpen - 0.12f) / 0.55f).coerceIn(0f, 1f)
  val cavityMidX = (g.frontLeft + g.sideRight) * 0.50f
  val cavityMidY = (g.seamY + g.sideSeamY) * 0.50f
  val beamTopY = g.top - g.tileH * (0.28f + 0.14f * beamStrength)
  val beamPath =
    acquireChestPathA().apply {
      moveTo(g.frontLeft + g.boxW * 0.18f, cavityMidY)
      lineTo(cavityMidX - g.tileW * 0.34f, beamTopY)
      lineTo(cavityMidX + g.tileW * 0.36f, beamTopY)
      lineTo(g.frontRight + g.depthDx * 0.45f - g.boxW * 0.14f, cavityMidY)
      close()
    }
  drawPath(
    path = beamPath,
    brush =
      Brush.verticalGradient(
        colors =
          listOf(
            Color.Transparent,
            palette.beamColor.copy(alpha = 0.38f * beamStrength),
            palette.beamColor.copy(alpha = 0.82f * beamStrength),
          ),
        startY = beamTopY,
        endY = cavityMidY,
      ),
  )
}

internal fun DrawScope.drawChestLid(
  g: ChestGeometry,
  tones: ChestTones,
  clampedOpen: Float,
): Pair<Float, Float> {
  val theta = clampedOpen * 1.76f
  val cosT = cos(theta.toDouble()).toFloat()
  val sinT = sin(theta.toDouble()).toFloat()

  val lidCrownH = g.tileH * 0.22f
  val frontLipXLeft = g.frontLeft + (g.hingeLeftX - g.frontLeft) * (1f - cosT) * 0.55f
  val frontLipXRight = g.frontRight + (g.hingeRightX - g.frontRight) * (1f - cosT) * 0.55f
  val frontLipY = g.seamY - g.tileH * 0.26f * sinT - g.tileH * 0.05f * (1f - cosT)
  val sideLipXRight = frontLipXRight + g.depthDx * (0.85f * cosT + 0.15f)
  val sideLipY = frontLipY + g.depthDy * (cosT * 0.9f)

  val archLift = lidCrownH * (0.88f * cosT.coerceAtLeast(0f) + 0.62f * sinT)
  val crownBackOffsetY = -g.tileH * 0.12f * sinT

  if (theta < 0.78f) {
    val tiltStretch = cosT.coerceAtLeast(0.15f)
    val lidFrontPeakY = frontLipY - lidCrownH * 0.82f * tiltStretch - g.tileH * 0.10f * sinT
    val lidSidePeakY = sideLipY - lidCrownH * 0.82f * tiltStretch - g.tileH * 0.10f * sinT

    val sideCapPath =
      acquireChestPathA().apply {
        moveTo(frontLipXRight, frontLipY)
        quadraticTo(
          (frontLipXRight + sideLipXRight) * 0.52f + g.tileW * 0.04f,
          (frontLipY + lidSidePeakY) * 0.50f - g.tileH * 0.04f,
          g.hingeRightX,
          g.hingeY - g.tileH * 0.04f * sinT,
        )
        lineTo(g.sideRight, g.sideSeamY)
        lineTo(frontLipXRight, frontLipY)
        close()
      }
    drawPath(
      path = sideCapPath,
      brush = Brush.verticalGradient(listOf(tones.woodMid, tones.woodDark), startY = lidSidePeakY, endY = sideLipY),
    )
    drawPath(path = sideCapPath, color = tones.metalDark, style = Stroke(width = 1.6f))

    val lidTopPath =
      acquireChestPathA().apply {
        moveTo(frontLipXLeft, frontLipY)
        quadraticTo(
          (frontLipXLeft + frontLipXRight) * 0.5f,
          lidFrontPeakY - g.tileH * 0.06f,
          frontLipXRight,
          frontLipY,
        )
        lineTo(g.hingeRightX, g.hingeY + crownBackOffsetY)
        quadraticTo(
          (g.hingeLeftX + g.hingeRightX) * 0.5f,
          g.hingeY + crownBackOffsetY - lidCrownH * 0.72f * tiltStretch,
          g.hingeLeftX,
          g.hingeY + crownBackOffsetY,
        )
        close()
      }
    drawPath(
      path = lidTopPath,
      brush = Brush.verticalGradient(listOf(tones.woodLight, tones.woodMid, tones.woodDark), startY = lidFrontPeakY, endY = frontLipY),
    )

    val lidFrontArchPath =
      acquireChestPathA().apply {
        moveTo(frontLipXLeft, frontLipY)
        quadraticTo(
          (frontLipXLeft + frontLipXRight) * 0.5f,
          lidFrontPeakY,
          frontLipXRight,
          frontLipY,
        )
        lineTo(frontLipXRight, frontLipY + g.tileH * 0.042f)
        lineTo(frontLipXLeft, frontLipY + g.tileH * 0.042f)
        close()
      }
    drawPath(
      path = lidFrontArchPath,
      brush = Brush.verticalGradient(listOf(tones.woodLight, tones.woodMid), startY = lidFrontPeakY, endY = frontLipY + g.tileH * 0.04f),
    )

    val staveYFront = (frontLipY + lidFrontPeakY) * 0.50f
    val staveYBack = (g.hingeY + (g.hingeY - lidCrownH * 0.45f * tiltStretch)) * 0.50f + crownBackOffsetY
    drawLine(
      color = tones.woodGrain.copy(alpha = 0.65f),
      start = Offset(frontLipXLeft + g.tileW * 0.05f, staveYFront),
      end = Offset(frontLipXRight - g.tileW * 0.05f, staveYFront),
      strokeWidth = 1.4f,
    )
    drawLine(
      color = tones.woodLight.copy(alpha = 0.35f),
      start = Offset(g.hingeLeftX + g.tileW * 0.06f, staveYBack),
      end = Offset(g.hingeRightX - g.tileW * 0.06f, staveYBack),
      strokeWidth = 1.2f,
    )

    drawPath(path = lidFrontArchPath, color = tones.metalMid, style = Stroke(width = 2.0f))
    drawLine(
      color = tones.metalHi,
      start = Offset(frontLipXLeft, frontLipY + g.tileH * 0.022f),
      end = Offset(frontLipXRight, frontLipY + g.tileH * 0.022f),
      strokeWidth = 2.4f,
    )

    g.strapFracs.forEach { frac ->
      val fx = frontLipXLeft + (frontLipXRight - frontLipXLeft) * frac
      val bx = g.hingeLeftX + (g.hingeRightX - g.hingeLeftX) * frac
      val archApexX = (fx + bx) * 0.5f
      val archApexY = minOf(lidFrontPeakY, g.hingeY + crownBackOffsetY - lidCrownH * 0.5f) - g.tileH * 0.02f
      val strapCurve =
        acquireChestPathB().apply {
          moveTo(fx, frontLipY + g.tileH * 0.022f)
          quadraticTo(archApexX, archApexY, bx, g.hingeY + crownBackOffsetY)
        }
      drawPath(strapCurve, color = tones.metalDark, style = Stroke(width = g.strapW + 1.2f, cap = StrokeCap.Round))
      drawPath(strapCurve, color = tones.metalMid, style = Stroke(width = g.strapW * 0.72f, cap = StrokeCap.Round))
      drawCircle(tones.metalHi, radius = 1.35f, center = Offset(fx, frontLipY - g.tileH * 0.01f))
    }
  } else {
    val swingBackY = g.hingeY - g.tileH * (0.28f * sinT + 0.04f)
    val lipTipY = frontLipY.coerceAtMost(g.hingeY - g.tileH * 0.16f)

    val backLidShell =
      acquireChestPathA().apply {
        moveTo(g.hingeLeftX, g.hingeY)
        lineTo(frontLipXLeft, lipTipY)
        quadraticTo(
          (frontLipXLeft + frontLipXRight) * 0.5f,
          lipTipY - archLift * 0.42f,
          frontLipXRight,
          lipTipY,
        )
        lineTo(g.hingeRightX, g.hingeY)
        close()
      }
    drawPath(
      path = backLidShell,
      brush = Brush.verticalGradient(listOf(tones.woodDark, tones.woodMid), startY = lipTipY - archLift * 0.35f, endY = g.hingeY),
    )

    val innerLidPath =
      acquireChestPathB().apply {
        moveTo(g.hingeLeftX + g.tileW * 0.03f, g.hingeY - g.tileH * 0.01f)
        lineTo(frontLipXLeft + g.tileW * 0.03f, lipTipY + g.tileH * 0.03f)
        quadraticTo(
          (frontLipXLeft + frontLipXRight) * 0.5f,
          (lipTipY + swingBackY) * 0.5f - g.tileH * 0.03f,
          frontLipXRight - g.tileW * 0.03f,
          lipTipY + g.tileH * 0.03f,
        )
        lineTo(g.hingeRightX - g.tileW * 0.03f, g.hingeY - g.tileH * 0.01f)
        close()
      }
    drawPath(path = innerLidPath, color = tones.liningColor)

    drawPath(path = backLidShell, color = tones.metalMid, style = Stroke(width = 2.2f))
    drawLine(
      color = tones.metalHi,
      start = Offset(frontLipXLeft, lipTipY + g.tileH * 0.02f),
      end = Offset(frontLipXRight, lipTipY + g.tileH * 0.02f),
      strokeWidth = 2.2f,
    )

    val claspCx = (frontLipXLeft + frontLipXRight) * 0.5f
    drawRoundRect(
      color = tones.metalMid,
      topLeft = Offset(claspCx - g.tileW * 0.045f, lipTipY - g.tileH * 0.025f),
      size = Size(g.tileW * 0.09f, g.tileH * 0.055f),
      cornerRadius = CornerRadius(2f, 2f),
    )
    drawCircle(tones.metalHi, radius = 1.6f, center = Offset(claspCx, lipTipY))
  }
  return theta to frontLipY
}

internal fun DrawScope.drawChestLockAndSparkles(
  g: ChestGeometry,
  palette: ChestPalette,
  tones: ChestTones,
  rarity: ChestRarity,
  theta: Float,
  frontLipY: Float,
  clampedOpen: Float,
  openedIdle: Boolean,
  isSealed: Boolean,
  isHighlighted: Boolean,
  pulseAlpha: Float,
  particlePhase: Float,
  tone: (Color) -> Color,
) {
  val lockCx = (g.frontLeft + g.frontRight) * 0.5f
  val lockPlateW = g.tileW * 0.16f
  val lockPlateH = g.tileH * 0.15f
  val lockPlateTop = g.seamY + g.tileH * 0.01f

  drawRoundRect(
    color = tones.metalDark,
    topLeft = Offset(lockCx - lockPlateW * 0.5f - 1f, lockPlateTop - 1f),
    size = Size(lockPlateW + 2f, lockPlateH + 2f),
    cornerRadius = CornerRadius(4f, 4f),
  )
  drawRoundRect(
    brush = Brush.verticalGradient(listOf(tones.metalHi, tones.metalMid, tones.metalDark), lockPlateTop, lockPlateTop + lockPlateH),
    topLeft = Offset(lockCx - lockPlateW * 0.5f, lockPlateTop),
    size = Size(lockPlateW, lockPlateH),
    cornerRadius = CornerRadius(3.5f, 3.5f),
  )
  drawCircle(
    color = Color(0xFF0F172A),
    radius = g.tileW * 0.023f,
    center = Offset(lockCx, lockPlateTop + lockPlateH * 0.55f),
  )
  drawRect(
    color = Color(0xFF0F172A),
    topLeft = Offset(lockCx - g.tileW * 0.012f, lockPlateTop + lockPlateH * 0.56f),
    size = Size(g.tileW * 0.024f, lockPlateH * 0.30f),
  )

  if (theta < 0.78f) {
    val haspY = frontLipY + g.tileH * 0.008f
    val haspH = g.tileH * 0.075f
    drawRoundRect(
      color = tones.metalHi,
      topLeft = Offset(lockCx - lockPlateW * 0.38f, haspY),
      size = Size(lockPlateW * 0.76f, haspH),
      cornerRadius = CornerRadius(3f, 3f),
    )
    drawCircle(
      color = if (isSealed) Color(0xFFEF4444) else tone(palette.lockGem),
      radius = g.tileW * 0.032f,
      center = Offset(lockCx, haspY + haspH * 0.52f),
    )
    if (!openedIdle) {
      drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = g.tileW * 0.011f,
        center = Offset(lockCx - g.tileW * 0.010f, haspY + haspH * 0.42f),
      )
    }
  }

  if (isSealed && !openedIdle && clampedOpen < 0.05f) {
    val sealColor = Color(0xFFEF4444).copy(alpha = 0.75f * pulseAlpha)
    drawLine(
      color = sealColor,
      start = Offset(g.frontLeft + g.tileW * 0.04f, g.seamY + g.boxH * 0.16f),
      end = Offset(g.frontRight - g.tileW * 0.04f, g.seamY + g.boxH * 0.44f),
      strokeWidth = 2.4f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = sealColor,
      start = Offset(g.frontRight - g.tileW * 0.04f, g.seamY + g.boxH * 0.16f),
      end = Offset(g.frontLeft + g.tileW * 0.04f, g.seamY + g.boxH * 0.44f),
      strokeWidth = 2.4f,
      cap = StrokeCap.Round,
    )
  }

  if (!openedIdle) {
    val cx = (g.frontLeft + g.sideRight) * 0.50f
    if (clampedOpen > 0.15f) {
      val burstT = ((clampedOpen - 0.15f) / 0.85f).coerceIn(0f, 1f)
      val fade = (1f - (burstT * 0.65f)).coerceIn(0.25f, 1f)
      val angles = listOf(-2.45f, -2.05f, -1.72f, -1.35f, -0.95f, -0.62f, -2.75f, -0.35f)
      angles.forEachIndexed { idx, ang ->
        val dist = g.tileW * (0.14f + burstT * (0.44f + (idx % 3) * 0.14f))
        val px = cx + cos(ang.toDouble()).toFloat() * dist
        val py = (g.seamY - g.tileH * 0.06f) + sin(ang.toDouble()).toFloat() * dist - g.tileH * burstT * 0.16f
        val pColor = if (idx % 2 == 0) palette.sparkleColor else palette.auraGlow
        val pSize = g.tileW * (0.046f - burstT * 0.018f).coerceAtLeast(0.02f)
        drawSparkleStar(center = Offset(px, py), radius = pSize, color = pColor.copy(alpha = fade))
      }
    } else if (!isSealed && (rarity != ChestRarity.COMMON || isHighlighted)) {
      val glintAngle = particlePhase * 2f * PI.toFloat()
      val glint1X = cx + cos(glintAngle) * g.tileW * 0.34f
      val glint1Y = g.seamY - g.tileH * 0.24f + sin(glintAngle * 2f) * g.tileH * 0.08f
      drawSparkleStar(
        center = Offset(glint1X, glint1Y),
        radius = g.tileW * 0.042f,
        color = palette.sparkleColor.copy(alpha = 0.80f * pulseAlpha),
      )
      if (rarity == ChestRarity.EPIC || rarity == ChestRarity.LEGENDARY) {
        val glint2X = cx - cos(glintAngle + 1.8f) * g.tileW * 0.30f
        val glint2Y = g.seamY - g.tileH * 0.34f - sin(glintAngle) * g.tileH * 0.07f
        drawSparkleStar(
          center = Offset(glint2X, glint2Y),
          radius = g.tileW * 0.036f,
          color = palette.auraGlow.copy(alpha = 0.72f * pulseAlpha),
        )
      }
    }
  }

  if (isHighlighted && !openedIdle && clampedOpen < 0.08f) {
    val indicatorColor = if (isSealed) Color(0xFFF87171) else palette.auraGlow
    val cx = (g.frontLeft + g.frontRight) * 0.50f
    val floatY = g.top - g.tileH * 0.10f - pulseAlpha * g.tileH * 0.06f
    val diamond =
      acquireChestPathA().apply {
        moveTo(cx, floatY - g.tileH * 0.07f)
        lineTo(cx + g.tileW * 0.08f, floatY)
        lineTo(cx, floatY + g.tileH * 0.07f)
        lineTo(cx - g.tileW * 0.08f, floatY)
        close()
      }
    drawPath(diamond, color = indicatorColor.copy(alpha = 0.92f))
    drawPath(diamond, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.6f))
  }
}
