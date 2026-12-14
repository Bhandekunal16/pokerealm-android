package com.example.domain.battle

import com.example.domain.model.PokemonMove
import kotlin.math.roundToInt

/**
 * Configurable battle rules controlling critical hits and random damage variation.
 */
data class BattleRulesConfig(
  val critDenominator: Int = 16,
  val critMultiplier: Float = 1.5f,
  val minVariancePercent: Int = 85,
  val maxVariancePercent: Int = 100,
)

/**
 * Configurable AI decision profiles for wild and trainer opponents.
 */
enum class BattleAiDifficulty {
  WILD_SIMPLE,
  TRAINER_STRATEGIC,
  BOSS_TACTICAL,
}

/**
 * Resolved secondary move effects supporting both explicit metadata and classic move names.
 */
data class ResolvedMoveEffects(
  val healPercent: Int = 0,
  val recoilPercent: Int = 0,
  val drainPercent: Int = 0,
  val selfAttackStageDelta: Int = 0,
  val targetAttackStageDelta: Int = 0,
)

object MoveSecondaryEffectsResolver {
  fun resolve(move: PokemonMove): ResolvedMoveEffects {
    val hasExplicit =
      move.healPercent != 0 ||
        move.recoilPercent != 0 ||
        move.drainPercent != 0 ||
        move.selfAttackStageDelta != 0 ||
        move.targetAttackStageDelta != 0
    if (hasExplicit) {
      return ResolvedMoveEffects(
        healPercent = move.healPercent.coerceIn(0, 100),
        recoilPercent = move.recoilPercent.coerceIn(0, 100),
        drainPercent = move.drainPercent.coerceIn(0, 100),
        selfAttackStageDelta = move.selfAttackStageDelta.coerceIn(-6, 6),
        targetAttackStageDelta = move.targetAttackStageDelta.coerceIn(-6, 6),
      )
    }

    val key = move.name.trim().lowercase()
    return when {
      key in setOf("recover", "roost", "synthesis", "milk drink", "moonlight", "soft-boiled", "slack off", "morning sun") ->
        ResolvedMoveEffects(healPercent = 50)
      key == "rest" ->
        ResolvedMoveEffects(healPercent = 100)
      key in setOf("take down", "submission", "wild charge", "head charge") ->
        ResolvedMoveEffects(recoilPercent = 25)
      key in setOf("double-edge", "flare blitz", "brave bird", "volt tackle", "wood hammer") ->
        ResolvedMoveEffects(recoilPercent = 33)
      key in setOf("absorb", "mega drain", "giga drain", "leech life", "drain punch", "draining kiss") ->
        ResolvedMoveEffects(drainPercent = 50)
      key in setOf("swords dance", "belly drum") ->
        ResolvedMoveEffects(selfAttackStageDelta = 2)
      key in setOf("howl", "meditate", "sharpen", "growth", "bulk up", "work up", "coil", "dragon dance") ->
        ResolvedMoveEffects(selfAttackStageDelta = 1)
      key in setOf("charm", "feather dance") ->
        ResolvedMoveEffects(targetAttackStageDelta = -2)
      key in setOf("growl", "play nice", "baby-doll eyes", "tail whip", "leer") ->
        ResolvedMoveEffects(targetAttackStageDelta = -1)
      else -> ResolvedMoveEffects()
    }
  }
}

/**
 * Strategic opponent move selector supporting configurable AI difficulty.
 * Always filters out moves with 0 PP and falls back to null (Struggle) when exhausted.
 */
object BattleAiSelector {

  fun selectMoveIndex(
    enemyMoves: List<PokemonMove>,
    attacker: BattleCombatant?,
    defender: BattleCombatant?,
    difficulty: BattleAiDifficulty,
    random: BattleRandom = DefaultBattleRandom,
  ): Int? {
    val usable = enemyMoves.mapIndexedNotNull { idx, move -> if (move.currentPp > 0) idx to move else null }
    if (usable.isEmpty()) return null
    if (usable.size == 1) return usable.first().first
    if (attacker == null || defender == null) {
      return usable[random.nextInt(usable.size)].first
    }

    val scored =
      usable.map { (idx, move) ->
        idx to scoreMove(move, attacker, defender, difficulty, random)
      }

    return when (difficulty) {
      BattleAiDifficulty.WILD_SIMPLE -> {
        // Avoid completely immune moves when any non-immune option exists, then pick with light bias.
        val positive = scored.filter { it.second > 5f }.ifEmpty { scored }
        weightedPick(positive, random)
      }
      BattleAiDifficulty.TRAINER_STRATEGIC -> {
        // Pick among the top 2 highest-scoring options so battles feel smart yet varied.
        val sorted = scored.sortedByDescending { it.second }
        val topPool = sorted.take(2).filter { it.second >= sorted.first().second * 0.65f }
        weightedPick(topPool.ifEmpty { listOf(sorted.first()) }, random)
      }
      BattleAiDifficulty.BOSS_TACTICAL -> {
        // Reliably select the best tactical move (ties broken by slight noise).
        scored.maxByOrNull { it.second }?.first ?: usable.first().first
      }
    }
  }

  private fun scoreMove(
    move: PokemonMove,
    attacker: BattleCombatant,
    defender: BattleCombatant,
    difficulty: BattleAiDifficulty,
    random: BattleRandom,
  ): Float {
    val category = MoveCategory.fromString(move.category)
    val effects = MoveSecondaryEffectsResolver.resolve(move)
    val hpRatio = attacker.currentHp.toFloat() / attacker.maxHp.coerceAtLeast(1).toFloat()
    val accuracyFactor = if (move.neverMisses) 1.0f else (move.accuracy.coerceIn(10, 100) / 100f)
    val jitter =
      when (difficulty) {
        BattleAiDifficulty.WILD_SIMPLE -> random.nextFloat() * 18f
        BattleAiDifficulty.TRAINER_STRATEGIC -> random.nextFloat() * 10f
        BattleAiDifficulty.BOSS_TACTICAL -> random.nextFloat() * 4f
      }

    if (category == MoveCategory.STATUS || move.power <= 0) {
      var utility = 12f
      if (effects.healPercent > 0) {
        utility =
          when {
            hpRatio <= 0.35f -> 125f
            hpRatio <= 0.55f -> 85f
            hpRatio >= 0.90f -> 2f
            else -> 25f
          }
      }
      if (move.inflictedStatus != null && move.statusChancePercent > 0) {
        utility =
          if (StatusEffectEngine.canInflictStatus(
              status = move.inflictedStatus,
              targetPrimaryType = defender.primaryType,
              targetSecondaryType = defender.secondaryType,
              currentStatus = defender.status,
              defenderAbility = defender.abilityName,
              fromSecondaryEffect = false,
            )
          ) {
            when (difficulty) {
              BattleAiDifficulty.WILD_SIMPLE -> 38f
              BattleAiDifficulty.TRAINER_STRATEGIC -> 68f
              BattleAiDifficulty.BOSS_TACTICAL -> 76f
            } * accuracyFactor
          } else {
            1f // Redundant or immune status move
          }
      }
      if (effects.selfAttackStageDelta > 0) {
        utility = if (attacker.attackStage < 3 && hpRatio > 0.55f) 56f + effects.selfAttackStageDelta * 12f else 4f
      }
      if (effects.targetAttackStageDelta < 0) {
        utility = if (defender.attackStage > -3 && hpRatio > 0.5f) 42f else 4f
      }
      return utility + jitter
    }

    val effectiveness =
      TypeEffectivenessCalculator.multiplier(move.type, defender.primaryType, defender.secondaryType)
    if (effectiveness == 0.0f) return 0.5f

    val stab =
      if (move.type.equals(attacker.primaryType, ignoreCase = true) ||
        move.type.equals(attacker.secondaryType, ignoreCase = true)
      ) 1.5f else 1.0f

    val offensiveStat = if (category == MoveCategory.SPECIAL) attacker.specialAttack else attacker.attack
    val defensiveStat = (if (category == MoveCategory.SPECIAL) defender.specialDefense else defender.defense).coerceAtLeast(1)
    val statRatio = (offensiveStat.toFloat() / defensiveStat.toFloat()).coerceIn(0.4f, 2.5f)

    var score = move.power * effectiveness * stab * accuracyFactor * (0.65f + 0.35f * statRatio)

    if (move.priority > 0 && defender.currentHp <= (defender.maxHp * 0.3f).roundToInt()) {
      score += 45f // Finish off low-HP target first
    }
    if (effects.drainPercent > 0 && hpRatio < 0.7f) {
      score += 20f
    }
    if (effects.recoilPercent > 0 && hpRatio < 0.3f) {
      score *= 0.6f // Avoid self-KO if healthier option exists
    }
    if (move.inflictedStatus != null && defender.status == StatusCondition.NONE) {
      score += (move.statusChancePercent * 0.25f)
    }

    return score + jitter
  }

  private fun weightedPick(candidates: List<Pair<Int, Float>>, random: BattleRandom): Int {
    val total = candidates.sumOf { it.second.coerceAtLeast(0.1f).toDouble() }.toFloat()
    if (total <= 0f) return candidates.first().first
    var roll = random.nextFloat() * total
    for ((idx, weight) in candidates) {
      roll -= weight.coerceAtLeast(0.1f)
      if (roll <= 0f) return idx
    }
    return candidates.last().first
  }
}
