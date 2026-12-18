package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.battle.StatusCondition
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokemonSpecies
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpGreen
import com.example.ui.theme.HpRed
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.pokemonTypeColor
import com.example.ui.theme.rememberAdaptiveLayoutMetrics

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PokemonInfoDialog(
  mon: OwnedPokemon,
  species: PokemonSpecies?,
  onDismiss: () -> Unit,
  onEvolveNow: (() -> Unit)? = null,
  onTransfer: (() -> Unit)? = null,
) {
  val primaryColor = pokemonTypeColor(mon.primaryType)
  val secondaryColor = mon.secondaryType?.let { pokemonTypeColor(it) } ?: primaryColor
  val paddedId = if (mon.speciesId < 1000) "#${mon.speciesId.toString().padStart(3, '0')}" else "#${mon.speciesId}"
  val isLead = mon.isInParty && mon.partySlot == 0
  val expFraction = (mon.exp.toFloat() / mon.expForNextLevel.coerceAtLeast(1).toFloat()).coerceIn(0.04f, 1f)
  val animatedExp by animateFloatAsState(
    targetValue = expFraction,
    animationSpec = tween(durationMillis = 420),
    label = "dialog_exp_anim",
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
  ) {
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(vertical = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      val metrics = rememberAdaptiveLayoutMetrics()
      val isCompact = metrics.useCompactDialogHeader
      val bodyPad = if (metrics.isNarrowPhone) 12.dp else 16.dp

      Card(
        shape = RoundedCornerShape(if (metrics.isNarrowPhone) 20.dp else 26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = metrics.dialogHorizontalPadding)
            .widthIn(max = 520.dp)
            .heightIn(max = metrics.dialogMaxHeight)
            .testTag("pokemon_info_dialog"),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          PokemonInfoHeader(
            mon = mon,
            paddedId = paddedId,
            isLead = isLead,
            primaryColor = primaryColor,
            secondaryColor = secondaryColor,
            compact = isCompact,
            onDismiss = onDismiss,
          )

          Column(
            modifier =
              Modifier.weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = bodyPad, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                HpProgressBar(currentHp = mon.currentHp, maxHp = mon.maxHp, height = 10.dp, showLabel = true)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Box(
                    modifier =
                      Modifier.fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                  ) {
                    Box(
                      modifier =
                        Modifier.fillMaxHeight()
                          .fillMaxWidth(animatedExp)
                          .clip(RoundedCornerShape(50))
                          .background(Brush.horizontalGradient(listOf(SapphireSky, ExpCyan)))
                    )
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = "EXP ${mon.exp} / ${mon.expForNextLevel}",
                      style = MaterialTheme.typography.labelSmall,
                      color = adaptiveAccent(ExpCyan),
                      fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                      text = "${(mon.expForNextLevel - mon.exp).coerceAtLeast(0)} to next Lv",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }

            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (mon.statusCondition != StatusCondition.NONE) {
                InfoHighlightPill(
                  icon = Icons.Filled.Bolt,
                  label = "Status: ${mon.statusCondition.displayName}",
                  accent = HpRed,
                )
              }
              InfoHighlightPill(
                icon = Icons.Filled.AutoAwesome,
                label = "Ability: ${mon.abilityName}",
                accent = EmeraldMeadow,
              )
              InfoHighlightPill(
                icon = Icons.Filled.Favorite,
                label = "Friendship: ${mon.friendship}/255",
                accent = CrimsonOrb,
              )
              InfoHighlightPill(
                icon = Icons.Filled.Explore,
                label = "Met in ${mon.caughtBiome}",
                accent = SapphireSky,
              )
              species?.resolvedEvolutions?.forEach { evo ->
                InfoHighlightPill(
                  icon = Icons.Filled.Bolt,
                  label = "Evo: ${evo.describe()}",
                  accent = GoldenCompass,
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "Combat Stats",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                StatMeterRow(icon = Icons.Filled.Favorite, label = "Max HP", value = mon.maxHp, color = HpGreen)
                StatMeterRow(icon = Icons.Filled.Bolt, label = "Attack", value = mon.attack, color = CrimsonOrb)
                StatMeterRow(icon = Icons.Filled.Shield, label = "Defense", value = mon.defense, color = SapphireSky)
                StatMeterRow(icon = Icons.Filled.AutoAwesome, label = "Sp. Atk", value = mon.specialAttack, color = Color(0xFFA855F7))
                StatMeterRow(icon = Icons.Filled.Shield, label = "Sp. Def", value = mon.specialDefense, color = EmeraldMeadow)
                StatMeterRow(icon = Icons.Filled.Speed, label = "Speed", value = mon.speed, color = GoldenCompass)
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(primaryColor))
                Text(
                  text = "Known Moves (${mon.moves.size})",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }

              if (mon.moves.isEmpty()) {
                Text(
                  text = "No moves learned yet.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              } else {
                mon.moves.forEach { move ->
                  MoveInfoCard(move = move)
                }
              }
            }
          }

          PokemonInfoFooter(
            primaryColor = primaryColor,
            compact = isCompact,
            narrow = metrics.isNarrowPhone,
            onTransfer = onTransfer,
            onEvolveNow = onEvolveNow,
            onDismiss = onDismiss,
          )
        }
      }
    }
  }
}
