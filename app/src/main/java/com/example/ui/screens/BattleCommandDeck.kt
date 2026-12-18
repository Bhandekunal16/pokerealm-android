package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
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
import com.example.domain.model.BattleState
import com.example.domain.model.BattleSubMenu
import com.example.domain.model.InventoryItem
import com.example.domain.model.ItemCategory
import com.example.domain.model.OwnedPokemon
import com.example.ui.components.TypeBadge
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpAmber
import com.example.ui.theme.HpRed
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.pokemonTypeColor

@Composable
internal fun BattleMainCommandGrid(
  battle: BattleState,
  onSelectSubMenu: (BattleSubMenu) -> Unit,
  onRun: () -> Unit,
) {
  val buttonPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Button(
        onClick = { onSelectSubMenu(BattleSubMenu.FIGHT) },
        enabled = battle.isPlayerTurn && !battle.isAnimating,
        contentPadding = buttonPadding,
        modifier = Modifier.weight(1f).height(52.dp).testTag("battle_fight_button"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb, contentColor = Color.White),
      ) {
        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "FIGHT",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Button(
        onClick = { onSelectSubMenu(BattleSubMenu.PARTY) },
        enabled = battle.isPlayerTurn && !battle.isAnimating,
        contentPadding = buttonPadding,
        modifier = Modifier.weight(1f).height(52.dp).testTag("battle_party_button"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldMeadow, contentColor = MidnightBg),
      ) {
        Icon(Icons.Filled.Group, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "POKÉMON",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Button(
        onClick = { onSelectSubMenu(BattleSubMenu.BAG) },
        enabled = battle.isPlayerTurn && !battle.isAnimating,
        contentPadding = buttonPadding,
        modifier = Modifier.weight(1f).height(52.dp).testTag("battle_bag_button"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = GoldenCompass, contentColor = MidnightBg),
      ) {
        Icon(Icons.Filled.Backpack, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "BAG",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }
      val canRun = !battle.isTrainerBattle && battle.isPlayerTurn && !battle.isAnimating
      OutlinedButton(
        onClick = onRun,
        enabled = canRun,
        contentPadding = buttonPadding,
        modifier = Modifier.weight(1f).height(52.dp).testTag("battle_run_button"),
        shape = MaterialTheme.shapes.medium,
        border =
          BorderStroke(
            1.dp,
            if (battle.isTrainerBattle) Color.Gray.copy(alpha = 0.35f)
            else Color.White.copy(alpha = 0.55f),
          ),
      ) {
        Icon(
          imageVector =
            if (battle.isTrainerBattle) Icons.Filled.Lock
            else Icons.AutoMirrored.Filled.DirectionsRun,
          contentDescription = null,
          tint = if (battle.isTrainerBattle) Color.Gray else Color.White,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (battle.isTrainerBattle) "NO RUN" else "RUN",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = if (battle.isTrainerBattle) Color.Gray else Color.White,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
internal fun BattleFightMenu(
  battle: BattleState,
  activeMon: OwnedPokemon?,
  onUseMove: (Int) -> Unit,
  onBack: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val moves = activeMon?.moves.orEmpty()
    val allExhausted = moves.isNotEmpty() && moves.all { it.currentPp <= 0 }
    if (allExhausted) {
      Button(
        onClick = { onUseMove(-1) },
        enabled = battle.isPlayerTurn && !battle.isAnimating,
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("battle_move_struggle"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb, contentColor = Color.White),
      ) {
        Text(
          text = "STRUGGLE (All moves out of PP • Recoil)",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }
    } else {
      moves.take(4).chunked(2).forEachIndexed { rowIdx, rowMoves ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          rowMoves.forEachIndexed { colIdx, move ->
            val moveIndex = rowIdx * 2 + colIdx
            val typeColor = pokemonTypeColor(move.type)
            val isAvailable = move.currentPp > 0
            Card(
              modifier =
                Modifier.weight(1f)
                  .defaultMinSize(minHeight = 62.dp)
                  .clip(MaterialTheme.shapes.medium)
                  .alpha(if (isAvailable) 1f else 0.48f)
                  .clickable(enabled = isAvailable && battle.isPlayerTurn && !battle.isAnimating) {
                    onUseMove(moveIndex)
                  }
                  .testTag("battle_move_$moveIndex"),
              colors =
                CardDefaults.cardColors(
                  containerColor =
                    if (isAvailable) MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                ),
              border =
                BorderStroke(
                  width = 1.5.dp,
                  color = if (isAvailable) typeColor.copy(alpha = 0.85f) else Color.Gray.copy(alpha = 0.4f),
                ),
            ) {
              Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = move.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  if (move.priority > 0) {
                    Text(
                      text = "+${move.priority} ",
                      style = MaterialTheme.typography.labelSmall,
                      color = adaptiveAccent(GoldenCompass),
                      fontWeight = FontWeight.ExtraBold,
                    )
                  }
                  Text(
                    text = move.category.take(3).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = adaptiveAccent(typeColor),
                    fontWeight = FontWeight.Bold,
                  )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  TypeBadge(move.type)
                  Spacer(modifier = Modifier.width(4.dp))
                  val powerTxt = if (move.power > 0) "P:${move.power}" else "STA"
                  val accTxt = if (move.neverMisses) "∞" else "${move.accuracy}%"
                  val ppColor =
                    when {
                      move.currentPp <= 0 -> HpRed
                      move.currentPp <= (move.maxPp / 4).coerceAtLeast(1) -> adaptiveAccent(HpAmber)
                      else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                  Text(
                    text = "$powerTxt • $accTxt • ${move.currentPp}/${move.maxPp}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (move.currentPp <= 0) FontWeight.Bold else FontWeight.Medium,
                    color = ppColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
          if (rowMoves.size == 1) Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
    BattleBackBar(onBack)
  }
}

@Composable
internal fun BattleBagMenu(
  battle: BattleState,
  inventory: List<InventoryItem>,
  onThrowBall: (String) -> Unit,
  onUsePotion: (String) -> Unit,
  onBack: () -> Unit,
) {
  val usable =
    inventory.filter {
      it.quantity > 0 &&
        (it.category == ItemCategory.POTION ||
          (it.category == ItemCategory.BALL && !battle.isTrainerBattle))
    }
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    if (usable.isEmpty()) {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
      ) {
        Text(
          text = "No usable battle items available right now.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(16.dp),
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(min = 112.dp, max = 200.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        itemsIndexed(usable) { _, item ->
          Card(
            modifier =
              Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .clip(MaterialTheme.shapes.medium)
                .clickable(enabled = battle.isPlayerTurn && !battle.isAnimating) {
                  if (item.category == ItemCategory.BALL) onThrowBall(item.itemId)
                  else onUsePotion(item.itemId)
                }
                .testTag("battle_bag_${item.itemId}"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp).fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector =
                  if (item.category == ItemCategory.BALL) Icons.Filled.CatchingPokemon
                  else Icons.Filled.MedicalServices,
                contentDescription = null,
                tint = if (item.category == ItemCategory.BALL) CrimsonOrb else adaptiveAccent(EmeraldMeadow),
                modifier = Modifier.size(22.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = item.name,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = item.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              Surface(
                shape = RoundedCornerShape(50),
                color = SapphireSky.copy(alpha = 0.16f),
              ) {
                Text(
                  text = "x${item.quantity}",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = adaptiveAccent(SapphireSky),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          }
        }
      }
    }
    BattleBackBar(onBack)
  }
}
