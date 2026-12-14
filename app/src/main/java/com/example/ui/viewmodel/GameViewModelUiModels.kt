package com.example.ui.viewmodel

import com.example.domain.model.BattleOutcome
import com.example.domain.model.EvolutionRequirement
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies
import com.example.domain.usecase.TransferPokemonResult
import com.example.ui.components.NatureBiome

enum class AppStage {
  SPLASH,
  STARTER_SELECT,
  PLAYING,
}

enum class GameTab {
  WORLD,
  PARTY,
  POKEDEX,
  BAG,
  TRAINER,
}

sealed interface ActiveModal {
  data class ShrineHeal(val message: String) : ActiveModal
  data class SignInfo(val title: String, val message: String) : ActiveModal
  data class Evolution(val beforeName: String, val afterSpecies: PokemonSpecies) : ActiveModal
  data class MoveLearnPrompt(
    val pokemonUid: Long,
    val pokemonName: String,
    val currentMoves: List<PokemonMove>,
    val newMove: PokemonMove,
  ) : ActiveModal
  data class EvolutionChoice(
    val pokemonUid: Long,
    val pokemonName: String,
    val options: List<EvolutionRequirement>,
    val consumedItemId: String?,
  ) : ActiveModal
  data object NewAdventureResetConfirm : ActiveModal
  data object ExitConfirm : ActiveModal
  data object BattleRunConfirm : ActiveModal
}

enum class ActiveSubPage {
  SETTINGS,
  STORE,
  HOUSE_INTERIOR,
}

data class HouseInteriorState(
  val title: String,
  val subtitle: String,
  val biome: NatureBiome,
)

sealed interface PokemonTransferUiState {
  data class Confirm(
    val target: OwnedPokemon,
    val duplicates: List<OwnedPokemon>,
    val selectedRecipientUid: Long?,
    val xpReward: Int,
    val isSubmitting: Boolean = false,
  ) : PokemonTransferUiState

  data class Success(
    val result: TransferPokemonResult.Success,
  ) : PokemonTransferUiState
}

sealed interface SyncUiState {
  data object Idle : SyncUiState
  data object Syncing : SyncUiState
  data class Success(val syncedCount: Int) : SyncUiState
  data class Error(val message: String) : SyncUiState
}

data class BattleCompletionEvent(
  val outcome: BattleOutcome,
  val speciesId: Int,
  val isDungeonBoss: Boolean,
  val isLegendaryEncounter: Boolean,
  val adventureLocationId: String,
)
