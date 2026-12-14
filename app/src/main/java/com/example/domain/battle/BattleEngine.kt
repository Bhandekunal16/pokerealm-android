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
  private val rules: BattleRulesConfig = BattleRulesConfig(),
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
        battleId = java.util.UUID.randomUUID().toString(),
        rewardsClaimed = false,
        requiresForcedSwitch = false,
        aiDifficulty =
          when {
            classicBossZoneId != null -> BattleAiDifficulty.BOSS_TACTICAL
            isTrainerBattle -> BattleAiDifficulty.TRAINER_STRATEGIC
            else -> BattleAiDifficulty.WILD_SIMPLE
          },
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

  fun selectEnemyMoveIndex(
    battle: BattleState,
    activePlayer: OwnedPokemon?,
  ): Int? =
    BattleAiSelector.selectMoveIndex(
      enemyMoves = battle.enemyMoves,
      attacker = battle.enemyToCombatant(),
      defender =
        activePlayer?.toCombatant(
          activeStatus = battle.playerStatus,
          sleepTurnsRemaining = battle.playerSleepTurnsRemaining,
          attackStage = battle.playerAttackStage,
          flashFireBoosted = battle.playerFlashFireBoosted,
        ),
      difficulty = battle.aiDifficulty,
      random = random,
    )

  /**
   * Completes a mandatory replacement switch after the player's active Pokémon faints.
   * Does not grant the opponent an extra free attack.
   */
  fun completeForcedSwitch(
    battle: BattleState,
    party: List<OwnedPokemon>,
    partyIndex: Int,
  ): BattleTurnResult {
    if (battle.outcome != BattleOutcome.ONGOING) {
      return BattleTurnResult(battle, party, turnAccepted = false)
    }
    val target = party.getOrNull(partyIndex)
    if (target == null || target.isFainted) {
      val msg =
        if (target == null) "Invalid replacement Pokémon."
        else "${target.displayName} has fainted and cannot battle!"
      return BattleTurnResult(battle.copy(battleLog = msg), party, turnAccepted = false)
    }
    val logs = mutableListOf("Go, ${target.displayName}!")
    var nextState =
      battle.copy(
        activePartyIndex = partyIndex,
        playerStatus = target.statusCondition,
        playerSleepTurnsRemaining = 0,
        playerAttackStage = 0,
        playerFlashFireBoosted = false,
        requiresForcedSwitch = false,
        subMenu = BattleSubMenu.MAIN,
        isPlayerTurn = true,
        isAnimating = false,
      )
    val enter =
      AbilityEffectEngine.onCombatantEnter(
        combatantName = target.displayName,
        abilityName = target.abilityName,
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
    return BattleTurnResult(
      updatedBattle = nextState.copy(battleLog = logs.joinToString(" ")),
      updatedParty = party,
      turnAccepted = true,
      stepLogs = logs,
    )
  }

  fun executeTurn(
    battle: BattleState,
    party: List<OwnedPokemon>,
    playerAction: BattleAction,
    requireManualFaintSwitch: Boolean = false,
  ): BattleTurnResult {
    if (battle.outcome != BattleOutcome.ONGOING) {
      return BattleTurnResult(battle, party, turnAccepted = false)
    }
    if (battle.requiresForcedSwitch) {
      return if (playerAction is BattleAction.SwitchPokemon) {
        completeForcedSwitch(battle, party, playerAction.partyIndex)
      } else {
        BattleTurnResult(
          updatedBattle =
            battle.copy(
              subMenu = BattleSubMenu.PARTY,
              battleLog = "Choose your next Pokémon to send into battle!",
            ),
          updatedParty = party,
          turnAccepted = false,
        )
      }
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

    when (playerAction) {
      is BattleAction.UseMove -> {
        val allOutOfPp = initialActivePlayer.moves.all { it.currentPp <= 0 }
        val isExplicitStruggle = playerAction.moveIndex == -1 && allOutOfPp
        if (!isExplicitStruggle) {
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

    val enemyMoveIdx = selectEnemyMoveIndex(battle, initialActivePlayer)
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

    var state =
      battle.copy(
        subMenu = BattleSubMenu.MAIN,
        lastDamageToEnemy = 0,
        lastDamageToPlayer = 0,
        lastHitWasCritical = false,
        lastEffectivenessBanner = null,
      )
    var mutableParty = party
    val logs = mutableListOf<String>()
    var playerAttacked = false
    var enemyAttacked = false
    var playerAttemptedAttack = false
    var enemyAttemptedAttack = false
    var damageToEnemy = 0
    var damageToPlayer = 0
    var anyCritical = false
    var effectivenessBanner: String? = null
    var superEffective = false
    var faintedEnemyCount = 0
    var secondActorCancelled = false

    val firstIsPlayer = (order == TurnOrder.PLAYER_FIRST)

    if (firstIsPlayer) {
      val outcome =
        executePlayerActionStep(
          battle = state,
          party = mutableParty,
          action = playerAction,
          logs = logs,
          struggleMove = struggleMove,
          random = random,
          rules = rules,
          requireManualFaintSwitch = requireManualFaintSwitch,
        )
      state = outcome.battle
      mutableParty = outcome.party
      playerAttacked = playerAttacked || outcome.attackLanded
      playerAttemptedAttack = playerAttemptedAttack || outcome.attackAttempted
      damageToEnemy += outcome.damageDealt
      anyCritical = anyCritical || outcome.wasCritical
      if (outcome.effectivenessBanner != null) effectivenessBanner = outcome.effectivenessBanner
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
          struggleMove = struggleMove,
          random = random,
          rules = rules,
          requireManualFaintSwitch = requireManualFaintSwitch,
        )
      state = outcome.battle
      mutableParty = outcome.party
      enemyAttacked = enemyAttacked || outcome.attackLanded
      enemyAttemptedAttack = enemyAttemptedAttack || outcome.attackAttempted
      damageToPlayer += outcome.damageDealt
      anyCritical = anyCritical || outcome.wasCritical
      if (outcome.effectivenessBanner != null) effectivenessBanner = outcome.effectivenessBanner
      if (outcome.cancelOpponentTurn) secondActorCancelled = true
    }

    if (state.outcome == BattleOutcome.ONGOING && !secondActorCancelled && !state.requiresForcedSwitch) {
      if (firstIsPlayer) {
        val outcome =
          executeEnemyActionStep(
            battle = state,
            party = mutableParty,
            enemyMoveIndex = enemyMoveIdx,
            logs = logs,
            struggleMove = struggleMove,
            random = random,
            rules = rules,
            requireManualFaintSwitch = requireManualFaintSwitch,
          )
        state = outcome.battle
        mutableParty = outcome.party
        enemyAttacked = enemyAttacked || outcome.attackLanded
        enemyAttemptedAttack = enemyAttemptedAttack || outcome.attackAttempted
        damageToPlayer += outcome.damageDealt
        anyCritical = anyCritical || outcome.wasCritical
        if (effectivenessBanner == null && outcome.effectivenessBanner != null) {
          effectivenessBanner = outcome.effectivenessBanner
        }
      } else {
        val outcome =
          executePlayerActionStep(
            battle = state,
            party = mutableParty,
            action = playerAction,
            logs = logs,
            struggleMove = struggleMove,
            random = random,
            rules = rules,
            requireManualFaintSwitch = requireManualFaintSwitch,
          )
        state = outcome.battle
        mutableParty = outcome.party
        playerAttacked = playerAttacked || outcome.attackLanded
        playerAttemptedAttack = playerAttemptedAttack || outcome.attackAttempted
        damageToEnemy += outcome.damageDealt
        anyCritical = anyCritical || outcome.wasCritical
        if (outcome.effectivenessBanner != null) effectivenessBanner = outcome.effectivenessBanner
        superEffective = superEffective || outcome.superEffective
        if (outcome.enemyFainted) faintedEnemyCount++
      }
    }

    if (state.outcome == BattleOutcome.ONGOING && !state.requiresForcedSwitch) {
      val endTurn = applyEndOfTurnEffects(state, mutableParty, logs, random, requireManualFaintSwitch)
      state = endTurn.first
      mutableParty = endTurn.second
      if (state.outcome == BattleOutcome.VICTORY) faintedEnemyCount++
    }

    val finalBattle =
      state.copy(
        isPlayerTurn = state.outcome == BattleOutcome.ONGOING,
        isAnimating = false,
        subMenu = if (state.requiresForcedSwitch) BattleSubMenu.PARTY else state.subMenu,
        enemyHitTrigger = state.enemyHitTrigger + if (playerAttacked) 1 else 0,
        playerHitTrigger = state.playerHitTrigger + if (enemyAttacked) 1 else 0,
        playerAttackTrigger = state.playerAttackTrigger + if (playerAttemptedAttack) 1 else 0,
        enemyAttackTrigger = state.enemyAttackTrigger + if (enemyAttemptedAttack) 1 else 0,
        lastDamageToEnemy = damageToEnemy,
        lastDamageToPlayer = damageToPlayer,
        lastHitWasCritical = anyCritical,
        lastEffectivenessBanner = effectivenessBanner,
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
    requireManualFaintSwitch: Boolean = false,
  ): BattleTurnResult {
    if (battle.outcome != BattleOutcome.ONGOING || battle.requiresForcedSwitch) {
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
    val mutableParty = replacePartyMember(party, battle.activePartyIndex, activeMon.copy(currentHp = healedHp))
    val logs = mutableListOf("Used $potionName! ${activeMon.displayName} recovered ${healedHp - activeMon.currentHp} HP.")
    val state =
      battle.copy(
        subMenu = BattleSubMenu.MAIN,
        lastDamageToEnemy = 0,
        lastDamageToPlayer = 0,
        lastHitWasCritical = false,
        lastEffectivenessBanner = null,
      )
    return finishSupportItemTurn(state, mutableParty, logs, requireManualFaintSwitch, includeCritAndBanner = true)
  }

  fun executeStatusCureTurn(
    battle: BattleState,
    party: List<OwnedPokemon>,
    itemName: String,
    requireManualFaintSwitch: Boolean = false,
  ): BattleTurnResult {
    if (battle.outcome != BattleOutcome.ONGOING || battle.requiresForcedSwitch) {
      return BattleTurnResult(battle, party, turnAccepted = false)
    }
    val activeMon = party.getOrNull(battle.activePartyIndex)
      ?: return BattleTurnResult(battle, party, turnAccepted = false)
    if (battle.playerStatus == StatusCondition.NONE && activeMon.statusCondition == StatusCondition.NONE) {
      return BattleTurnResult(
        battle.copy(battleLog = "${activeMon.displayName} is already healthy!"),
        party,
        turnAccepted = false,
      )
    }
    val curedLabel =
      (if (battle.playerStatus != StatusCondition.NONE) battle.playerStatus else activeMon.statusCondition)
        .displayName
        .lowercase()
    val mutableParty =
      replacePartyMember(party, battle.activePartyIndex, activeMon.copy(statusCondition = StatusCondition.NONE))
    val logs = mutableListOf("Used $itemName! ${activeMon.displayName} was cured of $curedLabel!")
    val state =
      battle.copy(
        playerStatus = StatusCondition.NONE,
        playerSleepTurnsRemaining = 0,
        subMenu = BattleSubMenu.MAIN,
        lastDamageToEnemy = 0,
        lastDamageToPlayer = 0,
        lastHitWasCritical = false,
        lastEffectivenessBanner = null,
      )
    return finishSupportItemTurn(state, mutableParty, logs, requireManualFaintSwitch, includeCritAndBanner = false)
  }

  fun executeReviveTurn(
    battle: BattleState,
    party: List<OwnedPokemon>,
    itemName: String,
    targetPartyIndex: Int,
    healPercent: Int = 50,
    requireManualFaintSwitch: Boolean = false,
  ): BattleTurnResult {
    if (battle.outcome != BattleOutcome.ONGOING || battle.requiresForcedSwitch) {
      return BattleTurnResult(battle, party, turnAccepted = false)
    }
    val target = party.getOrNull(targetPartyIndex)
    if (target == null || !target.isFainted) {
      return BattleTurnResult(
        battle.copy(battleLog = "No fainted Pokémon needs reviving right now!"),
        party,
        turnAccepted = false,
      )
    }
    val restoredHp = ((target.maxHp * healPercent.coerceIn(25, 100)) / 100).coerceAtLeast(1)
    val mutableParty =
      replacePartyMember(
        party,
        targetPartyIndex,
        target.copy(currentHp = restoredHp, statusCondition = StatusCondition.NONE),
      )
    val logs = mutableListOf("Used $itemName! ${target.displayName} regained consciousness ($restoredHp HP)!")
    val state =
      battle.copy(
        subMenu = BattleSubMenu.MAIN,
        lastDamageToEnemy = 0,
        lastDamageToPlayer = 0,
        lastHitWasCritical = false,
        lastEffectivenessBanner = null,
      )
    return finishSupportItemTurn(state, mutableParty, logs, requireManualFaintSwitch, includeCritAndBanner = false)
  }

  private fun finishSupportItemTurn(
    initialState: BattleState,
    initialParty: List<OwnedPokemon>,
    logs: MutableList<String>,
    requireManualFaintSwitch: Boolean,
    includeCritAndBanner: Boolean,
  ): BattleTurnResult {
    val enemyMoveIdx = selectEnemyMoveIndex(initialState, initialParty.getOrNull(initialState.activePartyIndex))
    val enemyStep =
      executeEnemyActionStep(
        battle = initialState,
        party = initialParty,
        enemyMoveIndex = enemyMoveIdx,
        logs = logs,
        struggleMove = struggleMove,
        random = random,
        rules = rules,
        requireManualFaintSwitch = requireManualFaintSwitch,
      )
    var state = enemyStep.battle
    var mutableParty = enemyStep.party

    if (state.outcome == BattleOutcome.ONGOING && !state.requiresForcedSwitch) {
      val endTurn = applyEndOfTurnEffects(state, mutableParty, logs, random, requireManualFaintSwitch)
      state = endTurn.first
      mutableParty = endTurn.second
    }

    val finalBattle =
      state.copy(
        isPlayerTurn = state.outcome == BattleOutcome.ONGOING,
        isAnimating = false,
        subMenu = if (state.requiresForcedSwitch) BattleSubMenu.PARTY else BattleSubMenu.MAIN,
        playerHitTrigger = state.playerHitTrigger + if (enemyStep.attackLanded) 1 else 0,
        enemyAttackTrigger = state.enemyAttackTrigger + if (enemyStep.attackAttempted) 1 else 0,
        lastDamageToPlayer = enemyStep.damageDealt,
        lastHitWasCritical = if (includeCritAndBanner) enemyStep.wasCritical else state.lastHitWasCritical,
        lastEffectivenessBanner =
          if (includeCritAndBanner) enemyStep.effectivenessBanner else state.lastEffectivenessBanner,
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
    val enemyStep =
      executeEnemyActionStep(
        battle = battle.copy(isThrowingBall = false, captureBallShakes = 0),
        party = party,
        enemyMoveIndex = enemyMoveIdx,
        logs = logs,
        struggleMove = struggleMove,
        random = random,
        rules = rules,
      )
    var state = enemyStep.battle
    var updatedParty = enemyStep.party

    if (state.outcome == BattleOutcome.ONGOING) {
      val endTurn = applyEndOfTurnEffects(state, updatedParty, logs, random)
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
    val enemyStep =
      executeEnemyActionStep(
        battle = battle,
        party = party,
        enemyMoveIndex = enemyMoveIdx,
        logs = logs,
        struggleMove = struggleMove,
        random = random,
        rules = rules,
      )
    var state = enemyStep.battle
    var updatedParty = enemyStep.party
    if (state.outcome == BattleOutcome.ONGOING) {
      val endTurn = applyEndOfTurnEffects(state, updatedParty, logs, random)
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
}
