package com.example.domain.battle

import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleState
import com.example.domain.model.BattleSubMenu
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.WeatherState

data class BattleTurnResult(
  val updatedBattle: BattleState,
  val updatedParty: List<OwnedPokemon>,
  val turnAccepted: Boolean = true,
  val playerAttacked: Boolean = false,
  val enemyAttacked: Boolean = false,
  val superEffectiveHit: Boolean = false,
  val faintedEnemyCount: Int = 0,
  val stepLogs: List<String> = emptyList(),
)

data class EscapeAttemptResult(
  val updatedBattle: BattleState,
  val updatedParty: List<OwnedPokemon>,
  val escaped: Boolean,
)

data class CaptureAttemptResult(
  val updatedBattle: BattleState,
  val updatedParty: List<OwnedPokemon>,
  val caught: Boolean,
)

class BattleEngine(
  private val random: BattleRandom = DefaultBattleRandom,
) {

  private val struggleMove =
    PokemonMove(
      name = "Struggle",
      type = "normal",
      power = 50,
      accuracy = 100,
      maxPp = 1,
      currentPp = 1,
      category = "Physical",
      description = "Desperate attack used when all moves are out of PP.",
      neverMisses = true,
    )

  fun startBattle(
    species: PokemonSpecies,
    level: Int,
    zoneName: String,
    isTrainerBattle: Boolean,
    trainerName: String?,
    party: List<OwnedPokemon>,
    activePartyIndex: Int,
    weather: WeatherState = WeatherState.CLEAR,
    trainerRoster: List<TrainerBattleMember> = emptyList(),
    classicBossZoneId: String? = null,
    customIntroLog: String? = null,
  ): BattleState {
    val activePlayer = party.getOrNull(activePartyIndex)
    var battle =
      PlayablePokemonMapper.toBattleState(
        species = species,
        level = level,
        zoneName = zoneName,
        isTrainerBattle = isTrainerBattle,
        trainerName = trainerName,
        activePartyIndex = activePartyIndex,
        weather = weather,
        trainerRoster = trainerRoster,
      ).copy(
        classicBossZoneId = classicBossZoneId,
        playerStatus = activePlayer?.statusCondition ?: StatusCondition.NONE,
      )

    val introLogs = mutableListOf(customIntroLog ?: battle.battleLog)

    if (activePlayer != null) {
      val playerEnter =
        AbilityEffectEngine.onCombatantEnter(
          combatantName = activePlayer.displayName,
          abilityName = activePlayer.abilityName,
          targetCurrentAttackStage = battle.enemyAttackStage,
          targetAbilityName = battle.enemyAbilityName,
        )
      if (playerEnter.targetAttackStageDelta != 0) {
        battle =
          battle.copy(
            enemyAttackStage = (battle.enemyAttackStage + playerEnter.targetAttackStageDelta).coerceIn(-6, 6),
            enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(battle),
          )
      }
      playerEnter.logMessage?.let { introLogs.add(it) }
    }

    val enemyEnter =
      AbilityEffectEngine.onCombatantEnter(
        combatantName = battle.enemySpecies.displayName,
        abilityName = battle.enemyAbilityName,
        targetCurrentAttackStage = battle.playerAttackStage,
        targetAbilityName = activePlayer?.abilityName.orEmpty(),
      )
    if (enemyEnter.targetAttackStageDelta != 0) {
      battle =
        battle.copy(
          playerAttackStage = (battle.playerAttackStage + enemyEnter.targetAttackStageDelta).coerceIn(-6, 6)
        )
    }
    enemyEnter.logMessage?.let { introLogs.add(it) }

    return battle.copy(battleLog = introLogs.joinToString(" "))
  }

  fun selectEnemyMoveIndex(enemyMoves: List<PokemonMove>): Int? {
    val usable = enemyMoves.mapIndexedNotNull { idx, move -> if (move.currentPp > 0) idx else null }
    if (usable.isEmpty()) return null
    return usable[random.nextInt(usable.size)]
  }

  fun executeTurn(
    battle: BattleState,
    party: List<OwnedPokemon>,
    playerAction: BattleAction,
  ): BattleTurnResult {
    if (battle.outcome != BattleOutcome.ONGOING) {
      return BattleTurnResult(battle, party, turnAccepted = false)
    }
    val initialActivePlayer = party.getOrNull(battle.activePartyIndex)
      ?: return BattleTurnResult(battle, party, turnAccepted = false)

    if (initialActivePlayer.isFainted) {
      val nextIdx = party.indexOfFirst { !it.isFainted }
      return if (nextIdx >= 0) {
        val nextMon = party[nextIdx]
        val recovered =
          battle.copy(
            activePartyIndex = nextIdx,
            playerStatus = nextMon.statusCondition,
            playerSleepTurnsRemaining = 0,
            playerAttackStage = 0,
            subMenu = BattleSubMenu.MAIN,
            isPlayerTurn = true,
            isAnimating = false,
            battleLog = "Go, ${nextMon.displayName}!",
          )
        BattleTurnResult(recovered, party, turnAccepted = false)
      } else {
        BattleTurnResult(
          battle.copy(outcome = BattleOutcome.DEFEAT, isAnimating = false),
          party,
          turnAccepted = false,
        )
      }
    }

    // Validate player action
    when (playerAction) {
      is BattleAction.UseMove -> {
        when (val validation = AccuracyCalculator.validateMoveSelection(initialActivePlayer.moves, playerAction.moveIndex)) {
          is MoveValidationResult.Invalid -> {
            return BattleTurnResult(
              updatedBattle = battle.copy(battleLog = validation.reason),
              updatedParty = party,
              turnAccepted = false,
            )
          }
          is MoveValidationResult.Valid -> Unit
        }
      }
      is BattleAction.SwitchPokemon -> {
        val target = party.getOrNull(playerAction.partyIndex)
        if (target == null || target.isFainted || playerAction.partyIndex == battle.activePartyIndex) {
          val msg =
            when {
              target == null -> "Invalid Pokémon switch target."
              target.isFainted -> "${target.displayName} has fainted and cannot battle!"
              else -> "${target.displayName} is already in battle!"
            }
          return BattleTurnResult(
            updatedBattle = battle.copy(battleLog = msg),
            updatedParty = party,
            turnAccepted = false,
          )
        }
      }
      BattleAction.UseItemOrNonAttack -> Unit
    }

    val enemyMoveIdx = selectEnemyMoveIndex(battle.enemyMoves)
    val enemyAction =
      if (enemyMoveIdx != null) BattleAction.UseMove(enemyMoveIdx) else BattleAction.UseItemOrNonAttack

    val order =
      TurnOrderResolver.resolve(
        playerAction = playerAction,
        playerMoves = initialActivePlayer.moves,
        playerSpeed = initialActivePlayer.speed,
        playerStatus = battle.playerStatus,
        playerAbility = initialActivePlayer.abilityName,
        enemyAction = enemyAction,
        enemyMoves = battle.enemyMoves,
        enemySpeed = battle.enemySpeed,
        enemyStatus = battle.enemyStatus,
        enemyAbility = battle.enemyAbilityName,
        weather = battle.weather,
        random = random,
      )

    var state = battle.copy(subMenu = BattleSubMenu.MAIN)
    var mutableParty = party
    val logs = mutableListOf<String>()
    var playerAttacked = false
    var enemyAttacked = false
    var superEffective = false
    var faintedEnemyCount = 0
    var secondActorCancelled = false

    val firstIsPlayer = (order == TurnOrder.PLAYER_FIRST)

    // Phase A: First Actor
    if (firstIsPlayer) {
      val outcome =
        executePlayerActionStep(
          battle = state,
          party = mutableParty,
          action = playerAction,
          logs = logs,
        )
      state = outcome.battle
      mutableParty = outcome.party
      playerAttacked = playerAttacked || outcome.attackLanded
      superEffective = superEffective || outcome.superEffective
      if (outcome.enemyFainted) faintedEnemyCount++
      if (outcome.cancelOpponentTurn) secondActorCancelled = true
    } else {
      val outcome =
        executeEnemyActionStep(
          battle = state,
          party = mutableParty,
          enemyMoveIndex = enemyMoveIdx,
          logs = logs,
        )
      state = outcome.battle
      mutableParty = outcome.party
      enemyAttacked = enemyAttacked || outcome.attackLanded
      if (outcome.cancelOpponentTurn) secondActorCancelled = true
    }

    // Phase B: Second Actor (only if battle is still ongoing and second actor wasn't KO'd)
    if (state.outcome == BattleOutcome.ONGOING && !secondActorCancelled) {
      if (firstIsPlayer) {
        val outcome =
          executeEnemyActionStep(
            battle = state,
            party = mutableParty,
            enemyMoveIndex = enemyMoveIdx,
            logs = logs,
          )
        state = outcome.battle
        mutableParty = outcome.party
        enemyAttacked = enemyAttacked || outcome.attackLanded
      } else {
        val outcome =
          executePlayerActionStep(
            battle = state,
            party = mutableParty,
            action = playerAction,
            logs = logs,
          )
        state = outcome.battle
        mutableParty = outcome.party
        playerAttacked = playerAttacked || outcome.attackLanded
        superEffective = superEffective || outcome.superEffective
        if (outcome.enemyFainted) faintedEnemyCount++
      }
    }

    // Phase C: End-of-turn residual status effects
    if (state.outcome == BattleOutcome.ONGOING) {
      val endTurn = applyEndOfTurnEffects(state, mutableParty, logs)
      state = endTurn.first
      mutableParty = endTurn.second
      if (state.outcome == BattleOutcome.VICTORY) faintedEnemyCount++
    }

    val finalBattle =
      state.copy(
        isPlayerTurn = state.outcome == BattleOutcome.ONGOING,
        isAnimating = false,
        enemyHitTrigger = state.enemyHitTrigger + if (playerAttacked) 1 else 0,
        playerHitTrigger = state.playerHitTrigger + if (enemyAttacked) 1 else 0,
        battleLog = logs.joinToString(" ").ifBlank { state.battleLog },
      )

    return BattleTurnResult(
      updatedBattle = finalBattle,
      updatedParty = mutableParty,
      turnAccepted = true,
      playerAttacked = playerAttacked,
      enemyAttacked = enemyAttacked,
      superEffectiveHit = superEffective,
      faintedEnemyCount = faintedEnemyCount,
      stepLogs = logs,
    )
  }

  fun executePotionTurn(
    battle: BattleState,
    party: List<OwnedPokemon>,
    potionName: String,
    healPower: Int,
  ): BattleTurnResult {
    if (battle.outcome != BattleOutcome.ONGOING) {
      return BattleTurnResult(battle, party, turnAccepted = false)
    }
    val activeMon = party.getOrNull(battle.activePartyIndex)
      ?: return BattleTurnResult(battle, party, turnAccepted = false)
    if (activeMon.currentHp >= activeMon.maxHp) {
      return BattleTurnResult(
        battle.copy(battleLog = "${activeMon.displayName} is already at full HP!"),
        party,
        turnAccepted = false,
      )
    }

    val healedHp = (activeMon.currentHp + healPower).coerceAtMost(activeMon.maxHp)
    var mutableParty =
      party.mapIndexed { idx, mon ->
        if (idx == battle.activePartyIndex) mon.copy(currentHp = healedHp) else mon
      }
    val logs = mutableListOf("Used $potionName! ${activeMon.displayName} recovered ${healedHp - activeMon.currentHp} HP.")
    var state = battle.copy(subMenu = BattleSubMenu.MAIN)

    val enemyMoveIdx = selectEnemyMoveIndex(state.enemyMoves)
    val enemyStep = executeEnemyActionStep(state, mutableParty, enemyMoveIdx, logs)
    state = enemyStep.battle
    mutableParty = enemyStep.party

    if (state.outcome == BattleOutcome.ONGOING) {
      val endTurn = applyEndOfTurnEffects(state, mutableParty, logs)
      state = endTurn.first
      mutableParty = endTurn.second
    }

    val finalBattle =
      state.copy(
        isPlayerTurn = state.outcome == BattleOutcome.ONGOING,
        isAnimating = false,
        playerHitTrigger = state.playerHitTrigger + if (enemyStep.attackLanded) 1 else 0,
        battleLog = logs.joinToString(" "),
      )
    return BattleTurnResult(
      updatedBattle = finalBattle,
      updatedParty = mutableParty,
      turnAccepted = true,
      enemyAttacked = enemyStep.attackLanded,
      stepLogs = logs,
    )
  }

  fun executeCatchAttempt(
    battle: BattleState,
    party: List<OwnedPokemon>,
    ballMultiplier: Float,
    ballName: String,
  ): CaptureAttemptResult {
    if (battle.outcome != BattleOutcome.ONGOING || battle.isTrainerBattle) {
      val msg =
        if (battle.isTrainerBattle) "You can't catch another Trainer's Pokémon!"
        else battle.battleLog
      return CaptureAttemptResult(battle.copy(battleLog = msg), party, caught = false)
    }

    val hpFactor = (3f * battle.enemyMaxHp - 2f * battle.enemyCurrentHp) / (3f * battle.enemyMaxHp).coerceAtLeast(1f)
    val speciesCatchRate = PlayablePokemonMapper.catchRate(battle.enemySpecies)
    val statusBonus =
      when (battle.enemyStatus) {
        StatusCondition.SLEEP, StatusCondition.FREEZE -> 2.0f
        StatusCondition.PARALYSIS, StatusCondition.BURN, StatusCondition.POISON -> 1.5f
        StatusCondition.NONE -> 1.0f
      }
    val catchChance = (hpFactor * (speciesCatchRate / 255f) * ballMultiplier * statusBonus * 1.65f).coerceIn(0.18f, 0.98f)
    val caught = random.nextFloat() <= catchChance

    if (caught) {
      return CaptureAttemptResult(
        updatedBattle =
          battle.copy(
            outcome = BattleOutcome.CAPTURED,
            isAnimating = false,
            isThrowingBall = false,
            battleLog = "Gotcha! ${battle.enemySpecies.displayName} was caught in the $ballName!",
          ),
        updatedParty = party,
        caught = true,
      )
    }

    val logs = mutableListOf("Oh no! ${battle.enemySpecies.displayName} broke free!")
    val enemyMoveIdx = selectEnemyMoveIndex(battle.enemyMoves)
    val enemyStep = executeEnemyActionStep(battle.copy(isThrowingBall = false, captureBallShakes = 0), party, enemyMoveIdx, logs)
    var state = enemyStep.battle
    var updatedParty = enemyStep.party

    if (state.outcome == BattleOutcome.ONGOING) {
      val endTurn = applyEndOfTurnEffects(state, updatedParty, logs)
      state = endTurn.first
      updatedParty = endTurn.second
    }

    return CaptureAttemptResult(
      updatedBattle =
        state.copy(
          isPlayerTurn = state.outcome == BattleOutcome.ONGOING,
          isAnimating = false,
          isThrowingBall = false,
          captureBallShakes = 0,
          playerHitTrigger = state.playerHitTrigger + if (enemyStep.attackLanded) 1 else 0,
          battleLog = logs.joinToString(" "),
        ),
      updatedParty = updatedParty,
      caught = false,
    )
  }

  fun attemptEscape(
    battle: BattleState,
    party: List<OwnedPokemon>,
  ): EscapeAttemptResult {
    if (battle.outcome != BattleOutcome.ONGOING) {
      return EscapeAttemptResult(battle, party, escaped = false)
    }
    if (battle.isTrainerBattle) {
      return EscapeAttemptResult(
        battle.copy(battleLog = "No! There's no running from a Trainer battle!"),
        party,
        escaped = false,
      )
    }

    val activeMon = party.getOrNull(battle.activePartyIndex)
    val pSpeed =
      if (activeMon != null) {
        TurnOrderResolver.effectiveSpeed(activeMon.speed, battle.playerStatus, activeMon.abilityName, battle.weather)
      } else {
        50
      }
    val eSpeed =
      TurnOrderResolver.effectiveSpeed(battle.enemySpeed, battle.enemyStatus, battle.enemyAbilityName, battle.weather)

    val guaranteed =
      (activeMon != null && AbilityEffectEngine.guaranteesWildEscape(activeMon.abilityName)) ||
        pSpeed >= eSpeed ||
        random.nextInt(100) < 75

    if (guaranteed) {
      val runAwayMsg =
        if (activeMon != null && AbilityEffectEngine.guaranteesWildEscape(activeMon.abilityName)) {
          "${activeMon.displayName} fled swiftly using Run Away!"
        } else {
          "Got away safely!"
        }
      return EscapeAttemptResult(
        battle.copy(outcome = BattleOutcome.ESCAPED, isAnimating = false, battleLog = runAwayMsg),
        party,
        escaped = true,
      )
    }

    val logs = mutableListOf("Couldn't escape!")
    val enemyMoveIdx = selectEnemyMoveIndex(battle.enemyMoves)
    val enemyStep = executeEnemyActionStep(battle, party, enemyMoveIdx, logs)
    var state = enemyStep.battle
    var updatedParty = enemyStep.party
    if (state.outcome == BattleOutcome.ONGOING) {
      val endTurn = applyEndOfTurnEffects(state, updatedParty, logs)
      state = endTurn.first
      updatedParty = endTurn.second
    }

    return EscapeAttemptResult(
      state.copy(
        isPlayerTurn = state.outcome == BattleOutcome.ONGOING,
        isAnimating = false,
        playerHitTrigger = state.playerHitTrigger + if (enemyStep.attackLanded) 1 else 0,
        battleLog = logs.joinToString(" "),
      ),
      updatedParty,
      escaped = false,
    )
  }

  private data class StepExecutionOutcome(
    val battle: BattleState,
    val party: List<OwnedPokemon>,
    val attackLanded: Boolean = false,
    val superEffective: Boolean = false,
    val enemyFainted: Boolean = false,
    val cancelOpponentTurn: Boolean = false,
  )

  private fun executePlayerActionStep(
    battle: BattleState,
    party: List<OwnedPokemon>,
    action: BattleAction,
    logs: MutableList<String>,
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
        val move = activeMon.moves.getOrNull(action.moveIndex) ?: return StepExecutionOutcome(battle, party)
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

        // Consume PP even if the move misses
        val movesAfterPp = AccuracyCalculator.consumePp(updatedMon.moves, action.moveIndex)
        updatedMon = updatedMon.copy(moves = movesAfterPp)
        mutableParty = replacePartyMember(mutableParty, state.activePartyIndex, updatedMon)

        if (!AccuracyCalculator.doesMoveHit(move, updatedMon.abilityName, random)) {
          logs.add("${updatedMon.displayName} used ${move.name}, but it missed!")
          return StepExecutionOutcome(state, mutableParty)
        }

        val attackerCombatant =
          updatedMon.toCombatant(
            activeStatus = state.playerStatus,
            sleepTurnsRemaining = state.playerSleepTurnsRemaining,
            attackStage = state.playerAttackStage,
            flashFireBoosted = state.playerFlashFireBoosted,
          )
        val defenderCombatant = state.enemyToCombatant()
        val dmgResult = DamageCalculator.calculate(attackerCombatant, defenderCombatant, move, random)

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
              ?: "${updatedMon.displayName} used ${move.name}, but it doesn't affect ${state.enemySpecies.displayName}!"
          )
          state = state.copy(enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(state))
          return StepExecutionOutcome(state, mutableParty)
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

        // Contact / On-hit Abilities (Static, Flame Body, Poison Point, Cute Charm, Cursed Body)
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

        // Handle Struggle recoil if ever needed (safety parity)
        if (move.name.equals("Struggle", ignoreCase = true) && dmgResult.damage > 0) {
          val recoil = (updatedMon.maxHp / 4).coerceAtLeast(1)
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
            attackLanded = dmgResult.damage > 0,
            superEffective = dmgResult.effectivenessMultiplier >= 2.0f,
            enemyFainted = true,
            cancelOpponentTurn = true,
          )
        }

        return StepExecutionOutcome(
          battle = state,
          party = mutableParty,
          attackLanded = dmgResult.damage > 0,
          superEffective = dmgResult.effectivenessMultiplier >= 2.0f,
        )
      }
    }
  }

  private fun executeEnemyActionStep(
    battle: BattleState,
    party: List<OwnedPokemon>,
    enemyMoveIndex: Int?,
    logs: MutableList<String>,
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
    val dmgResult = DamageCalculator.calculate(attackerCombatant, defenderCombatant, move, random)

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
          ?: "Foe ${state.enemySpecies.displayName} used ${move.name}, but it doesn't affect ${updatedMon.displayName}!"
      )
      return StepExecutionOutcome(state, mutableParty)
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

    // Struggle recoil on enemy
    if (enemyMoveIndex == null && dmgResult.damage > 0 && state.enemyCurrentHp > 0) {
      val recoil = (state.enemyMaxHp / 4).coerceAtLeast(1)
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
      val playerKo = handlePlayerFainted(state, mutableParty, logs)
      return StepExecutionOutcome(
        battle = playerKo.first,
        party = playerKo.second,
        attackLanded = dmgResult.damage > 0,
        cancelOpponentTurn = true,
      )
    }

    return StepExecutionOutcome(
      battle = state,
      party = mutableParty,
      attackLanded = dmgResult.damage > 0,
    )
  }

  private fun applyEndOfTurnEffects(
    battle: BattleState,
    party: List<OwnedPokemon>,
    logs: MutableList<String>,
  ): Pair<BattleState, List<OwnedPokemon>> {
    var state = battle
    var mutableParty = party

    // Player residual status
    val activeMon = mutableParty.getOrNull(state.activePartyIndex)
    if (activeMon != null && !activeMon.isFainted && state.playerStatus != StatusCondition.NONE) {
      val playerRes =
        StatusEffectEngine.applyEndOfTurnResidual(
          combatantName = activeMon.displayName,
          currentHp = activeMon.currentHp,
          maxHp = activeMon.maxHp,
          status = state.playerStatus,
          abilityName = activeMon.abilityName,
          random = random,
        )
      logs.addAll(playerRes.logMessages)
      val updatedMon =
        activeMon.copy(
          currentHp = playerRes.newHp,
          statusCondition = playerRes.updatedStatus,
        )
      mutableParty = replacePartyMember(mutableParty, state.activePartyIndex, updatedMon)
      state = state.copy(playerStatus = playerRes.updatedStatus)
      if (playerRes.newHp <= 0) {
        val ko = handlePlayerFainted(state, mutableParty, logs)
        state = ko.first
        mutableParty = ko.second
      }
    }

    // Enemy residual status
    if (state.outcome == BattleOutcome.ONGOING && state.enemyCurrentHp > 0 && state.enemyStatus != StatusCondition.NONE) {
      val enemyRes =
        StatusEffectEngine.applyEndOfTurnResidual(
          combatantName = "Foe ${state.enemySpecies.displayName}",
          currentHp = state.enemyCurrentHp,
          maxHp = state.enemyMaxHp,
          status = state.enemyStatus,
          abilityName = state.enemyAbilityName,
          random = random,
        )
      logs.addAll(enemyRes.logMessages)
      state =
        state.copy(
          enemyCurrentHp = enemyRes.newHp,
          enemyStatus = enemyRes.updatedStatus,
        )
      state = state.copy(enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(state))
      if (enemyRes.newHp <= 0) {
        val ko = handleEnemyFainted(state, mutableParty, logs)
        state = ko.first
        mutableParty = ko.second
      }
    }

    return state to mutableParty
  }

  private fun handleEnemyFainted(
    battle: BattleState,
    party: List<OwnedPokemon>,
    logs: MutableList<String>,
  ): Pair<BattleState, List<OwnedPokemon>> {
    val syncedRoster = TrainerBattleManager.syncActiveEnemyToRoster(battle.copy(enemyCurrentHp = 0))
    val faintedName = battle.enemySpecies.displayName
    val nextIdx = TrainerBattleManager.nextEligibleIndex(syncedRoster)
    if (battle.isTrainerBattle && nextIdx >= 0) {
      var nextState =
        TrainerBattleManager.activateEnemyMember(battle, syncedRoster, nextIdx)
          .copy(enemyFlashFireBoosted = false)
      logs.add("$faintedName fainted! ${battle.trainerName ?: "Trainer"} sent out ${nextState.enemySpecies.displayName}!")
      val activePlayerAbility = party.getOrNull(nextState.activePartyIndex)?.abilityName.orEmpty()
      val enter =
        AbilityEffectEngine.onCombatantEnter(
          combatantName = nextState.enemySpecies.displayName,
          abilityName = nextState.enemyAbilityName,
          targetCurrentAttackStage = nextState.playerAttackStage,
          targetAbilityName = activePlayerAbility,
        )
      if (enter.targetAttackStageDelta != 0) {
        nextState =
          nextState.copy(
            playerAttackStage = (nextState.playerAttackStage + enter.targetAttackStageDelta).coerceIn(-6, 6)
          )
      }
      enter.logMessage?.let { logs.add(it) }
      return nextState to party
    }

    logs.add("$faintedName fainted!")
    val finalVictoryState =
      battle.copy(
        enemyCurrentHp = 0,
        enemyRoster = syncedRoster,
        outcome = BattleOutcome.VICTORY,
        isAnimating = false,
      )
    return finalVictoryState to party
  }

  private fun handlePlayerFainted(
    battle: BattleState,
    party: List<OwnedPokemon>,
    logs: MutableList<String>,
  ): Pair<BattleState, List<OwnedPokemon>> {
    val faintedMon = party.getOrNull(battle.activePartyIndex)
    faintedMon?.let { logs.add("${it.displayName} fainted!") }
    val nextIdx = party.indexOfFirst { !it.isFainted }
    if (nextIdx >= 0) {
      val nextMon = party[nextIdx]
      var nextState =
        battle.copy(
          activePartyIndex = nextIdx,
          playerStatus = nextMon.statusCondition,
          playerSleepTurnsRemaining = 0,
          playerAttackStage = 0,
          playerFlashFireBoosted = false,
        )
      logs.add("Go, ${nextMon.displayName}!")
      val enter =
        AbilityEffectEngine.onCombatantEnter(
          combatantName = nextMon.displayName,
          abilityName = nextMon.abilityName,
          targetCurrentAttackStage = nextState.enemyAttackStage,
          targetAbilityName = nextState.enemyAbilityName,
        )
      if (enter.targetAttackStageDelta != 0) {
        nextState =
          nextState.copy(
            enemyAttackStage = (nextState.enemyAttackStage + enter.targetAttackStageDelta).coerceIn(-6, 6),
            enemyRoster = TrainerBattleManager.syncActiveEnemyToRoster(nextState),
          )
      }
      enter.logMessage?.let { logs.add(it) }
      return nextState to party
    }

    logs.add("All party Pokémon fainted! Returning to Healing Shrine...")
    return battle.copy(outcome = BattleOutcome.DEFEAT, isAnimating = false) to party
  }

  private fun replacePartyMember(
    party: List<OwnedPokemon>,
    index: Int,
    updated: OwnedPokemon,
  ): List<OwnedPokemon> =
    party.mapIndexed { i, mon -> if (i == index) updated else mon }

  private fun OwnedPokemon.toCombatant(
    activeStatus: StatusCondition,
    sleepTurnsRemaining: Int,
    attackStage: Int,
    flashFireBoosted: Boolean,
  ): BattleCombatant =
    BattleCombatant(
      name = displayName,
      primaryType = primaryType,
      secondaryType = secondaryType,
      level = level,
      currentHp = currentHp,
      maxHp = maxHp,
      attack = attack,
      defense = defense,
      specialAttack = specialAttack,
      specialDefense = specialDefense,
      speed = speed,
      abilityName = abilityName,
      status = activeStatus,
      sleepTurnsRemaining = sleepTurnsRemaining,
      attackStage = attackStage,
      flashFireBoosted = flashFireBoosted,
    )

  private fun BattleState.enemyToCombatant(): BattleCombatant =
    BattleCombatant(
      name = enemySpecies.displayName,
      primaryType = PlayablePokemonMapper.primaryType(enemySpecies),
      secondaryType = enemySpecies.secondaryType,
      level = enemyLevel,
      currentHp = enemyCurrentHp,
      maxHp = enemyMaxHp,
      attack = enemyAttack,
      defense = enemyDefense,
      specialAttack = enemySpecialAttack,
      specialDefense = enemySpecialDefense,
      speed = enemySpeed,
      abilityName = enemyAbilityName,
      status = enemyStatus,
      sleepTurnsRemaining = enemySleepTurnsRemaining,
      attackStage = enemyAttackStage,
      flashFireBoosted = enemyFlashFireBoosted,
    )
}
