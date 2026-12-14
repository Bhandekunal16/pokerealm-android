package com.example.domain.battle

import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleState
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokemonMove

internal fun executeEnemyActionStep(
  battle: BattleState,
  party: List<OwnedPokemon>,
  enemyMoveIndex: Int?,
  logs: MutableList<String>,
  struggleMove: PokemonMove,
  random: BattleRandom,
  rules: BattleRulesConfig,
  requireManualFaintSwitch: Boolean = false,
): StepExecutionOutcome {
  if (battle.outcome != BattleOutcome.ONGOING || battle.enemyCurrentHp <= 0) {
    return StepExecutionOutcome(battle, party)
  }
  val activeMon = party.getOrNull(battle.activePartyIndex)
    ?: return StepExecutionOutcome(battle, party)
  if (activeMon.isFainted) return StepExecutionOutcome(battle, party)

  val move = enemyMoveIndex?.let { battle.enemyMoves.getOrNull(it) } ?: struggleMove
  val statusCheck =
    StatusEffectEngine.evaluateTurnAction(
      combatantName = "Foe ${battle.enemySpecies.displayName}",
      status = battle.enemyStatus,
      sleepTurnsRemaining = battle.enemySleepTurnsRemaining,
      moveType = move.type,
      random = random,
    )
  statusCheck.logMessage?.let { logs.add(it) }

  var state =
    battle.copy(
      enemyStatus = statusCheck.updatedStatus,
      enemySleepTurnsRemaining = statusCheck.updatedSleepTurns,
    )
  state = state.copy(enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(state))

  if (!statusCheck.canAct) {
    return StepExecutionOutcome(state, party)
  }

  // Consume Enemy PP on its roster move (not on Struggle)
  if (enemyMoveIndex != null) {
    val updatedEnemyMoves = AccuracyCalculator.consumePp(state.enemyMoves, enemyMoveIndex)
    state = state.copy(enemyMoves = updatedEnemyMoves)
    state = state.copy(enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(state))
  }

  if (!AccuracyCalculator.doesMoveHit(move, state.enemyAbilityName, random)) {
    logs.add("Foe ${state.enemySpecies.displayName} used ${move.name}, but it missed!")
    return StepExecutionOutcome(state, party)
  }

  val attackerCombatant = state.enemyToCombatant()
  val defenderCombatant =
    activeMon.toCombatant(
      activeStatus = state.playerStatus,
      sleepTurnsRemaining = state.playerSleepTurnsRemaining,
      attackStage = state.playerAttackStage,
      flashFireBoosted = state.playerFlashFireBoosted,
    )
  val dmgResult = DamageCalculator.calculate(attackerCombatant, defenderCombatant, move, random, rules)

  var updatedMon = activeMon
  var mutableParty = party

  if (dmgResult.isImmune) {
    if (dmgResult.absorbedByAbilityHeal > 0) {
      val healedHp = (updatedMon.currentHp + dmgResult.absorbedByAbilityHeal).coerceAtMost(updatedMon.maxHp)
      updatedMon = updatedMon.copy(currentHp = healedHp)
      mutableParty = replacePartyMember(mutableParty, state.activePartyIndex, updatedMon)
    }
    if (dmgResult.activateFlashFire) {
      state = state.copy(playerFlashFireBoosted = true)
    }
    logs.add(
      dmgResult.abilityNote
        ?: "Foe ${state.enemySpecies.displayName} used ${move.name}! It had no effect!"
    )
    return StepExecutionOutcome(state, mutableParty, attackAttempted = true, effectivenessBanner = "NO EFFECT")
  }

  val newPlayerHp = (updatedMon.currentHp - dmgResult.damage).coerceAtLeast(0)
  updatedMon = updatedMon.copy(currentHp = newPlayerHp)
  mutableParty = replacePartyMember(mutableParty, state.activePartyIndex, updatedMon)

  val critNote = if (dmgResult.isCriticalHit) " Critical hit!" else ""
  val effNote =
    when {
      dmgResult.effectivenessMultiplier >= 2.0f -> " It's super effective!"
      dmgResult.effectivenessMultiplier in 0.01f..0.5f -> " It's not very effective..."
      else -> ""
    }
  val effBanner =
    when {
      dmgResult.effectivenessMultiplier >= 2.0f -> "SUPER EFFECTIVE!"
      dmgResult.effectivenessMultiplier in 0.01f..0.5f -> "NOT VERY EFFECTIVE"
      else -> null
    }
  val moveVerb =
    if (MoveCategory.fromString(move.category) == MoveCategory.STATUS) {
      "Foe ${state.enemySpecies.displayName} used ${move.name}!"
    } else {
      "Foe ${state.enemySpecies.displayName} used ${move.name}! (-${dmgResult.damage} HP)$critNote$effNote"
    }
  logs.add(moveVerb)
  dmgResult.abilityNote?.let { logs.add(it) }

  if (newPlayerHp > 0 &&
    state.playerStatus == StatusCondition.FREEZE &&
    move.type.equals("fire", ignoreCase = true) &&
    dmgResult.damage > 0
  ) {
    state = state.copy(playerStatus = StatusCondition.NONE)
    updatedMon = updatedMon.copy(statusCondition = StatusCondition.NONE)
    mutableParty = replacePartyMember(mutableParty, state.activePartyIndex, updatedMon)
    logs.add("${updatedMon.displayName} thawed out!")
  }

  if (newPlayerHp > 0 && move.inflictedStatus != null && move.statusChancePercent > 0) {
    val isSecondary = MoveCategory.fromString(move.category) != MoveCategory.STATUS
    val statusRes =
      StatusEffectEngine.tryInflictStatus(
        status = move.inflictedStatus,
        targetPrimaryType = updatedMon.primaryType,
        targetSecondaryType = updatedMon.secondaryType,
        currentStatus = state.playerStatus,
        chancePercent = move.statusChancePercent,
        defenderAbility = updatedMon.abilityName,
        fromSecondaryEffect = isSecondary,
        random = random,
      )
    if (statusRes.applied) {
      state =
        state.copy(
          playerStatus = statusRes.status,
          playerSleepTurnsRemaining = statusRes.initialSleepTurns,
        )
      updatedMon = updatedMon.copy(statusCondition = statusRes.status)
      mutableParty = replacePartyMember(mutableParty, state.activePartyIndex, updatedMon)
      logs.add("${updatedMon.displayName} became ${statusRes.status.displayName.lowercase()}!")

      val synced =
        AbilityEffectEngine.evaluateSynchronize(
          defenderName = updatedMon.displayName,
          defenderAbility = updatedMon.abilityName,
          inflictedStatus = statusRes.status,
          attackerPrimaryType = PlayablePokemonMapper.primaryType(state.enemySpecies),
          attackerSecondaryType = state.enemySpecies.secondaryType,
          attackerCurrentStatus = state.enemyStatus,
        )
      if (synced != null) {
        state =
          state.copy(
            enemyStatus = synced,
            enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(state.copy(enemyStatus = synced)),
          )
        logs.add("${updatedMon.displayName}'s Synchronize passed ${synced.displayName.lowercase()} to Foe ${state.enemySpecies.displayName}!")
      }
    } else if (!isSecondary) {
      logs.add("But it failed!")
    }
  }

  // Contact / On-hit Abilities when enemy lands a hit
  val moveCategory = MoveCategory.fromString(move.category)
  if (dmgResult.damage > 0) {
    val contact =
      AbilityEffectEngine.evaluateContactAfterHit(
        defenderName = updatedMon.displayName,
        defenderAbility = updatedMon.abilityName,
        moveCategory = moveCategory,
        attackerPrimaryType = PlayablePokemonMapper.primaryType(state.enemySpecies),
        attackerSecondaryType = state.enemySpecies.secondaryType,
        attackerCurrentStatus = state.enemyStatus,
        attackerAbility = state.enemyAbilityName,
        attackerCurrentStage = state.enemyAttackStage,
        random = random,
      )
    if (contact.inflictedStatusOnAttacker != null) {
      val nextEnemyStatus = contact.inflictedStatusOnAttacker
      state =
        state.copy(
          enemyStatus = nextEnemyStatus,
          enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(state.copy(enemyStatus = nextEnemyStatus)),
        )
    }
    if (contact.inflictedAttackStageDelta != 0) {
      val nextStage = (state.enemyAttackStage + contact.inflictedAttackStageDelta).coerceIn(-6, 6)
      state =
        state.copy(
          enemyAttackStage = nextStage,
          enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(state.copy(enemyAttackStage = nextStage)),
        )
    }
    if (contact.drainAttackerPpAmount > 0 && enemyMoveIndex != null) {
      val drainedMoves =
        AccuracyCalculator.consumeExtraPp(state.enemyMoves, enemyMoveIndex, contact.drainAttackerPpAmount)
      state =
        state.copy(
          enemyMoves = drainedMoves,
          enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(state.copy(enemyMoves = drainedMoves)),
        )
    }
    contact.logMessage?.let { logs.add(it) }
  }

  // Enemy secondary healing, drain, stat stages, and recoil effects
  val resolvedEnemyFx = MoveSecondaryEffectsResolver.resolve(move)
  if (resolvedEnemyFx.healPercent > 0 && state.enemyCurrentHp > 0) {
    val healAmt = ((state.enemyMaxHp * resolvedEnemyFx.healPercent) / 100).coerceAtLeast(1)
    val healedHp = (state.enemyCurrentHp + healAmt).coerceAtMost(state.enemyMaxHp)
    if (healedHp > state.enemyCurrentHp) {
      state =
        state.copy(
          enemyCurrentHp = healedHp,
          enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(state.copy(enemyCurrentHp = healedHp)),
        )
      logs.add("Foe ${state.enemySpecies.displayName} restored HP!")
    }
  }
  if (resolvedEnemyFx.drainPercent > 0 && dmgResult.damage > 0 && state.enemyCurrentHp > 0) {
    val drained = ((dmgResult.damage * resolvedEnemyFx.drainPercent) / 100).coerceAtLeast(1)
    val healedHp = (state.enemyCurrentHp + drained).coerceAtMost(state.enemyMaxHp)
    if (healedHp > state.enemyCurrentHp) {
      state =
        state.copy(
          enemyCurrentHp = healedHp,
          enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(state.copy(enemyCurrentHp = healedHp)),
        )
      logs.add("Foe ${state.enemySpecies.displayName} drained energy!")
    }
  }
  if (resolvedEnemyFx.selfAttackStageDelta != 0) {
    val prev = state.enemyAttackStage
    val next = (prev + resolvedEnemyFx.selfAttackStageDelta).coerceIn(-6, 6)
    if (next != prev) {
      state =
        state.copy(
          enemyAttackStage = next,
          enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(state.copy(enemyAttackStage = next)),
        )
      val word = if (next > prev) "rose" else "fell"
      logs.add("Foe ${state.enemySpecies.displayName}'s Attack $word!")
    }
  }
  if (newPlayerHp > 0 && resolvedEnemyFx.targetAttackStageDelta != 0) {
    val prev = state.playerAttackStage
    val next = (prev + resolvedEnemyFx.targetAttackStageDelta).coerceIn(-6, 6)
    if (next != prev) {
      state = state.copy(playerAttackStage = next)
      val word = if (next > prev) "rose" else "fell"
      logs.add("${updatedMon.displayName}'s Attack $word!")
    }
  }

  // Struggle or move recoil on enemy
  val enemyRecoilPct =
    when {
      enemyMoveIndex == null -> -1
      resolvedEnemyFx.recoilPercent > 0 -> resolvedEnemyFx.recoilPercent
      else -> 0
    }
  if (enemyRecoilPct != 0 && dmgResult.damage > 0 && state.enemyCurrentHp > 0) {
    val recoil =
      if (enemyRecoilPct == -1) (state.enemyMaxHp / 4).coerceAtLeast(1)
      else ((dmgResult.damage * enemyRecoilPct) / 100).coerceAtLeast(1)
    val recoilHp = (state.enemyCurrentHp - recoil).coerceAtLeast(0)
    state =
      state.copy(
        enemyCurrentHp = recoilHp,
        enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(state.copy(enemyCurrentHp = recoilHp)),
      )
    logs.add("Foe ${state.enemySpecies.displayName} was hurt by recoil!")
    if (recoilHp <= 0) {
      val koEnemy = handleEnemyFainted(state, mutableParty, logs)
      state = koEnemy.first
      mutableParty = koEnemy.second
    }
  }

  if (newPlayerHp <= 0 && state.outcome == BattleOutcome.ONGOING) {
    val playerKo = handlePlayerFainted(state, mutableParty, logs, requireManualFaintSwitch)
    return StepExecutionOutcome(
      battle = playerKo.first,
      party = playerKo.second,
      attackAttempted = true,
      attackLanded = dmgResult.damage > 0,
      damageDealt = dmgResult.damage,
      wasCritical = dmgResult.isCriticalHit,
      effectivenessBanner = effBanner,
      cancelOpponentTurn = true,
    )
  }

  return StepExecutionOutcome(
    battle = state,
    party = mutableParty,
    attackAttempted = true,
    attackLanded = dmgResult.damage > 0,
    damageDealt = dmgResult.damage,
    wasCritical = dmgResult.isCriticalHit,
    effectivenessBanner = effBanner,
  )
}
