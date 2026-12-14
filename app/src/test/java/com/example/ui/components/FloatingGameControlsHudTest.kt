package com.example.ui.components

import com.example.world.InteractionKind
import com.example.world.NearbyInteraction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingGameControlsHudTest {

  @Test
  fun quantizeJoystickDirectionRespectsDeadzoneAndDominantAxis() {
    assertEquals(0 to 0, quantizeJoystickDirection(5f, -5f, deadzonePx = 15f))
    assertEquals(1 to 0, quantizeJoystickDirection(30f, 10f, deadzonePx = 15f))
    assertEquals(-1 to 0, quantizeJoystickDirection(-28f, -12f, deadzonePx = 15f))
    assertEquals(0 to -1, quantizeJoystickDirection(6f, -32f, deadzonePx = 15f))
    assertEquals(0 to 1, quantizeJoystickDirection(-8f, 40f, deadzonePx = 15f))
  }

  @Test
  fun resolvePrimaryHudActionMapsNearbyObjectsContextually() {
    val shrine = resolvePrimaryHudAction(NearbyInteraction(InteractionKind.SHRINE, 1, 1, "Heal"), false)
    assertEquals("Heal Party", shrine.label)
    assertTrue(shrine.enabled)

    val mart = resolvePrimaryHudAction(NearbyInteraction(InteractionKind.MART, 1, 1, "Mart"), false)
    assertEquals("Open Shop", mart.label)
    assertTrue(mart.enabled)

    val npc = resolvePrimaryHudAction(NearbyInteraction(InteractionKind.NPC, 1, 1, "Talk"), false)
    assertEquals("Talk", npc.label)
    assertTrue(npc.enabled)

    val chest = resolvePrimaryHudAction(NearbyInteraction(InteractionKind.CHEST, 1, 1, "Open"), false)
    assertEquals("Open", chest.label)
    assertTrue(chest.enabled)

    val portal = resolvePrimaryHudAction(NearbyInteraction(InteractionKind.ADVENTURE_PORTAL, 1, 1, "Enter"), false)
    assertEquals("Enter", portal.label)
    assertTrue(portal.enabled)

    val grass = resolvePrimaryHudAction(null, isStandingInGrass = true)
    assertEquals("Search", grass.label)
    assertTrue(grass.enabled)
    assertTrue(grass.triggersSearchWild)

    val idle = resolvePrimaryHudAction(null, isStandingInGrass = false)
    assertEquals("Interact", idle.label)
    assertFalse(idle.enabled)
  }

  @Test
  fun squareTileCameraCoversFullViewportWhenZoomedAndFitsWholeMapAtOverview() {
    val zoomed =
      computeOverworldCamera(
        canvasW = 800f,
        canvasH = 1400f,
        cols = 10,
        rows = 10,
        focusX = 5f,
        focusY = 5f,
        zoom = 1.35f,
        preserveSquareTiles = true,
      )
    assertEquals(zoomed.tileW, zoomed.tileH, 0.01f)
    assertTrue(zoomed.tileW * 10 >= 1400f)

    val overview =
      computeOverworldCamera(
        canvasW = 800f,
        canvasH = 1400f,
        cols = 10,
        rows = 10,
        focusX = 5f,
        focusY = 5f,
        zoom = 1.0f,
        preserveSquareTiles = true,
      )
    assertEquals(overview.tileW, overview.tileH, 0.01f)
    assertEquals(80f, overview.tileW, 0.01f)
    assertEquals(300f, overview.offsetY, 0.01f)
  }
}
