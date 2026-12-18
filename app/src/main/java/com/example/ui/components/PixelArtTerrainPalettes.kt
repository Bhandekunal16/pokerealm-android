package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs

/**
 * Low-level pixel buffer helper for crafting authentic, dark-outlined 16-bit pixel-art sprites
 * baked once into cached [ImageBitmap]s and rendered with nearest-neighbor [FilterQuality.None].
 */
internal class PixelCanvas(val width: Int, val height: Int) {
  private val pixels = IntArray(width * height)

  fun set(x: Int, y: Int, argb: Int) {
    if (x in 0 until width && y in 0 until height) {
      pixels[y * width + x] = argb
    }
  }

  fun set(x: Int, y: Int, color: Color) = set(x, y, color.toArgb())

  fun get(x: Int, y: Int): Int =
    if (x in 0 until width && y in 0 until height) pixels[y * width + x] else 0

  fun isOpaque(x: Int, y: Int): Boolean = (get(x, y) ushr 24) > 0x20

  fun fill(argb: Int) {
    pixels.fill(argb)
  }

  fun fillRect(x0: Int, y0: Int, w: Int, h: Int, argb: Int) {
    val xStart = x0.coerceAtLeast(0)
    val yStart = y0.coerceAtLeast(0)
    val xEnd = (x0 + w).coerceAtMost(width)
    val yEnd = (y0 + h).coerceAtMost(height)
    for (y in yStart until yEnd) {
      val row = y * width
      for (x in xStart until xEnd) {
        pixels[row + x] = argb
      }
    }
  }

  fun fillEllipse(cx: Float, cy: Float, rx: Float, ry: Float, argb: Int) {
    val minX = (cx - rx - 1f).toInt().coerceAtLeast(0)
    val maxX = (cx + rx + 1f).toInt().coerceAtMost(width - 1)
    val minY = (cy - ry - 1f).toInt().coerceAtLeast(0)
    val maxY = (cy + ry + 1f).toInt().coerceAtMost(height - 1)
    for (y in minY..maxY) {
      val dy = (y + 0.5f - cy) / ry
      val dy2 = dy * dy
      for (x in minX..maxX) {
        val dx = (x + 0.5f - cx) / rx
        if (dx * dx + dy2 <= 1f) {
          pixels[y * width + x] = argb
        }
      }
    }
  }

  fun drawHLine(x0: Int, x1: Int, y: Int, argb: Int) {
    if (y !in 0 until height) return
    val a = minOf(x0, x1).coerceAtLeast(0)
    val b = maxOf(x0, x1).coerceAtMost(width - 1)
    for (x in a..b) pixels[y * width + x] = argb
  }

  fun drawVLine(x: Int, y0: Int, y1: Int, argb: Int) {
    if (x !in 0 until width) return
    val a = minOf(y0, y1).coerceAtLeast(0)
    val b = maxOf(y0, y1).coerceAtMost(height - 1)
    for (y in a..b) pixels[y * width + x] = argb
  }

  /** Adds a crisp 1-pixel 4-connected dark pixel-art outline around all opaque pixels. */
  fun applyOutline(outlineArgb: Int) {
    val copy = pixels.copyOf()
    for (y in 0 until height) {
      for (x in 0 until width) {
        if ((copy[y * width + x] ushr 24) > 0x20) continue
        val adj =
          (x > 0 && (copy[y * width + (x - 1)] ushr 24) > 0x20) ||
            (x + 1 < width && (copy[y * width + (x + 1)] ushr 24) > 0x20) ||
            (y > 0 && (copy[(y - 1) * width + x] ushr 24) > 0x20) ||
            (y + 1 < height && (copy[(y + 1) * width + x] ushr 24) > 0x20)
        if (adj) {
          pixels[y * width + x] = outlineArgb
        }
      }
    }
  }

  /** Blends semi-transparent shadow pixels only onto transparent background slots. */
  fun drawShadowEllipse(cx: Float, cy: Float, rx: Float, ry: Float, shadowArgb: Int) {
    val minX = (cx - rx - 1f).toInt().coerceAtLeast(0)
    val maxX = (cx + rx + 1f).toInt().coerceAtMost(width - 1)
    val minY = (cy - ry - 1f).toInt().coerceAtLeast(0)
    val maxY = (cy + ry + 1f).toInt().coerceAtMost(height - 1)
    for (y in minY..maxY) {
      val dy = (y + 0.5f - cy) / ry
      for (x in minX..maxX) {
        val dx = (x + 0.5f - cx) / rx
        if (dx * dx + dy * dy <= 1f && (pixels[y * width + x] ushr 24) == 0) {
          pixels[y * width + x] = shadowArgb
        }
      }
    }
  }

  fun toImageBitmap(): ImageBitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, width, 0, 0, width, height)
    return bmp.asImageBitmap()
  }
}

internal fun pixelHash(x: Int, y: Int, seed: Int = 0): Int {
  var h = x * 374761393 + y * 668265263 + seed * 1442695041
  h = (h xor (h ushr 13)) * 1274126177
  return abs(h xor (h ushr 16))
}

data class BiomeTerrainPalette(
  val grassDeep: Int,
  val grassMid: Int,
  val grassBright: Int,
  val grassHighlight: Int,
  val grassShadow: Int,
  val pathBorder: Int,
  val pathDark: Int,
  val pathMid: Int,
  val pathLight: Int,
  val pathHighlight: Int,
  val tallGrassOutline: Int,
  val tallGrassDeep: Int,
  val tallGrassMid: Int,
  val tallGrassLight: Int,
  val tallGrassTip: Int,
  val blossomA: Int,
  val blossomB: Int,
  val waterDeep: Int,
  val waterMid: Int,
  val waterLight: Int,
  val waterFoam: Int,
  val bankDark: Int,
  val bankLight: Int,
)

internal fun terrainPaletteFor(biome: NatureBiome): BiomeTerrainPalette =
  when (biome) {
    NatureBiome.LUSH_FOREST ->
      BiomeTerrainPalette(
        grassDeep = 0xFF2F7D3B.toInt(),
        grassMid = 0xFF3E9444.toInt(),
        grassBright = 0xFF52AC4D.toInt(),
        grassHighlight = 0xFF72C65B.toInt(),
        grassShadow = 0xFF225C2D.toInt(),
        pathBorder = 0xFF59412A.toInt(),
        pathDark = 0xFFA68153.toInt(),
        pathMid = 0xFFC59F6B.toInt(),
        pathLight = 0xFFD9B882.toInt(),
        pathHighlight = 0xFFE9CFA0.toInt(),
        tallGrassOutline = 0xFF103018.toInt(),
        tallGrassDeep = 0xFF1B5B2A.toInt(),
        tallGrassMid = 0xFF2B843A.toInt(),
        tallGrassLight = 0xFF47B349.toInt(),
        tallGrassTip = 0xFF8BE05C.toInt(),
        blossomA = 0xFFFEF08A.toInt(),
        blossomB = 0xFFF8FAFC.toInt(),
        waterDeep = 0xFF1B5E8A.toInt(),
        waterMid = 0xFF287DB3.toInt(),
        waterLight = 0xFF4DA6D6.toInt(),
        waterFoam = 0xFFB8ECFF.toInt(),
        bankDark = 0xFF4F3B26.toInt(),
        bankLight = 0xFF8C6D46.toInt(),
      )
    NatureBiome.COASTAL_PALM ->
      BiomeTerrainPalette(
        grassDeep = 0xFF338547.toInt(),
        grassMid = 0xFF449E52.toInt(),
        grassBright = 0xFF5FB85C.toInt(),
        grassHighlight = 0xFF84D46E.toInt(),
        grassShadow = 0xFF236135.toInt(),
        pathBorder = 0xFF8C734B.toInt(),
        pathDark = 0xFFCBB17E.toInt(),
        pathMid = 0xFFE2CA96.toInt(),
        pathLight = 0xFFF0DCB0.toInt(),
        pathHighlight = 0xFFFBF0CE.toInt(),
        tallGrassOutline = 0xFF123620.toInt(),
        tallGrassDeep = 0xFF1F6936.toInt(),
        tallGrassMid = 0xFF329947.toInt(),
        tallGrassLight = 0xFF58C75A.toInt(),
        tallGrassTip = 0xFFB0EE70.toInt(),
        blossomA = 0xFFFDE047.toInt(),
        blossomB = 0xFFFB7185.toInt(),
        waterDeep = 0xFF0E6BA8.toInt(),
        waterMid = 0xFF1C92C7.toInt(),
        waterLight = 0xFF4CC3E6.toInt(),
        waterFoam = 0xFFD9FAFF.toInt(),
        bankDark = 0xFF9E8458.toInt(),
        bankLight = 0xFFD9C18E.toInt(),
      )
    NatureBiome.ALPINE_MOUNTAIN ->
      BiomeTerrainPalette(
        grassDeep = 0xFF2F695E.toInt(),
        grassMid = 0xFF3E7F70.toInt(),
        grassBright = 0xFF549984.toInt(),
        grassHighlight = 0xFF72B59D.toInt(),
        grassShadow = 0xFF214D45.toInt(),
        pathBorder = 0xFF3A4452.toInt(),
        pathDark = 0xFF6B7787.toInt(),
        pathMid = 0xFF8794A4.toInt(),
        pathLight = 0xFFA2AFBF.toInt(),
        pathHighlight = 0xFFBEC8D6.toInt(),
        tallGrassOutline = 0xFF102A28.toInt(),
        tallGrassDeep = 0xFF1D4F49.toInt(),
        tallGrassMid = 0xFF2E786E.toInt(),
        tallGrassLight = 0xFF4DA696.toInt(),
        tallGrassTip = 0xFF8CE0CE.toInt(),
        blossomA = 0xFFE0F2FE.toInt(),
        blossomB = 0xFFBAE6FD.toInt(),
        waterDeep = 0xFF1E4C73.toInt(),
        waterMid = 0xFF2D6D9E.toInt(),
        waterLight = 0xFF5898C7.toInt(),
        waterFoam = 0xFFD0EEFF.toInt(),
        bankDark = 0xFF3C4654.toInt(),
        bankLight = 0xFF6D7A8A.toInt(),
      )
    NatureBiome.MYSTIC_RUINS ->
      BiomeTerrainPalette(
        grassDeep = 0xFF2E6150.toInt(),
        grassMid = 0xFF3A755E.toInt(),
        grassBright = 0xFF4C8E70.toInt(),
        grassHighlight = 0xFF6AA889.toInt(),
        grassShadow = 0xFF1E4539.toInt(),
        pathBorder = 0xFF3B354A.toInt(),
        pathDark = 0xFF6A617D.toInt(),
        pathMid = 0xFF847A96.toInt(),
        pathLight = 0xFF9F95B0.toInt(),
        pathHighlight = 0xFFBBB2C9.toInt(),
        tallGrassOutline = 0xFF122B26.toInt(),
        tallGrassDeep = 0xFF1D4F44.toInt(),
        tallGrassMid = 0xFF2D7D69.toInt(),
        tallGrassLight = 0xFF49AD8E.toInt(),
        tallGrassTip = 0xFF8CE6C4.toInt(),
        blossomA = 0xFFF0ABFC.toInt(),
        blossomB = 0xFFE9D5FF.toInt(),
        waterDeep = 0xFF2A3B6E.toInt(),
        waterMid = 0xFF3E5594.toInt(),
        waterLight = 0xFF6582C2.toInt(),
        waterFoam = 0xFFC8DCFF.toInt(),
        bankDark = 0xFF3D364D.toInt(),
        bankLight = 0xFF706785.toInt(),
      )
    NatureBiome.CAVE_GLOW ->
      BiomeTerrainPalette(
        grassDeep = 0xFF31354A.toInt(),
        grassMid = 0xFF3D425C.toInt(),
        grassBright = 0xFF4C5270.toInt(),
        grassHighlight = 0xFF62698A.toInt(),
        grassShadow = 0xFF212436.toInt(),
        pathBorder = 0xFF1D202E.toInt(),
        pathDark = 0xFF474C63.toInt(),
        pathMid = 0xFF5A607A.toInt(),
        pathLight = 0xFF6F7694.toInt(),
        pathHighlight = 0xFF8A91B0.toInt(),
        tallGrassOutline = 0xFF1B1433.toInt(),
        tallGrassDeep = 0xFF372863.toInt(),
        tallGrassMid = 0xFF5B3FA1.toInt(),
        tallGrassLight = 0xFF8362D6.toInt(),
        tallGrassTip = 0xFF67E8F9.toInt(),
        blossomA = 0xFF67E8F9.toInt(),
        blossomB = 0xFFC4B5FD.toInt(),
        waterDeep = 0xFF1A2D54.toInt(),
        waterMid = 0xFF25487D.toInt(),
        waterLight = 0xFF3B75A8.toInt(),
        waterFoam = 0xFF8CEBFF.toInt(),
        bankDark = 0xFF1D2030.toInt(),
        bankLight = 0xFF484E69.toInt(),
      )
    NatureBiome.EMBER_VOLCANIC ->
      BiomeTerrainPalette(
        grassDeep = 0xFF4A2B24.toInt(),
        grassMid = 0xFF5C362C.toInt(),
        grassBright = 0xFF704335.toInt(),
        grassHighlight = 0xFF8A5442.toInt(),
        grassShadow = 0xFF331C18.toInt(),
        pathBorder = 0xFF291614.toInt(),
        pathDark = 0xFF634034.toInt(),
        pathMid = 0xFF7D5344.toInt(),
        pathLight = 0xFF966755.toInt(),
        pathHighlight = 0xFFB5806B.toInt(),
        tallGrassOutline = 0xFF2B100A.toInt(),
        tallGrassDeep = 0xFF5E2414.toInt(),
        tallGrassMid = 0xFF9C4216.toInt(),
        tallGrassLight = 0xFFD97706.toInt(),
        tallGrassTip = 0xFFFDE047.toInt(),
        blossomA = 0xFFFBBF24.toInt(),
        blossomB = 0xFFFB7185.toInt(),
        waterDeep = 0xFF7C2D12.toInt(),
        waterMid = 0xFFC2410C.toInt(),
        waterLight = 0xFFF97316.toInt(),
        waterFoam = 0xFFFDE047.toInt(),
        bankDark = 0xFF291412.toInt(),
        bankLight = 0xFF572C25.toInt(),
      )
  }
