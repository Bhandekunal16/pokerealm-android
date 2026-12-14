package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.battle.PvpPokemonSlot
import com.example.domain.battle.StatusCondition
import com.example.ui.components.HpProgressBar
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.TypeBadge
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.FaintedDotGray
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpAmber
import com.example.ui.theme.HpRed
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.PoisonBadgePurple
import com.example.ui.theme.PvpPlateBg
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.SlateLabelText
import com.example.ui.theme.SleepStatusGray
import com.example.ui.theme.pokemonTypeColor

private val CommandButtonShape = RoundedCornerShape(14.dp)

@Composable
internal fun PvpStatusPlate(
  trainerLabel: String,
  slot: PvpPokemonSlot,
  team: List<PvpPokemonSlot>,
  showNumericHp: Boolean,
  modifier: Modifier = Modifier,
) {
  val shape = remember {
    GenericShape { size, _ ->
      val cut = 12f
      moveTo(cut, 0f)
      lineTo(size.width, 0f)
      lineTo(size.width - cut, size.height)
      lineTo(0f, size.height)
      close()
    }
  }
  Surface(
    shape = shape,
    color = PvpPlateBg,
    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.30f)),
    shadowElevation = 4.dp,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = trainerLabel,
          style = MaterialTheme.typography.labelSmall,
          color = GoldenCompass,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(end = 6.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
          team.take(6).forEach { member ->
            Box(
              modifier =
                Modifier.size(7.dp)
                  .clip(CircleShape)
                  .background(if (member.isFainted) FaintedDotGray else CrimsonOrb)
            )
          }
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = slot.displayName,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.ExtraBold,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(end = 6.dp),
        )
        if (slot.status != StatusCondition.NONE) {
          Surface(
            color = statusChipColor(slot.status),
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier.padding(end = 5.dp),
          ) {
            Text(
              text = slot.status.shortCode,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
              color = Color.White,
              fontWeight = FontWeight.Black,
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            )
          }
        }
        Text(
          text = "Lv.${slot.level}",
          style = MaterialTheme.typography.labelSmall,
          color = SlateLabelText,
          fontWeight = FontWeight.Bold,
        )
      }
      HpProgressBar(
        currentHp = slot.currentHp,
        maxHp = slot.maxHp,
        height = 8.dp,
        showLabel = showNumericHp,
      )
    }
  }
}

private fun statusChipColor(status: StatusCondition): Color =
  when (status) {
    StatusCondition.BURN -> CrimsonOrb
    StatusCondition.POISON -> PoisonBadgePurple
    StatusCondition.PARALYSIS -> HpAmber
    StatusCondition.SLEEP -> SleepStatusGray
    StatusCondition.FREEZE -> SapphireSky
    StatusCondition.NONE -> Color.Transparent
  }

@Composable
internal fun PvpMainCommandPanel(
  canSwitch: Boolean,
  onFight: () -> Unit,
  onPokemon: () -> Unit,
  onForfeit: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = "Choose your next action",
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Button(
      onClick = onFight,
      colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb, contentColor = Color.White),
      shape = CommandButtonShape,
      modifier =
        Modifier.fillMaxWidth()
          .height(50.dp)
          .testTag("pvp_fight_button"),
    ) {
      Icon(
        imageVector = Icons.Filled.Bolt,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(8.dp))
      Text("FIGHT", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Button(
        onClick = onPokemon,
        enabled = canSwitch,
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldMeadow, contentColor = MidnightBg),
        shape = CommandButtonShape,
        modifier =
          Modifier.weight(1f)
            .height(48.dp)
            .testTag("pvp_pokemon_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Group,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("POKÉMON", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
      }
      OutlinedButton(
        onClick = onForfeit,
        shape = CommandButtonShape,
        border = BorderStroke(1.2.dp, HpRed.copy(alpha = 0.72f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = HpRed),
        modifier =
          Modifier.weight(1f)
            .height(48.dp)
            .testTag("pvp_forfeit_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Flag,
          contentDescription = null,
          tint = HpRed,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("FORFEIT", style = MaterialTheme.typography.labelLarge, color = HpRed, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
internal fun PvpMoveSelectionPanel(
  active: PvpPokemonSlot,
  onSelectMove: (Int) -> Unit,
  onBack: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Select a Move",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      OutlinedButton(
        onClick = onBack,
        shape = CommandButtonShape,
        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("pvp_moves_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text("Back", style = MaterialTheme.typography.labelLarge)
      }
    }

    if (!active.hasUsableMove) {
      Button(
        onClick = { onSelectMove(0) },
        shape = CommandButtonShape,
        colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb, contentColor = Color.White),
        modifier =
          Modifier.fillMaxWidth()
            .height(50.dp)
            .testTag("pvp_struggle_button"),
      ) {
        Text("Use STRUGGLE (0 PP left — recoil damage)", fontWeight = FontWeight.Bold)
      }
    } else {
      val moves = active.moves.take(4)
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(max = 220.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        for (rowIdx in 0 until 2) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            for (colIdx in 0 until 2) {
              val moveIdx = rowIdx * 2 + colIdx
              val move = moves.getOrNull(moveIdx)
              if (move == null) {
                Spacer(Modifier.weight(1f))
              } else {
                val typeColor = pokemonTypeColor(move.type)
                val enabled = move.currentPp > 0
                Surface(
                  shape = CommandButtonShape,
                  color =
                    if (enabled) typeColor.copy(alpha = 0.20f)
                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                  border =
                    BorderStroke(
                      1.2.dp,
                      if (enabled) typeColor.copy(alpha = 0.8f)
                      else MaterialTheme.colorScheme.outlineVariant,
                    ),
                  modifier =
                    Modifier.weight(1f)
                      .heightIn(min = 60.dp)
                      .clip(CommandButtonShape)
                      .clickable(enabled = enabled) { onSelectMove(moveIdx) }
                      .testTag("pvp_move_button_$moveIdx"),
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(
                      text = move.name,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.ExtraBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.alpha(if (enabled) 1f else 0.45f),
                    )
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      TypeBadge(type = move.type)
                      Text(
                        text =
                          buildString {
                            if (move.power > 0) append("PWR ${move.power} · ")
                            append("PP ${move.currentPp}/${move.maxPp}")
                          },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun PvpTeamSwitchPanel(
  team: List<PvpPokemonSlot>,
  activeIndex: Int,
  forced: Boolean,
  onSelect: (Int) -> Unit,
  onBack: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = if (forced) "Choose Replacement Pokémon" else "Switch Pokémon",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.ExtraBold,
        color = if (forced) CrimsonOrb else MaterialTheme.colorScheme.onSurface,
      )
      if (!forced) {
        OutlinedButton(
          onClick = onBack,
          shape = CommandButtonShape,
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("pvp_switch_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text("Back", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
    LazyColumn(
      modifier = Modifier.fillMaxWidth().heightIn(max = 186.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      itemsIndexed(team) { idx, mon ->
        val isActive = idx == activeIndex
        val selectable = !isActive && !mon.isFainted
        Card(
          shape = CommandButtonShape,
          colors =
            CardDefaults.cardColors(
              containerColor =
                if (isActive) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainer
            ),
          modifier =
            Modifier.fillMaxWidth()
              .defaultMinSize(minHeight = 52.dp)
              .clip(CommandButtonShape)
              .clickable(enabled = selectable) { onSelect(idx) }
              .alpha(if (mon.isFainted) 0.5f else 1f)
              .testTag("pvp_switch_slot_$idx"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            PokemonArtwork(
              imageUrl = mon.artworkUrl.ifBlank { mon.spriteUrl },
              name = mon.displayName,
              primaryType = mon.primaryType,
              size = 38.dp,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "${mon.displayName}  Lv.${mon.level}",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f).padding(end = 6.dp),
                )
                Text(
                  text =
                    when {
                      isActive -> "ACTIVE"
                      mon.isFainted -> "FAINTED"
                      else -> "SWITCH"
                    },
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color =
                    when {
                      isActive -> MaterialTheme.colorScheme.primary
                      mon.isFainted -> HpRed
                      else -> EmeraldMeadow
                    },
                )
              }
              Spacer(Modifier.height(4.dp))
              HpProgressBar(currentHp = mon.currentHp, maxHp = mon.maxHp, height = 6.dp)
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun PvpWaitingActionIndicator(label: String) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    CircularProgressIndicator(
      color = SapphireSky,
      modifier = Modifier.size(22.dp),
      strokeWidth = 2.5.dp,
    )
    Spacer(Modifier.width(12.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
internal fun PvpOutcomePanel(
  iWon: Boolean,
  opponentName: String,
  onBackToLobby: () -> Unit,
  onExit: () -> Unit,
) {
  val accent = if (iWon) GoldenCompass else CrimsonOrb
  Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).testTag("pvp_outcome_banner"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.EmojiEvents,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(30.dp),
      )
      Text(
        text = if (iWon) "VICTORY!" else "DEFEAT",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Black,
        color = accent,
      )
    }
    Spacer(Modifier.height(4.dp))
    Text(
      text =
        if (iWon) "You defeated $opponentName in a live 2-device battle!"
        else "$opponentName won this round. Rematch anytime!",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Button(
        onClick = onBackToLobby,
        shape = CommandButtonShape,
        modifier = Modifier.weight(1f).height(48.dp).testTag("pvp_rematch_lobby_button"),
      ) {
        Text("New Match", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
      }
      OutlinedButton(
        onClick = onExit,
        shape = CommandButtonShape,
        modifier = Modifier.weight(1f).height(48.dp).testTag("pvp_finish_exit_button"),
      ) {
        Text("Exit", style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}
