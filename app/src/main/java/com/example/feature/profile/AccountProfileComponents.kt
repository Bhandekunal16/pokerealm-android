package com.example.feature.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent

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
              modifier = Modifier.weight(1f).padding(end = 8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = "Google Authenticated",
                tint = adaptiveAccent(EmeraldMeadow),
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
            val actionPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            Button(
              onClick = onSyncNow,
              enabled = !isBusy && isOnline && syncStatus !is CloudSyncStatus.Syncing,
              contentPadding = actionPadding,
              modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("cloud_sync_now_button"),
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
              Text("Cloud Sync", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
              onClick = onRequestLogout,
              enabled = !isBusy,
              contentPadding = actionPadding,
              modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("logout_button"),
            ) {
              Icon(
                Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Sign Out", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
          }

          OutlinedButton(
            onClick = onRequestDeleteAccount,
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("delete_account_button"),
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
              tint = adaptiveAccent(GoldenCompass),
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
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("link_google_button"),
            colors = ButtonDefaults.buttonColors(containerColor = SapphireSky),
          ) {
            Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.link_google_account))
          }

          OutlinedButton(
            onClick = onRequestLogout,
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("guest_exit_button"),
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

  val inkTint = adaptiveAccent(tint)
  Surface(
    shape = RoundedCornerShape(50),
    color = tint.copy(alpha = 0.16f),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(icon, contentDescription = null, tint = inkTint, modifier = Modifier.size(14.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, color = inkTint, maxLines = 1)
    }
  }
}
