package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpAmber
import com.example.ui.theme.SapphireSky
import kotlinx.coroutines.launch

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

      item(key = "disclaimer") {
        CreditSectionCard(
          title = stringResource(R.string.credits_disclaimer_heading),
          subtitle = stringResource(R.string.credits_disclaimer_subtitle),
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

      item(key = "footer") {
        Text(
          text = stringResource(R.string.credits_footer_note),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 2.dp, bottom = 12.dp).testTag("credits_footer"),
        )
      }
    }
  }
}
