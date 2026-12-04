package com.example.domain.battle

import com.example.domain.model.PokemonMove
import kotlin.math.roundToInt

sealed interface MoveValidationResult {
  data class Valid(val move: PokemonMove) : MoveValidationResult

  data class Invalid(val reason: String) : MoveValidationResult
}

object AccuracyCalculator {

  fun validateMoveSelection(moves: List<PokemonMove>, moveIndex: Int): MoveValidationResult {
    val move = moves.getOrNull(moveIndex)
      ?: return MoveValidationResult.Invalid("Invalid move selection.")
    if (move.currentPp <= 0 || move.maxPp <= 0) {
      return MoveValidationResult.Invalid("${move.name} has no PP left!")
    }
    return MoveValidationResult.Valid(move)
  }

  fun consumePp(moves: List<PokemonMove>, moveIndex: Int): List<PokemonMove> =
    moves.mapIndexed { idx, move ->
      val safeMax = move.maxPp.coerceAtLeast(1)
      val safeCurrent = move.currentPp.coerceIn(0, safeMax)
      if (idx == moveIndex) {
        move.copy(maxPp = safeMax, currentPp = (safeCurrent - 1).coerceIn(0, safeMax))
      } else {
        move.copy(maxPp = safeMax, currentPp = safeCurrent)
      }
    }

  fun consumeExtraPp(moves: List<PokemonMove>, moveIndex: Int, amount: Int): List<PokemonMove> =
    moves.mapIndexed { idx, move ->
      val safeMax = move.maxPp.coerceAtLeast(1)
      val safeCurrent = move.currentPp.coerceIn(0, safeMax)
      if (idx == moveIndex) {
        move.copy(maxPp = safeMax, currentPp = (safeCurrent - amount.coerceAtLeast(0)).coerceIn(0, safeMax))
      } else {
        move.copy(maxPp = safeMax, currentPp = safeCurrent)
      }
    }

  fun sanitizeMovesPp(moves: List<PokemonMove>): List<PokemonMove> =
    moves.map { move ->
      val safeMax = move.maxPp.coerceAtLeast(1)
      move.copy(maxPp = safeMax, currentPp = move.currentPp.coerceIn(0, safeMax))
    }

  fun effectiveAccuracy(
    move: PokemonMove,
    attackerAbility: String = "",
    accuracyStageMultiplier: Float = 1.0f,
  ): Int {
    if (move.neverMisses || move.accuracy <= 0 || move.accuracy >= 100) return 100
    val multiplier = AbilityEffectEngine.accuracyMultiplier(attackerAbility)
    val effectiveStage =
      if (accuracyStageMultiplier < 1.0f && AbilityEffectEngine.blocksAccuracyReduction(attackerAbility)) {
        1.0f
      } else {
        accuracyStageMultiplier.coerceIn(0.25f, 2.0f)
      }
    return (move.accuracy * multiplier * effectiveStage).roundToInt().coerceIn(1, 100)
  }

  fun doesMoveHit(
    move: PokemonMove,
    attackerAbility: String = "",
    random: BattleRandom = DefaultBattleRandom,
  ): Boolean {
    if (move.neverMisses || move.accuracy <= 0 || move.accuracy >= 100) return true
    val threshold = effectiveAccuracy(move, attackerAbility)
    return random.nextInt(100) < threshold
  }
}
