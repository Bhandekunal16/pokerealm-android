package com.example.domain.battle

import com.example.domain.model.PokemonMove
import kotlin.math.roundToInt

object DamageCalculator {

  fun calculate(
    attacker: BattleCombatant,
    defender: BattleCombatant,
    move: PokemonMove,
    random: BattleRandom = DefaultBattleRandom,
    rules: BattleRulesConfig = BattleRulesConfig(),
  ): DamageResult {
    val category = MoveCategory.fromString(move.category)
    if (AbilityEffectEngine.blocksSelfDestruct(move.name, attacker.abilityName, defender.abilityName)) {
      return DamageResult(
        damage = 0,
        effectivenessMultiplier = 0.0f,
        isImmune = true,
        isCriticalHit = false,
        stabApplied = false,
        abilityNote = "Damp prevented ${move.name} from exploding!",
      )
    }
    if (category == MoveCategory.STATUS || move.power <= 0) {
      return DamageResult(
        damage = 0,
        effectivenessMultiplier = 1.0f,
        isImmune = false,
        isCriticalHit = false,
        stabApplied = false,
      )
    }

    val abilityIncoming =
      AbilityEffectEngine.evaluateIncomingMove(
        defenderName = defender.name,
        defenderAbility = defender.abilityName,
        moveType = move.type,
        defenderCurrentHp = defender.currentHp,
        defenderMaxHp = defender.maxHp,
      )
    if (abilityIncoming.isImmune) {
      return DamageResult(
        damage = 0,
        effectivenessMultiplier = 0.0f,
        isImmune = true,
        isCriticalHit = false,
        stabApplied = false,
        absorbedByAbilityHeal = abilityIncoming.healAmount,
        activateFlashFire = abilityIncoming.activateFlashFire,
        abilityNote = abilityIncoming.logMessage,
      )
    }

    val typeMultiplier =
      TypeEffectivenessCalculator.multiplier(
        attackType = move.type,
        defensePrimaryType = defender.primaryType,
        defenseSecondaryType = defender.secondaryType,
      )
    if (typeMultiplier == 0.0f) {
      return DamageResult(
        damage = 0,
        effectivenessMultiplier = 0.0f,
        isImmune = true,
        isCriticalHit = false,
        stabApplied = false,
      )
    }

    val critDenom = rules.critDenominator.coerceAtLeast(1)
    val isCritical = random.nextInt(critDenom) == 0

    val rawOffensiveStat =
      if (category == MoveCategory.SPECIAL) attacker.specialAttack else attacker.attack
    val rawDefensiveStat =
      if (category == MoveCategory.SPECIAL) defender.specialDefense else defender.defense

    val stageAdjustedAttack =
      if (category == MoveCategory.PHYSICAL) {
        val stage = if (isCritical && attacker.attackStage < 0) 0 else attacker.attackStage.coerceIn(-6, 6)
        rawOffensiveStat *
          stageMultiplier(stage) *
          AbilityEffectEngine.physicalAttackMultiplier(attacker.abilityName, attacker.status)
      } else {
        rawOffensiveStat.toFloat()
      }

    val burnFactor =
      if (category == MoveCategory.PHYSICAL &&
        attacker.status == StatusCondition.BURN &&
        !AbilityEffectEngine.ignoresBurnAttackDrop(attacker.abilityName)
      ) {
        0.5f
      } else {
        1.0f
      }

    val effectivePower =
      move.power *
        AbilityEffectEngine.offensivePowerMultiplier(
          attackerAbility = attacker.abilityName,
          moveType = move.type,
          currentHp = attacker.currentHp,
          maxHp = attacker.maxHp,
          flashFireBoosted = attacker.flashFireBoosted,
        )

    val baseDamage =
      (((2f * attacker.level.coerceAtLeast(1) / 5f + 2f) *
        effectivePower *
        ((stageAdjustedAttack * burnFactor) / rawDefensiveStat.coerceAtLeast(1).toFloat())) / 50f) + 2f

    val stab =
      move.type.equals(attacker.primaryType, ignoreCase = true) ||
        move.type.equals(attacker.secondaryType, ignoreCase = true)
    val stabMultiplier =
      if (stab) AbilityEffectEngine.stabMultiplier(attacker.abilityName) else 1.0f
    val critMultiplier = if (isCritical) rules.critMultiplier else 1.0f
    val minVar = rules.minVariancePercent.coerceIn(50, 100)
    val maxVar = rules.maxVariancePercent.coerceIn(minVar, 100)
    val varianceSpan = (maxVar - minVar + 1).coerceAtLeast(1)
    val variance = (minVar + random.nextInt(varianceSpan)) / 100f

    val computed =
      (baseDamage * stabMultiplier * typeMultiplier * abilityIncoming.damageMultiplier * critMultiplier * variance)
        .roundToInt()
        .coerceAtLeast(1)

    val (finalDamage, survivedBySturdy) =
      AbilityEffectEngine.applySturdyIfApplicable(
        defenderAbility = defender.abilityName,
        defenderCurrentHp = defender.currentHp,
        defenderMaxHp = defender.maxHp,
        incomingDamage = computed,
      )

    return DamageResult(
      damage = finalDamage,
      effectivenessMultiplier = typeMultiplier,
      isImmune = false,
      isCriticalHit = isCritical,
      stabApplied = stab,
      survivedBySturdy = survivedBySturdy,
      abilityNote = if (survivedBySturdy) "${defender.name} endured the hit with Sturdy!" else null,
    )
  }

  private fun stageMultiplier(stage: Int): Float =
    when {
      stage > 0 -> (2f + stage) / 2f
      stage < 0 -> 2f / (2f - stage)
      else -> 1.0f
    }
}
