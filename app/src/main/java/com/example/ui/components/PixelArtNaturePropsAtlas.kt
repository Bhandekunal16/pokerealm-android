package com.example.ui.components

import androidx.compose.ui.graphics.ImageBitmap
import kotlin.math.abs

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
    val trees: List<TreeSprite>,
    val bushes: List<ImageBitmap>,
    val boulders: List<ImageBitmap>,
    val ruinsIntact: ImageBitmap,
    val ruinsCracked: ImageBitmap,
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

  val houseDay: ImageBitmap by lazy { buildHousePixelSprite(night = false) }
  val houseNight: ImageBitmap by lazy { buildHousePixelSprite(night = true) }
  val martDay: ImageBitmap by lazy { buildMartPixelSprite(night = false) }
  val martNight: ImageBitmap by lazy { buildMartPixelSprite(night = true) }
  val healingCenterDay: ImageBitmap by lazy { buildHealingCenterPixelSprite(night = false) }
  val healingCenterNight: ImageBitmap by lazy { buildHealingCenterPixelSprite(night = true) }

  private fun buildPineTree(p: BiomePropsPalette): TreeSprite {
    val c = PixelCanvas(TREE_W, TREE_H)
    val r = p.pine
    c.drawShadowEllipse(16f, 39.5f, 12.5f, 3.8f, 0x520B1710)
    drawTrunkWithRoots(c, 16, 26, 38, 2, p)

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

  private fun buildFrondTree(p: BiomePropsPalette): TreeSprite {
    val c = PixelCanvas(TREE_W, TREE_H)
    val r = p.frond
    drawTrunkWithRoots(c, 16, 24, 38, 2, p)
    paintLeafCluster(c, 16f, 22f, 11.5f, 9.5f, r, seed = 21)
    paintLeafCluster(c, 11f, 17f, 7.2f, 7.5f, r, seed = 22)
    paintLeafCluster(c, 21f, 17f, 7.2f, 7.5f, r, seed = 23)
    paintLeafCluster(c, 16f, 12f, 8.8f, 7.8f, r, seed = 24)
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

  private fun buildBroadleafOakTree(p: BiomePropsPalette): TreeSprite {
    val c = PixelCanvas(TREE_W, TREE_H)
    val r = p.oak
    drawTrunkWithRoots(c, 16, 25, 38, 3, p)
    paintLeafCluster(c, 16f, 21f, 12.2f, 9.2f, r, seed = 31)
    paintLeafCluster(c, 9.5f, 22f, 6.2f, 5.4f, r, seed = 32)
    paintLeafCluster(c, 22.5f, 22f, 6.0f, 5.4f, r, seed = 33)
    paintLeafCluster(c, 16f, 24f, 6.5f, 4.8f, r, seed = 34)
    paintLeafCluster(c, 10.5f, 14f, 6.5f, 5.8f, r, seed = 35)
    paintLeafCluster(c, 21.5f, 14.5f, 6.2f, 5.5f, r, seed = 36)
    paintLeafCluster(c, 16f, 10.5f, 7.2f, 6.2f, r, seed = 37)
    c.drawHLine(12, 19, 17, r.deep)
    c.drawHLine(7, 11, 20, r.deep)
    c.drawHLine(20, 24, 20, r.deep)
    c.applyOutline(r.outline)
    drawGrassCollar(c, 16, 39, 10, p, seed = 38)
    c.drawShadowEllipse(16f, 40.5f, 12.5f, 3.3f, 0x4408120C)
    return splitTree(c)
  }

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
    c.set(7, 10, p.tuftMid)
    c.set(8, 10, p.tuftLight)
    c.set(16, 15, p.tuftDark)
    c.applyOutline(p.rockOutline)
    drawGrassCollar(c, 12, 20, 8, p, seed = 77 + variant)
    c.drawShadowEllipse(12f, 21f, 9.5f, 2.2f, 0x440B0D0F)
    return c.toImageBitmap()
  }

  private fun buildAncientRuins(p: BiomePropsPalette, cracked: Boolean): ImageBitmap {
    val c = PixelCanvas(28, 28)
    c.fillRect(4, 7, 6, 16, p.rockMid)
    c.fillRect(4, 7, 3, 15, p.rockLight)
    c.fillRect(18, 7, 6, 16, p.rockMid)
    c.fillRect(18, 7, 3, 15, p.rockLight)
    c.fillRect(3, 4, 22, 5, p.rockLight)
    c.fillRect(5, 4, 18, 2, p.rockHighlight)
    c.fillRect(13, 4, 3, 2, 0)
    c.fillRect(10, 9, 8, 14, p.rockShadow)
    if (cracked) {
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
      c.fillEllipse(14f, 17f, 3.2f, 5.0f, p.rockOutline)
      c.fillRect(11, 17, 6, 6, p.rockOutline)
    }
    c.drawHLine(4, 9, 13, p.rockShadow)
    c.drawHLine(4, 9, 18, p.rockShadow)
    c.drawHLine(18, 23, 12, p.rockShadow)
    c.drawHLine(18, 23, 17, p.rockShadow)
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
}
