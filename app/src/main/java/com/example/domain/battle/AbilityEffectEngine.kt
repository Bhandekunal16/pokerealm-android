package com.example.domain.battle

import com.example.domain.model.WeatherState

data class SwitchInAbilityOutcome(
  val targetAttackStageDelta: Int = 0,
  val logMessage: String? = null,
)

data class IncomingTypeAbilityOutcome(
  val isImmune: Boolean = false,
  val healAmount: Int = 0,
  val damageMultiplier: Float = 1.0f,
  val activateFlashFire: Boolean = false,
  val logMessage: String? = null,
)

data class ContactAbilityOutcome(
  val inflictedStatusOnAttacker: StatusCondition? = null,
  val inflictedAttackStageDelta: Int = 0,
  val drainAttackerPpAmount: Int = 0,
  val logMessage: String? = null,
)

/**
 * Centralized ability-effect engine for abilities represented in PokéRealm.
 * Unrecognized abilities safely act as harmless no-ops.
 */
object AbilityEffectEngine {

  private fun norm(abilityName: String): String = abilityName.trim().lowercase()

  fun onCombatantEnter(
    combatantName: String,
    abilityName: String,
    targetCurrentAttackStage: Int,
    targetAbilityName: String = "",
  ): SwitchInAbilityOutcome {
    return when (norm(abilityName)) {
      "intimidate" -> {
        if (norm(targetAbilityName) == "inner focus") {
          SwitchInAbilityOutcome(
            targetAttackStageDelta = 0,
            logMessage = "Inner Focus prevented Attack from falling!",
          )
        } else if (targetCurrentAttackStage > -6) {
          SwitchInAbilityOutcome(
            targetAttackStageDelta = -1,
            logMessage = "$combatantName's Intimidate cut the opposing Pokémon's Attack!",
          )
        } else {
          SwitchInAbilityOutcome()
        }
      }
      else -> SwitchInAbilityOutcome()
    }
  }

  fun evaluateIncomingMove(
    defenderName: String,
    defenderAbility: String,
    moveType: String,
    defenderCurrentHp: Int,
    defenderMaxHp: Int,
  ): IncomingTypeAbilityOutcome {
    val type = moveType.trim().lowercase()
    return when (norm(defenderAbility)) {
      "levitate" ->
        if (type == "ground") {
          IncomingTypeAbilityOutcome(
            isImmune = true,
            damageMultiplier = 0.0f,
            logMessage = "$defenderName avoids Ground moves with Levitate!",
          )
        } else {
          IncomingTypeAbilityOutcome()
        }

      "water absorb" ->
        if (type == "water") {
          val maxHeal = (defenderMaxHp - defenderCurrentHp).coerceAtLeast(0)
          val heal = ((defenderMaxHp / 4).coerceAtLeast(1)).coerceAtMost(maxHeal)
          IncomingTypeAbilityOutcome(
            isImmune = true,
            healAmount = heal,
            damageMultiplier = 0.0f,
            logMessage =
              if (heal > 0) "$defenderName's Water Absorb restored $heal HP!"
              else "$defenderName absorbed the Water attack with Water Absorb!",
          )
        } else {
          IncomingTypeAbilityOutcome()
        }

      "volt absorb" ->
        if (type == "electric") {
          val maxHeal = (defenderMaxHp - defenderCurrentHp).coerceAtLeast(0)
          val heal = ((defenderMaxHp / 4).coerceAtLeast(1)).coerceAtMost(maxHeal)
          IncomingTypeAbilityOutcome(
            isImmune = true,
            healAmount = heal,
            damageMultiplier = 0.0f,
            logMessage =
              if (heal > 0) "$defenderName's Volt Absorb restored $heal HP!"
              else "$defenderName absorbed the Electric attack with Volt Absorb!",
          )
        } else {
          IncomingTypeAbilityOutcome()
        }

      "flash fire" ->
        if (type == "fire") {
          IncomingTypeAbilityOutcome(
            isImmune = true,
            damageMultiplier = 0.0f,
            activateFlashFire = true,
            logMessage = "$defenderName's Flash Fire absorbed the Fire attack and boosted its Fire power!",
          )
        } else {
          IncomingTypeAbilityOutcome()
        }

      "thick fat" ->
        if (type == "fire" || type == "ice") {
          IncomingTypeAbilityOutcome(damageMultiplier = 0.5f)
        } else {
          IncomingTypeAbilityOutcome()
        }

      else -> IncomingTypeAbilityOutcome()
    }
  }

  fun offensivePowerMultiplier(
    attackerAbility: String,
    moveType: String,
    currentHp: Int,
    maxHp: Int,
    flashFireBoosted: Boolean = false,
  ): Float {
    val type = moveType.trim().lowercase()
    val ability = norm(attackerAbility)
    if (ability == "flash fire" && flashFireBoosted && type == "fire") {
      return 1.5f
    }
    if (maxHp <= 0 || currentHp > maxHp / 3) return 1.0f
    return when (ability) {
      "overgrow" -> if (type == "grass") 1.5f else 1.0f
      "blaze" -> if (type == "fire") 1.5f else 1.0f
      "torrent" -> if (type == "water") 1.5f else 1.0f
      else -> 1.0f
    }
  }

  fun physicalAttackMultiplier(
    attackerAbility: String,
    status: StatusCondition,
  ): Float =
    if (norm(attackerAbility) == "guts" && status != StatusCondition.NONE) 1.5f else 1.0f

  fun ignoresBurnAttackDrop(attackerAbility: String): Boolean =
    norm(attackerAbility) == "guts"

  fun stabMultiplier(attackerAbility: String): Float =
    if (norm(attackerAbility) == "adaptability") 2.0f else 1.5f

  fun accuracyMultiplier(attackerAbility: String): Float =
    if (norm(attackerAbility) == "compound eyes") 1.3f else 1.0f

  fun blocksAccuracyReduction(attackerAbility: String): Boolean =
    norm(attackerAbility) == "keen eye"

  fun speedMultiplier(abilityName: String, weather: WeatherState): Float =
    when (norm(abilityName)) {
      "swift swim" ->
        if (weather == WeatherState.RAIN || weather == WeatherState.STORM) 2.0f else 1.0f
      "chlorophyll" ->
        if (weather == WeatherState.SUNLIGHT) 2.0f else 1.0f
      "slush rush" ->
        if (weather == WeatherState.SNOW) 2.0f else 1.0f
      else -> 1.0f
    }

  fun blocksSecondaryStatusEffects(defenderAbility: String): Boolean =
    norm(defenderAbility) == "shield dust"

  fun blocksStatusCondition(
    defenderAbility: String,
    status: StatusCondition,
  ): Boolean {
    return when (norm(defenderAbility)) {
      "immunity" -> status == StatusCondition.POISON
      "limber" -> status == StatusCondition.PARALYSIS
      "water veil" -> status == StatusCondition.BURN
      "insomnia", "vital spirit" -> status == StatusCondition.SLEEP
      else -> false
    }
  }

  fun blocksSelfDestruct(
    moveName: String,
    attackerAbility: String,
    defenderAbility: String,
  ): Boolean {
    val moveKey = moveName.trim().lowercase()
    if (moveKey != "self-destruct" && moveKey != "explosion") return false
    return norm(attackerAbility) == "damp" || norm(defenderAbility) == "damp"
  }

  fun guaranteesWildEscape(abilityName: String): Boolean =
    norm(abilityName) == "run away"

  fun applySturdyIfApplicable(
    defenderAbility: String,
    defenderCurrentHp: Int,
    defenderMaxHp: Int,
    incomingDamage: Int,
  ): Pair<Int, Boolean> {
    if (norm(defenderAbility) == "sturdy" &&
      defenderMaxHp > 1 &&
      defenderCurrentHp == defenderMaxHp &&
      incomingDamage >= defenderCurrentHp
    ) {
      return (defenderCurrentHp - 1).coerceAtLeast(1) to true
    }
    return incomingDamage to false
  }

  fun evaluateContactAfterHit(
    defenderName: String,
    defenderAbility: String,
    moveCategory: MoveCategory,
    attackerPrimaryType: String,
    attackerSecondaryType: String?,
    attackerCurrentStatus: StatusCondition,
    attackerAbility: String = "",
    attackerCurrentStage: Int = 0,
    random: BattleRandom = DefaultBattleRandom,
  ): ContactAbilityOutcome {
    val ability = norm(defenderAbility)
    if (ability == "cursed body") {
      if (random.nextInt(100) < 30) {
        return ContactAbilityOutcome(
          drainAttackerPpAmount = 2,
          logMessage = "$defenderName's Cursed Body drained 2 PP from the attacker's move!",
        )
      }
      return ContactAbilityOutcome()
    }

    if (moveCategory != MoveCategory.PHYSICAL) return ContactAbilityOutcome()

    return when (ability) {
      "static" -> {
        val res =
          StatusEffectEngine.tryInflictStatus(
            status = StatusCondition.PARALYSIS,
            targetPrimaryType = attackerPrimaryType,
            targetSecondaryType = attackerSecondaryType,
            currentStatus = attackerCurrentStatus,
            chancePercent = 30,
            defenderAbility = attackerAbility,
            fromSecondaryEffect = false,
            random = random,
          )
        if (res.applied) {
          ContactAbilityOutcome(
            inflictedStatusOnAttacker = StatusCondition.PARALYSIS,
            logMessage = "$defenderName's Static paralyzed the attacker!",
          )
        } else {
          ContactAbilityOutcome()
        }
      }
      "flame body" -> {
        val res =
          StatusEffectEngine.tryInflictStatus(
            status = StatusCondition.BURN,
            targetPrimaryType = attackerPrimaryType,
            targetSecondaryType = attackerSecondaryType,
            currentStatus = attackerCurrentStatus,
            chancePercent = 30,
            defenderAbility = attackerAbility,
            fromSecondaryEffect = false,
            random = random,
          )
        if (res.applied) {
          ContactAbilityOutcome(
            inflictedStatusOnAttacker = StatusCondition.BURN,
            logMessage = "$defenderName's Flame Body burned the attacker!",
          )
        } else {
          ContactAbilityOutcome()
        }
      }
      "poison point" -> {
        val res =
          StatusEffectEngine.tryInflictStatus(
            status = StatusCondition.POISON,
            targetPrimaryType = attackerPrimaryType,
            targetSecondaryType = attackerSecondaryType,
            currentStatus = attackerCurrentStatus,
            chancePercent = 30,
            defenderAbility = attackerAbility,
            fromSecondaryEffect = false,
            random = random,
          )
        if (res.applied) {
          ContactAbilityOutcome(
            inflictedStatusOnAttacker = StatusCondition.POISON,
            logMessage = "$defenderName's Poison Point poisoned the attacker!",
          )
        } else {
          ContactAbilityOutcome()
        }
      }
      "cute charm" -> {
        if (attackerCurrentStage > -6 && random.nextInt(100) < 30) {
          ContactAbilityOutcome(
            inflictedAttackStageDelta = -1,
            logMessage = "$defenderName's Cute Charm softened the attacker's Attack!",
          )
        } else {
          ContactAbilityOutcome()
        }
      }
      else -> ContactAbilityOutcome()
    }
  }

  fun evaluateSynchronize(
    defenderName: String,
    defenderAbility: String,
    inflictedStatus: StatusCondition,
    attackerPrimaryType: String,
    attackerSecondaryType: String?,
    attackerCurrentStatus: StatusCondition,
  ): StatusCondition? {
    if (norm(defenderAbility) != "synchronize") return null
    if (inflictedStatus != StatusCondition.BURN &&
      inflictedStatus != StatusCondition.POISON &&
      inflictedStatus != StatusCondition.PARALYSIS
    ) {
      return null
    }
    val canPass =
      StatusEffectEngine.canInflictStatus(
        status = inflictedStatus,
        targetPrimaryType = attackerPrimaryType,
        targetSecondaryType = attackerSecondaryType,
        currentStatus = attackerCurrentStatus,
      )
    return if (canPass) inflictedStatus else null
  }

  fun tryShedSkinCure(
    abilityName: String,
    currentStatus: StatusCondition,
    random: BattleRandom = DefaultBattleRandom,
  ): Boolean {
    if (currentStatus == StatusCondition.NONE) return false
    if (norm(abilityName) != "shed skin") return false
    return random.nextInt(100) < 30
  }
}
