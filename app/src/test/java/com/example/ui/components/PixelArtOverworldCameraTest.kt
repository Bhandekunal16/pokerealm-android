package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PixelArtOverworldCameraTest {

  @Test
  fun overviewZoomShowsFullMapAndMapsCornersAccurately() {
    val cam =
      computeOverworldCamera(
        canvasW = 1000f,
        canvasH = 1000f,
        cols = 10,
        rows = 10,
        focusX = 4f,
        focusY = 4f,
        zoom = 1.0f,
      )
    assertEquals(0f, cam.offsetX, 0.01f)
    assertEquals(0f, cam.offsetY, 0.01f)
    assertEquals(100f, cam.tileW, 0.01f)
    assertEquals(0, cam.minCol)
    assertEquals(9, cam.maxCol)
    assertEquals(0 to 0, cam.screenToTile(10f, 10f, 10, 10))
    assertEquals(9 to 9, cam.screenToTile(995f, 995f, 10, 10))
    assertEquals(3 to 7, cam.screenToTile(350f, 750f, 10, 10))
  }

  @Test
  fun followZoomCentersFocusTileAndClampsAtMapEdges() {
    val centered =
      computeOverworldCamera(
        canvasW = 1000f,
        canvasH = 1000f,
        cols = 12,
        rows = 12,
        focusX = 6f,
        focusY = 6f,
        zoom = 1.5f,
      )
    // Tapping exact canvas center should hit the focused tile (6, 6)
    assertEquals(6 to 6, centered.screenToTile(500f, 500f, 12, 12))
    assertTrue(centered.minCol >= 0)
    assertTrue(centered.maxCol <= 11)

    // Focus near top-left clamps offsets to 0
    val topLeft =
      computeOverworldCamera(
        canvasW = 1000f,
        canvasH = 1000f,
        cols = 12,
        rows = 12,
        focusX = 0f,
        focusY = 0f,
        zoom = 1.5f,
      )
    assertEquals(0f, topLeft.offsetX, 0.01f)
    assertEquals(0f, topLeft.offsetY, 0.01f)
    assertEquals(0 to 0, topLeft.screenToTile(5f, 5f, 12, 12))

    // Focus near bottom-right clamps offsets to canvas - world
    val bottomRight =
      computeOverworldCamera(
        canvasW = 1000f,
        canvasH = 1000f,
        cols = 12,
        rows = 12,
        focusX = 11f,
        focusY = 11f,
        zoom = 1.5f,
      )
    assertEquals(-500f, bottomRight.offsetX, 0.1f)
    assertEquals(-500f, bottomRight.offsetY, 0.1f)
    assertEquals(11 to 11, bottomRight.screenToTile(995f, 995f, 12, 12))
  }
}
