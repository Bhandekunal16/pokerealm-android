package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.Group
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.battle.StatusCondition
import com.example.domain.model.BattleOutcome
import com.example.domain.model.BattleState
import com.example.domain.model.BattleSubMenu
import com.example.domain.model.InventoryItem
import com.example.domain.model.ItemCategory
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
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.pokemonTypeColor
import kotlin.math.roundToInt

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
  val enemyShake = remember { Animatable(0f) }
  val playerShake = remember { Animatable(0f) }
  val ballBounce = remember { Animatable(0f) }

  LaunchedEffect(battle.enemyHitTrigger) {
    if (battle.enemyHitTrigger > 0) {
      repeat(4) { i ->
        enemyShake.animateTo(if (i % 2 == 0) 14f else -14f, tween(55))
      }
      enemyShake.animateTo(0f, tween(55))
    }
  }

  LaunchedEffect(battle.playerHitTrigger) {
    if (battle.playerHitTrigger > 0) {
      repeat(4) { i ->
        playerShake.animateTo(if (i % 2 == 0) -14f else 14f, tween(55))
      }
      playerShake.animateTo(0f, tween(55))
    }
  }

  LaunchedEffect(battle.captureBallShakes) {
    if (battle.captureBallShakes > 0) {
      ballBounce.animateTo(-16f, tween(120))
      ballBounce.animateTo(16f, tween(120))
      ballBounce.animateTo(0f, tween(120))
    }
  }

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
                MidnightBg.copy(alpha = 0.42f),
                MidnightBg.copy(alpha = 0.28f),
                MidnightBg.copy(alpha = 0.88f),
              )
            )
          )
    )

    Column(
      modifier =
        Modifier.fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(16.dp)
          .widthIn(max = 620.dp)
          .align(Alignment.Center),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top Banner + Enemy Status
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.55f),
          ) {
            Text(
              text =
                if (battle.isTrainerBattle) "${battle.trainerName} • ${battle.zoneName}"
                else "Wild Encounter • ${battle.zoneName}",
              style = MaterialTheme.typography.labelSmall,
              color = GoldenCompass,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
          if (battle.isTrainerBattle && battle.enemyRoster.isNotEmpty()) {
            Surface(
              shape = RoundedCornerShape(50),
              color = Color.Black.copy(alpha = 0.55f),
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
                        .background(if (member.isFainted) Color.Gray.copy(alpha = 0.45f) else CrimsonOrb)
                  )
                }
              }
            }
          }
        }

        // Enemy HUD + Sprite
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Card(
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = battle.enemySpecies.displayName,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Lv.${battle.enemyLevel}",
                  style = MaterialTheme.typography.labelLarge,
                  color = GoldenCompass,
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TypeBadge(battle.enemySpecies.resolvedPrimaryType)
                battle.enemySpecies.secondaryType?.let { TypeBadge(it) }
                if (battle.enemyStatus != StatusCondition.NONE) {
                  StatusConditionBadge(battle.enemyStatus)
                }
              }
              Spacer(modifier = Modifier.height(8.dp))
              HpProgressBar(currentHp = battle.enemyCurrentHp, maxHp = battle.enemyMaxHp)
            }
          }

          Spacer(modifier = Modifier.width(12.dp))

          Box(
            modifier =
              Modifier.size(124.dp)
                .offset { IntOffset(enemyShake.value.roundToInt(), 0) },
            contentAlignment = Alignment.Center,
          ) {
            if (battle.isThrowingBall) {
              Box(
                modifier =
                  Modifier.size(56.dp)
                    .offset { IntOffset(ballBounce.value.roundToInt(), 0) }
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
            }
          }
        }
      }

      // Player Pokémon Sprite + HUD
      if (activeMon != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.size(116.dp)
                .offset { IntOffset(playerShake.value.roundToInt(), 0) },
            contentAlignment = Alignment.Center,
          ) {
            PokemonArtwork(
              imageUrl = activeMon.artworkUrl,
              name = activeMon.displayName,
              primaryType = activeMon.primaryType,
              size = 110.dp,
            )
          }

          Spacer(modifier = Modifier.width(12.dp))

          Card(
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
            border = BorderStroke(1.dp, EmeraldMeadow.copy(alpha = 0.6f)),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = activeMon.displayName,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Lv.${activeMon.level}",
                  style = MaterialTheme.typography.labelLarge,
                  color = EmeraldMeadow,
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TypeBadge(activeMon.primaryType)
                activeMon.secondaryType?.let { TypeBadge(it) }
                if (battle.playerStatus != StatusCondition.NONE) {
                  StatusConditionBadge(battle.playerStatus)
                }
              }
              Spacer(modifier = Modifier.height(8.dp))
              HpProgressBar(currentHp = activeMon.currentHp, maxHp = activeMon.maxHp)
              Spacer(modifier = Modifier.height(5.dp))
              val expFrac =
                (activeMon.exp.toFloat() / activeMon.expForNextLevel.coerceAtLeast(1)).coerceIn(0f, 1f)
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
              ) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth(expFrac)
                      .height(4.dp)
                      .background(ExpCyan)
                )
              }
            }
          }
        }
      }

      // Battle Log + Responsive Command Deck
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Text(
            text = battle.battleLog,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(14.dp).testTag("battle_log_text"),
          )
        }

        if (battle.outcome != BattleOutcome.ONGOING) {
          Button(
            onClick = onFinishBattle,
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("battle_continue_button"),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldMeadow, contentColor = MidnightBg),
          ) {
            Text(
              text = "Continue Adventure",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        } else {
          when (battle.subMenu) {
            BattleSubMenu.MAIN -> {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Button(
                    onClick = { onSelectSubMenu(BattleSubMenu.FIGHT) },
                    enabled = battle.isPlayerTurn && !battle.isAnimating,
                    modifier = Modifier.weight(1f).height(54.dp).testTag("battle_fight_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
                  ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("FIGHT", style = MaterialTheme.typography.titleMedium)
                  }
                  Button(
                    onClick = { onSelectSubMenu(BattleSubMenu.BAG) },
                    enabled = battle.isPlayerTurn && !battle.isAnimating,
                    modifier = Modifier.weight(1f).height(54.dp).testTag("battle_bag_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldenCompass, contentColor = MidnightBg),
                  ) {
                    Icon(Icons.Filled.Backpack, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("BAG", style = MaterialTheme.typography.titleMedium)
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Button(
                    onClick = { onSelectSubMenu(BattleSubMenu.PARTY) },
                    enabled = battle.isPlayerTurn && !battle.isAnimating,
                    modifier = Modifier.weight(1f).height(54.dp).testTag("battle_party_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldMeadow, contentColor = MidnightBg),
                  ) {
                    Icon(Icons.Filled.Group, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PARTY", style = MaterialTheme.typography.titleMedium)
                  }
                  OutlinedButton(
                    onClick = onRun,
                    enabled = battle.isPlayerTurn && !battle.isAnimating,
                    modifier = Modifier.weight(1f).height(54.dp).testTag("battle_run_button"),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                  ) {
                    Icon(Icons.AutoMirrored.Filled.DirectionsRun, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("RUN", style = MaterialTheme.typography.titleMedium, color = Color.White)
                  }
                }
              }
            }

            BattleSubMenu.FIGHT -> {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val moves = activeMon?.moves.orEmpty()
                moves.chunked(2).forEachIndexed { rowIdx, rowMoves ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    rowMoves.forEachIndexed { colIdx, move ->
                      val moveIndex = rowIdx * 2 + colIdx
                      val typeColor = pokemonTypeColor(move.type)
                      Card(
                        modifier =
                          Modifier.weight(1f)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(enabled = move.currentPp > 0 && battle.isPlayerTurn && !battle.isAnimating) {
                              onUseMove(moveIndex)
                            }
                            .testTag("battle_move_$moveIndex"),
                        colors =
                          CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                          ),
                        border = BorderStroke(1.5.dp, typeColor.copy(alpha = 0.7f)),
                      ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                          ) {
                            Text(
                              text = move.name,
                              style = MaterialTheme.typography.labelLarge,
                              color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                              text = move.category.take(4).uppercase(),
                              style = MaterialTheme.typography.labelSmall,
                              color = typeColor,
                              fontWeight = FontWeight.Bold,
                            )
                          }
                          Spacer(modifier = Modifier.height(4.dp))
                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                          ) {
                            TypeBadge(move.type)
                            val powerTxt = if (move.power > 0) "PWR ${move.power}" else "STATUS"
                            val accTxt = if (move.neverMisses) "∞" else "${move.accuracy}%"
                            Text(
                              text = "$powerTxt • $accTxt • ${move.currentPp}/${move.maxPp}",
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
                        }
                      }
                    }
                    if (rowMoves.size == 1) Spacer(modifier = Modifier.weight(1f))
                  }
                }
                BattleBackBar { onSelectSubMenu(BattleSubMenu.MAIN) }
              }
            }

            BattleSubMenu.BAG -> {
              val usable =
                inventory.filter {
                  it.quantity > 0 && (it.category == ItemCategory.BALL || it.category == ItemCategory.POTION)
                }
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyColumn(
                  modifier = Modifier.fillMaxWidth().height(150.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  itemsIndexed(usable) { _, item ->
                    Card(
                      modifier =
                        Modifier.fillMaxWidth()
                          .clip(MaterialTheme.shapes.medium)
                          .clickable {
                            if (item.category == ItemCategory.BALL) onThrowBall(item.itemId)
                            else onUsePotion(item.itemId)
                          }
                          .testTag("battle_bag_${item.itemId}"),
                      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                      Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(item.name, style = MaterialTheme.typography.titleMedium)
                          Text(
                            item.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        Surface(
                          shape = RoundedCornerShape(50),
                          color = SapphireSky.copy(alpha = 0.2f),
                        ) {
                          Text(
                            text = "x${item.quantity}",
                            style = MaterialTheme.typography.labelLarge,
                            color = SapphireSky,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                          )
                        }
                      }
                    }
                  }
                }
                BattleBackBar { onSelectSubMenu(BattleSubMenu.MAIN) }
              }
            }

            BattleSubMenu.PARTY -> {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyColumn(
                  modifier = Modifier.fillMaxWidth().height(150.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  itemsIndexed(party) { idx, mon ->
                    val canSwitch = !mon.isFainted && idx != battle.activePartyIndex
                    Card(
                      modifier =
                        Modifier.fillMaxWidth()
                          .clip(MaterialTheme.shapes.medium)
                          .clickable(enabled = canSwitch) { onSwitchPokemon(idx) }
                          .testTag("battle_switch_$idx"),
                      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                      border =
                        BorderStroke(
                          1.dp,
                          if (idx == battle.activePartyIndex) EmeraldMeadow else MaterialTheme.colorScheme.outline,
                        ),
                    ) {
                      Row(
                        modifier = Modifier.padding(10.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text =
                              "${mon.displayName} Lv.${mon.level}" +
                                if (idx == battle.activePartyIndex) " (Active)" else "",
                            style = MaterialTheme.typography.titleMedium,
                          )
                          Spacer(modifier = Modifier.height(4.dp))
                          HpProgressBar(currentHp = mon.currentHp, maxHp = mon.maxHp, height = 6.dp)
                        }
                      }
                    }
                  }
                }
                BattleBackBar { onSelectSubMenu(BattleSubMenu.MAIN) }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BattleBackBar(onBack: () -> Unit) {
  OutlinedButton(
    onClick = onBack,
    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("battle_submenu_back"),
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
  ) {
    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
    Spacer(modifier = Modifier.width(6.dp))
    Text("Back to Battle Menu", color = Color.White, style = MaterialTheme.typography.labelLarge)
  }
}

@Composable
private fun StatusConditionBadge(status: StatusCondition) {
  val tint =
    when (status) {
      StatusCondition.BURN -> HpRed
      StatusCondition.POISON -> Color(0xFFA855F7)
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
