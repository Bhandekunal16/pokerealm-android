package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleState
import com.example.domain.model.OwnedPokemon
import com.example.ui.components.PokemonArtwork
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpAmber
import com.example.ui.theme.HpRed
import com.example.ui.theme.MidnightBg
import kotlin.math.roundToInt

@Composable
internal fun BattleOpponentSection(
  battle: BattleState,
  enemyEntranceX: State<Float>,
  enemyLungeX: State<Float>,
  enemyShake: State<Float>,
  enemyIdleBob: State<Float>,
  enemyFaintDrop: State<Float>,
  enemyFaintAlpha: State<Float>,
  enemyIsFainted: Boolean,
  enemyHitFlash: State<Float>,
  ballBounce: State<Float>,
  showEnemyDamagePopup: Boolean,
  showEffectivenessBadge: Boolean,
  spriteBoxSize: Dp = 132.dp,
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.weight(1f, fill = false),
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.45f)),
      ) {
        Text(
          text =
            if (battle.isTrainerBattle) "TRAINER • ${battle.trainerName ?: "Rival"} (${battle.zoneName})"
            else "WILD 1v1 • ${battle.zoneName}",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = GoldenCompass,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        )
      }

      if (battle.isTrainerBattle && battle.enemyRoster.isNotEmpty()) {
        Surface(
          shape = RoundedCornerShape(50),
          color = Color.Black.copy(alpha = 0.62f),
          modifier = Modifier.testTag("trainer_roster_indicator"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            battle.enemyRoster.forEach { member ->
              Box(
                modifier =
                  Modifier.size(10.dp)
                    .clip(CircleShape)
                    .background(if (member.isFainted) Color.Gray.copy(alpha = 0.4f) else CrimsonOrb)
              )
            }
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ClassicRpgStatusPlate(
        name = battle.enemySpecies.displayName,
        level = battle.enemyLevel,
        primaryType = battle.enemySpecies.resolvedPrimaryType,
        secondaryType = battle.enemySpecies.secondaryType,
        status = battle.enemyStatus,
        attackStage = battle.enemyAttackStage,
        currentHp = battle.enemyCurrentHp,
        maxHp = battle.enemyMaxHp,
        showNumericHp = false,
        accentColor = GoldenCompass,
        arrowPointsRight = true,
        modifier = Modifier.weight(1f).testTag("enemy_status_plate"),
      )

      Spacer(modifier = Modifier.width(10.dp))

      Box(
        modifier = Modifier.size(spriteBoxSize),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(
          modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp).size(width = spriteBoxSize * 0.72f, height = spriteBoxSize * 0.17f)
        ) {
          drawOval(color = Color.Black.copy(alpha = 0.36f))
        }

        Box(
          modifier =
            Modifier.offset {
              IntOffset(
                x = (enemyEntranceX.value + enemyLungeX.value + enemyShake.value).roundToInt(),
                y = ((if (enemyIsFainted) 0f else enemyIdleBob.value) + enemyFaintDrop.value).roundToInt(),
              )
            }.graphicsLayer { alpha = enemyFaintAlpha.value },
          contentAlignment = Alignment.Center,
        ) {
          if (battle.isThrowingBall) {
            Box(
              modifier =
                Modifier.size((spriteBoxSize * 0.42f).coerceAtLeast(42.dp))
                  .offset { IntOffset(ballBounce.value.roundToInt(), 0) }
                  .clip(CircleShape)
                  .background(CrimsonOrb),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.CatchingPokemon,
                contentDescription = "Capturing Poké Ball",
                tint = Color.White,
                modifier = Modifier.size((spriteBoxSize * 0.26f).coerceAtLeast(26.dp)),
              )
            }
          } else if (battle.outcome != BattleOutcome.CAPTURED) {
            PokemonArtwork(
              imageUrl = battle.enemySpecies.resolvedArtworkUrl,
              name = battle.enemySpecies.displayName,
              primaryType = battle.enemySpecies.resolvedPrimaryType,
              size = spriteBoxSize * 0.88f,
            )
            Box(
              modifier =
                Modifier.size(spriteBoxSize * 0.78f)
                  .graphicsLayer {
                    val flash = enemyHitFlash.value
                    alpha = if (flash > 0.05f) (flash * 0.45f).coerceIn(0f, 1f) else 0f
                  }
                  .clip(CircleShape)
                  .background(Color.White)
            )
          }
        }

        androidx.compose.animation.AnimatedVisibility(
          visible = showEnemyDamagePopup && battle.lastDamageToEnemy > 0,
          enter = fadeIn(tween(90)) + scaleIn(initialScale = 0.7f),
          exit = fadeOut(tween(180)),
          modifier = Modifier.align(Alignment.TopCenter),
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = if (battle.lastHitWasCritical) GoldenCompass else CrimsonOrb,
            shadowElevation = 4.dp,
          ) {
            Text(
              text =
                if (battle.lastHitWasCritical) "CRIT -${battle.lastDamageToEnemy}"
                else "-${battle.lastDamageToEnemy} HP",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.ExtraBold,
              color = if (battle.lastHitWasCritical) MidnightBg else Color.White,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
      }
    }

    Box(
      modifier = Modifier.fillMaxWidth().height(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      androidx.compose.animation.AnimatedVisibility(
        visible = showEffectivenessBadge && (battle.lastEffectivenessBanner != null || battle.lastHitWasCritical),
        enter = fadeIn(tween(100)) + scaleIn(initialScale = 0.85f),
        exit = fadeOut(tween(200)),
      ) {
        val label =
          buildString {
            if (battle.lastHitWasCritical) append("CRITICAL HIT!")
            if (battle.lastEffectivenessBanner != null) {
              if (isNotEmpty()) append(" • ")
              append(battle.lastEffectivenessBanner)
            }
          }
        val pillColor =
          when (battle.lastEffectivenessBanner) {
            "SUPER EFFECTIVE!" -> EmeraldMeadow
            "NOT VERY EFFECTIVE" -> HpAmber
            "NO EFFECT" -> Color.Gray
            else -> GoldenCompass
          }
        Surface(
          shape = RoundedCornerShape(50),
          color = pillColor,
          shadowElevation = 3.dp,
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MidnightBg,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
          )
        }
      }
    }
  }
}

@Composable
internal fun BattlePlayerSection(
  battle: BattleState,
  activeMon: OwnedPokemon,
  party: List<OwnedPokemon>,
  playerEntranceX: State<Float>,
  playerLungeX: State<Float>,
  playerShake: State<Float>,
  playerIdleBob: State<Float>,
  playerFaintDrop: State<Float>,
  playerFaintAlpha: State<Float>,
  playerIsFainted: Boolean,
  playerHitFlash: State<Float>,
  showPlayerDamagePopup: Boolean,
  animatedExp: State<Float>,
  spriteBoxSize: Dp = 128.dp,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier.size(spriteBoxSize),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp).size(width = spriteBoxSize * 0.78f, height = spriteBoxSize * 0.18f)
      ) {
        drawOval(color = Color.Black.copy(alpha = 0.40f))
      }

      Box(
        modifier =
          Modifier.offset {
            IntOffset(
              x = (playerEntranceX.value + playerLungeX.value + playerShake.value).roundToInt(),
              y = ((if (playerIsFainted) 0f else playerIdleBob.value) + playerFaintDrop.value).roundToInt(),
            )
          }.graphicsLayer { alpha = playerFaintAlpha.value },
        contentAlignment = Alignment.Center,
      ) {
        PokemonArtwork(
          imageUrl = activeMon.artworkUrl,
          name = activeMon.displayName,
          primaryType = activeMon.primaryType,
          size = spriteBoxSize * 0.89f,
        )
        Box(
          modifier =
            Modifier.size(spriteBoxSize * 0.78f)
              .graphicsLayer {
                val flash = playerHitFlash.value
                alpha = if (flash > 0.05f) (flash * 0.4f).coerceIn(0f, 1f) else 0f
              }
              .clip(CircleShape)
              .background(HpRed)
        )
      }

      androidx.compose.animation.AnimatedVisibility(
        visible = showPlayerDamagePopup && battle.lastDamageToPlayer > 0,
        enter = fadeIn(tween(90)) + scaleIn(initialScale = 0.7f),
        exit = fadeOut(tween(180)),
        modifier = Modifier.align(Alignment.TopCenter),
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = HpRed,
          shadowElevation = 4.dp,
        ) {
          Text(
            text = "-${battle.lastDamageToPlayer} HP",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.width(10.dp))

    ClassicRpgStatusPlate(
      name = activeMon.displayName,
      level = activeMon.level,
      primaryType = activeMon.primaryType,
      secondaryType = activeMon.secondaryType,
      status = battle.playerStatus,
      attackStage = battle.playerAttackStage,
      currentHp = activeMon.currentHp,
      maxHp = activeMon.maxHp,
      showNumericHp = true,
      accentColor = EmeraldMeadow,
      arrowPointsRight = false,
      expFraction = animatedExp,
      partyRoster = party,
      modifier = Modifier.weight(1f).testTag("player_status_plate"),
    )
  }
}
