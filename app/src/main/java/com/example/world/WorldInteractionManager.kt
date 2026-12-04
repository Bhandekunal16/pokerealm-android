package com.example.world

import com.example.domain.model.AdventureLocation
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.TileType
import com.example.domain.model.WorldZone

enum class InteractionKind {
  SHRINE,
  MART,
  HOUSE,
  RIVAL,
  SIGN,
  TALL_GRASS,
  PORTAL_NEXT,
  PORTAL_PREV,
  NPC,
  CHEST,
  PUZZLE_SWITCH,
  LOCKED_DOOR,
  MOVABLE_BOULDER,
  SECRET_PASSAGE,
  CHECKPOINT,
  ADVENTURE_PORTAL,
  LEGENDARY_ALTAR,
}

data class NearbyInteraction(
  val kind: InteractionKind,
  val tileX: Int,
  val tileY: Int,
  val label: String,
  val targetId: String? = null,
  val isAvailable: Boolean = true,
  val unavailableReason: String? = null,
)

/**
 * Independent proximity detector that checks the tile the player is facing,
 * the tile currently occupied, and adjacent 4-way neighbors to enable context-aware
 * world interactions.
 */
object WorldInteractionManager {
  fun findNearbyInteraction(
    zone: WorldZone,
    playerX: Int,
    playerY: Int,
    facing: FacingDirection,
    isBossDefeated: Boolean = false,
    isNextPortalLocked: Boolean = false,
  ): NearbyInteraction? {
    val (fdx, fdy) = WorldCollisionEngine.deltaForDirection(facing)
    val facingCoord = (playerX + fdx) to (playerY + fdy)

    // 1. Prioritize interactive object directly in front of the trainer
    checkInteractiveObjectAt(
      zone = zone,
      x = facingCoord.first,
      y = facingCoord.second,
      isBossDefeated = isBossDefeated,
      isNextPortalLocked = isNextPortalLocked,
    )?.let { return it }

    // 2. Check any adjacent 4-neighbor interactive object (NPC, Shrine, Mart, Sign)
    val neighbors =
      listOf(
        playerX to (playerY - 1),
        playerX to (playerY + 1),
        (playerX - 1) to playerY,
        (playerX + 1) to playerY,
      )
    for ((nx, ny) in neighbors) {
      checkInteractiveObjectAt(
        zone = zone,
        x = nx,
        y = ny,
        isBossDefeated = isBossDefeated,
        isNextPortalLocked = isNextPortalLocked,
      )?.let { return it }
    }

    // 3. Check underfoot tile (tall grass or zone portal)
    if (WorldCollisionEngine.isWithinBounds(zone, playerX, playerY)) {
      val currentTile = zone.grid[playerY][playerX]
      when (currentTile) {
        TileType.GRASS ->
          return NearbyInteraction(InteractionKind.TALL_GRASS, playerX, playerY, "Search Grass")
        TileType.PORTAL_NEXT ->
          return NearbyInteraction(
            InteractionKind.PORTAL_NEXT,
            playerX,
            playerY,
            if (isNextPortalLocked) "Region Locked" else "Next Region",
          )
        TileType.PORTAL_PREV ->
          return NearbyInteraction(InteractionKind.PORTAL_PREV, playerX, playerY, "Prev Region")
        else -> Unit
      }
    }

    return null
  }

  private fun checkInteractiveObjectAt(
    zone: WorldZone,
    x: Int,
    y: Int,
    isBossDefeated: Boolean,
    isNextPortalLocked: Boolean,
  ): NearbyInteraction? {
    if (!WorldCollisionEngine.isWithinBounds(zone, x, y)) return null
    return when (zone.grid[y][x]) {
      TileType.SHRINE -> NearbyInteraction(InteractionKind.SHRINE, x, y, "Heal Party")
      TileType.MART -> NearbyInteraction(InteractionKind.MART, x, y, "Open Mart")
      TileType.HOUSE -> NearbyInteraction(InteractionKind.HOUSE, x, y, "Enter House")
      TileType.NPC_RIVAL ->
        NearbyInteraction(
          InteractionKind.RIVAL,
          x,
          y,
          if (isBossDefeated) "Boss Defeated" else "Battle ${zone.bossTrainerName}",
        )
      TileType.SIGN -> NearbyInteraction(InteractionKind.SIGN, x, y, "Read Sign")
      TileType.PORTAL_NEXT ->
        NearbyInteraction(
          InteractionKind.PORTAL_NEXT,
          x,
          y,
          if (isNextPortalLocked) "Region Locked" else "Next Region",
        )
      TileType.PORTAL_PREV -> NearbyInteraction(InteractionKind.PORTAL_PREV, x, y, "Prev Region")
      else -> null
    }
  }

  fun findNearbyInteraction(
    location: AdventureLocation,
    playerX: Int,
    playerY: Int,
    facing: FacingDirection,
    progress: ExplorationProgress,
  ): NearbyInteraction? =
    AdventureWorldEngine.findNearbyInteraction(
      location = location,
      playerX = playerX,
      playerY = playerY,
      facing = facing,
      progress = progress,
    )
}
