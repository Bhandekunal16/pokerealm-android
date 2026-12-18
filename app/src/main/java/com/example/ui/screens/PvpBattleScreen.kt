package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.battle.PvpBattleStatus
import com.example.domain.model.OwnedPokemon
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.MidnightBg
import com.example.ui.viewmodel.PvpUiState

@Composable
fun PvpBattleScreen(
  uiState: PvpUiState,
  currentUid: String?,
  isAuthBusy: Boolean,
  trainerName: String,
  party: List<OwnedPokemon>,
  onSignInWithGoogle: () -> Unit,
  onJoinCodeChanged: (String) -> Unit,
  onCreateRoom: () -> Unit,
  onJoinRoom: () -> Unit,
  onSubmitMove: (Int) -> Unit,
  onSubmitSwitch: (Int) -> Unit,
  onCancelWaitingRoom: () -> Unit,
  onForfeitBattle: () -> Unit,
  onLeaveRoomToLobby: () -> Unit,
  onClearError: () -> Unit,
  onClose: () -> Unit,
  restoreImmersiveOnExit: Boolean = false,
) {
  val room = uiState.room
  var showForfeitDialog by remember { mutableStateOf(false) }

  BackHandler {
    when {
      room == null -> onClose()
      room.status == PvpBattleStatus.WAITING -> onCancelWaitingRoom()
      room.status == PvpBattleStatus.ACTIVE -> showForfeitDialog = true
      else -> onLeaveRoomToLobby()
    }
  }

  if (room != null && currentUid != null && room.status != PvpBattleStatus.WAITING) {
    PvpArenaView(
      room = room,
      currentUid = currentUid,
      errorMessage = uiState.errorMessage,
      restoreImmersiveOnExit = restoreImmersiveOnExit,
      onSubmitMove = onSubmitMove,
      onSubmitSwitch = onSubmitSwitch,
      onRequestForfeit = { showForfeitDialog = true },
      onClearError = onClearError,
      onBackToLobby = onLeaveRoomToLobby,
      onExit = {
        onLeaveRoomToLobby()
        onClose()
      },
    )
  } else {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val lobbyBrush =
      if (isDark) {
        Brush.verticalGradient(listOf(MidnightBg, MaterialTheme.colorScheme.surface))
      } else {
        Brush.verticalGradient(
          listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
            MaterialTheme.colorScheme.background,
          )
        )
      }
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(lobbyBrush)
          .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 600.dp)
            .align(Alignment.TopCenter)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          IconButton(
            onClick = {
              if (room?.status == PvpBattleStatus.WAITING) onCancelWaitingRoom() else onClose()
            },
            modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("pvp_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
            )
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "2-Device PvP Battle",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "Live Online 1v1 Link Arena",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(Modifier.size(48.dp))
        }

        uiState.errorMessage?.let { err ->
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("pvp_error_banner"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = onClearError,
                modifier = Modifier.size(48.dp).testTag("pvp_dismiss_error_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Dismiss error",
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }

        when {
          currentUid == null -> {
            PvpSignInGateCard(
              isAuthBusy = isAuthBusy,
              onSignInWithGoogle = onSignInWithGoogle,
            )
          }
          room != null && room.status == PvpBattleStatus.WAITING -> {
            PvpWaitingRoomCard(
              room = room,
              onCancelRoom = onCancelWaitingRoom,
            )
          }
          else -> {
            PvpLobbyContent(
              uiState = uiState,
              trainerName = trainerName,
              party = party,
              onJoinCodeChanged = onJoinCodeChanged,
              onCreateRoom = onCreateRoom,
              onJoinRoom = onJoinRoom,
            )
          }
        }
      }
    }
  }

  if (showForfeitDialog) {
    AlertDialog(
      onDismissRequest = { showForfeitDialog = false },
      title = { Text("Forfeit PvP Battle?") },
      text = {
        Text(
          "Your opponent will be declared the winner. Your single-player party HP and items remain untouched."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showForfeitDialog = false
            onForfeitBattle()
          },
          colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
          modifier =
            Modifier.defaultMinSize(minHeight = 48.dp).testTag("pvp_confirm_forfeit_button"),
        ) {
          Text("Forfeit")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showForfeitDialog = false },
          modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
          Text("Keep Fighting")
        }
      },
    )
  }
}
