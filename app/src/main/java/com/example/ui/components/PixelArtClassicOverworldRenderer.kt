package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import com.example.domain.model.TileType
import com.example.domain.model.WorldZone
import com.example.ui.theme.EmeraldMeadow
import com.example.world.FacingDirection
import com.example.world.NearbyInteraction
import com.example.world.PlayerCharacterState
import com.example.world.TrainerSpriteSheet
import kotlin.math.abs
import kotlin.math.roundToInt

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
    val worldW = cols * tileW
    val worldH = rows * tileH
    if (camera.offsetX > 1f) {
      drawRect(
        brush =
          Brush.horizontalGradient(
            colors = listOf(Color(0xFF070D19).copy(alpha = 0.65f), Color.Transparent),
            startX = 0f,
            endX = camera.offsetX,
          ),
        topLeft = Offset.Zero,
        size = Size(camera.offsetX, size.height),
      )
      val rightStart = camera.offsetX + worldW
      drawRect(
        brush =
          Brush.horizontalGradient(
            colors = listOf(Color.Transparent, Color(0xFF070D19).copy(alpha = 0.65f)),
            startX = rightStart,
            endX = size.width,
          ),
        topLeft = Offset(rightStart, 0f),
        size = Size((size.width - rightStart).coerceAtLeast(0f), size.height),
      )
      drawRect(
        color = Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(camera.offsetX - 2f, camera.offsetY - 2f),
        size = Size(worldW + 4f, worldH + 4f),
        style = Stroke(width = 3f),
      )
    }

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
        val playerBehind = playerDepthRow == rowBehind && abs(animPlayerX - x) < 1.15f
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
