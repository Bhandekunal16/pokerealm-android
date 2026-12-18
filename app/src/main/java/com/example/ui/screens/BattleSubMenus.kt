package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.battle.StatusCondition
import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleState
import com.example.domain.model.OwnedPokemon
import com.example.ui.components.HpProgressBar
import com.example.ui.components.PokemonArtwork
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpRed
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent

@Composable
internal fun BattlePartySwitchMenu(
  battle: BattleState,
  party: List<OwnedPokemon>,
  onSwitchPokemon: (Int) -> Unit,
  onBack: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    if (battle.requiresForcedSwitch) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = GoldenCompass.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth().testTag("battle_forced_switch_banner"),
      ) {
        Text(
          text = "Select a healthy Pokémon to continue the battle!",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = GoldenCompass,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }
    LazyColumn(
      modifier = Modifier.fillMaxWidth().heightIn(min = 112.dp, max = 200.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      itemsIndexed(party) { idx, mon ->
        val isActive = idx == battle.activePartyIndex
        val canSwitch = !mon.isFainted && (!isActive || battle.requiresForcedSwitch)
        Card(
          modifier =
            Modifier.fillMaxWidth()
              .defaultMinSize(minHeight = 56.dp)
              .clip(MaterialTheme.shapes.medium)
              .alpha(if (mon.isFainted) 0.55f else 1f)
              .clickable(enabled = canSwitch) { onSwitchPokemon(idx) }
              .testTag("battle_switch_$idx"),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border =
            BorderStroke(
              width = if (isActive) 1.5.dp else 1.dp,
              color =
                when {
                  isActive -> EmeraldMeadow
                  mon.isFainted -> HpRed.copy(alpha = 0.5f)
                  else -> MaterialTheme.colorScheme.outline
                },
            ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            PokemonArtwork(
              imageUrl = mon.artworkUrl,
              name = mon.displayName,
              primaryType = mon.primaryType,
              size = 44.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f),
                ) {
                  Text(
                    text = "${mon.displayName} Lv.${mon.level}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (mon.statusCondition != StatusCondition.NONE && !mon.isFainted) {
                    StatusConditionBadge(mon.statusCondition)
                  }
                }
                Text(
                  text =
                    when {
                      mon.isFainted -> "FAINTED"
                      isActive -> "ACTIVE"
                      else -> "${mon.currentHp}/${mon.maxHp}"
                    },
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color =
                    when {
                      mon.isFainted -> HpRed
                      isActive -> adaptiveAccent(EmeraldMeadow)
                      else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              HpProgressBar(currentHp = mon.currentHp, maxHp = mon.maxHp, height = 6.dp)
            }
          }
        }
      }
    }
    if (!battle.requiresForcedSwitch) {
      BattleBackBar(onBack)
    }
  }
}

@Composable
internal fun BattleOutcomeBanner(
  battle: BattleState,
  onFinishBattle: () -> Unit,
) {
  val outcomeColor =
    when (battle.outcome) {
      BattleOutcome.VICTORY -> EmeraldMeadow
      BattleOutcome.CAPTURED -> GoldenCompass
      BattleOutcome.DEFEAT -> CrimsonOrb
      else -> SapphireSky
    }
  val outcomeHeading =
    when (battle.outcome) {
      BattleOutcome.VICTORY -> if (battle.isTrainerBattle) "TRAINER DEFEATED!" else "VICTORY!"
      BattleOutcome.CAPTURED -> "POKÉMON CAPTURED!"
      BattleOutcome.DEFEAT -> "DEFEATED — PARTY FAINTED"
      else -> "ESCAPED SAFELY"
    }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = outcomeColor.copy(alpha = 0.22f),
      border = BorderStroke(1.2.dp, outcomeColor.copy(alpha = 0.8f)),
      modifier = Modifier.fillMaxWidth().testTag("battle_outcome_badge"),
    ) {
      Text(
        text = outcomeHeading,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold,
        color = outcomeColor,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      )
    }
    if (battle.outcome == BattleOutcome.VICTORY && (battle.earnedExp > 0 || battle.earnedCoins > 0 || battle.playerLeveledUp)) {
      @OptIn(ExperimentalLayoutApi::class)
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (battle.earnedExp > 0) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = ExpCyan.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, ExpCyan.copy(alpha = 0.65f)),
          ) {
            Text(
              text = "+${battle.earnedExp} EXP",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.ExtraBold,
              color = ExpCyan,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
        if (battle.earnedCoins > 0) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = GoldenCompass.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.65f)),
          ) {
            Text(
              text = "+${battle.earnedCoins} Coins",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.ExtraBold,
              color = GoldenCompass,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
        if (battle.playerLeveledUp) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = EmeraldMeadow,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MidnightBg, modifier = Modifier.size(14.dp))
              Text(
                text = "LEVEL UP!",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MidnightBg,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    val buttonColor =
      when (battle.outcome) {
        BattleOutcome.DEFEAT -> CrimsonOrb
        BattleOutcome.CAPTURED -> GoldenCompass
        else -> EmeraldMeadow
      }
    val textColor = if (battle.outcome == BattleOutcome.DEFEAT) Color.White else MidnightBg
    val buttonLabel =
      when (battle.outcome) {
        BattleOutcome.DEFEAT -> "Return to Healing Shrine"
        BattleOutcome.CAPTURED -> "Continue Adventure"
        BattleOutcome.ESCAPED -> "Back to Overworld"
        else -> "Continue Adventure"
      }

    Button(
      onClick = onFinishBattle,
      modifier = Modifier.fillMaxWidth().height(54.dp).testTag("battle_continue_button"),
      shape = MaterialTheme.shapes.medium,
      colors = ButtonDefaults.buttonColors(containerColor = buttonColor, contentColor = textColor),
    ) {
      Text(
        text = buttonLabel,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
internal fun BattleBackBar(onBack: () -> Unit) {
  OutlinedButton(
    onClick = onBack,
    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("battle_submenu_back"),
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
  ) {
    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
    Spacer(modifier = Modifier.width(6.dp))
    Text("Back to Battle Menu", color = Color.White, style = MaterialTheme.typography.labelLarge)
  }
}
