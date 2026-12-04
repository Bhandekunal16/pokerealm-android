package com.example.domain.battle

data class StatusApplicationResult(
  val applied: Boolean,
  val status: StatusCondition,
  val initialSleepTurns: Int = 0,
)

data class StatusTurnCheckResult(
  val canAct: Boolean,
  val updatedStatus: StatusCondition,
  val updatedSleepTurns: Int,
  val logMessage: String? = null,
)

data class EndOfTurnStatusResult(
  val newHp: Int,
  val residualDamage: Int,
  val updatedStatus: StatusCondition,
  val logMessages: List<String>,
)

object StatusEffectEngine {

  fun canInflictStatus(
    status: StatusCondition,
    targetPrimaryType: String,
    targetSecondaryType: String? = null,
    currentStatus: StatusCondition = StatusCondition.NONE,
    defenderAbility: String = "",
    fromSecondaryEffect: Boolean = false,
  ): Boolean {
    if (status == StatusCondition.NONE) return false
    if (currentStatus != StatusCondition.NONE) return false
    if (AbilityEffectEngine.blocksStatusCondition(defenderAbility, status)) {
      return false
    }
    if (fromSecondaryEffect && AbilityEffectEngine.blocksSecondaryStatusEffects(defenderAbility)) {
      return false
    }
    val types =
      listOfNotNull(targetPrimaryType, targetSecondaryType)
        .map { it.trim().lowercase() }
        .toSet()
    return when (status) {
      StatusCondition.POISON -> "poison" !in types && "steel" !in types
      StatusCondition.BURN -> "fire" !in types
      StatusCondition.PARALYSIS -> "electric" !in types
      StatusCondition.FREEZE -> "ice" !in types
      StatusCondition.SLEEP -> true
      StatusCondition.NONE -> false
    }
  }

  fun tryInflictStatus(
    status: StatusCondition,
    targetPrimaryType: String,
    targetSecondaryType: String? = null,
    currentStatus: StatusCondition = StatusCondition.NONE,
    chancePercent: Int = 100,
    defenderAbility: String = "",
    fromSecondaryEffect: Boolean = false,
    random: BattleRandom = DefaultBattleRandom,
  ): StatusApplicationResult {
    if (chancePercent <= 0) {
      return StatusApplicationResult(applied = false, status = currentStatus)
    }
    if (!canInflictStatus(status, targetPrimaryType, targetSecondaryType, currentStatus, defenderAbility, fromSecondaryEffect)) {
      return StatusApplicationResult(applied = false, status = currentStatus)
    }
    val clampedChance = chancePercent.coerceIn(0, 100)
    if (clampedChance < 100 && random.nextInt(100) >= clampedChance) {
      return StatusApplicationResult(applied = false, status = currentStatus)
    }
    val sleepTurns = if (status == StatusCondition.SLEEP) random.nextInt(1, 4) else 0
    return StatusApplicationResult(applied = true, status = status, initialSleepTurns = sleepTurns)
  }

  fun evaluateTurnAction(
    combatantName: String,
    status: StatusCondition,
    sleepTurnsRemaining: Int,
    moveType: String? = null,
    random: BattleRandom = DefaultBattleRandom,
  ): StatusTurnCheckResult {
    return when (status) {
      StatusCondition.NONE,
      StatusCondition.POISON,
      StatusCondition.BURN ->
        StatusTurnCheckResult(
          canAct = true,
          updatedStatus = status,
          updatedSleepTurns = 0,
        )

      StatusCondition.PARALYSIS -> {
        val fullyParalyzed = random.nextInt(100) < 25
        StatusTurnCheckResult(
          canAct = !fullyParalyzed,
          updatedStatus = StatusCondition.PARALYSIS,
          updatedSleepTurns = 0,
          logMessage = if (fullyParalyzed) "$combatantName is paralyzed! It can't move!" else null,
        )
      }

      StatusCondition.SLEEP -> {
        if (sleepTurnsRemaining <= 0) {
          StatusTurnCheckResult(
            canAct = true,
            updatedStatus = StatusCondition.NONE,
            updatedSleepTurns = 0,
            logMessage = "$combatantName woke up!",
          )
        } else {
          StatusTurnCheckResult(
            canAct = false,
            updatedStatus = StatusCondition.SLEEP,
            updatedSleepTurns = (sleepTurnsRemaining - 1).coerceAtLeast(0),
            logMessage = "$combatantName is fast asleep!",
          )
        }
      }

      StatusCondition.FREEZE -> {
        val thawed = moveType.equals("fire", ignoreCase = true) || random.nextInt(100) < 20
        if (thawed) {
          StatusTurnCheckResult(
            canAct = true,
            updatedStatus = StatusCondition.NONE,
            updatedSleepTurns = 0,
            logMessage = "$combatantName thawed out!",
          )
        } else {
          StatusTurnCheckResult(
            canAct = false,
            updatedStatus = StatusCondition.FREEZE,
            updatedSleepTurns = 0,
            logMessage = "$combatantName is frozen solid!",
          )
        }
      }
    }
  }

  fun applyEndOfTurnResidual(
    combatantName: String,
    currentHp: Int,
    maxHp: Int,
    status: StatusCondition,
    abilityName: String = "",
    random: BattleRandom = DefaultBattleRandom,
  ): EndOfTurnStatusResult {
    if (currentHp <= 0 || status == StatusCondition.NONE) {
      return EndOfTurnStatusResult(currentHp.coerceAtLeast(0), 0, status, emptyList())
    }

    if (AbilityEffectEngine.tryShedSkinCure(abilityName, status, random)) {
      return EndOfTurnStatusResult(
        newHp = currentHp,
        residualDamage = 0,
        updatedStatus = StatusCondition.NONE,
        logMessages = listOf("$combatantName's Shed Skin cured its ${status.displayName.lowercase()}!"),
      )
    }

    return when (status) {
      StatusCondition.POISON -> {
        val dmg = (maxHp / 8).coerceAtLeast(1)
        val newHp = (currentHp - dmg).coerceAtLeast(0)
        EndOfTurnStatusResult(
          newHp = newHp,
          residualDamage = dmg,
          updatedStatus = status,
          logMessages = listOf("$combatantName was hurt by poison! (-$dmg HP)"),
        )
      }

      StatusCondition.BURN -> {
        val dmg = (maxHp / 16).coerceAtLeast(1)
        val newHp = (currentHp - dmg).coerceAtLeast(0)
        EndOfTurnStatusResult(
          newHp = newHp,
          residualDamage = dmg,
          updatedStatus = status,
          logMessages = listOf("$combatantName was hurt by its burn! (-$dmg HP)"),
        )
      }

      StatusCondition.PARALYSIS,
      StatusCondition.SLEEP,
      StatusCondition.FREEZE,
      StatusCondition.NONE ->
        EndOfTurnStatusResult(currentHp, 0, status, emptyList())
    }
  }

  fun cureStatus(): StatusCondition = StatusCondition.NONE
}
