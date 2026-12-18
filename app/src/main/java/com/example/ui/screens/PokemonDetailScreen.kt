package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.PokedexEntry
import com.example.domain.model.PokemonSpecies
import com.example.nativefeatures.ShareHelper
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.TypeBadge
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.pokemonTypeColor

@Composable
fun PokemonDetailScreen(
  species: PokemonSpecies,
  entry: PokedexEntry?,
  isOnline: Boolean,
  onRefreshDetail: () -> Unit,
  onBack: () -> Unit,
  isFullScreen: Boolean = true,
) {
  if (isFullScreen) {
    BackHandler(onBack = onBack)
  }

  val context = LocalContext.current
  val primaryType = species.resolvedPrimaryType
  val typeColor = pokemonTypeColor(primaryType)
  val adaptedGold = adaptiveAccent(GoldenCompass)

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("pokedex_detail_back"),
          ) {
            Icon(
              imageVector = if (isFullScreen) Icons.AutoMirrored.Filled.ArrowBack else Icons.Filled.Close,
              contentDescription = "Back to Pokédex",
            )
          }
          Text(
            text = "${species.displayName} ${species.paddedId}",
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onRefreshDetail,
            enabled = isOnline,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("refresh_pokemon_detail_button"),
          ) {
            Icon(Icons.Filled.Sync, contentDescription = "Sync Pokémon Details")
          }
          IconButton(
            onClick = {
              ShareHelper.shareText(
                context = context,
                subject = "PokéRealm Entry: ${species.displayName}",
                text =
                  "Check out ${species.displayName} (${species.paddedId}) in PokéRealm! Type: ${primaryType.uppercase()} | Base HP ${species.baseHp ?: "—"} | ATK ${species.baseAttack ?: "—"} | SPD ${species.baseSpeed ?: "—"}.",
              )
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("share_pokemon_button"),
          ) {
            Icon(Icons.Filled.Share, contentDescription = "Share Pokémon")
          }
        }
      }

      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val compactArt = maxWidth < 340.dp
        Card(
          shape = MaterialTheme.shapes.extraLarge,
          colors = CardDefaults.cardColors(containerColor = typeColor.copy(alpha = 0.12f)),
          border = BorderStroke(1.dp, typeColor.copy(alpha = 0.45f)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(if (compactArt) 14.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            PokemonArtwork(
              imageUrl = species.resolvedArtworkUrl,
              name = species.displayName,
              primaryType = primaryType,
              size = if (compactArt) 124.dp else 156.dp,
            )
            Spacer(modifier = Modifier.height(8.dp))
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              species.primaryType?.let { TypeBadge(it) }
              species.secondaryType?.let { TypeBadge(it) }
              val (badgeLabel, badgeColor) =
                when {
                  entry?.caught == true -> "CAUGHT" to EmeraldMeadow
                  entry?.seen == true -> "DISCOVERED" to SapphireSky
                  else -> "CATALOG" to GoldenCompass
                }
              Surface(
                shape = RoundedCornerShape(50),
                color = badgeColor.copy(alpha = 0.18f),
              ) {
                Text(
                  text = badgeLabel,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = adaptiveAccent(badgeColor),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            StatChip(
              label = "Height",
              value = species.height?.let { "${it / 10.0} m" } ?: "—",
              modifier = Modifier.weight(1f),
            )
            StatChip(
              label = "Weight",
              value = species.weight?.let { "${it / 10.0} kg" } ?: "—",
              modifier = Modifier.weight(1f),
            )
            StatChip(
              label = "Base EXP",
              value = species.baseExp?.toString() ?: "—",
              modifier = Modifier.weight(1f),
            )
          }
          species.description?.takeIf { it.isNotBlank() }?.let { desc ->
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = desc,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
      }

      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Base Stats", style = MaterialTheme.typography.titleLarge)
            if (!species.isDetailSynced && isOnline) {
              TextButton(onClick = onRefreshDetail) {
                Text("Load from API")
              }
            }
          }
          StatBarRow("HP", species.baseHp, EmeraldMeadow)
          StatBarRow("Attack", species.baseAttack, CrimsonOrb)
          StatBarRow("Defense", species.baseDefense, SapphireSky)
          StatBarRow("Sp. Atk", species.baseSpecialAttack, CrimsonOrb.copy(alpha = 0.8f))
          StatBarRow("Sp. Def", species.baseSpecialDefense, SapphireSky.copy(alpha = 0.8f))
          StatBarRow("Speed", species.baseSpeed, GoldenCompass)
        }
      }

      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Abilities", style = MaterialTheme.typography.titleLarge)
          if (species.abilities.isEmpty()) {
            Text(
              text =
                if (species.isDetailSynced) "No abilities returned by API."
                else "Tap sync above while online to load abilities.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            species.abilities.forEach { ab ->
              Text(
                text = if (ab.isHidden) "${ab.name} (Hidden)" else ab.name,
                style = MaterialTheme.typography.titleMedium,
              )
              val abDesc = ab.description.ifBlank {
                if (ab.name == species.abilityName) species.abilityDescription else ""
              }
              if (abDesc.isNotBlank()) {
                Text(
                  text = abDesc,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(4.dp))
          val evolutions = species.resolvedEvolutions
          if (evolutions.isNotEmpty()) {
            Text(
              text = "Evolution Paths:",
              style = MaterialTheme.typography.labelLarge,
              color = adaptedGold,
            )
            evolutions.forEach { evo ->
              Text(
                text = "• ${evo.describe()}",
                style = MaterialTheme.typography.bodyMedium,
                color = adaptedGold,
              )
            }
          } else {
            Text(
              text = "Evolution: No further evolution data.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Learnable Moves", style = MaterialTheme.typography.titleLarge)
          if (species.learnableMoves.isEmpty()) {
            Text(
              text =
                if (species.isDetailSynced) "No moves recorded for this entry."
                else "Tap sync above while online to load move catalog.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            species.learnableMoves.forEach { move ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = move.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (move.description.isNotBlank()) {
                    Text(
                      move.description,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                  TypeBadge(move.type)
                  Text(
                    text = "Lv.${move.learnLevel} • PWR ${move.power} • PP ${move.maxPp}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StatBarRow(label: String, value: Int?, color: Color) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      modifier = Modifier.width(72.dp),
    )
    Text(
      text = value?.toString()?.padStart(3, ' ') ?: "  —",
      style = MaterialTheme.typography.labelSmall,
      modifier = Modifier.width(34.dp),
    )
    Box(
      modifier =
        Modifier.weight(1f)
          .height(9.dp)
          .clip(RoundedCornerShape(50))
          .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      if (value != null) {
        Box(
          modifier =
            Modifier.fillMaxHeight()
              .fillMaxWidth((value / 160f).coerceIn(0.05f, 1f))
              .clip(RoundedCornerShape(50))
              .background(color)
        )
      }
    }
  }
}

@Composable
internal fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Text(
        label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
