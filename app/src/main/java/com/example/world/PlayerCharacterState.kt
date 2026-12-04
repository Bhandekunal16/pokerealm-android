package com.example.world

/**
 * Holds synchronized character rendering and grid-movement animation state.
 */
data class PlayerCharacterState(
  val facing: FacingDirection = FacingDirection.DOWN,
  val isMoving: Boolean = false,
  val walkStepToggle: Boolean = false,
) {
  val currentSpriteCol: Int
    get() =
      if (!isMoving) 0
      else if (walkStepToggle) 1 else 2
}
