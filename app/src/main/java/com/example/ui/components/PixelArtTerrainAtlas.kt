package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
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

/**
 * Cached 16-bit pixel-art terrain atlas (grass variations, dirt/sand/cobble paths,
 * 4-frame animated water, 3-frame animated tall grass, and ground-level decorative sprites).
 * Built lazily once per [NatureBiome] to guarantee zero per-frame allocations.
 */
object PixelArtTerrainAtlas {
  const val TILE_PX = 16
  const val TALL_GRASS_PX = 20

  data class BiomeTiles(
    val grassVariants: List<ImageBitmap>, // 4 rich pixel grass variations
    val darkTurfVariants: List<ImageBitmap>, // 2 shaded forest floor variants under trees
    val pathVariants: List<ImageBitmap>, // 4 dirt/cobble walkable pathway variants
    val sandVariants: List<ImageBitmap>, // 2 warm beach/sand variants
    val waterFrames: List<ImageBitmap>, // 4 animated water ripple frames
    val tallGrassFrames: List<ImageBitmap>, // 3 wind-swaying 16-bit tall grass frames
    val palette: BiomeTerrainPalette,
  )

  private val biomeCache = mutableMapOf<NatureBiome, BiomeTiles>()

  fun forBiome(biome: NatureBiome): BiomeTiles =
    biomeCache.getOrPut(biome) { buildBiomeTiles(biome) }

  // Shared 16x16 transparent ground detail sprites (inspired by reference sheet bottom-right)
  val redMushrooms: ImageBitmap by lazy { buildRedMushrooms() }
  val brownMushrooms: ImageBitmap by lazy { buildBrownMushrooms() }
  val wildflowersYellow: ImageBitmap by lazy { buildWildflowers(0xFFFEF08A.toInt(), 0xFFF59E0B.toInt()) }
  val wildflowersWhite: ImageBitmap by lazy { buildWildflowers(0xFFF8FAFC.toInt(), 0xFFFEF08A.toInt()) }
  val wildflowersPink: ImageBitmap by lazy { buildWildflowers(0xFFF9A8D4.toInt(), 0xFFFEF08A.toInt()) }
  val lilyPadLotus: ImageBitmap by lazy { buildLilyPadLotus() }
  val lilyPadPlain: ImageBitmap by lazy { buildLilyPadPlain() }
  val cattailReeds: ImageBitmap by lazy { buildCattailReeds() }
  val mossyPebbles: ImageBitmap by lazy { buildMossyPebbles() }
  val treeStump: ImageBitmap by lazy { buildTreeStump() }
  val fallenLog: ImageBitmap by lazy { buildFallenLog() }

  private fun buildBiomeTiles(biome: NatureBiome): BiomeTiles {
    val p = terrainPaletteFor(biome)
    val grassVariants = (0 until 4).map { v -> buildGrassTile(p, v, shaded = false) }
    val darkTurfVariants = (0 until 2).map { v -> buildGrassTile(p, v + 10, shaded = true) }
    val pathVariants = (0 until 4).map { v -> buildPathTile(p, v) }
    val sandVariants = (0 until 2).map { v -> buildSandTile(v) }
    val waterFrames = (0 until 4).map { f -> buildWaterFrame(p, f) }
    val tallGrassFrames = (0 until 3).map { f -> buildTallGrassFrame(p, f) }
    return BiomeTiles(
      grassVariants = grassVariants,
      darkTurfVariants = darkTurfVariants,
      pathVariants = pathVariants,
      sandVariants = sandVariants,
      waterFrames = waterFrames,
      tallGrassFrames = tallGrassFrames,
      palette = p,
    )
  }

  private fun buildGrassTile(p: BiomeTerrainPalette, variant: Int, shaded: Boolean): ImageBitmap {
    val c = PixelCanvas(TILE_PX, TILE_PX)
    val base = if (shaded) p.grassDeep else p.grassMid
    val low = if (shaded) p.grassShadow else p.grassDeep
    val hi = if (shaded) p.grassMid else p.grassBright
    val tip = if (shaded) p.grassBright else p.grassHighlight

    c.fill(base)
    for (y in 0 until TILE_PX) {
      for (x in 0 until TILE_PX) {
        val h = pixelHash(x, y, variant * 31 + 7) % 100
        when {
          h < 18 -> c.set(x, y, low)
          h in 18..33 -> c.set(x, y, hi)
          h == 34 -> c.set(x, y, tip)
        }
      }
    }
    // Hand-placed 16-bit micro grass blade clusters (V-tufts) for organic texture
    val tuftCoords =
      when (variant % 4) {
        0 -> listOf(3 to 4, 11 to 10, 6 to 13)
        1 -> listOf(2 to 11, 9 to 3, 13 to 7)
        2 -> listOf(5 to 6, 12 to 12, 3 to 14)
        else -> listOf(7 to 9, 2 to 3, 12 to 4)
      }
    for ((tx, ty) in tuftCoords) {
      c.set(tx, ty, low)
      c.set(tx + 1, ty, low)
      c.set(tx - 1, ty - 1, hi)
      c.set(tx, ty - 1, tip)
      c.set(tx + 2, ty - 1, hi)
    }
    // Subtle soft patch on variant 2/3
    if (variant % 4 == 2 && !shaded) {
      c.fillRect(8, 3, 4, 2, p.grassBright)
      c.set(9, 2, p.grassHighlight)
    }
    return c.toImageBitmap()
  }

  private fun buildPathTile(p: BiomeTerrainPalette, variant: Int): ImageBitmap {
    val c = PixelCanvas(TILE_PX, TILE_PX)
    c.fill(p.pathMid)
    for (y in 0 until TILE_PX) {
      for (x in 0 until TILE_PX) {
        val h = pixelHash(x, y, variant * 53 + 19) % 100
        when {
          h < 16 -> c.set(x, y, p.pathDark)
          h in 16..34 -> c.set(x, y, p.pathLight)
          h in 35..38 -> c.set(x, y, p.pathHighlight)
        }
      }
    }
    // Subtle worn dirt / cobble speckles
    val pebbles =
      when (variant % 4) {
        0 -> listOf(3 to 5, 11 to 11)
        1 -> listOf(9 to 3, 4 to 12)
        2 -> listOf(6 to 8, 13 to 4)
        else -> listOf(2 to 9, 10 to 13)
      }
    for ((px, py) in pebbles) {
      c.set(px, py, p.pathHighlight)
      c.set(px + 1, py, p.pathLight)
      c.set(px, py + 1, p.pathDark)
      c.set(px + 1, py + 1, p.pathDark)
    }
    return c.toImageBitmap()
  }

  private fun buildSandTile(variant: Int): ImageBitmap {
    val c = PixelCanvas(TILE_PX, TILE_PX)
    val dark = 0xFFCDB380.toInt()
    val mid = 0xFFE3CB98.toInt()
    val light = 0xFFF2DFB4.toInt()
    val sparkle = 0xFFFCF3D6.toInt()
    c.fill(mid)
    for (y in 0 until TILE_PX) {
      for (x in 0 until TILE_PX) {
        val h = pixelHash(x, y, variant * 41 + 99) % 100
        when {
          h < 14 -> c.set(x, y, dark)
          h in 14..30 -> c.set(x, y, light)
          h == 31 -> c.set(x, y, sparkle)
        }
      }
    }
    // Gentle wind ripple across sand
    val ry = if (variant == 0) 6 else 11
    c.drawHLine(3, 8, ry, light)
    c.drawHLine(4, 9, ry + 1, dark)
    return c.toImageBitmap()
  }

  private fun buildWaterFrame(p: BiomeTerrainPalette, frame: Int): ImageBitmap {
    val c = PixelCanvas(TILE_PX, TILE_PX)
    c.fill(p.waterMid)
    // Subtle deep water horizontal bands
    for (y in 0 until TILE_PX) {
      for (x in 0 until TILE_PX) {
        val sx = (x + frame * 2) % TILE_PX
        val wave = ((sx / 4) + (y / 4)) % 2
        if (wave == 0 && (x + y) % 3 == 0) {
          c.set(x, y, p.waterDeep)
        }
      }
    }
    // Animated scrolling 16-bit specular ripple arcs
    val shift = frame * 4
    val y1 = 4
    val y2 = 11
    for (i in 0..4) {
      val x1 = (2 + i + shift) % TILE_PX
      c.set(x1, y1 + if (i == 0 || i == 4) 1 else 0, if (i in 1..3) p.waterFoam else p.waterLight)
      c.set(x1, y1 + 2, p.waterDeep)
    }
    for (i in 0..3) {
      val x2 = (9 + i + shift) % TILE_PX
      c.set(x2, y2 + if (i == 0 || i == 3) 1 else 0, if (i in 1..2) p.waterLight else p.waterFoam)
      c.set(x2, y2 + 2, p.waterDeep)
    }
    // Twinkling pixel highlight
    c.set((6 + shift) % TILE_PX, 8, p.waterFoam)
    return c.toImageBitmap()
  }

  private fun buildTallGrassFrame(p: BiomeTerrainPalette, frame: Int): ImageBitmap {
    val c = PixelCanvas(TALL_GRASS_PX, TALL_GRASS_PX)
    val sway = when (frame) {
      0 -> -1
      1 -> 0
      else -> 1
    }
    // Grounding dark-green soil shadow under tufts
    c.fillRect(2, 16, 16, 3, p.tallGrassDeep)

    // Two dense staggered rows of crisp 16-bit curved grass blades
    fun drawBlade(baseX: Int, baseY: Int, h: Int, lean: Int) {
      for (i in 0 until h) {
        val t = i.toFloat() / h.toFloat()
        val bx = (baseX + (lean + sway) * t * t * 1.4f).toInt()
        val by = baseY - i
        val col =
          when {
            i >= h - 1 -> p.tallGrassTip
            i >= h - 3 -> p.tallGrassLight
            i >= h / 2 -> p.tallGrassMid
            else -> p.tallGrassDeep
          }
        c.set(bx, by, col)
        if (i < h - 2) c.set(bx + 1, by, if (i > h / 2) p.tallGrassMid else p.tallGrassDeep)
      }
    }

    // Back row blades
    drawBlade(3, 12, 8, -1)
    drawBlade(6, 11, 9, 0)
    drawBlade(10, 12, 9, 1)
    drawBlade(13, 11, 8, 1)
    drawBlade(16, 12, 7, 1)

    // Front row thicker blades
    drawBlade(2, 17, 9, -1)
    drawBlade(5, 18, 10, -1)
    drawBlade(8, 17, 10, 0)
    drawBlade(11, 18, 10, 0)
    drawBlade(14, 17, 9, 1)
    drawBlade(17, 17, 8, 1)

    c.applyOutline(p.tallGrassOutline)
    return c.toImageBitmap()
  }

  private fun buildRedMushrooms(): ImageBitmap {
    val c = PixelCanvas(16, 16)
    val outline = 0xFF1F1614.toInt()
    val stem = 0xFFF3E7D3.toInt()
    val stemShade = 0xFFCBBBA0.toInt()
    val capDark = 0xFF991B1B.toInt()
    val capMid = 0xFFDC2626.toInt()
    val capLight = 0xFFEF4444.toInt()
    val spot = 0xFFFDF8F0.toInt()
    val grass = 0xFF2D7A36.toInt()

    // Large mushroom (left)
    c.fillRect(5, 9, 2, 4, stem)
    c.set(6, 11, stemShade)
    c.fillEllipse(5.5f, 7.5f, 3.4f, 2.3f, capMid)
    c.drawHLine(3, 8, 9, capDark)
    c.set(4, 6, capLight)
    c.set(5, 6, spot)
    c.set(3, 7, spot)
    c.set(7, 7, spot)

    // Small mushroom (right)
    c.fillRect(11, 11, 2, 2, stem)
    c.fillEllipse(11.5f, 9.8f, 2.2f, 1.5f, capMid)
    c.set(11, 9, spot)
    c.set(13, 10, capDark)

    c.applyOutline(outline)
    // Grass tuft grounding collar
    c.set(4, 13, grass)
    c.set(7, 13, grass)
    c.set(10, 13, grass)
    c.set(13, 13, grass)
    return c.toImageBitmap()
  }

  private fun buildBrownMushrooms(): ImageBitmap {
    val c = PixelCanvas(16, 16)
    val outline = 0xFF211712.toInt()
    val stem = 0xFFE6D5B8.toInt()
    val capDark = 0xFF5C3A21.toInt()
    val capMid = 0xFF8B5A36.toInt()
    val capLight = 0xFFB57C4F.toInt()
    val grass = 0xFF2D7A36.toInt()

    c.fillRect(5, 9, 2, 4, stem)
    c.fillEllipse(5.5f, 7.4f, 3.2f, 2.1f, capMid)
    c.drawHLine(3, 7, 6, capLight)
    c.drawHLine(3, 8, 9, capDark)

    c.fillRect(10, 10, 2, 3, stem)
    c.fillEllipse(11.0f, 9.2f, 2.4f, 1.6f, capMid)
    c.set(10, 8, capLight)
    c.set(12, 10, capDark)

    c.applyOutline(outline)
    c.set(4, 13, grass)
    c.set(8, 13, grass)
    c.set(12, 13, grass)
    return c.toImageBitmap()
  }

  private fun buildWildflowers(petal: Int, center: Int): ImageBitmap {
    val c = PixelCanvas(16, 16)
    val stem = 0xFF205E28.toInt()
    val leaf = 0xFF3E9C42.toInt()

    fun flower(x: Int, y: Int) {
      c.set(x, y + 2, stem)
      c.set(x - 1, y + 2, leaf)
      c.set(x, y - 1, petal)
      c.set(x, y + 1, petal)
      c.set(x - 1, y, petal)
      c.set(x + 1, y, petal)
      c.set(x, y, center)
    }
    flower(4, 5)
    flower(11, 8)
    flower(6, 12)
    return c.toImageBitmap()
  }

  private fun buildLilyPadLotus(): ImageBitmap {
    val c = PixelCanvas(16, 16)
    val padDark = 0xFF1A5E32.toInt()
    val padMid = 0xFF2E8C44.toInt()
    val padLight = 0xFF56BD5A.toInt()
    val petal = 0xFFFDF2F8.toInt()
    val pink = 0xFFF9A8D4.toInt()
    val gold = 0xFFFACC15.toInt()

    c.fillEllipse(8f, 9f, 5.2f, 3.4f, padMid)
    c.drawHLine(5, 11, 7, padLight)
    c.drawHLine(4, 11, 11, padDark)
    // V-notch in lily pad
    c.set(12, 9, 0)
    c.set(13, 9, 0)
    // Tiny lotus blossom
    c.set(7, 6, petal)
    c.set(8, 5, petal)
    c.set(9, 6, petal)
    c.set(6, 7, pink)
    c.set(10, 7, pink)
    c.set(8, 7, gold)
    c.applyOutline(0xFF0E3824.toInt())
    return c.toImageBitmap()
  }

  private fun buildLilyPadPlain(): ImageBitmap {
    val c = PixelCanvas(16, 16)
    c.fillEllipse(8f, 8.5f, 4.2f, 2.8f, 0xFF2E8C44.toInt())
    c.drawHLine(6, 10, 7, 0xFF56BD5A.toInt())
    c.set(4, 8, 0)
    c.applyOutline(0xFF0E3824.toInt())
    return c.toImageBitmap()
  }

  private fun buildCattailReeds(): ImageBitmap {
    val c = PixelCanvas(16, 16)
    val stalk = 0xFF2E853D.toInt()
    val blade = 0xFF4EB34E.toInt()
    val head = 0xFF6B3E26.toInt()
    val headHi = 0xFF8C5638.toInt()

    c.drawVLine(5, 5, 14, stalk)
    c.fillRect(4, 3, 2, 4, head)
    c.set(4, 3, headHi)

    c.drawVLine(10, 7, 14, stalk)
    c.fillRect(10, 4, 2, 4, head)
    c.set(10, 4, headHi)

    // Sweeping leaf blades
    c.set(3, 12, blade); c.set(2, 10, blade); c.set(1, 8, blade)
    c.set(7, 12, blade); c.set(8, 10, blade)
    c.set(12, 12, blade); c.set(13, 10, blade); c.set(14, 8, blade)
    c.applyOutline(0xFF103018.toInt())
    return c.toImageBitmap()
  }

  private fun buildMossyPebbles(): ImageBitmap {
    val c = PixelCanvas(16, 16)
    val dark = 0xFF4B5248.toInt()
    val mid = 0xFF7B8273.toInt()
    val light = 0xFFA6AD9B.toInt()
    val moss = 0xFF429642.toInt()
    c.fillEllipse(5.5f, 10.5f, 2.6f, 1.8f, mid)
    c.set(4, 9, light); c.set(5, 9, moss); c.set(6, 11, dark)
    c.fillEllipse(11f, 8.5f, 2.0f, 1.4f, mid)
    c.set(10, 7, light); c.set(12, 9, dark)
    c.applyOutline(0xFF1E241E.toInt())
    return c.toImageBitmap()
  }

  private fun buildTreeStump(): ImageBitmap {
    val c = PixelCanvas(16, 16)
    val barkDark = 0xFF4A2E1B.toInt()
    val barkMid = 0xFF70482A.toInt()
    val barkLight = 0xFF8F5E38.toInt()
    val topMid = 0xFFC9A06B.toInt()
    val topLight = 0xFFE3C291.toInt()
    val ring = 0xFF9C7244.toInt()
    val grass = 0xFF2D7A36.toInt()

    c.fillRect(4, 7, 8, 5, barkMid)
    c.drawVLine(4, 7, 12, barkDark)
    c.drawVLine(11, 7, 12, barkDark)
    c.drawVLine(6, 8, 12, barkLight)
    // Spreading roots
    c.fillRect(2, 11, 3, 2, barkDark)
    c.fillRect(11, 11, 3, 2, barkDark)
    // Cut top wood rings
    c.fillEllipse(8f, 6.8f, 4.2f, 2.2f, topMid)
    c.drawHLine(5, 10, 6, topLight)
    c.drawHLine(6, 9, 7, ring)
    c.applyOutline(0xFF1F140D.toInt())
    // Grass tuft collar
    c.set(2, 13, grass); c.set(5, 13, grass); c.set(8, 13, grass); c.set(12, 13, grass)
    return c.toImageBitmap()
  }

  private fun buildFallenLog(): ImageBitmap {
    val c = PixelCanvas(16, 16)
    val dark = 0xFF4A2E1B.toInt()
    val mid = 0xFF6E472B.toInt()
    val light = 0xFF91623D.toInt()
    val moss = 0xFF45A345.toInt()
    val cut = 0xFFC9A06B.toInt()

    c.fillRect(2, 8, 12, 4, mid)
    c.drawHLine(2, 13, 8, light)
    c.drawHLine(2, 13, 11, dark)
    c.fillRect(1, 9, 2, 2, cut)
    // Moss patch on log
    c.fillRect(6, 7, 4, 2, moss)
    c.set(11, 8, moss)
    // Small broken twig
    c.set(10, 6, dark); c.set(11, 5, dark)
    c.applyOutline(0xFF1F140D.toInt())
    return c.toImageBitmap()
  }
}
