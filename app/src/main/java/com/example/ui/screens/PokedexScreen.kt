package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.example.R
import com.example.data.repository.PokemonCatalogRepository
import com.example.domain.model.CatalogSyncState
import com.example.domain.model.PokedexCatalogRow
import com.example.domain.model.PokedexDiscoveryFilter
import com.example.domain.model.PokedexEntry
import com.example.domain.model.PokedexFilterState
import com.example.domain.model.PokedexSortOrder
import com.example.domain.model.PokemonSpecies
import com.example.ui.components.ConnectivityBadge
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent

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
  var showTypeFilters by rememberSaveable { mutableStateOf(filterState.typeFilter != null) }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 840.dp

    if (!isExpanded && selectedSpecies != null) {
      PokemonDetailScreen(
        species = selectedSpecies,
        entry = entries[selectedSpecies.id],
        isOnline = isOnline,
        onRefreshDetail = { onRefreshSpeciesDetail(selectedSpecies.id) },
        onBack = onCloseDetail,
        isFullScreen = true,
      )
      return@BoxWithConstraints
    }

    val seenCount = remember(entries) { entries.values.count { it.seen } }
    val caughtCount = remember(entries) { entries.values.count { it.caught } }
    val catalogLabel =
      if (catalogSyncState.totalApiCount > 0) {
        "${catalogSyncState.syncedListCount} / ${catalogSyncState.totalApiCount}"
      } else {
        "${catalogSyncState.syncedListCount}"
      }

    val gridCardMinWidth = if (maxWidth < 360.dp) 132.dp else 152.dp
    val horizontalPad = if (maxWidth < 360.dp) 12.dp else 16.dp

    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = horizontalPad, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(
        modifier =
          if (isExpanded) Modifier.weight(0.54f).fillMaxHeight()
          else Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
          @OptIn(ExperimentalLayoutApi::class)
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Column(modifier = Modifier.widthIn(min = 180.dp)) {
              Text(
                text = stringResource(R.string.pokedex_title),
                style = MaterialTheme.typography.headlineMedium,
              )
              Text(
                text = "Seen $seenCount • Caught $caughtCount • Catalog $catalogLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ConnectivityBadge(isOnline = isOnline, isSyncing = catalogSyncState.isSyncing)
              Button(
                onClick = onSyncFullCatalog,
                enabled = isOnline && !catalogSyncState.isSyncing,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("pokedex_sync_button"),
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
                  text =
                    if (catalogSyncState.isSyncing) stringResource(R.string.pokedex_syncing)
                    else stringResource(R.string.pokedex_sync_all),
                  style = MaterialTheme.typography.labelLarge,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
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
            placeholder = { Text(stringResource(R.string.pokedex_search_placeholder)) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().testTag("pokedex_search_input"),
          )

          Spacer(modifier = Modifier.height(8.dp))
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
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("pokedex_sort_chip"),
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
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("pokedex_filter_${discFilter.name.lowercase()}"),
              )
            }

            val activeTypeLabel =
              filterState.typeFilter?.replaceFirstChar { it.uppercase() }?.let { "Type: $it" } ?: "Types"
            FilterChip(
              selected = showTypeFilters || filterState.typeFilter != null,
              onClick = { showTypeFilters = !showTypeFilters },
              leadingIcon = {
                Icon(Icons.Filled.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              label = { Text(activeTypeLabel, maxLines = 1, softWrap = false) },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("pokedex_type_filter_toggle"),
            )
          }

          AnimatedVisibility(visible = showTypeFilters) {
            Column {
              Spacer(modifier = Modifier.height(4.dp))
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                FilterChip(
                  selected = filterState.typeFilter == null,
                  onClick = { onToggleTypeFilter(null) },
                  label = { Text("All Types", maxLines = 1, softWrap = false) },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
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
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("pokedex_type_chip_$type"),
                  )
                }
              }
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
              PokedexEmptyStateCard(
                hasFilters =
                  filterState.query.isNotBlank() ||
                    filterState.typeFilter != null ||
                    filterState.discoveryFilter != PokedexDiscoveryFilter.ALL,
                canSync = isOnline && !catalogSyncState.isSyncing,
                onClearFilters = {
                  onQueryChange("")
                  onToggleTypeFilter(null)
                  onSelectDiscoveryFilter(PokedexDiscoveryFilter.ALL)
                },
                onSyncCatalog = onSyncFullCatalog,
              )
            }
            else -> {
              LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = gridCardMinWidth),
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

      if (isExpanded) {
        Surface(
          modifier = Modifier.weight(0.46f).fillMaxHeight().testTag("pokedex_detail_pane"),
          shape = MaterialTheme.shapes.extraLarge,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        ) {
          if (selectedSpecies != null) {
            PokemonDetailScreen(
              species = selectedSpecies,
              entry = entries[selectedSpecies.id],
              isOnline = isOnline,
              onRefreshDetail = { onRefreshSpeciesDetail(selectedSpecies.id) },
              onBack = onCloseDetail,
              isFullScreen = false,
            )
          } else {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CatchingPokemon,
                  contentDescription = null,
                  tint = adaptiveAccent(SapphireSky),
                  modifier = Modifier.size(44.dp),
                )
                Text(
                  text = stringResource(R.string.pokedex_select_prompt_title),
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = stringResource(R.string.pokedex_select_prompt_body),
                  style = MaterialTheme.typography.bodyMedium,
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
