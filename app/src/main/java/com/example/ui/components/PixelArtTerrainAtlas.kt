package com.example.ui.components

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Cached 16-bit pixel-art terrain atlas (grass variations, dirt/sand/cobble paths,
 * 4-frame animated water, 3-frame animated tall grass, and ground-level decorative sprites).
 * Built lazily once per [NatureBiome] to guarantee zero per-frame allocations.
 */
object PixelArtTerrainAtlas {
  const val TILE_PX = 16
  const val TALL_GRASS_PX = 20

  data class BiomeTiles(
    val grassVariants: List<ImageBitmap>,
    val darkTurfVariants: List<ImageBitmap>,
    val pathVariants: List<ImageBitmap>,
    val sandVariants: List<ImageBitmap>,
    val waterFrames: List<ImageBitmap>,
    val tallGrassFrames: List<ImageBitmap>,
    val palette: BiomeTerrainPalette,
  )

  private val biomeCache = mutableMapOf<NatureBiome, BiomeTiles>()

  fun forBiome(biome: NatureBiome): BiomeTiles =
    biomeCache.getOrPut(biome) { buildBiomeTiles(biome) }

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
    val ry = if (variant == 0) 6 else 11
    c.drawHLine(3, 8, ry, light)
    c.drawHLine(4, 9, ry + 1, dark)
    return c.toImageBitmap()
  }

  private fun buildWaterFrame(p: BiomeTerrainPalette, frame: Int): ImageBitmap {
    val c = PixelCanvas(TILE_PX, TILE_PX)
    c.fill(p.waterMid)
    for (y in 0 until TILE_PX) {
      for (x in 0 until TILE_PX) {
        val sx = (x + frame * 2) % TILE_PX
        val wave = ((sx / 4) + (y / 4)) % 2
        if (wave == 0 && (x + y) % 3 == 0) {
          c.set(x, y, p.waterDeep)
        }
      }
    }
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
    c.fillRect(2, 16, 16, 3, p.tallGrassDeep)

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

    drawBlade(3, 12, 8, -1)
    drawBlade(6, 11, 9, 0)
    drawBlade(10, 12, 9, 1)
    drawBlade(13, 11, 8, 1)
    drawBlade(16, 12, 7, 1)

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

    c.fillRect(5, 9, 2, 4, stem)
    c.set(6, 11, stemShade)
    c.fillEllipse(5.5f, 7.5f, 3.4f, 2.3f, capMid)
    c.drawHLine(3, 8, 9, capDark)
    c.set(4, 6, capLight)
    c.set(5, 6, spot)
    c.set(3, 7, spot)
    c.set(7, 7, spot)

    c.fillRect(11, 11, 2, 2, stem)
    c.fillEllipse(11.5f, 9.8f, 2.2f, 1.5f, capMid)
    c.set(11, 9, spot)
    c.set(13, 10, capDark)

    c.applyOutline(outline)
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
    c.set(12, 9, 0)
    c.set(13, 9, 0)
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
    c.fillRect(2, 11, 3, 2, barkDark)
    c.fillRect(11, 11, 3, 2, barkDark)
    c.fillEllipse(8f, 6.8f, 4.2f, 2.2f, topMid)
    c.drawHLine(5, 10, 6, topLight)
    c.drawHLine(6, 9, 7, ring)
    c.applyOutline(0xFF1F140D.toInt())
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
    c.fillRect(6, 7, 4, 2, moss)
    c.set(11, 8, moss)
    c.set(10, 6, dark); c.set(11, 5, dark)
    c.applyOutline(0xFF1F140D.toInt())
    return c.toImageBitmap()
  }
}
