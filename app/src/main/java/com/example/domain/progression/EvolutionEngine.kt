package com.example.domain.progression

import com.example.domain.battle.StatusCondition
import com.example.domain.model.EvolutionRequirement
import com.example.domain.model.EvolutionTrigger
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies

data class EvolutionExecutionResult(
  val evolvedPokemon: OwnedPokemon,
  val targetSpecies: PokemonSpecies,
  val autoLearnedMoves: List<PokemonMove>,
  val newlyQueuedMoves: List<PokemonMove>,
)

object EvolutionEngine {
  const val DEFAULT_FRIENDSHIP = 70
  const val HIGH_FRIENDSHIP_THRESHOLD = 160
  const val MAX_FRIENDSHIP = 255

  /**
   * Returns all evolution requirements satisfied automatically on level-up or via high friendship.
   * Multiple results indicate a branching evolution choice (e.g., Eevee -> Espeon vs Umbreon).
   */
  fun eligibleLevelOrFriendshipEvolutions(
    pokemon: OwnedPokemon,
    species: PokemonSpecies,
    allowLevelUp: Boolean = true,
    allowFriendship: Boolean = true,
  ): List<EvolutionRequirement> {
    return species.resolvedEvolutions.filter { req ->
      when (req.trigger) {
        EvolutionTrigger.LEVEL_UP ->
          allowLevelUp && pokemon.level >= (req.minLevel ?: Int.MAX_VALUE)
        EvolutionTrigger.FRIENDSHIP -> {
          val threshold = req.minFriendship ?: HIGH_FRIENDSHIP_THRESHOLD
          val levelOk = req.minLevel?.let { pokemon.level >= it } ?: true
          allowFriendship && levelOk && pokemon.friendship >= threshold
        }
        EvolutionTrigger.USE_ITEM,
        EvolutionTrigger.TRADE -> false
      }
    }
  }

  /**
   * Returns all evolutions triggered when using [itemId] (Evolution Stone or Linking Cord).
   */
  fun eligibleItemEvolutions(
    pokemon: OwnedPokemon,
    species: PokemonSpecies,
    itemId: String,
  ): List<EvolutionRequirement> {
    val normalizedItem = itemId.trim().lowercase()
    return species.resolvedEvolutions.filter { req ->
      when (req.trigger) {
        EvolutionTrigger.USE_ITEM ->
          req.itemId.equals(normalizedItem, ignoreCase = true) &&
            (req.minLevel?.let { pokemon.level >= it } ?: true)
        EvolutionTrigger.TRADE ->
          normalizedItem == "linking_cord" ||
            (!req.itemId.isNullOrBlank() && req.itemId.equals(normalizedItem, ignoreCase = true))
        EvolutionTrigger.LEVEL_UP,
        EvolutionTrigger.FRIENDSHIP -> false
      }
    }
  }

  fun isReadyToEvolveManually(
    pokemon: OwnedPokemon,
    species: PokemonSpecies,
    inventoryItemIds: Set<String>,
  ): List<EvolutionRequirement> {
    val passive = eligibleLevelOrFriendshipEvolutions(pokemon, species)
    val itemDriven =
      inventoryItemIds.flatMap { itemId ->
        eligibleItemEvolutions(pokemon, species, itemId)
      }
    return (passive + itemDriven).distinctBy { it.targetSpeciesId }
  }

  /**
   * Applies evolution to [nextSpecies], recalculating all 6 stats, preserving existing known moves
   * and PP, and merging/queuing any newly eligible moves for the evolved species.
   */
  fun applyEvolution(
    pokemon: OwnedPokemon,
    nextSpecies: PokemonSpecies,
  ): EvolutionExecutionResult {
    val newMaxHp =
      PlayablePokemonMapper.calcStat(PlayablePokemonMapper.baseHp(nextSpecies), pokemon.level, isHp = true)
    val hpGain = (newMaxHp - pokemon.maxHp).coerceAtLeast(0)
    val newCurrentHp =
      if (pokemon.isFainted) 0 else (pokemon.currentHp + hpGain).coerceIn(1, newMaxHp)

    val evolvedBase =
      pokemon.copy(
        speciesId = nextSpecies.id,
        speciesName = nextSpecies.name,
        primaryType = PlayablePokemonMapper.primaryType(nextSpecies),
        secondaryType = nextSpecies.secondaryType,
        spriteUrl = nextSpecies.spriteUrl ?: nextSpecies.resolvedArtworkUrl,
        artworkUrl = nextSpecies.resolvedArtworkUrl,
        abilityName = PlayablePokemonMapper.abilityName(nextSpecies),
        maxHp = newMaxHp,
        currentHp = newCurrentHp,
        attack = PlayablePokemonMapper.calcStat(PlayablePokemonMapper.baseAttack(nextSpecies), pokemon.level, isHp = false),
        defense = PlayablePokemonMapper.calcStat(PlayablePokemonMapper.baseDefense(nextSpecies), pokemon.level, isHp = false),
        specialAttack = PlayablePokemonMapper.calcStat(PlayablePokemonMapper.baseSpecialAttack(nextSpecies), pokemon.level, isHp = false),
        specialDefense = PlayablePokemonMapper.calcStat(PlayablePokemonMapper.baseSpecialDefense(nextSpecies), pokemon.level, isHp = false),
        speed = PlayablePokemonMapper.calcStat(PlayablePokemonMapper.baseSpeed(nextSpecies), pokemon.level, isHp = false),
        statusCondition = StatusCondition.NONE,
        friendship = (pokemon.friendship + 5).coerceIn(0, MAX_FRIENDSHIP),
      )

    val moveProgress = MoveLearningEngine.processEvolutionMoves(evolvedBase, nextSpecies)
    return EvolutionExecutionResult(
      evolvedPokemon = moveProgress.updatedPokemon,
      targetSpecies = nextSpecies,
      autoLearnedMoves = moveProgress.autoLearnedMoves,
      newlyQueuedMoves = moveProgress.newlyQueuedMoves,
    )
  }
}
