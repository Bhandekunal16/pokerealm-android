
package com.example.world

import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventurePuzzle
import com.example.domain.model.AdventureTileType
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.TimeOfDay
import com.example.domain.model.WeatherState
import com.example.domain.world.NpcAvailability
import com.example.domain.world.periodDisplayName


object AdventureWorldEngine {
    fun isWithinBounds(location: AdventureLocation, x: Int, y: Int): Boolean {
        val grid = location.grid
        if (y < 0 || y >= grid.size) return false
        val row = grid[y]
        return x >= 0 && x < row.size
    }


    fun isTilePassable(location: AdventureLocation, x: Int, y: Int, progress: ExplorationProgress): Boolean {
        val grid = location.grid
        if (y < 0 || y >= grid.size) return false
        val row = grid[y]
        if (x < 0 || x >= row.size) return false

        return when (row[x]) {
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


    fun findPuzzleAffectingTile(location: AdventureLocation, x: Int, y: Int): AdventurePuzzle? {
        val puzzles = location.puzzles

        for (i in puzzles.indices) {
            val puzzle = puzzles[i]

            if (
                (puzzle.targetX == x && puzzle.targetY == y) ||
                (puzzle.triggerX == x && puzzle.triggerY == y) ||
                (x to y) in puzzle.extraTargetCoords
            ) {
                return puzzle
            }
        }
        return null
    }

    private fun findPuzzleByTrigger(location: AdventureLocation, x: Int, y: Int): AdventurePuzzle? {
        val puzzles = location.puzzles
        for (i in puzzles.indices) {
            val puzzle = puzzles[i]
            if (puzzle.triggerX == x && puzzle.triggerY == y) { return puzzle}
        }
        return null
    }

    private fun findPuzzleByTarget(location: AdventureLocation, x: Int, y: Int): AdventurePuzzle? {
        val puzzles = location.puzzles

        for (i in puzzles.indices) {
            val puzzle = puzzles[i]

            if (puzzle.targetX == x && puzzle.targetY == y) { return puzzle}
        }

        return null
    }

    private fun findNpcAt(
        location: AdventureLocation,
        x: Int,
        y: Int,
    ) = location.npcs.let { npcs ->
        for (i in npcs.indices) {
            val npc = npcs[i]

            if (npc.x == x && npc.y == y) {
                return@let npc
            }
        }

        null
    }

    private fun findTreasureAt(
        location: AdventureLocation,
        x: Int,
        y: Int,
    ) = location.treasures.let { treasures ->
        for (i in treasures.indices) {
            val treasure = treasures[i]

            if (treasure.x == x && treasure.y == y) {
                return@let treasure
            }
        }

        null
    }

    private fun findPortalAt(
        location: AdventureLocation,
        x: Int,
        y: Int,
    ) = location.portals.let { portals ->
        for (i in portals.indices) {
            val portal = portals[i]

            if (portal.x == x && portal.y == y) {
                return@let portal
            }
        }

        null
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

        val (fdx, fdy) =
            WorldCollisionEngine.deltaForDirection(facing)

        checkAdventureObjectAt(
            location,
            playerX + fdx,
            playerY + fdy,
            progress,
            npcAvailabilityById,
            timeOfDay,
            weather,
        )?.let { return it }

        checkAdventureObjectAt(
            location,
            playerX,
            playerY - 1,
            progress,
            npcAvailabilityById,
            timeOfDay,
            weather,
        )?.let { return it }

        checkAdventureObjectAt(
            location,
            playerX,
            playerY + 1,
            progress,
            npcAvailabilityById,
            timeOfDay,
            weather,
        )?.let { return it }

        checkAdventureObjectAt(
            location,
            playerX - 1,
            playerY,
            progress,
            npcAvailabilityById,
            timeOfDay,
            weather,
        )?.let { return it }

        checkAdventureObjectAt(
            location,
            playerX + 1,
            playerY,
            progress,
            npcAvailabilityById,
            timeOfDay,
            weather,
        )?.let { return it }

        val grid = location.grid

        if (playerY < 0 || playerY >= grid.size) return null

        val row = grid[playerY]
        if (playerX < 0 || playerX >= row.size) return null

        return when (row[playerX]) {
            AdventureTileType.GRASS ->
                NearbyInteraction(
                    InteractionKind.TALL_GRASS,
                    playerX,
                    playerY,
                    "Search Area",
                )

            AdventureTileType.CHECKPOINT ->
                NearbyInteraction(
                    InteractionKind.CHECKPOINT,
                    playerX,
                    playerY,
                    "Use Checkpoint",
                )

            AdventureTileType.DUNGEON_ENTRANCE,
            AdventureTileType.EXIT_PORTAL -> {
                val portal = findPortalAt(location, playerX, playerY)

                portal?.let {
                    NearbyInteraction(
                        kind = InteractionKind.ADVENTURE_PORTAL,
                        tileX = playerX,
                        tileY = playerY,
                        label = it.label,
                        targetId = it.destinationLocationId,
                    )
                }
            }

            else -> null
        }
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

        val grid = location.grid

        if (y < 0 || y >= grid.size) return null

        val row = grid[y]
        if (x < 0 || x >= row.size) return null

        return when (row[x]) {

            AdventureTileType.SHRINE ->
                NearbyInteraction(
                    InteractionKind.SHRINE,
                    x,
                    y,
                    "Heal Party",
                )

            AdventureTileType.MART ->
                NearbyInteraction(
                    InteractionKind.MART,
                    x,
                    y,
                    "Open Mart",
                )

            AdventureTileType.HOUSE ->
                NearbyInteraction(
                    InteractionKind.HOUSE,
                    x,
                    y,
                    "Enter House",
                )

            AdventureTileType.CHECKPOINT ->
                NearbyInteraction(
                    InteractionKind.CHECKPOINT,
                    x,
                    y,
                    "Dungeon Checkpoint",
                )

            AdventureTileType.NPC -> {
                val npc = findNpcAt(location, x, y)
                val availability =
                    if (npc != null) npcAvailabilityById[npc.id] else null

                val available = availability?.isAvailable != false

                val reason = when (availability) {
                    is NpcAvailability.Relocated ->
                        "${availability.reason} ${availability.nextAvailableHint}"

                    is NpcAvailability.Unavailable ->
                        "${availability.reason} ${availability.nextAvailableHint}"

                    else -> null
                }

                val name = npc?.name ?: "Traveler"

                NearbyInteraction(
                    kind = InteractionKind.NPC,
                    tileX = x,
                    tileY = y,
                    label = if (available) "Talk: $name" else "$name (Away)",
                    targetId = npc?.id,
                    isAvailable = available,
                    unavailableReason = reason,
                )
            }

            AdventureTileType.BOSS -> {
                val bossName = location.bossTrainerName ?: "Dungeon Boss"

                NearbyInteraction(
                    InteractionKind.RIVAL,
                    x,
                    y,
                    "Challenge $bossName",
                )
            }

            AdventureTileType.LEGENDARY_ALTAR -> {
                val speciesId = location.legendarySpeciesId

                if (
                    speciesId == null ||
                    speciesId !in progress.caughtLegendaryIds
                ) {
                    NearbyInteraction(
                        InteractionKind.LEGENDARY_ALTAR,
                        x,
                        y,
                        "Awaken Guardian",
                    )
                } else {
                    null
                }
            }

            AdventureTileType.CHEST -> {
                val treasure = findTreasureAt(location, x, y)

                if (
                    treasure != null &&
                    treasure.id in progress.collectedTreasureIds
                ) {
                    return null
                }

                val reason = when {
                    treasure == null -> null

                    treasure.requiresPuzzleId != null &&
                        treasure.requiresPuzzleId !in progress.solvedPuzzleIds ->
                        "Solve the area's puzzle first."

                    treasure.requiredTimes.isNotEmpty() &&
                        timeOfDay !in treasure.requiredTimes ->
                        "Available during ${
                            treasure.requiredTimes.joinToString("/") {
                                it.periodDisplayName()
                            }
                        }."

                    treasure.requiredWeathers.isNotEmpty() &&
                        weather !in treasure.requiredWeathers ->
                        "Requires ${
                            treasure.requiredWeathers.joinToString("/") {
                                it.label
                            }
                        }."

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

            AdventureTileType.SWITCH -> {
                val puzzle = findPuzzleByTrigger(location, x, y)

                if (
                    puzzle != null &&
                    puzzle.id in progress.solvedPuzzleIds
                ) {
                    null
                } else {
                    NearbyInteraction(
                        kind = InteractionKind.PUZZLE_SWITCH,
                        tileX = x,
                        tileY = y,
                        label = "Activate Switch",
                        targetId = puzzle?.id,
                    )
                }
            }


            AdventureTileType.LOCKED_DOOR -> {
                val puzzle = findPuzzleByTarget(location, x, y)

                if (
                    puzzle != null &&
                    puzzle.id in progress.solvedPuzzleIds
                ) {
                    null
                } else {
                    NearbyInteraction(
                        kind = InteractionKind.LOCKED_DOOR,
                        tileX = x,
                        tileY = y,
                        label = "Unlock Door",
                        targetId = puzzle?.id,
                    )
                }
            }

            AdventureTileType.MOVABLE_BOULDER -> {
                val puzzle = findPuzzleByTrigger(location, x, y)

                if (
                    puzzle != null &&
                    puzzle.id in progress.solvedPuzzleIds
                ) {
                    null
                } else {
                    NearbyInteraction(
                        kind = InteractionKind.MOVABLE_BOULDER,
                        tileX = x,
                        tileY = y,
                        label = "Push Boulder",
                        targetId = puzzle?.id,
                    )
                }
            }

            AdventureTileType.SECRET_WALL -> {
                val puzzle = findPuzzleAffectingTile(location, x, y)

                if (
                    puzzle != null &&
                    puzzle.id in progress.solvedPuzzleIds
                ) {
                    null
                } else {
                    NearbyInteraction(
                        kind = InteractionKind.SECRET_PASSAGE,
                        tileX = x,
                        tileY = y,
                        label = "Inspect Wall",
                        targetId = puzzle?.id,
                    )
                }
            }

            AdventureTileType.SIGN ->
                NearbyInteraction(
                    InteractionKind.SIGN,
                    x,
                    y,
                    "Read Sign",
                )

            AdventureTileType.DUNGEON_ENTRANCE,
            AdventureTileType.EXIT_PORTAL -> {
                val portal = findPortalAt(location, x, y)

                portal?.let {
                    NearbyInteraction(
                        kind = InteractionKind.ADVENTURE_PORTAL,
                        tileX = x,
                        tileY = y,
                        label = it.label,
                        targetId = it.destinationLocationId,
                    )
                }
            }

            else -> null
        }
    }
}
