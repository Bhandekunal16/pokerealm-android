package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.battle.PvpBattleRoom
import com.example.domain.battle.PvpBattleStatus
import com.example.domain.battle.PvpPokemonSlot
import com.example.ui.components.PokemonArtwork
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.OverworldControlSurface
import com.example.ui.theme.PvpStageSkyHorizon
import com.example.ui.theme.PvpStageSkyTop
import com.example.ui.theme.PvpStageTurfBottom
import com.example.ui.theme.PvpStageTurfTop
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.SoftLightText
import kotlin.math.roundToInt

@Composable
internal fun PvpTopHudBar(
  room: PvpBattleRoom,
  onRequestForfeit: () -> Unit,
  onBackToLobby: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Surface(
      shape = RoundedCornerShape(50),
      color = Color.White.copy(alpha = 0.12f),
    ) {
      Text(
        text = "ROOM ${room.roomCode}",
        style =
          MaterialTheme.typography.labelSmall.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
          ),
        color = GoldenCompass,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      )
    }
    Surface(
      shape = RoundedCornerShape(50),
      color = SapphireSky.copy(alpha = 0.25f),
    ) {
      Text(
        text =
          when (room.status) {
            PvpBattleStatus.ACTIVE -> "TURN ${room.turnNumber}"
            PvpBattleStatus.FINISHED -> "MATCH COMPLETE"
            PvpBattleStatus.CANCELLED -> "CANCELLED"
            PvpBattleStatus.WAITING -> "WAITING"
          },
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
      )
    }
    IconButton(
      onClick = {
        if (room.status == PvpBattleStatus.ACTIVE) onRequestForfeit() else onBackToLobby()
      },
      modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("pvp_arena_exit_button"),
    ) {
      Icon(
        imageVector =
          if (room.status == PvpBattleStatus.ACTIVE) Icons.Filled.Flag else Icons.Filled.Close,
        contentDescription =
          if (room.status == PvpBattleStatus.ACTIVE) "Forfeit match" else "Leave room",
        tint = Color.White,
      )
    }
  }
}

@Composable
internal fun PvpArenaErrorBanner(
  errorMessage: String,
  onClearError: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.errorContainer,
    shape = RoundedCornerShape(10.dp),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = errorMessage,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.weight(1f),
      )
      IconButton(
        onClick = onClearError,
        modifier = Modifier.size(48.dp).testTag("pvp_arena_dismiss_error_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Close,
          contentDescription = "Dismiss",
          tint = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
internal fun PvpBattleStage(
  room: PvpBattleRoom,
  currentUid: String,
  myTeam: List<PvpPokemonSlot>,
  oppTeam: List<PvpPokemonSlot>,
  myActive: PvpPokemonSlot?,
  oppActive: PvpPokemonSlot?,
  myShakeX: State<Float>,
  oppShakeX: State<Float>,
  myPopupText: String?,
  oppPopupText: String?,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(
    modifier =
      modifier
        .clip(RoundedCornerShape(22.dp))
        .background(
          Brush.verticalGradient(
            0.0f to PvpStageSkyTop,
            0.44f to PvpStageSkyHorizon,
            0.52f to PvpStageTurfTop,
            1.0f to PvpStageTurfBottom,
          )
        )
  ) {
    val isCompactStage = maxHeight < 300.dp
    val oppSpriteSize = if (isCompactStage) 88.dp else 112.dp
    val playerSpriteSize = if (isCompactStage) 96.dp else 122.dp
    val innerArrangement = if (maxHeight < 330.dp) Arrangement.SpaceBetween else Arrangement.SpaceEvenly

    Box(
      modifier =
        Modifier.align(Alignment.Center)
          .fillMaxWidth()
          .height(2.dp)
          .background(Color.White.copy(alpha = 0.09f))
    )

    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = if (isCompactStage) 10.dp else 14.dp),
      verticalArrangement = innerArrangement,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        if (oppActive != null) {
          PvpStatusPlate(
            trainerLabel = room.opponentName(currentUid).ifBlank { "Opponent" },
            slot = oppActive,
            team = oppTeam,
            showNumericHp = false,
            modifier = Modifier.weight(1f).padding(end = 10.dp),
          )
        }
        PvpCombatantSprite(
          slot = oppActive,
          spriteSize = oppSpriteSize,
          shakeOffsetX = oppShakeX,
          popupText = oppPopupText,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        PvpCombatantSprite(
          slot = myActive,
          spriteSize = playerSpriteSize,
          shakeOffsetX = myShakeX,
          popupText = myPopupText,
        )
        if (myActive != null) {
          PvpStatusPlate(
            trainerLabel = room.myName(currentUid).ifBlank { "You" },
            slot = myActive,
            team = myTeam,
            showNumericHp = true,
            modifier = Modifier.weight(1f).padding(start = 10.dp),
          )
        }
      }
    }
  }
}

@Composable
internal fun PvpCombatantSprite(
  slot: PvpPokemonSlot?,
  spriteSize: Dp,
  shakeOffsetX: State<Float>,
  popupText: String?,
) {
  val frameSize = spriteSize + 14.dp
  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier.size(frameSize),
  ) {
    Box(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .size(width = frameSize, height = frameSize * 0.30f)
          .clip(CircleShape)
          .background(
            Brush.radialGradient(
              listOf(EmeraldMeadow.copy(alpha = 0.24f), Color.Transparent)
            )
          )
    )
    Box(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .padding(bottom = 3.dp)
          .size(width = spriteSize * 0.88f, height = spriteSize * 0.20f)
          .clip(CircleShape)
          .background(Color.Black.copy(alpha = 0.36f))
    )
    if (slot != null) {
      PokemonArtwork(
        imageUrl = slot.artworkUrl.ifBlank { slot.spriteUrl },
        name = slot.displayName,
        primaryType = slot.primaryType,
        size = spriteSize,
        modifier =
          Modifier.offset { IntOffset(shakeOffsetX.value.roundToInt(), 0) }
            .alpha(if (slot.isFainted) 0.25f else 1f),
      )
    }
    AnimatedVisibility(
      visible = popupText != null,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.TopCenter),
    ) {
      Surface(color = CrimsonOrb, shape = RoundedCornerShape(50), shadowElevation = 3.dp) {
        Text(
          text = popupText.orEmpty(),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Black,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
      }
    }
  }
}

@Composable
internal fun PvpBattleInfoPanel(
  battleLog: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = OverworldControlSurface.copy(alpha = 0.94f),
    border = BorderStroke(1.dp, SapphireSky.copy(alpha = 0.28f)),
    modifier =
      modifier
        .heightIn(min = 50.dp, max = 72.dp)
        .testTag("pvp_battle_log"),
  ) {
    val logScroll = rememberScrollState()
    LaunchedEffect(battleLog) {
      logScroll.animateScrollTo(logScroll.maxValue)
    }
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.padding(vertical = 8.dp)
            .width(3.dp)
            .height(26.dp)
            .clip(RoundedCornerShape(50))
            .background(GoldenCompass)
      )
      Box(
        modifier =
          Modifier.weight(1f)
            .verticalScroll(logScroll)
            .padding(vertical = 8.dp),
      ) {
        Text(
          text = battleLog.ifBlank { "Choose your action!" },
          style = MaterialTheme.typography.bodySmall,
          color = SoftLightText,
          lineHeight = 17.sp,
        )
      }
    }
  }
}
