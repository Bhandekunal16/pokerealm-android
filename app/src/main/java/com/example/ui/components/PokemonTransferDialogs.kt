package com.example.ui.components

import androidx.compose.runtime.Composable
import com.example.ui.viewmodel.PokemonTransferUiState

/**
 * Host dialog for the two-stage Pokémon Transfer-to-Professor experience:
 * 1. Explicit confirmation + duplicate detection + optional recipient selection (Party & PC Box)
 * 2. Animated transfer success, duplicate XP reward, and level-up notification summary
 */
@Composable
fun PokemonTransferFlowDialog(
  state: PokemonTransferUiState,
  onSelectRecipient: (Long) -> Unit,
  onConfirmTransfer: () -> Unit,
  onDismiss: () -> Unit,
) {
  when (state) {
    is PokemonTransferUiState.Confirm ->
      TransferConfirmationDialog(
        state = state,
        onSelectRecipient = onSelectRecipient,
        onConfirmTransfer = onConfirmTransfer,
        onDismiss = onDismiss,
      )
    is PokemonTransferUiState.Success ->
      TransferSuccessDialog(
        result = state.result,
        onDismiss = onDismiss,
      )
  }
}
