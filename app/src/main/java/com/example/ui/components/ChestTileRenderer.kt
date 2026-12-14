package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.example.domain.model.ChestRarity
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val chestScratchPathA: ThreadLocal<Path> = ThreadLocal.withInitial { Path() }
private val chestScratchPathB: ThreadLocal<Path> = ThreadLocal.withInitial { Path() }

private fun acquireChestPathA(): Path = (chestScratchPathA.get() ?: Path()).apply { rewind() }
private fun acquireChestPathB(): Path = (chestScratchPathB.get() ?: Path()).apply { rewind() }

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

  // Soft cast drop shadow shifted slightly bottom-right
  drawOval(
    color = Color.Black.copy(alpha = 0.28f),
    topLeft = Offset(left + tileW * 0.14f, top + tileH * 0.58f),
    size = Size(tileW * 0.78f, tileH * 0.30f),
  )

  // Tight ambient occlusion contact shadow under chest base
  drawOval(
    color = Color.Black.copy(alpha = 0.44f),
    topLeft = Offset(left + tileW * 0.15f, top + tileH * 0.62f),
    size = Size(tileW * 0.70f, tileH * 0.22f),
  )

  // Subtle rarity ground aura when unopened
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

/**
 * Detailed 2.5D/3D-projected Treasure Chest with:
 * - Oblique front & right-side wooden plank geometry with grain, trim & rivets
 * - Rarity-tiered materials (Common oak/iron, Rare mahogany/gold, Epic ironwood/amethyst, Legendary gilded/crimson gem)
 * - Barrel-curved arched lid rotating smoothly around its rear brass hinge axis (`openProgress` 0f..1f)
 * - Front metallic clasp, keyhole & rarity gem (plus arcane padlock seal when puzzle-locked)
 * - Volumetric light beam cone & radial particle sparkles while opening or highlighting
 */
fun DrawScope.drawTreasureChest(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  rarity: ChestRarity,
  openProgress: Float,
  openedIdle: Boolean = false,
  isSealed: Boolean = false,
  isHighlighted: Boolean = false,
  pulseAlpha: Float = 0.85f,
  particlePhase: Float = 0f,
) {
  val palette = chestPaletteForRarity(rarity)
  val clampedOpen = openProgress.coerceIn(0f, 1f)
  val dimFactor = if (openedIdle) 0.26f else 0f

  fun tone(c: Color): Color = if (dimFactor > 0f) lerp(c, Color(0xFF334155), dimFactor) else c

  val woodLight = tone(palette.woodLight)
  val woodMid = tone(palette.woodMid)
  val woodDark = tone(palette.woodDark)
  val woodGrain = tone(palette.woodGrain)
  val metalHi = tone(palette.metalHighlight)
  val metalMid = tone(palette.metalMid)
  val metalDark = tone(palette.metalDark)
  val liningColor = tone(palette.interiorLining)
  val glowColor = tone(palette.interiorGlow)

  // 2.5D Oblique Box Coordinates (front face + angled right depth face)
  val frontLeft = left + tileW * 0.13f
  val frontRight = left + tileW * 0.74f
  val depthDx = tileW * 0.15f
  val depthDy = -tileH * 0.10f
  val sideRight = frontRight + depthDx

  val seamY = top + tileH * 0.46f
  val baseBottomY = top + tileH * 0.78f
  val sideBottomY = baseBottomY + depthDy
  val sideSeamY = seamY + depthDy
  val boxW = frontRight - frontLeft
  val boxH = baseBottomY - seamY

  // Hinge pivot line along back top edge (top-left back to top-right back)
  val hingeLeftX = frontLeft + depthDx * 0.78f
  val hingeRightX = frontRight + depthDx * 0.78f
  val hingeY = seamY + depthDy * 0.78f

  // --- 1. REAR HINGES (visible behind/along back edge) ---
  val hingeColor = metalDark
  val hingePositions = listOf(0.24f, 0.76f)
  hingePositions.forEach { t ->
    val hx = hingeLeftX + (hingeRightX - hingeLeftX) * t
    drawRoundRect(
      color = hingeColor,
      topLeft = Offset(hx - tileW * 0.045f, hingeY - tileH * 0.03f),
      size = Size(tileW * 0.09f, tileH * 0.055f),
      cornerRadius = CornerRadius(2f, 2f),
    )
    drawLine(
      color = metalHi.copy(alpha = 0.7f),
      start = Offset(hx - tileW * 0.035f, hingeY - tileH * 0.01f),
      end = Offset(hx + tileW * 0.035f, hingeY - tileH * 0.01f),
      strokeWidth = 1.4f,
    )
  }

  // --- 2. LOWER BOX INTERIOR & RIM (exposed when lid rotates open) ---
  if (clampedOpen > 0.04f) {
    // Top wooden/metallic box rim polygon
    val topRimPath =
      acquireChestPathA().apply {
        moveTo(frontLeft, seamY)
        lineTo(frontLeft + depthDx, sideSeamY)
        lineTo(sideRight, sideSeamY)
        lineTo(frontRight, seamY)
        close()
      }
    drawPath(topRimPath, color = metalMid)

    // Recessed velvet-lined cavity inside the rim
    val inset = tileW * 0.045f
    val cavityPath =
      acquireChestPathA().apply {
        moveTo(frontLeft + inset, seamY - tileH * 0.01f)
        lineTo(frontLeft + depthDx * 0.85f + inset, sideSeamY + tileH * 0.015f)
        lineTo(sideRight - inset, sideSeamY + tileH * 0.015f)
        lineTo(frontRight - inset, seamY - tileH * 0.01f)
        close()
      }
    drawPath(cavityPath, color = liningColor)

    // Inner back wall depth shading
    val innerWallPath =
      acquireChestPathA().apply {
        moveTo(frontLeft + inset, seamY - tileH * 0.01f)
        lineTo(frontLeft + depthDx * 0.85f + inset, sideSeamY + tileH * 0.015f)
        lineTo(sideRight - inset, sideSeamY + tileH * 0.015f)
        lineTo(sideRight - inset, sideSeamY + tileH * 0.05f)
        lineTo(frontLeft + depthDx * 0.85f + inset, sideSeamY + tileH * 0.05f)
        close()
      }
    drawPath(innerWallPath, color = Color.Black.copy(alpha = 0.45f))

    // Glowing treasure coins & gems inside if actively opening (not yet emptied)
    if (!openedIdle) {
      val lootAlpha = ((clampedOpen - 0.06f) / 0.35f).coerceIn(0f, 1f)
      val lootCenterX = (frontLeft + sideRight) * 0.50f
      val lootCenterY = (seamY + sideSeamY) * 0.50f + tileH * 0.01f
      drawOval(
        brush =
          Brush.radialGradient(
            colors = listOf(glowColor.copy(alpha = 0.95f * lootAlpha), palette.auraGlow.copy(alpha = 0.5f * lootAlpha), Color.Transparent),
            center = Offset(lootCenterX, lootCenterY),
            radius = tileW * 0.28f,
          ),
        topLeft = Offset(frontLeft + inset * 1.4f, sideSeamY),
        size = Size((sideRight - frontLeft) - inset * 2.8f, tileH * 0.09f),
      )
      // Tiny gleaming gold coins & center gem inside cavity
      val coinOffsets = listOf(-0.12f, -0.04f, 0.05f, 0.13f)
      coinOffsets.forEachIndexed { idx, ox ->
        val cyOff = if (idx % 2 == 0) -0.005f else 0.012f
        drawCircle(
          color = Color(0xFFFDE047).copy(alpha = lootAlpha),
          radius = tileW * 0.036f,
          center = Offset(lootCenterX + tileW * ox, lootCenterY + tileH * cyOff),
        )
      }
      drawCircle(
        color = palette.lockGem.copy(alpha = lootAlpha),
        radius = tileW * 0.044f,
        center = Offset(lootCenterX, lootCenterY - tileH * 0.006f),
      )
    }
  }

  // --- 3. LOWER CHEST BODY (3D Front + Right Side Faces) ---
  // Front wooden plank face
  drawRect(
    brush = Brush.verticalGradient(listOf(woodLight, woodMid, woodDark), startY = seamY, endY = baseBottomY),
    topLeft = Offset(frontLeft, seamY),
    size = Size(boxW, boxH),
  )

  // Horizontal wooden plank seams & wood grain on front face
  for (p in 1..2) {
    val py = seamY + boxH * (p / 3f)
    drawLine(
      color = woodGrain.copy(alpha = 0.72f),
      start = Offset(frontLeft + 2f, py),
      end = Offset(frontRight - 2f, py),
      strokeWidth = 1.6f,
    )
    drawLine(
      color = woodLight.copy(alpha = 0.36f),
      start = Offset(frontLeft + 2f, py + 1.5f),
      end = Offset(frontRight - 2f, py + 1.5f),
      strokeWidth = 1.0f,
    )
  }
  // Subtle wood grain highlights
  drawLine(
    color = woodGrain.copy(alpha = 0.35f),
    start = Offset(frontLeft + boxW * 0.22f, seamY + boxH * 0.18f),
    end = Offset(frontLeft + boxW * 0.42f, seamY + boxH * 0.18f),
    strokeWidth = 1.1f,
  )
  drawLine(
    color = woodGrain.copy(alpha = 0.35f),
    start = Offset(frontLeft + boxW * 0.56f, seamY + boxH * 0.80f),
    end = Offset(frontLeft + boxW * 0.80f, seamY + boxH * 0.80f),
    strokeWidth = 1.1f,
  )

  // Right 3D angled side face
  val sideFacePath =
    acquireChestPathA().apply {
      moveTo(frontRight, seamY)
      lineTo(sideRight, sideSeamY)
      lineTo(sideRight, sideBottomY)
      lineTo(frontRight, baseBottomY)
      close()
    }
  drawPath(
    path = sideFacePath,
    brush = Brush.verticalGradient(listOf(woodMid, woodDark, woodGrain), startY = sideSeamY, endY = baseBottomY),
  )
  // Right side plank seams
  for (p in 1..2) {
    val frac = p / 3f
    drawLine(
      color = woodGrain.copy(alpha = 0.78f),
      start = Offset(frontRight + 1f, seamY + boxH * frac),
      end = Offset(sideRight - 1f, sideSeamY + boxH * frac),
      strokeWidth = 1.4f,
    )
  }

  // Right side metallic bottom/edge trim & carrying ring handle
  val sideBottomBand =
    acquireChestPathA().apply {
      moveTo(frontRight, baseBottomY - tileH * 0.055f)
      lineTo(sideRight, sideBottomY - tileH * 0.055f)
      lineTo(sideRight, sideBottomY)
      lineTo(frontRight, baseBottomY)
      close()
    }
  drawPath(sideBottomBand, color = metalDark)

  val ringCx = (frontRight + sideRight) * 0.50f
  val ringCy = (seamY + sideSeamY) * 0.50f + boxH * 0.44f
  drawCircle(
    color = metalMid,
    radius = tileW * 0.048f,
    center = Offset(ringCx, ringCy),
    style = Stroke(width = 2.0f),
  )
  drawCircle(color = metalHi, radius = tileW * 0.018f, center = Offset(ringCx, ringCy - tileW * 0.036f))

  // Front Metallic Bottom Border, Side Edge Trim & Corner Protectors
  val bandThickness = tileW * 0.068f
  // Left & Right front vertical corner bands
  drawRect(
    brush = Brush.horizontalGradient(listOf(metalHi, metalMid, metalDark), frontLeft, frontLeft + bandThickness),
    topLeft = Offset(frontLeft, seamY),
    size = Size(bandThickness, boxH),
  )
  drawRect(
    brush = Brush.horizontalGradient(listOf(metalDark, metalMid, metalHi), frontRight - bandThickness, frontRight),
    topLeft = Offset(frontRight - bandThickness, seamY),
    size = Size(bandThickness, boxH),
  )
  // Bottom metallic plinth bar
  drawRect(
    brush = Brush.verticalGradient(listOf(metalMid, metalDark), baseBottomY - tileH * 0.055f, baseBottomY),
    topLeft = Offset(frontLeft, baseBottomY - tileH * 0.055f),
    size = Size(boxW, tileH * 0.055f),
  )
  // Top horizontal seam trim bar
  drawRect(
    brush = Brush.verticalGradient(listOf(metalHi, metalMid), seamY, seamY + tileH * 0.052f),
    topLeft = Offset(frontLeft, seamY),
    size = Size(boxW, tileH * 0.052f),
  )

  // Vertical decorative metal reinforcement straps (at 28% and 72% across front face)
  val strapW = tileW * 0.058f
  val strapFracs = listOf(0.27f, 0.73f)
  strapFracs.forEach { frac ->
    val sx = frontLeft + boxW * frac - strapW * 0.5f
    drawRect(
      brush = Brush.horizontalGradient(listOf(metalDark, metalHi, metalDark), sx, sx + strapW),
      topLeft = Offset(sx, seamY),
      size = Size(strapW, boxH),
    )
    // Tiny metallic rivets
    drawCircle(metalHi, radius = 1.25f, center = Offset(sx + strapW * 0.5f, seamY + boxH * 0.30f))
    drawCircle(metalHi, radius = 1.25f, center = Offset(sx + strapW * 0.5f, seamY + boxH * 0.72f))
  }

  // Ornate Corner Protector Shields + Rivets
  val cornerSize = tileW * 0.105f
  val corners =
    listOf(
      Offset(frontLeft, seamY),
      Offset(frontRight - cornerSize, seamY),
      Offset(frontLeft, baseBottomY - cornerSize * 0.85f),
      Offset(frontRight - cornerSize, baseBottomY - cornerSize * 0.85f),
    )
  corners.forEach { cPos ->
    drawRoundRect(
      color = metalMid,
      topLeft = cPos,
      size = Size(cornerSize, cornerSize * 0.85f),
      cornerRadius = CornerRadius(2f, 2f),
    )
    drawCircle(metalHi, radius = 1.3f, center = Offset(cPos.x + cornerSize * 0.5f, cPos.y + cornerSize * 0.42f))
  }

  // Epic/Legendary engraved front rune emblem accent
  if (rarity == ChestRarity.EPIC || rarity == ChestRarity.LEGENDARY) {
    val crestColor = if (rarity == ChestRarity.EPIC) palette.lockGem else metalHi
    drawLine(
      color = crestColor.copy(alpha = 0.55f),
      start = Offset(frontLeft + boxW * 0.14f, seamY + boxH * 0.52f),
      end = Offset(frontLeft + boxW * 0.22f, seamY + boxH * 0.52f),
      strokeWidth = 1.6f,
    )
    drawLine(
      color = crestColor.copy(alpha = 0.55f),
      start = Offset(frontLeft + boxW * 0.78f, seamY + boxH * 0.52f),
      end = Offset(frontLeft + boxW * 0.86f, seamY + boxH * 0.52f),
      strokeWidth = 1.6f,
    )
  }

  // --- 4. VOLUMETRIC LIGHT BEAM & OPENING SPARKLES (emerging from chest interior!) ---
  if (clampedOpen > 0.12f && !openedIdle) {
    val beamStrength = ((clampedOpen - 0.12f) / 0.55f).coerceIn(0f, 1f)
    val cavityMidX = (frontLeft + sideRight) * 0.50f
    val cavityMidY = (seamY + sideSeamY) * 0.50f
    val beamTopY = top - tileH * (0.28f + 0.14f * beamStrength)
    val beamPath =
      acquireChestPathA().apply {
        moveTo(frontLeft + boxW * 0.18f, cavityMidY)
        lineTo(cavityMidX - tileW * 0.34f, beamTopY)
        lineTo(cavityMidX + tileW * 0.36f, beamTopY)
        lineTo(frontRight + depthDx * 0.45f - boxW * 0.14f, cavityMidY)
        close()
      }
    drawPath(
      path = beamPath,
      brush =
        Brush.verticalGradient(
          colors =
            listOf(
              Color.Transparent,
              palette.beamColor.copy(alpha = 0.38f * beamStrength),
              palette.beamColor.copy(alpha = 0.82f * beamStrength),
            ),
          startY = beamTopY,
          endY = cavityMidY,
        ),
    )
  }

  // --- 5. CURVED BARREL LID ROTATING AROUND REAR HINGE AXIS ---
  // Angle theta: 0 rad (closed) -> ~1.76 rad (~101 deg swung back on rear hinges)
  val theta = clampedOpen * 1.76f
  val cosT = cos(theta.toDouble()).toFloat()
  val sinT = sin(theta.toDouble()).toFloat()

  // Full lid arch height when closed
  val lidCrownH = tileH * 0.22f
  // Front lip coordinates projected around the rear hinge line!
  val frontLipXLeft = frontLeft + (hingeLeftX - frontLeft) * (1f - cosT) * 0.55f
  val frontLipXRight = frontRight + (hingeRightX - frontRight) * (1f - cosT) * 0.55f
  val frontLipY =
    seamY - tileH * 0.26f * sinT - tileH * 0.05f * (1f - cosT)
  val sideLipXRight = frontLipXRight + depthDx * (0.85f * cosT + 0.15f)
  val sideLipY =
    frontLipY + depthDy * (cosT * 0.9f)

  // Lid crown peak (curved barrel top arch apex)
  val archLift = lidCrownH * (0.88f * cosT.coerceAtLeast(0f) + 0.62f * sinT)
  val crownBackOffsetY = -tileH * 0.12f * sinT

  if (theta < 0.78f) {
    // Lid outer curved surface facing camera (closed to ~45 deg open)
    val tiltStretch = cosT.coerceAtLeast(0.15f)
    val lidFrontPeakY = frontLipY - lidCrownH * 0.82f * tiltStretch - tileH * 0.10f * sinT
    val lidSidePeakY = sideLipY - lidCrownH * 0.82f * tiltStretch - tileH * 0.10f * sinT

    // Side curved end-cap (3D right vaulted side of lid)
    val sideCapPath =
      acquireChestPathA().apply {
        moveTo(frontLipXRight, frontLipY)
        quadraticTo(
          (frontLipXRight + sideLipXRight) * 0.52f + tileW * 0.04f,
          (frontLipY + lidSidePeakY) * 0.50f - tileH * 0.04f,
          hingeRightX,
          hingeY - tileH * 0.04f * sinT,
        )
        lineTo(sideRight, sideSeamY)
        lineTo(frontLipXRight, frontLipY)
        close()
      }
    drawPath(
      path = sideCapPath,
      brush = Brush.verticalGradient(listOf(woodMid, woodDark), startY = lidSidePeakY, endY = sideLipY),
    )
    drawPath(path = sideCapPath, color = metalDark, style = Stroke(width = 1.6f))

    // Curved front/top barrel arch of the wooden lid
    val lidTopPath =
      acquireChestPathA().apply {
        moveTo(frontLipXLeft, frontLipY)
        quadraticTo(
          (frontLipXLeft + frontLipXRight) * 0.5f,
          lidFrontPeakY - tileH * 0.06f,
          frontLipXRight,
          frontLipY,
        )
        lineTo(hingeRightX, hingeY + crownBackOffsetY)
        quadraticTo(
          (hingeLeftX + hingeRightX) * 0.5f,
          hingeY + crownBackOffsetY - lidCrownH * 0.72f * tiltStretch,
          hingeLeftX,
          hingeY + crownBackOffsetY,
        )
        close()
      }
    drawPath(
      path = lidTopPath,
      brush = Brush.verticalGradient(listOf(woodLight, woodMid, woodDark), startY = lidFrontPeakY, endY = frontLipY),
    )

    // Front face of the curved barrel arch (lip + curved eave thickness)
    val lidFrontArchPath =
      acquireChestPathA().apply {
        moveTo(frontLipXLeft, frontLipY)
        quadraticTo(
          (frontLipXLeft + frontLipXRight) * 0.5f,
          lidFrontPeakY,
          frontLipXRight,
          frontLipY,
        )
        lineTo(frontLipXRight, frontLipY + tileH * 0.042f)
        lineTo(frontLipXLeft, frontLipY + tileH * 0.042f)
        close()
      }
    drawPath(
      path = lidFrontArchPath,
      brush = Brush.verticalGradient(listOf(woodLight, woodMid), startY = lidFrontPeakY, endY = frontLipY + tileH * 0.04f),
    )

    // Curved horizontal stave seam across lid dome
    val staveYFront = (frontLipY + lidFrontPeakY) * 0.50f
    val staveYBack = (hingeY + (hingeY - lidCrownH * 0.45f * tiltStretch)) * 0.50f + crownBackOffsetY
    drawLine(
      color = woodGrain.copy(alpha = 0.65f),
      start = Offset(frontLipXLeft + tileW * 0.05f, staveYFront),
      end = Offset(frontLipXRight - tileW * 0.05f, staveYFront),
      strokeWidth = 1.4f,
    )
    drawLine(
      color = woodLight.copy(alpha = 0.35f),
      start = Offset(hingeLeftX + tileW * 0.06f, staveYBack),
      end = Offset(hingeRightX - tileW * 0.06f, staveYBack),
      strokeWidth = 1.2f,
    )

    // Curved metallic edge binding & dual arched reinforcement straps over the barrel lid
    drawPath(path = lidFrontArchPath, color = metalMid, style = Stroke(width = 2.0f))
    // Lower lid rim metal trim
    drawLine(
      color = metalHi,
      start = Offset(frontLipXLeft, frontLipY + tileH * 0.022f),
      end = Offset(frontLipXRight, frontLipY + tileH * 0.022f),
      strokeWidth = 2.4f,
    )

    // Arched metal bands aligning with lower box vertical straps
    strapFracs.forEach { frac ->
      val fx = frontLipXLeft + (frontLipXRight - frontLipXLeft) * frac
      val bx = hingeLeftX + (hingeRightX - hingeLeftX) * frac
      val archApexX = (fx + bx) * 0.5f
      val archApexY = minOf(lidFrontPeakY, hingeY + crownBackOffsetY - lidCrownH * 0.5f) - tileH * 0.02f
      val strapCurve =
        acquireChestPathB().apply {
          moveTo(fx, frontLipY + tileH * 0.022f)
          quadraticTo(archApexX, archApexY, bx, hingeY + crownBackOffsetY)
        }
      drawPath(strapCurve, color = metalDark, style = Stroke(width = strapW + 1.2f, cap = StrokeCap.Round))
      drawPath(strapCurve, color = metalMid, style = Stroke(width = strapW * 0.72f, cap = StrokeCap.Round))
      drawCircle(metalHi, radius = 1.35f, center = Offset(fx, frontLipY - tileH * 0.01f))
    }
  } else {
    // Lid rotated past ~45 deg up to 101 deg: render rear wooden exterior arc + inner curved lid lining facing viewer!
    val swingBackY = hingeY - tileH * (0.28f * sinT + 0.04f)
    val lipTipY = frontLipY.coerceAtMost(hingeY - tileH * 0.16f)

    // Back curved wood shell rim peeking over the top
    val backLidShell =
      acquireChestPathA().apply {
        moveTo(hingeLeftX, hingeY)
        lineTo(frontLipXLeft, lipTipY)
        quadraticTo(
          (frontLipXLeft + frontLipXRight) * 0.5f,
          lipTipY - archLift * 0.42f,
          frontLipXRight,
          lipTipY,
        )
        lineTo(hingeRightX, hingeY)
        close()
      }
    drawPath(
      path = backLidShell,
      brush = Brush.verticalGradient(listOf(woodDark, woodMid), startY = lipTipY - archLift * 0.35f, endY = hingeY),
    )

    // Inner curved lid cavity (velvet-lined underside facing player!)
    val innerLidPath =
      acquireChestPathB().apply {
        moveTo(hingeLeftX + tileW * 0.03f, hingeY - tileH * 0.01f)
        lineTo(frontLipXLeft + tileW * 0.03f, lipTipY + tileH * 0.03f)
        quadraticTo(
          (frontLipXLeft + frontLipXRight) * 0.5f,
          (lipTipY + swingBackY) * 0.5f - tileH * 0.03f,
          frontLipXRight - tileW * 0.03f,
          lipTipY + tileH * 0.03f,
        )
        lineTo(hingeRightX - tileW * 0.03f, hingeY - tileH * 0.01f)
        close()
      }
    drawPath(path = innerLidPath, color = liningColor)

    // Metallic inner lid rim border & raised metal straps
    drawPath(path = backLidShell, color = metalMid, style = Stroke(width = 2.2f))
    drawLine(
      color = metalHi,
      start = Offset(frontLipXLeft, lipTipY + tileH * 0.02f),
      end = Offset(frontLipXRight, lipTipY + tileH * 0.02f),
      strokeWidth = 2.2f,
    )

    // Hinged upper clasp sticking up from the open lid rim!
    val claspCx = (frontLipXLeft + frontLipXRight) * 0.5f
    drawRoundRect(
      color = metalMid,
      topLeft = Offset(claspCx - tileW * 0.045f, lipTipY - tileH * 0.025f),
      size = Size(tileW * 0.09f, tileH * 0.055f),
      cornerRadius = CornerRadius(2f, 2f),
    )
    drawCircle(metalHi, radius = 1.6f, center = Offset(claspCx, lipTipY))
  }

  // --- 6. DETAILED FRONT LOCKING MECHANISM ---
  val lockCx = (frontLeft + frontRight) * 0.5f
  val lockPlateW = tileW * 0.16f
  val lockPlateH = tileH * 0.15f
  val lockPlateTop = seamY + tileH * 0.01f

  // Fixed lower lock escutcheon plate
  drawRoundRect(
    color = metalDark,
    topLeft = Offset(lockCx - lockPlateW * 0.5f - 1f, lockPlateTop - 1f),
    size = Size(lockPlateW + 2f, lockPlateH + 2f),
    cornerRadius = CornerRadius(4f, 4f),
  )
  drawRoundRect(
    brush = Brush.verticalGradient(listOf(metalHi, metalMid, metalDark), lockPlateTop, lockPlateTop + lockPlateH),
    topLeft = Offset(lockCx - lockPlateW * 0.5f, lockPlateTop),
    size = Size(lockPlateW, lockPlateH),
    cornerRadius = CornerRadius(3.5f, 3.5f),
  )
  // Dark keyhole slot inside lower plate
  drawCircle(
    color = Color(0xFF0F172A),
    radius = tileW * 0.023f,
    center = Offset(lockCx, lockPlateTop + lockPlateH * 0.55f),
  )
  drawRect(
    color = Color(0xFF0F172A),
    topLeft = Offset(lockCx - tileW * 0.012f, lockPlateTop + lockPlateH * 0.56f),
    size = Size(tileW * 0.024f, lockPlateH * 0.30f),
  )

  // Upper clasp & rarity gem when closed (or partially lifted during early rotation)
  if (theta < 0.78f) {
    val haspY = frontLipY + tileH * 0.008f
    val haspH = tileH * 0.075f
    drawRoundRect(
      color = metalHi,
      topLeft = Offset(lockCx - lockPlateW * 0.38f, haspY),
      size = Size(lockPlateW * 0.76f, haspH),
      cornerRadius = CornerRadius(3f, 3f),
    )
    drawCircle(
      color = if (isSealed) Color(0xFFEF4444) else tone(palette.lockGem),
      radius = tileW * 0.032f,
      center = Offset(lockCx, haspY + haspH * 0.52f),
    )
    if (!openedIdle) {
      drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = tileW * 0.011f,
        center = Offset(lockCx - tileW * 0.010f, haspY + haspH * 0.42f),
      )
    }
  }

  // Arcane Seal Chain indicator when puzzle-locked
  if (isSealed && !openedIdle && clampedOpen < 0.05f) {
    val sealColor = Color(0xFFEF4444).copy(alpha = 0.75f * pulseAlpha)
    drawLine(
      color = sealColor,
      start = Offset(frontLeft + tileW * 0.04f, seamY + boxH * 0.16f),
      end = Offset(frontRight - tileW * 0.04f, seamY + boxH * 0.44f),
      strokeWidth = 2.4f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = sealColor,
      start = Offset(frontRight - tileW * 0.04f, seamY + boxH * 0.16f),
      end = Offset(frontLeft + tileW * 0.04f, seamY + boxH * 0.44f),
      strokeWidth = 2.4f,
      cap = StrokeCap.Round,
    )
  }

  // --- 7. AMBIENT GLOW SPARKLES & OPENING PARTICLE BURST ---
  if (!openedIdle) {
    val cx = (frontLeft + sideRight) * 0.50f
    if (clampedOpen > 0.15f) {
      // Dynamic opening particle burst
      val burstT = ((clampedOpen - 0.15f) / 0.85f).coerceIn(0f, 1f)
      val fade = (1f - (burstT * 0.65f)).coerceIn(0.25f, 1f)
      val angles = listOf(-2.45f, -2.05f, -1.72f, -1.35f, -0.95f, -0.62f, -2.75f, -0.35f)
      angles.forEachIndexed { idx, ang ->
        val dist = tileW * (0.14f + burstT * (0.44f + (idx % 3) * 0.14f))
        val px = cx + cos(ang.toDouble()).toFloat() * dist
        val py = (seamY - tileH * 0.06f) + sin(ang.toDouble()).toFloat() * dist - tileH * burstT * 0.16f
        val pColor = if (idx % 2 == 0) palette.sparkleColor else palette.auraGlow
        val pSize = tileW * (0.046f - burstT * 0.018f).coerceAtLeast(0.02f)
        drawSparkleStar(center = Offset(px, py), radius = pSize, color = pColor.copy(alpha = fade))
      }
    } else if (!isSealed && (rarity != ChestRarity.COMMON || isHighlighted)) {
      // Gentle idle ambient glint motes around unopened chests
      val glintAngle = particlePhase * 2f * PI.toFloat()
      val glint1X = cx + cos(glintAngle) * tileW * 0.34f
      val glint1Y = seamY - tileH * 0.24f + sin(glintAngle * 2f) * tileH * 0.08f
      drawSparkleStar(
        center = Offset(glint1X, glint1Y),
        radius = tileW * 0.042f,
        color = palette.sparkleColor.copy(alpha = 0.80f * pulseAlpha),
      )
      if (rarity == ChestRarity.EPIC || rarity == ChestRarity.LEGENDARY) {
        val glint2X = cx - cos(glintAngle + 1.8f) * tileW * 0.30f
        val glint2Y = seamY - tileH * 0.34f - sin(glintAngle) * tileH * 0.07f
        drawSparkleStar(
          center = Offset(glint2X, glint2Y),
          radius = tileW * 0.036f,
          color = palette.auraGlow.copy(alpha = 0.72f * pulseAlpha),
        )
      }
    }
  }

  // --- 8. INTERACTION INDICATOR CHEVRON WHEN PLAYER IS WITHIN RANGE ---
  if (isHighlighted && !openedIdle && clampedOpen < 0.08f) {
    val indicatorColor = if (isSealed) Color(0xFFF87171) else palette.auraGlow
    val cx = (frontLeft + frontRight) * 0.50f
    val floatY = top - tileH * 0.10f - pulseAlpha * tileH * 0.06f
    val diamond =
      acquireChestPathA().apply {
        moveTo(cx, floatY - tileH * 0.07f)
        lineTo(cx + tileW * 0.08f, floatY)
        lineTo(cx, floatY + tileH * 0.07f)
        lineTo(cx - tileW * 0.08f, floatY)
        close()
      }
    drawPath(diamond, color = indicatorColor.copy(alpha = 0.92f))
    drawPath(diamond, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.6f))
  }
}

private fun DrawScope.drawSparkleStar(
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
