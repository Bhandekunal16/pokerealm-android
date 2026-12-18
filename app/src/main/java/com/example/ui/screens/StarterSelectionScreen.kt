package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SeedCatalog
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.StarterCatalogConfig
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.TypeBadge
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.pokemonTypeColor
import com.example.ui.theme.rememberAdaptiveLayoutMetrics

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StarterSelectionScreen(
  starters: List<PokemonSpecies> =
    StarterCatalogConfig.filterEligibleStarters(SeedCatalog.initialSpecies.associateBy { it.id }),
  isSubmitting: Boolean = false,
  onBack: () -> Unit,
  onBeginJourney: (trainerName: String, starterSpeciesId: Int) -> Unit,
) {
  var selectedId by rememberSaveable {
    mutableIntStateOf(starters.firstOrNull { it.id == 4 }?.id ?: starters.firstOrNull()?.id ?: 4)
  }
  var trainerName by rememberSaveable { mutableStateOf("Ashwin") }

  BoxWithConstraints(
    modifier =
      androidx.compose.ui.Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing),
  ) {
    val metrics = rememberAdaptiveLayoutMetrics()

    Column(
      modifier =
        Modifier.fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = metrics.horizontalPadding, vertical = metrics.verticalPadding),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(modifier = Modifier.widthIn(max = if (metrics.isLandscape) 860.dp else 600.dp).fillMaxWidth()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          IconButton(
            onClick = onBack,
            enabled = !isSubmitting,
            modifier = Modifier.testTag("starter_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = MaterialTheme.colorScheme.onBackground,
            )
          }
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = stringResource(R.string.choose_starter_title),
            style =
              if (metrics.isNarrowPhone) MaterialTheme.typography.headlineSmall
              else MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
          )
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = stringResource(R.string.choose_starter_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
          value = trainerName,
          onValueChange = { if (it.length <= 16) trainerName = it },
          label = { Text(stringResource(R.string.trainer_name_label)) },
          enabled = !isSubmitting,
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("trainer_name_input"),
          shape = MaterialTheme.shapes.medium,
        )

        Spacer(modifier = Modifier.height(14.dp))
        starters.forEach { starter ->
          val isSelected = starter.id == selectedId
          val primaryType = starter.resolvedPrimaryType
          val typeColor = pokemonTypeColor(primaryType)
          Card(
            modifier =
              Modifier.fillMaxWidth()
                .padding(vertical = 6.dp)
                .clip(MaterialTheme.shapes.large)
                .clickable(enabled = !isSubmitting) { selectedId = starter.id }
                .testTag("starter_card_${starter.name}"),
            shape = MaterialTheme.shapes.large,
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (isSelected) typeColor.copy(alpha = 0.14f)
                  else MaterialTheme.colorScheme.surface
              ),
            border =
              BorderStroke(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) typeColor else MaterialTheme.colorScheme.outline,
              ),
          ) {
            Row(
              modifier = Modifier.padding(if (metrics.isNarrowPhone) 10.dp else 14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              PokemonArtwork(
                imageUrl = starter.resolvedArtworkUrl,
                name = starter.displayName,
                primaryType = primaryType,
                size = if (metrics.isNarrowPhone) 68.dp else 84.dp,
              )
              Spacer(modifier = Modifier.width(if (metrics.isNarrowPhone) 10.dp else 12.dp))
              Column(modifier = Modifier.weight(1f)) {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = starter.displayName,
                    style =
                      if (metrics.isNarrowPhone) MaterialTheme.typography.titleMedium
                      else MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.CenterVertically),
                  )
                  Text(
                    text = starter.paddedId,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (isSelected) {
                    Surface(
                      shape = RoundedCornerShape(50),
                      color = typeColor.copy(alpha = 0.22f),
                    ) {
                      Text(
                        text = "SELECTED",
                        style = MaterialTheme.typography.labelSmall,
                        color = typeColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                  }
                }
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  TypeBadge(primaryType)
                  starter.secondaryType?.let { TypeBadge(it) }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text =
                    "HP ${starter.baseHp ?: "—"} • ATK ${starter.baseAttack ?: "—"} • DEF ${starter.baseDefense ?: "—"}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text =
                    "SPA ${starter.baseSpecialAttack ?: starter.baseAttack ?: "—"} • SPD ${starter.baseSpecialDefense ?: starter.baseDefense ?: "—"} • SPE ${starter.baseSpeed ?: "—"}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                starter.description?.takeIf { it.isNotBlank() }?.let { desc ->
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(
          onClick = { onBeginJourney(trainerName, selectedId) },
          enabled = !isSubmitting,
          modifier =
            Modifier.fillMaxWidth()
              .defaultMinSize(minHeight = 52.dp)
              .testTag("begin_journey_button"),
          shape = MaterialTheme.shapes.medium,
          colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
        ) {
          Icon(Icons.Filled.CatchingPokemon, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (isSubmitting) "Starting Journey..." else stringResource(R.string.begin_journey),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}
