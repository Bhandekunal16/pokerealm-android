package com.example.ui.components

import androidx.compose.ui.graphics.ImageBitmap
import kotlin.math.abs

/**
 * Split 2.5D tree sprite: [full] renders in the Y-sorted object layer (Layer 5), while
 * [canopyTop] contains only the overhanging upper crown rows so Layer 7 overlaps sprites walking
 * behind the tree.
 */
data class TreeSprite(
  val full: ImageBitmap,
  val canopyTop: ImageBitmap,
)

internal data class FoliageRamp(
  val outline: Int,
  val deep: Int,
  val dark: Int,
  val mid: Int,
  val light: Int,
  val highlight: Int,
)

internal data class BiomePropsPalette(
  val pine: FoliageRamp,
  val frond: FoliageRamp,
  val oak: FoliageRamp,
  val meadow: FoliageRamp,
  val barkOutline: Int,
  val barkDark: Int,
  val barkMid: Int,
  val barkLight: Int,
  val tuftDark: Int,
  val tuftMid: Int,
  val tuftLight: Int,
  val rockOutline: Int,
  val rockShadow: Int,
  val rockMid: Int,
  val rockLight: Int,
  val rockHighlight: Int,
)

internal fun propsPaletteFor(biome: NatureBiome): BiomePropsPalette =
  when (biome) {
    NatureBiome.LUSH_FOREST ->
      BiomePropsPalette(
        pine = FoliageRamp(0xFF0D2322.toInt(), 0xFF103B37.toInt(), 0xFF14594C.toInt(), 0xFF1B7B5C.toInt(), 0xFF2FA36A.toInt(), 0xFF62C97D.toInt()),
        frond = FoliageRamp(0xFF0E291C.toInt(), 0xFF144E32.toInt(), 0xFF197542.toInt(), 0xFF22A04E.toInt(), 0xFF3EC65B.toInt(), 0xFF84E57A.toInt()),
        oak = FoliageRamp(0xFF122817.toInt(), 0xFF1D4F24.toInt(), 0xFF2A732E.toInt(), 0xFF3E9C39.toInt(), 0xFF66C445.toInt(), 0xFFA4E560.toInt()),
        meadow = FoliageRamp(0xFF1F2D12.toInt(), 0xFF3A571A.toInt(), 0xFF567D22.toInt(), 0xFF79A82C.toInt(), 0xFFA1CC3D.toInt(), 0xFFD0EA63.toInt()),
        barkOutline = 0xFF24140B.toInt(),
        barkDark = 0xFF4B2B17.toInt(),
        barkMid = 0xFF754726.toInt(),
        barkLight = 0xFFA66C3E.toInt(),
        tuftDark = 0xFF1E5727.toInt(),
        tuftMid = 0xFF378D3B.toInt(),
        tuftLight = 0xFF6BC753.toInt(),
        rockOutline = 0xFF2A241E.toInt(),
        rockShadow = 0xFF6D6153.toInt(),
        rockMid = 0xFF9E8E7B.toInt(),
        rockLight = 0xFFD4C5AF.toInt(),
        rockHighlight = 0xFFF2E9D8.toInt(),
      )
    NatureBiome.COASTAL_PALM ->
      BiomePropsPalette(
        pine = FoliageRamp(0xFF0B2B2B.toInt(), 0xFF11524B.toInt(), 0xFF157A67.toInt(), 0xFF1EA37E.toInt(), 0xFF42C994.toInt(), 0xFF8BE8BA.toInt()),
        frond = FoliageRamp(0xFF10301C.toInt(), 0xFF1B5E31.toInt(), 0xFF248A3E.toInt(), 0xFF34B84A.toInt(), 0xFF68DB5E.toInt(), 0xFFB2F288.toInt()),
        oak = FoliageRamp(0xFF173018.toInt(), 0xFF285E25.toInt(), 0xFF3C8A31.toInt(), 0xFF58B83D.toInt(), 0xFF88DB52.toInt(), 0xFFC5F27E.toInt()),
        meadow = FoliageRamp(0xFF263314.toInt(), 0xFF4B6B1E.toInt(), 0xFF6F9628.toInt(), 0xFF9AC435.toInt(), 0xFFC2E352.toInt(), 0xFFE6F786.toInt()),
        barkOutline = 0xFF2E1B0E.toInt(),
        barkDark = 0xFF613B20.toInt(),
        barkMid = 0xFF945E35.toInt(),
        barkLight = 0xFFC48A58.toInt(),
        tuftDark = 0xFF236E38.toInt(),
        tuftMid = 0xFF42A852.toInt(),
        tuftLight = 0xFF84DC74.toInt(),
        rockOutline = 0xFF2B2823.toInt(),
        rockShadow = 0xFF7A7162.toInt(),
        rockMid = 0xFFB0A38D.toInt(),
        rockLight = 0xFFE0D4BE.toInt(),
        rockHighlight = 0xFFF7F0E1.toInt(),
      )
    NatureBiome.ALPINE_MOUNTAIN ->
      BiomePropsPalette(
        pine = FoliageRamp(0xFF0E1F29.toInt(), 0xFF183A47.toInt(), 0xFF215A66.toInt(), 0xFF2F7E85.toInt(), 0xFF53A8A8.toInt(), 0xFFD9F2F7.toInt()),
        frond = FoliageRamp(0xFF122626.toInt(), 0xFF1E4740.toInt(), 0xFF2A695A.toInt(), 0xFF3B8F74.toInt(), 0xFF64B894.toInt(), 0xFFE2F5F0.toInt()),
        oak = FoliageRamp(0xFF1B2B22.toInt(), 0xFF2F523A.toInt(), 0xFF42754E.toInt(), 0xFF5B9966.toInt(), 0xFF85C28A.toInt(), 0xFFCCEDD0.toInt()),
        meadow = FoliageRamp(0xFF243020.toInt(), 0xFF415932.toInt(), 0xFF5E7D44.toInt(), 0xFF7FA359.toInt(), 0xFFA6C979.toInt(), 0xFFDCEBC2.toInt()),
        barkOutline = 0xFF1F1612.toInt(),
        barkDark = 0xFF423027.toInt(),
        barkMid = 0xFF694D3E.toInt(),
        barkLight = 0xFF947360.toInt(),
        tuftDark = 0xFF2A5942.toInt(),
        tuftMid = 0xFF458262.toInt(),
        tuftLight = 0xFF79B893.toInt(),
        rockOutline = 0xFF1D222B.toInt(),
        rockShadow = 0xFF4B5563.toInt(),
        rockMid = 0xFF788496.toInt(),
        rockLight = 0xFFCBD5E1.toInt(),
        rockHighlight = 0xFFF1F5F9.toInt(),
      )
    NatureBiome.MYSTIC_RUINS ->
      BiomePropsPalette(
        pine = FoliageRamp(0xFF16162E.toInt(), 0xFF253259.toInt(), 0xFF2B5278.toInt(), 0xFF347C96.toInt(), 0xFF54B0B8.toInt(), 0xFFA3E8E5.toInt()),
        frond = FoliageRamp(0xFF1C1733.toInt(), 0xFF372C66.toInt(), 0xFF51438F.toInt(), 0xFF6E5EB8.toInt(), 0xFF9988E0.toInt(), 0xFFD0C4FA.toInt()),
        oak = FoliageRamp(0xFF142826.toInt(), 0xFF204D46.toInt(), 0xFF2D7364.toInt(), 0xFF409E84.toInt(), 0xFF6BC9A8.toInt(), 0xFFB3F0D6.toInt()),
        meadow = FoliageRamp(0xFF212438.toInt(), 0xFF3E456B.toInt(), 0xFF576496.toInt(), 0xFF7486BF.toInt(), 0xFF9EB3E3.toInt(), 0xFFD4E0FA.toInt()),
        barkOutline = 0xFF1C1726.toInt(),
        barkDark = 0xFF3D334D.toInt(),
        barkMid = 0xFF635478.toInt(),
        barkLight = 0xFF8E7DA6.toInt(),
        tuftDark = 0xFF20544A.toInt(),
        tuftMid = 0xFF368572.toInt(),
        tuftLight = 0xFF6EC2A8.toInt(),
        rockOutline = 0xFF211E29.toInt(),
        rockShadow = 0xFF575061.toInt(),
        rockMid = 0xFF877D8F.toInt(),
        rockLight = 0xFFC4BAC4.toInt(),
        rockHighlight = 0xFFEAE3E8.toInt(),
      )
    NatureBiome.CAVE_GLOW ->
      BiomePropsPalette(
        pine = FoliageRamp(0xFF0E1324.toInt(), 0xFF1B2B4A.toInt(), 0xFF224B73.toInt(), 0xFF28749E.toInt(), 0xFF3CB0D4.toInt(), 0xFF8CEBFF.toInt()),
        frond = FoliageRamp(0xFF17122B.toInt(), 0xFF2F2359.toInt(), 0xFF493887.toInt(), 0xFF6B53B8.toInt(), 0xFF9B82E6.toInt(), 0xFFD7C8FF.toInt()),
        oak = FoliageRamp(0xFF102026.toInt(), 0xFF1B4047.toInt(), 0xFF266669.toInt(), 0xFF35918C.toInt(), 0xFF5AC4B6.toInt(), 0xFFA6F2E4.toInt()),
        meadow = FoliageRamp(0xFF171B2E.toInt(), 0xFF2B3559.toInt(), 0xFF3F5182.toInt(), 0xFF5A72B0.toInt(), 0xFF84A0DB.toInt(), 0xFFC7D9FA.toInt()),
        barkOutline = 0xFF121420.toInt(),
        barkDark = 0xFF2B2F45.toInt(),
        barkMid = 0xFF474D6E.toInt(),
        barkLight = 0xFF6C749E.toInt(),
        tuftDark = 0xFF1B444D.toInt(),
        tuftMid = 0xFF2C757C.toInt(),
        tuftLight = 0xFF5EC2C4.toInt(),
        rockOutline = 0xFF11131F.toInt(),
        rockShadow = 0xFF2E3347.toInt(),
        rockMid = 0xFF4F5773.toInt(),
        rockLight = 0xFF818BA8.toInt(),
        rockHighlight = 0xFFB8C2DB.toInt(),
      )
    NatureBiome.EMBER_VOLCANIC ->
      BiomePropsPalette(
        pine = FoliageRamp(0xFF24100C.toInt(), 0xFF4F1D14.toInt(), 0xFF822D17.toInt(), 0xFFBA4918.toInt(), 0xFFE67E22.toInt(), 0xFFFDE047.toInt()),
        frond = FoliageRamp(0xFF261210.toInt(), 0xFF592218.toInt(), 0xFF94361C.toInt(), 0xFFCC5520.toInt(), 0xFFF59E0B.toInt(), 0xFFFEF08A.toInt()),
        oak = FoliageRamp(0xFF24140D.toInt(), 0xFF4A2817.toInt(), 0xFF783E1C.toInt(), 0xFFA85A22.toInt(), 0xFFD9872B.toInt(), 0xFFFCD34D.toInt()),
        meadow = FoliageRamp(0xFF26180E.toInt(), 0xFF543518.toInt(), 0xFF855520.toInt(), 0xFFB87B28.toInt(), 0xFFE6AB3C.toInt(), 0xFFFEF08A.toInt()),
        barkOutline = 0xFF1C0D0A.toInt(),
        barkDark = 0xFF381C16.toInt(),
        barkMid = 0xFF592E23.toInt(),
        barkLight = 0xFF824938.toInt(),
        tuftDark = 0xFF4D2314.toInt(),
        tuftMid = 0xFF853C19.toInt(),
        tuftLight = 0xFFD47A2A.toInt(),
        rockOutline = 0xFF1A0E0C.toInt(),
        rockShadow = 0xFF3B2420.toInt(),
        rockMid = 0xFF613E36.toInt(),
        rockLight = 0xFF916457.toInt(),
        rockHighlight = 0xFFC79583.toInt(),
      )
  }

internal fun splitTree(c: PixelCanvas): TreeSprite {
  val top = PixelCanvas(PixelArtNaturePropsAtlas.TREE_W, PixelArtNaturePropsAtlas.TREE_H)
  for (y in 0 until PixelArtNaturePropsAtlas.TREE_CANOPY_SPLIT_Y) {
    for (x in 0 until PixelArtNaturePropsAtlas.TREE_W) {
      top.set(x, y, c.get(x, y))
    }
  }
  return TreeSprite(full = c.toImageBitmap(), canopyTop = top.toImageBitmap())
}

internal fun drawGrassCollar(c: PixelCanvas, cx: Int, baseY: Int, halfW: Int, p: BiomePropsPalette, seed: Int) {
  for (x in (cx - halfW)..(cx + halfW)) {
    val h = pixelHash(x, baseY, seed)
    val edgeDist = abs(x - cx).toFloat() / halfW.coerceAtLeast(1)
    if (edgeDist > 0.92f && h % 2 == 0) continue
    val bladeH = when {
      edgeDist > 0.72f -> 1 + (h % 2)
      else -> 2 + (h % 3)
    }
    c.set(x, baseY + 1, p.tuftDark)
    for (i in 0 until bladeH) {
      val color = when {
        i == bladeH - 1 && h % 3 != 0 -> p.tuftLight
        i == 0 -> p.tuftDark
        else -> p.tuftMid
      }
      c.set(x, baseY - i, color)
    }
  }
}

internal fun drawTrunkWithRoots(
  c: PixelCanvas,
  cx: Int,
  topY: Int,
  baseY: Int,
  halfW: Int,
  p: BiomePropsPalette,
  curveX: Int = 0,
) {
  for (y in topY..baseY) {
    val t = (y - topY).toFloat() / (baseY - topY).coerceAtLeast(1)
    val xOff = (curveX * (1f - t)).toInt()
    val w = halfW + if (t > 0.65f) ((t - 0.65f) * 8f).toInt() else 0
    for (x in (cx + xOff - w)..(cx + xOff + w)) {
      val rel = x - (cx + xOff)
      val col = when {
        rel <= -w -> p.barkOutline
        rel >= w -> p.barkOutline
        rel < 0 -> p.barkLight
        rel == 0 -> p.barkMid
        else -> p.barkDark
      }
      c.set(x, y, col)
    }
  }
  c.drawHLine(cx - halfW - 3, cx - halfW - 1, baseY, p.barkMid)
  c.set(cx - halfW - 4, baseY + 1, p.barkDark)
  c.drawHLine(cx + halfW + 1, cx + halfW + 3, baseY, p.barkDark)
  c.set(cx + halfW + 4, baseY + 1, p.barkOutline)
  c.set(cx - 1, baseY + 1, p.barkLight)
  c.set(cx + 1, baseY + 1, p.barkDark)
}

internal fun paintLeafCluster(
  c: PixelCanvas,
  cx: Float,
  cy: Float,
  rx: Float,
  ry: Float,
  r: FoliageRamp,
  seed: Int,
) {
  val minX = (cx - rx - 1f).toInt().coerceAtLeast(1)
  val maxX = (cx + rx + 1f).toInt().coerceAtMost(c.width - 2)
  val minY = (cy - ry - 1f).toInt().coerceAtLeast(1)
  val maxY = (cy + ry + 1f).toInt().coerceAtMost(c.height - 2)
  for (y in minY..maxY) {
    val dy = (y + 0.5f - cy) / ry
    for (x in minX..maxX) {
      val dx = (x + 0.5f - cx) / rx
      val d2 = dx * dx + dy * dy
      val h = pixelHash(x, y, seed)
      val edgeJitter = ((h % 10) - 5) * 0.032f
      if (d2 + edgeJitter <= 1f) {
        val shade = dy * 0.62f + dx * 0.34f + ((h % 7) - 3) * 0.09f
        val col = when {
          shade < -0.52f -> r.highlight
          shade < -0.18f -> r.light
          shade < 0.22f -> r.mid
          shade < 0.56f -> r.dark
          else -> r.deep
        }
        c.set(x, y, col)
      }
    }
  }
}
