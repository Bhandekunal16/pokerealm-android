package com.example.domain.progression

import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies

data class PendingMovePrompt(
  val pokemonUid: Long,
  val pokemonName: String,
  val currentMoves: List<PokemonMove>,
  val newMove: PokemonMove,
)

data class MoveLearnProgress(
  val updatedPokemon: OwnedPokemon,
  val autoLearnedMoves: List<PokemonMove> = emptyList(),
  val newlyQueuedMoves: List<PokemonMove> = emptyList(),
)

object MoveLearningEngine {
  const val MAX_MOVE_SLOTS = 4

  private fun normalizeKey(moveName: String): String = moveName.trim().lowercase()

  /**
   * Resolves up to 4 initial moves known by [species] at [level] based on each move's learnLevel.
   * Falls back to safe baseline moves if a partial catalog species lacks moves.
   */
  fun movesForLevel(species: PokemonSpecies, level: Int): List<PokemonMove> {
    if (species.learnableMoves.isEmpty()) {
      return PlayablePokemonMapper.playableMovesFallback(species)
    }
    val safeLevel = level.coerceIn(1, 100)
    val sortedAll =
      species.learnableMoves
        .distinctBy { normalizeKey(it.name) }
        .sortedWith(compareBy<PokemonMove> { it.learnLevel }.thenBy { it.name })

    val unlockedAtLevel = sortedAll.filter { it.learnLevel <= safeLevel }
    val selected =
      if (unlockedAtLevel.isNotEmpty()) {
        unlockedAtLevel.takeLast(MAX_MOVE_SLOTS)
      } else {
        listOf(sortedAll.first())
      }
    return selected.map { PlayablePokemonMapper.normalizeMoveMetadata(it) }
  }

  /**
   * Computes newly unlocked moves across levels `(previousLevel + 1)..newLevel`.
   * Automatically fills open move slots up to 4 and queues overflow moves into [OwnedPokemon.pendingMoves].
   */
  fun processLevelProgression(
    pokemon: OwnedPokemon,
    species: PokemonSpecies,
    previousLevel: Int,
    newLevel: Int,
  ): MoveLearnProgress {
    if (newLevel <= previousLevel) {
      return MoveLearnProgress(updatedPokemon = pokemon)
    }
    val candidates =
      species.learnableMoves
        .filter { it.learnLevel in (previousLevel + 1)..newLevel }
        .sortedWith(compareBy<PokemonMove> { it.learnLevel }.thenBy { it.name })
    return applyCandidateMoves(pokemon, candidates)
  }

  /**
   * Computes newly available moves upon evolution into [evolvedSpecies] at [pokemon.level],
   * preserving existing known moves and their current/max PP.
   */
  fun processEvolutionMoves(
    pokemon: OwnedPokemon,
    evolvedSpecies: PokemonSpecies,
  ): MoveLearnProgress {
    val safeLevel = pokemon.level.coerceIn(1, 100)
    val candidates =
      evolvedSpecies.learnableMoves
        .filter { it.learnLevel <= safeLevel }
        .sortedWith(compareBy<PokemonMove> { it.learnLevel }.thenBy { it.name })
    return applyCandidateMoves(pokemon, candidates)
  }

  private fun applyCandidateMoves(
    pokemon: OwnedPokemon,
    candidates: List<PokemonMove>,
  ): MoveLearnProgress {
    if (candidates.isEmpty()) return MoveLearnProgress(updatedPokemon = pokemon)

    val currentMoves = pokemon.moves.take(MAX_MOVE_SLOTS).toMutableList()
    val pendingQueue = pokemon.pendingMoves.toMutableList()
    val knownKeys = currentMoves.map { normalizeKey(it.name) }.toMutableSet()
    val queuedKeys = pendingQueue.map { normalizeKey(it.name) }.toMutableSet()

    val autoLearned = mutableListOf<PokemonMove>()
    val newlyQueued = mutableListOf<PokemonMove>()

    for (rawMove in candidates) {
      val key = normalizeKey(rawMove.name)
      if (key.isBlank() || key in knownKeys || key in queuedKeys) continue

      val normalized =
        PlayablePokemonMapper.normalizeMoveMetadata(
          rawMove.copy(currentPp = rawMove.maxPp.coerceAtLeast(1))
        )
      if (currentMoves.size < MAX_MOVE_SLOTS) {
        currentMoves.add(normalized)
        knownKeys.add(key)
        autoLearned.add(normalized)
      } else {
        pendingQueue.add(normalized)
        queuedKeys.add(key)
        newlyQueued.add(normalized)
      }
    }

    val updatedPokemon =
      pokemon.copy(
        moves = currentMoves,
        pendingMoves = pendingQueue,
      )
    return MoveLearnProgress(
      updatedPokemon = updatedPokemon,
      autoLearnedMoves = autoLearned,
      newlyQueuedMoves = newlyQueued,
    )
  }

  /**
   * Replaces move at [slotIndex] with [newMove], preserving all unreplaced moves and their current/max PP.
   */
  fun replaceMove(
    pokemon: OwnedPokemon,
    slotIndex: Int,
    newMove: PokemonMove,
  ): OwnedPokemon? {
    if (slotIndex !in pokemon.moves.indices) return null
    val newKey = normalizeKey(newMove.name)
    if (newKey.isBlank()) return null

    val duplicateElsewhere =
      pokemon.moves.withIndex().any { (idx, existing) ->
        idx != slotIndex && normalizeKey(existing.name) == newKey
      }
    if (duplicateElsewhere) return null

    val normalizedNew =
      PlayablePokemonMapper.normalizeMoveMetadata(
        newMove.copy(currentPp = newMove.maxPp.coerceAtLeast(1))
      )
    val updatedMoves =
      pokemon.moves.mapIndexed { idx, existing ->
        if (idx == slotIndex) normalizedNew else existing
      }
    val remainingPending =
      pokemon.pendingMoves.filterNot { normalizeKey(it.name) == newKey }

    return pokemon.copy(
      moves = updatedMoves,
      pendingMoves = remainingPending,
    )
  }

  /**
   * Declines learning [moveName], preserving all currently known moves and their current/max PP.
   */
  fun declinePendingMove(
    pokemon: OwnedPokemon,
    moveName: String,
  ): OwnedPokemon {
    val dropKey = normalizeKey(moveName)
    return pokemon.copy(
      pendingMoves = pokemon.pendingMoves.filterNot { normalizeKey(it.name) == dropKey }
    )
  }
}
