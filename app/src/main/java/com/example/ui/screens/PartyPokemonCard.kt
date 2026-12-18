package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.OwnedPokemon
import com.example.ui.components.HpProgressBar
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.TypeBadge
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.pokemonTypeColor

@Composable
internal fun PartyPokemonCard(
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
                color = adaptiveAccent(if (isLead) EmeraldMeadow else accent),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          @OptIn(ExperimentalLayoutApi::class)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            TypeBadge(mon.primaryType)
            mon.secondaryType?.let { TypeBadge(it) }
          }
          Spacer(modifier = Modifier.height(6.dp))
          HpProgressBar(currentHp = mon.currentHp, maxHp = mon.maxHp)
        }
      }

      if (evolveInfo != null) {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = GoldenCompass.copy(alpha = if (canEvolveNow) 0.14f else 0.08f),
          border =
            BorderStroke(
              1.dp,
              GoldenCompass.copy(alpha = if (canEvolveNow) 0.55f else 0.28f),
            ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = adaptiveAccent(GoldenCompass),
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = evolveInfo,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (canEvolveNow) FontWeight.Bold else FontWeight.Medium,
                color = adaptiveAccent(GoldenCompass),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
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
  val minSingleRowWidth =
    when (textActionCount) {
      0 -> 104.dp
      1 -> 208.dp
      2 -> 284.dp
      else -> (348 * fontScale).dp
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
