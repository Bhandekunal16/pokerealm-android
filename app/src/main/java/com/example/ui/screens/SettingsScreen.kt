package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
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
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
  val emeraldAccentText = if (isDarkSurface) EmeraldMeadow else lerp(EmeraldMeadow, MidnightBg, 0.45f)
  val sapphireAccentText = if (isDarkSurface) SapphireSky else lerp(SapphireSky, MidnightBg, 0.35f)
  val goldAccentText = if (isDarkSurface) GoldenCompass else lerp(GoldenCompass, MidnightBg, 0.48f)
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
              text = "Game & Settings",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Audio, display, notifications & save data",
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
      // Hero Configuration Overview Banner
      item {
        Card(
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.25.dp, SapphireSky.copy(alpha = 0.45f)),
          elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
          modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    colors =
                      listOf(
                        SapphireSky.copy(alpha = if (isDarkSurface) 0.28f else 0.18f),
                        EmeraldMeadow.copy(alpha = if (isDarkSurface) 0.20f else 0.14f),
                        MaterialTheme.colorScheme.surface,
                      )
                  )
                )
                .padding(18.dp)
          ) {
            Canvas(modifier = Modifier.matchParentSize()) {
              val emblemCenter = Offset(size.width * 0.90f, size.height * 0.40f)
              drawCircle(
                color = SapphireSky.copy(alpha = 0.11f),
                radius = size.height * 0.56f,
                center = emblemCenter,
                style = Stroke(width = 7f),
              )
              drawCircle(
                color = EmeraldMeadow.copy(alpha = 0.12f),
                radius = size.height * 0.30f,
                center = emblemCenter,
                style = Stroke(width = 5f),
              )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  shape = CircleShape,
                  color = SapphireSky.copy(alpha = if (isDarkSurface) 0.24f else 0.18f),
                  border = BorderStroke(1.5.dp, SapphireSky.copy(alpha = 0.65f)),
                  modifier = Modifier.size(48.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.Settings,
                      contentDescription = null,
                      tint = sapphireAccentText,
                      modifier = Modifier.size(24.dp),
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = trainerName?.let { "$it's Control Center" } ?: "Trainer Control Center",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text =
                      "$trainerBadges/4 Regional Badges • " +
                        if (isCloudAccount) "Cloud-linked profile" else "Guest local profile",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                StatusSummaryPill(
                  icon = Icons.AutoMirrored.Filled.VolumeUp,
                  text = "Audio $volumePct%",
                  accent = ExpCyan,
                  isDarkSurface = isDarkSurface,
                )
                StatusSummaryPill(
                  icon = if (settings.darkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                  text = if (settings.darkTheme) "Dark Theme" else "Light Theme",
                  accent = GoldenCompass,
                  isDarkSurface = isDarkSurface,
                )
                StatusSummaryPill(
                  icon = Icons.Filled.Fullscreen,
                  text = if (settings.immersiveMode) "Immersive On" else "Standard Bars",
                  accent = EmeraldMeadow,
                  isDarkSurface = isDarkSurface,
                )
              }
            }
          }
        }
      }

      // Section 1: Audio & Soundscapes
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
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = ExpCyan.copy(alpha = if (isDarkSurface) 0.18f else 0.14f),
                  modifier = Modifier.size(36.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector =
                        if (volumePct == 0) Icons.AutoMirrored.Filled.VolumeOff
                        else Icons.AutoMirrored.Filled.VolumeUp,
                      contentDescription = null,
                      tint = if (isDarkSurface) ExpCyan else lerp(ExpCyan, MidnightBg, 0.45f),
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
                Column {
                  Text(
                    text = "Master Audio Volume",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "Adjust overall BGM and SFX loudness",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Surface(
                shape = RoundedCornerShape(50),
                color = SapphireSky.copy(alpha = if (isDarkSurface) 0.20f else 0.14f),
                border = BorderStroke(1.dp, SapphireSky.copy(alpha = 0.45f)),
              ) {
                Text(
                  text = "$volumePct%",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = sapphireAccentText,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            Slider(
              value = settings.audioVolume,
              onValueChange = onSetVolume,
              colors =
                SliderDefaults.colors(
                  thumbColor = SapphireSky,
                  activeTrackColor = SapphireSky,
                  inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
              modifier = Modifier.fillMaxWidth().testTag("slider_audio_volume"),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Mute",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "50%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "100%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Section 2: Display & Immersion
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

      // Section 3: Feedback & Alerts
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

      // Section 4: Save & Backup Controls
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
                text = "Save Game Now",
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

      // Section 5: About & Legal (Credits & Acknowledgements)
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

      // Version Footer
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

@Composable
private fun SettingsSectionCard(
  title: String,
  subtitle: String,
  headerIcon: ImageVector,
  accentColor: Color,
  isDarkSurface: Boolean,
  content: @Composable () -> Unit,
) {
  val accentTextColor = if (isDarkSurface) accentColor else lerp(accentColor, MidnightBg, 0.42f)

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .background(accentColor.copy(alpha = if (isDarkSurface) 0.10f else 0.08f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = headerIcon,
          contentDescription = null,
          tint = accentTextColor,
          modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      HorizontalDivider(color = accentColor.copy(alpha = 0.25f))
      content()
    }
  }
}

@Composable
private fun SettingsToggleRow(
  icon: ImageVector,
  title: String,
  description: String,
  checked: Boolean,
  accentColor: Color,
  isDarkSurface: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  val iconTint = if (isDarkSurface) accentColor else lerp(accentColor, MidnightBg, 0.42f)

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .defaultMinSize(minHeight = 64.dp)
        .clip(RoundedCornerShape(4.dp))
        .clickable { onCheckedChange(!checked) }
        .padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = accentColor.copy(alpha = if (isDarkSurface) 0.18f else 0.14f),
      modifier = Modifier.size(36.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = MidnightBg,
          checkedTrackColor = accentColor,
          checkedBorderColor = accentColor,
        ),
      modifier = Modifier.minimumInteractiveComponentSize().testTag(testTag),
    )
  }
}

@Composable
private fun StatusSummaryPill(
  icon: ImageVector,
  text: String,
  accent: Color,
  isDarkSurface: Boolean,
) {
  val textColor = if (isDarkSurface) accent else lerp(accent, MidnightBg, 0.45f)
  Surface(
    shape = RoundedCornerShape(50),
    color = accent.copy(alpha = if (isDarkSurface) 0.16f else 0.13f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = textColor,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = textColor,
        maxLines = 1,
      )
    }
  }
}
