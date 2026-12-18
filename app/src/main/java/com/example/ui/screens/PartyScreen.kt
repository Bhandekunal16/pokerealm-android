package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.domain.model.PokemonSpecies
import com.example.domain.progression.EvolutionEngine
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.PokemonInfoDialog
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent

@Composable
fun PartyScreen(
  party: List<OwnedPokemon>,
  allOwned: List<OwnedPokemon>,
  speciesCatalog: List<PokemonSpecies>,
  inventory: List<InventoryItem>,
  onSetLead: (Long) -> Unit,
  onToggleParty: (Long) -> Unit,
  onUseItemOnPokemon: (itemId: String, pokemonUid: Long) -> Unit,
  onTriggerEvolution: (Long) -> Unit = {},
  onTransferPokemon: (Long) -> Unit = {},
) {
  val storage = remember(allOwned) { allOwned.filter { !it.isInParty } }
  val potionCount = remember(inventory) {
    inventory.filter { it.category == ItemCategory.POTION }.sumOf { it.quantity }
  }
  val bestPotion = remember(inventory) {
    inventory
      .filter { it.category == ItemCategory.POTION && it.quantity > 0 }
      .minByOrNull { it.power }
  }
  val candyCount = remember(inventory) {
    inventory.firstOrNull { it.itemId == "rare_candy" }?.quantity ?: 0
  }
  val speciesById = remember(speciesCatalog) { speciesCatalog.associateBy { it.id } }
  var inspectedMon by remember { mutableStateOf<OwnedPokemon?>(null) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
        Text(
          text = "Active Party (${party.size}/6)",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = stringResource(R.string.party_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (party.isEmpty() && storage.isEmpty()) {
      item {
        Card(
          modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().testTag("party_empty_state"),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CatchingPokemon,
              contentDescription = null,
              tint = adaptiveAccent(SapphireSky),
              modifier = Modifier.size(40.dp),
            )
            Text(
              text = stringResource(R.string.party_empty_title),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
            Text(
              text = stringResource(R.string.party_empty_body),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    }

    items(party, key = { it.uid }) { mon ->
      val species = speciesById[mon.speciesId]
      val passiveReady =
        species?.let { EvolutionEngine.eligibleLevelOrFriendshipEvolutions(mon, it) }.orEmpty()
      val evolveInfo =
        when {
          passiveReady.isNotEmpty() ->
            if (passiveReady.size > 1) "Ready to evolve (choose form)!"
            else "Ready to evolve → ${passiveReady.first().formattedTargetName}!"
          species?.resolvedEvolutions?.isNotEmpty() == true ->
            species.resolvedEvolutions.joinToString(" • ") { it.describe() }
          else -> null
        }
      PartyPokemonCard(
        mon = mon,
        isLead = mon.partySlot == 0,
        evolveInfo = evolveInfo,
        canEvolveNow = passiveReady.isNotEmpty(),
        canUsePotion = potionCount > 0 && mon.currentHp < mon.maxHp,
        canUseCandy = candyCount > 0,
        onMakeLead = { onSetLead(mon.uid) },
        onHeal = {
          if (bestPotion != null) onUseItemOnPokemon(bestPotion.itemId, mon.uid)
        },
        onUseCandy = { onUseItemOnPokemon("rare_candy", mon.uid) },
        onEvolveNow = { onTriggerEvolution(mon.uid) },
        onToggleParty = { onToggleParty(mon.uid) },
        onTransfer = { onTransferPokemon(mon.uid) },
        onInspect = { inspectedMon = mon },
      )
    }

    if (storage.isNotEmpty()) {
      item {
        Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(top = 8.dp)) {
          Text(
            text = "PC Storage Box (${storage.size})",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
      }

      items(storage, key = { it.uid }) { mon ->
        Card(
          modifier =
            Modifier.widthIn(max = 640.dp)
              .fillMaxWidth()
              .clip(MaterialTheme.shapes.large)
              .clickable { inspectedMon = mon }
              .testTag("storage_card_${mon.uid}"),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            val stackActions = maxWidth < 430.dp
            if (stackActions) {
              Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  PokemonArtwork(
                    imageUrl = mon.artworkUrl,
                    name = mon.displayName,
                    primaryType = mon.primaryType,
                    size = 56.dp,
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "${mon.displayName} • Lv.${mon.level}",
                      style = MaterialTheme.typography.titleMedium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "Caught in ${mon.caughtBiome}",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  FilledTonalButton(
                    onClick = { onToggleParty(mon.uid) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier =
                      Modifier.weight(1f)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("move_to_party_${mon.uid}"),
                  ) {
                    Text(
                      text = "Add to Party",
                      maxLines = 1,
                      softWrap = false,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  OutlinedButton(
                    onClick = { onTransferPokemon(mon.uid) },
                    border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonOrb),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(48.dp).testTag("transfer_storage_${mon.uid}"),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.Send,
                      contentDescription = "Transfer ${mon.displayName} to Professor",
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                PokemonArtwork(
                  imageUrl = mon.artworkUrl,
                  name = mon.displayName,
                  primaryType = mon.primaryType,
                  size = 64.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${mon.displayName} • Lv.${mon.level}",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "Caught in ${mon.caughtBiome}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                  onClick = { onToggleParty(mon.uid) },
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                  modifier =
                    Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                      .testTag("move_to_party_${mon.uid}"),
                ) {
                  Text(
                    text = "Add to Party",
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedButton(
                  onClick = { onTransferPokemon(mon.uid) },
                  border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.7f)),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonOrb),
                  contentPadding = PaddingValues(0.dp),
                  modifier = Modifier.size(48.dp).testTag("transfer_storage_${mon.uid}"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Transfer ${mon.displayName} to Professor",
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  inspectedMon?.let { mon ->
    val species = speciesById[mon.speciesId]
    val canEvolve =
      species != null && EvolutionEngine.eligibleLevelOrFriendshipEvolutions(mon, species).isNotEmpty()
    PokemonInfoDialog(
      mon = mon,
      species = species,
      onDismiss = { inspectedMon = null },
      onEvolveNow =
        if (canEvolve) {
          {
            inspectedMon = null
            onTriggerEvolution(mon.uid)
          }
        } else null,
      onTransfer = {
        inspectedMon = null
        onTransferPokemon(mon.uid)
      },
    )
  }
}
