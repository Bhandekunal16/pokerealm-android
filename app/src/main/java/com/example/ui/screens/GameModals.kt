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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Signpost
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.PokemonMove
import com.example.ui.components.HealingSanctuaryDialog
import com.example.ui.components.PokeRealmPopupDialog
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.TypeBadge
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.pokemonTypeColor
import com.example.ui.viewmodel.ActiveModal

@Composable
fun GameModalsHost(
  modal: ActiveModal?,
  onDismiss: () -> Unit,
  onConfirmExit: () -> Unit,
  onConfirmRunBattle: () -> Unit,
  onConfirmResetAdventure: () -> Unit = {},
  onReplaceMove: (pokemonUid: Long, slotIndex: Int, newMove: PokemonMove) -> Unit = { _, _, _ -> },
  onDeclineMove: (pokemonUid: Long, newMove: PokemonMove) -> Unit = { _, _ -> },
  onSelectEvolutionTarget: (pokemonUid: Long, targetSpeciesId: Int, consumedItemId: String?) -> Unit = { _, _, _ -> },
) {
  if (modal == null) return

  when (modal) {
    is ActiveModal.ShrineHeal -> {
      HealingSanctuaryDialog(
        title = "Healing Shrine",
        subtitle = "Ancient Shrine Blessing",
        message = modal.message,
        confirmLabel = "Awesome!",
        testTagPrefix = "healing_shrine",
        onDismiss = onDismiss,
      )
    }

    is ActiveModal.SignInfo -> {
      PokeRealmPopupDialog(
        title = modal.title,
        subtitle = "Region Field Guide",
        badgeText = "Trail Signpost",
        icon = Icons.Filled.Signpost,
        accentColor = GoldenCompass,
        secondaryAccent = SapphireSky,
        testTagPrefix = "sign_info",
        onDismiss = onDismiss,
        primaryButtonLabel = "Got it",
        primaryButtonColor = GoldenCompass,
        onPrimaryClick = onDismiss,
      ) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = modal.message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(14.dp),
          )
        }
      }
    }

    is ActiveModal.Evolution -> {
      val evoTypeColor = pokemonTypeColor(modal.afterSpecies.resolvedPrimaryType)
      PokeRealmPopupDialog(
        title = "Evolution Complete!",
        subtitle = "${modal.beforeName} evolved into ${modal.afterSpecies.displayName}",
        badgeText = "Metamorphosis",
        icon = Icons.Filled.AutoAwesome,
        accentColor = evoTypeColor,
        secondaryAccent = GoldenCompass,
        testTagPrefix = "evolution",
        onDismiss = onDismiss,
        primaryButtonLabel = "Awesome!",
        primaryButtonColor = EmeraldMeadow,
        onPrimaryClick = onDismiss,
      ) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = evoTypeColor.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, evoTypeColor.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.fillMaxWidth()
                .background(
                  Brush.radialGradient(
                    colors = listOf(evoTypeColor.copy(alpha = 0.25f), Color.Transparent)
                  )
                )
                .padding(14.dp),
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              PokemonArtwork(
                imageUrl = modal.afterSpecies.resolvedArtworkUrl,
                name = modal.afterSpecies.displayName,
                primaryType = modal.afterSpecies.resolvedPrimaryType,
                size = 128.dp,
              )
              Spacer(modifier = Modifier.height(8.dp))
              TypeBadge(type = modal.afterSpecies.resolvedPrimaryType)
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Congratulations! Your ${modal.beforeName} transformed into ${modal.afterSpecies.displayName}!",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }

    is ActiveModal.MoveLearnPrompt -> {
      val newMoveColor = pokemonTypeColor(modal.newMove.type)
      PokeRealmPopupDialog(
        title = "Learn ${modal.newMove.name}?",
        subtitle = "${modal.pokemonName} already knows 4 moves",
        badgeText = "New Move • Lv.${modal.newMove.learnLevel}",
        icon = Icons.Filled.Bolt,
        accentColor = newMoveColor,
        secondaryAccent = SapphireSky,
        testTagPrefix = "move_learn",
        onDismiss = { onDeclineMove(modal.pokemonUid, modal.newMove) },
        secondaryButtonLabel = stringResource(R.string.move_learn_decline),
        secondaryButtonTestTag = "decline_move_learn_button",
        onSecondaryClick = { onDeclineMove(modal.pokemonUid, modal.newMove) },
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = newMoveColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, newMoveColor.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = modal.newMove.name,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                TypeBadge(modal.newMove.type)
              }
              Text(
                text =
                  "${modal.newMove.category} • PWR ${if (modal.newMove.power > 0) modal.newMove.power else "Status"} • ACC ${modal.newMove.accuracy}% • PP ${modal.newMove.maxPp}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (modal.newMove.description.isNotBlank()) {
                Text(
                  text = modal.newMove.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          Text(
            text = stringResource(R.string.move_learn_prompt_subtitle),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          modal.currentMoves.forEachIndexed { index, existing ->
            val moveAccent = pokemonTypeColor(existing.type)
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
              border = BorderStroke(1.dp, moveAccent.copy(alpha = 0.45f)),
              modifier =
                Modifier.fillMaxWidth()
                  .defaultMinSize(minHeight = 48.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onReplaceMove(modal.pokemonUid, index, modal.newMove) }
                  .testTag("replace_move_slot_$index"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Replace ${existing.name}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "${existing.category} • PWR ${existing.power} • PP ${existing.currentPp}/${existing.maxPp}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                TypeBadge(existing.type)
              }
            }
          }
        }
      }
    }

    is ActiveModal.EvolutionChoice -> {
      PokeRealmPopupDialog(
        title = stringResource(R.string.evolution_choice_title),
        subtitle = "${modal.pokemonName} has multiple possible evolutions",
        badgeText = "Branching Evolution",
        icon = Icons.Filled.AutoAwesome,
        accentColor = GoldenCompass,
        secondaryAccent = EmeraldMeadow,
        testTagPrefix = "evolution_choice",
        onDismiss = onDismiss,
        secondaryButtonLabel = "Not Now",
        secondaryButtonTestTag = "dismiss_evolution_choice_button",
        onSecondaryClick = onDismiss,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          modal.options.forEach { option ->
            val artworkUrl =
              "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/${option.targetSpeciesId}.png"
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = GoldenCompass.copy(alpha = 0.12f)),
              border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.55f)),
              modifier =
                Modifier.fillMaxWidth()
                  .defaultMinSize(minHeight = 48.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .clickable {
                    onSelectEvolutionTarget(
                      modal.pokemonUid,
                      option.targetSpeciesId,
                      modal.consumedItemId,
                    )
                  }
                  .testTag("evolution_choice_${option.targetSpeciesId}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                PokemonArtwork(
                  imageUrl = artworkUrl,
                  name = option.formattedTargetName,
                  primaryType = "normal",
                  size = 48.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = option.formattedTargetName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = option.describe(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }

    is ActiveModal.NewAdventureResetConfirm -> {
      PokeRealmPopupDialog(
        title = stringResource(R.string.new_adventure_reset_title),
        subtitle = "Overwrite Existing Progress?",
        badgeText = "New Journey",
        icon = Icons.Filled.Refresh,
        accentColor = CrimsonOrb,
        secondaryAccent = GoldenCompass,
        testTagPrefix = "new_adventure_reset",
        onDismiss = onDismiss,
        primaryButtonLabel = stringResource(R.string.new_adventure_reset_confirm),
        primaryButtonColor = CrimsonOrb,
        primaryButtonTestTag = "confirm_reset_adventure_button",
        onPrimaryClick = onConfirmResetAdventure,
        secondaryButtonLabel = stringResource(R.string.cancel),
        onSecondaryClick = onDismiss,
      ) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.30f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.new_adventure_reset_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(14.dp),
          )
        }
      }
    }

    is ActiveModal.ExitConfirm -> {
      PokeRealmPopupDialog(
        title = stringResource(R.string.exit_dialog_title),
        subtitle = "Save & Exit Confirmation",
        badgeText = "Leave Game",
        icon = Icons.AutoMirrored.Filled.ExitToApp,
        accentColor = CrimsonOrb,
        secondaryAccent = GoldenCompass,
        testTagPrefix = "exit_confirm",
        onDismiss = onDismiss,
        primaryButtonLabel = stringResource(R.string.exit_confirm),
        primaryButtonColor = CrimsonOrb,
        primaryButtonTestTag = "confirm_exit_button",
        onPrimaryClick = onConfirmExit,
        secondaryButtonLabel = stringResource(R.string.cancel),
        onSecondaryClick = onDismiss,
      ) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.30f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.exit_dialog_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(14.dp),
          )
        }
      }
    }

    is ActiveModal.BattleRunConfirm -> {
      PokeRealmPopupDialog(
        title = stringResource(R.string.battle_run_confirm_title),
        subtitle = "Escape Wild Encounter?",
        badgeText = "Battle Retreat",
        icon = Icons.AutoMirrored.Filled.DirectionsRun,
        accentColor = ExpCyan,
        secondaryAccent = CrimsonOrb,
        testTagPrefix = "battle_run_confirm",
        onDismiss = onDismiss,
        primaryButtonLabel = "Retreat",
        primaryButtonColor = CrimsonOrb,
        primaryButtonTestTag = "confirm_run_battle_button",
        onPrimaryClick = {
          onDismiss()
          onConfirmRunBattle()
        },
        secondaryButtonLabel = stringResource(R.string.cancel),
        onSecondaryClick = onDismiss,
      ) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, ExpCyan.copy(alpha = 0.30f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.battle_run_confirm_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(14.dp),
          )
        }
      }
    }
  }
}
