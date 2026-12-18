package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material.icons.filled.ShieldMoon
import androidx.compose.material.icons.filled.Signpost
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.AdventureEventKind
import com.example.domain.model.AdventurePuzzle
import com.example.domain.model.AdventureQuest
import com.example.ui.components.HealingSanctuaryDialog
import com.example.ui.components.PokeRealmPopupDialog
import com.example.ui.components.PokemonArtwork
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent
import com.example.ui.viewmodel.AdventureDialog

@Composable
fun AdventureModalsHost(
  dialog: AdventureDialog?,
  trainerBadges: Int,
  onDismiss: () -> Unit,
  onAcceptQuest: (String) -> Unit,
  onClaimQuest: (AdventureQuest, Int) -> Unit,
  onSolvePuzzle: (AdventurePuzzle, Int) -> Unit,
  onChallengeLegendary: (AdventureDialog.LegendaryConfrontation) -> Unit,
  onChallengeNpcTrainer: (AdventureDialog.NpcDialogue) -> Unit = {},
) {
  if (dialog == null) return

  when (dialog) {
    is AdventureDialog.NpcDialogue -> {
      val q = dialog.quest
      val primaryLabel =
        when {
          q != null && !dialog.questCompleted && dialog.canClaimReward -> "Claim Reward"
          q != null && !dialog.questCompleted && !dialog.questActive -> "Accept Quest"
          else -> "Close"
        }
      val primaryColor =
        when {
          q != null && !dialog.questCompleted && dialog.canClaimReward -> GoldenCompass
          else -> EmeraldMeadow
        }
      val primaryTag =
        when {
          q != null && !dialog.questCompleted && dialog.canClaimReward -> "npc_claim_quest_button"
          q != null && !dialog.questCompleted && !dialog.questActive -> "npc_accept_quest_button"
          else -> null
        }
      val hasSecondary =
        q != null && !dialog.questCompleted && (!dialog.questActive || dialog.canClaimReward)

      PokeRealmPopupDialog(
        title = dialog.npc.name,
        subtitle = dialog.npc.role.label,
        badgeText = dialog.statusLabel ?: "NPC Dialogue",
        icon = Icons.Filled.PersonPin,
        accentColor = EmeraldMeadow,
        secondaryAccent = SapphireSky,
        testTagPrefix = "npc_dialogue",
        onDismiss = onDismiss,
        primaryButtonLabel = primaryLabel,
        primaryButtonColor = primaryColor,
        primaryButtonTestTag = primaryTag,
        onPrimaryClick = {
          when {
            q != null && !dialog.questCompleted && dialog.canClaimReward ->
              onClaimQuest(q, trainerBadges)
            q != null && !dialog.questCompleted && !dialog.questActive -> onAcceptQuest(q.id)
            else -> onDismiss()
          }
        },
        secondaryButtonLabel = if (hasSecondary) "Later" else null,
        onSecondaryClick = if (hasSecondary) onDismiss else null,
      ) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, EmeraldMeadow.copy(alpha = 0.30f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text =
              dialog.resolvedDialogue
                ?: if (dialog.questCompleted) dialog.npc.completedDialogue else dialog.npc.dialogue,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(14.dp),
          )
        }

        q?.let { quest ->
          val questAccent = if (dialog.canClaimReward) GoldenCompass else SapphireSky
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = questAccent.copy(alpha = 0.12f)),
            border = BorderStroke(1.dp, questAccent.copy(alpha = 0.55f)),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text =
                  when {
                    dialog.questCompleted -> "Quest Completed: ${quest.title}"
                    dialog.canClaimReward -> "Objective Met! Claim: ${quest.title}"
                    dialog.questActive -> "Active Quest: ${quest.title}"
                    else -> "Available Quest: ${quest.title}"
                  },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = adaptiveAccent(questAccent),
              )
              Text(
                text = quest.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text =
                  "Reward: ${quest.rewardCoins} PokéCoins" +
                    (quest.rewardItemId?.let {
                      " + ${quest.rewardItemQty}x ${it.replace("_", " ").replaceFirstChar { c -> c.uppercase() }}"
                    } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = adaptiveAccent(EmeraldMeadow),
              )
            }
          }
        }

        dialog.trainerProfile?.let { profile ->
          val lead = dialog.trainerLeadSpecies
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CrimsonOrb.copy(alpha = 0.11f)),
            border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "1v1 Trainer Battle",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.ExtraBold,
                  color = CrimsonOrb,
                )
                Surface(
                  shape = RoundedCornerShape(50),
                  color = CrimsonOrb.copy(alpha = 0.2f),
                ) {
                  Text(
                    text = "${profile.team.size} Pokémon",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = CrimsonOrb,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                if (lead != null) {
                  PokemonArtwork(
                    imageUrl = lead.resolvedArtworkUrl,
                    name = lead.displayName,
                    primaryType = lead.resolvedPrimaryType,
                    size = 44.dp,
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text =
                      if (lead != null) "Lead: ${lead.displayName} Lv.${profile.leadSlot.level}"
                      else "Lead Pokémon Lv.${profile.leadSlot.level}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "\"${profile.introLine}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Button(
                onClick = { onChallengeNpcTrainer(dialog) },
                modifier =
                  Modifier.fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("npc_challenge_battle_button"),
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = CrimsonOrb,
                    contentColor = Color.White,
                  ),
              ) {
                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Challenge ${dialog.npc.name}",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }
    }

    is AdventureDialog.PuzzleChallenge -> {
      AdventurePuzzleChallengeDialog(
        dialog = dialog,
        trainerBadges = trainerBadges,
        onDismiss = onDismiss,
        onSolvePuzzle = onSolvePuzzle,
      )
    }

    is AdventureDialog.TreasureOpened -> {
      AdventureTreasureOpenedDialog(
        dialog = dialog,
        onDismiss = onDismiss,
      )
    }

    is AdventureDialog.EventTriggered -> {
      val evt = dialog.event
      val (icon, accent) =
        when (evt.kind) {
          AdventureEventKind.HIDDEN_CACHE -> Icons.Filled.MonetizationOn to GoldenCompass
          AdventureEventKind.WEATHER_SHIFT -> Icons.Filled.AutoAwesome to ExpCyan
          AdventureEventKind.MYSTERIOUS_SHRINE -> Icons.Filled.NotificationsActive to EmeraldMeadow
          else -> Icons.Filled.Explore to SapphireSky
        }
      PokeRealmPopupDialog(
        title = evt.title,
        subtitle = "Wilderness Encounter Event",
        badgeText = "World Event",
        icon = icon,
        accentColor = accent,
        secondaryAccent = SapphireSky,
        testTagPrefix = "adventure_event",
        onDismiss = onDismiss,
        primaryButtonLabel = "Continue",
        primaryButtonColor = accent,
        onPrimaryClick = onDismiss,
      ) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = evt.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(14.dp),
          )
        }
      }
    }

    is AdventureDialog.CheckpointPrompt -> {
      PokeRealmPopupDialog(
        title = "Dungeon Checkpoint",
        subtitle = dialog.locationName,
        badgeText = "Progress Saved",
        icon = Icons.Filled.TaskAlt,
        accentColor = ExpCyan,
        secondaryAccent = EmeraldMeadow,
        testTagPrefix = "checkpoint",
        onDismiss = onDismiss,
        primaryButtonLabel = "Onward!",
        primaryButtonColor = EmeraldMeadow,
        onPrimaryClick = onDismiss,
      ) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = ExpCyan.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, ExpCyan.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Party HP & PP fully restored! Your respawn checkpoint is now bound to ${dialog.locationName} (${dialog.x}, ${dialog.y}).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(14.dp),
          )
        }
      }
    }

    is AdventureDialog.SignPost -> {
      PokeRealmPopupDialog(
        title = dialog.title,
        subtitle = "Adventure Trail Guide",
        badgeText = "Signpost",
        icon = Icons.Filled.Signpost,
        accentColor = GoldenCompass,
        secondaryAccent = SapphireSky,
        testTagPrefix = "adventure_sign",
        onDismiss = onDismiss,
        primaryButtonLabel = "Close",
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
            text = dialog.message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(14.dp),
          )
        }
      }
    }

    is AdventureDialog.ShrineRestored -> {
      HealingSanctuaryDialog(
        title = "Healing Sanctuary",
        subtitle = "Sacred Sanctuary Blessing",
        message = dialog.message,
        confirmLabel = "Continue",
        testTagPrefix = "healing_sanctuary",
        onDismiss = onDismiss,
      )
    }

    is AdventureDialog.LegendaryConfrontation -> {
      PokeRealmPopupDialog(
        title = "Legendary Shrine Altar",
        subtitle = "${dialog.location.name} • Lv.${dialog.level}",
        badgeText = "Mythic Encounter",
        icon = Icons.Filled.ShieldMoon,
        accentColor = CrimsonOrb,
        secondaryAccent = GoldenCompass,
        testTagPrefix = "legendary_confrontation",
        onDismiss = onDismiss,
        primaryButtonLabel = "Awaken Guardian!",
        primaryButtonColor = CrimsonOrb,
        primaryButtonTestTag = "challenge_legendary_button",
        onPrimaryClick = { onChallengeLegendary(dialog) },
        secondaryButtonLabel = "Step Back",
        onSecondaryClick = onDismiss,
      ) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = CrimsonOrb.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "The ancient seal inside ${dialog.location.name} trembles with mythic energy!",
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Prepare your Ultra Balls and weaken the Guardian (Lv.${dialog.level}) before attempting capture.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
