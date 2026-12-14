package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureTileType
import com.example.domain.model.ChestRarity
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.TileType
import com.example.domain.model.TimeOfDay
import com.example.domain.model.WeatherState
import com.example.domain.model.WorldZone
import com.example.domain.world.NpcAvailability
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.world.AdventureWorldEngine
import com.example.world.FacingDirection
import com.example.world.NearbyInteraction
import com.example.world.PlayerCharacterState
import com.example.world.TrainerSpriteSheet
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Computed camera transform and visible tile culling bounds for a zoomable 2.5D tile overworld.
 */
data class OverworldCamera(
  val tileW: Float,
  val tileH: Float,
  val offsetX: Float,
  val offsetY: Float,
  val minCol: Int,
  val maxCol: Int,
  val minRow: Int,
  val maxRow: Int,
) {
  /** Inverse-projects a canvas tap coordinate back to a clamped `(col, row)` grid tile. */
  fun screenToTile(tapX: Float, tapY: Float, cols: Int, rows: Int): Pair<Int, Int> {
    if (tileW <= 0f || tileH <= 0f || cols <= 0 || rows <= 0) return 0 to 0
    val tx = floor((tapX - offsetX) / tileW).toInt().coerceIn(0, cols - 1)
    val ty = floor((tapY - offsetY) / tileH).toInt().coerceIn(0, rows - 1)
    return tx to ty
  }

  fun tileLeft(col: Int): Float = offsetX + col * tileW
  fun tileTop(row: Int): Float = offsetY + row * tileH
}

/**
 * Smooth follow camera clamped to map edges. At `zoom == 1f`, shows the full map centered.
 * At `zoom > 1f` (e.g. `1.4f`), tracks `(focusX, focusY)` smoothly with 1-tile canopy culling margin.
 */
fun computeOverworldCamera(
  canvasW: Float,
  canvasH: Float,
  cols: Int,
  rows: Int,
  focusX: Float,
  focusY: Float,
  zoom: Float,
  preserveSquareTiles: Boolean = false,
): OverworldCamera {
  val safeCols = cols.coerceAtLeast(1)
  val safeRows = rows.coerceAtLeast(1)
  val clampedZoom = zoom.coerceIn(1f, 2.2f)
  val baseTileW: Float
  val baseTileH: Float
  if (preserveSquareTiles && canvasW > 0f && canvasH > 0f) {
    // At overview zoom (~1.0x), fit entire map cleanly; when zoomed in (>1.05x), fill edge-to-edge.
    val squareBase =
      if (clampedZoom <= 1.05f) minOf(canvasW / safeCols.toFloat(), canvasH / safeRows.toFloat())
      else maxOf(canvasW / safeCols.toFloat(), canvasH / safeRows.toFloat()) * (clampedZoom / 1.35f).coerceAtLeast(1f)
    baseTileW = squareBase
    baseTileH = squareBase
  } else {
    baseTileW = (canvasW / safeCols.toFloat()) * clampedZoom
    baseTileH = (canvasH / safeRows.toFloat()) * clampedZoom
  }
  val tileW = baseTileW
  val tileH = baseTileH
  val worldW = tileW * safeCols
  val worldH = tileH * safeRows

  val offsetX =
    if (worldW <= canvasW) {
      (canvasW - worldW) * 0.5f
    } else {
      val desiredX = canvasW * 0.5f - (focusX + 0.5f) * tileW
      desiredX.coerceIn(canvasW - worldW, 0f)
    }
  val offsetY =
    if (worldH <= canvasH) {
      (canvasH - worldH) * 0.5f
    } else {
      val desiredY = canvasH * 0.5f - (focusY + 0.5f) * tileH
      desiredY.coerceIn(canvasH - worldH, 0f)
    }

  val minCol = (floor(-offsetX / tileW).toInt() - 1).coerceIn(0, safeCols - 1)
  val maxCol = (floor((canvasW - offsetX) / tileW).toInt() + 1).coerceIn(0, safeCols - 1)
  val minRow = (floor(-offsetY / tileH).toInt() - 1).coerceIn(0, safeRows - 1)
  val maxRow = (floor((canvasH - offsetY) / tileH).toInt() + 1).coerceIn(0, safeRows - 1)

  return OverworldCamera(
    tileW = tileW,
    tileH = tileH,
    offsetX = offsetX,
    offsetY = offsetY,
    minCol = minCol,
    maxCol = maxCol,
    minRow = minRow,
    maxRow = maxRow,
  )
}

/** Shared nearest-neighbor crisp pixel blit with +1px optional seam bleed for tiled terrain. */
private fun DrawScope.drawCrispSprite(
  image: ImageBitmap,
  left: Float,
  top: Float,
  width: Float,
  height: Float,
  seamPad: Int = 0,
) {
  val dstX = left.roundToInt()
  val dstY = top.roundToInt()
  val dstW = (width.roundToInt() + seamPad).coerceAtLeast(1)
  val dstH = (height.roundToInt() + seamPad).coerceAtLeast(1)
  drawImage(
    image = image,
    dstOffset = IntOffset(dstX, dstY),
    dstSize = IntSize(dstW, dstH),
    filterQuality = FilterQuality.None,
  )
}

/** Draws a 2.5D pixel-art tree sprite anchored to the bottom of its tile. */
private fun DrawScope.drawPixelTree(
  sprite: ImageBitmap,
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  swayPx: Float = 0f,
) {
  val w = tileW * 1.38f
  val h = w * (PixelArtNaturePropsAtlas.TREE_H.toFloat() / PixelArtNaturePropsAtlas.TREE_W.toFloat())
  val dstLeft = left + (tileW - w) * 0.5f + swayPx
  val dstTop = top + tileH * 1.06f - h
  drawCrispSprite(sprite, dstLeft, dstTop, w, h)
}

/** Draws a 2.5D pixel-art RPG building (36x40) slightly taller than its tile for authentic depth. */
private fun DrawScope.drawPixelBuilding(
  sprite: ImageBitmap,
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
) {
  val w = tileW * 1.24f
  val h = w * (40f / 36f)
  val dstLeft = left + (tileW - w) * 0.5f
  val dstTop = top + tileH * 1.02f - h
  drawCrispSprite(sprite, dstLeft, dstTop, w, h)
}

/** Auto-tiles raised earth/sand shoreline banks and animated foam pixels along non-water neighbors. */
private fun DrawScope.drawWaterShorelineEdges(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  palette: BiomeTerrainPalette,
  northLand: Boolean,
  southLand: Boolean,
  westLand: Boolean,
  eastLand: Boolean,
  waterFrame: Int,
) {
  val bankDark = Color(palette.bankDark)
  val bankLight = Color(palette.bankLight)
  val foam = Color(palette.waterFoam).copy(alpha = 0.72f)
  val lip = (tileH * 0.14f).coerceAtLeast(2f)
  val foamW = (tileH * 0.08f).coerceAtLeast(1.5f)
  val pulseShift = if (waterFrame % 2 == 0) 0f else foamW * 0.55f

  if (northLand) {
    drawRect(bankLight, Offset(left, top), Size(tileW + 1f, lip * 0.65f))
    drawRect(bankDark, Offset(left, top + lip * 0.65f), Size(tileW + 1f, lip * 0.55f))
    drawRect(foam, Offset(left + tileW * 0.12f, top + lip * 1.2f + pulseShift), Size(tileW * 0.76f, foamW))
  }
  if (southLand) {
    drawRect(bankDark, Offset(left, top + tileH - lip * 0.75f), Size(tileW + 1f, lip * 0.85f))
    drawRect(foam, Offset(left + tileW * 0.15f, top + tileH - lip - pulseShift), Size(tileW * 0.7f, foamW))
  }
  if (westLand) {
    drawRect(bankDark, Offset(left, top), Size(lip * 0.72f, tileH + 1f))
    drawRect(foam, Offset(left + lip * 0.75f + pulseShift, top + tileH * 0.16f), Size(foamW, tileH * 0.68f))
  }
  if (eastLand) {
    drawRect(bankDark, Offset(left + tileW - lip * 0.72f, top), Size(lip * 0.82f, tileH + 1f))
    drawRect(foam, Offset(left + tileW - lip - pulseShift, top + tileH * 0.16f), Size(foamW, tileH * 0.68f))
  }
}

/** Auto-tiles soft organic grass overhang borders along edges where a dirt path meets grass/nature. */
private fun DrawScope.drawPathTransitions(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  palette: BiomeTerrainPalette,
  northGrass: Boolean,
  southGrass: Boolean,
  westGrass: Boolean,
  eastGrass: Boolean,
) {
  val border = Color(palette.pathBorder).copy(alpha = 0.55f)
  val overhang = Color(palette.grassMid)
  val tip = Color(palette.grassBright)
  val edge = (tileH * 0.11f).coerceAtLeast(1.8f)

  if (northGrass) {
    drawRect(overhang, Offset(left, top), Size(tileW + 1f, edge * 0.6f))
    drawRect(border, Offset(left, top + edge * 0.6f), Size(tileW + 1f, edge * 0.45f))
  }
  if (southGrass) {
    drawRect(border, Offset(left, top + tileH - edge * 0.9f), Size(tileW + 1f, edge * 0.4f))
    drawRect(tip, Offset(left, top + tileH - edge * 0.5f), Size(tileW + 1f, edge * 0.6f))
  }
  if (westGrass) {
    drawRect(overhang, Offset(left, top), Size(edge * 0.6f, tileH + 1f))
    drawRect(border, Offset(left + edge * 0.6f, top), Size(edge * 0.4f, tileH + 1f))
  }
  if (eastGrass) {
    drawRect(overhang, Offset(left + tileW - edge * 0.6f, top), Size(edge * 0.7f, tileH + 1f))
    drawRect(border, Offset(left + tileW - edge, top), Size(edge * 0.4f, tileH + 1f))
  }
}

/** Crisp 16-bit pixel corner-bracket indicator for the active nearby interactable tile. */
private fun DrawScope.drawPixelInteractionBrackets(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  pulseAlpha: Float,
) {
  val color = GoldenCompass.copy(alpha = (0.55f + pulseAlpha * 0.45f).coerceIn(0f, 1f))
  val shadow = Color(0xFF1E1408).copy(alpha = 0.65f)
  val arm = (tileW * 0.24f).coerceAtLeast(4f)
  val thick = (tileW * 0.085f).coerceAtLeast(2.2f)
  val pad = 1.5f

  // Top-left
  drawRect(shadow, Offset(left + pad + 1f, top + pad + 1f), Size(arm, thick))
  drawRect(color, Offset(left + pad, top + pad), Size(arm, thick))
  drawRect(color, Offset(left + pad, top + pad), Size(thick, arm))
  // Top-right
  drawRect(color, Offset(left + tileW - pad - arm, top + pad), Size(arm, thick))
  drawRect(color, Offset(left + tileW - pad - thick, top + pad), Size(thick, arm))
  // Bottom-left
  drawRect(color, Offset(left + pad, top + tileH - pad - thick), Size(arm, thick))
  drawRect(color, Offset(left + pad, top + tileH - pad - arm), Size(thick, arm))
  // Bottom-right
  drawRect(color, Offset(left + tileW - pad - arm, top + tileH - pad - thick), Size(arm, thick))
  drawRect(color, Offset(left + tileW - pad - thick, top + tileH - pad - arm), Size(thick, arm))
}

/** Draws subtle pixel smoke puffs rising from a house chimney. */
private fun DrawScope.drawChimneySmoke(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  phase: Float,
) {
  val baseX = left + tileW * 0.72f
  val baseY = top - tileH * 0.24f
  for (i in 0 until 3) {
    val t = (phase + i * 0.33f) % 1f
    val px = baseX + sin((t * 6.28f + i).toDouble()).toFloat() * tileW * 0.08f + t * tileW * 0.14f
    val py = baseY - t * tileH * 0.38f
    val r = (tileW * (0.055f + t * 0.05f)).coerceAtLeast(1.8f)
    drawRect(
      color = Color.White.copy(alpha = (1f - t) * 0.42f),
      topLeft = Offset(px - r, py - r),
      size = Size(r * 2f, r * 2f),
    )
  }
}

/** Draws deterministic decorative ground flora/mushrooms/stumps on walkable edges without cluttering paths. */
private fun DrawScope.drawNaturalGroundDetail(
  x: Int,
  y: Int,
  seed: Int,
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  nearTree: Boolean,
) {
  val h = pixelHash(x, y, seed)
  val mod = h % 29
  val detail: ImageBitmap? =
    when {
      nearTree && mod == 0 -> PixelArtTerrainAtlas.redMushrooms
      nearTree && mod == 1 -> PixelArtTerrainAtlas.brownMushrooms
      nearTree && mod == 2 -> PixelArtTerrainAtlas.mossyPebbles
      mod == 4 -> PixelArtTerrainAtlas.wildflowersYellow
      mod == 7 -> PixelArtTerrainAtlas.wildflowersWhite
      mod == 11 -> PixelArtTerrainAtlas.wildflowersPink
      else -> null
    }
  if (detail != null) {
    val sz = tileW * 0.56f
    val ox = ((h ushr 4) % 3) * tileW * 0.12f
    val oy = ((h ushr 7) % 3) * tileH * 0.12f
    drawCrispSprite(detail, left + tileW * 0.10f + ox, top + tileH * 0.12f + oy, sz, sz)
  }
}

/**
 * Draws a subtle tall-grass footstep rustle parting burst when the player stands inside tall grass.
 */
private fun DrawScope.drawGrassRustle(
  left: Float,
  top: Float,
  tileW: Float,
  tileH: Float,
  palette: BiomeTerrainPalette,
  isMoving: Boolean,
  pulseAlpha: Float,
) {
  val spread = if (isMoving) 0.14f else 0.06f
  val bladeColor = Color(palette.tallGrassTip).copy(alpha = 0.85f)
  val darkColor = Color(palette.tallGrassLight).copy(alpha = 0.78f)
  val bx = left + tileW * 0.5f
  val by = top + tileH * 0.78f
  val p = (tileW * 0.075f).coerceAtLeast(2f)
  val lift = pulseAlpha * tileH * 0.05f
  drawRect(darkColor, Offset(bx - tileW * (0.28f + spread), by - lift), Size(p * 1.4f, p))
  drawRect(bladeColor, Offset(bx - tileW * (0.34f + spread), by - p - lift), Size(p, p))
  drawRect(darkColor, Offset(bx + tileW * (0.20f + spread), by - lift), Size(p * 1.4f, p))
  drawRect(bladeColor, Offset(bx + tileW * (0.28f + spread), by - p - lift), Size(p, p))
}

/**
 * Full 8-layer crisp 16-bit pixel-art overworld renderer for **Open Adventure Mode**.
 */
fun DrawScope.drawAdventurePixelOverworld(
  location: AdventureLocation,
  progress: ExplorationProgress,
  timeOfDay: TimeOfDay,
  npcAvailabilityById: Map<String, NpcAvailability>,
  characterState: PlayerCharacterState,
  nearbyInteraction: NearbyInteraction?,
  openingChestTile: Pair<Int, Int>?,
  chestOpenProgress: Float,
  animPlayerX: Float,
  animPlayerY: Float,
  camera: OverworldCamera,
  biome: NatureBiome,
  waterFrame: Int,
  grassFrame: Int,
  portalFrame: Int,
  smokePhase: Float,
  windSway: Float,
  pulseAlpha: Float,
  idleBobPx: Float,
  particlePhase: Float,
) {
  val rows = location.grid.size
  val cols = location.grid.firstOrNull()?.size ?: return
  val terrain = PixelArtTerrainAtlas.forBiome(biome)
  val props = PixelArtNaturePropsAtlas.forBiome(biome)
  val locSeed = location.id.hashCode()
  val isNightOrDusk = timeOfDay == TimeOfDay.DUSK || timeOfDay == TimeOfDay.NIGHT
  val tileW = camera.tileW
  val tileH = camera.tileH

  fun tileAt(x: Int, y: Int): AdventureTileType? =
    if (y in 0 until rows && x in 0 until cols) location.grid[y][x] else null

  fun isPathLike(t: AdventureTileType?): Boolean =
    t == AdventureTileType.PATH ||
      t == AdventureTileType.HOUSE ||
      t == AdventureTileType.MART ||
      t == AdventureTileType.SHRINE ||
      t == AdventureTileType.LOCKED_DOOR ||
      t == AdventureTileType.CHECKPOINT ||
      t == AdventureTileType.EXIT_PORTAL ||
      t == AdventureTileType.DUNGEON_ENTRANCE

  clipRect {
    // Fill backdrop with deep biome turf so zoom rounding never flashes white
    drawRect(Color(terrain.palette.grassDeep), size = size)

    // --- LAYER 1: Ground Terrain ---
    for (y in camera.minRow..camera.maxRow) {
      for (x in camera.minCol..camera.maxCol) {
        val tile = location.grid[y][x]
        val left = camera.tileLeft(x)
        val top = camera.tileTop(y)
        val h = pixelHash(x, y, locSeed)
        val groundBmp =
          when (tile) {
            AdventureTileType.TREE -> terrain.darkTurfVariants[h % terrain.darkTurfVariants.size]
            AdventureTileType.SAND -> terrain.sandVariants[h % terrain.sandVariants.size]
            AdventureTileType.WATER -> terrain.waterFrames[(waterFrame + (h % 2)) % terrain.waterFrames.size]
            AdventureTileType.PATH -> terrain.pathVariants[h % terrain.pathVariants.size]
            else -> terrain.grassVariants[h % terrain.grassVariants.size]
          }
        drawCrispSprite(groundBmp, left, top, tileW, tileH, seamPad = 1)
      }
    }

    // --- LAYER 2: Water Transitions, Shoreline Banks, Lily Pads & Reeds ---
    for (y in camera.minRow..camera.maxRow) {
      for (x in camera.minCol..camera.maxCol) {
        if (location.grid[y][x] != AdventureTileType.WATER) continue
        val left = camera.tileLeft(x)
        val top = camera.tileTop(y)
        val nLand = tileAt(x, y - 1) != null && tileAt(x, y - 1) != AdventureTileType.WATER
        val sLand = tileAt(x, y + 1) != null && tileAt(x, y + 1) != AdventureTileType.WATER
        val wLand = tileAt(x - 1, y) != null && tileAt(x - 1, y) != AdventureTileType.WATER
        val eLand = tileAt(x + 1, y) != null && tileAt(x + 1, y) != AdventureTileType.WATER
        drawWaterShorelineEdges(left, top, tileW, tileH, terrain.palette, nLand, sLand, wLand, eLand, waterFrame)

        if (biome != NatureBiome.EMBER_VOLCANIC) {
          val h = pixelHash(x, y, locSeed + 313)
          when {
            (nLand || wLand) && h % 7 == 0 ->
              drawCrispSprite(PixelArtTerrainAtlas.cattailReeds, left + tileW * 0.1f, top + tileH * 0.05f, tileW * 0.58f, tileH * 0.58f)
            h % 11 == 0 ->
              drawCrispSprite(PixelArtTerrainAtlas.lilyPadLotus, left + tileW * 0.22f, top + tileH * 0.26f, tileW * 0.56f, tileH * 0.56f)
            h % 13 == 0 ->
              drawCrispSprite(PixelArtTerrainAtlas.lilyPadPlain, left + tileW * 0.26f, top + tileH * 0.28f, tileW * 0.48f, tileH * 0.48f)
          }
        }
      }
    }

    // --- LAYER 3: Path Auto-Tile Transitions & Environmental Ground Decorations ---
    for (y in camera.minRow..camera.maxRow) {
      for (x in camera.minCol..camera.maxCol) {
        val tile = location.grid[y][x]
        val left = camera.tileLeft(x)
        val top = camera.tileTop(y)

        if (tile == AdventureTileType.PATH) {
          drawPathTransitions(
            left = left,
            top = top,
            tileW = tileW,
            tileH = tileH,
            palette = terrain.palette,
            northGrass = !isPathLike(tileAt(x, y - 1)) && tileAt(x, y - 1) != AdventureTileType.WATER,
            southGrass = !isPathLike(tileAt(x, y + 1)) && tileAt(x, y + 1) != AdventureTileType.WATER,
            westGrass = !isPathLike(tileAt(x - 1, y)) && tileAt(x - 1, y) != AdventureTileType.WATER,
            eastGrass = !isPathLike(tileAt(x + 1, y)) && tileAt(x + 1, y) != AdventureTileType.WATER,
          )
          val nearTree =
            tileAt(x - 1, y) == AdventureTileType.TREE ||
              tileAt(x + 1, y) == AdventureTileType.TREE ||
              tileAt(x, y - 1) == AdventureTileType.TREE
          drawNaturalGroundDetail(x, y, locSeed + 71, left, top, tileW, tileH, nearTree)
        } else if (tile == AdventureTileType.SAND) {
          val h = pixelHash(x, y, locSeed + 99)
          if (h % 13 == 0) {
            drawCrispSprite(PixelArtTerrainAtlas.mossyPebbles, left + tileW * 0.25f, top + tileH * 0.28f, tileW * 0.45f, tileH * 0.45f)
          }
        } else if (tile == AdventureTileType.CHEST) {
          val treasure = location.treasures.firstOrNull { it.x == x && it.y == y }
          val opened = treasure != null && treasure.id in progress.collectedTreasureIds
          val isSealed =
            treasure?.requiresPuzzleId != null && treasure.requiresPuzzleId !in progress.solvedPuzzleIds
          val isHighlighted = nearbyInteraction?.tileX == x && nearbyInteraction.tileY == y
          drawChestGroundBase(
            left = left,
            top = top,
            tileW = tileW,
            tileH = tileH,
            rarity = treasure?.rarity ?: ChestRarity.COMMON,
            opened = opened,
            isSealed = isSealed,
            isHighlighted = isHighlighted && !opened,
            pulseAlpha = pulseAlpha,
          )
        }
      }
    }

    // --- LAYER 4: Animated Tall Grass & Low Vegetation ---
    for (y in camera.minRow..camera.maxRow) {
      for (x in camera.minCol..camera.maxCol) {
        if (location.grid[y][x] != AdventureTileType.GRASS) continue
        val left = camera.tileLeft(x)
        val top = camera.tileTop(y)
        val h = pixelHash(x, y, locSeed + 17)
        val frame = terrain.tallGrassFrames[(grassFrame + (h % 3)) % terrain.tallGrassFrames.size]
        val pad = tileW * 0.08f
        drawCrispSprite(frame, left - pad, top - pad * 1.4f, tileW + pad * 2f, tileH + pad * 2f)
      }
    }

    // --- LAYERS 5 & 6: Y-Sorted 2.5D Buildings, Trees, Objects, NPCs & Player ---
    val playerDepthRow = animPlayerY.roundToInt().coerceIn(0, rows - 1)
    val playerCol = animPlayerX.roundToInt().coerceIn(0, cols - 1)
    val bob = if (characterState.isMoving) 0f else idleBobPx

    for (y in camera.minRow..camera.maxRow) {
      for (x in camera.minCol..camera.maxCol) {
        val tile = location.grid[y][x]
        val left = camera.tileLeft(x)
        val top = camera.tileTop(y)
        val h = pixelHash(x, y, locSeed + 41)
        val solvedAtTile =
          AdventureWorldEngine.findPuzzleAffectingTile(location, x, y)?.id in progress.solvedPuzzleIds
        val isTargetHighlighted = nearbyInteraction?.tileX == x && nearbyInteraction.tileY == y

        when (tile) {
          AdventureTileType.TREE -> {
            // Mix 4 pixel-art tree archetypes + occasional forest stump/bush on inner pockets
            val treeMod = h % 19
            if (treeMod == 0 && x in 1 until (cols - 1) && y in 1 until (rows - 1)) {
              drawCrispSprite(PixelArtTerrainAtlas.treeStump, left + tileW * 0.14f, top + tileH * 0.18f, tileW * 0.72f, tileH * 0.72f)
            } else if (treeMod == 1 && x in 1 until (cols - 1) && y in 1 until (rows - 1)) {
              val bush = props.bushes[h % props.bushes.size]
              drawCrispSprite(bush, left + tileW * 0.06f, top + tileH * 0.12f, tileW * 0.88f, tileH * 0.80f)
            } else {
              val tree = props.trees[h % props.trees.size]
              val swayPx = windSway * ((h % 3) * 0.45f)
              drawPixelTree(tree.full, left, top, tileW, tileH, swayPx)
            }
          }
          AdventureTileType.ROCK_WALL -> {
            val boulder = props.boulders[h % props.boulders.size]
            drawCrispSprite(boulder, left - tileW * 0.04f, top - tileH * 0.08f, tileW * 1.08f, tileH * 1.08f)
          }
          AdventureTileType.LAVA_ROCK -> {
            val lava = PixelArtNaturePropsAtlas.lavaRockFrames[(waterFrame / 2) % 2]
            drawCrispSprite(lava, left - tileW * 0.03f, top - tileH * 0.05f, tileW * 1.06f, tileH * 1.06f)
          }
          AdventureTileType.HOUSE -> {
            drawPixelBuilding(
              if (isNightOrDusk) PixelArtNaturePropsAtlas.houseNight else PixelArtNaturePropsAtlas.houseDay,
              left, top, tileW, tileH,
            )
            drawChimneySmoke(left, top, tileW, tileH, (smokePhase + (h % 5) * 0.19f) % 1f)
          }
          AdventureTileType.MART -> {
            drawPixelBuilding(
              if (isNightOrDusk) PixelArtNaturePropsAtlas.martNight else PixelArtNaturePropsAtlas.martDay,
              left, top, tileW, tileH,
            )
          }
          AdventureTileType.SHRINE -> {
            drawPixelBuilding(
              if (isNightOrDusk) PixelArtNaturePropsAtlas.healingCenterNight else PixelArtNaturePropsAtlas.healingCenterDay,
              left, top, tileW, tileH,
            )
          }
          AdventureTileType.LEGENDARY_ALTAR -> {
            val caught =
              location.legendarySpeciesId != null &&
                location.legendarySpeciesId in progress.caughtLegendaryIds
            val statue = if (caught) PixelArtNaturePropsAtlas.shrineDormant else PixelArtNaturePropsAtlas.shrineActive
            drawCrispSprite(statue, left - tileW * 0.10f, top - tileH * 0.28f, tileW * 1.20f, tileH * 1.32f)
          }
          AdventureTileType.DUNGEON_ENTRANCE,
          AdventureTileType.EXIT_PORTAL -> {
            val portal = PixelArtNaturePropsAtlas.portalVioletFrames[portalFrame % 3]
            drawCrispSprite(portal, left + tileW * 0.02f, top - tileH * 0.04f, tileW * 0.96f, tileH * 0.96f)
          }
          AdventureTileType.SWITCH -> {
            val sw = if (solvedAtTile) PixelArtNaturePropsAtlas.switchOn else PixelArtNaturePropsAtlas.switchOff
            drawCrispSprite(sw, left + tileW * 0.10f, top + tileH * 0.08f, tileW * 0.80f, tileH * 0.80f)
          }
          AdventureTileType.CHECKPOINT -> {
            drawCrispSprite(PixelArtNaturePropsAtlas.checkpoint, left + tileW * 0.10f, top - tileH * 0.10f, tileW * 0.80f, tileH * 1.00f)
          }
          AdventureTileType.LOCKED_DOOR -> {
            val door = if (solvedAtTile) PixelArtNaturePropsAtlas.lockedDoorOpen else PixelArtNaturePropsAtlas.lockedDoorClosed
            drawCrispSprite(door, left + tileW * 0.02f, top - tileH * 0.04f, tileW * 0.96f, tileH * 0.96f)
          }
          AdventureTileType.SECRET_WALL -> {
            if (!solvedAtTile) {
              drawCrispSprite(props.ruinsCracked, left - tileW * 0.08f, top - tileH * 0.14f, tileW * 1.16f, tileH * 1.16f)
            }
          }
          AdventureTileType.MOVABLE_BOULDER -> {
            if (solvedAtTile) {
              drawCrispSprite(PixelArtNaturePropsAtlas.boulderSocketSolved, left + tileW * 0.12f, top + tileH * 0.14f, tileW * 0.76f, tileH * 0.76f)
            } else {
              drawCrispSprite(PixelArtNaturePropsAtlas.movableBoulder, left + tileW * 0.04f, top - tileH * 0.02f, tileW * 0.92f, tileH * 0.92f)
            }
          }
          AdventureTileType.SIGN -> {
            drawCrispSprite(PixelArtNaturePropsAtlas.signpost, left + tileW * 0.10f, top - tileH * 0.08f, tileW * 0.80f, tileH * 0.98f)
          }
          AdventureTileType.CHEST -> {
            val treasure = location.treasures.firstOrNull { it.x == x && it.y == y }
            val rarity = treasure?.rarity ?: ChestRarity.COMMON
            val opened = treasure != null && treasure.id in progress.collectedTreasureIds
            val isSealed =
              treasure?.requiresPuzzleId != null && treasure.requiresPuzzleId !in progress.solvedPuzzleIds
            val isAnimatingThisChest =
              openingChestTile != null && openingChestTile.first == x && openingChestTile.second == y
            val lidProgress =
              when {
                isAnimatingThisChest -> chestOpenProgress
                opened -> 1f
                else -> 0f
              }
            drawTreasureChest(
              left = left,
              top = top,
              tileW = tileW,
              tileH = tileH,
              rarity = rarity,
              openProgress = lidProgress,
              openedIdle = opened && !isAnimatingThisChest,
              isSealed = isSealed,
              isHighlighted = isTargetHighlighted && !opened,
              pulseAlpha = pulseAlpha,
              particlePhase = particlePhase,
            )
          }
          AdventureTileType.NPC -> {
            val npc = location.npcs.firstOrNull { it.x == x && it.y == y }
            val isNpcAvailable = npc?.let { npcAvailabilityById[it.id]?.isAvailable != false } ?: true
            if (isNpcAvailable) {
              val sheet = npc?.let { TrainerSpriteSheet.npcSheetForId(it.id) } ?: TrainerSpriteSheet.villagerEmeraldSheet
              TrainerSpriteSheet.drawCharacterFrame(
                drawScope = this,
                sheet = sheet,
                direction = FacingDirection.DOWN,
                frameCol = 0,
                tileLeft = left,
                tileTop = top,
                tileWidth = tileW,
                tileHeight = tileH,
                bobOffsetY = idleBobPx * 0.5f,
              )
              // Crisp emerald availability pixel badge
              val pip = (tileW * 0.14f).coerceAtLeast(4f)
              drawRect(Color(0xFF052E16), Offset(left + tileW * 0.76f - 1f, top + tileH * 0.08f - 1f), Size(pip + 2f, pip + 2f))
              drawRect(EmeraldMeadow, Offset(left + tileW * 0.76f, top + tileH * 0.08f), Size(pip, pip))
            } else {
              val cx = left + tileW * 0.5f
              val cy = top + tileH * 0.58f
              drawCircle(Color(0xFF94A3B8).copy(alpha = 0.28f), tileW * 0.24f, Offset(cx, cy))
              drawCircle(Color(0xFFF59E0B).copy(alpha = 0.78f), tileW * 0.24f, Offset(cx, cy), style = Stroke(2f))
            }
          }
          AdventureTileType.BOSS -> {
            TrainerSpriteSheet.drawCharacterFrame(
              drawScope = this,
              sheet = TrainerSpriteSheet.rivalSheet,
              direction = FacingDirection.DOWN,
              frameCol = 0,
              tileLeft = left,
              tileTop = top,
              tileWidth = tileW,
              tileHeight = tileH,
              bobOffsetY = idleBobPx * 0.6f,
            )
            val pip = (tileW * 0.15f).coerceAtLeast(4f)
            drawRect(Color(0xFF450A0A), Offset(left + tileW * 0.76f - 1f, top + tileH * 0.06f - 1f), Size(pip + 2f, pip + 2f))
            drawRect(Color(0xFFEF4444), Offset(left + tileW * 0.76f, top + tileH * 0.06f), Size(pip, pip))
          }
          else -> Unit
        }
      }

      // Draw Player Sprite in Y-sorted depth row
      if (y == playerDepthRow) {
        val pLeft = camera.offsetX + animPlayerX * tileW
        val pTop = camera.offsetY + animPlayerY * tileH
        TrainerSpriteSheet.drawCharacterFrame(
          drawScope = this,
          sheet = TrainerSpriteSheet.playerSheet,
          direction = characterState.facing,
          frameCol = characterState.currentSpriteCol,
          tileLeft = pLeft,
          tileTop = pTop,
          tileWidth = tileW,
          tileHeight = tileH,
          bobOffsetY = bob,
        )
        if (tileAt(playerCol, playerDepthRow) == AdventureTileType.GRASS) {
          drawGrassRustle(pLeft, pTop, tileW, tileH, terrain.palette, characterState.isMoving, pulseAlpha)
        }
      }
    }

    // --- LAYER 7: Foreground Overhanging Tree Canopies (overlap sprites walking behind trees) ---
    for (y in camera.minRow..camera.maxRow) {
      val rowBehind = y - 1
      if (rowBehind < 0) continue
      for (x in camera.minCol..camera.maxCol) {
        if (location.grid[y][x] != AdventureTileType.TREE) continue
        val h = pixelHash(x, y, locSeed + 41)
        val treeMod = h % 19
        if ((treeMod == 0 || treeMod == 1) && x in 1 until (cols - 1) && y in 1 until (rows - 1)) continue
        val behindTile = location.grid[rowBehind][x]
        val playerBehind = playerDepthRow == rowBehind && kotlin.math.abs(animPlayerX - x) < 1.15f
        val actorBehind = playerBehind || behindTile == AdventureTileType.NPC || behindTile == AdventureTileType.BOSS
        if (actorBehind) {
          val tree = props.trees[h % props.trees.size]
          val swayPx = windSway * ((h % 3) * 0.45f)
          drawPixelTree(tree.canopyTop, camera.tileLeft(x), camera.tileTop(y), tileW, tileH, swayPx)
        }
      }
    }

    // --- LAYER 8: Interaction Brackets, Time-of-Day Lighting & Weather Particles ---
    if (nearbyInteraction != null) {
      val tx = nearbyInteraction.tileX
      val ty = nearbyInteraction.tileY
      val targetTile = tileAt(tx, ty)
      if (targetTile != null && targetTile != AdventureTileType.GRASS && targetTile != AdventureTileType.CHEST) {
        drawPixelInteractionBrackets(camera.tileLeft(tx), camera.tileTop(ty), tileW, tileH, pulseAlpha)
      }
    }

    val timeTint =
      when (timeOfDay) {
        TimeOfDay.DAWN -> Color(0xFFF59E0B).copy(alpha = 0.08f)
        TimeOfDay.DAY -> Color.Transparent
        TimeOfDay.DUSK -> Color(0xFF7C3AED).copy(alpha = 0.14f)
        TimeOfDay.NIGHT -> Color(0xFF0F172A).copy(alpha = 0.28f)
      }
    if (timeTint != Color.Transparent) {
      drawRect(color = timeTint, size = size)
    }

    when (progress.currentWeather) {
      WeatherState.RAIN, WeatherState.STORM -> {
        val isStorm = progress.currentWeather == WeatherState.STORM
        val dropColor = Color(0xFF93C5FD).copy(alpha = if (isStorm) 0.48f else 0.34f)
        val count = if (isStorm) 24 else 16
        for (i in 0 until count) {
          val baseX = ((i * 73) % 100) / 100f
          val baseY = ((i * 41) % 100) / 100f
          val rx = ((baseX - particlePhase * (if (isStorm) 0.45f else 0.25f) + 1f) % 1f) * size.width
          val ry = ((baseY + particlePhase * (if (isStorm) 1.35f else 1.0f)) % 1f) * size.height
          drawLine(
            dropColor,
            Offset(rx, ry),
            Offset(rx - (if (isStorm) 11f else 7f), ry + (if (isStorm) 22f else 16f)),
            strokeWidth = if (isStorm) 2.4f else 1.8f,
          )
        }
        if (isStorm && particlePhase in 0.78f..0.82f) {
          drawRect(Color.White.copy(alpha = 0.08f), size = size)
        }
      }
      WeatherState.SUNLIGHT -> {
        drawRect(Color(0xFFFDE68A).copy(alpha = 0.06f * pulseAlpha), size = size)
      }
      WeatherState.MIST -> {
        drawRect(Color(0xFFE2E8F0).copy(alpha = 0.12f * pulseAlpha), size = size)
      }
      WeatherState.ASHFALL -> {
        val ash = Color(0xFFFB923C).copy(alpha = 0.48f)
        for (i in 0..14) {
          val baseX = ((i * 67) % 100) / 100f
          val baseY = ((i * 53) % 100) / 100f
          val ax = ((baseX + particlePhase * 0.18f) % 1f) * size.width
          val ay = ((baseY + particlePhase * 0.65f) % 1f) * size.height
          drawRect(ash, Offset(ax, ay), Size(4f, 4f))
        }
      }
      WeatherState.SNOW -> {
        val snow = Color(0xFFF8FAFC).copy(alpha = 0.78f)
        for (i in 0..19) {
          val baseX = ((i * 59) % 100) / 100f
          val baseY = ((i * 37) % 100) / 100f
          val drift = sin((particlePhase * 6.28f + i).toDouble()).toFloat() * 0.025f
          val sx = ((baseX + drift + 1f) % 1f) * size.width
          val sy = ((baseY + particlePhase * 0.55f) % 1f) * size.height
          val sz = if (i % 3 == 0) 5f else 3.5f
          drawRect(snow, Offset(sx, sy), Size(sz, sz))
        }
      }
      WeatherState.CLEAR -> Unit
    }
  }
}

/**
 * Full 8-layer crisp 16-bit pixel-art overworld renderer for **Classic Story Mode**.
 */
fun DrawScope.drawClassicPixelOverworld(
  zone: WorldZone,
  characterState: PlayerCharacterState,
  nearbyInteraction: NearbyInteraction?,
  isBossDefeated: Boolean,
  isNextPortalLocked: Boolean,
  animPlayerX: Float,
  animPlayerY: Float,
  camera: OverworldCamera,
  biome: NatureBiome,
  waterFrame: Int,
  grassFrame: Int,
  portalFrame: Int,
  smokePhase: Float,
  windSway: Float,
  pulseAlpha: Float,
  idleBobPx: Float,
) {
  val rows = zone.grid.size
  val cols = zone.grid.firstOrNull()?.size ?: return
  val terrain = PixelArtTerrainAtlas.forBiome(biome)
  val props = PixelArtNaturePropsAtlas.forBiome(biome)
  val zoneSeed = zone.id.hashCode()
  val tileW = camera.tileW
  val tileH = camera.tileH

  fun tileAt(x: Int, y: Int): TileType? =
    if (y in 0 until rows && x in 0 until cols) zone.grid[y][x] else null

  fun isPathLike(t: TileType?): Boolean =
    t == TileType.PATH ||
      t == TileType.HOUSE ||
      t == TileType.MART ||
      t == TileType.SHRINE ||
      t == TileType.PORTAL_NEXT ||
      t == TileType.PORTAL_PREV

  clipRect {
    drawRect(Color(terrain.palette.grassDeep), size = size)

    // --- LAYER 1: Ground Terrain ---
    for (y in camera.minRow..camera.maxRow) {
      for (x in camera.minCol..camera.maxCol) {
        val tile = zone.grid[y][x]
        val left = camera.tileLeft(x)
        val top = camera.tileTop(y)
        val h = pixelHash(x, y, zoneSeed)
        val groundBmp =
          when (tile) {
            TileType.TREE -> terrain.darkTurfVariants[h % terrain.darkTurfVariants.size]
            TileType.WATER -> terrain.waterFrames[(waterFrame + (h % 2)) % terrain.waterFrames.size]
            TileType.PATH ->
              if (biome == NatureBiome.COASTAL_PALM) terrain.sandVariants[h % terrain.sandVariants.size]
              else terrain.pathVariants[h % terrain.pathVariants.size]
            else -> terrain.grassVariants[h % terrain.grassVariants.size]
          }
        drawCrispSprite(groundBmp, left, top, tileW, tileH, seamPad = 1)
      }
    }

    // --- LAYER 2: Water Shoreline Auto-Tiling & Aquatic Flora ---
    for (y in camera.minRow..camera.maxRow) {
      for (x in camera.minCol..camera.maxCol) {
        if (zone.grid[y][x] != TileType.WATER) continue
        val left = camera.tileLeft(x)
        val top = camera.tileTop(y)
        val nLand = tileAt(x, y - 1) != null && tileAt(x, y - 1) != TileType.WATER
        val sLand = tileAt(x, y + 1) != null && tileAt(x, y + 1) != TileType.WATER
        val wLand = tileAt(x - 1, y) != null && tileAt(x - 1, y) != TileType.WATER
        val eLand = tileAt(x + 1, y) != null && tileAt(x + 1, y) != TileType.WATER
        drawWaterShorelineEdges(left, top, tileW, tileH, terrain.palette, nLand, sLand, wLand, eLand, waterFrame)

        if (biome != NatureBiome.EMBER_VOLCANIC) {
          val h = pixelHash(x, y, zoneSeed + 313)
          when {
            (nLand || wLand) && h % 7 == 0 ->
              drawCrispSprite(PixelArtTerrainAtlas.cattailReeds, left + tileW * 0.1f, top + tileH * 0.05f, tileW * 0.58f, tileH * 0.58f)
            h % 11 == 0 ->
              drawCrispSprite(PixelArtTerrainAtlas.lilyPadLotus, left + tileW * 0.22f, top + tileH * 0.26f, tileW * 0.56f, tileH * 0.56f)
            h % 13 == 0 ->
              drawCrispSprite(PixelArtTerrainAtlas.lilyPadPlain, left + tileW * 0.26f, top + tileH * 0.28f, tileW * 0.48f, tileH * 0.48f)
          }
        }
      }
    }

    // --- LAYER 3: Path Auto-Tiling & Ground Details ---
    for (y in camera.minRow..camera.maxRow) {
      for (x in camera.minCol..camera.maxCol) {
        if (zone.grid[y][x] != TileType.PATH) continue
        val left = camera.tileLeft(x)
        val top = camera.tileTop(y)
        drawPathTransitions(
          left = left,
          top = top,
          tileW = tileW,
          tileH = tileH,
          palette = terrain.palette,
          northGrass = !isPathLike(tileAt(x, y - 1)) && tileAt(x, y - 1) != TileType.WATER,
          southGrass = !isPathLike(tileAt(x, y + 1)) && tileAt(x, y + 1) != TileType.WATER,
          westGrass = !isPathLike(tileAt(x - 1, y)) && tileAt(x - 1, y) != TileType.WATER,
          eastGrass = !isPathLike(tileAt(x + 1, y)) && tileAt(x + 1, y) != TileType.WATER,
        )
        val nearTree =
          tileAt(x - 1, y) == TileType.TREE ||
            tileAt(x + 1, y) == TileType.TREE ||
            tileAt(x, y - 1) == TileType.TREE
        drawNaturalGroundDetail(x, y, zoneSeed + 71, left, top, tileW, tileH, nearTree)
      }
    }

    // --- LAYER 4: Animated Tall Grass ---
    for (y in camera.minRow..camera.maxRow) {
      for (x in camera.minCol..camera.maxCol) {
        if (zone.grid[y][x] != TileType.GRASS) continue
        val left = camera.tileLeft(x)
        val top = camera.tileTop(y)
        val h = pixelHash(x, y, zoneSeed + 17)
        val frame = terrain.tallGrassFrames[(grassFrame + (h % 3)) % terrain.tallGrassFrames.size]
        val pad = tileW * 0.08f
        drawCrispSprite(frame, left - pad, top - pad * 1.4f, tileW + pad * 2f, tileH + pad * 2f)
      }
    }

    // --- LAYERS 5 & 6: Y-Sorted Trees, Buildings, Portals, Rival NPC & Player ---
    val playerDepthRow = animPlayerY.roundToInt().coerceIn(0, rows - 1)
    val playerCol = animPlayerX.roundToInt().coerceIn(0, cols - 1)
    val bob = if (characterState.isMoving) 0f else idleBobPx

    for (y in camera.minRow..camera.maxRow) {
      for (x in camera.minCol..camera.maxCol) {
        val tile = zone.grid[y][x]
        val left = camera.tileLeft(x)
        val top = camera.tileTop(y)
        val h = pixelHash(x, y, zoneSeed + 41)

        when (tile) {
          TileType.TREE -> {
            val tree = props.trees[h % props.trees.size]
            val swayPx = windSway * ((h % 3) * 0.45f)
            drawPixelTree(tree.full, left, top, tileW, tileH, swayPx)
          }
          TileType.HOUSE -> {
            drawPixelBuilding(PixelArtNaturePropsAtlas.houseDay, left, top, tileW, tileH)
            drawChimneySmoke(left, top, tileW, tileH, (smokePhase + (h % 5) * 0.19f) % 1f)
          }
          TileType.MART -> {
            drawPixelBuilding(PixelArtNaturePropsAtlas.martDay, left, top, tileW, tileH)
          }
          TileType.SHRINE -> {
            drawPixelBuilding(PixelArtNaturePropsAtlas.healingCenterDay, left, top, tileW, tileH)
          }
          TileType.PORTAL_NEXT -> {
            val portal =
              if (isNextPortalLocked) PixelArtNaturePropsAtlas.portalLocked
              else PixelArtNaturePropsAtlas.portalGoldFrames[portalFrame % 3]
            drawCrispSprite(portal, left + tileW * 0.02f, top - tileH * 0.04f, tileW * 0.96f, tileH * 0.96f)
          }
          TileType.PORTAL_PREV -> {
            val portal = PixelArtNaturePropsAtlas.portalVioletFrames[portalFrame % 3]
            drawCrispSprite(portal, left + tileW * 0.02f, top - tileH * 0.04f, tileW * 0.96f, tileH * 0.96f)
          }
          TileType.SIGN -> {
            drawCrispSprite(PixelArtNaturePropsAtlas.signpost, left + tileW * 0.10f, top - tileH * 0.08f, tileW * 0.80f, tileH * 0.98f)
          }
          TileType.NPC_RIVAL -> {
            TrainerSpriteSheet.drawCharacterFrame(
              drawScope = this,
              sheet = TrainerSpriteSheet.rivalSheet,
              direction = FacingDirection.DOWN,
              frameCol = 0,
              tileLeft = left,
              tileTop = top,
              tileWidth = tileW,
              tileHeight = tileH,
              bobOffsetY = idleBobPx * 0.6f,
            )
            if (isBossDefeated) {
              val pip = (tileW * 0.18f).coerceAtLeast(5f)
              drawRect(Color(0xFF052E16), Offset(left + tileW * 0.72f - 1f, top + tileH * 0.10f - 1f), Size(pip + 2f, pip + 2f))
              drawRect(EmeraldMeadow, Offset(left + tileW * 0.72f, top + tileH * 0.10f), Size(pip, pip))
            }
          }
          else -> Unit
        }
      }

      if (y == playerDepthRow) {
        val pLeft = camera.offsetX + animPlayerX * tileW
        val pTop = camera.offsetY + animPlayerY * tileH
        TrainerSpriteSheet.drawCharacterFrame(
          drawScope = this,
          sheet = TrainerSpriteSheet.playerSheet,
          direction = characterState.facing,
          frameCol = characterState.currentSpriteCol,
          tileLeft = pLeft,
          tileTop = pTop,
          tileWidth = tileW,
          tileHeight = tileH,
          bobOffsetY = bob,
        )
        if (tileAt(playerCol, playerDepthRow) == TileType.GRASS) {
          drawGrassRustle(pLeft, pTop, tileW, tileH, terrain.palette, characterState.isMoving, pulseAlpha)
        }
      }
    }

    // --- LAYER 7: Foreground Overhanging Tree Canopies ---
    for (y in camera.minRow..camera.maxRow) {
      val rowBehind = y - 1
      if (rowBehind < 0) continue
      for (x in camera.minCol..camera.maxCol) {
        if (zone.grid[y][x] != TileType.TREE) continue
        val behindTile = zone.grid[rowBehind][x]
        val playerBehind = playerDepthRow == rowBehind && kotlin.math.abs(animPlayerX - x) < 1.15f
        if (playerBehind || behindTile == TileType.NPC_RIVAL) {
          val h = pixelHash(x, y, zoneSeed + 41)
          val tree = props.trees[h % props.trees.size]
          val swayPx = windSway * ((h % 3) * 0.45f)
          drawPixelTree(tree.canopyTop, camera.tileLeft(x), camera.tileTop(y), tileW, tileH, swayPx)
        }
      }
    }

    // --- LAYER 8: Interaction Brackets ---
    if (nearbyInteraction != null) {
      val tx = nearbyInteraction.tileX
      val ty = nearbyInteraction.tileY
      val targetTile = tileAt(tx, ty)
      if (targetTile != null && targetTile != TileType.GRASS) {
        drawPixelInteractionBrackets(camera.tileLeft(tx), camera.tileTop(ty), tileW, tileH, pulseAlpha)
      }
    }
  }
}
