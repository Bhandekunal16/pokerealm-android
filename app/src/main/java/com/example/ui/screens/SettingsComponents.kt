package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.prefs.GameSettings
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsHeroBanner(
  trainerName: String?,
  trainerBadges: Int,
  isCloudAccount: Boolean,
  settings: GameSettings,
  volumePct: Int,
  isDarkSurface: Boolean,
) {
  val sapphireAccentText = adaptiveAccent(SapphireSky)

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

@Composable
internal fun MasterVolumeControl(
  audioVolume: Float,
  volumePct: Int,
  isDarkSurface: Boolean,
  onSetVolume: (Float) -> Unit,
) {
  val sapphireAccentText = adaptiveAccent(SapphireSky)
  val cyanAccentText = adaptiveAccent(ExpCyan)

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
        modifier = Modifier.weight(1f).padding(end = 8.dp),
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
              tint = cyanAccentText,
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
      value = audioVolume,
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

@Composable
internal fun SettingsSectionCard(
  title: String,
  subtitle: String,
  headerIcon: ImageVector,
  accentColor: Color,
  isDarkSurface: Boolean,
  content: @Composable () -> Unit,
) {
  val accentTextColor = adaptiveAccent(accentColor)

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
internal fun SettingsToggleRow(
  icon: ImageVector,
  title: String,
  description: String,
  checked: Boolean,
  accentColor: Color,
  isDarkSurface: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  val iconTint = adaptiveAccent(accentColor)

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
internal fun StatusSummaryPill(
  icon: ImageVector,
  text: String,
  accent: Color,
  isDarkSurface: Boolean,
) {
  val textColor = adaptiveAccent(accent)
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
