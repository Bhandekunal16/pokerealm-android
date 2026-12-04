package com.example.feature.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AuthSessionState
import com.example.domain.model.CloudSyncStatus
import com.example.domain.model.SignOutBackupWarning
import com.example.domain.model.SyncConflictInfo
import com.example.domain.repository.SyncMergeResolution
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountManagementCard(
  sessionState: AuthSessionState,
  syncStatus: CloudSyncStatus,
  isOnline: Boolean,
  isBusy: Boolean,
  onSyncNow: () -> Unit,
  onLinkGoogle: () -> Unit,
  onRequestLogout: () -> Unit,
  onRequestDeleteAccount: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.extraLarge,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        1.dp,
        if (sessionState is AuthSessionState.Authenticated) SapphireSky.copy(alpha = 0.55f)
        else GoldenCompass.copy(alpha = 0.45f),
      ),
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      when (sessionState) {
        is AuthSessionState.Authenticated -> {
          val user = sessionState.user
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = "Google Authenticated",
                tint = EmeraldMeadow,
                modifier = Modifier.size(28.dp),
              )
              Column {
                Text(
                  text = user.displayName.ifBlank { "Google Trainer" },
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (user.email.isNotBlank()) {
                  Text(
                    text = user.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
            SyncBadge(syncStatus = syncStatus, isOnline = isOnline)
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = onSyncNow,
              enabled = !isBusy && isOnline && syncStatus !is CloudSyncStatus.Syncing,
              modifier = Modifier.weight(1f).testTag("cloud_sync_now_button"),
              colors = ButtonDefaults.buttonColors(containerColor = SapphireSky),
            ) {
              if (syncStatus is CloudSyncStatus.Syncing) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                  color = Color.White,
                )
              } else {
                Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
              }
              Spacer(modifier = Modifier.width(6.dp))
              Text("Cloud Sync", maxLines = 1, softWrap = false)
            }
            OutlinedButton(
              onClick = onRequestLogout,
              enabled = !isBusy,
              modifier = Modifier.weight(1f).testTag("logout_button"),
            ) {
              Icon(
                Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Sign Out", maxLines = 1, softWrap = false)
            }
          }

          OutlinedButton(
            onClick = onRequestDeleteAccount,
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().testTag("delete_account_button"),
            border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.65f)),
          ) {
            Icon(
              Icons.Filled.DeleteForever,
              contentDescription = null,
              tint = CrimsonOrb,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Delete Account & Cloud Data", color = CrimsonOrb)
          }
        }

        AuthSessionState.Guest -> {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.PersonOutline,
              contentDescription = "Guest Session",
              tint = GoldenCompass,
              modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Guest Trainer (Local Device)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Progress is saved locally in Room. Link Google to enable Cloud Firestore backup & cross-device restore.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Button(
            onClick = onLinkGoogle,
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().testTag("link_google_button"),
            colors = ButtonDefaults.buttonColors(containerColor = SapphireSky),
          ) {
            Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.link_google_account))
          }

          OutlinedButton(
            onClick = onRequestLogout,
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().testTag("guest_exit_button"),
          ) {
            Icon(
              Icons.AutoMirrored.Filled.Logout,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Return to Sign-In Screen")
          }
        }

        else -> Unit
      }
    }
  }
}

@Composable
private fun SyncBadge(syncStatus: CloudSyncStatus, isOnline: Boolean) {
  val (label, tint, icon) =
    when {
      syncStatus is CloudSyncStatus.Syncing -> Triple("Syncing...", SapphireSky, Icons.Filled.CloudSync)
      !isOnline || syncStatus is CloudSyncStatus.PendingOffline ->
        Triple("Queued Offline", GoldenCompass, Icons.Filled.CloudOff)
      syncStatus is CloudSyncStatus.Error -> Triple("Retry Needed", CrimsonOrb, Icons.Filled.CloudOff)
      syncStatus is CloudSyncStatus.Synced ->
        Triple("Synced v${syncStatus.syncVersion}", EmeraldMeadow, Icons.Filled.CloudDone)
      else -> Triple("Cloud Ready", EmeraldMeadow, Icons.Filled.CloudDone)
    }

  Surface(
    shape = RoundedCornerShape(50),
    color = tint.copy(alpha = 0.16f),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
  }
}

@Composable
fun LogoutConfirmationDialog(
  isGuest: Boolean,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  com.example.ui.components.PokeRealmPopupDialog(
    title = if (isGuest) "Leave Guest Session?" else stringResource(R.string.logout_title),
    subtitle = if (isGuest) "Local Device Progress" else "Cloud Account Session",
    badgeText = "Sign Out",
    icon = Icons.AutoMirrored.Filled.Logout,
    accentColor = CrimsonOrb,
    secondaryAccent = GoldenCompass,
    testTagPrefix = "logout",
    onDismiss = onDismiss,
    primaryButtonLabel = if (isGuest) "Exit Guest Mode" else stringResource(R.string.logout_confirm),
    primaryButtonColor = CrimsonOrb,
    primaryButtonTestTag = "confirm_logout_button",
    onPrimaryClick = onConfirm,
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
        text =
          if (isGuest) {
            "Your local guest save will be cleared if you switch accounts. Link a Google account first if you want cloud backup."
          } else {
            stringResource(R.string.logout_message)
          },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(14.dp),
      )
    }
  }
}

@Composable
fun DeleteAccountConfirmationDialog(
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  com.example.ui.components.PokeRealmPopupDialog(
    title = stringResource(R.string.delete_account_title),
    subtitle = "Permanent Action",
    badgeText = "Account Removal",
    icon = Icons.Filled.DeleteForever,
    accentColor = CrimsonOrb,
    secondaryAccent = CrimsonOrb,
    testTagPrefix = "delete_account",
    onDismiss = onDismiss,
    primaryButtonLabel = stringResource(R.string.delete_account_confirm),
    primaryButtonColor = CrimsonOrb,
    primaryButtonTestTag = "confirm_delete_account_button",
    onPrimaryClick = onConfirm,
    secondaryButtonLabel = stringResource(R.string.cancel),
    onSecondaryClick = onDismiss,
  ) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = CrimsonOrb.copy(alpha = 0.12f),
      border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.40f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = stringResource(R.string.delete_account_message),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(14.dp),
      )
    }
  }
}

@Composable
fun SignOutBackupFailedDialog(
  warning: SignOutBackupWarning,
  onRetryBackup: () -> Unit,
  onSignOutWithoutBackup: () -> Unit,
  onDismiss: () -> Unit,
) {
  com.example.ui.components.PokeRealmPopupDialog(
    title = "Cloud Backup Failed",
    subtitle = "Local Progress Preserved",
    badgeText = "Save Protection",
    icon = Icons.Filled.WarningAmber,
    accentColor = GoldenCompass,
    secondaryAccent = CrimsonOrb,
    testTagPrefix = "signout_backup_warning",
    onDismiss = onDismiss,
    primaryButtonLabel = "Retry Backup",
    primaryButtonColor = SapphireSky,
    primaryButtonTestTag = "retry_backup_signout_button",
    onPrimaryClick = onRetryBackup,
    secondaryButtonLabel = "Keep Playing",
    secondaryButtonTestTag = "cancel_signout_warning_button",
    onSecondaryClick = onDismiss,
  ) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = GoldenCompass.copy(alpha = 0.14f),
      border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.45f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "Your local save has NOT been backed up to Cloud Firestore, so you are still signed in and your device progress is safe.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = warning.reason,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    OutlinedButton(
      onClick = onSignOutWithoutBackup,
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.2.dp, CrimsonOrb.copy(alpha = 0.65f)),
      modifier =
        Modifier.fillMaxWidth()
          .defaultMinSize(minHeight = 48.dp)
          .testTag("force_signout_without_backup_button"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.Logout,
        contentDescription = null,
        tint = CrimsonOrb,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "Sign Out Without Backup (Deletes Local Save)",
        color = CrimsonOrb,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun SyncConflictDialog(
  conflict: SyncConflictInfo,
  onChooseResolution: (SyncMergeResolution) -> Unit,
) {
  val formatter = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
  val localTime = formatter.format(Date(conflict.localLastSavedAt))
  val cloudTime = formatter.format(Date(conflict.cloudBundle.trainer.lastSavedAt))
  val cloudDiscovered = conflict.cloudBundle.adventureProgress?.discoveredLocationIds?.size ?: 1

  com.example.ui.components.PokeRealmPopupDialog(
    title = "Choose Save File to Keep",
    subtitle = "Cloud & Local Saves Differ",
    badgeText = "Save Conflict",
    icon = Icons.Filled.CloudSync,
    accentColor = SapphireSky,
    secondaryAccent = EmeraldMeadow,
    testTagPrefix = "sync_conflict",
    dismissible = false,
    onDismiss = {},
    primaryButtonLabel = "Use Cloud Save",
    primaryButtonColor = SapphireSky,
    primaryButtonTestTag = "conflict_use_cloud_button",
    onPrimaryClick = { onChooseResolution(SyncMergeResolution.USE_CLOUD) },
    secondaryButtonLabel = "Keep Local",
    secondaryButtonTestTag = "conflict_upload_local_button",
    onSecondaryClick = { onChooseResolution(SyncMergeResolution.UPLOAD_LOCAL) },
  ) {
    Text(
      text = conflict.reason,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Card(
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = SapphireSky.copy(alpha = 0.12f)),
      border = BorderStroke(1.dp, SapphireSky.copy(alpha = 0.45f)),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = "Cloud Save (v${conflict.cloudBundle.syncVersion})",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.ExtraBold,
          color = SapphireSky,
        )
        Text(
          text =
            "Trainer: ${conflict.cloudBundle.trainer.name} • ${conflict.cloudBundle.ownedPokemon.size} Pokémon • ${conflict.cloudBundle.trainer.badges} Badges",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            "${conflict.cloudBundle.trainer.coins} Coins • ${conflict.cloudBundle.trainer.stepsWalked} Steps • $cloudDiscovered Regions • $cloudTime",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Card(
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = EmeraldMeadow.copy(alpha = 0.12f)),
      border = BorderStroke(1.dp, EmeraldMeadow.copy(alpha = 0.45f)),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = "This Device (Local, synced base v${conflict.lastSyncedCloudVersion})",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.ExtraBold,
          color = EmeraldMeadow,
        )
        Text(
          text =
            "Trainer: ${conflict.localTrainerName} • ${conflict.localCaughtCount} Pokémon • ${conflict.localBadges} Badges",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            "${conflict.localCoins} Coins • ${conflict.localStepsWalked} Steps • ${conflict.localAdventureDiscoveredCount} Regions • $localTime",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
