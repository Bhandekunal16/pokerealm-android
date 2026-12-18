package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.PokedexCatalogRow
import com.example.ui.components.PokemonArtwork
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.pokemonTypeColor

@Composable
internal fun PokedexEmptyStateCard(
  hasFilters: Boolean,
  canSync: Boolean,
  onClearFilters: () -> Unit,
  onSyncCatalog: () -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Card(
      modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().testTag("pokedex_empty_state"),
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.CatchingPokemon,
          contentDescription = null,
          tint = adaptiveAccent(SapphireSky),
          modifier = Modifier.size(40.dp),
        )
        Text(
          text = stringResource(R.string.pokedex_empty_title),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = stringResource(R.string.pokedex_empty_body),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (hasFilters) {
            OutlinedButton(
              onClick = onClearFilters,
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("pokedex_clear_filters_button"),
            ) {
              Text(stringResource(R.string.pokedex_clear_filters))
            }
          }
          if (canSync) {
            Button(
              onClick = onSyncCatalog,
              modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
              Text(stringResource(R.string.pokedex_sync_catalog))
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun PokedexGridCard(
  row: PokedexCatalogRow,
  onClick: () -> Unit,
) {
  val species = row.species
  val primaryType = species.resolvedPrimaryType
  val typeColor = pokemonTypeColor(primaryType)
  val adaptedTypeColor = adaptiveAccent(typeColor)
  val borderColor =
    when {
      row.caught -> EmeraldMeadow.copy(alpha = 0.72f)
      row.seen -> SapphireSky.copy(alpha = 0.65f)
      else -> MaterialTheme.colorScheme.outline
    }

  Card(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .clickable(onClick = onClick)
        .testTag("pokedex_card_${species.id}"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(width = if (row.caught || row.seen) 1.5.dp else 1.dp, color = borderColor),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = species.paddedId,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when {
          row.caught -> {
            Icon(
              imageVector = Icons.Filled.CatchingPokemon,
              contentDescription = "Captured",
              tint = CrimsonOrb,
              modifier = Modifier.size(16.dp),
            )
          }
          row.seen -> {
            Icon(
              imageVector = Icons.Filled.Visibility,
              contentDescription = "Discovered",
              tint = adaptiveAccent(SapphireSky),
              modifier = Modifier.size(16.dp),
            )
          }
          else -> {
            Icon(
              imageVector = Icons.Filled.CloudDownload,
              contentDescription = "In Catalog",
              tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
              modifier = Modifier.size(14.dp),
            )
          }
        }
      }

      PokemonArtwork(
        imageUrl = species.resolvedArtworkUrl,
        name = species.displayName,
        primaryType = primaryType,
        size = 86.dp,
      )

      Text(
        text = species.displayName,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(4.dp))

      if (species.primaryType != null) {
        Surface(
          shape = RoundedCornerShape(50),
          color = typeColor.copy(alpha = 0.16f),
        ) {
          Text(
            text = species.primaryType.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = adaptedTypeColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      } else {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = "Catalog",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
    }
  }
}
