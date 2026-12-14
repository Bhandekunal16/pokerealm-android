package com.example.domain.battle

import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleState
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokemonMove
import kotlin.math.abs

internal fun executePlayerActionStep(
  battle: BattleState,
  party: List<OwnedPokemon>,
  action: BattleAction,
  logs: MutableList<String>,
  struggleMove: PokemonMove,
  random: BattleRandom,
  rules: BattleRulesConfig,
  requireManualFaintSwitch: Boolean = false,
): StepExecutionOutcome {
  if (battle.outcome != BattleOutcome.ONGOING) {
    return StepExecutionOutcome(battle, party)
  }
  val activeMon = party.getOrNull(battle.activePartyIndex) ?: return StepExecutionOutcome(battle, party)
  if (activeMon.isFainted) return StepExecutionOutcome(battle, party)

  when (action) {
    is BattleAction.SwitchPokemon -> {
      val target = party.getOrNull(action.partyIndex) ?: return StepExecutionOutcome(battle, party)
      var nextState =
        battle.copy(
          activePartyIndex = action.partyIndex,
          playerStatus = target.statusCondition,
          playerSleepTurnsRemaining = 0,
          playerAttackStage = 0,
          playerFlashFireBoosted = false,
        )
      logs.add("Come back! Go, ${target.displayName}!")
      val switchIn =
        AbilityEffectEngine.onCombatantEnter(
          combatantName = target.displayName,
          abilityName = target.abilityName,
          targetCurrentAttackStage = nextState.enemyAttackStage,
          targetAbilityName = nextState.enemyAbilityName,
        )
      if (switchIn.targetAttackStageDelta != 0) {
        nextState =
          nextState.copy(
            enemyAttackStage = (nextState.enemyAttackStage + switchIn.targetAttackStageDelta).coerceIn(-6, 6),
            enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(nextState),
          )
      }
      switchIn.logMessage?.let { logs.add(it) }
      return StepExecutionOutcome(nextState, party)
    }

    BattleAction.UseItemOrNonAttack -> return StepExecutionOutcome(battle, party)

    is BattleAction.UseMove -> {
      val isStruggle = action.moveIndex == -1
      val move =
        if (isStruggle) struggleMove
        else activeMon.moves.getOrNull(action.moveIndex) ?: return StepExecutionOutcome(battle, party)
      val statusCheck =
        StatusEffectEngine.evaluateTurnAction(
          combatantName = activeMon.displayName,
          status = battle.playerStatus,
          sleepTurnsRemaining = battle.playerSleepTurnsRemaining,
          moveType = move.type,
          random = random,
        )
      statusCheck.logMessage?.let { logs.add(it) }

      var updatedMon = activeMon.copy(statusCondition = statusCheck.updatedStatus)
      var mutableParty = replacePartyMember(party, battle.activePartyIndex, updatedMon)
      var state =
        battle.copy(
          playerStatus = statusCheck.updatedStatus,
          playerSleepTurnsRemaining = statusCheck.updatedSleepTurns,
        )

      if (!statusCheck.canAct) {
        return StepExecutionOutcome(state, mutableParty)
      }

      // Consume PP even if the move misses (except Struggle)
      if (!isStruggle) {
        val movesAfterPp = AccuracyCalculator.consumePp(updatedMon.moves, action.moveIndex)
        updatedMon = updatedMon.copy(moves = movesAfterPp)
        mutableParty = replacePartyMember(mutableParty, state.activePartyIndex, updatedMon)
      }

      if (!AccuracyCalculator.doesMoveHit(move, updatedMon.abilityName, random)) {
        logs.add("${updatedMon.displayName} used ${move.name}, but it missed!")
        return StepExecutionOutcome(state, mutableParty, attackAttempted = true)
      }

      val attackerCombatant =
        updatedMon.toCombatant(
          activeStatus = state.playerStatus,
          sleepTurnsRemaining = state.playerSleepTurnsRemaining,
          attackStage = state.playerAttackStage,
          flashFireBoosted = state.playerFlashFireBoosted,
        )
      val defenderCombatant = state.enemyToCombatant()
      val dmgResult = DamageCalculator.calculate(attackerCombatant, defenderCombatant, move, random, rules)

      if (dmgResult.isImmune) {
        if (dmgResult.absorbedByAbilityHeal > 0) {
          val healedEnemyHp = (state.enemyCurrentHp + dmgResult.absorbedByAbilityHeal).coerceAtMost(state.enemyMaxHp)
          state = state.copy(enemyCurrentHp = healedEnemyHp)
        }
        if (dmgResult.activateFlashFire) {
          state = state.copy(enemyFlashFireBoosted = true)
        }
        logs.add(
          dmgResult.abilityNote
            ?: "${updatedMon.displayName} used ${move.name}! It had no effect!"
        )
        state = state.copy(enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(state))
        return StepExecutionOutcome(
          state,
          mutableParty,
          attackAttempted = true,
          effectivenessBanner = "NO EFFECT",
        )
      }

      val newEnemyHp = (state.enemyCurrentHp - dmgResult.damage).coerceAtLeast(0)
      state = state.copy(enemyCurrentHp = newEnemyHp)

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
          "${updatedMon.displayName} used ${move.name}!"
        } else {
          "${updatedMon.displayName} used ${move.name}! (-${dmgResult.damage} HP)$critNote$effNote"
        }
      logs.add(moveVerb)
      dmgResult.abilityNote?.let { logs.add(it) }

      // Fire-type damaging attack thaws a frozen defender
      if (newEnemyHp > 0 &&
        state.enemyStatus == StatusCondition.FREEZE &&
        move.type.equals("fire", ignoreCase = true) &&
        dmgResult.damage > 0
      ) {
        state = state.copy(enemyStatus = StatusCondition.NONE)
        logs.add("${state.enemySpecies.displayName} thawed out!")
      }

      // Secondary/Primary Status Infliction on surviving enemy
      if (newEnemyHp > 0 && move.inflictedStatus != null && move.statusChancePercent > 0) {
        val isSecondary = MoveCategory.fromString(move.category) != MoveCategory.STATUS
        val statusRes =
          StatusEffectEngine.tryInflictStatus(
            status = move.inflictedStatus,
            targetPrimaryType = PlayablePokemonMapper.primaryType(state.enemySpecies),
            targetSecondaryType = state.enemySpecies.secondaryType,
            currentStatus = state.enemyStatus,
            chancePercent = move.statusChancePercent,
            defenderAbility = state.enemyAbilityName,
            fromSecondaryEffect = isSecondary,
            random = random,
          )
        if (statusRes.applied) {
          state =
            state.copy(
              enemyStatus = statusRes.status,
              enemySleepTurnsRemaining = statusRes.initialSleepTurns,
            )
          logs.add("${state.enemySpecies.displayName} became ${statusRes.status.displayName.lowercase()}!")

          val synced =
            AbilityEffectEngine.evaluateSynchronize(
              defenderName = state.enemySpecies.displayName,
              defenderAbility = state.enemyAbilityName,
              inflictedStatus = statusRes.status,
              attackerPrimaryType = updatedMon.primaryType,
              attackerSecondaryType = updatedMon.secondaryType,
              attackerCurrentStatus = state.playerStatus,
            )
          if (synced != null) {
            state = state.copy(playerStatus = synced)
            updatedMon = updatedMon.copy(statusCondition = synced)
            mutableParty = replacePartyMember(mutableParty, state.activePartyIndex, updatedMon)
            logs.add("${state.enemySpecies.displayName}'s Synchronize passed ${synced.displayName.lowercase()} to ${updatedMon.displayName}!")
          }
        } else if (!isSecondary) {
          logs.add("But it failed!")
        }
      }

      // Contact / On-hit Abilities
      val moveCategory = MoveCategory.fromString(move.category)
      if (dmgResult.damage > 0) {
        val contact =
          AbilityEffectEngine.evaluateContactAfterHit(
            defenderName = state.enemySpecies.displayName,
            defenderAbility = state.enemyAbilityName,
            moveCategory = moveCategory,
            attackerPrimaryType = updatedMon.primaryType,
            attackerSecondaryType = updatedMon.secondaryType,
            attackerCurrentStatus = state.playerStatus,
            attackerAbility = updatedMon.abilityName,
            attackerCurrentStage = state.playerAttackStage,
            random = random,
          )
        if (contact.inflictedStatusOnAttacker != null) {
          val newStatus = contact.inflictedStatusOnAttacker
          state = state.copy(playerStatus = newStatus)
          updatedMon = updatedMon.copy(statusCondition = newStatus)
          mutableParty = replacePartyMember(mutableParty, state.activePartyIndex, updatedMon)
        }
        if (contact.inflictedAttackStageDelta != 0) {
          state =
            state.copy(
              playerAttackStage = (state.playerAttackStage + contact.inflictedAttackStageDelta).coerceIn(-6, 6)
            )
        }
        if (contact.drainAttackerPpAmount > 0) {
          updatedMon =
            updatedMon.copy(
              moves = AccuracyCalculator.consumeExtraPp(updatedMon.moves, action.moveIndex, contact.drainAttackerPpAmount)
            )
          mutableParty = replacePartyMember(mutableParty, state.activePartyIndex, updatedMon)
        }
        contact.logMessage?.let { logs.add(it) }
      }

      // Secondary healing, drain, stat stages, and recoil effects
      val resolvedFx = MoveSecondaryEffectsResolver.resolve(move)
      if (resolvedFx.healPercent > 0 && updatedMon.currentHp > 0) {
        val healAmt = ((updatedMon.maxHp * resolvedFx.healPercent) / 100).coerceAtLeast(1)
        val healedHp = (updatedMon.currentHp + healAmt).coerceAtMost(updatedMon.maxHp)
        if (healedHp > updatedMon.currentHp) {
          updatedMon = updatedMon.copy(currentHp = healedHp)
          mutableParty = replacePartyMember(mutableParty, state.activePartyIndex, updatedMon)
          logs.add("${updatedMon.displayName} restored ${healedHp - activeMon.currentHp.coerceAtMost(healedHp)} HP!")
        }
      }
      if (resolvedFx.drainPercent > 0 && dmgResult.damage > 0 && updatedMon.currentHp > 0) {
        val drained = ((dmgResult.damage * resolvedFx.drainPercent) / 100).coerceAtLeast(1)
        val healedHp = (updatedMon.currentHp + drained).coerceAtMost(updatedMon.maxHp)
        if (healedHp > updatedMon.currentHp) {
          updatedMon = updatedMon.copy(currentHp = healedHp)
          mutableParty = replacePartyMember(mutableParty, state.activePartyIndex, updatedMon)
          logs.add("${updatedMon.displayName} drained energy!")
        }
      }
      if (resolvedFx.selfAttackStageDelta != 0) {
        val prev = state.playerAttackStage
        val next = (prev + resolvedFx.selfAttackStageDelta).coerceIn(-6, 6)
        if (next != prev) {
          state = state.copy(playerAttackStage = next)
          val word = if (next > prev) "rose" else "fell"
          val sharp = if (abs(next - prev) >= 2) " sharply" else ""
          logs.add("${updatedMon.displayName}'s Attack $word$sharp!")
        }
      }
      if (newEnemyHp > 0 && resolvedFx.targetAttackStageDelta != 0) {
        val prev = state.enemyAttackStage
        val next = (prev + resolvedFx.targetAttackStageDelta).coerceIn(-6, 6)
        if (next != prev) {
          state = state.copy(enemyAttackStage = next)
          val word = if (next > prev) "rose" else "fell"
          val sharp = if (abs(next - prev) >= 2) " harshly" else ""
          logs.add("Foe ${state.enemySpecies.displayName}'s Attack $word$sharp!")
        }
      }
      val recoilPct =
        when {
          move.name.equals("Struggle", ignoreCase = true) -> -1
          resolvedFx.recoilPercent > 0 -> resolvedFx.recoilPercent
          else -> 0
        }
      if (recoilPct != 0 && dmgResult.damage > 0) {
        val recoil =
          if (recoilPct == -1) (updatedMon.maxHp / 4).coerceAtLeast(1)
          else ((dmgResult.damage * recoilPct) / 100).coerceAtLeast(1)
        val recoilHp = (updatedMon.currentHp - recoil).coerceAtLeast(0)
        updatedMon = updatedMon.copy(currentHp = recoilHp)
        mutableParty = replacePartyMember(mutableParty, state.activePartyIndex, updatedMon)
        logs.add("${updatedMon.displayName} was hurt by recoil!")
      }

      val syncedRoster = TrainerBattleManager.syncActiveEnemyToRoster(state)
      state = state.copy(enemyRoster = syncedRoster)

      if (newEnemyHp <= 0) {
        val koResult = handleEnemyFainted(state, mutableParty, logs)
        return StepExecutionOutcome(
          battle = koResult.first,
          party = koResult.second,
          attackAttempted = true,
          attackLanded = dmgResult.damage > 0,
          damageDealt = dmgResult.damage,
          wasCritical = dmgResult.isCriticalHit,
          effectivenessBanner = effBanner,
          superEffective = dmgResult.effectivenessMultiplier >= 2.0f,
          enemyFainted = true,
          cancelOpponentTurn = true,
        )
      }

      if (updatedMon.currentHp <= 0 && state.outcome == BattleOutcome.ONGOING) {
        val playerKo = handlePlayerFainted(state, mutableParty, logs, requireManualFaintSwitch)
        return StepExecutionOutcome(
          battle = playerKo.first,
          party = playerKo.second,
          attackAttempted = true,
          attackLanded = dmgResult.damage > 0,
          damageDealt = dmgResult.damage,
          wasCritical = dmgResult.isCriticalHit,
          effectivenessBanner = effBanner,
          superEffective = dmgResult.effectivenessMultiplier >= 2.0f,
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
        superEffective = dmgResult.effectivenessMultiplier >= 2.0f,
      )
    }
  }
}
