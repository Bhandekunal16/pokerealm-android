package com.example.world

import com.example.domain.model.TileType
import com.example.domain.model.WorldZone

/**
 * Independent tile-based collision and map boundary validation engine.
 */
object WorldCollisionEngine {
  fun isWithinBounds(zone: WorldZone, x: Int, y: Int): Boolean {
    return y in zone.grid.indices && x in zone.grid[y].indices
  }

  fun isTileWalkable(tile: TileType): Boolean =
    when (tile) {
      TileType.PATH,
      TileType.GRASS,
      TileType.PORTAL_NEXT,
      TileType.PORTAL_PREV -> true

      // Obstacles, water, trees, NPCs, buildings/shrines, and signs cannot be walked through
      TileType.TREE,
      TileType.WATER,
      TileType.SHRINE,
      TileType.MART,
      TileType.HOUSE,
      TileType.NPC_RIVAL,
      TileType.SIGN -> false
    }

  fun canMoveTo(zone: WorldZone, x: Int, y: Int): Boolean {
    if (!isWithinBounds(zone, x, y)) return false
    return isTileWalkable(zone.grid[y][x])
  }

  fun directionFromDelta(dx: Int, dy: Int, fallback: FacingDirection): FacingDirection =
    when {
      dy < 0 -> FacingDirection.UP
      dy > 0 -> FacingDirection.DOWN
      dx < 0 -> FacingDirection.LEFT
      dx > 0 -> FacingDirection.RIGHT
      else -> fallback
    }

  fun deltaForDirection(direction: FacingDirection): Pair<Int, Int> =
    when (direction) {
      FacingDirection.UP -> 0 to -1
      FacingDirection.DOWN -> 0 to 1
      FacingDirection.LEFT -> -1 to 0
      FacingDirection.RIGHT -> 1 to 0
    }
}
