package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpAmber
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SapphireSky
import kotlinx.coroutines.launch

private data class CreditListItem(
  val name: String,
  val detail: String,
  val license: String,
)

private val VERIFIED_LIBRARIES =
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

private val VERIFIED_ASSETS =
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditsAcknowledgementsScreen(
  onBack: () -> Unit,
  onOpenExternalUrl: ((String) -> Boolean)? = null,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f

  val freeApiUrl = stringResource(R.string.credits_api_url)
  val pokeApiUrl = stringResource(R.string.credits_pokeapi_url)
  val linkErrorMsg = stringResource(R.string.credits_link_open_error)

  val launchUrl: (String) -> Unit = { url ->
    val opened = onOpenExternalUrl?.invoke(url) ?: openExternalHttpsUrl(context, url)
    if (!opened) {
      scope.launch { snackbarHostState.showSnackbar(linkErrorMsg) }
    }
  }

  Scaffold(
    modifier = Modifier.fillMaxSize().testTag("credits_screen"),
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
              Modifier.minimumInteractiveComponentSize().testTag("credits_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.credits_back_desc),
            )
          }
        },
        title = {
          Column {
            Text(
              text = stringResource(R.string.credits_title),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "PokéRealm v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("credits_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // A. Free API Server
      item(key = "free_api_server") {
        CreditSectionCard(
          title = stringResource(R.string.credits_api_heading),
          subtitle = stringResource(R.string.credits_api_subtitle),
          icon = Icons.Filled.Cloud,
          accentColor = SapphireSky,
          isDarkSurface = isDarkSurface,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = stringResource(R.string.credits_api_body),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ExternalLinkButton(
              url = freeApiUrl,
              hint = stringResource(R.string.credits_api_open_hint),
              accentColor = SapphireSky,
              isDarkSurface = isDarkSurface,
              testTag = "credits_free_api_link",
              onClick = { launchUrl(freeApiUrl) },
            )
          }
        }
      }

      // B. PokéAPI
      item(key = "pokeapi") {
        CreditSectionCard(
          title = stringResource(R.string.credits_pokeapi_heading),
          subtitle = stringResource(R.string.credits_pokeapi_subtitle),
          icon = Icons.Filled.Storage,
          accentColor = ExpCyan,
          isDarkSurface = isDarkSurface,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = stringResource(R.string.credits_pokeapi_body),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ExternalLinkButton(
              url = pokeApiUrl,
              hint = stringResource(R.string.credits_api_open_hint),
              accentColor = ExpCyan,
              isDarkSurface = isDarkSurface,
              testTag = "credits_pokeapi_link",
              onClick = { launchUrl(pokeApiUrl) },
            )
          }
        }
      }

      // C. Pokémon Universe & Characters
      item(key = "pokemon_universe") {
        CreditSectionCard(
          title = stringResource(R.string.credits_pokemon_heading),
          subtitle = stringResource(R.string.credits_pokemon_subtitle),
          icon = Icons.Filled.AutoAwesome,
          accentColor = GoldenCompass,
          isDarkSurface = isDarkSurface,
        ) {
          Text(
            text = stringResource(R.string.credits_pokemon_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }

      // D. Open-Source Libraries & Frameworks
      item(key = "open_source_libraries") {
        CreditSectionCard(
          title = stringResource(R.string.credits_libraries_heading),
          subtitle = stringResource(R.string.credits_libraries_subtitle),
          icon = Icons.Filled.Code,
          accentColor = EmeraldMeadow,
          isDarkSurface = isDarkSurface,
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            VERIFIED_LIBRARIES.forEachIndexed { index, entry ->
              CreditEntryRow(
                entry = entry,
                isDarkSurface = isDarkSurface,
                accentColor = EmeraldMeadow,
              )
              if (index < VERIFIED_LIBRARIES.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
              }
            }
          }
        }
      }

      // E. Fonts, Art & Audio Assets
      item(key = "fonts_art_audio") {
        CreditSectionCard(
          title = stringResource(R.string.credits_assets_heading),
          subtitle = stringResource(R.string.credits_assets_subtitle),
          icon = Icons.Filled.Palette,
          accentColor = SapphireSky,
          isDarkSurface = isDarkSurface,
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            VERIFIED_ASSETS.forEachIndexed { index, entry ->
              CreditEntryRow(
                entry = entry,
                isDarkSurface = isDarkSurface,
                accentColor = SapphireSky,
              )
              if (index < VERIFIED_ASSETS.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
              }
            }
          }
        }
      }

      // F. Disclaimer
      item(key = "disclaimer") {
        CreditSectionCard(
          title = stringResource(R.string.credits_disclaimer_heading),
          subtitle = "Intellectual property & non-affiliation notice",
          icon = Icons.Filled.Gavel,
          accentColor = HpAmber,
          isDarkSurface = isDarkSurface,
        ) {
          Text(
            text = stringResource(R.string.credits_disclaimer_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }

      // Footer
      item(key = "footer") {
        Text(
          text = "See CREDITS.md in the release package for the full API chain, licenses & asset inventory.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 2.dp, bottom = 12.dp).testTag("credits_footer"),
        )
      }
    }
  }
}

@Composable
private fun ExternalLinkButton(
  url: String,
  hint: String,
  accentColor: Color,
  isDarkSurface: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  val linkColor = if (isDarkSurface) accentColor else lerp(accentColor, MidnightBg, 0.40f)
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
private fun CreditSectionCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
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
private fun CreditEntryRow(
  entry: CreditListItem,
  isDarkSurface: Boolean,
  accentColor: Color,
) {
  val badgeColor = if (isDarkSurface) accentColor else lerp(accentColor, MidnightBg, 0.45f)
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
