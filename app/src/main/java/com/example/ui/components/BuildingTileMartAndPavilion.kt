package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky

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

  drawRect(Color.Black.copy(alpha = 0.20f), Offset(wallLeft, eaveY), Size(wallRight - wallLeft, tileH * 0.05f))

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

  val cx = (wallLeft + wallRight) / 2f
  val crestY = (roofTopY + eaveY) * 0.50f
  drawCircle(Color.White, tileW * 0.105f, Offset(cx, crestY))
  drawCircle(EmeraldMeadow.copy(alpha = 0.72f + 0.25f * pulseAlpha), tileW * 0.082f, Offset(cx, crestY))
  drawLine(Color.White, Offset(cx - tileW * 0.048f, crestY), Offset(cx + tileW * 0.048f, crestY), 2.8f)
  drawLine(Color.White, Offset(cx, crestY - tileH * 0.048f), Offset(cx, crestY + tileH * 0.048f), 2.8f)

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
  drawRect(Color(0xFFE2E8F0), Offset(wallLeft + tileW * 0.06f, eaveY), Size(tileW * 0.055f, foundationTop - eaveY))
  drawRect(Color(0xFFE2E8F0), Offset(wallRight - tileW * 0.115f, eaveY), Size(tileW * 0.055f, foundationTop - eaveY))
  drawYardBush(wallLeft + tileW * 0.03f, baseBottom, tileW * 0.075f, EmeraldMeadow)
  drawYardBush(wallRight - tileW * 0.03f, baseBottom, tileW * 0.075f, EmeraldMeadow)
}
