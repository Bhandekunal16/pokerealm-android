package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws realistic biome-specific trees with cast ground shadows, flared roots, textured bark,
 * multi-lobed organic canopies, and directional sunlit shading.
 */
fun DrawScope.drawRealisticTree(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  tileX: Int,
  tileY: Int,
  biome: NatureBiome,
  windSway: Float,
) {
  val seed = tileHash(tileX, tileY)
  val swayOffset = windSway * cos((seed % 60) * 0.1f) * tileW * 0.018f

  when (biome) {
    NatureBiome.COASTAL_PALM -> drawPalmTree(left, top, tileW, tileH, seed, swayOffset)
    NatureBiome.ALPINE_MOUNTAIN -> drawPineTree(left, top, tileW, tileH, seed, swayOffset)
    NatureBiome.MYSTIC_RUINS -> drawBroadleafTree(left, top, tileW, tileH, seed, swayOffset, isMystic = true, isVolcanic = false)
    NatureBiome.CAVE_GLOW -> drawBroadleafTree(left, top, tileW, tileH, seed, swayOffset, isMystic = true, isVolcanic = false)
    NatureBiome.EMBER_VOLCANIC -> drawBroadleafTree(left, top, tileW, tileH, seed, swayOffset, isMystic = false, isVolcanic = true)
    NatureBiome.LUSH_FOREST -> drawBroadleafTree(left, top, tileW, tileH, seed, swayOffset, isMystic = false, isVolcanic = false)
  }
}

private fun DrawScope.drawBroadleafTree(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  seed: Int,
  swayOffset: Float,
  isMystic: Boolean,
  isVolcanic: Boolean,
) {
  val cx = left + tileW * 0.50f
  val sizeScale = 0.94f + (seed % 3) * 0.04f

  val (canopyShadow, canopyMid, canopyLight, speckColor) =
    when {
      isVolcanic ->
        TreePalette(Color(0xFF3B1D1A), Color(0xFF7C2D12), Color(0xFFD97706), Color(0xFFFBBF24))
      isMystic ->
        TreePalette(Color(0xFF133A3E), Color(0xFF1E6B64), Color(0xFF34D399), Color(0xFFC084FC))
      else ->
        TreePalette(Color(0xFF0F3D24), Color(0xFF1B6E3F), Color(0xFF4ADE80), Color(0xFFFEF08A))
    }

  val barkDark = if (isMystic) Color(0xFF3D313B) else Color(0xFF4A2C18)
  val barkMid = if (isMystic) Color(0xFF5B4A57) else Color(0xFF6E4326)
  val barkHighlight = if (isMystic) Color(0xFF7C6A77) else Color(0xFF8F5C38)

  drawOval(
    color = Color.Black.copy(alpha = 0.30f),
    topLeft = Offset(left + tileW * 0.16f, top + tileH * 0.72f),
    size = Size(tileW * 0.74f, tileH * 0.22f),
  )

  val trunkPath =
    acquireNaturePathA().apply {
      moveTo(cx - tileW * 0.15f, top + tileH * 0.87f)
      quadraticTo(cx - tileW * 0.08f, top + tileH * 0.76f, cx - tileW * 0.075f, top + tileH * 0.50f)
      lineTo(cx + tileW * 0.075f, top + tileH * 0.50f)
      quadraticTo(cx + tileW * 0.08f, top + tileH * 0.76f, cx + tileW * 0.15f, top + tileH * 0.87f)
      quadraticTo(cx, top + tileH * 0.90f, cx - tileW * 0.15f, top + tileH * 0.87f)
      close()
    }
  drawPath(
    path = trunkPath,
    brush =
      Brush.horizontalGradient(
        colors = listOf(barkHighlight, barkMid, barkDark),
        startX = cx - tileW * 0.15f,
        endX = cx + tileW * 0.15f,
      ),
  )
  drawLine(
    color = barkDark.copy(alpha = 0.55f),
    start = Offset(cx + tileW * 0.015f, top + tileH * 0.62f),
    end = Offset(cx + tileW * 0.025f, top + tileH * 0.83f),
    strokeWidth = (tileW * 0.024f).coerceAtLeast(1.4f),
  )

  val crownCx = cx + swayOffset
  CANOPY_BACK_LOBES.forEach { lobe ->
    drawCircle(
      color = canopyShadow,
      radius = tileW * lobe.radiusFraction * sizeScale,
      center = Offset(crownCx + tileW * lobe.offsetX, top + tileH * lobe.offsetY),
    )
  }
  CANOPY_MID_LOBES.forEach { lobe ->
    drawCircle(
      color = canopyMid,
      radius = tileW * lobe.radiusFraction * sizeScale,
      center = Offset(crownCx + tileW * lobe.offsetX, top + tileH * lobe.offsetY),
    )
  }
  CANOPY_LIGHT_LOBES.forEach { lobe ->
    drawCircle(
      color = canopyLight.copy(alpha = 0.85f),
      radius = tileW * lobe.radiusFraction * sizeScale,
      center = Offset(crownCx + tileW * lobe.offsetX, top + tileH * lobe.offsetY),
    )
  }

  if (seed % 2 == 0) {
    drawCircle(
      color = speckColor.copy(alpha = 0.85f),
      radius = tileW * 0.032f,
      center = Offset(crownCx - tileW * 0.14f, top + tileH * 0.34f),
    )
    drawCircle(
      color = speckColor.copy(alpha = 0.80f),
      radius = tileW * 0.028f,
      center = Offset(crownCx + tileW * 0.12f, top + tileH * 0.29f),
    )
  }
}

private fun DrawScope.drawPineTree(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  seed: Int,
  swayOffset: Float,
) {
  val cx = left + tileW * 0.50f
  val tipSway = swayOffset * 1.15f

  drawOval(
    color = Color.Black.copy(alpha = 0.28f),
    topLeft = Offset(left + tileW * 0.18f, top + tileH * 0.74f),
    size = Size(tileW * 0.70f, tileH * 0.20f),
  )

  drawRect(
    brush =
      Brush.horizontalGradient(
        colors = listOf(Color(0xFF784B2A), Color(0xFF422714)),
        startX = cx - tileW * 0.08f,
        endX = cx + tileW * 0.08f,
      ),
    topLeft = Offset(cx - tileW * 0.075f, top + tileH * 0.66f),
    size = Size(tileW * 0.15f, tileH * 0.22f),
  )

  drawPineTier(
    apexX = cx + tipSway * 0.4f,
    apexY = top + tileH * 0.36f,
    baseY = top + tileH * 0.73f,
    halfSpan = tileW * 0.39f,
    shadowColor = Color(0xFF0E3A2F),
    midColor = Color(0xFF165B49),
    highlightColor = Color(0xFF2DD4BF).copy(alpha = 0.42f),
  )
  drawPineTier(
    apexX = cx + tipSway * 0.7f,
    apexY = top + tileH * 0.21f,
    baseY = top + tileH * 0.54f,
    halfSpan = tileW * 0.32f,
    shadowColor = Color(0xFF114436),
    midColor = Color(0xFF1B725B),
    highlightColor = Color(0xFF5EEAD4).copy(alpha = 0.48f),
  )
  drawPineTier(
    apexX = cx + tipSway,
    apexY = top + tileH * 0.07f,
    baseY = top + tileH * 0.36f,
    halfSpan = tileW * 0.23f,
    shadowColor = Color(0xFF134E3D),
    midColor = Color(0xFF228B6E),
    highlightColor = if (seed % 3 == 0) Color(0xFFE0F2FE).copy(alpha = 0.65f) else Color(0xFF86EFAC).copy(alpha = 0.55f),
  )
}

private fun DrawScope.drawPineTier(
  apexX: Float,
  apexY: Float,
  baseY: Float,
  halfSpan: Float,
  shadowColor: Color,
  midColor: Color,
  highlightColor: Color,
) {
  val height = baseY - apexY
  val tierPath =
    acquireNaturePathA().apply {
      moveTo(apexX, apexY)
      quadraticTo(apexX + halfSpan * 0.45f, apexY + height * 0.55f, apexX + halfSpan, baseY)
      quadraticTo(apexX + halfSpan * 0.45f, baseY - height * 0.08f, apexX, baseY + height * 0.05f)
      quadraticTo(apexX - halfSpan * 0.45f, baseY - height * 0.08f, apexX - halfSpan, baseY)
      quadraticTo(apexX - halfSpan * 0.45f, apexY + height * 0.55f, apexX, apexY)
      close()
    }
  drawPath(
    path = tierPath,
    brush =
      Brush.horizontalGradient(
        colors = listOf(midColor, shadowColor),
        startX = apexX - halfSpan,
        endX = apexX + halfSpan,
      ),
  )

  val leftHighlight =
    acquireNaturePathB().apply {
      moveTo(apexX, apexY)
      quadraticTo(apexX - halfSpan * 0.42f, apexY + height * 0.52f, apexX - halfSpan * 0.86f, baseY - height * 0.05f)
      quadraticTo(apexX - halfSpan * 0.30f, baseY - height * 0.16f, apexX, baseY - height * 0.10f)
      close()
    }
  drawPath(path = leftHighlight, color = highlightColor)
}

private fun DrawScope.drawPalmTree(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  seed: Int,
  swayOffset: Float,
) {
  val leanSign = if (seed % 2 == 0) 1f else -1f
  val baseCx = left + tileW * 0.48f
  val crownX = left + tileW * (0.50f + leanSign * 0.08f) + swayOffset
  val crownY = top + tileH * 0.32f

  drawOval(
    color = Color(0xFF785A28).copy(alpha = 0.28f),
    topLeft = Offset(left + tileW * 0.18f, top + tileH * 0.74f),
    size = Size(tileW * 0.72f, tileH * 0.19f),
  )

  val trunkPath =
    acquireNaturePathA().apply {
      moveTo(baseCx - tileW * 0.085f, top + tileH * 0.87f)
      quadraticTo(baseCx + leanSign * tileW * 0.02f, top + tileH * 0.58f, crownX - tileW * 0.045f, crownY)
      lineTo(crownX + tileW * 0.045f, crownY)
      quadraticTo(baseCx + leanSign * tileW * 0.09f, top + tileH * 0.58f, baseCx + tileW * 0.085f, top + tileH * 0.87f)
      close()
    }
  drawPath(
    path = trunkPath,
    brush =
      Brush.verticalGradient(
        colors = listOf(Color(0xFFA16207), Color(0xFF78350F)),
        startY = crownY,
        endY = top + tileH * 0.87f,
      ),
  )

  PALM_FROND_ANGLES.forEachIndexed { idx, deg ->
    val rad = deg * (PI / 180.0).toFloat()
    val length = tileW * (if (idx % 2 == 0) 0.38f else 0.33f)
    val endX = crownX + cos(rad) * length
    val endY = crownY + sin(rad) * length * 0.78f + tileH * 0.08f
    val ctrlX = (crownX + endX) / 2f
    val ctrlY = minOf(crownY, endY) - tileH * 0.10f
    val perpX = -sin(rad) * tileW * 0.065f
    val perpY = cos(rad) * tileH * 0.065f

    val frondPath =
      acquireNaturePathB().apply {
        moveTo(crownX, crownY)
        quadraticTo(ctrlX + perpX, ctrlY + perpY, endX, endY)
        quadraticTo(ctrlX - perpX * 0.6f, ctrlY - perpY * 0.6f, crownX, crownY)
        close()
      }
    drawPath(
      path = frondPath,
      color = if (idx < 3) Color(0xFF4ADE80) else Color(0xFF16A34A),
    )
  }

  drawCircle(color = Color(0xFF5C3A21), radius = tileW * 0.048f, center = Offset(crownX - tileW * 0.04f, crownY + tileH * 0.04f))
  drawCircle(color = Color(0xFF452814), radius = tileW * 0.046f, center = Offset(crownX + tileW * 0.045f, crownY + tileH * 0.05f))
}

private data class CanopyLobeSpec(
  val offsetX: Float,
  val offsetY: Float,
  val radiusFraction: Float,
)

private val CANOPY_BACK_LOBES =
  arrayOf(
    CanopyLobeSpec(-0.23f, 0.44f, 0.23f),
    CanopyLobeSpec(0.23f, 0.44f, 0.23f),
    CanopyLobeSpec(-0.14f, 0.28f, 0.25f),
    CanopyLobeSpec(0.15f, 0.29f, 0.24f),
    CanopyLobeSpec(0.00f, 0.21f, 0.25f),
    CanopyLobeSpec(0.00f, 0.48f, 0.25f),
  )

private val CANOPY_MID_LOBES =
  arrayOf(
    CanopyLobeSpec(-0.18f, 0.40f, 0.19f),
    CanopyLobeSpec(0.17f, 0.39f, 0.18f),
    CanopyLobeSpec(-0.08f, 0.25f, 0.22f),
    CanopyLobeSpec(0.10f, 0.27f, 0.20f),
    CanopyLobeSpec(0.00f, 0.38f, 0.21f),
  )

private val CANOPY_LIGHT_LOBES =
  arrayOf(
    CanopyLobeSpec(-0.12f, 0.23f, 0.14f),
    CanopyLobeSpec(0.03f, 0.19f, 0.13f),
    CanopyLobeSpec(-0.18f, 0.35f, 0.11f),
    CanopyLobeSpec(-0.02f, 0.31f, 0.12f),
  )

private val PALM_FROND_ANGLES = floatArrayOf(-150f, -110f, -45f, -5f, 35f, 155f)

private data class TreePalette(
  val shadow: Color,
  val mid: Color,
  val light: Color,
  val speck: Color,
)
