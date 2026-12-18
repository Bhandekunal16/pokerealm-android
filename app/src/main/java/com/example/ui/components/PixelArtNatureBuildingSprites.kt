package com.example.ui.components

import androidx.compose.ui.graphics.ImageBitmap

internal fun buildHousePixelSprite(night: Boolean): ImageBitmap {
  val c = PixelCanvas(36, 40)
  val roofDark = 0xFF7F1D1D.toInt()
  val roofMid = 0xFFB91C1C.toInt()
  val roofLight = 0xFFDC2626.toInt()
  val roofHi = 0xFFEF4444.toInt()
  val wallShadow = 0xFFCDBEA7.toInt()
  val wallMid = 0xFFF1E6D2.toInt()
  val wallHi = 0xFFFFF8EC.toInt()
  val timber = 0xFF5C3A21.toInt()
  val winGlow = if (night) 0xFFFDE047.toInt() else 0xFF7DD3FC.toInt()
  val winPane = if (night) 0xFFF59E0B.toInt() else 0xFF38BDF8.toInt()

  c.fillRect(24, 3, 5, 10, 0xFF64748B.toInt())
  c.fillRect(24, 3, 2, 10, 0xFF94A3B8.toInt())
  c.drawHLine(23, 29, 3, 0xFFCBD5E1.toInt())

  for (row in 0..13) {
    val y = 6 + row
    val inset = ((13 - row) * 0.45f).toInt()
    val x0 = 2 + inset
    val x1 = 33 - inset
    for (x in x0..x1) {
      val shingle = ((x + (row % 2) * 2) % 4 == 0)
      val col = when {
        row <= 2 -> roofHi
        row == 13 -> roofDark
        shingle -> roofDark
        row % 3 == 0 -> roofLight
        else -> roofMid
      }
      c.set(x, y, col)
    }
  }
  c.drawHLine(8, 27, 6, 0xFFFCA5A5.toInt())
  c.fillRect(4, 20, 28, 16, wallMid)
  c.fillRect(4, 20, 28, 2, wallShadow)
  c.fillRect(4, 22, 4, 14, wallHi)
  c.drawVLine(4, 20, 35, timber)
  c.drawVLine(31, 20, 35, timber)
  c.fillRect(4, 34, 28, 2, 0xFF64748B.toInt())
  c.fillRect(15, 25, 6, 11, timber)
  c.fillRect(16, 26, 4, 9, 0xFF8C5729.toInt())
  c.set(19, 30, 0xFFFDE047.toInt())
  for (wx in listOf(7, 23)) {
    c.fillRect(wx, 24, 6, 6, timber)
    c.fillRect(wx + 1, 25, 4, 4, winPane)
    c.fillRect(wx + 1, 25, 2, 2, winGlow)
    c.drawVLine(wx + 3, 25, 28, timber)
    c.drawHLine(wx + 1, wx + 4, 27, timber)
    c.fillRect(wx, 30, 6, 2, 0xFF78350F.toInt())
    c.set(wx + 1, 29, 0xFF22C55E.toInt())
    c.set(wx + 2, 29, 0xFFF472B6.toInt())
    c.set(wx + 4, 29, 0xFFFDE047.toInt())
  }
  c.applyOutline(0xFF1F1612.toInt())
  c.drawShadowEllipse(18f, 37.5f, 15.5f, 2.4f, 0x52000000)
  return c.toImageBitmap()
}

internal fun buildMartPixelSprite(night: Boolean): ImageBitmap {
  val c = PixelCanvas(36, 40)
  val roofDark = 0xFF1E3A8A.toInt()
  val roofMid = 0xFF1D4ED8.toInt()
  val roofLight = 0xFF3B82F6.toInt()
  val wall = 0xFFF1F5F9.toInt()
  val wallShade = 0xFFCBD5E1.toInt()
  val winGlow = if (night) 0xFFFEF08A.toInt() else 0xFFBAE6FD.toInt()
  val winPane = if (night) 0xFFFBBF24.toInt() else 0xFF38BDF8.toInt()

  for (row in 0..12) {
    val y = 6 + row
    val inset = if (row < 3) 3 - row else 0
    for (x in (2 + inset)..(33 - inset)) {
      val col = when {
        row == 0 -> 0xFF93C5FD.toInt()
        row <= 3 -> roofLight
        row == 12 -> roofDark
        (x % 5 == 0) -> roofDark
        else -> roofMid
      }
      c.set(x, y, col)
    }
  }
  c.fillRect(10, 10, 16, 5, 0xFFF8FAFC.toInt())
  c.drawHLine(11, 24, 12, 0xFF1D4ED8.toInt())
  c.set(13, 11, 0xFF1D4ED8.toInt())
  c.set(16, 11, 0xFF1D4ED8.toInt())
  c.set(19, 11, 0xFF1D4ED8.toInt())
  c.set(22, 11, 0xFF1D4ED8.toInt())

  c.fillRect(4, 19, 28, 17, wall)
  for (x in 3..32) {
    val stripe = ((x / 3) % 2 == 0)
    c.drawVLine(x, 19, 22, if (stripe) 0xFF2563EB.toInt() else 0xFFF8FAFC.toInt())
  }
  c.fillRect(4, 23, 28, 1, wallShade)
  c.fillRect(4, 34, 28, 2, 0xFF64748B.toInt())
  c.fillRect(14, 25, 8, 11, 0xFF1E293B.toInt())
  c.fillRect(15, 26, 6, 9, winPane)
  c.fillRect(15, 26, 2, 4, winGlow)
  c.drawVLine(18, 26, 34, 0xFF1E293B.toInt())
  for (wx in listOf(6, 24)) {
    c.fillRect(wx, 25, 6, 6, 0xFF334155.toInt())
    c.fillRect(wx + 1, 26, 4, 4, winPane)
    c.drawHLine(wx + 1, wx + 4, 26, winGlow)
  }
  c.applyOutline(0xFF0F172A.toInt())
  c.drawShadowEllipse(18f, 37.5f, 15.5f, 2.4f, 0x52000000)
  return c.toImageBitmap()
}

internal fun buildHealingCenterPixelSprite(night: Boolean): ImageBitmap {
  val c = PixelCanvas(36, 40)
  val roofDark = 0xFF881337.toInt()
  val roofMid = 0xFFE11D48.toInt()
  val roofLight = 0xFFFB7185.toInt()
  val wall = 0xFFFFF1F2.toInt()
  val winGlow = if (night) 0xFFFEF08A.toInt() else 0xFFA7F3D0.toInt()
  val winPane = if (night) 0xFFF59E0B.toInt() else 0xFF34D399.toInt()

  for (row in 0..13) {
    val y = 5 + row
    val inset = when {
      row == 0 -> 6
      row == 1 -> 4
      row == 2 -> 2
      row == 3 -> 1
      else -> 0
    }
    for (x in (2 + inset)..(33 - inset)) {
      val col = when {
        row <= 2 -> roofLight
        row == 13 -> roofDark
        row == 7 -> 0xFFFDA4AF.toInt()
        else -> roofMid
      }
      c.set(x, y, col)
    }
  }
  c.fillEllipse(18f, 11.5f, 4.5f, 4.5f, 0xFFFFFFFF.toInt())
  c.drawHLine(14, 22, 11, 0xFF1E293B.toInt())
  c.fillRect(17, 10, 2, 3, 0xFFE11D48.toInt())

  c.fillRect(4, 19, 28, 17, wall)
  c.fillRect(4, 19, 28, 2, 0xFFFECDD3.toInt())
  c.fillRect(4, 34, 28, 2, 0xFF64748B.toInt())
  c.fillRect(13, 23, 10, 13, 0xFFE11D48.toInt())
  c.fillRect(15, 25, 6, 11, 0xFF1E293B.toInt())
  c.fillRect(16, 26, 4, 9, winPane)
  c.fillRect(16, 26, 2, 3, winGlow)
  for (wx in listOf(6, 24)) {
    c.fillRect(wx, 24, 5, 6, 0xFF881337.toInt())
    c.fillRect(wx + 1, 25, 3, 4, winPane)
    c.set(wx + 1, 25, winGlow)
  }
  c.applyOutline(0xFF1E1318.toInt())
  c.drawShadowEllipse(18f, 37.5f, 15.5f, 2.4f, 0x52000000)
  return c.toImageBitmap()
}
