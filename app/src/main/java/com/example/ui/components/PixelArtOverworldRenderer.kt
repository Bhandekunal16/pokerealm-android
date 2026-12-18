package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureTileType
import com.example.domain.model.ChestRarity
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.TimeOfDay
import com.example.domain.world.NpcAvailability
import com.example.ui.theme.EmeraldMeadow
import com.example.world.AdventureWorldEngine
import com.example.world.FacingDirection
import com.example.world.NearbyInteraction
import com.example.world.PlayerCharacterState
import com.example.world.TrainerSpriteSheet
import kotlin.math.abs
import kotlin.math.roundToInt

private val DawnTint = Color(0xFFF59E0B).copy(alpha = 0.08f)
private val DuskTint = Color(0xFF7C3AED).copy(alpha = 0.14f)
private val NightTint = Color(0xFF0F172A).copy(alpha = 0.28f)
private val InactiveNpcHaloFill = Color(0xFF94A3B8).copy(alpha = 0.28f)
private val InactiveNpcHaloStroke = Color(0xFFF59E0B).copy(alpha = 0.78f)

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
          val treasure = location.findTreasureAt(x, y)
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
          if (
            tile == AdventureTileType.SWITCH ||
              tile == AdventureTileType.LOCKED_DOOR ||
              tile == AdventureTileType.SECRET_WALL ||
              tile == AdventureTileType.MOVABLE_BOULDER
          ) {
            location.findPuzzleAffectingTile(x, y)?.id in progress.solvedPuzzleIds
          } else {
            false
          }
        val isTargetHighlighted = nearbyInteraction?.tileX == x && nearbyInteraction.tileY == y

        when (tile) {
          AdventureTileType.TREE -> {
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
            val treasure = location.findTreasureAt(x, y)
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
            val npc = location.findNpcAt(x, y)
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
              val pip = (tileW * 0.14f).coerceAtLeast(4f)
              drawRect(Color(0xFF052E16), Offset(left + tileW * 0.76f - 1f, top + tileH * 0.08f - 1f), Size(pip + 2f, pip + 2f))
              drawRect(EmeraldMeadow, Offset(left + tileW * 0.76f, top + tileH * 0.08f), Size(pip, pip))
            } else {
              val cx = left + tileW * 0.5f
              val cy = top + tileH * 0.58f
              drawCircle(InactiveNpcHaloFill, tileW * 0.24f, Offset(cx, cy))
              drawCircle(InactiveNpcHaloStroke, tileW * 0.24f, Offset(cx, cy), style = Stroke(2f))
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

    // --- LAYER 7: Foreground Overhanging Tree Canopies ---
    for (y in camera.minRow..camera.maxRow) {
      val rowBehind = y - 1
      if (rowBehind < 0) continue
      for (x in camera.minCol..camera.maxCol) {
        if (location.grid[y][x] != AdventureTileType.TREE) continue
        val h = pixelHash(x, y, locSeed + 41)
        val treeMod = h % 19
        if ((treeMod == 0 || treeMod == 1) && x in 1 until (cols - 1) && y in 1 until (rows - 1)) continue
        val behindTile = location.grid[rowBehind][x]
        val playerBehind = playerDepthRow == rowBehind && abs(animPlayerX - x) < 1.15f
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
        TimeOfDay.DAWN -> DawnTint
        TimeOfDay.DAY -> Color.Transparent
        TimeOfDay.DUSK -> DuskTint
        TimeOfDay.NIGHT -> NightTint
      }
    if (timeTint != Color.Transparent) {
      drawRect(color = timeTint, size = size)
    }

    drawWeatherParticlesOverlay(progress.currentWeather, particlePhase, pulseAlpha)
  }
}
