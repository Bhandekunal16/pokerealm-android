package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.domain.model.ChestRarity

private val chestScratchPathA: ThreadLocal<Path> = ThreadLocal.withInitial { Path() }
private val chestScratchPathB: ThreadLocal<Path> = ThreadLocal.withInitial { Path() }

internal fun acquireChestPathA(): Path = (chestScratchPathA.get() ?: Path()).apply { rewind() }
internal fun acquireChestPathB(): Path = (chestScratchPathB.get() ?: Path()).apply { rewind() }

data class ChestPalette(
  val woodLight: Color,
  val woodMid: Color,
  val woodDark: Color,
  val woodGrain: Color,
  val metalHighlight: Color,
  val metalMid: Color,
  val metalDark: Color,
  val interiorLining: Color,
  val interiorGlow: Color,
  val lockGem: Color,
  val auraGlow: Color,
  val beamColor: Color,
  val sparkleColor: Color,
)

fun chestPaletteForRarity(rarity: ChestRarity): ChestPalette =
  when (rarity) {
    ChestRarity.COMMON ->
      ChestPalette(
        woodLight = Color(0xFFB77239),
        woodMid = Color(0xFF8C5123),
        woodDark = Color(0xFF5D3314),
        woodGrain = Color(0xFF47240C),
        metalHighlight = Color(0xFFE2E8F0),
        metalMid = Color(0xFF94A3B8),
        metalDark = Color(0xFF475569),
        interiorLining = Color(0xFF451A03),
        interiorGlow = Color(0xFFFBBF24),
        lockGem = Color(0xFFF59E0B),
        auraGlow = Color(0xFFFBBF24),
        beamColor = Color(0xFFFDE68A),
        sparkleColor = Color(0xFFFEF3C7),
      )
    ChestRarity.RARE ->
      ChestPalette(
        woodLight = Color(0xFFA2492A),
        woodMid = Color(0xFF7B311A),
        woodDark = Color(0xFF4F1D0E),
        woodGrain = Color(0xFF391207),
        metalHighlight = Color(0xFFFEF08A),
        metalMid = Color(0xFFF59E0B),
        metalDark = Color(0xFF92400E),
        interiorLining = Color(0xFF1E3A8A),
        interiorGlow = Color(0xFF60A5FA),
        lockGem = Color(0xFF38BDF8),
        auraGlow = Color(0xFFFBBF24),
        beamColor = Color(0xFFFEF08A),
        sparkleColor = Color(0xFF93C5FD),
      )
    ChestRarity.EPIC ->
      ChestPalette(
        woodLight = Color(0xFF683B8E),
        woodMid = Color(0xFF492469),
        woodDark = Color(0xFF2B1342),
        woodGrain = Color(0xFF1C0A2E),
        metalHighlight = Color(0xFFEDE9FE),
        metalMid = Color(0xFFA855F7),
        metalDark = Color(0xFF581C87),
        interiorLining = Color(0xFF3B0764),
        interiorGlow = Color(0xFFE879F9),
        lockGem = Color(0xFFC084FC),
        auraGlow = Color(0xFFA855F7),
        beamColor = Color(0xFFF0ABFC),
        sparkleColor = Color(0xFFE9D5FF),
      )
    ChestRarity.LEGENDARY ->
      ChestPalette(
        woodLight = Color(0xFFC98718),
        woodMid = Color(0xFF975C0C),
        woodDark = Color(0xFF633A05),
        woodGrain = Color(0xFF472802),
        metalHighlight = Color(0xFFFEF9C3),
        metalMid = Color(0xFFFACC15),
        metalDark = Color(0xFFB45309),
        interiorLining = Color(0xFF7F1D1D),
        interiorGlow = Color(0xFFFEF08A),
        lockGem = Color(0xFFF43F5E),
        auraGlow = Color(0xFFFACC15),
        beamColor = Color(0xFFFEF9C3),
        sparkleColor = Color(0xFFFDE047),
      )
  }

/**
 * Pass-1 ground plinth, soft ambient occlusion shadow, and rarity floor aura for Adventure Chests
 * so every chest sits solidly anchored on the terrain without floating.
 */
fun DrawScope.drawChestGroundBase(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  rarity: ChestRarity,
  opened: Boolean,
  isSealed: Boolean,
  isHighlighted: Boolean,
  pulseAlpha: Float,
) {
  val palette = chestPaletteForRarity(rarity)
  val cx = left + tileW * 0.50f
  val baseCenterY = top + tileH * 0.72f

  drawOval(
    color = Color.Black.copy(alpha = 0.28f),
    topLeft = Offset(left + tileW * 0.14f, top + tileH * 0.58f),
    size = Size(tileW * 0.78f, tileH * 0.30f),
  )

  drawOval(
    color = Color.Black.copy(alpha = 0.44f),
    topLeft = Offset(left + tileW * 0.15f, top + tileH * 0.62f),
    size = Size(tileW * 0.70f, tileH * 0.22f),
  )

  if (!opened) {
    val auraAlpha =
      when {
        isSealed -> 0.14f * pulseAlpha
        isHighlighted -> 0.38f * pulseAlpha
        rarity == ChestRarity.LEGENDARY -> 0.34f * pulseAlpha
        rarity == ChestRarity.EPIC -> 0.28f * pulseAlpha
        rarity == ChestRarity.RARE -> 0.20f * pulseAlpha
        else -> 0.12f * pulseAlpha
      }
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(palette.auraGlow.copy(alpha = auraAlpha), Color.Transparent),
          center = Offset(cx, baseCenterY - tileH * 0.08f),
          radius = tileW * 0.58f,
        ),
      radius = tileW * 0.58f,
      center = Offset(cx, baseCenterY - tileH * 0.08f),
    )
  }
}

internal fun DrawScope.drawSparkleStar(
  center: Offset,
  radius: Float,
  color: Color,
) {
  val inner = radius * 0.32f
  val star =
    acquireChestPathA().apply {
      moveTo(center.x, center.y - radius)
      lineTo(center.x + inner, center.y - inner)
      lineTo(center.x + radius, center.y)
      lineTo(center.x + inner, center.y + inner)
      lineTo(center.x, center.y + radius)
      lineTo(center.x - inner, center.y + inner)
      lineTo(center.x - radius, center.y)
      lineTo(center.x - inner, center.y - inner)
      close()
    }
  drawPath(star, color = color)
}
