package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.battle.PvpBattleRoom
import com.example.domain.battle.PvpBattleStatus
import com.example.domain.battle.PvpRoomCodeGenerator
import com.example.domain.model.OwnedPokemon
import com.example.ui.components.PokemonArtwork
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SapphireSky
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
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(
                MidnightBg,
                MaterialTheme.colorScheme.surface,
              )
            )
          )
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
        // Header bar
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
            )
            Text(
              text = "Live Online 1v1 Link Arena",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(Modifier.size(48.dp))
        }

        // Error banner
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

@Composable
private fun PvpSignInGateCard(
  isAuthBusy: Boolean,
  onSignInWithGoogle: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    border = BorderStroke(1.dp, SapphireSky.copy(alpha = 0.4f)),
    modifier = Modifier.fillMaxWidth().testTag("pvp_signin_gate_card"),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = SapphireSky.copy(alpha = 0.16f),
        modifier = Modifier.size(64.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.Groups,
            contentDescription = null,
            tint = SapphireSky,
            modifier = Modifier.size(34.dp),
          )
        }
      }
      Text(
        text = "Sign in to Battle Friends",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
      Text(
        text =
          "2-device battles sync live over Cloud Firestore. Sign in with a Google account on each device, then share a 6-character room code to start a 1v1 match.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Button(
        onClick = onSignInWithGoogle,
        enabled = !isAuthBusy,
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
            .testTag("pvp_google_signin_button"),
      ) {
        if (isAuthBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(Modifier.width(10.dp))
          Text("Signing in…")
        } else {
          Icon(imageVector = Icons.AutoMirrored.Filled.Login, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Continue with Google")
        }
      }
    }
  }
}

@Composable
private fun PvpLobbyContent(
  uiState: PvpUiState,
  trainerName: String,
  party: List<OwnedPokemon>,
  onJoinCodeChanged: (String) -> Unit,
  onCreateRoom: () -> Unit,
  onJoinRoom: () -> Unit,
) {
  val hasParty = party.isNotEmpty()

  // Team preview card
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "$trainerName's Battle Team",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Surface(
          shape = RoundedCornerShape(50),
          color = EmeraldMeadow.copy(alpha = 0.16f),
        ) {
          Text(
            text = "Auto-Healed Copy",
            style = MaterialTheme.typography.labelSmall,
            color = EmeraldMeadow,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
      if (!hasParty) {
        Text(
          text = "Your party is empty. Pick a starter or catch a Pokémon first.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      } else {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(party.take(6), key = { it.uid }) { mon ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHighest,
              modifier = Modifier.width(88.dp),
            ) {
              Column(
                modifier = Modifier.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                PokemonArtwork(
                  imageUrl = mon.artworkUrl.ifBlank { mon.spriteUrl },
                  name = mon.displayName,
                  primaryType = mon.primaryType,
                  size = 48.dp,
                )
                Text(
                  text = mon.displayName,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Lv.${mon.level}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }

  // Host / Create Room card
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Filled.SportsEsports,
          contentDescription = null,
          tint = CrimsonOrb,
          modifier = Modifier.size(26.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column {
          Text(
            text = "Device 1 — Host a Battle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Creates a private 6-character code for your friend.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Button(
        onClick = onCreateRoom,
        enabled = hasParty && !uiState.isBusy,
        colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
            .testTag("pvp_create_room_button"),
      ) {
        if (uiState.isBusy && uiState.busyLabel.contains("Creating", ignoreCase = true)) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = Color.White,
          )
          Spacer(Modifier.width(10.dp))
          Text(uiState.busyLabel)
        } else {
          Icon(imageVector = Icons.Filled.AddCircleOutline, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Create Room", fontWeight = FontWeight.Bold)
        }
      }
    }
  }

  // Guest / Join Room card
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    border = BorderStroke(1.dp, SapphireSky.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Device 2 — Join with Code",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Enter the 6-character room code shown on your friend's phone.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      OutlinedTextField(
        value = uiState.joinCodeInput,
        onValueChange = onJoinCodeChanged,
        label = { Text("Room Code (e.g. K7M4NP)") },
        singleLine = true,
        textStyle =
          MaterialTheme.typography.titleLarge.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 4.sp,
            textAlign = TextAlign.Center,
          ),
        keyboardOptions =
          KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            imeAction = ImeAction.Go,
          ),
        keyboardActions =
          KeyboardActions(
            onGo = {
              if (hasParty && PvpRoomCodeGenerator.isValid(uiState.joinCodeInput)) onJoinRoom()
            }
          ),
        modifier = Modifier.fillMaxWidth().testTag("pvp_join_code_input"),
      )
      Button(
        onClick = onJoinRoom,
        enabled = hasParty && !uiState.isBusy && PvpRoomCodeGenerator.isValid(uiState.joinCodeInput),
        colors = ButtonDefaults.buttonColors(containerColor = SapphireSky),
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
            .testTag("pvp_join_room_button"),
      ) {
        if (uiState.isBusy && uiState.busyLabel.contains("Joining", ignoreCase = true)) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = Color.White,
          )
          Spacer(Modifier.width(10.dp))
          Text(uiState.busyLabel)
        } else {
          Icon(imageVector = Icons.AutoMirrored.Filled.Login, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Join Battle Room", fontWeight = FontWeight.Bold)
        }
      }
    }
  }

  // Fair play tip
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = Icons.Filled.Info,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(18.dp),
    )
    Text(
      text =
        "Use two different Google accounts (one per device). Both teams enter fully healed and single-player progress is never harmed.",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun PvpWaitingRoomCard(
  room: PvpBattleRoom,
  onCancelRoom: () -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  var copied by remember { mutableStateOf(false) }
  val pulseTransition = rememberInfiniteTransition(label = "pvp_wait_pulse")
  val pulseAlpha by
    pulseTransition.animateFloat(
      initialValue = 0.45f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
      label = "pvp_wait_alpha",
    )

  Card(
    shape = RoundedCornerShape(26.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    border = BorderStroke(1.5.dp, GoldenCompass.copy(alpha = 0.6f)),
    modifier = Modifier.fillMaxWidth().testTag("pvp_waiting_room_card"),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text = "ROOM READY — SHARE CODE",
        style = MaterialTheme.typography.labelMedium,
        color = GoldenCompass,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.5.sp,
      )
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = room.roomCode,
          style =
            MaterialTheme.typography.displaySmall.copy(
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Black,
              letterSpacing = 8.sp,
            ),
          textAlign = TextAlign.Center,
          modifier =
            Modifier.fillMaxWidth()
              .padding(vertical = 20.dp)
              .testTag("pvp_room_code_text"),
        )
      }
      Button(
        onClick = {
          clipboard.setText(AnnotatedString(room.roomCode))
          copied = true
        },
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("pvp_copy_code_button"),
      ) {
        Icon(imageVector = Icons.Filled.ContentCopy, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(if (copied) "Code Copied!" else "Copy Room Code")
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.alpha(pulseAlpha),
      ) {
        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        Text(
          text = "Waiting for opponent on Device 2 to join…",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      OutlinedButton(
        onClick = onCancelRoom,
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("pvp_cancel_room_button"),
      ) {
        Text("Cancel Room")
      }
    }
  }
}
