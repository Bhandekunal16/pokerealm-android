package com.example.feature.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.ConnectivityBadge
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.rememberAdaptiveLayoutMetrics

@Composable
fun AuthRestoringScreen() {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MidnightBg)
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
      modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.app_icon_pokerealm),
        contentDescription = "PokéRealm emblem",
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(88.dp).clip(CircleShape),
      )
      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.headlineLarge,
        color = Color.White,
      )
      CircularProgressIndicator(color = CrimsonOrb, modifier = Modifier.size(32.dp))
      Text(
        text = "Restoring Trainer Session...",
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.78f),
      )
    }
  }
}

@Composable
fun WelcomeAuthScreen(
  uiState: AuthUiState,
  isOnline: Boolean,
  onGoogleSignIn: () -> Unit,
  onPlayAsGuest: () -> Unit,
  onDismissError: () -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize().background(MidnightBg)) {
    Image(
      painter = painterResource(id = R.drawable.img_hero_adventure),
      contentDescription = "PokéRealm world illustration",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  MidnightBg.copy(alpha = 0.55f),
                  MidnightBg.copy(alpha = 0.78f),
                  MidnightBg.copy(alpha = 0.96f),
                )
            )
          )
    )

    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
      val metrics = rememberAdaptiveLayoutMetrics()
      val isCompactPortrait = !metrics.isLandscape && (metrics.isNarrowPhone || metrics.maxHeight < 640.dp)

      if (metrics.isTwoColumnLandscape) {
        val compactLandscape = metrics.maxHeight < 460.dp
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            modifier =
              Modifier.widthIn(max = 980.dp)
                .fillMaxSize()
                .padding(horizontal = metrics.horizontalPadding, vertical = metrics.verticalPadding),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(
              modifier = Modifier.weight(1f).fillMaxHeight(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
              ) {
                Text(
                  text = "TRAINER ACCOUNT",
                  style = MaterialTheme.typography.labelSmall,
                  color = GoldenCompass,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
              }
              Spacer(modifier = Modifier.height(if (compactLandscape) 8.dp else 14.dp))
              Image(
                painter = painterResource(id = R.drawable.app_icon_pokerealm),
                contentDescription = "PokéRealm emblem",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(if (compactLandscape) 64.dp else 88.dp).clip(CircleShape),
              )
              Spacer(modifier = Modifier.height(if (compactLandscape) 8.dp else 12.dp))
              Text(
                text = stringResource(R.string.app_name),
                style =
                  if (compactLandscape) MaterialTheme.typography.headlineLarge
                  else MaterialTheme.typography.displayMedium,
                color = Color.White,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Sign in with Google to sync your Trainer Profile, Party & Pokédex across devices, or play offline as a Guest.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
              )
            }

            Column(
              modifier =
                Modifier.weight(1.1f)
                  .verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 10.dp else 12.dp),
              horizontalAlignment = Alignment.End,
            ) {
              ConnectivityBadge(isOnline = isOnline, isSyncing = uiState.isBusy, onDarkContainer = true)
              WelcomeAuthActionsSection(
                uiState = uiState,
                compact = compactLandscape,
                onGoogleSignIn = onGoogleSignIn,
                onPlayAsGuest = onPlayAsGuest,
                onDismissError = onDismissError,
              )
            }
          }
        }
      } else {
        val safeHeight = maxHeight
        Column(
          modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Column(
            modifier =
              Modifier.widthIn(max = 520.dp)
                .fillMaxWidth()
                .heightIn(min = safeHeight)
                .padding(
                  horizontal = metrics.horizontalPadding,
                  vertical = if (isCompactPortrait) 16.dp else 24.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
              ) {
                Text(
                  text = "TRAINER ACCOUNT",
                  style = MaterialTheme.typography.labelSmall,
                  color = GoldenCompass,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
              }
              ConnectivityBadge(isOnline = isOnline, isSyncing = uiState.isBusy, onDarkContainer = true)
            }

            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.padding(vertical = if (isCompactPortrait) 8.dp else 14.dp),
            ) {
              Image(
                painter = painterResource(id = R.drawable.app_icon_pokerealm),
                contentDescription = "PokéRealm emblem",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(if (isCompactPortrait) 70.dp else 92.dp).clip(CircleShape),
              )
              Spacer(modifier = Modifier.height(if (isCompactPortrait) 8.dp else 14.dp))
              Text(
                text = stringResource(R.string.app_name),
                style =
                  if (isCompactPortrait) MaterialTheme.typography.headlineLarge
                  else MaterialTheme.typography.displayLarge,
                color = Color.White,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Sign in with Google to sync your Trainer Profile, Party & Pokédex across devices, or play offline as a Guest.",
                style =
                  if (isCompactPortrait) MaterialTheme.typography.bodyMedium
                  else MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
              )
            }

            WelcomeAuthActionsSection(
              uiState = uiState,
              compact = isCompactPortrait,
              onGoogleSignIn = onGoogleSignIn,
              onPlayAsGuest = onPlayAsGuest,
              onDismissError = onDismissError,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WelcomeAuthActionsSection(
  uiState: AuthUiState,
  compact: Boolean,
  onGoogleSignIn: () -> Unit,
  onPlayAsGuest: () -> Unit,
  onDismissError: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
  ) {
    uiState.errorMessage?.let { error ->
      Card(
        colors = CardDefaults.cardColors(containerColor = CrimsonOrb.copy(alpha = 0.22f)),
        border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.7f)),
        shape = MaterialTheme.shapes.medium,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = error,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            modifier = Modifier.weight(1f),
          )
          TextButton(
            onClick = onDismissError,
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
          ) {
            Text("Dismiss", color = GoldenCompass)
          }
        }
      }
    }

    uiState.statusMessage?.let { status ->
      Card(
        colors = CardDefaults.cardColors(containerColor = EmeraldMeadow.copy(alpha = 0.18f)),
        border = BorderStroke(1.dp, EmeraldMeadow.copy(alpha = 0.6f)),
        shape = MaterialTheme.shapes.medium,
      ) {
        Text(
          text = status,
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White,
          modifier = Modifier.fillMaxWidth().padding(10.dp),
        )
      }
    }

    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
      shape = MaterialTheme.shapes.large,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(if (compact) 10.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(Icons.Filled.CloudDone, contentDescription = null, tint = adaptiveAccent(EmeraldMeadow))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Cloud Save & Multi-Device Restore",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Backed by Firebase Auth & Firestore. Guests can link Google anytime without losing progress.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    Button(
      onClick = onGoogleSignIn,
      enabled = !uiState.isBusy,
      modifier =
        Modifier.fillMaxWidth()
          .defaultMinSize(minHeight = if (compact) 48.dp else 56.dp)
          .testTag("google_signin_button"),
      shape = MaterialTheme.shapes.medium,
      colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
    ) {
      if (uiState.isBusy) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          strokeWidth = 2.dp,
          color = Color.White,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = uiState.busyMessage ?: "Signing in...",
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      } else {
        Icon(Icons.Filled.VerifiedUser, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.sign_in_google),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    OutlinedButton(
      onClick = onPlayAsGuest,
      enabled = !uiState.isBusy,
      modifier =
        Modifier.fillMaxWidth()
          .defaultMinSize(minHeight = if (compact) 48.dp else 52.dp)
          .testTag("guest_mode_button"),
      shape = MaterialTheme.shapes.medium,
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
    ) {
      Icon(Icons.Filled.PersonOutline, contentDescription = null, tint = Color.White)
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = stringResource(R.string.play_as_guest),
        color = Color.White,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
