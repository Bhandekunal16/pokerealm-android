package com.example.domain.usecase

import com.example.domain.model.Achievement
import com.example.domain.model.EvolutionRequirement
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies

/**
 * Configurable reward parameters for transferring duplicate Pokémon to the Professor.
 */
data class TransferRewardConfig(
  val xpPerLevel: Int = 25,
  val minXpReward: Int = 25,
)

/**
 * Calculates the duplicate bonus XP awarded when transferring a Pokémon of [level].
 * Default formula: `level * 25` (e.g., Lv.5 -> 125 XP, Lv.10 -> 250 XP, Lv.20 -> 500 XP).
 */
class CalculateTransferRewardUseCase(
  val config: TransferRewardConfig = TransferRewardConfig(),
) {
  operator fun invoke(transferredLevel: Int): Int {
    val safeLevel = transferredLevel.coerceAtLeast(1)
    return (safeLevel * config.xpPerLevel).coerceAtLeast(config.minXpReward)
  }

  operator fun invoke(pokemon: OwnedPokemon): Int = invoke(pokemon.level)
}

/**
 * Searches the player's entire owned collection (both Active Party and PC Storage)
 * for other Pokémon matching the same [OwnedPokemon.speciesId] (ignoring nicknames).
 * Never returns the Pokémon currently being transferred as its own duplicate.
 */
class FindDuplicateSpeciesUseCase {
  operator fun invoke(
    target: OwnedPokemon,
    allOwned: List<OwnedPokemon>,
  ): List<OwnedPokemon> =
    allOwned
      .filter { candidate ->
        candidate.uid != target.uid && candidate.speciesId == target.speciesId
      }
      .sortedWith(
        compareByDescending<OwnedPokemon> { it.isInParty }
          .thenByDescending { it.level }
          .thenBy { it.uid },
      )
}

/**
 * Outcome of validating whether a Pokémon can safely be transferred.
 */
sealed interface TransferValidationResult {
  data object Allowed : TransferValidationResult

  data class Blocked(val reason: String) : TransferValidationResult
}

/**
 * Validates game safety rules prior to transferring a Pokémon:
 * - Blocks transfers during an active battle.
 * - Requires at least 1 Pokémon remaining in the total collection & Active Party.
 * - Prevents transferring the last usable (non-fainted) Pokémon in the Active Party.
 * - Prevents selecting the transferred Pokémon itself or a mismatched species as XP recipient.
 */
fun validatePokemonTransfer(
  target: OwnedPokemon?,
  allOwned: List<OwnedPokemon>,
  recipientUid: Long? = null,
  isInActiveBattle: Boolean = false,
): TransferValidationResult {
  if (isInActiveBattle) {
    return TransferValidationResult.Blocked("You cannot transfer Pokémon during an active battle.")
  }
  if (target == null) {
    return TransferValidationResult.Blocked("This Pokémon is no longer in your collection.")
  }
  if (allOwned.size <= 1) {
    return TransferValidationResult.Blocked("You must keep at least 1 Pokémon in your collection.")
  }
  if (target.isInParty) {
    val party = allOwned.filter { it.isInParty }
    if (party.size <= 1) {
      return TransferValidationResult.Blocked("You must keep at least 1 Pokémon in your active party.")
    }
    val remainingUsableInParty = party.count { it.uid != target.uid && !it.isFainted }
    if (!target.isFainted && remainingUsableInParty == 0) {
      return TransferValidationResult.Blocked(
        "You cannot transfer your last usable Pokémon in the party. Heal or add another companion first.",
      )
    }
  } else {
    val remainingUsableTotal = allOwned.count { it.uid != target.uid && !it.isFainted }
    if (!target.isFainted && remainingUsableTotal == 0) {
      return TransferValidationResult.Blocked("You cannot transfer your last usable Pokémon.")
    }
  }
  if (recipientUid != null) {
    if (recipientUid == target.uid) {
      return TransferValidationResult.Blocked("A Pokémon cannot receive its own transfer XP reward.")
    }
    val recipient = allOwned.firstOrNull { it.uid == recipientUid }
      ?: return TransferValidationResult.Blocked("The selected recipient Pokémon could not be found.")
    if (recipient.speciesId != target.speciesId) {
      return TransferValidationResult.Blocked("Only a Pokémon of the same species can receive duplicate transfer XP.")
    }
  }
  return TransferValidationResult.Allowed
}

/**
 * Result of executing an atomic Pokémon transfer (and optional duplicate XP reward).
 */
sealed interface TransferPokemonResult {
  data class Success(
    val transferredUid: Long,
    val transferredName: String,
    val transferredSpeciesName: String,
    val transferredLevel: Int,
    val transferredArtworkUrl: String,
    val transferredPrimaryType: String,
    val recipientBefore: OwnedPokemon?,
    val recipientAfter: OwnedPokemon?,
    val xpAwarded: Int,
    val evolvedTo: PokemonSpecies? = null,
    val branchingEvolutions: List<EvolutionRequirement> = emptyList(),
    val autoLearnedMoves: List<PokemonMove> = emptyList(),
    val newlyQueuedMoves: List<PokemonMove> = emptyList(),
    val achievements: List<Achievement> = emptyList(),
  ) : TransferPokemonResult {
    val hasDuplicateReward: Boolean
      get() = recipientBefore != null && recipientAfter != null && xpAwarded > 0

    val levelsGained: Int
      get() =
        if (recipientBefore != null && recipientAfter != null) {
          (recipientAfter.level - recipientBefore.level).coerceAtLeast(0)
        } else {
          0
        }
  }

  data class Rejected(val reason: String) : TransferPokemonResult
}

/**
 * Repository contract for executing XP progression and atomic transfer transactions.
 */
interface PokemonTransferGateway {
  suspend fun awardPokemonXp(pokemonUid: Long, gainedExp: Int): OwnedPokemon

  suspend fun transferPokemonAtomically(
    targetUid: Long,
    recipientUid: Long?,
    xpRewardIfDuplicate: Int,
    isInActiveBattle: Boolean,
  ): TransferPokemonResult
}

/**
 * Clean Architecture wrapper delegating XP grants to the existing progression system.
 */
class AwardPokemonXpUseCase(
  private val gateway: PokemonTransferGateway,
) {
  suspend operator fun invoke(pokemonUid: Long, gainedExp: Int): OwnedPokemon =
    gateway.awardPokemonXp(pokemonUid, gainedExp.coerceAtLeast(0))
}

/**
 * Orchestrates duplicate species transfer reward calculation and atomic database execution.
 */
class TransferPokemonUseCase(
  private val gateway: PokemonTransferGateway,
  private val findDuplicates: FindDuplicateSpeciesUseCase = FindDuplicateSpeciesUseCase(),
  private val calculateReward: CalculateTransferRewardUseCase = CalculateTransferRewardUseCase(),
) {
  fun previewDuplicates(target: OwnedPokemon, allOwned: List<OwnedPokemon>): List<OwnedPokemon> =
    findDuplicates(target, allOwned)

  fun previewXpReward(target: OwnedPokemon): Int = calculateReward(target)

  suspend operator fun invoke(
    targetUid: Long,
    transferredLevel: Int,
    recipientUid: Long?,
    isInActiveBattle: Boolean = false,
  ): TransferPokemonResult {
    val xpReward = calculateReward(transferredLevel)
    return gateway.transferPokemonAtomically(
      targetUid = targetUid,
      recipientUid = recipientUid,
      xpRewardIfDuplicate = xpReward,
      isInActiveBattle = isInActiveBattle,
    )
  }
}
