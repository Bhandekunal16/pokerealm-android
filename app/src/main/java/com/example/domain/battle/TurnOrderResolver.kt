package com.example.domain.battle

import com.example.domain.model.PokemonMove
import com.example.domain.model.WeatherState
import kotlin.math.roundToInt

enum class TurnOrder {
  PLAYER_FIRST,
  ENEMY_FIRST,
}

object TurnOrderResolver {

  fun effectiveSpeed(
    baseSpeed: Int,
    status: StatusCondition,
    abilityName: String = "",
    weather: WeatherState = WeatherState.CLEAR,
  ): Int {
    val weatherBoost = AbilityEffectEngine.speedMultiplier(abilityName, weather)
    val statusPenalty = if (status == StatusCondition.PARALYSIS) 0.5f else 1.0f
    return (baseSpeed.coerceAtLeast(1) * weatherBoost * statusPenalty).roundToInt().coerceAtLeast(1)
  }

  fun actionPriority(action: BattleAction, actorMoves: List<PokemonMove>): Int =
    when (action) {
      is BattleAction.SwitchPokemon,
      BattleAction.UseItemOrNonAttack -> 6
      is BattleAction.UseMove -> actorMoves.getOrNull(action.moveIndex)?.priority ?: 0
    }

  fun resolve(
    playerAction: BattleAction,
    playerMoves: List<PokemonMove>,
    playerSpeed: Int,
    playerStatus: StatusCondition,
    playerAbility: String = "",
    enemyAction: BattleAction,
    enemyMoves: List<PokemonMove>,
    enemySpeed: Int,
    enemyStatus: StatusCondition,
    enemyAbility: String = "",
    weather: WeatherState = WeatherState.CLEAR,
    random: BattleRandom = DefaultBattleRandom,
  ): TurnOrder {
    val playerPriority = actionPriority(playerAction, playerMoves)
    val enemyPriority = actionPriority(enemyAction, enemyMoves)
    if (playerPriority != enemyPriority) {
      return if (playerPriority > enemyPriority) TurnOrder.PLAYER_FIRST else TurnOrder.ENEMY_FIRST
    }

    val pSpeed = effectiveSpeed(playerSpeed, playerStatus, playerAbility, weather)
    val eSpeed = effectiveSpeed(enemySpeed, enemyStatus, enemyAbility, weather)
    if (pSpeed != eSpeed) {
      return if (pSpeed > eSpeed) TurnOrder.PLAYER_FIRST else TurnOrder.ENEMY_FIRST
    }

    return if (random.nextBoolean()) TurnOrder.PLAYER_FIRST else TurnOrder.ENEMY_FIRST
  }
}
