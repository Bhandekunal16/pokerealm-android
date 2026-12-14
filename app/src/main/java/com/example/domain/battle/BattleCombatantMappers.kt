package com.example.domain.battle

import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleState
import com.example.domain.model.BattleSubMenu
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper

internal data class StepExecutionOutcome(
  val battle: BattleState,
  val party: List<OwnedPokemon>,
  val attackAttempted: Boolean = false,
  val attackLanded: Boolean = false,
  val damageDealt: Int = 0,
  val wasCritical: Boolean = false,
  val effectivenessBanner: String? = null,
  val superEffective: Boolean = false,
  val enemyFainted: Boolean = false,
  val cancelOpponentTurn: Boolean = false,
)

internal fun applyEndOfTurnEffects(
  battle: BattleState,
  party: List<OwnedPokemon>,
  logs: MutableList<String>,
  random: BattleRandom,
  requireManualFaintSwitch: Boolean = false,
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
      val ko = handlePlayerFainted(state, mutableParty, logs, requireManualFaintSwitch)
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

internal fun handleEnemyFainted(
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

internal fun handlePlayerFainted(
  battle: BattleState,
  party: List<OwnedPokemon>,
  logs: MutableList<String>,
  requireManualFaintSwitch: Boolean = false,
): Pair<BattleState, List<OwnedPokemon>> {
  val faintedMon = party.getOrNull(battle.activePartyIndex)
  faintedMon?.let { logs.add("${it.displayName} fainted!") }
  val nextIdx = party.indexOfFirst { !it.isFainted }
  if (nextIdx >= 0) {
    if (requireManualFaintSwitch) {
      logs.add("Choose your next Pokémon!")
      return battle.copy(
        requiresForcedSwitch = true,
        subMenu = BattleSubMenu.PARTY,
        isPlayerTurn = true,
        isAnimating = false,
      ) to party
    }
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

internal fun replacePartyMember(
  party: List<OwnedPokemon>,
  index: Int,
  updated: OwnedPokemon,
): List<OwnedPokemon> =
  party.mapIndexed { i, mon -> if (i == index) updated else mon }

internal fun OwnedPokemon.toCombatant(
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

internal fun BattleState.enemyToCombatant(): BattleCombatant =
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
