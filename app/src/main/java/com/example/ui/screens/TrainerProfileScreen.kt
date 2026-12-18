package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AuthSessionState
import com.example.domain.model.CloudSyncStatus
import com.example.domain.model.TrainerProfile
import com.example.feature.profile.AccountManagementCard
import com.example.nativefeatures.ShareHelper
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent

@Composable
fun TrainerProfileScreen(
  trainer: TrainerProfile,
  partyCount: Int,
  totalOwned: Int,
  sessionState: AuthSessionState,
  syncStatus: CloudSyncStatus,
  isOnline: Boolean,
  isAuthBusy: Boolean,
  onSaveGame: () -> Unit,
  onOpenSettings: () -> Unit,
  onStartNewGame: () -> Unit,
  onSyncNow: () -> Unit,
  onLinkGoogle: () -> Unit,
  onRequestLogout: () -> Unit,
  onRequestDeleteAccount: () -> Unit,
  onOpenPvpBattle: () -> Unit = {},
) {
  val context = LocalContext.current

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      AccountManagementCard(
        sessionState = sessionState,
        syncStatus = syncStatus,
        isOnline = isOnline,
        isBusy = isAuthBusy,
        onSyncNow = onSyncNow,
        onLinkGoogle = onLinkGoogle,
        onRequestLogout = onRequestLogout,
        onRequestDeleteAccount = onRequestDeleteAccount,
        modifier = Modifier.widthIn(max = 640.dp),
      )
    }

    item {
      Card(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.45f)),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.SportsEsports,
              contentDescription = null,
              tint = CrimsonOrb,
              modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.trainer_pvp_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
              )
              Text(
                text = stringResource(R.string.trainer_pvp_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Button(
            onClick = onOpenPvpBattle,
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
            modifier =
              Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("trainer_pvp_battle_button"),
          ) {
            Icon(imageVector = Icons.Filled.SportsEsports, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.trainer_pvp_cta), fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    item {
      Card(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.5f)),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(
                text = stringResource(R.string.trainer_card_label),
                style = MaterialTheme.typography.labelSmall,
                color = adaptiveAccent(GoldenCompass),
                maxLines = 1,
              )
              Text(
                text = trainer.name,
                style = MaterialTheme.typography.headlineLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "Badges: ${trainer.badges} / 4 • Coins: ${trainer.coins}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(
              onClick = onOpenSettings,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("trainer_settings_button"),
            ) {
              Icon(Icons.Filled.Settings, contentDescription = "Open Settings")
            }
          }

          val fontScale = LocalDensity.current.fontScale
          BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useTwoByTwo = maxWidth < 400.dp || fontScale > 1.15f
            if (useTwoByTwo) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  StatChip(label = "Steps", value = "${trainer.stepsWalked}", modifier = Modifier.weight(1f))
                  StatChip(label = "Wins", value = "${trainer.battlesWon}", modifier = Modifier.weight(1f))
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  StatChip(label = "Caught", value = "$totalOwned", modifier = Modifier.weight(1f))
                  StatChip(label = "Party", value = "$partyCount/6", modifier = Modifier.weight(1f))
                }
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                StatChip(label = "Steps", value = "${trainer.stepsWalked}", modifier = Modifier.weight(1f))
                StatChip(label = "Wins", value = "${trainer.battlesWon}", modifier = Modifier.weight(1f))
                StatChip(label = "Caught", value = "$totalOwned", modifier = Modifier.weight(1f))
                StatChip(label = "Party", value = "$partyCount/6", modifier = Modifier.weight(1f))
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val btnPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            Button(
              onClick = {
                ShareHelper.shareText(
                  context = context,
                  subject = "${trainer.name}'s PokéRealm Trainer Card",
                  text =
                    "Trainer ${trainer.name} in PokéRealm: ${trainer.badges}/4 Regional Badges, $totalOwned Pokémon collected, ${trainer.battlesWon} battles won!",
                )
              },
              contentPadding = btnPadding,
              modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("share_trainer_button"),
              colors = ButtonDefaults.buttonColors(containerColor = SapphireSky),
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.trainer_share_card),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
            OutlinedButton(
              onClick = onSaveGame,
              contentPadding = btnPadding,
              modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("manual_save_button"),
            ) {
              Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.trainer_save_game),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    item {
      Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
        Text(stringResource(R.string.trainer_achievements_heading), style = MaterialTheme.typography.titleLarge)
      }
    }

    items(
      count = trainer.achievements.size,
      key = { index -> trainer.achievements[index].id },
    ) { index ->
      val ach = trainer.achievements[index]
      Card(
        modifier =
          Modifier.widthIn(max = 640.dp)
            .fillMaxWidth()
            .testTag("trainer_achievement_${ach.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border =
          BorderStroke(
            1.dp,
            if (ach.unlocked) EmeraldMeadow.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline,
          ),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = if (ach.unlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
            contentDescription = if (ach.unlocked) "Unlocked" else "Locked",
            tint = if (ach.unlocked) adaptiveAccent(EmeraldMeadow) else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = ach.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = if (ach.unlocked) FontWeight.Bold else FontWeight.Medium,
            )
            Text(
              text = ach.description,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    item {
      OutlinedButton(
        onClick = onStartNewGame,
        modifier =
          Modifier.widthIn(max = 640.dp)
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(top = 6.dp)
            .testTag("restart_journey_button"),
        border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.6f)),
      ) {
        Icon(Icons.Filled.Refresh, contentDescription = null, tint = CrimsonOrb)
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.trainer_restart_adventure), color = CrimsonOrb)
      }
    }
  }
}
