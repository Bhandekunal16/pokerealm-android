package com.example.domain.usecase

import com.example.domain.battle.BattleAction
import com.example.domain.battle.BattleAiDifficulty
import com.example.domain.battle.BattleAiSelector
import com.example.domain.battle.BattleCombatant
import com.example.domain.battle.BattleEngine
import com.example.domain.battle.BattleRandom
import com.example.domain.battle.BattleRulesConfig
import com.example.domain.battle.BattleTurnResult
import com.example.domain.battle.DamageCalculator
import com.example.domain.battle.DamageResult
import com.example.domain.battle.DefaultBattleRandom
import com.example.domain.battle.TrainerBattleMember
import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleState
import com.example.domain.model.InventoryItem
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.WeatherState
import kotlin.math.roundToInt

/**
 * Structured reward summary computed when a battle concludes in victory.
 */
data class BattleRewards(
  val expGain: Int,
  val coinsGain: Int,
)

/**
 * Final immutable outcome snapshot emitted when ending a battle.
 */
data class BattleResult(
  val battleId: String,
  val outcome: BattleOutcome,
  val isTrainerBattle: Boolean,
  val enemySpeciesId: Int,
  val rewards: BattleRewards,
  val shouldHealPartyOnDefeat: Boolean,
)

/**
 * Discrete battle events derived from turn resolution for UI feedback or telemetry.
 */
sealed interface BattleEvent {
  data class LogMessage(val text: String) : BattleEvent

  data class DamageDealt(
    val toEnemy: Boolean,
    val amount: Int,
    val isCritical: Boolean,
    val effectivenessLabel: String?,
  ) : BattleEvent

  data class PokemonFainted(val isEnemy: Boolean) : BattleEvent

  data class ForcedSwitchRequired(val availableIndices: List<Int>) : BattleEvent

  data class BattleEnded(val outcome: BattleOutcome) : BattleEvent
}

/**
 * Supported in-battle recovery item kinds.
 */
enum class BattleItemKind {
  HEAL_HP,
  CURE_STATUS,
  REVIVE;

  companion object {
    fun fromItemId(itemId: String): BattleItemKind =
      when (itemId.lowercase()) {
        "full_heal", "antidote", "burn_heal", "paralyze_heal", "awakening", "ice_heal" -> CURE_STATUS
        "revive", "max_revive" -> REVIVE
        else -> HEAL_HP
      }
  }
}

class StartBattleUseCase(
  private val engine: BattleEngine,
) {
  operator fun invoke(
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
    aiDifficulty: BattleAiDifficulty? = null,
  ): BattleState =
    engine.startBattle(
      species = species,
      level = level,
      zoneName = zoneName,
      isTrainerBattle = isTrainerBattle,
      trainerName = trainerName,
      party = party,
      activePartyIndex = activePartyIndex,
      weather = weather,
      trainerRoster = trainerRoster,
      classicBossZoneId = classicBossZoneId,
      customIntroLog = customIntroLog,
    ).let { started ->
      if (aiDifficulty != null) started.copy(aiDifficulty = aiDifficulty) else started
    }
}

class CalculateDamageUseCase(
  private val rules: BattleRulesConfig = BattleRulesConfig(),
  private val random: BattleRandom = DefaultBattleRandom,
) {
  operator fun invoke(
    attacker: BattleCombatant,
    defender: BattleCombatant,
    move: PokemonMove,
  ): DamageResult = DamageCalculator.calculate(attacker, defender, move, random, rules)
}

class SelectBattleMoveUseCase(
  private val random: BattleRandom = DefaultBattleRandom,
) {
  operator fun invoke(
    enemyMoves: List<PokemonMove>,
    attacker: BattleCombatant?,
    defender: BattleCombatant?,
    difficulty: BattleAiDifficulty = BattleAiDifficulty.TRAINER_STRATEGIC,
  ): Int? = BattleAiSelector.selectMoveIndex(enemyMoves, attacker, defender, difficulty, random)
}

class ExecuteBattleTurnUseCase(
  private val engine: BattleEngine,
) {
  operator fun invoke(
    battle: BattleState,
    party: List<OwnedPokemon>,
    playerAction: BattleAction,
    requireManualFaintSwitch: Boolean = false,
  ): BattleTurnResult =
    engine.executeTurn(
      battle = battle,
      party = party,
      playerAction = playerAction,
      requireManualFaintSwitch = requireManualFaintSwitch,
    )
}

class SwitchBattlePokemonUseCase(
  private val engine: BattleEngine,
) {
  operator fun invoke(
    battle: BattleState,
    party: List<OwnedPokemon>,
    partyIndex: Int,
  ): BattleTurnResult =
    if (battle.requiresForcedSwitch) {
      engine.completeForcedSwitch(battle, party, partyIndex)
    } else {
      engine.executeTurn(battle, party, BattleAction.SwitchPokemon(partyIndex))
    }
}

class UseBattleItemUseCase(
  private val engine: BattleEngine,
) {
  operator fun invoke(
    battle: BattleState,
    party: List<OwnedPokemon>,
    item: InventoryItem,
    targetPartyIndex: Int? = null,
    requireManualFaintSwitch: Boolean = false,
  ): BattleTurnResult =
    when (BattleItemKind.fromItemId(item.itemId)) {
      BattleItemKind.CURE_STATUS ->
        engine.executeStatusCureTurn(
          battle = battle,
          party = party,
          itemName = item.name,
          requireManualFaintSwitch = requireManualFaintSwitch,
        )
      BattleItemKind.REVIVE ->
        engine.executeReviveTurn(
          battle = battle,
          party = party,
          itemName = item.name,
          targetPartyIndex = targetPartyIndex ?: party.indexOfFirst { it.isFainted },
          healPercent = item.power.coerceIn(50, 100),
          requireManualFaintSwitch = requireManualFaintSwitch,
        )
      BattleItemKind.HEAL_HP ->
        engine.executePotionTurn(
          battle = battle,
          party = party,
          potionName = item.name,
          healPower = item.power,
          requireManualFaintSwitch = requireManualFaintSwitch,
        )
    }
}

class CalculateBattleRewardsUseCase {
  operator fun invoke(resolvedBattle: BattleState): BattleRewards {
    if (resolvedBattle.outcome != BattleOutcome.VICTORY || resolvedBattle.rewardsClaimed) {
      return BattleRewards(expGain = 0, coinsGain = 0)
    }
    val expGain =
      if (resolvedBattle.enemyRoster.isNotEmpty()) {
        resolvedBattle.enemyRoster
          .sumOf { member ->
            val baseExp = PlayablePokemonMapper.baseExp(member.species)
            ((baseExp * member.level) / 4f).roundToInt().coerceAtLeast(18)
          }
          .coerceAtLeast(24)
      } else {
        val enemyBaseExp = PlayablePokemonMapper.baseExp(resolvedBattle.enemySpecies)
        ((enemyBaseExp * resolvedBattle.enemyLevel) / 4f).roundToInt().coerceAtLeast(18)
      }

    val coinsGain =
      if (resolvedBattle.isTrainerBattle) {
        val teamFactor = resolvedBattle.enemyRoster.size.coerceAtLeast(1)
        resolvedBattle.enemyLevel * 28 + (teamFactor - 1) * 35
      } else {
        resolvedBattle.enemyLevel * 12
      }
    return BattleRewards(expGain = expGain, coinsGain = coinsGain)
  }
}

class EndBattleUseCase(
  private val calculateRewards: CalculateBattleRewardsUseCase = CalculateBattleRewardsUseCase(),
) {
  operator fun invoke(battle: BattleState): BattleResult {
    val rewards =
      if (battle.rewardsClaimed) {
        BattleRewards(expGain = battle.earnedExp, coinsGain = battle.earnedCoins)
      } else {
        calculateRewards(battle)
      }
    return BattleResult(
      battleId = battle.battleId,
      outcome = battle.outcome,
      isTrainerBattle = battle.isTrainerBattle,
      enemySpeciesId = battle.enemySpecies.id,
      rewards = rewards,
      shouldHealPartyOnDefeat = battle.outcome == BattleOutcome.DEFEAT,
    )
  }
}
