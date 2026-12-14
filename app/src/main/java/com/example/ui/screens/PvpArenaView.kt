package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.ViewTreeObserver
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.domain.battle.PvpBattleRoom
import com.example.domain.battle.PvpBattleStatus
import com.example.domain.battle.PvpPokemonSlot
import com.example.ui.components.PokemonArtwork
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.OverworldControlSurface
import com.example.ui.theme.PvpArenaBgBottom
import com.example.ui.theme.PvpArenaBgMid
import com.example.ui.theme.PvpArenaBgTop
import com.example.ui.theme.PvpStageSkyHorizon
import com.example.ui.theme.PvpStageSkyTop
import com.example.ui.theme.PvpStageTurfBottom
import com.example.ui.theme.PvpStageTurfTop
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.SoftLightText
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private enum class PvpSubMenu {
  MAIN,
  FIGHT,
  POKEMON,
}

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

@Composable
internal fun PvpArenaView(
  room: PvpBattleRoom,
  currentUid: String,
  errorMessage: String?,
  restoreImmersiveOnExit: Boolean = false,
  onSubmitMove: (Int) -> Unit,
  onSubmitSwitch: (Int) -> Unit,
  onRequestForfeit: () -> Unit,
  onClearError: () -> Unit,
  onBackToLobby: () -> Unit,
  onExit: () -> Unit,
) {
  val view = LocalView.current
  DisposableEffect(view, restoreImmersiveOnExit) {
    val window = view.context.findActivity()?.window
    val controller = window?.let { WindowCompat.getInsetsController(it, view) }
    val previousLightStatus = controller?.isAppearanceLightStatusBars
    val previousLightNav = controller?.isAppearanceLightNavigationBars

    fun applyImmersiveMode() {
      controller?.apply {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        isAppearanceLightStatusBars = false
        isAppearanceLightNavigationBars = false
        hide(WindowInsetsCompat.Type.systemBars())
      }
    }

    applyImmersiveMode()
    val focusListener =
      ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
        if (hasFocus) {
          applyImmersiveMode()
        }
      }
    if (view.viewTreeObserver.isAlive) {
      view.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
    }

    onDispose {
      if (view.viewTreeObserver.isAlive) {
        view.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
      }
      if (controller != null) {
        if (previousLightStatus != null) {
          controller.isAppearanceLightStatusBars = previousLightStatus
        }
        if (previousLightNav != null) {
          controller.isAppearanceLightNavigationBars = previousLightNav
        }
        controller.systemBarsBehavior =
          WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (restoreImmersiveOnExit) {
          controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
          controller.show(WindowInsetsCompat.Type.systemBars())
        }
      }
    }
  }

  val isHost = room.isHost(currentUid)
  val myTeam = room.myTeam(currentUid)
  val oppTeam = room.opponentTeam(currentUid)
  val myActiveIdx = room.myActiveIndex(currentUid)
  val oppActiveIdx = room.opponentActiveIndex(currentUid)
  val myActive = myTeam.getOrNull(myActiveIdx)
  val oppActive = oppTeam.getOrNull(oppActiveIdx)
  val myAction = room.myAction(currentUid)
  val iNeedSwitch = room.iNeedSwitch(currentUid)
  val oppNeedsSwitch = room.opponentNeedsSwitch(currentUid)

  var subMenu by remember { mutableStateOf(PvpSubMenu.MAIN) }
  var lastAnimatedTurn by remember { mutableIntStateOf(0) }
  var myPopupText by remember { mutableStateOf<String?>(null) }
  var oppPopupText by remember { mutableStateOf<String?>(null) }
  val myShakeX = remember { Animatable(0f) }
  val oppShakeX = remember { Animatable(0f) }

  LaunchedEffect(room.turnNumber, iNeedSwitch) {
    subMenu = if (iNeedSwitch) PvpSubMenu.POKEMON else PvpSubMenu.MAIN
  }

  LaunchedEffect(room.lastTurnSummary?.turn) {
    val summary = room.lastTurnSummary ?: return@LaunchedEffect
    if (summary.turn <= 0 || summary.turn == lastAnimatedTurn) return@LaunchedEffect
    lastAnimatedTurn = summary.turn

    val dmgToMe = if (isHost) summary.damageToHost else summary.damageToGuest
    val dmgToOpp = if (isHost) summary.damageToGuest else summary.damageToHost
    val iCritted = if (isHost) summary.hostCrit else summary.guestCrit
    val oppCritted = if (isHost) summary.guestCrit else summary.hostCrit

    if (dmgToOpp > 0) {
      oppPopupText = if (iCritted) "-$dmgToOpp CRIT!" else "-$dmgToOpp"
      repeat(4) { step ->
        oppShakeX.animateTo(if (step % 2 == 0) 14f else -14f, tween(45))
      }
      oppShakeX.animateTo(0f, tween(45))
    }
    if (dmgToMe > 0) {
      myPopupText = if (oppCritted) "-$dmgToMe CRIT!" else "-$dmgToMe"
      repeat(4) { step ->
        myShakeX.animateTo(if (step % 2 == 0) -14f else 14f, tween(45))
      }
      myShakeX.animateTo(0f, tween(45))
    }
    if (dmgToOpp > 0 || dmgToMe > 0) {
      delay(1350)
      oppPopupText = null
      myPopupText = null
    }
  }

  BoxWithConstraints(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(PvpArenaBgTop, PvpArenaBgMid, PvpArenaBgBottom)
          )
        ),
  ) {
    val viewportHeight = maxHeight
    val fontScale = LocalDensity.current.fontScale
    val needsOuterScroll = viewportHeight < 580.dp || (viewportHeight < 700.dp && fontScale > 1.15f)
    val outerScrollState = rememberScrollState()

    Column(
      modifier =
        Modifier.fillMaxSize()
          .then(if (needsOuterScroll) Modifier.verticalScroll(outerScrollState) else Modifier),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier =
          Modifier.widthIn(max = 620.dp)
            .fillMaxWidth()
            .then(
              if (needsOuterScroll) Modifier.heightIn(min = viewportHeight)
              else Modifier.height(viewportHeight)
            )
      ) {
        PvpTopHudBar(
          room = room,
          onRequestForfeit = onRequestForfeit,
          onBackToLobby = onBackToLobby,
          modifier =
            Modifier.fillMaxWidth()
              .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
              )
              .padding(horizontal = 12.dp, vertical = 4.dp),
        )

        errorMessage?.let { err ->
          PvpArenaErrorBanner(
            errorMessage = err,
            onClearError = onClearError,
            modifier =
              Modifier.fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 12.dp, vertical = 2.dp),
          )
        }

        PvpBattleStage(
          room = room,
          currentUid = currentUid,
          myTeam = myTeam,
          oppTeam = oppTeam,
          myActive = myActive,
          oppActive = oppActive,
          myShakeX = myShakeX.value,
          oppShakeX = oppShakeX.value,
          myPopupText = myPopupText,
          oppPopupText = oppPopupText,
          modifier =
            Modifier.fillMaxWidth()
              .then(if (needsOuterScroll) Modifier.height(240.dp) else Modifier.weight(1f))
              .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
              .padding(horizontal = 12.dp, vertical = 4.dp),
        )

      Spacer(Modifier.height(4.dp))

      PvpBattleInfoPanel(
        battleLog = room.battleLog,
        modifier =
          Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 12.dp),
      )

      Spacer(Modifier.height(8.dp))

      Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
              )
              .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp)
        ) {
          when {
            room.status == PvpBattleStatus.FINISHED -> {
              PvpOutcomePanel(
                iWon = room.winnerUid == currentUid,
                opponentName = room.opponentName(currentUid),
                onBackToLobby = onBackToLobby,
                onExit = onExit,
              )
            }
            room.status == PvpBattleStatus.CANCELLED -> {
              Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text("This room was cancelled.", style = MaterialTheme.typography.titleMedium)
                Button(
                  onClick = onBackToLobby,
                  shape = RoundedCornerShape(14.dp),
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(48.dp)
                      .testTag("pvp_cancelled_back_button"),
                ) {
                  Text("Back to Lobby", fontWeight = FontWeight.Bold)
                }
              }
            }
            iNeedSwitch -> {
              PvpTeamSwitchPanel(
                team = myTeam,
                activeIndex = myActiveIdx,
                forced = true,
                onSelect = onSubmitSwitch,
                onBack = {},
              )
            }
            oppNeedsSwitch -> {
              PvpWaitingActionIndicator(
                label = "Waiting for ${room.opponentName(currentUid)} to send out next Pokémon…"
              )
            }
            myAction.isNotBlank() -> {
              PvpWaitingActionIndicator(
                label = "Action locked in! Waiting for ${room.opponentName(currentUid)}…"
              )
            }
            subMenu == PvpSubMenu.FIGHT && myActive != null -> {
              PvpMoveSelectionPanel(
                active = myActive,
                onSelectMove = { idx ->
                  onSubmitMove(idx)
                  subMenu = PvpSubMenu.MAIN
                },
                onBack = { subMenu = PvpSubMenu.MAIN },
              )
            }
            subMenu == PvpSubMenu.POKEMON -> {
              PvpTeamSwitchPanel(
                team = myTeam,
                activeIndex = myActiveIdx,
                forced = false,
                onSelect = { idx ->
                  onSubmitSwitch(idx)
                  subMenu = PvpSubMenu.MAIN
                },
                onBack = { subMenu = PvpSubMenu.MAIN },
              )
            }
            else -> {
              PvpMainCommandPanel(
                canSwitch = myTeam.withIndex().any { (idx, s) -> idx != myActiveIdx && !s.isFainted },
                onFight = { subMenu = PvpSubMenu.FIGHT },
                onPokemon = { subMenu = PvpSubMenu.POKEMON },
                onForfeit = onRequestForfeit,
              )
            }
          }
        }
      }
    }
  }
  }
}

@Composable
private fun PvpTopHudBar(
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
private fun PvpArenaErrorBanner(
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
private fun PvpBattleStage(
  room: PvpBattleRoom,
  currentUid: String,
  myTeam: List<PvpPokemonSlot>,
  oppTeam: List<PvpPokemonSlot>,
  myActive: PvpPokemonSlot?,
  oppActive: PvpPokemonSlot?,
  myShakeX: Float,
  oppShakeX: Float,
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

    // Soft horizon glow separating sky and battle turf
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
private fun PvpCombatantSprite(
  slot: PvpPokemonSlot?,
  spriteSize: Dp,
  shakeOffsetX: Float,
  popupText: String?,
) {
  val frameSize = spriteSize + 14.dp
  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier.size(frameSize),
  ) {
    // Soft radial pad glow for sprite-to-background contrast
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
    // Contact shadow under Pokemon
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
          Modifier.offset { IntOffset(shakeOffsetX.roundToInt(), 0) }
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
private fun PvpBattleInfoPanel(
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
