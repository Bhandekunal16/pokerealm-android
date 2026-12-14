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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.domain.battle.StatusCondition
import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleState
import com.example.domain.model.OwnedPokemon
import com.example.ui.components.HpProgressBar
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.TypeBadge
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpAmber
import com.example.ui.theme.HpRed
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.PoisonPurple
import com.example.ui.theme.SapphireSky
import kotlin.math.roundToInt

@Composable
internal fun BattleOpponentSection(
  battle: BattleState,
  enemyEntranceX: Float,
  enemyLungeX: Float,
  enemyShake: Float,
  enemyIdleBob: Float,
  enemyFaintDrop: Float,
  enemyFaintAlpha: Float,
  enemyIsFainted: Boolean,
  enemyHitFlash: Float,
  ballBounce: Float,
  showEnemyDamagePopup: Boolean,
  showEffectivenessBadge: Boolean,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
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
        modifier = Modifier.size(132.dp),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(
          modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp).size(width = 96.dp, height = 22.dp)
        ) {
          drawOval(color = Color.Black.copy(alpha = 0.36f))
        }

        Box(
          modifier =
            Modifier.offset {
              IntOffset(
                x = (enemyEntranceX + enemyLungeX + enemyShake).roundToInt(),
                y = ((if (enemyIsFainted) 0f else enemyIdleBob) + enemyFaintDrop).roundToInt(),
              )
            }.graphicsLayer { alpha = enemyFaintAlpha },
          contentAlignment = Alignment.Center,
        ) {
          if (battle.isThrowingBall) {
            Box(
              modifier =
                Modifier.size(56.dp)
                  .offset { IntOffset(ballBounce.roundToInt(), 0) }
                  .clip(CircleShape)
                  .background(CrimsonOrb),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.CatchingPokemon,
                contentDescription = "Capturing Poké Ball",
                tint = Color.White,
                modifier = Modifier.size(34.dp),
              )
            }
          } else if (battle.outcome != BattleOutcome.CAPTURED) {
            PokemonArtwork(
              imageUrl = battle.enemySpecies.resolvedArtworkUrl,
              name = battle.enemySpecies.displayName,
              primaryType = battle.enemySpecies.resolvedPrimaryType,
              size = 116.dp,
            )
            if (enemyHitFlash > 0.05f) {
              Box(
                modifier =
                  Modifier.size(104.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = enemyHitFlash * 0.45f))
              )
            }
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
  playerEntranceX: Float,
  playerLungeX: Float,
  playerShake: Float,
  playerIdleBob: Float,
  playerFaintDrop: Float,
  playerFaintAlpha: Float,
  playerIsFainted: Boolean,
  playerHitFlash: Float,
  showPlayerDamagePopup: Boolean,
  animatedExp: Float,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier.size(128.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp).size(width = 100.dp, height = 24.dp)
      ) {
        drawOval(color = Color.Black.copy(alpha = 0.40f))
      }

      Box(
        modifier =
          Modifier.offset {
            IntOffset(
              x = (playerEntranceX + playerLungeX + playerShake).roundToInt(),
              y = ((if (playerIsFainted) 0f else playerIdleBob) + playerFaintDrop).roundToInt(),
            )
          }.graphicsLayer { alpha = playerFaintAlpha },
        contentAlignment = Alignment.Center,
      ) {
        PokemonArtwork(
          imageUrl = activeMon.artworkUrl,
          name = activeMon.displayName,
          primaryType = activeMon.primaryType,
          size = 114.dp,
        )
        if (playerHitFlash > 0.05f) {
          Box(
            modifier =
              Modifier.size(100.dp)
                .clip(CircleShape)
                .background(HpRed.copy(alpha = playerHitFlash * 0.4f))
          )
        }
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

@Composable
internal fun ClassicRpgStatusPlate(
  name: String,
  level: Int,
  primaryType: String,
  secondaryType: String?,
  status: StatusCondition,
  attackStage: Int,
  currentHp: Int,
  maxHp: Int,
  showNumericHp: Boolean,
  accentColor: Color,
  arrowPointsRight: Boolean,
  expFraction: Float? = null,
  partyRoster: List<OwnedPokemon> = emptyList(),
  modifier: Modifier = Modifier,
) {
  val bracketArrowPath = remember { Path() }
  Surface(
    modifier =
      modifier.drawBehind {
        val strokeW = 3.dp.toPx()
        val y = size.height + 2.dp.toPx()
        drawLine(
          color = accentColor.copy(alpha = 0.85f),
          start = Offset(6.dp.toPx(), y),
          end = Offset(size.width - 6.dp.toPx(), y),
          strokeWidth = strokeW,
          cap = StrokeCap.Round,
        )
        val tipX = if (arrowPointsRight) size.width - 2.dp.toPx() else 2.dp.toPx()
        val baseX = if (arrowPointsRight) size.width - 12.dp.toPx() else 12.dp.toPx()
        bracketArrowPath.rewind()
        bracketArrowPath.apply {
          moveTo(tipX, y)
          lineTo(baseX, y - 4.dp.toPx())
          lineTo(baseX, y + 4.dp.toPx())
          close()
        }
        drawPath(bracketArrowPath, color = accentColor.copy(alpha = 0.9f))
      },
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
    border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.65f)),
    shadowElevation = 4.dp,
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = name,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = ":L$level",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.ExtraBold,
          color = accentColor,
        )
      }
      Spacer(modifier = Modifier.height(3.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TypeBadge(primaryType)
        secondaryType?.let { TypeBadge(it) }
        if (status != StatusCondition.NONE) {
          StatusConditionBadge(status)
        }
        if (attackStage != 0) {
          val sign = if (attackStage > 0) "+" else ""
          val stageColor = if (attackStage > 0) EmeraldMeadow else HpAmber
          Text(
            text = "ATK $sign$attackStage",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = stageColor,
          )
        }
      }
      Spacer(modifier = Modifier.height(6.dp))
      HpProgressBar(currentHp = currentHp.coerceAtLeast(0), maxHp = maxHp.coerceAtLeast(1))
      if (showNumericHp) {
        Spacer(modifier = Modifier.height(2.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (partyRoster.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
              partyRoster.forEach { member ->
                Box(
                  modifier =
                    Modifier.size(7.dp)
                      .clip(CircleShape)
                      .background(if (member.isFainted) Color.Gray.copy(alpha = 0.4f) else EmeraldMeadow)
                )
              }
            }
          } else {
            Spacer(modifier = Modifier.width(1.dp))
          }
          Text(
            text = "${currentHp.coerceAtLeast(0)} / ${maxHp.coerceAtLeast(1)}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
      if (expFraction != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "EXP",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = ExpCyan,
          )
          Box(
            modifier =
              Modifier.weight(1f)
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth(expFraction)
                  .height(5.dp)
                  .clip(RoundedCornerShape(50))
                  .background(ExpCyan)
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun StatusConditionBadge(status: StatusCondition) {
  val tint =
    when (status) {
      StatusCondition.BURN -> HpRed
      StatusCondition.POISON -> PoisonPurple
      StatusCondition.PARALYSIS -> HpAmber
      StatusCondition.SLEEP -> SapphireSky
      StatusCondition.FREEZE -> ExpCyan
      StatusCondition.NONE -> Color.Transparent
    }
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = tint.copy(alpha = 0.22f),
    border = BorderStroke(1.dp, tint.copy(alpha = 0.7f)),
  ) {
    Text(
      text = status.shortCode,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = tint,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}
