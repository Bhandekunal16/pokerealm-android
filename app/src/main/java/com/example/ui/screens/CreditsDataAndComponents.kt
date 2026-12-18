package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.adaptiveAccent

internal data class CreditListItem(
  val name: String,
  val detail: String,
  val license: String,
)

internal val VERIFIED_LIBRARIES =
  listOf(
    CreditListItem("Kotlin & Coroutines", "Language & async flows (JetBrains)", "Apache-2.0"),
    CreditListItem("Jetpack Compose & Material 3", "Declarative Android UI & icons (Google)", "Apache-2.0"),
    CreditListItem("AndroidX Room (v7)", "Local SQLite persistence & migrations", "Apache-2.0"),
    CreditListItem("AndroidX Paging 3", "Paged Pokédex catalog loading", "Apache-2.0"),
    CreditListItem("AndroidX WorkManager", "Scheduled background catalog sync", "Apache-2.0"),
    CreditListItem("AndroidX DataStore", "Typed key-value preferences storage", "Apache-2.0"),
    CreditListItem("AndroidX Navigation & Lifecycle", "State & lifecycle integration", "Apache-2.0"),
    CreditListItem("AndroidX Credential Manager & Google ID", "Google Sign-In authentication flow", "Apache-2.0"),
    CreditListItem("Firebase Auth & Cloud Firestore", "Cloud account & save sync SDKs", "Apache-2.0"),
    CreditListItem("Retrofit, OkHttp & Moshi", "HTTPS networking & JSON support (Square)", "Apache-2.0"),
    CreditListItem("Coil Compose", "Image loading & disk/memory caching", "Apache-2.0"),
    CreditListItem("JUnit 4 & Robolectric", "Automated unit & Android JVM testing", "EPL-1.0 / MIT"),
  )

internal val VERIFIED_ASSETS =
  listOf(
    CreditListItem("JetBrains Mono", "Bundled monospace font (res/font)", "SIL OFL 1.1"),
    CreditListItem("Outfit", "Bundled display font (res/font)", "SIL OFL 1.1"),
    CreditListItem("Plus Jakarta Sans", "Bundled UI font (res/font)", "SIL OFL 1.1"),
    CreditListItem("Synthesized Audio (SoundEngine)", "Procedural chiptune BGM & SFX", "Original code"),
    CreditListItem("2.5D Overworld Tiles & Sprites", "Procedural Compose Canvas graphics", "Original code"),
    CreditListItem(
      "External Pokémon Artwork & Sprites",
      "PokeAPI/sprites mirror (raw.githubusercontent.com)",
      "Third-party IP — rights belong to respective owners",
    ),
  )

/** Opens an external HTTPS URL via Android's supported browser [Intent.ACTION_VIEW]. */
internal fun openExternalHttpsUrl(context: Context, url: String): Boolean {
  if (!url.startsWith("https://", ignoreCase = true)) return false
  val intent =
    Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
      addCategory(Intent.CATEGORY_BROWSABLE)
      if (context !is Activity) {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    }
  return runCatching {
    context.startActivity(intent)
    true
  }.getOrDefault(false)
}

@Composable
internal fun ExternalLinkButton(
  url: String,
  hint: String,
  accentColor: Color,
  isDarkSurface: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  val linkColor = adaptiveAccent(accentColor)
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = accentColor.copy(alpha = if (isDarkSurface) 0.16f else 0.10f),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.50f)),
    modifier =
      Modifier.fillMaxWidth()
        .defaultMinSize(minHeight = 48.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = url,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = linkColor,
          textDecoration = TextDecoration.Underline,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = hint,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
        contentDescription = "$hint: $url",
        tint = linkColor,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
internal fun CreditSectionCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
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
          imageVector = icon,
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
internal fun CreditEntryRow(
  entry: CreditListItem,
  isDarkSurface: Boolean,
  accentColor: Color,
) {
  val badgeColor = adaptiveAccent(accentColor)
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = entry.name,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = entry.detail,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Surface(
      shape = RoundedCornerShape(50),
      color = accentColor.copy(alpha = if (isDarkSurface) 0.14f else 0.10f),
      border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
    ) {
      Text(
        text = entry.license,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        color = badgeColor,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp).widthIn(max = 136.dp),
      )
    }
  }
}
