package com.example.world

import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventurePuzzle
import com.example.domain.model.AdventureTileType
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.TimeOfDay
import com.example.domain.model.WeatherState
import com.example.domain.world.NpcAvailability
import com.example.domain.world.periodDisplayName

/**
 * Data-driven tile collision and contextual proximity detection for Open-World Adventure Mode,
 * dynamically accounting for solved puzzles (unlocked doors, revealed secret walls, pushed boulders).
 */
object AdventureWorldEngine {

  fun isWithinBounds(location: AdventureLocation, x: Int, y: Int): Boolean {
    return y in location.grid.indices && x in location.grid[y].indices
  }

  fun isTilePassable(
    location: AdventureLocation,
    x: Int,
    y: Int,
    progress: ExplorationProgress,
  ): Boolean {
    if (!isWithinBounds(location, x, y)) return false
    val tile = location.grid[y][x]
    return when (tile) {
      AdventureTileType.PATH,
      AdventureTileType.GRASS,
      AdventureTileType.SAND,
      AdventureTileType.DUNGEON_ENTRANCE,
      AdventureTileType.EXIT_PORTAL,
      AdventureTileType.CHECKPOINT -> true

      AdventureTileType.LOCKED_DOOR,
      AdventureTileType.SECRET_WALL,
      AdventureTileType.MOVABLE_BOULDER -> {
        val puzzle = findPuzzleAffectingTile(location, x, y)
        puzzle != null && puzzle.id in progress.solvedPuzzleIds
      }

      AdventureTileType.TREE,
      AdventureTileType.WATER,
      AdventureTileType.ROCK_WALL,
      AdventureTileType.LAVA_ROCK,
      AdventureTileType.SHRINE,
      AdventureTileType.MART,
      AdventureTileType.HOUSE,
      AdventureTileType.NPC,
      AdventureTileType.BOSS,
      AdventureTileType.SIGN,
      AdventureTileType.CHEST,
      AdventureTileType.SWITCH,
      AdventureTileType.LEGENDARY_ALTAR -> false
    }
  }

  fun findPuzzleAffectingTile(
    location: AdventureLocation,
    x: Int,
    y: Int,
  ): AdventurePuzzle? =
    location.puzzles.firstOrNull { puzzle ->
      (puzzle.targetX == x && puzzle.targetY == y) ||
        (puzzle.triggerX == x && puzzle.triggerY == y) ||
        (x to y) in puzzle.extraTargetCoords
    }

  fun findNearbyInteraction(
    location: AdventureLocation,
    playerX: Int,
    playerY: Int,
    facing: FacingDirection,
    progress: ExplorationProgress,
    npcAvailabilityById: Map<String, NpcAvailability> = emptyMap(),
    timeOfDay: TimeOfDay = TimeOfDay.DAY,
    weather: WeatherState = progress.currentWeather,
  ): NearbyInteraction? {
    val (fdx, fdy) = WorldCollisionEngine.deltaForDirection(facing)
    val facingCoord = (playerX + fdx) to (playerY + fdy)

    checkAdventureObjectAt(
      location = location,
      x = facingCoord.first,
      y = facingCoord.second,
      progress = progress,
      npcAvailabilityById = npcAvailabilityById,
      timeOfDay = timeOfDay,
      weather = weather,
    )?.let { return it }

    val neighbors =
      listOf(
        playerX to (playerY - 1),
        playerX to (playerY + 1),
        (playerX - 1) to playerY,
        (playerX + 1) to playerY,
      )
    for ((nx, ny) in neighbors) {
      checkAdventureObjectAt(
        location = location,
        x = nx,
        y = ny,
        progress = progress,
        npcAvailabilityById = npcAvailabilityById,
        timeOfDay = timeOfDay,
        weather = weather,
      )?.let { return it }
    }

    if (isWithinBounds(location, playerX, playerY)) {
      val currentTile = location.grid[playerY][playerX]
      when (currentTile) {
        AdventureTileType.GRASS ->
          return NearbyInteraction(InteractionKind.TALL_GRASS, playerX, playerY, "Search Area")
        AdventureTileType.CHECKPOINT ->
          return NearbyInteraction(InteractionKind.CHECKPOINT, playerX, playerY, "Use Checkpoint")
        AdventureTileType.DUNGEON_ENTRANCE,
        AdventureTileType.EXIT_PORTAL -> {
          val portal = location.portals.firstOrNull { it.x == playerX && it.y == playerY }
          if (portal != null) {
            return NearbyInteraction(
              kind = InteractionKind.ADVENTURE_PORTAL,
              tileX = playerX,
              tileY = playerY,
              label = portal.label,
              targetId = portal.destinationLocationId,
            )
          }
        }
        else -> Unit
      }
    }

    return null
  }

  fun checkAdventureObjectAt(
    location: AdventureLocation,
    x: Int,
    y: Int,
    progress: ExplorationProgress,
    npcAvailabilityById: Map<String, NpcAvailability> = emptyMap(),
    timeOfDay: TimeOfDay = TimeOfDay.DAY,
    weather: WeatherState = progress.currentWeather,
  ): NearbyInteraction? {
    if (!isWithinBounds(location, x, y)) return null
    val tile = location.grid[y][x]
    return when (tile) {
      AdventureTileType.SHRINE ->
        NearbyInteraction(InteractionKind.SHRINE, x, y, "Heal Party")
      AdventureTileType.MART ->
        NearbyInteraction(InteractionKind.MART, x, y, "Open Mart")
      AdventureTileType.HOUSE ->
        NearbyInteraction(InteractionKind.HOUSE, x, y, "Enter House")
      AdventureTileType.CHECKPOINT ->
        NearbyInteraction(InteractionKind.CHECKPOINT, x, y, "Dungeon Checkpoint")
      AdventureTileType.NPC -> {
        val npc = location.npcs.firstOrNull { it.x == x && it.y == y }
        val availability = npc?.let { npcAvailabilityById[it.id] }
        val available = availability?.isAvailable != false
        val reason =
          when (availability) {
            is NpcAvailability.Relocated -> "${availability.reason} ${availability.nextAvailableHint}"
            is NpcAvailability.Unavailable -> "${availability.reason} ${availability.nextAvailableHint}"
            else -> null
          }
        val label =
          if (available) "Talk: ${npc?.name ?: "Traveler"}"
          else "${npc?.name ?: "Traveler"} (Away)"
        NearbyInteraction(
          kind = InteractionKind.NPC,
          tileX = x,
          tileY = y,
          label = label,
          targetId = npc?.id,
          isAvailable = available,
          unavailableReason = reason,
        )
      }
      AdventureTileType.BOSS -> {
        val bossName = location.bossTrainerName ?: "Dungeon Boss"
        NearbyInteraction(InteractionKind.RIVAL, x, y, "Challenge $bossName")
      }
      AdventureTileType.LEGENDARY_ALTAR -> {
        val caught =
          location.legendarySpeciesId != null &&
            location.legendarySpeciesId in progress.caughtLegendaryIds
        if (caught) null
        else NearbyInteraction(InteractionKind.LEGENDARY_ALTAR, x, y, "Awaken Guardian")
      }
      AdventureTileType.CHEST -> {
        val treasure = location.treasures.firstOrNull { it.x == x && it.y == y }
        if (treasure != null && treasure.id in progress.collectedTreasureIds) {
          null
        } else {
          val isPuzzleSealed =
            treasure?.requiresPuzzleId != null &&
              treasure.requiresPuzzleId !in progress.solvedPuzzleIds
          val isTimeLocked =
            treasure != null &&
              treasure.requiredTimes.isNotEmpty() &&
              timeOfDay !in treasure.requiredTimes
          val isWeatherLocked =
            treasure != null &&
              treasure.requiredWeathers.isNotEmpty() &&
              weather !in treasure.requiredWeathers
        val reason =
          when {
            treasure == null -> null
            treasure.requiresPuzzleId != null &&
              treasure.requiresPuzzleId !in progress.solvedPuzzleIds ->
              "Solve the area's puzzle first."
            treasure.requiredTimes.isNotEmpty() &&
              timeOfDay !in treasure.requiredTimes ->
              "Available during ${treasure.requiredTimes.joinToString("/") { it.periodDisplayName() }}."
            treasure.requiredWeathers.isNotEmpty() &&
              weather !in treasure.requiredWeathers ->
              "Requires ${treasure.requiredWeathers.joinToString("/") { it.label }}."
            else -> null
          }
          NearbyInteraction(
            kind = InteractionKind.CHEST,
            tileX = x,
            tileY = y,
            label = if (reason != null) "Sealed Chest" else "Open Chest",
            targetId = treasure?.id,
            isAvailable = reason == null,
            unavailableReason = reason,
          )
        }
      }
      AdventureTileType.SWITCH -> {
        val puzzle = location.puzzles.firstOrNull { it.triggerX == x && it.triggerY == y }
        val solved = puzzle != null && puzzle.id in progress.solvedPuzzleIds
        if (solved) null
        else NearbyInteraction(
          kind = InteractionKind.PUZZLE_SWITCH,
          tileX = x,
          tileY = y,
          label = "Activate Switch",
          targetId = puzzle?.id,
        )
      }
      AdventureTileType.LOCKED_DOOR -> {
        val puzzle = location.puzzles.firstOrNull { it.targetX == x && it.targetY == y }
        val solved = puzzle != null && puzzle.id in progress.solvedPuzzleIds
        if (solved) null
        else NearbyInteraction(
          kind = InteractionKind.LOCKED_DOOR,
          tileX = x,
          tileY = y,
          label = "Unlock Door",
          targetId = puzzle?.id,
        )
      }
      AdventureTileType.MOVABLE_BOULDER -> {
        val puzzle = location.puzzles.firstOrNull { it.triggerX == x && it.triggerY == y }
        val solved = puzzle != null && puzzle.id in progress.solvedPuzzleIds
        if (solved) null
        else NearbyInteraction(
          kind = InteractionKind.MOVABLE_BOULDER,
          tileX = x,
          tileY = y,
          label = "Push Boulder",
          targetId = puzzle?.id,
        )
      }
      AdventureTileType.SECRET_WALL -> {
        val puzzle = findPuzzleAffectingTile(location, x, y)
        val solved = puzzle != null && puzzle.id in progress.solvedPuzzleIds
        if (solved) null
        else NearbyInteraction(
          kind = InteractionKind.SECRET_PASSAGE,
          tileX = x,
          tileY = y,
          label = "Inspect Wall",
          targetId = puzzle?.id,
        )
      }
      AdventureTileType.SIGN ->
        NearbyInteraction(InteractionKind.SIGN, x, y, "Read Sign")
      AdventureTileType.DUNGEON_ENTRANCE,
      AdventureTileType.EXIT_PORTAL -> {
        val portal = location.portals.firstOrNull { it.x == x && it.y == y }
        if (portal != null) {
          NearbyInteraction(
            kind = InteractionKind.ADVENTURE_PORTAL,
            tileX = x,
            tileY = y,
            label = portal.label,
            targetId = portal.destinationLocationId,
          )
        } else null
      }
      else -> null
    }
  }
}
