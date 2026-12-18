package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleState
import com.example.domain.model.BattleSubMenu
import com.example.domain.model.InventoryItem
import com.example.domain.model.OwnedPokemon
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.rememberAdaptiveLayoutMetrics
import kotlinx.coroutines.delay

@Composable
fun BattleScreen(
  battle: BattleState,
  party: List<OwnedPokemon>,
  inventory: List<InventoryItem>,
  onSelectSubMenu: (BattleSubMenu) -> Unit,
  onUseMove: (Int) -> Unit,
  onThrowBall: (String) -> Unit,
  onUsePotion: (String) -> Unit,
  onSwitchPokemon: (Int) -> Unit,
  onRun: () -> Unit,
  onFinishBattle: () -> Unit,
) {
  val activeMon = party.getOrNull(battle.activePartyIndex) ?: party.firstOrNull()

  val enemyEntranceX = remember { Animatable(90f) }
  val playerEntranceX = remember { Animatable(-90f) }
  val enemyLungeX = remember { Animatable(0f) }
  val playerLungeX = remember { Animatable(0f) }
  val enemyShake = remember { Animatable(0f) }
  val playerShake = remember { Animatable(0f) }
  val enemyHitFlash = remember { Animatable(0f) }
  val playerHitFlash = remember { Animatable(0f) }
  val ballBounce = remember { Animatable(0f) }
  val cursorTrianglePath = remember { Path() }

  var showEnemyDamagePopup by remember { mutableStateOf(false) }
  var showPlayerDamagePopup by remember { mutableStateOf(false) }
  var showEffectivenessBadge by remember { mutableStateOf(false) }
  var showTrainerIntroBanner by remember(battle.battleId) { mutableStateOf(battle.isTrainerBattle) }

  LaunchedEffect(battle.battleId, battle.isTrainerBattle) {
    if (battle.isTrainerBattle) {
      showTrainerIntroBanner = true
      delay(1850)
      showTrainerIntroBanner = false
    }
  }

  val idleTransition = rememberInfiniteTransition(label = "battle_idle")
  val enemyIdleBobState = idleTransition.animateFloat(
    initialValue = -3f,
    targetValue = 3f,
    animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "enemy_bob",
  )
  val playerIdleBobState = idleTransition.animateFloat(
    initialValue = 3f,
    targetValue = -3f,
    animationSpec = infiniteRepeatable(tween(1450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "player_bob",
  )
  val cursorBlinkState = idleTransition.animateFloat(
    initialValue = 0.25f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
    label = "dialogue_cursor_blink",
  )

  LaunchedEffect(battle.enemySpecies.id, battle.activeEnemyIndex) {
    enemyEntranceX.snapTo(95f)
    enemyEntranceX.animateTo(
      0f,
      spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
    )
  }
  LaunchedEffect(activeMon?.uid) {
    playerEntranceX.snapTo(-95f)
    playerEntranceX.animateTo(
      0f,
      spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
    )
  }

  LaunchedEffect(battle.playerAttackTrigger) {
    if (battle.playerAttackTrigger > 0) {
      playerLungeX.animateTo(28f, tween(90))
      playerLungeX.animateTo(0f, tween(130))
    }
  }
  LaunchedEffect(battle.enemyAttackTrigger) {
    if (battle.enemyAttackTrigger > 0) {
      enemyLungeX.animateTo(-28f, tween(90))
      enemyLungeX.animateTo(0f, tween(130))
    }
  }

  LaunchedEffect(battle.enemyHitTrigger) {
    if (battle.enemyHitTrigger > 0) {
      showEnemyDamagePopup = battle.lastDamageToEnemy > 0
      showEffectivenessBadge = battle.lastHitWasCritical || battle.lastEffectivenessBanner != null
      enemyHitFlash.snapTo(0.85f)
      repeat(4) { i ->
        enemyShake.animateTo(if (i % 2 == 0) 14f else -14f, tween(48))
      }
      enemyShake.animateTo(0f, tween(48))
      enemyHitFlash.animateTo(0f, tween(160))
      delay(650)
      showEnemyDamagePopup = false
      showEffectivenessBadge = false
    }
  }

  LaunchedEffect(battle.playerHitTrigger) {
    if (battle.playerHitTrigger > 0) {
      showPlayerDamagePopup = battle.lastDamageToPlayer > 0
      playerHitFlash.snapTo(0.85f)
      repeat(4) { i ->
        playerShake.animateTo(if (i % 2 == 0) -14f else 14f, tween(48))
      }
      playerShake.animateTo(0f, tween(48))
      playerHitFlash.animateTo(0f, tween(160))
      delay(650)
      showPlayerDamagePopup = false
    }
  }

  LaunchedEffect(battle.captureBallShakes) {
    if (battle.captureBallShakes > 0) {
      ballBounce.animateTo(-16f, tween(110))
      ballBounce.animateTo(16f, tween(110))
      ballBounce.animateTo(0f, tween(110))
    }
  }

  val enemyIsFainted = battle.enemyCurrentHp <= 0
  val playerIsFainted = activeMon?.isFainted == true
  val enemyFaintDropState = animateFloatAsState(
    targetValue = if (enemyIsFainted) 44f else 0f,
    animationSpec = tween(320),
    label = "enemy_faint_drop",
  )
  val enemyFaintAlphaState = animateFloatAsState(
    targetValue = if (enemyIsFainted) 0.15f else 1f,
    animationSpec = tween(320),
    label = "enemy_faint_alpha",
  )
  val playerFaintDropState = animateFloatAsState(
    targetValue = if (playerIsFainted) 44f else 0f,
    animationSpec = tween(320),
    label = "player_faint_drop",
  )
  val playerFaintAlphaState = animateFloatAsState(
    targetValue = if (playerIsFainted) 0.15f else 1f,
    animationSpec = tween(320),
    label = "player_faint_alpha",
  )

  val expTarget =
    if (activeMon != null) {
      (activeMon.exp.toFloat() / activeMon.expForNextLevel.coerceAtLeast(1)).coerceIn(0f, 1f)
    } else 0f
  val animatedExpState = animateFloatAsState(
    targetValue = expTarget,
    animationSpec = tween(420),
    label = "battle_exp_bar",
  )

  Box(modifier = Modifier.fillMaxSize().background(MidnightBg)) {
    Image(
      painter = painterResource(id = R.drawable.img_battle_arena),
      contentDescription = "Battle arena backdrop",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(
                MidnightBg.copy(alpha = 0.40f),
                MidnightBg.copy(alpha = 0.22f),
                MidnightBg.copy(alpha = 0.90f),
              )
            )
          )
    )

    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
      val metrics = rememberAdaptiveLayoutMetrics()
      val fontScale = LocalDensity.current.fontScale
      val safeHeight = maxHeight
      val spriteBoxSize =
        when {
          metrics.isTwoColumnLandscape && maxHeight < 460.dp -> 86.dp
          metrics.isTwoColumnLandscape -> 112.dp
          metrics.isNarrowPhone || maxHeight < 630.dp -> 96.dp
          else -> 128.dp
        }
      val commandDeck: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.9f)),
            shadowElevation = 4.dp,
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = if (metrics.isCompactHeight) 8.dp else 12.dp)
                  .defaultMinSize(minHeight = if (metrics.isCompactHeight) 44.dp else 52.dp),
            ) {
              Text(
                text = battle.battleLog,
                style =
                  if (metrics.isCompactHeight || metrics.isNarrowPhone) MaterialTheme.typography.bodyMedium
                  else MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(end = 18.dp).testTag("battle_log_text"),
              )
              Canvas(
                modifier =
                  Modifier.align(Alignment.BottomEnd)
                    .size(10.dp)
                    .graphicsLayer { alpha = if (battle.isAnimating) 0.15f else cursorBlinkState.value }
              ) {
                cursorTrianglePath.rewind()
                cursorTrianglePath.apply {
                  moveTo(0f, 0f)
                  lineTo(size.width, 0f)
                  lineTo(size.width / 2f, size.height)
                  close()
                }
                drawPath(cursorTrianglePath, color = GoldenCompass)
              }
            }
          }

          AnimatedVisibility(
            visible = battle.outcome != BattleOutcome.ONGOING,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.94f),
            exit = fadeOut(tween(150)),
          ) {
            BattleOutcomeBanner(battle = battle, onFinishBattle = onFinishBattle)
          }
          if (battle.outcome == BattleOutcome.ONGOING) {
            val activeMenu = if (battle.requiresForcedSwitch) BattleSubMenu.PARTY else battle.subMenu
            when (activeMenu) {
              BattleSubMenu.MAIN -> BattleMainCommandGrid(battle, onSelectSubMenu, onRun)
              BattleSubMenu.FIGHT ->
                BattleFightMenu(battle, activeMon, onUseMove) { onSelectSubMenu(BattleSubMenu.MAIN) }
              BattleSubMenu.BAG ->
                BattleBagMenu(battle, inventory, onThrowBall, onUsePotion) {
                  onSelectSubMenu(BattleSubMenu.MAIN)
                }
              BattleSubMenu.PARTY ->
                BattlePartySwitchMenu(battle, party, onSwitchPokemon) {
                  onSelectSubMenu(BattleSubMenu.MAIN)
                }
            }
          }
        }
      }

      if (metrics.isTwoColumnLandscape) {
        Box(
          modifier = Modifier.fillMaxSize().padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            modifier = Modifier.widthIn(max = 1080.dp).fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(
              modifier =
                Modifier.weight(1.08f)
                  .fillMaxHeight()
                  .verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              BattleOpponentSection(
                battle = battle,
                enemyEntranceX = enemyEntranceX.asState(),
                enemyLungeX = enemyLungeX.asState(),
                enemyShake = enemyShake.asState(),
                enemyIdleBob = enemyIdleBobState,
                enemyFaintDrop = enemyFaintDropState,
                enemyFaintAlpha = enemyFaintAlphaState,
                enemyIsFainted = enemyIsFainted,
                enemyHitFlash = enemyHitFlash.asState(),
                ballBounce = ballBounce.asState(),
                showEnemyDamagePopup = showEnemyDamagePopup,
                showEffectivenessBadge = showEffectivenessBadge,
                spriteBoxSize = spriteBoxSize,
              )
              if (activeMon != null) {
                BattlePlayerSection(
                  battle = battle,
                  activeMon = activeMon,
                  party = party,
                  playerEntranceX = playerEntranceX.asState(),
                  playerLungeX = playerLungeX.asState(),
                  playerShake = playerShake.asState(),
                  playerIdleBob = playerIdleBobState,
                  playerFaintDrop = playerFaintDropState,
                  playerFaintAlpha = playerFaintAlphaState,
                  playerIsFainted = playerIsFainted,
                  playerHitFlash = playerHitFlash.asState(),
                  showPlayerDamagePopup = showPlayerDamagePopup,
                  animatedExp = animatedExpState,
                  spriteBoxSize = spriteBoxSize,
                )
              }
            }
            Box(
              modifier =
                Modifier.weight(0.92f)
                  .fillMaxHeight()
                  .verticalScroll(rememberScrollState()),
              contentAlignment = Alignment.BottomCenter,
            ) {
              commandDeck()
            }
          }
        }
      } else {
        val compactHeight = maxHeight < 620.dp || (maxHeight < 700.dp && fontScale > 1.15f)
        Column(
          modifier =
            Modifier.fillMaxSize()
              .then(if (compactHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Column(
            modifier =
              Modifier.widthIn(max = 620.dp)
                .fillMaxWidth()
                .heightIn(min = safeHeight)
                .padding(horizontal = metrics.horizontalPadding, vertical = if (compactHeight) 8.dp else 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            BattleOpponentSection(
              battle = battle,
              enemyEntranceX = enemyEntranceX.asState(),
              enemyLungeX = enemyLungeX.asState(),
              enemyShake = enemyShake.asState(),
              enemyIdleBob = enemyIdleBobState,
              enemyFaintDrop = enemyFaintDropState,
              enemyFaintAlpha = enemyFaintAlphaState,
              enemyIsFainted = enemyIsFainted,
              enemyHitFlash = enemyHitFlash.asState(),
              ballBounce = ballBounce.asState(),
              showEnemyDamagePopup = showEnemyDamagePopup,
              showEffectivenessBadge = showEffectivenessBadge,
              spriteBoxSize = spriteBoxSize,
            )

            if (activeMon != null) {
              BattlePlayerSection(
                battle = battle,
                activeMon = activeMon,
                party = party,
                playerEntranceX = playerEntranceX.asState(),
                playerLungeX = playerLungeX.asState(),
                playerShake = playerShake.asState(),
                playerIdleBob = playerIdleBobState,
                playerFaintDrop = playerFaintDropState,
                playerFaintAlpha = playerFaintAlphaState,
                playerIsFainted = playerIsFainted,
                playerHitFlash = playerHitFlash.asState(),
                showPlayerDamagePopup = showPlayerDamagePopup,
                animatedExp = animatedExpState,
                spriteBoxSize = spriteBoxSize,
              )
            }

            commandDeck()
          }
        }
      }
    }

    AnimatedVisibility(
      visible = showTrainerIntroBanner && battle.isTrainerBattle && battle.outcome == BattleOutcome.ONGOING,
      enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f),
      exit = fadeOut(tween(240)),
      modifier =
        Modifier.align(Alignment.Center)
          .padding(horizontal = 24.dp)
          .widthIn(max = 420.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MidnightBg.copy(alpha = 0.93f),
        border = BorderStroke(2.dp, GoldenCompass),
        shadowElevation = 10.dp,
        modifier =
          Modifier.fillMaxWidth()
            .clickable { showTrainerIntroBanner = false }
            .testTag("trainer_intro_banner"),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "TRAINER BATTLE",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = GoldenCompass,
          )
          Text(
            text = "${battle.trainerName ?: "Rival Trainer"} wants to battle!",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
          )
          val count = battle.enemyRoster.size.coerceAtLeast(1)
          Text(
            text = "Team: $count Pokémon • Lead: ${battle.enemySpecies.displayName} Lv.${battle.enemyLevel}",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.85f),
          )
        }
      }
    }
  }
}
