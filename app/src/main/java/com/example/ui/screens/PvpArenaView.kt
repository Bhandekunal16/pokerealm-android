package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.ViewTreeObserver
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.domain.battle.PvpBattleRoom
import com.example.domain.battle.PvpBattleStatus
import com.example.ui.theme.PvpArenaBgBottom
import com.example.ui.theme.PvpArenaBgMid
import com.example.ui.theme.PvpArenaBgTop
import com.example.ui.theme.rememberAdaptiveLayoutMetrics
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
    val metrics = rememberAdaptiveLayoutMetrics()
    val viewportHeight = maxHeight
    val fontScale = LocalDensity.current.fontScale
    val needsOuterScroll = viewportHeight < 620.dp || (viewportHeight < 720.dp && fontScale > 1.15f)
    val outerScrollState = rememberScrollState()

    val commandDeckContent: @Composable () -> Unit = {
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

    if (metrics.isTwoColumnLandscape) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
      ) {
        PvpTopHudBar(
          room = room,
          onRequestForfeit = onRequestForfeit,
          onBackToLobby = onBackToLobby,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        )
        errorMessage?.let { err ->
          PvpArenaErrorBanner(
            errorMessage = err,
            onClearError = onClearError,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
          )
        }
        Row(
          modifier =
            Modifier.weight(1f)
              .fillMaxWidth()
              .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
              .padding(horizontal = 12.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          PvpBattleStage(
            room = room,
            currentUid = currentUid,
            myTeam = myTeam,
            oppTeam = oppTeam,
            myActive = myActive,
            oppActive = oppActive,
            myShakeX = myShakeX.asState(),
            oppShakeX = oppShakeX.asState(),
            myPopupText = myPopupText,
            oppPopupText = oppPopupText,
            modifier = Modifier.weight(1.1f).fillMaxHeight(),
          )
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            shadowElevation = 8.dp,
            modifier = Modifier.weight(0.9f).fillMaxHeight(),
          ) {
            Column(
              modifier =
                Modifier.fillMaxSize()
                  .verticalScroll(rememberScrollState())
                  .padding(12.dp),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              PvpBattleInfoPanel(
                battleLog = room.battleLog,
                modifier = Modifier.fillMaxWidth(),
              )
              Spacer(Modifier.height(8.dp))
              commandDeckContent()
            }
          }
        }
      }
    } else {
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
            myShakeX = myShakeX.asState(),
            oppShakeX = oppShakeX.asState(),
            myPopupText = myPopupText,
            oppPopupText = oppPopupText,
            modifier =
              Modifier.fillMaxWidth()
                .then(if (needsOuterScroll) Modifier.height(232.dp) else Modifier.weight(1f))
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
              commandDeckContent()
            }
          }
        }
      }
    }
  }
}
