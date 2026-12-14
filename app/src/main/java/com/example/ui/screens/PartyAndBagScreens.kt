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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.InventoryItem
import com.example.domain.model.ItemCategory
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokemonSpecies
import com.example.domain.progression.EvolutionEngine
import com.example.ui.components.HpProgressBar
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.PokemonInfoDialog
import com.example.ui.components.TypeBadge
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.pokemonTypeColor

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
  val storage = allOwned.filter { !it.isInParty }
  val potionCount = inventory.filter { it.category == ItemCategory.POTION }.sumOf { it.quantity }
  val candyCount = inventory.firstOrNull { it.itemId == "rare_candy" }?.quantity ?: 0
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
          text = "Set your Lead Pokémon, heal wounds, or evolve companions ready for their next stage.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    items(party, key = { it.uid }) { mon ->
      val species = speciesCatalog.firstOrNull { it.id == mon.speciesId }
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
          val bestPotion =
            inventory
              .filter { it.category == ItemCategory.POTION && it.quantity > 0 }
              .minByOrNull { it.power }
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
          Row(
            modifier = Modifier.padding(12.dp),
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
              Text("${mon.displayName} • Lv.${mon.level}", style = MaterialTheme.typography.titleMedium)
              Text(
                "Caught in ${mon.caughtBiome}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
              modifier =
                Modifier.size(48.dp)
                  .testTag("transfer_storage_${mon.uid}"),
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

  inspectedMon?.let { mon ->
    val species = speciesCatalog.firstOrNull { it.id == mon.speciesId }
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

@Composable
private fun PartyPokemonCard(
  mon: OwnedPokemon,
  isLead: Boolean,
  evolveInfo: String?,
  canEvolveNow: Boolean,
  canUsePotion: Boolean,
  canUseCandy: Boolean,
  onMakeLead: () -> Unit,
  onHeal: () -> Unit,
  onUseCandy: () -> Unit,
  onEvolveNow: () -> Unit,
  onToggleParty: () -> Unit,
  onTransfer: () -> Unit,
  onInspect: () -> Unit,
) {
  val accent = pokemonTypeColor(mon.primaryType)
  Card(
    modifier =
      Modifier.widthIn(max = 640.dp)
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .clickable { onInspect() }
        .testTag("party_card_${mon.uid}"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        width = if (isLead) 2.dp else 1.dp,
        color = if (isLead) EmeraldMeadow else MaterialTheme.colorScheme.outline,
      ),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        PokemonArtwork(
          imageUrl = mon.artworkUrl,
          name = mon.displayName,
          primaryType = mon.primaryType,
          size = 80.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = mon.displayName,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
              shape = RoundedCornerShape(50),
              color = if (isLead) EmeraldMeadow.copy(alpha = 0.2f) else accent.copy(alpha = 0.2f),
            ) {
              Text(
                text = if (isLead) "LEAD • Lv.${mon.level}" else "Lv.${mon.level}",
                style = MaterialTheme.typography.labelSmall,
                color = if (isLead) EmeraldMeadow else accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TypeBadge(mon.primaryType)
            mon.secondaryType?.let { TypeBadge(it) }
          }
          Spacer(modifier = Modifier.height(6.dp))
          HpProgressBar(currentHp = mon.currentHp, maxHp = mon.maxHp)
          if (evolveInfo != null) {
            Spacer(modifier = Modifier.height(3.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = evolveInfo,
                style = MaterialTheme.typography.labelSmall,
                color = GoldenCompass,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              if (canEvolveNow) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                  onClick = onEvolveNow,
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = GoldenCompass, contentColor = MidnightBg),
                  modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("evolve_party_${mon.uid}"),
                ) {
                  Text("Evolve", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }

      PartyActionButtonsRow(
        monUid = mon.uid,
        isLead = isLead,
        canUsePotion = canUsePotion,
        canUseCandy = canUseCandy,
        onMakeLead = onMakeLead,
        onHeal = onHeal,
        onUseCandy = onUseCandy,
        onToggleParty = onToggleParty,
        onTransfer = onTransfer,
      )
    }
  }
}

private enum class PartyActionKind {
  LEAD,
  HEAL,
  CANDY,
  PC,
  TRANSFER,
}

@Composable
private fun PartyActionButtonsRow(
  monUid: Long,
  isLead: Boolean,
  canUsePotion: Boolean,
  canUseCandy: Boolean,
  onMakeLead: () -> Unit,
  onHeal: () -> Unit,
  onUseCandy: () -> Unit,
  onToggleParty: () -> Unit,
  onTransfer: () -> Unit,
) {
  val actions =
    buildList {
      if (!isLead) add(PartyActionKind.LEAD)
      if (canUsePotion) add(PartyActionKind.HEAL)
      if (canUseCandy) add(PartyActionKind.CANDY)
      add(PartyActionKind.PC)
      add(PartyActionKind.TRANSFER)
    }
  val textActionCount =
    actions.count { it != PartyActionKind.PC && it != PartyActionKind.TRANSFER }
  val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
  // Minimum width needed to keep all buttons on 1 crisp single-line row without text wrapping
  val minSingleRowWidth =
    when (textActionCount) {
      0 -> 104.dp
      1 -> 196.dp
      2 -> 268.dp
      else -> (344 * fontScale).dp
    }

  BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
    val useSingleRow = maxWidth >= minSingleRowWidth
    if (useSingleRow) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        actions.forEach { kind ->
          val isIconOnly = kind == PartyActionKind.PC || kind == PartyActionKind.TRANSFER
          PartyActionButtonItem(
            kind = kind,
            monUid = monUid,
            modifier =
              if (isIconOnly && textActionCount > 0) {
                Modifier.width(48.dp).defaultMinSize(minHeight = 48.dp)
              } else {
                Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
              },
            onMakeLead = onMakeLead,
            onHeal = onHeal,
            onUseCandy = onUseCandy,
            onToggleParty = onToggleParty,
            onTransfer = onTransfer,
          )
        }
      }
    } else {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        actions.chunked(2).forEach { rowItems ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            rowItems.forEach { kind ->
              PartyActionButtonItem(
                kind = kind,
                monUid = monUid,
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                onMakeLead = onMakeLead,
                onHeal = onHeal,
                onUseCandy = onUseCandy,
                onToggleParty = onToggleParty,
                onTransfer = onTransfer,
              )
            }
            if (rowItems.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PartyActionButtonItem(
  kind: PartyActionKind,
  monUid: Long,
  modifier: Modifier,
  onMakeLead: () -> Unit,
  onHeal: () -> Unit,
  onUseCandy: () -> Unit,
  onToggleParty: () -> Unit,
  onTransfer: () -> Unit,
) {
  val actionPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
  when (kind) {
    PartyActionKind.LEAD -> {
      OutlinedButton(
        onClick = onMakeLead,
        contentPadding = actionPadding,
        modifier = modifier.testTag("make_lead_$monUid"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = "Lead",
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
    PartyActionKind.HEAL -> {
      FilledTonalButton(
        onClick = onHeal,
        contentPadding = actionPadding,
        modifier = modifier.testTag("heal_party_$monUid"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(Icons.Filled.Healing, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = "Heal",
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
    PartyActionKind.CANDY -> {
      Button(
        onClick = onUseCandy,
        contentPadding = actionPadding,
        colors = ButtonDefaults.buttonColors(containerColor = GoldenCompass, contentColor = MidnightBg),
        modifier = modifier.testTag("candy_party_$monUid"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = "Candy",
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
    PartyActionKind.PC -> {
      OutlinedButton(
        onClick = onToggleParty,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.testTag("store_party_$monUid"),
      ) {
        Icon(
          Icons.Filled.SwapVert,
          contentDescription = "Move to PC",
          modifier = Modifier.size(18.dp),
        )
      }
    }
    PartyActionKind.TRANSFER -> {
      OutlinedButton(
        onClick = onTransfer,
        border = BorderStroke(1.dp, CrimsonOrb.copy(alpha = 0.7f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonOrb),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.testTag("transfer_party_$monUid"),
      ) {
        Icon(
          Icons.AutoMirrored.Filled.Send,
          contentDescription = "Transfer to Professor",
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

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
          Column {
            Text(
              text = "Adventure Bag",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "PokéCoins: $trainerCoins",
              style = MaterialTheme.typography.labelLarge,
              color = GoldenCompass,
            )
          }
          Button(
            onClick = onOpenMart,
            colors = ButtonDefaults.buttonColors(containerColor = SapphireSky),
            modifier = Modifier.testTag("bag_open_mart_button"),
          ) {
            Text("Poké Mart")
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = selectedCategory == null,
            onClick = { selectedCategory = null },
            label = { Text("All") },
          )
          FilterChip(
            selected = selectedCategory == ItemCategory.BALL,
            onClick = { selectedCategory = ItemCategory.BALL },
            label = { Text("Poké Balls") },
          )
          FilterChip(
            selected = selectedCategory == ItemCategory.POTION,
            onClick = { selectedCategory = ItemCategory.POTION },
            label = { Text("Medicine") },
          )
          FilterChip(
            selected = selectedCategory == ItemCategory.STONE,
            onClick = { selectedCategory = ItemCategory.STONE },
            label = { Text("Rare") },
          )
        }
      }
    }

    items(filtered, key = { it.itemId }) { item ->
      Card(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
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
              Text(item.name, style = MaterialTheme.typography.titleMedium)
              Surface(
                shape = RoundedCornerShape(50),
                color = CrimsonOrb.copy(alpha = 0.16f),
              ) {
                Text(
                  text = "x${item.quantity}",
                  style = MaterialTheme.typography.labelSmall,
                  color = CrimsonOrb,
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
              modifier = Modifier.testTag("use_bag_${item.itemId}"),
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
    com.example.ui.components.PokeRealmPopupDialog(
      title = "Use ${item.name}",
      subtitle = "Choose a Party Pokémon",
      badgeText = item.category.name,
      icon = Icons.Filled.Healing,
      accentColor = itemAccent,
      secondaryAccent = SapphireSky,
      testTagPrefix = "bag_use_item",
      onDismiss = { pendingItem = null },
      secondaryButtonLabel = "Cancel",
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
