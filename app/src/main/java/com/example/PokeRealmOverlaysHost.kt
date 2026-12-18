package com.example

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.Composable
import com.example.domain.model.AuthSessionState
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.TrainerProfile
import com.example.feature.auth.AuthUiState
import com.example.feature.auth.AuthViewModel
import com.example.feature.profile.DeleteAccountConfirmationDialog
import com.example.feature.profile.LogoutConfirmationDialog
import com.example.ui.components.PokemonTransferFlowDialog
import com.example.ui.screens.AdventureModalsHost
import com.example.ui.screens.GameModalsHost
import com.example.ui.screens.PvpBattleScreen
import com.example.ui.viewmodel.ActiveModal
import com.example.ui.viewmodel.AdventureDialog
import com.example.ui.viewmodel.AdventureViewModel
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.PokemonTransferUiState
import com.example.ui.viewmodel.PvpBattleViewModel
import com.example.ui.viewmodel.PvpUiState

@Composable
internal fun PokeRealmOverlaysHost(
  context: Context,
  activity: Activity?,
  viewModel: GameViewModel,
  adventureViewModel: AdventureViewModel,
  authViewModel: AuthViewModel,
  pvpBattleViewModel: PvpBattleViewModel,
  sessionState: AuthSessionState,
  authUiState: AuthUiState,
  authenticatedUid: String?,
  trainerProfile: TrainerProfile?,
  party: List<OwnedPokemon>,
  activeModal: ActiveModal?,
  activeAdvDialog: AdventureDialog?,
  transferUiState: PokemonTransferUiState?,
  pvpUiState: PvpUiState,
  immersiveMode: Boolean,
  showLogoutConfirm: Boolean,
  showDeleteAccountConfirm: Boolean,
  showPvpBattle: Boolean,
  onDismissLogoutConfirm: () -> Unit,
  onDismissDeleteConfirm: () -> Unit,
  onClosePvpBattle: () -> Unit,
) {
  GameModalsHost(
    modal = activeModal,
    onDismiss = viewModel::dismissModal,
    onConfirmExit = {
      viewModel.saveGameManually()
      viewModel.dismissModal()
      activity?.finish()
    },
    onConfirmRunBattle = viewModel::attemptRunBattle,
    onConfirmResetAdventure = viewModel::confirmResetAdventureForStarter,
    onReplaceMove = viewModel::confirmMoveReplacement,
    onDeclineMove = viewModel::declineMoveLearn,
    onSelectEvolutionTarget = viewModel::confirmEvolutionChoice,
  )

  AdventureModalsHost(
    dialog = activeAdvDialog,
    trainerBadges = trainerProfile?.badges ?: 0,
    onDismiss = adventureViewModel::dismissDialog,
    onAcceptQuest = adventureViewModel::acceptQuestFromNpc,
    onClaimQuest = adventureViewModel::claimQuestReward,
    onSolvePuzzle = adventureViewModel::confirmSolvePuzzle,
    onChallengeLegendary = adventureViewModel::confirmChallengeLegendary,
    onChallengeNpcTrainer = adventureViewModel::challengeNpcTrainer,
  )

  transferUiState?.let { state ->
    PokemonTransferFlowDialog(
      state = state,
      onSelectRecipient = viewModel::selectTransferRecipient,
      onConfirmTransfer = viewModel::confirmTransferPokemon,
      onDismiss = viewModel::dismissTransferModal,
    )
  }

  if (showLogoutConfirm) {
    LogoutConfirmationDialog(
      isGuest = sessionState is AuthSessionState.Guest,
      onConfirm = {
        onDismissLogoutConfirm()
        authViewModel.signOut()
      },
      onDismiss = onDismissLogoutConfirm,
    )
  }

  if (showDeleteAccountConfirm) {
    DeleteAccountConfirmationDialog(
      onConfirm = {
        onDismissDeleteConfirm()
        authViewModel.deleteAccount(context)
      },
      onDismiss = onDismissDeleteConfirm,
    )
  }

  if (showPvpBattle) {
    val currentTrainerName = trainerProfile?.name?.takeIf { it.isNotBlank() } ?: "Trainer"
    PvpBattleScreen(
      uiState = pvpUiState,
      currentUid = authenticatedUid,
      isAuthBusy = authUiState.isBusy,
      trainerName = currentTrainerName,
      party = party,
      onSignInWithGoogle = { authViewModel.signInWithGoogle(context) },
      onJoinCodeChanged = pvpBattleViewModel::onJoinCodeChanged,
      onCreateRoom = { pvpBattleViewModel.createRoom(currentTrainerName, party) },
      onJoinRoom = { pvpBattleViewModel.joinRoom(currentTrainerName, party) },
      onSubmitMove = pvpBattleViewModel::submitMove,
      onSubmitSwitch = pvpBattleViewModel::submitSwitch,
      onCancelWaitingRoom = pvpBattleViewModel::cancelWaitingRoom,
      onForfeitBattle = pvpBattleViewModel::forfeitBattle,
      onLeaveRoomToLobby = pvpBattleViewModel::leaveRoomLocally,
      onClearError = pvpBattleViewModel::clearError,
      restoreImmersiveOnExit = immersiveMode,
      onClose = {
        pvpBattleViewModel.leaveRoomLocally()
        onClosePvpBattle()
      },
    )
  }
}
