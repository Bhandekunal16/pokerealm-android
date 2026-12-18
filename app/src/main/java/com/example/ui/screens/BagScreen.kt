package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.InventoryItem
import com.example.domain.model.ItemCategory
import com.example.domain.model.OwnedPokemon
import com.example.ui.components.HpProgressBar
import com.example.ui.components.PokeRealmPopupDialog
import com.example.ui.components.PokemonArtwork
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.pokemonTypeColor

@Composable
fun BagScreen(
  inventory: List<InventoryItem>,
  party: List<OwnedPokemon>,
  trainerCoins: Int,
  onOpenMart: () -> Unit,
  onUseItemOnPokemon: (itemId: String, pokemonUid: Long) -> Unit,
) {
  var selectedCategory by remember { mutableStateOf<ItemCategory?>(null) }
  var pendingItem by remember { mutableStateOf<InventoryItem?>(null) }

  val filtered =
    inventory.filter { selectedCategory == null || it.category == selectedCategory }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
              text = stringResource(R.string.bag_title),
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "PokéCoins: $trainerCoins",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = adaptiveAccent(GoldenCompass),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Button(
            onClick = onOpenMart,
            colors = ButtonDefaults.buttonColors(containerColor = SapphireSky),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("bag_open_mart_button"),
          ) {
            Text(
              text = stringResource(R.string.bag_mart_cta),
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = selectedCategory == null,
            onClick = { selectedCategory = null },
            label = { Text("All", maxLines = 1, softWrap = false) },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("bag_filter_all"),
          )
          FilterChip(
            selected = selectedCategory == ItemCategory.BALL,
            onClick = { selectedCategory = ItemCategory.BALL },
            label = { Text("Poké Balls", maxLines = 1, softWrap = false) },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("bag_filter_ball"),
          )
          FilterChip(
            selected = selectedCategory == ItemCategory.POTION,
            onClick = { selectedCategory = ItemCategory.POTION },
            label = { Text("Medicine", maxLines = 1, softWrap = false) },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("bag_filter_potion"),
          )
          FilterChip(
            selected = selectedCategory == ItemCategory.STONE,
            onClick = { selectedCategory = ItemCategory.STONE },
            label = { Text("Rare", maxLines = 1, softWrap = false) },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("bag_filter_stone"),
          )
        }
      }
    }

    if (filtered.isEmpty()) {
      item {
        Card(
          modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().testTag("bag_empty_state"),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Backpack,
              contentDescription = null,
              tint = adaptiveAccent(SapphireSky),
              modifier = Modifier.size(40.dp),
            )
            Text(
              text =
                if (selectedCategory == null) stringResource(R.string.bag_empty_title)
                else stringResource(R.string.bag_empty_category_title),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
            Text(
              text =
                if (selectedCategory == null) stringResource(R.string.bag_empty_body)
                else stringResource(R.string.bag_empty_category_body),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (selectedCategory != null) {
                OutlinedButton(
                  onClick = { selectedCategory = null },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("bag_show_all_button"),
                ) {
                  Text(stringResource(R.string.bag_show_all), maxLines = 1, softWrap = false)
                }
              }
              Button(
                onClick = onOpenMart,
                colors = ButtonDefaults.buttonColors(containerColor = SapphireSky),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("bag_empty_mart_button"),
              ) {
                Icon(Icons.Filled.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.bag_open_mart), maxLines = 1, softWrap = false)
              }
            }
          }
        }
      }
    }

    items(filtered, key = { it.itemId }) { item ->
      Card(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().testTag("bag_item_${item.itemId}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              Surface(
                shape = RoundedCornerShape(50),
                color = CrimsonOrb.copy(alpha = 0.16f),
              ) {
                Text(
                  text = "x${item.quantity}",
                  style = MaterialTheme.typography.labelSmall,
                  color = CrimsonOrb,
                  maxLines = 1,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = item.description,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (item.category != ItemCategory.BALL && item.quantity > 0) {
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
              onClick = { pendingItem = item },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("use_bag_${item.itemId}"),
            ) {
              Text("Use")
            }
          }
        }
      }
    }
  }

  pendingItem?.let { item ->
    val itemAccent =
      when (item.category) {
        ItemCategory.POTION -> EmeraldMeadow
        ItemCategory.STONE -> GoldenCompass
        ItemCategory.BALL -> CrimsonOrb
      }
    PokeRealmPopupDialog(
      title = "Use ${item.name}",
      subtitle = "Choose a Party Pokémon",
      badgeText = item.category.name,
      icon = Icons.Filled.Healing,
      accentColor = itemAccent,
      secondaryAccent = SapphireSky,
      testTagPrefix = "bag_use_item",
      onDismiss = { pendingItem = null },
      secondaryButtonLabel = stringResource(R.string.cancel),
      onSecondaryClick = { pendingItem = null },
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        party.forEach { mon ->
          val monColor = pokemonTypeColor(mon.primaryType)
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = monColor.copy(alpha = 0.12f)),
            border = BorderStroke(1.dp, monColor.copy(alpha = 0.45f)),
            modifier =
              Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable {
                  onUseItemOnPokemon(item.itemId, mon.uid)
                  pendingItem = null
                }
                .testTag("bag_target_${mon.uid}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              PokemonArtwork(
                imageUrl = mon.artworkUrl,
                name = mon.displayName,
                primaryType = mon.primaryType,
                size = 44.dp,
              )
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                  text = "${mon.displayName}  •  Lv.${mon.level}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                HpProgressBar(currentHp = mon.currentHp, maxHp = mon.maxHp, height = 7.dp, showLabel = true)
              }
            }
          }
        }
      }
    }
  }
}
