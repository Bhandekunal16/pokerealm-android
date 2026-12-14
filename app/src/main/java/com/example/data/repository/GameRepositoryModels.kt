package com.example.data.repository

import com.example.domain.model.Achievement
import com.example.domain.model.EvolutionRequirement
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies

sealed interface StarterStartOutcome {
  data class Started(val achievement: Achievement?) : StarterStartOutcome

  data class Rejected(val message: String) : StarterStartOutcome
}

data class ExpGrantOutcome(
  val updatedPokemon: OwnedPokemon,
  val previousLevel: Int,
  val newLevel: Int,
  val evolvedTo: PokemonSpecies? = null,
  val branchingEvolutions: List<EvolutionRequirement> = emptyList(),
  val autoLearnedMoves: List<PokemonMove> = emptyList(),
  val newlyQueuedMoves: List<PokemonMove> = emptyList(),
  val achievements: List<Achievement> = emptyList(),
)

sealed interface EvolutionItemUseResult {
  data class Evolved(
    val updatedPokemon: OwnedPokemon,
    val targetSpecies: PokemonSpecies,
    val autoLearnedMoves: List<PokemonMove>,
    val newlyQueuedMoves: List<PokemonMove>,
    val achievements: List<Achievement>,
  ) : EvolutionItemUseResult

  data class NeedsBranchChoice(
    val pokemon: OwnedPokemon,
    val options: List<EvolutionRequirement>,
    val itemId: String,
  ) : EvolutionItemUseResult

  data class Rejected(val message: String) : EvolutionItemUseResult
}

sealed interface PotionHealResult {
  data class Healed(val pokemonName: String, val currentHp: Int, val maxHp: Int) : PotionHealResult

  data class AlreadyFull(val pokemonName: String) : PotionHealResult

  data object Unavailable : PotionHealResult
}
