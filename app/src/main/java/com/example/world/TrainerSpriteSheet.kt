package com.example.world

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

enum class FacingDirection(val rowIndex: Int) {
  DOWN(0),
  UP(1),
  LEFT(2),
  RIGHT(3),
}

/**
 * Generates transparent-background pixel-art sprite sheets (4 directions x 3 frames)
 * for the player trainer and rival NPCs, and draws crisp nearest-neighbor sprite slices.
 */
object TrainerSpriteSheet {
  const val FRAME_W = 16
  const val FRAME_H = 20
  const val COLS = 3 // 0 = idle, 1 = walk step A, 2 = walk step B
  const val ROWS = 4 // 0 = down, 1 = up, 2 = left, 3 = right

  val playerSheet: ImageBitmap by lazy {
    buildCharacterSheet(
      hatMain = Color(0xFFE63946),
      hatTrim = Color(0xFFF8FAFC),
      jacketMain = Color(0xFFDC2626),
      jacketAccent = Color(0xFFF8FAFC),
      pants = Color(0xFF2563EB),
      shoes = Color(0xFF1E293B),
      hair = Color(0xFF1E1B2E),
      skin = Color(0xFFFCD5B5),
    )
  }

  val rivalSheet: ImageBitmap by lazy {
    buildCharacterSheet(
      hatMain = Color(0xFF6D28D9),
      hatTrim = Color(0xFFFFB703),
      jacketMain = Color(0xFF4C1D95),
      jacketAccent = Color(0xFFFFB703),
      pants = Color(0xFF334155),
      shoes = Color(0xFF0F172A),
      hair = Color(0xFF312E81),
      skin = Color(0xFFF3C6A5),
    )
  }

  val villagerEmeraldSheet: ImageBitmap by lazy {
    buildCharacterSheet(
      hatMain = Color(0xFF15803D),
      hatTrim = Color(0xFFFEF08A),
      jacketMain = Color(0xFF16A34A),
      jacketAccent = Color(0xFFECFCCB),
      pants = Color(0xFF78350F),
      shoes = Color(0xFF292524),
      hair = Color(0xFF451A03),
      skin = Color(0xFFFAD2B4),
    )
  }

  val explorerAmberSheet: ImageBitmap by lazy {
    buildCharacterSheet(
      hatMain = Color(0xFFB45309),
      hatTrim = Color(0xFFFEF3C7),
      jacketMain = Color(0xFFD97706),
      jacketAccent = Color(0xFFFFFBEB),
      pants = Color(0xFF3F6212),
      shoes = Color(0xFF1C1917),
      hair = Color(0xFF292524),
      skin = Color(0xFFE7B894),
    )
  }

  val scholarTealSheet: ImageBitmap by lazy {
    buildCharacterSheet(
      hatMain = Color(0xFF0F766E),
      hatTrim = Color(0xFFCCFBF1),
      jacketMain = Color(0xFF0284C7),
      jacketAccent = Color(0xFFE0F2FE),
      pants = Color(0xFF1E293B),
      shoes = Color(0xFF0F172A),
      hair = Color(0xFF334155),
      skin = Color(0xFFFDE0C8),
    )
  }

  fun npcSheetForId(id: String): ImageBitmap =
    when (kotlin.math.abs(id.hashCode()) % 3) {
      0 -> villagerEmeraldSheet
      1 -> explorerAmberSheet
      else -> scholarTealSheet
    }

  fun drawCharacterFrame(
    drawScope: DrawScope,
    sheet: ImageBitmap,
    direction: FacingDirection,
    frameCol: Int,
    tileLeft: Float,
    tileTop: Float,
    tileWidth: Float,
    tileHeight: Float,
    bobOffsetY: Float = 0f,
  ) {
    val col = frameCol.coerceIn(0, COLS - 1)
    val row = direction.rowIndex.coerceIn(0, ROWS - 1)

    // Soft shadow beneath character feet
    drawScope.drawOval(
      color = Color.Black.copy(alpha = 0.34f),
      topLeft = Offset(tileLeft + tileWidth * 0.22f, tileTop + tileHeight * 0.76f),
      size = Size(tileWidth * 0.56f, tileHeight * 0.18f),
    )

    // Scale 16x20 sprite to sit slightly taller than a single square tile for 2.5D RPG depth
    val spriteW = (tileWidth * 0.88f).roundToInt().coerceAtLeast(1)
    val spriteH = (spriteW * (FRAME_H.toFloat() / FRAME_W.toFloat())).roundToInt().coerceAtLeast(1)
    val dstX = (tileLeft + (tileWidth - spriteW) / 2f).roundToInt()
    val dstY = (tileTop + tileHeight - spriteH - tileHeight * 0.08f + bobOffsetY).roundToInt()

    drawScope.drawImage(
      image = sheet,
      srcOffset = IntOffset(col * FRAME_W, row * FRAME_H),
      srcSize = IntSize(FRAME_W, FRAME_H),
      dstOffset = IntOffset(dstX, dstY),
      dstSize = IntSize(spriteW, spriteH),
      filterQuality = FilterQuality.None,
    )
  }

  private fun buildCharacterSheet(
    hatMain: Color,
    hatTrim: Color,
    jacketMain: Color,
    jacketAccent: Color,
    pants: Color,
    shoes: Color,
    hair: Color,
    skin: Color,
  ): ImageBitmap {
    val bmp = Bitmap.createBitmap(FRAME_W * COLS, FRAME_H * ROWS, Bitmap.Config.ARGB_8888)
    bmp.eraseColor(android.graphics.Color.TRANSPARENT)

    val outline = Color(0xFF141B2D)
    val eye = Color(0xFF0F172A)
    val glove = Color(0xFFF1F5F9)
    val hatShadow = Color(
      red = (hatMain.red * 0.75f),
      green = (hatMain.green * 0.75f),
      blue = (hatMain.blue * 0.75f),
      alpha = 1f,
    )

    fun px(frameCol: Int, frameRow: Int, x: Int, y: Int, c: Color) {
      if (x in 0 until FRAME_W && y in 0 until FRAME_H) {
        bmp.setPixel(frameCol * FRAME_W + x, frameRow * FRAME_H + y, c.toArgb())
      }
    }

    fun hLine(cIdx: Int, rIdx: Int, xStart: Int, xEnd: Int, y: Int, c: Color) {
      for (x in xStart..xEnd) px(cIdx, rIdx, x, y, c)
    }

    fun rect(cIdx: Int, rIdx: Int, x1: Int, y1: Int, x2: Int, y2: Int, c: Color) {
      for (y in y1..y2) hLine(cIdx, rIdx, x1, x2, y, c)
    }

    for (dir in FacingDirection.entries) {
      val r = dir.rowIndex
      for (frame in 0 until COLS) {
        val walkBob = if (frame == 0) 0 else -1
        val hy = walkBob // head vertical offset

        // --- HEAD & HAT (rows y = 1..10) ---
        when (dir) {
          FacingDirection.DOWN -> {
            // Hat crown
            hLine(frame, r, 5, 10, 1 + hy, outline)
            hLine(frame, r, 4, 11, 2 + hy, outline)
            rect(frame, r, 5, 2 + hy, 10, 4 + hy, hatMain)
            px(frame, r, 4, 3 + hy, outline)
            px(frame, r, 11, 3 + hy, outline)
            // White cap emblem
            hLine(frame, r, 7, 8, 3 + hy, hatTrim)
            // Cap brim
            hLine(frame, r, 4, 11, 5 + hy, hatShadow)
            hLine(frame, r, 6, 9, 5 + hy, hatTrim)
            // Face
            px(frame, r, 3, 6 + hy, outline)
            px(frame, r, 12, 6 + hy, outline)
            rect(frame, r, 4, 6 + hy, 11, 9 + hy, skin)
            px(frame, r, 4, 6 + hy, hair)
            px(frame, r, 11, 6 + hy, hair)
            px(frame, r, 3, 7 + hy, outline)
            px(frame, r, 12, 7 + hy, outline)
            px(frame, r, 4, 8 + hy, outline)
            px(frame, r, 11, 8 + hy, outline)
            // Eyes
            px(frame, r, 6, 7 + hy, eye)
            px(frame, r, 6, 8 + hy, eye)
            px(frame, r, 9, 7 + hy, eye)
            px(frame, r, 9, 8 + hy, eye)
            // Chin outline
            hLine(frame, r, 5, 10, 10 + hy, outline)
          }

          FacingDirection.UP -> {
            // Back of hat & hair
            hLine(frame, r, 5, 10, 1 + hy, outline)
            hLine(frame, r, 4, 11, 2 + hy, outline)
            rect(frame, r, 5, 2 + hy, 10, 5 + hy, hatMain)
            hLine(frame, r, 4, 11, 6 + hy, hatShadow)
            px(frame, r, 3, 3 + hy, outline)
            px(frame, r, 12, 3 + hy, outline)
            px(frame, r, 3, 4 + hy, outline)
            px(frame, r, 12, 4 + hy, outline)
            px(frame, r, 3, 5 + hy, outline)
            px(frame, r, 12, 5 + hy, outline)
            // Hair back
            rect(frame, r, 4, 7 + hy, 11, 9 + hy, hair)
            px(frame, r, 3, 7 + hy, outline)
            px(frame, r, 12, 7 + hy, outline)
            px(frame, r, 4, 8 + hy, outline)
            px(frame, r, 11, 8 + hy, outline)
            hLine(frame, r, 5, 10, 10 + hy, outline)
          }

          FacingDirection.LEFT -> {
            // Side-facing left cap + visor sticking left
            hLine(frame, r, 5, 10, 1 + hy, outline)
            rect(frame, r, 4, 2 + hy, 11, 4 + hy, hatMain)
            px(frame, r, 3, 3 + hy, outline)
            px(frame, r, 12, 3 + hy, outline)
            px(frame, r, 5, 3 + hy, hatTrim)
            // Left-pointing brim
            hLine(frame, r, 2, 10, 5 + hy, hatShadow)
            hLine(frame, r, 3, 5, 5 + hy, hatTrim)
            // Face + back hair
            rect(frame, r, 4, 6 + hy, 7, 9 + hy, skin)
            rect(frame, r, 8, 6 + hy, 11, 9 + hy, hair)
            px(frame, r, 5, 7 + hy, eye)
            px(frame, r, 5, 8 + hy, eye)
            px(frame, r, 3, 6 + hy, outline)
            px(frame, r, 3, 7 + hy, outline)
            px(frame, r, 12, 6 + hy, outline)
            px(frame, r, 12, 7 + hy, outline)
            hLine(frame, r, 4, 11, 10 + hy, outline)
          }

          FacingDirection.RIGHT -> {
            // Side-facing right cap + visor sticking right
            hLine(frame, r, 5, 10, 1 + hy, outline)
            rect(frame, r, 4, 2 + hy, 11, 4 + hy, hatMain)
            px(frame, r, 3, 3 + hy, outline)
            px(frame, r, 12, 3 + hy, outline)
            px(frame, r, 10, 3 + hy, hatTrim)
            // Right-pointing brim
            hLine(frame, r, 5, 13, 5 + hy, hatShadow)
            hLine(frame, r, 10, 12, 5 + hy, hatTrim)
            // Back hair + face
            rect(frame, r, 4, 6 + hy, 7, 9 + hy, hair)
            rect(frame, r, 8, 6 + hy, 11, 9 + hy, skin)
            px(frame, r, 10, 7 + hy, eye)
            px(frame, r, 10, 8 + hy, eye)
            px(frame, r, 3, 6 + hy, outline)
            px(frame, r, 3, 7 + hy, outline)
            px(frame, r, 12, 6 + hy, outline)
            px(frame, r, 12, 7 + hy, outline)
            hLine(frame, r, 4, 11, 10 + hy, outline)
          }
        }

        // --- TORSO & ARMS (rows y = 10..15) ---
        val torsoY = 11 + walkBob
        when (dir) {
          FacingDirection.DOWN, FacingDirection.UP -> {
            rect(frame, r, 5, torsoY, 10, torsoY + 3, jacketMain)
            if (dir == FacingDirection.DOWN) {
              // White jacket zipper / shirt stripe
              px(frame, r, 7, torsoY, jacketAccent)
              px(frame, r, 8, torsoY, jacketAccent)
              px(frame, r, 7, torsoY + 1, jacketAccent)
              px(frame, r, 8, torsoY + 1, jacketAccent)
            } else {
              // Backpack on back when facing UP
              rect(frame, r, 6, torsoY, 9, torsoY + 2, hatShadow)
            }
            // Arms swing opposite legs
            val leftArmY = when (frame) {
              1 -> torsoY + 1
              2 -> torsoY - 1
              else -> torsoY
            }
            val rightArmY = when (frame) {
              1 -> torsoY - 1
              2 -> torsoY + 1
              else -> torsoY
            }
            // Left arm
            px(frame, r, 3, leftArmY, outline)
            px(frame, r, 4, leftArmY, jacketMain)
            px(frame, r, 4, leftArmY + 1, jacketMain)
            px(frame, r, 4, leftArmY + 2, glove)
            px(frame, r, 3, leftArmY + 2, outline)
            // Right arm
            px(frame, r, 12, rightArmY, outline)
            px(frame, r, 11, rightArmY, jacketMain)
            px(frame, r, 11, rightArmY + 1, jacketMain)
            px(frame, r, 11, rightArmY + 2, glove)
            px(frame, r, 12, rightArmY + 2, outline)
          }

          FacingDirection.LEFT, FacingDirection.RIGHT -> {
            rect(frame, r, 5, torsoY, 10, torsoY + 3, jacketMain)
            // Backpack edge
            val packX = if (dir == FacingDirection.LEFT) 10 else 5
            px(frame, r, packX, torsoY, hatShadow)
            px(frame, r, packX, torsoY + 1, hatShadow)
            // Swinging side arm
            val armShift = when (frame) {
              1 -> -1
              2 -> 1
              else -> 0
            }
            val armX = 7 + armShift
            px(frame, r, armX, torsoY + 1, jacketAccent)
            px(frame, r, armX, torsoY + 2, glove)
          }
        }

        // --- LEGS & BOOTS (rows y = 15..19) ---
        val legBaseY = 15 + walkBob
        when (dir) {
          FacingDirection.DOWN, FacingDirection.UP -> {
            when (frame) {
              0 -> {
                // Idle stance: both legs planted
                rect(frame, r, 5, legBaseY, 7, legBaseY + 2, pants)
                rect(frame, r, 8, legBaseY, 10, legBaseY + 2, pants)
                hLine(frame, r, 5, 7, legBaseY + 3, shoes)
                hLine(frame, r, 8, 10, legBaseY + 3, shoes)
              }
              1 -> {
                // Left leg forward/down, right leg lifted
                rect(frame, r, 5, legBaseY, 7, legBaseY + 3, pants)
                hLine(frame, r, 5, 7, legBaseY + 4, shoes)
                rect(frame, r, 8, legBaseY, 10, legBaseY + 1, pants)
                hLine(frame, r, 8, 10, legBaseY + 2, shoes)
              }
              else -> {
                // Right leg forward/down, left leg lifted
                rect(frame, r, 5, legBaseY, 7, legBaseY + 1, pants)
                hLine(frame, r, 5, 7, legBaseY + 2, shoes)
                rect(frame, r, 8, legBaseY, 10, legBaseY + 3, pants)
                hLine(frame, r, 8, 10, legBaseY + 4, shoes)
              }
            }
          }

          FacingDirection.LEFT, FacingDirection.RIGHT -> {
            when (frame) {
              0 -> {
                // Side idle
                rect(frame, r, 6, legBaseY, 9, legBaseY + 2, pants)
                hLine(frame, r, 6, 9, legBaseY + 3, shoes)
              }
              1 -> {
                // Stride split A
                rect(frame, r, 5, legBaseY, 7, legBaseY + 2, pants)
                hLine(frame, r, 4, 6, legBaseY + 3, shoes)
                rect(frame, r, 8, legBaseY, 10, legBaseY + 2, pants)
                hLine(frame, r, 9, 11, legBaseY + 3, shoes)
              }
              else -> {
                // Stride split B
                rect(frame, r, 6, legBaseY, 9, legBaseY + 2, pants)
                hLine(frame, r, 5, 7, legBaseY + 3, shoes)
                hLine(frame, r, 9, 10, legBaseY + 3, shoes)
              }
            }
          }
        }
      }
    }

    return bmp.asImageBitmap()
  }
}
