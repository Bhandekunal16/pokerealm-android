package com.example.domain.battle

import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies

enum class StatusCondition(val displayName: String, val shortCode: String) {
  NONE("Healthy", ""),
  POISON("Poisoned", "PSN"),
  BURN("Burned", "BRN"),
  PARALYSIS("Paralyzed", "PAR"),
  SLEEP("Asleep", "SLP"),
  FREEZE("Frozen", "FRZ");

  companion object {
    fun fromNameOrNone(raw: String?): StatusCondition =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NONE
  }
}

enum class MoveCategory {
  PHYSICAL,
  SPECIAL,
  STATUS;

  companion object {
    fun fromString(raw: String?): MoveCategory =
      when (raw?.trim()?.lowercase()) {
        "special" -> SPECIAL
        "status" -> STATUS
        else -> PHYSICAL
      }
  }
}

data class TrainerBattleMember(
  val species: PokemonSpecies,
  val level: Int,
  val currentHp: Int,
  val maxHp: Int,
  val attack: Int,
  val defense: Int,
  val specialAttack: Int,
  val specialDefense: Int,
  val speed: Int,
  val abilityName: String,
  val moves: List<PokemonMove>,
  val status: StatusCondition = StatusCondition.NONE,
  val sleepTurnsRemaining: Int = 0,
  val attackStage: Int = 0,
) {
  val isFainted: Boolean
    get() = currentHp <= 0
}

sealed interface BattleAction {
  data class UseMove(val moveIndex: Int) : BattleAction

  data object UseItemOrNonAttack : BattleAction

  data class SwitchPokemon(val partyIndex: Int) : BattleAction
}

data class BattleCombatant(
  val name: String,
  val primaryType: String,
  val secondaryType: String? = null,
  val level: Int,
  val currentHp: Int,
  val maxHp: Int,
  val attack: Int,
  val defense: Int,
  val specialAttack: Int,
  val specialDefense: Int,
  val speed: Int,
  val abilityName: String = "",
  val status: StatusCondition = StatusCondition.NONE,
  val sleepTurnsRemaining: Int = 0,
  val attackStage: Int = 0,
  val flashFireBoosted: Boolean = false,
) {
  val isFainted: Boolean
    get() = currentHp <= 0
}

data class DamageResult(
  val damage: Int,
  val effectivenessMultiplier: Float,
  val isImmune: Boolean,
  val isCriticalHit: Boolean,
  val stabApplied: Boolean,
  val absorbedByAbilityHeal: Int = 0,
  val survivedBySturdy: Boolean = false,
  val activateFlashFire: Boolean = false,
  val abilityNote: String? = null,
)
