package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.example.data.repository.PokemonCatalogRepository
import com.example.domain.model.AuthSessionState
import com.example.domain.model.CatalogSyncState
import com.example.domain.model.CloudSyncStatus
import com.example.domain.model.PokedexCatalogRow
import com.example.domain.model.PokedexDiscoveryFilter
import com.example.domain.model.PokedexEntry
import com.example.domain.model.PokedexFilterState
import com.example.domain.model.PokedexSortOrder
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.TrainerProfile
import com.example.feature.profile.AccountManagementCard
import com.example.nativefeatures.ShareHelper
import com.example.ui.components.ConnectivityBadge
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.TypeBadge
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.pokemonTypeColor

@Composable
fun PokedexScreen(
  pagedItems: LazyPagingItems<PokedexCatalogRow>,
  entries: Map<Int, PokedexEntry>,
  filterState: PokedexFilterState,
  catalogSyncState: CatalogSyncState,
  selectedSpecies: PokemonSpecies?,
  isOnline: Boolean,
  onQueryChange: (String) -> Unit,
  onToggleTypeFilter: (String?) -> Unit,
  onSelectDiscoveryFilter: (PokedexDiscoveryFilter) -> Unit,
  onCycleSortOrder: (PokedexSortOrder) -> Unit,
  onSelectSpecies: (PokemonSpecies) -> Unit,
  onRefreshSpeciesDetail: (Int) -> Unit,
  onCloseDetail: () -> Unit,
  onSyncFullCatalog: () -> Unit,
) {
  if (selectedSpecies != null) {
    PokemonDetailScreen(
      species = selectedSpecies,
      entry = entries[selectedSpecies.id],
      isOnline = isOnline,
      onRefreshDetail = { onRefreshSpeciesDetail(selectedSpecies.id) },
      onBack = onCloseDetail,
    )
    return
  }

  val seenCount = entries.values.count { it.seen }
  val caughtCount = entries.values.count { it.caught }
  val catalogLabel =
    if (catalogSyncState.totalApiCount > 0) {
      "${catalogSyncState.syncedListCount} / ${catalogSyncState.totalApiCount}"
    } else {
      "${catalogSyncState.syncedListCount}"
    }

  Column(
    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Pokédex Atlas", style = MaterialTheme.typography.headlineMedium)
          Text(
            text = "Seen $seenCount • Caught $caughtCount • Catalog $catalogLabel",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ConnectivityBadge(isOnline = isOnline, isSyncing = catalogSyncState.isSyncing)
          Button(
            onClick = onSyncFullCatalog,
            enabled = isOnline && !catalogSyncState.isSyncing,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("pokedex_sync_button"),
          ) {
            if (catalogSyncState.isSyncing) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            } else {
              Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (catalogSyncState.isSyncing) "Syncing" else "Sync All",
              style = MaterialTheme.typography.labelLarge,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }

      if (catalogSyncState.isSyncing) {
        Spacer(modifier = Modifier.height(8.dp))
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = catalogSyncState.phaseLabel.ifBlank { "Synchronizing Pokédex catalog..." },
              style = MaterialTheme.typography.labelMedium,
            )
            if (catalogSyncState.totalApiCount > 0) {
              LinearProgressIndicator(
                progress = { catalogSyncState.progressFraction },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)),
              )
            } else {
              LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)))
            }
          }
        }
      } else if (!catalogSyncState.errorMessage.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = CrimsonOrb.copy(alpha = 0.12f)),
          border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Offline / cached view (${catalogSyncState.errorMessage})",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            if (isOnline) {
              TextButton(onClick = onSyncFullCatalog) {
                Text("Retry")
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = filterState.query,
        onValueChange = onQueryChange,
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        placeholder = { Text("Search all Pokémon by name or #ID...") },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().testTag("pokedex_search_input"),
      )

      Spacer(modifier = Modifier.height(8.dp))
      // Discovery Status + Sort controls
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val nextSort =
          when (filterState.sortOrder) {
            PokedexSortOrder.ID_ASC -> PokedexSortOrder.ID_DESC
            PokedexSortOrder.ID_DESC -> PokedexSortOrder.NAME_ASC
            PokedexSortOrder.NAME_ASC -> PokedexSortOrder.NAME_DESC
            PokedexSortOrder.NAME_DESC -> PokedexSortOrder.ID_ASC
          }
        val sortLabel =
          when (filterState.sortOrder) {
            PokedexSortOrder.ID_ASC -> "#ID ↑"
            PokedexSortOrder.ID_DESC -> "#ID ↓"
            PokedexSortOrder.NAME_ASC -> "A–Z"
            PokedexSortOrder.NAME_DESC -> "Z–A"
          }
        FilterChip(
          selected = false,
          onClick = { onCycleSortOrder(nextSort) },
          leadingIcon = {
            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text("Sort: $sortLabel", maxLines = 1, softWrap = false) },
          modifier = Modifier.testTag("pokedex_sort_chip"),
        )

        listOf(
          PokedexDiscoveryFilter.ALL to "All",
          PokedexDiscoveryFilter.DISCOVERED to "Discovered",
          PokedexDiscoveryFilter.CAPTURED to "Captured",
          PokedexDiscoveryFilter.CATALOG_ONLY to "Catalog",
        ).forEach { (discFilter, label) ->
          FilterChip(
            selected = filterState.discoveryFilter == discFilter,
            onClick = { onSelectDiscoveryFilter(discFilter) },
            label = { Text(label, maxLines = 1, softWrap = false) },
            modifier = Modifier.testTag("pokedex_filter_${discFilter.name.lowercase()}"),
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))
      // All 18 Type filter chips
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilterChip(
          selected = filterState.typeFilter == null,
          onClick = { onToggleTypeFilter(null) },
          label = { Text("All Types", maxLines = 1, softWrap = false) },
        )
        PokemonCatalogRepository.ALL_POKEMON_TYPES.forEach { type ->
          FilterChip(
            selected = filterState.typeFilter == type,
            onClick = { onToggleTypeFilter(type) },
            label = {
              Text(
                text = type.replaceFirstChar { it.uppercase() },
                maxLines = 1,
                softWrap = false,
              )
            },
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      when {
        pagedItems.loadState.refresh is LoadState.Loading && pagedItems.itemCount == 0 -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        pagedItems.itemCount == 0 -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = "No Pokémon match your current search or filters.",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (filterState.query.isNotBlank() || filterState.typeFilter != null || filterState.discoveryFilter != PokedexDiscoveryFilter.ALL) {
                OutlinedButton(
                  onClick = {
                    onQueryChange("")
                    onToggleTypeFilter(null)
                    onSelectDiscoveryFilter(PokedexDiscoveryFilter.ALL)
                  }
                ) {
                  Text("Clear Filters")
                }
              }
            }
          }
        }
        else -> {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 152.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().testTag("pokedex_grid"),
          ) {
            items(
              count = pagedItems.itemCount,
              key = pagedItems.itemKey { it.species.id },
            ) { index ->
              val row = pagedItems[index] ?: return@items
              PokedexGridCard(row = row, onClick = { onSelectSpecies(row.species) })
            }

            if (pagedItems.loadState.append is LoadState.Loading) {
              item(span = { GridItemSpan(maxLineSpan) }) {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                  CircularProgressIndicator(modifier = Modifier.size(28.dp))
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
private fun PokedexGridCard(
  row: PokedexCatalogRow,
  onClick: () -> Unit,
) {
  val species = row.species
  val primaryType = species.resolvedPrimaryType
  val typeColor = pokemonTypeColor(primaryType)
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
              tint = SapphireSky,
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

      Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (species.primaryType != null) {
          Surface(
            shape = RoundedCornerShape(50),
            color = typeColor.copy(alpha = 0.18f),
          ) {
            Text(
              text = species.primaryType.uppercase(),
              style = MaterialTheme.typography.labelSmall,
              color = typeColor,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        } else {
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Text(
              text = "CATALOG",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
        val statusTag =
          when {
            row.caught -> "CAUGHT"
            row.seen -> "SEEN"
            else -> null
          }
        if (statusTag != null) {
          val statusColor = if (row.caught) EmeraldMeadow else SapphireSky
          Surface(
            shape = RoundedCornerShape(50),
            color = statusColor.copy(alpha = 0.16f),
          ) {
            Text(
              text = statusTag,
              style = MaterialTheme.typography.labelSmall,
              color = statusColor,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun PokemonDetailScreen(
  species: PokemonSpecies,
  entry: PokedexEntry?,
  isOnline: Boolean,
  onRefreshDetail: () -> Unit,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val primaryType = species.resolvedPrimaryType
  val typeColor = pokemonTypeColor(primaryType)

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
          IconButton(onClick = onBack, modifier = Modifier.testTag("pokedex_detail_back")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Pokédex")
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
            modifier = Modifier.testTag("refresh_pokemon_detail_button"),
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
            modifier = Modifier.testTag("share_pokemon_button"),
          ) {
            Icon(Icons.Filled.Share, contentDescription = "Share Pokémon")
          }
        }
      }

      Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = typeColor.copy(alpha = 0.12f)),
        border = BorderStroke(1.dp, typeColor.copy(alpha = 0.45f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          PokemonArtwork(
            imageUrl = species.resolvedArtworkUrl,
            name = species.displayName,
            primaryType = primaryType,
            size = 156.dp,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
              color = badgeColor.copy(alpha = 0.2f),
            ) {
              Text(
                text = badgeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor,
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
              color = GoldenCompass,
            )
            evolutions.forEach { evo ->
              Text(
                text = "• ${evo.describe()}",
                style = MaterialTheme.typography.bodyMedium,
                color = GoldenCompass,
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
                  Text(move.name, style = MaterialTheme.typography.titleMedium)
                  if (move.description.isNotBlank()) {
                    Text(
                      move.description,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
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
private fun StatBarRow(label: String, value: Int?, color: androidx.compose.ui.graphics.Color) {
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
fun TrainerProfileScreen(
  trainer: TrainerProfile,
  partyCount: Int,
  totalOwned: Int,
  sessionState: AuthSessionState,
  syncStatus: CloudSyncStatus,
  isOnline: Boolean,
  isAuthBusy: Boolean,
  onSaveGame: () -> Unit,
  onOpenSettings: () -> Unit,
  onStartNewGame: () -> Unit,
  onSyncNow: () -> Unit,
  onLinkGoogle: () -> Unit,
  onRequestLogout: () -> Unit,
  onRequestDeleteAccount: () -> Unit,
  onOpenPvpBattle: () -> Unit = {},
) {
  val context = LocalContext.current

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      AccountManagementCard(
        sessionState = sessionState,
        syncStatus = syncStatus,
        isOnline = isOnline,
        isBusy = isAuthBusy,
        onSyncNow = onSyncNow,
        onLinkGoogle = onLinkGoogle,
        onRequestLogout = onRequestLogout,
        onRequestDeleteAccount = onRequestDeleteAccount,
        modifier = Modifier.widthIn(max = 640.dp),
      )
    }

    item {
      Card(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.45f)),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.SportsEsports,
              contentDescription = null,
              tint = CrimsonOrb,
              modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "2-Device PvP Battle",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
              )
              Text(
                text = "Battle a friend live on another phone using a 6-character room code.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Button(
            onClick = onOpenPvpBattle,
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
            modifier = Modifier.fillMaxWidth().testTag("trainer_pvp_battle_button"),
          ) {
            Icon(imageVector = Icons.Filled.SportsEsports, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Open 2-Device Battle Arena", fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    item {
      Card(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.5f)),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text("Trainer Card", style = MaterialTheme.typography.labelSmall, color = GoldenCompass)
              Text(trainer.name, style = MaterialTheme.typography.headlineLarge)
              Text(
                text = "Badges: ${trainer.badges} / 4 • Coins: ${trainer.coins}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = onOpenSettings,
              modifier = Modifier.testTag("trainer_settings_button"),
            ) {
              Icon(Icons.Filled.Settings, contentDescription = "Open Settings")
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            StatChip(label = "Steps", value = "${trainer.stepsWalked}", modifier = Modifier.weight(1f))
            StatChip(label = "Wins", value = "${trainer.battlesWon}", modifier = Modifier.weight(1f))
            StatChip(label = "Caught", value = "$totalOwned", modifier = Modifier.weight(1f))
            StatChip(label = "Party", value = "$partyCount/6", modifier = Modifier.weight(1f))
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = {
                ShareHelper.shareText(
                  context = context,
                  subject = "${trainer.name}'s PokéRealm Trainer Card",
                  text =
                    "Trainer ${trainer.name} in PokéRealm: ${trainer.badges}/4 Regional Badges, $totalOwned Pokémon collected, ${trainer.battlesWon} battles won!",
                )
              },
              modifier = Modifier.weight(1f).testTag("share_trainer_button"),
              colors = ButtonDefaults.buttonColors(containerColor = SapphireSky),
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Share Card")
            }
            OutlinedButton(
              onClick = onSaveGame,
              modifier = Modifier.weight(1f).testTag("manual_save_button"),
            ) {
              Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Save Game")
            }
          }
        }
      }
    }

    item {
      Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
        Text("Achievements", style = MaterialTheme.typography.titleLarge)
      }
    }

    items(
      count = trainer.achievements.size,
      key = { index -> trainer.achievements[index].id },
    ) { index ->
      val ach = trainer.achievements[index]
      Card(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border =
          BorderStroke(
            1.dp,
            if (ach.unlocked) EmeraldMeadow.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline,
          ),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = if (ach.unlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
            contentDescription = if (ach.unlocked) "Unlocked" else "Locked",
            tint = if (ach.unlocked) EmeraldMeadow else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = ach.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = if (ach.unlocked) FontWeight.Bold else FontWeight.Medium,
            )
            Text(
              text = ach.description,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    item {
      OutlinedButton(
        onClick = onStartNewGame,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(top = 6.dp).testTag("restart_journey_button"),
        border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.6f)),
      ) {
        Icon(Icons.Filled.Refresh, contentDescription = null, tint = CrimsonOrb)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Start New Adventure", color = CrimsonOrb)
      }
    }
  }
}

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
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
