package com.example.ui.components

import androidx.compose.ui.graphics.ImageBitmap

internal fun buildMovableBoulder(): ImageBitmap {
  val c = PixelCanvas(24, 24)
  val outline = 0xFF211C18.toInt()
  val shadow = 0xFF574C42.toInt()
  val mid = 0xFF8C7B6B.toInt()
  val light = 0xFFC7B6A3.toInt()
  val hi = 0xFFEDE2D5.toInt()
  c.fillEllipse(12f, 12.5f, 8.2f, 7.4f, mid)
  c.fillEllipse(10.5f, 10.2f, 5.8f, 4.8f, light)
  c.fillEllipse(9.2f, 8.5f, 3.0f, 2.2f, hi)
  c.drawHLine(6, 17, 16, shadow)
  c.drawHLine(7, 16, 17, shadow)
  val rune = 0xFFF59E0B.toInt()
  c.drawHLine(10, 14, 12, rune)
  c.drawVLine(12, 10, 14, rune)
  c.applyOutline(outline)
  c.drawShadowEllipse(12f, 20.5f, 8.8f, 2.2f, 0x52000000)
  return c.toImageBitmap()
}

internal fun buildBoulderSocketSolved(): ImageBitmap {
  val c = PixelCanvas(20, 20)
  c.fillEllipse(10f, 11f, 7.5f, 5.5f, 0xFF14532D.toInt())
  c.fillEllipse(10f, 10.5f, 5.5f, 3.8f, 0xFF22C55E.toInt())
  c.fillEllipse(10f, 10.5f, 3.0f, 2.0f, 0xFFBBF7D0.toInt())
  c.applyOutline(0xFF052E16.toInt())
  return c.toImageBitmap()
}

/** Mossy stone statue / Legendary Altar (28x32 px). */
internal fun buildShrineStatue(active: Boolean): ImageBitmap {
  val c = PixelCanvas(28, 32)
  val outline = 0xFF211C18.toInt()
  val stoneDark = 0xFF6B5F4E.toInt()
  val stoneMid = 0xFF9C8D73.toInt()
  val stoneLight = 0xFFD9CAAE.toInt()
  val stoneHi = 0xFFF5EBD6.toInt()
  c.fillEllipse(14f, 25f, 10.5f, 4.2f, stoneDark)
  c.fillEllipse(14f, 23.8f, 9.2f, 3.4f, stoneMid)
  c.fillEllipse(14f, 22.8f, 7.6f, 2.6f, stoneLight)
  c.fillRect(9, 13, 10, 10, stoneMid)
  c.fillRect(10, 13, 5, 9, stoneLight)
  c.fillRect(5, 14, 4, 6, stoneLight)
  c.fillRect(19, 14, 4, 6, stoneDark)
  c.fillEllipse(14f, 9.5f, 4.2f, 4.2f, stoneLight)
  c.fillEllipse(13f, 8.2f, 2.4f, 2.2f, stoneHi)
  c.set(12, 10, outline)
  c.set(16, 10, outline)
  val gemOuter = if (active) 0xFFDC2626.toInt() else 0xFF475569.toInt()
  val gemInner = if (active) 0xFFFDE047.toInt() else 0xFF94A3B8.toInt()
  c.fillRect(12, 15, 4, 4, gemOuter)
  c.fillRect(13, 16, 2, 2, gemInner)
  if (active) {
    c.set(14, 2, 0xFFFDE047.toInt())
    c.set(11, 3, 0xFFFBBF24.toInt())
    c.set(17, 3, 0xFFFBBF24.toInt())
  }
  val lush = propsPaletteFor(NatureBiome.LUSH_FOREST)
  paintLeafCluster(c, 18.5f, 9f, 2.8f, 2.5f, lush.frond, seed = 91)
  c.set(8, 20, lush.tuftMid)
  c.set(9, 19, lush.tuftLight)
  c.set(20, 20, lush.tuftDark)
  c.applyOutline(outline)
  drawGrassCollar(c, 14, 28, 10, lush, seed = 92)
  c.drawShadowEllipse(14f, 29.2f, 11.5f, 2.5f, 0x4A000000)
  return c.toImageBitmap()
}

internal fun buildPortal(frame: Int, violet: Boolean): ImageBitmap {
  val c = PixelCanvas(24, 24)
  val ringDark = if (violet) 0xFF3B0764.toInt() else 0xFF78350F.toInt()
  val ringMid = if (violet) 0xFF7E22CE.toInt() else 0xFFD97706.toInt()
  val swirlA = if (violet) 0xFFA855F7.toInt() else 0xFFFBBF24.toInt()
  val swirlB = if (violet) 0xFFE9D5FF.toInt() else 0xFFFEF9C3.toInt()
  val stone = 0xFF94A3B8.toInt()
  val stoneDark = 0xFF475569.toInt()

  c.fillEllipse(12f, 12.5f, 9.5f, 9.5f, stoneDark)
  c.fillEllipse(11.6f, 11.8f, 8.6f, 8.6f, stone)
  c.fillEllipse(12f, 12.2f, 6.8f, 6.8f, ringDark)
  c.fillEllipse(12f, 12.2f, 5.2f + (frame % 2) * 0.4f, 5.2f, ringMid)
  c.fillEllipse(12f + (frame - 1) * 0.7f, 12f, 3.4f, 3.4f, swirlA)
  c.fillEllipse(12f, 12f, 1.8f, 1.8f, swirlB)
  val sparks = listOf(
    Pair(8 + frame * 2, 7),
    Pair(16 - frame * 2, 17),
    Pair(7, 15 - frame * 2),
    Pair(17, 9 + frame * 2),
  )
  for ((sx, sy) in sparks) c.set(sx, sy, swirlB)
  c.applyOutline(0xFF14121D.toInt())
  c.drawShadowEllipse(12f, 21.5f, 8.5f, 2.0f, 0x48000000)
  return c.toImageBitmap()
}

internal fun buildLockedPortal(): ImageBitmap {
  val c = PixelCanvas(24, 24)
  c.fillEllipse(12f, 12.5f, 9.2f, 9.2f, 0xFF334155.toInt())
  c.fillEllipse(11.6f, 11.8f, 8.2f, 8.2f, 0xFF64748B.toInt())
  c.fillEllipse(12f, 12.2f, 6.2f, 6.2f, 0xFF1E293B.toInt())
  c.drawHLine(10, 14, 9, 0xFFFDE047.toInt())
  c.drawVLine(10, 9, 12, 0xFFFDE047.toInt())
  c.drawVLine(14, 9, 12, 0xFFFDE047.toInt())
  c.fillRect(9, 12, 7, 5, 0xFFF59E0B.toInt())
  c.set(12, 14, 0xFF1E293B.toInt())
  c.set(12, 15, 0xFF1E293B.toInt())
  c.applyOutline(0xFF0F172A.toInt())
  c.drawShadowEllipse(12f, 21.5f, 8.0f, 1.8f, 0x44000000)
  return c.toImageBitmap()
}

internal fun buildSignpost(): ImageBitmap {
  val c = PixelCanvas(20, 24)
  val postDark = 0xFF5C3A21.toInt()
  val postLight = 0xFF8C5A34.toInt()
  val boardLight = 0xFFD9A066.toInt()
  val boardMid = 0xFFB87B43.toInt()
  val boardDark = 0xFF8C5729.toInt()
  c.fillRect(8, 12, 4, 9, postDark)
  c.fillRect(9, 12, 1, 9, postLight)
  c.fillRect(3, 4, 14, 9, boardMid)
  c.drawHLine(3, 16, 4, boardLight)
  c.drawHLine(3, 16, 5, boardLight)
  c.drawHLine(3, 16, 12, boardDark)
  c.drawHLine(5, 14, 7, 0xFF4A2A12.toInt())
  c.drawHLine(5, 12, 9, 0xFF4A2A12.toInt())
  c.drawHLine(5, 10, 11, 0xFF4A2A12.toInt())
  c.set(4, 4, 0xFF4ADE80.toInt())
  c.set(5, 4, 0xFF22C55E.toInt())
  c.applyOutline(0xFF24140B.toInt())
  val lush = propsPaletteFor(NatureBiome.LUSH_FOREST)
  drawGrassCollar(c, 10, 21, 4, lush, seed = 95)
  c.drawShadowEllipse(10f, 22f, 5.5f, 1.6f, 0x44000000)
  return c.toImageBitmap()
}

internal fun buildSwitchPedestal(activated: Boolean): ImageBitmap {
  val c = PixelCanvas(20, 20)
  c.fillRect(4, 11, 12, 6, 0xFF475569.toInt())
  c.fillRect(5, 10, 10, 4, 0xFF94A3B8.toInt())
  c.drawHLine(5, 14, 10, 0xFFCBD5E1.toInt())
  val outer = if (activated) 0xFF16A34A.toInt() else 0xFF2563EB.toInt()
  val inner = if (activated) 0xFF86EFAC.toInt() else 0xFF93C5FD.toInt()
  c.fillEllipse(10f, 8f, 4.2f, 4.2f, outer)
  c.fillEllipse(9.2f, 7f, 2.2f, 2.2f, inner)
  c.applyOutline(0xFF0F172A.toInt())
  c.drawShadowEllipse(10f, 17.5f, 6.5f, 1.6f, 0x44000000)
  return c.toImageBitmap()
}

internal fun buildCheckpointObelisk(): ImageBitmap {
  val c = PixelCanvas(20, 24)
  c.fillRect(5, 17, 10, 4, 0xFF475569.toInt())
  c.fillRect(6, 16, 8, 2, 0xFF94A3B8.toInt())
  c.fillRect(7, 7, 6, 10, 0xFF0284C7.toInt())
  c.fillRect(8, 5, 4, 11, 0xFF38BDF8.toInt())
  c.fillRect(9, 3, 2, 10, 0xFFBAE6FD.toInt())
  c.set(9, 2, 0xFFF0F9FF.toInt())
  c.applyOutline(0xFF082F49.toInt())
  c.drawShadowEllipse(10f, 21.5f, 6.0f, 1.8f, 0x44000000)
  return c.toImageBitmap()
}

internal fun buildLockedDoor(open: Boolean): ImageBitmap {
  val c = PixelCanvas(24, 24)
  c.fillRect(3, 3, 18, 18, 0xFF475569.toInt())
  c.fillRect(4, 3, 16, 4, 0xFF94A3B8.toInt())
  if (open) {
    c.fillRect(7, 7, 10, 14, 0xFF064E3B.toInt())
    c.fillRect(9, 9, 6, 11, 0xFF10B981.toInt())
  } else {
    c.fillRect(6, 7, 12, 14, 0xFF78350F.toInt())
    c.fillRect(7, 8, 4, 12, 0xFF92400E.toInt())
    c.drawHLine(6, 17, 10, 0xFF1E293B.toInt())
    c.drawHLine(6, 17, 17, 0xFF1E293B.toInt())
    c.fillRect(10, 12, 4, 4, 0xFFF59E0B.toInt())
    c.set(12, 13, 0xFF1E293B.toInt())
    c.set(12, 14, 0xFF1E293B.toInt())
  }
  c.applyOutline(0xFF0F172A.toInt())
  return c.toImageBitmap()
}

internal fun buildLavaRock(frame: Int): ImageBitmap {
  val c = PixelCanvas(24, 24)
  c.fillEllipse(12f, 12.5f, 9.2f, 8.2f, 0xFF291714.toInt())
  c.fillEllipse(11f, 11f, 7.4f, 6.2f, 0xFF45241E.toInt())
  val magma = if (frame == 0) 0xFFF97316.toInt() else 0xFFEF4444.toInt()
  val core = if (frame == 0) 0xFFFDE047.toInt() else 0xFFFDBA74.toInt()
  c.drawHLine(7, 15, 11, magma)
  c.drawHLine(9, 13, 11, core)
  c.drawVLine(12, 7, 16, magma)
  c.drawVLine(12, 10, 13, core)
  c.set(15, 14, magma)
  c.set(8, 15, magma)
  c.applyOutline(0xFF140908.toInt())
  c.drawShadowEllipse(12f, 20.5f, 9.0f, 2.2f, 0x52000000)
  return c.toImageBitmap()
}
