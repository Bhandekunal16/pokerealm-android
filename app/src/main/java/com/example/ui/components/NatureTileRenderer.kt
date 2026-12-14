package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import com.example.domain.model.AdventureEnvironmentType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class NatureBiome {
  LUSH_FOREST,
  COASTAL_PALM,
  ALPINE_MOUNTAIN,
  MYSTIC_RUINS,
  CAVE_GLOW,
  EMBER_VOLCANIC,
}

private val natureScratchPathA: ThreadLocal<Path> = ThreadLocal.withInitial { Path() }
private val natureScratchPathB: ThreadLocal<Path> = ThreadLocal.withInitial { Path() }

private fun acquireNaturePathA(): Path = (natureScratchPathA.get() ?: Path()).apply { rewind() }
private fun acquireNaturePathB(): Path = (natureScratchPathB.get() ?: Path()).apply { rewind() }

fun biomeFromWorldZone(zoneId: String): NatureBiome =
  when (zoneId) {
    "sapphire_coast" -> NatureBiome.COASTAL_PALM
    "mystic_ruins" -> NatureBiome.MYSTIC_RUINS
    "ember_ridge" -> NatureBiome.EMBER_VOLCANIC
    else -> NatureBiome.LUSH_FOREST
  }

fun biomeFromAdventureEnvironment(env: AdventureEnvironmentType): NatureBiome =
  when (env) {
    AdventureEnvironmentType.BEACH,
    AdventureEnvironmentType.ISLAND -> NatureBiome.COASTAL_PALM
    AdventureEnvironmentType.MOUNTAIN -> NatureBiome.ALPINE_MOUNTAIN
    AdventureEnvironmentType.CAVE,
    AdventureEnvironmentType.UNDERGROUND_TUNNEL -> NatureBiome.CAVE_GLOW
    AdventureEnvironmentType.ANCIENT_RUINS,
    AdventureEnvironmentType.ABANDONED_LAB -> NatureBiome.MYSTIC_RUINS
    AdventureEnvironmentType.LEGENDARY_SHRINE -> NatureBiome.EMBER_VOLCANIC
    AdventureEnvironmentType.FOREST,
    AdventureEnvironmentType.HIDDEN_VILLAGE -> NatureBiome.LUSH_FOREST
  }

/**
 * Draws the natural ground base beneath a tree tile so trees blend organically into the terrain
 * rather than sitting inside a flat dark square.
 */
fun DrawScope.drawTreeGroundBase(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  biome: NatureBiome,
  pathColor: Color,
  grassColor: Color,
) {
  val turfColor =
    when (biome) {
      NatureBiome.COASTAL_PALM -> pathColor
      NatureBiome.CAVE_GLOW -> lerp(pathColor, Color(0xFF1E1B3A), 0.45f)
      NatureBiome.ALPINE_MOUNTAIN -> lerp(pathColor, grassColor, 0.35f)
      NatureBiome.EMBER_VOLCANIC -> lerp(pathColor, Color(0xFF3B1D1B), 0.40f)
      NatureBiome.MYSTIC_RUINS -> lerp(pathColor, grassColor, 0.40f)
      NatureBiome.LUSH_FOREST -> lerp(grassColor, Color(0xFF194B2F), 0.30f)
    }

  drawRect(
    color = turfColor,
    topLeft = Offset(left, top),
    size = Size(tileW + 0.5f, tileH + 0.5f),
  )

  // Subtle mossy / sandy earth patch right around the base of the trunk
  val patchColor = lerp(turfColor, Color(0xFF0F172A), 0.22f)
  drawOval(
    color = patchColor.copy(alpha = 0.42f),
    topLeft = Offset(left + tileW * 0.16f, top + tileH * 0.68f),
    size = Size(tileW * 0.68f, tileH * 0.24f),
  )
}

/**
 * Draws lush, multi-layered, wind-swaying tall grass with tapered curved blades, root shadow,
 * sunlit edge highlights, and deterministic wildflower/dew details.
 */
fun DrawScope.drawRealisticTallGrass(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  tileX: Int,
  tileY: Int,
  biome: NatureBiome,
  baseGrassColor: Color,
  windSway: Float,
) {
  val seed = tileHash(tileX, tileY)
  val phaseOffset = ((seed % 100) / 100f) * 2f * PI.toFloat()
  val localSway = windSway * cos(phaseOffset)

  val (deepBlade, midBlade, tipHighlight, blossomColor) =
    when (biome) {
      NatureBiome.COASTAL_PALM ->
        GrassPalette(
          deep = Color(0xFF166534),
          mid = Color(0xFF22C55E),
          tip = Color(0xFFBEF264),
          accent = Color(0xFFFDE047),
        )
      NatureBiome.ALPINE_MOUNTAIN ->
        GrassPalette(
          deep = Color(0xFF115E59),
          mid = Color(0xFF2DD4BF),
          tip = Color(0xFFCCFBF1),
          accent = Color(0xFFE0F2FE),
        )
      NatureBiome.CAVE_GLOW ->
        GrassPalette(
          deep = Color(0xFF3B2F63),
          mid = Color(0xFF7C3AED),
          tip = Color(0xFFC4B5FD),
          accent = Color(0xFF67E8F9),
        )
      NatureBiome.MYSTIC_RUINS ->
        GrassPalette(
          deep = Color(0xFF1E4D44),
          mid = Color(0xFF34D399),
          tip = Color(0xFFA7F3D0),
          accent = Color(0xFFF0ABFC),
        )
      NatureBiome.EMBER_VOLCANIC ->
        GrassPalette(
          deep = Color(0xFF5C2418),
          mid = Color(0xFFB45309),
          tip = Color(0xFFFBBF24),
          accent = Color(0xFFFB7185),
        )
      NatureBiome.LUSH_FOREST ->
        GrassPalette(
          deep = lerp(baseGrassColor, Color(0xFF0A2E1A), 0.55f),
          mid = lerp(baseGrassColor, Color(0xFF22C55E), 0.55f),
          tip = Color(0xFF86EFAC),
          accent = if (seed % 2 == 0) Color(0xFFFEF08A) else Color(0xFFF8FAFC),
        )
    }

  clipRect(left = left, top = top, right = left + tileW + 0.5f, bottom = top + tileH + 0.5f) {
    // Soft turf depth gradient so grass patches feel rooted in soil
    drawRect(
      brush =
        Brush.verticalGradient(
          colors = listOf(Color.Transparent, deepBlade.copy(alpha = 0.55f)),
          startY = top + tileH * 0.45f,
          endY = top + tileH,
        ),
      topLeft = Offset(left, top + tileH * 0.45f),
      size = Size(tileW, tileH * 0.55f),
    )

    // Root shadow tuft
    drawOval(
      color = deepBlade.copy(alpha = 0.65f),
      topLeft = Offset(left + tileW * 0.12f, top + tileH * 0.72f),
      size = Size(tileW * 0.76f, tileH * 0.22f),
    )

    // Back row: deeper shadow blades for dense volume
    BACK_GRASS_BLADES.forEachIndexed { idx, spec ->
      val jitter = (((seed shr (idx * 2)) and 3) - 1.5f) * 0.018f
      drawTaperedGrassBlade(
        left = left,
        top = top,
        tileW = tileW,
        tileH = tileH,
        baseX = spec.baseX + jitter,
        baseY = spec.baseY,
        tipX = spec.tipX + jitter + localSway * 0.035f,
        tipY = spec.tipY,
        ctrlX = spec.ctrlX + jitter + localSway * 0.015f,
        ctrlY = spec.ctrlY,
        halfWidth = tileW * 0.068f,
        color = deepBlade,
      )
    }

    // Mid row: lush mid-tone curved blades
    MID_GRASS_BLADES.forEachIndexed { idx, spec ->
      val jitter = (((seed shr (idx + 3)) and 3) - 1.5f) * 0.015f
      drawTaperedGrassBlade(
        left = left,
        top = top,
        tileW = tileW,
        tileH = tileH,
        baseX = spec.baseX + jitter,
        baseY = spec.baseY,
        tipX = spec.tipX + jitter + localSway * 0.045f,
        tipY = spec.tipY,
        ctrlX = spec.ctrlX + jitter + localSway * 0.02f,
        ctrlY = spec.ctrlY,
        halfWidth = tileW * 0.062f,
        color = midBlade,
      )
    }

    // Foreground sunlit highlight blades
    FRONT_GRASS_BLADES.forEach { spec ->
      drawTaperedGrassBlade(
        left = left,
        top = top,
        tileW = tileW,
        tileH = tileH,
        baseX = spec.baseX,
        baseY = spec.baseY,
        tipX = spec.tipX + localSway * 0.055f,
        tipY = spec.tipY,
        ctrlX = spec.ctrlX + localSway * 0.022f,
        ctrlY = spec.ctrlY,
        halfWidth = tileW * 0.046f,
        color = tipHighlight.copy(alpha = 0.92f),
      )
    }

    // Occasional tiny wildflower / glowing spore flecks for natural variety
    if (seed % 3 == 0) {
      val fx = left + tileW * (0.28f + (seed % 5) * 0.09f)
      val fy = top + tileH * (0.48f + (seed % 3) * 0.07f)
      drawCircle(color = blossomColor.copy(alpha = 0.88f), radius = tileW * 0.042f, center = Offset(fx, fy))
      if (seed % 2 == 0) {
        drawCircle(
          color = blossomColor.copy(alpha = 0.75f),
          radius = tileW * 0.030f,
          center = Offset(fx + tileW * 0.15f, fy + tileH * 0.11f),
        )
      }
    }
  }
}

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
        TreePalette(
          shadow = Color(0xFF3B1D1A),
          mid = Color(0xFF7C2D12),
          light = Color(0xFFD97706),
          speck = Color(0xFFFBBF24),
        )
      isMystic ->
        TreePalette(
          shadow = Color(0xFF133A3E),
          mid = Color(0xFF1E6B64),
          light = Color(0xFF34D399),
          speck = Color(0xFFC084FC),
        )
      else ->
        TreePalette(
          shadow = Color(0xFF0F3D24),
          mid = Color(0xFF1B6E3F),
          light = Color(0xFF4ADE80),
          speck = Color(0xFFFEF08A),
        )
    }

  val barkDark = if (isMystic) Color(0xFF3D313B) else Color(0xFF4A2C18)
  val barkMid = if (isMystic) Color(0xFF5B4A57) else Color(0xFF6E4326)
  val barkHighlight = if (isMystic) Color(0xFF7C6A77) else Color(0xFF8F5C38)

  // 1. Directional cast ground shadow (sunlight from top-left)
  drawOval(
    color = Color.Black.copy(alpha = 0.30f),
    topLeft = Offset(left + tileW * 0.16f, top + tileH * 0.72f),
    size = Size(tileW * 0.74f, tileH * 0.22f),
  )

  // 2. Flared roots & tapered organic trunk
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
  // Subtle bark grain line
  drawLine(
    color = barkDark.copy(alpha = 0.55f),
    start = Offset(cx + tileW * 0.015f, top + tileH * 0.62f),
    end = Offset(cx + tileW * 0.025f, top + tileH * 0.83f),
    strokeWidth = (tileW * 0.024f).coerceAtLeast(1.4f),
  )

  // 3. Multi-lobed organic foliage canopy (back shadow silhouette)
  val crownCx = cx + swayOffset
  CANOPY_BACK_LOBES.forEach { lobe ->
    drawCircle(
      color = canopyShadow,
      radius = tileW * lobe.radiusFraction * sizeScale,
      center = Offset(crownCx + tileW * lobe.offsetX, top + tileH * lobe.offsetY),
    )
  }

  // 4. Mid-tone leafy mounds shifted slightly upper-left toward sunlight
  CANOPY_MID_LOBES.forEach { lobe ->
    drawCircle(
      color = canopyMid,
      radius = tileW * lobe.radiusFraction * sizeScale,
      center = Offset(crownCx + tileW * lobe.offsetX, top + tileH * lobe.offsetY),
    )
  }

  // 5. Sunlit top-left foliage highlights
  CANOPY_LIGHT_LOBES.forEach { lobe ->
    drawCircle(
      color = canopyLight.copy(alpha = 0.85f),
      radius = tileW * lobe.radiusFraction * sizeScale,
      center = Offset(crownCx + tileW * lobe.offsetX, top + tileH * lobe.offsetY),
    )
  }

  // 6. Occasional berries / blossoms / leaf flecks for organic richness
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

  // Cast shadow
  drawOval(
    color = Color.Black.copy(alpha = 0.28f),
    topLeft = Offset(left + tileW * 0.18f, top + tileH * 0.74f),
    size = Size(tileW * 0.70f, tileH * 0.20f),
  )

  // Sturdy evergreen trunk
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

  // Three overlapping scalloped evergreen tiers (bottom, middle, crown)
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

  // Soft sand cast shadow
  drawOval(
    color = Color(0xFF785A28).copy(alpha = 0.28f),
    topLeft = Offset(left + tileW * 0.18f, top + tileH * 0.74f),
    size = Size(tileW * 0.72f, tileH * 0.19f),
  )

  // Curved textured palm trunk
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

  // Arched palm fronds radiating from crown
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

  // Small coconuts beneath the crown
  drawCircle(color = Color(0xFF5C3A21), radius = tileW * 0.048f, center = Offset(crownX - tileW * 0.04f, crownY + tileH * 0.04f))
  drawCircle(color = Color(0xFF452814), radius = tileW * 0.046f, center = Offset(crownX + tileW * 0.045f, crownY + tileH * 0.05f))
}

private fun DrawScope.drawTaperedGrassBlade(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  baseX: Float,
  baseY: Float,
  tipX: Float,
  tipY: Float,
  ctrlX: Float,
  ctrlY: Float,
  halfWidth: Float,
  color: Color,
) {
  val bx = left + tileW * baseX
  val by = top + tileH * baseY
  val tx = left + tileW * tipX
  val ty = top + tileH * tipY
  val cx = left + tileW * ctrlX
  val cy = top + tileH * ctrlY

  val path =
    acquireNaturePathA().apply {
      moveTo(bx - halfWidth, by)
      quadraticTo(cx - halfWidth * 0.35f, cy, tx, ty)
      quadraticTo(cx + halfWidth * 0.45f, cy, bx + halfWidth, by)
      close()
    }
  drawPath(path = path, color = color)
}

private data class BladeSpec(
  val baseX: Float,
  val baseY: Float,
  val tipX: Float,
  val tipY: Float,
  val ctrlX: Float,
  val ctrlY: Float,
)

private data class CanopyLobeSpec(
  val offsetX: Float,
  val offsetY: Float,
  val radiusFraction: Float,
)

private val BACK_GRASS_BLADES =
  arrayOf(
    BladeSpec(0.18f, 0.80f, 0.10f, 0.34f, 0.13f, 0.56f),
    BladeSpec(0.36f, 0.82f, 0.31f, 0.22f, 0.33f, 0.50f),
    BladeSpec(0.55f, 0.83f, 0.61f, 0.20f, 0.57f, 0.48f),
    BladeSpec(0.72f, 0.81f, 0.81f, 0.30f, 0.76f, 0.53f),
    BladeSpec(0.84f, 0.80f, 0.92f, 0.42f, 0.87f, 0.60f),
  )

private val MID_GRASS_BLADES =
  arrayOf(
    BladeSpec(0.24f, 0.85f, 0.16f, 0.36f, 0.20f, 0.58f),
    BladeSpec(0.43f, 0.86f, 0.39f, 0.25f, 0.41f, 0.53f),
    BladeSpec(0.58f, 0.86f, 0.64f, 0.27f, 0.61f, 0.54f),
    BladeSpec(0.76f, 0.84f, 0.84f, 0.38f, 0.80f, 0.59f),
  )

private val FRONT_GRASS_BLADES =
  arrayOf(
    BladeSpec(0.32f, 0.88f, 0.27f, 0.43f, 0.29f, 0.64f),
    BladeSpec(0.51f, 0.89f, 0.54f, 0.35f, 0.52f, 0.60f),
    BladeSpec(0.68f, 0.88f, 0.74f, 0.46f, 0.71f, 0.65f),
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

private data class GrassPalette(
  val deep: Color,
  val mid: Color,
  val tip: Color,
  val accent: Color,
)

private data class TreePalette(
  val shadow: Color,
  val mid: Color,
  val light: Color,
  val speck: Color,
)

private fun tileHash(x: Int, y: Int): Int {
  var h = x * 374761393 + y * 668265263
  h = (h xor (h ushr 13)) * 1274126177
  return (h xor (h ushr 16)) and 0x7FFFFFFF
}
