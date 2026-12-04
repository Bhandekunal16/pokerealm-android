package com.example.domain.progression

import com.example.domain.model.PokemonSpecies
import com.example.domain.model.StarterCatalogConfig

sealed interface StarterSelectionDecision {
  data class Allowed(
    val trainerName: String,
    val species: PokemonSpecies,
  ) : StarterSelectionDecision

  data class BlockedAlreadyStarted(
    val message: String,
  ) : StarterSelectionDecision

  data class InvalidStarter(
    val requestedSpeciesId: Int,
    val message: String,
  ) : StarterSelectionDecision
}

object StarterSelectionEngine {

  fun evaluateInitialSelection(
    hasActiveSave: Boolean,
    starterAlreadyChosen: Boolean,
    explicitResetAuthorized: Boolean,
    rawTrainerName: String,
    starterSpeciesId: Int,
    eligibleStarters: List<PokemonSpecies>,
  ): StarterSelectionDecision {
    if ((hasActiveSave || starterAlreadyChosen) && !explicitResetAuthorized) {
      return StarterSelectionDecision.BlockedAlreadyStarted(
        "You have already chosen a starter for your active save. Start a New Adventure explicitly to reset."
      )
    }

    if (starterSpeciesId !in StarterCatalogConfig.defaultStarterIds) {
      return StarterSelectionDecision.InvalidStarter(
        requestedSpeciesId = starterSpeciesId,
        message = "Selected Pokémon (#$starterSpeciesId) is not an eligible starter.",
      )
    }

    val selected = eligibleStarters.firstOrNull { it.id == starterSpeciesId }
      ?: return StarterSelectionDecision.InvalidStarter(
        requestedSpeciesId = starterSpeciesId,
        message = "Starter species #$starterSpeciesId metadata is unavailable.",
      )

    val sanitizedTrainerName = rawTrainerName.trim().ifBlank { "Ashwin" }.take(24)
    return StarterSelectionDecision.Allowed(
      trainerName = sanitizedTrainerName,
      species = selected,
    )
  }
}
