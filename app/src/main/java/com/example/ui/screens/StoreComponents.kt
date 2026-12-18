package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.InventoryItem
import com.example.domain.model.ItemCategory
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpGreen
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.SoftCreamText
import com.example.ui.theme.adaptiveAccent

@Composable
internal fun StoreMetricPill(
  icon: ImageVector,
  label: String,
  value: String,
  accent: Color,
  accentText: Color,
  isDarkSurface: Boolean,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = accent.copy(alpha = if (isDarkSurface) 0.14f else 0.12f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accentText,
        modifier = Modifier.size(18.dp),
      )
      Column {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.ExtraBold,
          color = accentText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
internal fun StoreCategoryChip(
  label: String,
  selected: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
    colors =
      FilterChipDefaults.filterChipColors(
        selectedContainerColor = accentColor.copy(alpha = 0.22f),
        selectedLabelColor = MaterialTheme.colorScheme.onSurface,
      ),
    border =
      FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = selected,
        selectedBorderColor = accentColor,
      ),
    label = {
      Text(
        text = label,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
      )
    },
  )
}

@Composable
internal fun StoreItemCard(
  item: InventoryItem,
  trainerCoins: Int,
  isDarkSurface: Boolean,
  onBuyOne: () -> Unit,
  onBuyFive: () -> Unit,
) {
  val accentColor =
    when (item.itemId) {
      "great_ball" -> SapphireSky
      "ultra_ball" -> GoldenCompass
      "super_potion" -> EmeraldMeadow
      else ->
        when (item.category) {
          ItemCategory.BALL -> CrimsonOrb
          ItemCategory.POTION -> HpGreen
          ItemCategory.STONE -> GoldenCompass
        }
    }
  val accentTextColor = adaptiveAccent(accentColor)
  val itemIcon =
    when (item.category) {
      ItemCategory.BALL -> Icons.Filled.CatchingPokemon
      ItemCategory.POTION -> Icons.Filled.Healing
      ItemCategory.STONE -> Icons.Filled.AutoAwesome
    }
  val effectBadge =
    when (item.itemId) {
      "poke_ball" -> "1.0x Catch"
      "great_ball" -> "1.5x Catch"
      "ultra_ball" -> "2.2x Catch"
      "rare_candy" -> "+1 Level"
      else ->
        when (item.category) {
          ItemCategory.BALL -> "${item.power}x Catch"
          ItemCategory.POTION -> "+${item.power} HP"
          ItemCategory.STONE -> "Evolution"
        }
    }

  val canAffordOne = trainerCoins >= item.price
  val bundlePrice = item.price * 5
  val canAffordFive = trainerCoins >= bundlePrice

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(15.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = accentColor.copy(alpha = if (isDarkSurface) 0.18f else 0.14f),
          border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
          modifier = Modifier.size(48.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = itemIcon,
              contentDescription = null,
              tint = accentTextColor,
              modifier = Modifier.size(24.dp),
            )
          }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = item.name,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Text(
                text = "Owned: ${item.quantity}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              )
            }
          }

          Text(
            text = item.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          @OptIn(ExperimentalLayoutApi::class)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = accentColor.copy(alpha = if (isDarkSurface) 0.18f else 0.13f),
            ) {
              Text(
                text = effectBadge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accentTextColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            if (!canAffordOne) {
              Text(
                text = "Need ${item.price - trainerCoins} more coins",
                style = MaterialTheme.typography.labelSmall,
                color = CrimsonOrb,
              )
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = onBuyFive,
          enabled = canAffordFive,
          shape = RoundedCornerShape(12.dp),
          border =
            BorderStroke(
              1.dp,
              if (canAffordFive) accentColor.copy(alpha = 0.7f)
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
            ),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minHeight = 48.dp)
              .testTag("buy5_${item.itemId}"),
        ) {
          Text(
            text = "Buy x5 • ${bundlePrice}c",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Button(
          onClick = onBuyOne,
          enabled = canAffordOne,
          shape = RoundedCornerShape(12.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = accentColor,
              contentColor = if (accentColor.luminance() > 0.42f) MidnightBg else SoftCreamText,
            ),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minHeight = 48.dp)
              .testTag("buy_${item.itemId}"),
        ) {
          Text(
            text = "Buy x1 • ${item.price}c",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
