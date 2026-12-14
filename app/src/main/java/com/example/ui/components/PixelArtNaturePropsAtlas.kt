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

private data class FoliageRamp(
  val outline: Int,
  val deep: Int,
  val dark: Int,
  val mid: Int,
  val light: Int,
  val highlight: Int,
)

private data class BiomePropsPalette(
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

private fun propsPaletteFor(biome: NatureBiome): BiomePropsPalette =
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

/**
 * Cached 16-bit pixel-art prop, vegetation, rock, ruin, building, and interactive object atlas.
 * All sprites use crisp dark outlines, 4–5 step shading ramps, soft pixel shadows, and grass-tuft
 * grounding collars inspired by classic top-down 2.5D adventure RPG sprite sheets.
 */
object PixelArtNaturePropsAtlas {
  const val TREE_W = 32
  const val TREE_H = 44
  const val TREE_CANOPY_SPLIT_Y = 22

  data class BiomeProps(
    val trees: List<TreeSprite>, // 4 distinct archetypes
    val bushes: List<ImageBitmap>, // 3 rounded 18x16 bushes
    val boulders: List<ImageBitmap>, // 2 faceted 24x24 crags
    val ruinsIntact: ImageBitmap, // 28x28 mossy archway ruins
    val ruinsCracked: ImageBitmap, // 28x28 cracked secret wall ruins
  )

  private val biomeCache = mutableMapOf<NatureBiome, BiomeProps>()

  fun forBiome(biome: NatureBiome): BiomeProps =
    biomeCache.getOrPut(biome) {
      val p = propsPaletteFor(biome)
      BiomeProps(
        trees = listOf(
          buildPineTree(p),
          buildFrondTree(p),
          buildBroadleafOakTree(p),
          buildMeadowTree(p),
        ),
        bushes = listOf(
          buildBush(p.frond, p, seed = 1),
          buildBush(p.oak, p, seed = 2),
          buildBush(p.meadow, p, seed = 3),
        ),
        boulders = listOf(
          buildFacetedBoulder(p, variant = 0),
          buildFacetedBoulder(p, variant = 1),
        ),
        ruinsIntact = buildAncientRuins(p, cracked = false),
        ruinsCracked = buildAncientRuins(p, cracked = true),
      )
    }

  // Interactive & special sprites (shared across biomes)
  val movableBoulder: ImageBitmap by lazy { buildMovableBoulder() }
  val boulderSocketSolved: ImageBitmap by lazy { buildBoulderSocketSolved() }
  val shrineActive: ImageBitmap by lazy { buildShrineStatue(active = true) }
  val shrineDormant: ImageBitmap by lazy { buildShrineStatue(active = false) }
  val portalVioletFrames: List<ImageBitmap> by lazy { (0 until 3).map { buildPortal(it, violet = true) } }
  val portalGoldFrames: List<ImageBitmap> by lazy { (0 until 3).map { buildPortal(it, violet = false) } }
  val portalLocked: ImageBitmap by lazy { buildLockedPortal() }
  val signpost: ImageBitmap by lazy { buildSignpost() }
  val switchOff: ImageBitmap by lazy { buildSwitchPedestal(activated = false) }
  val switchOn: ImageBitmap by lazy { buildSwitchPedestal(activated = true) }
  val checkpoint: ImageBitmap by lazy { buildCheckpointObelisk() }
  val lockedDoorClosed: ImageBitmap by lazy { buildLockedDoor(open = false) }
  val lockedDoorOpen: ImageBitmap by lazy { buildLockedDoor(open = true) }
  val lavaRockFrames: List<ImageBitmap> by lazy { (0 until 2).map { buildLavaRock(it) } }

  // Crisp 16-bit RPG Buildings (36x40 px) with Day & Night glowing-window variants
  val houseDay: ImageBitmap by lazy { buildHouse(night = false) }
  val houseNight: ImageBitmap by lazy { buildHouse(night = true) }
  val martDay: ImageBitmap by lazy { buildMart(night = false) }
  val martNight: ImageBitmap by lazy { buildMart(night = true) }
  val healingCenterDay: ImageBitmap by lazy { buildHealingCenter(night = false) }
  val healingCenterNight: ImageBitmap by lazy { buildHealingCenter(night = true) }

  private fun splitTree(c: PixelCanvas): TreeSprite {
    val top = PixelCanvas(TREE_W, TREE_H)
    for (y in 0 until TREE_CANOPY_SPLIT_Y) {
      for (x in 0 until TREE_W) {
        top.set(x, y, c.get(x, y))
      }
    }
    return TreeSprite(full = c.toImageBitmap(), canopyTop = top.toImageBitmap())
  }

  private fun drawGrassCollar(c: PixelCanvas, cx: Int, baseY: Int, halfW: Int, p: BiomePropsPalette, seed: Int) {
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

  private fun drawTrunkWithRoots(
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
    // Spreading roots left, center, right
    c.drawHLine(cx - halfW - 3, cx - halfW - 1, baseY, p.barkMid)
    c.set(cx - halfW - 4, baseY + 1, p.barkDark)
    c.drawHLine(cx + halfW + 1, cx + halfW + 3, baseY, p.barkDark)
    c.set(cx + halfW + 4, baseY + 1, p.barkOutline)
    c.set(cx - 1, baseY + 1, p.barkLight)
    c.set(cx + 1, baseY + 1, p.barkDark)
  }

  private fun paintLeafCluster(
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
          // Sunlit top-left shading ramp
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

  /** Archetype 1: Dark-teal conifer / pine with layered drooping needle fronds. */
  private fun buildPineTree(p: BiomePropsPalette): TreeSprite {
    val c = PixelCanvas(TREE_W, TREE_H)
    val r = p.pine
    c.drawShadowEllipse(16f, 39.5f, 12.5f, 3.8f, 0x520B1710)
    drawTrunkWithRoots(c, 16, 26, 38, 2, p)

    // Layered pine tiers from bottom to apex
    val tiers = listOf(
      Triple(31, 13, 6),
      Triple(25, 11, 6),
      Triple(19, 9, 6),
      Triple(13, 7, 5),
      Triple(8, 4, 5),
    )
    for ((tierIdx, tier) in tiers.withIndex()) {
      val (baseY, halfW, height) = tier
      for (dy in 0..height) {
        val y = baseY - height + dy
        val span = ((dy.toFloat() / height) * halfW).toInt().coerceAtLeast(1)
        for (x in (16 - span)..(16 + span)) {
          val h = pixelHash(x, y, 100 + tierIdx)
          // Drooping sawtooth needle tips along bottom row
          if (dy == height && abs(x - 16) % 2 == 1 && h % 2 == 0) {
            c.set(x, y + 1, r.deep)
          }
          val relX = (x - 16).toFloat() / halfW.coerceAtLeast(1)
          val relY = dy.toFloat() / height
          val shade = relY * 0.65f + relX * 0.3f + ((h % 5) - 2) * 0.08f
          val col = when {
            shade < 0.16f && tierIdx >= 2 -> r.highlight
            shade < 0.36f -> r.light
            shade < 0.62f -> r.mid
            shade < 0.84f -> r.dark
            else -> r.deep
          }
          c.set(x, y, col)
        }
      }
    }
    c.set(16, 2, r.light)
    c.applyOutline(r.outline)
    drawGrassCollar(c, 16, 39, 9, p, seed = 11)
    c.drawShadowEllipse(16f, 40.5f, 12.5f, 3.2f, 0x4408120C)
    return splitTree(c)
  }

  /** Archetype 2: Vibrant emerald drooping-frond canopy tree. */
  private fun buildFrondTree(p: BiomePropsPalette): TreeSprite {
    val c = PixelCanvas(TREE_W, TREE_H)
    val r = p.frond
    drawTrunkWithRoots(c, 16, 24, 38, 2, p)
    paintLeafCluster(c, 16f, 22f, 11.5f, 9.5f, r, seed = 21)
    paintLeafCluster(c, 11f, 17f, 7.2f, 7.5f, r, seed = 22)
    paintLeafCluster(c, 21f, 17f, 7.2f, 7.5f, r, seed = 23)
    paintLeafCluster(c, 16f, 12f, 8.8f, 7.8f, r, seed = 24)
    // Vertical drooping frond striations
    for (x in 6..26 step 2) {
      val dist = abs(x - 16)
      val yBot = 31 - dist / 2
      if (yBot in 18..32) {
        c.set(x, yBot, r.deep)
        c.set(x, yBot - 1, r.dark)
        if (x < 17) c.set(x, yBot - 5, r.highlight)
      }
    }
    c.applyOutline(r.outline)
    drawGrassCollar(c, 16, 39, 9, p, seed = 25)
    c.drawShadowEllipse(16f, 40.5f, 12.0f, 3.2f, 0x4408120C)
    return splitTree(c)
  }

  /** Archetype 3: Multi-lobed broadleaf oak with 5-step sunlit foliage puffs. */
  private fun buildBroadleafOakTree(p: BiomePropsPalette): TreeSprite {
    val c = PixelCanvas(TREE_W, TREE_H)
    val r = p.oak
    drawTrunkWithRoots(c, 16, 25, 38, 3, p)
    // Deep shadow pockets between crown lobes
    paintLeafCluster(c, 16f, 21f, 12.2f, 9.2f, r, seed = 31)
    // Individual rounded foliage puffs
    paintLeafCluster(c, 9.5f, 22f, 6.2f, 5.4f, r, seed = 32)
    paintLeafCluster(c, 22.5f, 22f, 6.0f, 5.4f, r, seed = 33)
    paintLeafCluster(c, 16f, 24f, 6.5f, 4.8f, r, seed = 34)
    paintLeafCluster(c, 10.5f, 14f, 6.5f, 5.8f, r, seed = 35)
    paintLeafCluster(c, 21.5f, 14.5f, 6.2f, 5.5f, r, seed = 36)
    paintLeafCluster(c, 16f, 10.5f, 7.2f, 6.2f, r, seed = 37)
    // Crisp dark crevices under top puffs for strong 2.5D volume
    c.drawHLine(12, 19, 17, r.deep)
    c.drawHLine(7, 11, 20, r.deep)
    c.drawHLine(20, 24, 20, r.deep)
    c.applyOutline(r.outline)
    drawGrassCollar(c, 16, 39, 10, p, seed = 38)
    c.drawShadowEllipse(16f, 40.5f, 12.5f, 3.3f, 0x4408120C)
    return splitTree(c)
  }

  /** Archetype 4: Lime-olive asymmetric 2-lobe meadow tree with curved brown trunk. */
  private fun buildMeadowTree(p: BiomePropsPalette): TreeSprite {
    val c = PixelCanvas(TREE_W, TREE_H)
    val r = p.meadow
    drawTrunkWithRoots(c, 16, 24, 38, 2, p, curveX = -1)
    paintLeafCluster(c, 11.5f, 20.5f, 7.6f, 7.0f, r, seed = 41)
    paintLeafCluster(c, 20.5f, 18.5f, 7.2f, 8.2f, r, seed = 42)
    paintLeafCluster(c, 17.5f, 11.5f, 7.8f, 7.2f, r, seed = 43)
    paintLeafCluster(c, 11f, 15f, 5.8f, 5.4f, r, seed = 44)
    c.drawHLine(12, 16, 22, r.dark)
    c.applyOutline(r.outline)
    drawGrassCollar(c, 16, 39, 9, p, seed = 45)
    c.drawShadowEllipse(16f, 40.5f, 11.8f, 3.2f, 0x4408120C)
    return splitTree(c)
  }

  /** Rounded 18x16 pixel-art bush/shrub with dark outline and grass grounding collar. */
  private fun buildBush(r: FoliageRamp, p: BiomePropsPalette, seed: Int): ImageBitmap {
    val c = PixelCanvas(18, 16)
    paintLeafCluster(c, 9f, 8.5f, 6.8f, 5.2f, r, seed = 50 + seed * 7)
    paintLeafCluster(c, 6.2f, 7.2f, 4.0f, 3.6f, r, seed = 51 + seed * 7)
    paintLeafCluster(c, 11.8f, 7.5f, 3.8f, 3.4f, r, seed = 52 + seed * 7)
    c.applyOutline(r.outline)
    drawGrassCollar(c, 9, 13, 6, p, seed = 60 + seed)
    c.drawShadowEllipse(9f, 14f, 7.0f, 1.8f, 0x3D08120C)
    return c.toImageBitmap()
  }

  /** Faceted warm limestone / biome crag boulder (24x24 px) with vertical rock cleavage & grass collar. */
  private fun buildFacetedBoulder(p: BiomePropsPalette, variant: Int): ImageBitmap {
    val c = PixelCanvas(24, 24)
    val rx = if (variant == 0) 9.2f else 8.4f
    val ry = if (variant == 0) 7.8f else 8.2f
    val cy = 12.2f
    for (y in 3..20) {
      for (x in 2..21) {
        val dx = (x + 0.5f - 12f) / rx
        val dy = (y + 0.5f - cy) / ry
        val h = pixelHash(x, y, 70 + variant * 19)
        // Flat angled facets
        val dist = dx * dx + dy * dy + ((h % 5) - 2) * 0.025f
        if (dist <= 1f) {
          val isTopFace = y < (if (variant == 0) 11 else 10) + ((x - 12) / 4)
          val isLeftFace = x < 12 + (if (variant == 0) 1 else -1)
          val col = when {
            isTopFace && dy < -0.35f -> p.rockHighlight
            isTopFace -> p.rockLight
            isLeftFace && y < 16 -> p.rockLight
            isLeftFace -> p.rockMid
            y < 16 -> p.rockMid
            else -> p.rockShadow
          }
          c.set(x, y, col)
        }
      }
    }
    // Crisp dark pixel cleavage cracks
    if (variant == 0) {
      c.drawVLine(12, 9, 18, p.rockShadow)
      c.drawHLine(7, 12, 11, p.rockShadow)
      c.drawHLine(12, 17, 12, p.rockOutline)
      c.set(14, 7, p.rockShadow)
      c.set(13, 8, p.rockShadow)
    } else {
      c.drawVLine(10, 8, 18, p.rockShadow)
      c.drawHLine(10, 16, 10, p.rockShadow)
      c.set(15, 13, p.rockOutline)
      c.set(15, 14, p.rockOutline)
    }
    // Mossy tufts on upper crevice
    c.set(7, 10, p.tuftMid)
    c.set(8, 10, p.tuftLight)
    c.set(16, 15, p.tuftDark)
    c.applyOutline(p.rockOutline)
    drawGrassCollar(c, 12, 20, 8, p, seed = 77 + variant)
    c.drawShadowEllipse(12f, 21f, 9.5f, 2.2f, 0x440B0D0F)
    return c.toImageBitmap()
  }

  /** Ancient mossy stone archway ruin (28x28 px) with hanging vines & foliage tufts. */
  private fun buildAncientRuins(p: BiomePropsPalette, cracked: Boolean): ImageBitmap {
    val c = PixelCanvas(28, 28)
    // Left & right carved stone pillars
    c.fillRect(4, 7, 6, 16, p.rockMid)
    c.fillRect(4, 7, 3, 15, p.rockLight)
    c.fillRect(18, 7, 6, 16, p.rockMid)
    c.fillRect(18, 7, 3, 15, p.rockLight)
    // Top broken lintel
    c.fillRect(3, 4, 22, 5, p.rockLight)
    c.fillRect(5, 4, 18, 2, p.rockHighlight)
    c.fillRect(13, 4, 3, 2, 0) // notched ruin break
    // Back recessed stone wall
    c.fillRect(10, 9, 8, 14, p.rockShadow)
    if (cracked) {
      // Glowing hairline fissure hinting at secret passage
      val glow = 0xFFFDE047.toInt()
      c.set(14, 10, glow)
      c.set(13, 11, glow)
      c.set(14, 12, glow)
      c.set(15, 13, glow)
      c.set(14, 14, glow)
      c.set(13, 15, glow)
      c.set(13, 16, glow)
      c.set(14, 17, glow)
      c.set(15, 18, glow)
    } else {
      // Dark stone archway opening
      c.fillEllipse(14f, 17f, 3.2f, 5.0f, p.rockOutline)
      c.fillRect(11, 17, 6, 6, p.rockOutline)
    }
    // Brick masonry lines
    c.drawHLine(4, 9, 13, p.rockShadow)
    c.drawHLine(4, 9, 18, p.rockShadow)
    c.drawHLine(18, 23, 12, p.rockShadow)
    c.drawHLine(18, 23, 17, p.rockShadow)
    // Overgrown foliage & hanging vines (reference sheet bottom-left)
    paintLeafCluster(c, 7f, 5f, 4.2f, 3.0f, p.oak, seed = 81)
    paintLeafCluster(c, 21f, 6f, 4.0f, 3.0f, p.frond, seed = 82)
    c.drawVLine(8, 8, 15, p.tuftMid)
    c.set(8, 16, p.tuftLight)
    c.drawVLine(19, 9, 14, p.tuftDark)
    c.set(20, 13, p.tuftLight)
    c.applyOutline(p.rockOutline)
    drawGrassCollar(c, 14, 23, 10, p, seed = 84)
    c.drawShadowEllipse(14f, 24.5f, 11.2f, 2.4f, 0x480A0C0E)
    return c.toImageBitmap()
  }

  private fun buildMovableBoulder(): ImageBitmap {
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
    // Carved golden rune ring so player immediately recognizes pushable boulder
    val rune = 0xFFF59E0B.toInt()
    c.drawHLine(10, 14, 12, rune)
    c.drawVLine(12, 10, 14, rune)
    c.applyOutline(outline)
    c.drawShadowEllipse(12f, 20.5f, 8.8f, 2.2f, 0x52000000)
    return c.toImageBitmap()
  }

  private fun buildBoulderSocketSolved(): ImageBitmap {
    val c = PixelCanvas(20, 20)
    c.fillEllipse(10f, 11f, 7.5f, 5.5f, 0xFF14532D.toInt())
    c.fillEllipse(10f, 10.5f, 5.5f, 3.8f, 0xFF22C55E.toInt())
    c.fillEllipse(10f, 10.5f, 3.0f, 2.0f, 0xFFBBF7D0.toInt())
    c.applyOutline(0xFF052E16.toInt())
    return c.toImageBitmap()
  }

  /** Mossy stone statue / Legendary Altar (28x32 px) inspired by reference bottom-center. */
  private fun buildShrineStatue(active: Boolean): ImageBitmap {
    val c = PixelCanvas(28, 32)
    val outline = 0xFF211C18.toInt()
    val stoneDark = 0xFF6B5F4E.toInt()
    val stoneMid = 0xFF9C8D73.toInt()
    val stoneLight = 0xFFD9CAAE.toInt()
    val stoneHi = 0xFFF5EBD6.toInt()
    // Stepped stone plinth
    c.fillEllipse(14f, 25f, 10.5f, 4.2f, stoneDark)
    c.fillEllipse(14f, 23.8f, 9.2f, 3.4f, stoneMid)
    c.fillEllipse(14f, 22.8f, 7.6f, 2.6f, stoneLight)
    // Winged guardian statue body
    c.fillRect(9, 13, 10, 10, stoneMid)
    c.fillRect(10, 13, 5, 9, stoneLight)
    c.fillRect(5, 14, 4, 6, stoneLight)
    c.fillRect(19, 14, 4, 6, stoneDark)
    // Head & crown
    c.fillEllipse(14f, 9.5f, 4.2f, 4.2f, stoneLight)
    c.fillEllipse(13f, 8.2f, 2.4f, 2.2f, stoneHi)
    c.set(12, 10, outline)
    c.set(16, 10, outline)
    // Center relic gem
    val gemOuter = if (active) 0xFFDC2626.toInt() else 0xFF475569.toInt()
    val gemInner = if (active) 0xFFFDE047.toInt() else 0xFF94A3B8.toInt()
    c.fillRect(12, 15, 4, 4, gemOuter)
    c.fillRect(13, 16, 2, 2, gemInner)
    if (active) {
      // Radiant crown halo
      c.set(14, 2, 0xFFFDE047.toInt())
      c.set(11, 3, 0xFFFBBF24.toInt())
      c.set(17, 3, 0xFFFBBF24.toInt())
    }
    // Mossy accents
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

  private fun buildPortal(frame: Int, violet: Boolean): ImageBitmap {
    val c = PixelCanvas(24, 24)
    val ringDark = if (violet) 0xFF3B0764.toInt() else 0xFF78350F.toInt()
    val ringMid = if (violet) 0xFF7E22CE.toInt() else 0xFFD97706.toInt()
    val swirlA = if (violet) 0xFFA855F7.toInt() else 0xFFFBBF24.toInt()
    val swirlB = if (violet) 0xFFE9D5FF.toInt() else 0xFFFEF9C3.toInt()
    val stone = 0xFF94A3B8.toInt()
    val stoneDark = 0xFF475569.toInt()

    // Carved stone ring arch
    c.fillEllipse(12f, 12.5f, 9.5f, 9.5f, stoneDark)
    c.fillEllipse(11.6f, 11.8f, 8.6f, 8.6f, stone)
    // Swirling arcane vortex
    c.fillEllipse(12f, 12.2f, 6.8f, 6.8f, ringDark)
    c.fillEllipse(12f, 12.2f, 5.2f + (frame % 2) * 0.4f, 5.2f, ringMid)
    c.fillEllipse(12f + (frame - 1) * 0.7f, 12f, 3.4f, 3.4f, swirlA)
    c.fillEllipse(12f, 12f, 1.8f, 1.8f, swirlB)
    // Orbiting spark pixels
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

  private fun buildLockedPortal(): ImageBitmap {
    val c = PixelCanvas(24, 24)
    c.fillEllipse(12f, 12.5f, 9.2f, 9.2f, 0xFF334155.toInt())
    c.fillEllipse(11.6f, 11.8f, 8.2f, 8.2f, 0xFF64748B.toInt())
    c.fillEllipse(12f, 12.2f, 6.2f, 6.2f, 0xFF1E293B.toInt())
    // Amber pixel padlock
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

  private fun buildSignpost(): ImageBitmap {
    val c = PixelCanvas(20, 24)
    val postDark = 0xFF5C3A21.toInt()
    val postLight = 0xFF8C5A34.toInt()
    val boardLight = 0xFFD9A066.toInt()
    val boardMid = 0xFFB87B43.toInt()
    val boardDark = 0xFF8C5729.toInt()
    // Wooden post
    c.fillRect(8, 12, 4, 9, postDark)
    c.fillRect(9, 12, 1, 9, postLight)
    // Beveled signboard
    c.fillRect(3, 4, 14, 9, boardMid)
    c.drawHLine(3, 16, 4, boardLight)
    c.drawHLine(3, 16, 5, boardLight)
    c.drawHLine(3, 16, 12, boardDark)
    // Carved text lines
    c.drawHLine(5, 14, 7, 0xFF4A2A12.toInt())
    c.drawHLine(5, 12, 9, 0xFF4A2A12.toInt())
    c.drawHLine(5, 10, 11, 0xFF4A2A12.toInt())
    // Tiny moss pixel on corner
    c.set(4, 4, 0xFF4ADE80.toInt())
    c.set(5, 4, 0xFF22C55E.toInt())
    c.applyOutline(0xFF24140B.toInt())
    val lush = propsPaletteFor(NatureBiome.LUSH_FOREST)
    drawGrassCollar(c, 10, 21, 4, lush, seed = 95)
    c.drawShadowEllipse(10f, 22f, 5.5f, 1.6f, 0x44000000)
    return c.toImageBitmap()
  }

  private fun buildSwitchPedestal(activated: Boolean): ImageBitmap {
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

  private fun buildCheckpointObelisk(): ImageBitmap {
    val c = PixelCanvas(20, 24)
    c.fillRect(5, 17, 10, 4, 0xFF475569.toInt())
    c.fillRect(6, 16, 8, 2, 0xFF94A3B8.toInt())
    // Glowing cyan crystal spire
    c.fillRect(7, 7, 6, 10, 0xFF0284C7.toInt())
    c.fillRect(8, 5, 4, 11, 0xFF38BDF8.toInt())
    c.fillRect(9, 3, 2, 10, 0xFFBAE6FD.toInt())
    c.set(9, 2, 0xFFF0F9FF.toInt())
    c.applyOutline(0xFF082F49.toInt())
    c.drawShadowEllipse(10f, 21.5f, 6.0f, 1.8f, 0x44000000)
    return c.toImageBitmap()
  }

  private fun buildLockedDoor(open: Boolean): ImageBitmap {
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
      // Gold keyhole plate
      c.fillRect(10, 12, 4, 4, 0xFFF59E0B.toInt())
      c.set(12, 13, 0xFF1E293B.toInt())
      c.set(12, 14, 0xFF1E293B.toInt())
    }
    c.applyOutline(0xFF0F172A.toInt())
    return c.toImageBitmap()
  }

  private fun buildLavaRock(frame: Int): ImageBitmap {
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

  // --- 16-bit Pixel-Art RPG Buildings (36x40 px) ---

  private fun buildHouse(night: Boolean): ImageBitmap {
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

    // Stone chimney
    c.fillRect(24, 3, 5, 10, 0xFF64748B.toInt())
    c.fillRect(24, 3, 2, 10, 0xFF94A3B8.toInt())
    c.drawHLine(23, 29, 3, 0xFFCBD5E1.toInt())

    // Shingled pitched roof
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
    // Roof ridge trim
    c.drawHLine(8, 27, 6, 0xFFFCA5A5.toInt())
    // Eave drop shadow on wall
    c.fillRect(4, 20, 28, 16, wallMid)
    c.fillRect(4, 20, 28, 2, wallShadow)
    c.fillRect(4, 22, 4, 14, wallHi)
    // Timber framing posts & stone foundation
    c.drawVLine(4, 20, 35, timber)
    c.drawVLine(31, 20, 35, timber)
    c.fillRect(4, 34, 28, 2, 0xFF64748B.toInt())
    // Paneled oak front door
    c.fillRect(15, 25, 6, 11, timber)
    c.fillRect(16, 26, 4, 9, 0xFF8C5729.toInt())
    c.set(19, 30, 0xFFFDE047.toInt())
    // Left & right framed windows + flower boxes
    for (wx in listOf(7, 23)) {
      c.fillRect(wx, 24, 6, 6, timber)
      c.fillRect(wx + 1, 25, 4, 4, winPane)
      c.fillRect(wx + 1, 25, 2, 2, winGlow)
      c.drawVLine(wx + 3, 25, 28, timber)
      c.drawHLine(wx + 1, wx + 4, 27, timber)
      // Flower box
      c.fillRect(wx, 30, 6, 2, 0xFF78350F.toInt())
      c.set(wx + 1, 29, 0xFF22C55E.toInt())
      c.set(wx + 2, 29, 0xFFF472B6.toInt())
      c.set(wx + 4, 29, 0xFFFDE047.toInt())
    }
    c.applyOutline(0xFF1F1612.toInt())
    c.drawShadowEllipse(18f, 37.5f, 15.5f, 2.4f, 0x52000000)
    return c.toImageBitmap()
  }

  private fun buildMart(night: Boolean): ImageBitmap {
    val c = PixelCanvas(36, 40)
    val roofDark = 0xFF1E3A8A.toInt()
    val roofMid = 0xFF1D4ED8.toInt()
    val roofLight = 0xFF3B82F6.toInt()
    val wall = 0xFFF1F5F9.toInt()
    val wallShade = 0xFFCBD5E1.toInt()
    val winGlow = if (night) 0xFFFEF08A.toInt() else 0xFFBAE6FD.toInt()
    val winPane = if (night) 0xFFFBBF24.toInt() else 0xFF38BDF8.toInt()

    // Rounded commercial blue roof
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
    // Crisp white/gold MART sign bar on roof
    c.fillRect(10, 10, 16, 5, 0xFFF8FAFC.toInt())
    c.drawHLine(11, 24, 12, 0xFF1D4ED8.toInt())
    c.set(13, 11, 0xFF1D4ED8.toInt())
    c.set(16, 11, 0xFF1D4ED8.toInt())
    c.set(19, 11, 0xFF1D4ED8.toInt())
    c.set(22, 11, 0xFF1D4ED8.toInt())

    // Wall & blue/white striped awning
    c.fillRect(4, 19, 28, 17, wall)
    for (x in 3..32) {
      val stripe = ((x / 3) % 2 == 0)
      c.drawVLine(x, 19, 22, if (stripe) 0xFF2563EB.toInt() else 0xFFF8FAFC.toInt())
    }
    c.fillRect(4, 23, 28, 1, wallShade)
    c.fillRect(4, 34, 28, 2, 0xFF64748B.toInt())
    // Sliding glass double door
    c.fillRect(14, 25, 8, 11, 0xFF1E293B.toInt())
    c.fillRect(15, 26, 6, 9, winPane)
    c.fillRect(15, 26, 2, 4, winGlow)
    c.drawVLine(18, 26, 34, 0xFF1E293B.toInt())
    // Wide display windows
    for (wx in listOf(6, 24)) {
      c.fillRect(wx, 25, 6, 6, 0xFF334155.toInt())
      c.fillRect(wx + 1, 26, 4, 4, winPane)
      c.drawHLine(wx + 1, wx + 4, 26, winGlow)
    }
    c.applyOutline(0xFF0F172A.toInt())
    c.drawShadowEllipse(18f, 37.5f, 15.5f, 2.4f, 0x52000000)
    return c.toImageBitmap()
  }

  private fun buildHealingCenter(night: Boolean): ImageBitmap {
    val c = PixelCanvas(36, 40)
    val roofDark = 0xFF881337.toInt()
    val roofMid = 0xFFE11D48.toInt()
    val roofLight = 0xFFFB7185.toInt()
    val wall = 0xFFFFF1F2.toInt()
    val winGlow = if (night) 0xFFFEF08A.toInt() else 0xFFA7F3D0.toInt()
    val winPane = if (night) 0xFFF59E0B.toInt() else 0xFF34D399.toInt()

    // Domed crimson roof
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
    // White circular emblem badge on roof center
    c.fillEllipse(18f, 11.5f, 4.5f, 4.5f, 0xFFFFFFFF.toInt())
    c.drawHLine(14, 22, 11, 0xFF1E293B.toInt())
    c.fillRect(17, 10, 2, 3, 0xFFE11D48.toInt())

    // Cream-rose walls + pillared entrance
    c.fillRect(4, 19, 28, 17, wall)
    c.fillRect(4, 19, 28, 2, 0xFFFECDD3.toInt())
    c.fillRect(4, 34, 28, 2, 0xFF64748B.toInt())
    c.fillRect(13, 23, 10, 13, 0xFFE11D48.toInt())
    c.fillRect(15, 25, 6, 11, 0xFF1E293B.toInt())
    c.fillRect(16, 26, 4, 9, winPane)
    c.fillRect(16, 26, 2, 3, winGlow)
    // Healing glow side windows
    for (wx in listOf(6, 24)) {
      c.fillRect(wx, 24, 5, 6, 0xFF881337.toInt())
      c.fillRect(wx + 1, 25, 3, 4, winPane)
      c.set(wx + 1, 25, winGlow)
    }
    c.applyOutline(0xFF1E1318.toInt())
    c.drawShadowEllipse(18f, 37.5f, 15.5f, 2.4f, 0x52000000)
    return c.toImageBitmap()
  }
}
