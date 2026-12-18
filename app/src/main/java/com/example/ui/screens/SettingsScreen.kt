package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.prefs.GameSettings
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpAmber
import com.example.ui.theme.HpGreen
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  settings: GameSettings,
  trainerName: String?,
  trainerBadges: Int,
  isOnline: Boolean,
  isCloudAccount: Boolean,
  snackbarHostState: SnackbarHostState,
  onBack: () -> Unit,
  onSetBgm: (Boolean) -> Unit,
  onSetSfx: (Boolean) -> Unit,
  onSetVolume: (Float) -> Unit,
  onSetHaptics: (Boolean) -> Unit,
  onSetNotifications: (Boolean) -> Unit,
  onSetImmersive: (Boolean) -> Unit,
  onSetDarkTheme: (Boolean) -> Unit,
  onSaveGame: () -> Unit,
) {
  var showCredits by rememberSaveable { mutableStateOf(false) }

  if (showCredits) {
    CreditsAcknowledgementsScreen(onBack = { showCredits = false })
    return
  }

  BackHandler(onBack = onBack)

  val notifPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
      onResult = { granted -> onSetNotifications(granted) },
    )

  val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
  val emeraldAccentText = adaptiveAccent(EmeraldMeadow)
  val sapphireAccentText = adaptiveAccent(SapphireSky)
  val goldAccentText = adaptiveAccent(GoldenCompass)
  val volumePct = (settings.audioVolume * 100f).roundToInt().coerceIn(0, 100)

  Scaffold(
    modifier = Modifier.fillMaxSize().testTag("settings_screen"),
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
          ),
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("settings_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
            )
          }
        },
        title = {
          Column {
            Text(
              text = stringResource(R.string.settings_title),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = stringResource(R.string.settings_subtitle),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        actions = {
          Surface(
            shape = RoundedCornerShape(50),
            color =
              if (isOnline) EmeraldMeadow.copy(alpha = if (isDarkSurface) 0.18f else 0.14f)
              else HpAmber.copy(alpha = if (isDarkSurface) 0.18f else 0.14f),
            border =
              BorderStroke(
                1.dp,
                if (isOnline) EmeraldMeadow.copy(alpha = 0.55f) else HpAmber.copy(alpha = 0.55f),
              ),
            modifier = Modifier.padding(end = 12.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = if (isOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                contentDescription = null,
                tint = if (isOnline) emeraldAccentText else goldAccentText,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = if (isOnline) "Online" else "Offline",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isOnline) emeraldAccentText else goldAccentText,
              )
            }
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item {
        SettingsHeroBanner(
          trainerName = trainerName,
          trainerBadges = trainerBadges,
          isCloudAccount = isCloudAccount,
          settings = settings,
          volumePct = volumePct,
          isDarkSurface = isDarkSurface,
        )
      }

      item {
        SettingsSectionCard(
          title = "Audio & Soundscapes",
          subtitle = "Music, battle sound effects & volume balance",
          headerIcon = Icons.Filled.Tune,
          accentColor = SapphireSky,
          isDarkSurface = isDarkSurface,
        ) {
          SettingsToggleRow(
            icon = Icons.Filled.MusicNote,
            title = "Background Music (BGM)",
            description = "Play ambient town, route & adventure soundtrack",
            checked = settings.bgmEnabled,
            accentColor = SapphireSky,
            isDarkSurface = isDarkSurface,
            testTag = "toggle_bgm",
            onCheckedChange = onSetBgm,
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          SettingsToggleRow(
            icon = Icons.Filled.GraphicEq,
            title = "Battle & Step SFX",
            description = "Sound effects for footsteps, attacks & captures",
            checked = settings.sfxEnabled,
            accentColor = ExpCyan,
            isDarkSurface = isDarkSurface,
            testTag = "toggle_sfx",
            onCheckedChange = onSetSfx,
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          MasterVolumeControl(
            audioVolume = settings.audioVolume,
            volumePct = volumePct,
            isDarkSurface = isDarkSurface,
            onSetVolume = onSetVolume,
          )
        }
      }

      item {
        SettingsSectionCard(
          title = "Display & Immersion",
          subtitle = "Theme contrast and fullscreen gameplay layout",
          headerIcon = Icons.Filled.Palette,
          accentColor = GoldenCompass,
          isDarkSurface = isDarkSurface,
        ) {
          SettingsToggleRow(
            icon = if (settings.darkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
            title = "Dark RPG Theme",
            description = "Deep Midnight Slate UI optimized for vibrant type accents",
            checked = settings.darkTheme,
            accentColor = GoldenCompass,
            isDarkSurface = isDarkSurface,
            testTag = "toggle_dark_theme",
            onCheckedChange = onSetDarkTheme,
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          SettingsToggleRow(
            icon = Icons.Filled.Fullscreen,
            title = "Immersive Fullscreen",
            description = "Hide Android status & navigation bars while exploring",
            checked = settings.immersiveMode,
            accentColor = EmeraldMeadow,
            isDarkSurface = isDarkSurface,
            testTag = "toggle_immersive",
            onCheckedChange = onSetImmersive,
          )
        }
      }

      item {
        SettingsSectionCard(
          title = "Feedback & Notifications",
          subtitle = "Tactile response and milestone alerts",
          headerIcon = Icons.Filled.NotificationsActive,
          accentColor = EmeraldMeadow,
          isDarkSurface = isDarkSurface,
        ) {
          SettingsToggleRow(
            icon = Icons.Filled.Vibration,
            title = "Haptic Feedback",
            description = "Feel crisp vibrations on movement, battle hits & catches",
            checked = settings.hapticsEnabled,
            accentColor = EmeraldMeadow,
            isDarkSurface = isDarkSurface,
            testTag = "toggle_haptics",
            onCheckedChange = onSetHaptics,
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          SettingsToggleRow(
            icon = Icons.Filled.NotificationsActive,
            title = "Achievement Notifications",
            description = "Show Android notifications when badges or achievements unlock",
            checked = settings.notificationsEnabled,
            accentColor = HpGreen,
            isDarkSurface = isDarkSurface,
            testTag = "toggle_notifications",
            onCheckedChange = { wantEnable ->
              if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              } else {
                onSetNotifications(wantEnable)
              }
            },
          )
        }
      }

      item {
        SettingsSectionCard(
          title = "Save & Backup",
          subtitle = "Persist trainer progress, party & inventory",
          headerIcon = Icons.Filled.Save,
          accentColor = HpGreen,
          isDarkSurface = isDarkSurface,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text =
                when {
                  isCloudAccount && isOnline ->
                    "Saves your current trainer coordinates, party, Pokédex, and Adventure progress locally and pushes an instant Cloud backup."
                  isCloudAccount ->
                    "Saves progress locally on this device and queues a Cloud sync automatically when your connection returns."
                  else ->
                    "Saves your current trainer coordinates, party, Pokédex, and Adventure progress directly on this device."
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
              onClick = onSaveGame,
              shape = RoundedCornerShape(14.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = EmeraldMeadow,
                  contentColor = MidnightBg,
                ),
              contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("settings_save_game"),
            ) {
              Icon(
                imageVector = Icons.Filled.Save,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.settings_save_now),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      item {
        SettingsSectionCard(
          title = stringResource(R.string.settings_about_title),
          subtitle = stringResource(R.string.settings_about_subtitle),
          headerIcon = Icons.Filled.Info,
          accentColor = SapphireSky,
          isDarkSurface = isDarkSurface,
        ) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable { showCredits = true }
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("settings_credits_button"),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = SapphireSky.copy(alpha = if (isDarkSurface) 0.18f else 0.14f),
              modifier = Modifier.size(36.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.Info,
                  contentDescription = null,
                  tint = sapphireAccentText,
                  modifier = Modifier.size(20.dp),
                )
              }
            }

            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = stringResource(R.string.credits_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.credits_row_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = stringResource(R.string.credits_title),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      item {
        Text(
          text = "PokéRealm v${BuildConfig.VERSION_NAME}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
        )
      }
    }
  }
}
