package com.example

import com.example.data.local.SeedCatalog
import com.example.domain.model.TypeChart
import com.example.world.FacingDirection
import com.example.world.InteractionKind
import com.example.world.PlayerCharacterState
import com.example.world.WorldCollisionEngine
import com.example.world.WorldInteractionManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun typeChart_calculatesSuperEffectiveAndResistances() {
    assertEquals(2.0f, TypeChart.multiplier("fire", "grass", null))
    assertEquals(0.5f, TypeChart.multiplier("fire", "water", null))
    assertEquals(4.0f, TypeChart.multiplier("electric", "water", "flying"))
    assertEquals(2.0f, TypeChart.multiplier("water", "fire", null))
  }

  @Test
  fun seedCatalog_allZoneWildPoolAndBossSpeciesExist() {
    val speciesMap = SeedCatalog.initialSpecies.associateBy { it.id }
    assertTrue(speciesMap.containsKey(1))
    assertTrue(speciesMap.containsKey(4))
    assertTrue(speciesMap.containsKey(7))

    SeedCatalog.zones.forEach { zone ->
      assertEquals(10, zone.grid.size)
      zone.grid.forEach { row -> assertEquals(10, row.size) }
      zone.wildPoolIds.forEach { id ->
        assertNotNull("Missing wild species $id in ${zone.name}", speciesMap[id])
      }
      assertNotNull("Missing boss species ${zone.bossSpeciesId} in ${zone.name}", speciesMap[zone.bossSpeciesId])
    }
  }

  @Test
  fun seedCatalog_allEvolutionsResolveToValidSpecies() {
    val speciesMap = SeedCatalog.initialSpecies.associateBy { it.id }
    SeedCatalog.initialSpecies.forEach { species ->
      species.evolvesToId?.let { targetId ->
        assertNotNull("Missing evolution target $targetId for ${species.name}", speciesMap[targetId])
      }
      species.resolvedEvolutions.forEach { req ->
        assertNotNull(
          "Missing structured evolution target ${req.targetSpeciesId} (${req.targetSpeciesName}) for ${species.name}",
          speciesMap[req.targetSpeciesId],
        )
      }
    }
  }

  @Test
  fun collisionEngine_blocksObstaclesAndBoundsAllowsPathsAndGrass() {
    val meadow = SeedCatalog.zoneById("verdant_meadow")
    // Row 0 is all trees, (0,0) blocked
    assertFalse(WorldCollisionEngine.canMoveTo(meadow, 0, 0))
    // Out of bounds blocked
    assertFalse(WorldCollisionEngine.canMoveTo(meadow, -1, 4))
    assertFalse(WorldCollisionEngine.canMoveTo(meadow, 10, 4))
    // Water at (1,8) blocked
    assertFalse(WorldCollisionEngine.canMoveTo(meadow, 1, 8))
    // Shrine at (6,1) and Rival at (3,6) are solid interactive tiles
    assertFalse(WorldCollisionEngine.canMoveTo(meadow, 6, 1))
    assertFalse(WorldCollisionEngine.canMoveTo(meadow, 3, 6))
    // Walkable path at (5,1) and tall grass at (1,1) allowed
    assertTrue(WorldCollisionEngine.canMoveTo(meadow, 5, 1))
    assertTrue(WorldCollisionEngine.canMoveTo(meadow, 1, 1))
  }

  @Test
  fun interactionManager_detectsAdjacentObjectsAndGrass() {
    val meadow = SeedCatalog.zoneById("verdant_meadow")
    // Standing at (5,1) facing right toward Shrine at (6,1)
    val shrineNear =
      WorldInteractionManager.findNearbyInteraction(meadow, 5, 1, FacingDirection.RIGHT)
    assertEquals(InteractionKind.SHRINE, shrineNear?.kind)

    // Standing at (3,5) facing down toward Rival at (3,6)
    val rivalNear =
      WorldInteractionManager.findNearbyInteraction(meadow, 3, 5, FacingDirection.DOWN)
    assertEquals(InteractionKind.RIVAL, rivalNear?.kind)

    // Standing on open path (2,4) with no adjacent objects -> null
    val none = WorldInteractionManager.findNearbyInteraction(meadow, 2, 4, FacingDirection.DOWN)
    assertNull(none)
  }

  @Test
  fun characterState_usesIdleWhenStationaryAndAlternatesWalkFrames() {
    val idle = PlayerCharacterState(facing = FacingDirection.LEFT, isMoving = false, walkStepToggle = true)
    assertEquals(0, idle.currentSpriteCol)

    val stepA = PlayerCharacterState(facing = FacingDirection.RIGHT, isMoving = true, walkStepToggle = true)
    val stepB = PlayerCharacterState(facing = FacingDirection.RIGHT, isMoving = true, walkStepToggle = false)
    assertEquals(1, stepA.currentSpriteCol)
    assertEquals(2, stepB.currentSpriteCol)
  }

  @Test
  fun userAccount_and_sessionStates_haveSafeDefaults() {
    val defaultAccount = com.example.domain.model.UserAccount()
    assertEquals("", defaultAccount.uid)
    assertEquals("Ashwin", defaultAccount.trainerName)
    assertEquals(1L, defaultAccount.syncVersion)

    val authState: com.example.domain.model.AuthSessionState =
      com.example.domain.model.AuthSessionState.Authenticated(defaultAccount)
    assertTrue(authState is com.example.domain.model.AuthSessionState.Authenticated)
    assertFalse(com.example.domain.model.AuthSessionState.Guest == authState)
  }

  @Test
  fun houseTile_blocksCollisionAndTriggersEnterHouseInteraction() {
    val meadow = SeedCatalog.zoneById("verdant_meadow")
    // House in verdant_meadow is at (6, 8)
    assertFalse(WorldCollisionEngine.canMoveTo(meadow, 6, 8))
    // Standing at (6, 7) facing down toward the house entrance
    val nearHouse =
      WorldInteractionManager.findNearbyInteraction(meadow, 6, 7, FacingDirection.DOWN)
    assertEquals(InteractionKind.HOUSE, nearHouse?.kind)
    assertEquals("Enter House", nearHouse?.label)

    val woods = com.example.data.local.AdventureCatalog.locations.first { it.id == "whispering_woods" }
    val prog = com.example.domain.model.ExplorationProgress()
    // House in whispering_woods is at (6, 8)
    assertFalse(com.example.world.AdventureWorldEngine.isTilePassable(woods, 6, 8, prog))
    val advNearHouse =
      com.example.world.AdventureWorldEngine.findNearbyInteraction(
        woods,
        6,
        7,
        FacingDirection.DOWN,
        prog,
      )
    assertEquals(InteractionKind.HOUSE, advNearHouse?.kind)
    assertEquals("Enter House", advNearHouse?.label)
  }

  @Test
  fun chestTile_blocksCollisionAndRespectsOpenedState() {
    val woods = com.example.data.local.AdventureCatalog.locations.first { it.id == "whispering_woods" }
    val prog = com.example.domain.model.ExplorationProgress()
    // Accessible Common Chest in whispering_woods is at (8, 7)
    assertFalse(com.example.world.AdventureWorldEngine.isTilePassable(woods, 8, 7, prog))
    val nearChest =
      com.example.world.AdventureWorldEngine.findNearbyInteraction(
        woods,
        7,
        7,
        FacingDirection.RIGHT,
        prog,
      )
    assertEquals(InteractionKind.CHEST, nearChest?.kind)
    assertEquals("Open Chest", nearChest?.label)

    // Once collected, nearby interaction no longer offers opening
    val openedProg = prog.copy(collectedTreasureIds = setOf("treasure_woods_supply"))
    assertFalse(com.example.world.AdventureWorldEngine.isTilePassable(woods, 8, 7, openedProg))
    val afterOpened =
      com.example.world.AdventureWorldEngine.findNearbyInteraction(
        woods,
        7,
        7,
        FacingDirection.RIGHT,
        openedProg,
      )
    assertNull(afterOpened)

    // Sealed chest in whispering_woods (1, 2) shows Sealed Chest until puzzle solved
    val nearSealed =
      com.example.world.AdventureWorldEngine.findNearbyInteraction(
        woods,
        1,
        3,
        FacingDirection.UP,
        prog,
      )
    assertEquals(InteractionKind.CHEST, nearSealed?.kind)
    assertEquals("Sealed Chest", nearSealed?.label)
  }
}
