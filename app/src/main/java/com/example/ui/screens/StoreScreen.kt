package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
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
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.HpGreen
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.SoftCreamText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreScreen(
  inventory: List<InventoryItem>,
  trainerName: String?,
  trainerCoins: Int,
  snackbarHostState: SnackbarHostState,
  onBack: () -> Unit,
  onBuyItem: (itemId: String, quantity: Int) -> Unit,
) {
  BackHandler(onBack = onBack)

  var selectedCategory by remember { mutableStateOf<ItemCategory?>(null) }
  val filteredItems =
    remember(inventory, selectedCategory) {
      inventory.filter { selectedCategory == null || it.category == selectedCategory }
    }
  val totalBagCount = remember(inventory) { inventory.sumOf { it.quantity } }

  val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
  val sapphireAccentText = if (isDarkSurface) SapphireSky else lerp(SapphireSky, MidnightBg, 0.35f)
  val goldAccentText = if (isDarkSurface) GoldenCompass else lerp(GoldenCompass, MidnightBg, 0.48f)
  val emeraldAccentText = if (isDarkSurface) EmeraldMeadow else lerp(EmeraldMeadow, MidnightBg, 0.45f)

  Scaffold(
    modifier = Modifier.fillMaxSize().testTag("store_screen"),
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
          ),
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("store_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
            )
          }
        },
        title = {
          Column {
            Text(
              text = "Poké Mart",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Capsules, healing supplies & rare candies",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        actions = {
          Surface(
            shape = RoundedCornerShape(50),
            color = GoldenCompass.copy(alpha = if (isDarkSurface) 0.18f else 0.15f),
            border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.6f)),
            modifier = Modifier.padding(end = 12.dp).testTag("store_coin_balance"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.MonetizationOn,
                contentDescription = null,
                tint = goldAccentText,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "$trainerCoins c",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = goldAccentText,
                maxLines = 1,
              )
            }
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Storefront Hero Banner
      item {
        Card(
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.25.dp, SapphireSky.copy(alpha = 0.55f)),
          elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
          modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    colors =
                      listOf(
                        SapphireSky.copy(alpha = if (isDarkSurface) 0.30f else 0.20f),
                        ExpCyan.copy(alpha = if (isDarkSurface) 0.18f else 0.14f),
                        GoldenCompass.copy(alpha = if (isDarkSurface) 0.14f else 0.10f),
                        MaterialTheme.colorScheme.surface,
                      )
                  )
                )
                .padding(18.dp),
          ) {
            Canvas(modifier = Modifier.matchParentSize()) {
              val emblemCenter = Offset(size.width * 0.88f, size.height * 0.45f)
              val emblemRadius = size.height * 0.48f
              drawCircle(
                color = SapphireSky.copy(alpha = 0.11f),
                radius = emblemRadius,
                center = emblemCenter,
                style = Stroke(width = 7f),
              )
              drawLine(
                color = SapphireSky.copy(alpha = 0.11f),
                start = Offset(emblemCenter.x - emblemRadius, emblemCenter.y),
                end = Offset(emblemCenter.x + emblemRadius, emblemCenter.y),
                strokeWidth = 5f,
              )
              drawCircle(
                color = GoldenCompass.copy(alpha = 0.14f),
                radius = emblemRadius * 0.28f,
                center = emblemCenter,
              )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  shape = CircleShape,
                  color = SapphireSky.copy(alpha = if (isDarkSurface) 0.24f else 0.18f),
                  border = BorderStroke(1.5.dp, SapphireSky.copy(alpha = 0.7f)),
                  modifier = Modifier.size(50.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.Storefront,
                      contentDescription = null,
                      tint = sapphireAccentText,
                      modifier = Modifier.size(26.dp),
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text =
                      trainerName?.let { "Welcome, $it!" } ?: "PokéRealm Supply Counter",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "Purchases go straight into your Adventure Bag",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                StoreMetricPill(
                  icon = Icons.Filled.MonetizationOn,
                  label = "Balance",
                  value = "$trainerCoins PokéCoins",
                  accent = GoldenCompass,
                  accentText = goldAccentText,
                  isDarkSurface = isDarkSurface,
                  modifier = Modifier.weight(1f),
                )
                StoreMetricPill(
                  icon = Icons.Filled.Backpack,
                  label = "Bag Stock",
                  value = "$totalBagCount items",
                  accent = EmeraldMeadow,
                  accentText = emeraldAccentText,
                  isDarkSurface = isDarkSurface,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }

      // Category Filter Bar
      item {
        Row(
          modifier =
            Modifier.widthIn(max = 680.dp)
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StoreCategoryChip(
            label = "All (${inventory.size})",
            selected = selectedCategory == null,
            accentColor = SapphireSky,
            onClick = { selectedCategory = null },
          )
          StoreCategoryChip(
            label = "Poké Balls",
            selected = selectedCategory == ItemCategory.BALL,
            accentColor = CrimsonOrb,
            onClick = { selectedCategory = ItemCategory.BALL },
          )
          StoreCategoryChip(
            label = "Medicine",
            selected = selectedCategory == ItemCategory.POTION,
            accentColor = HpGreen,
            onClick = { selectedCategory = ItemCategory.POTION },
          )
          StoreCategoryChip(
            label = "Rare",
            selected = selectedCategory == ItemCategory.STONE,
            accentColor = GoldenCompass,
            onClick = { selectedCategory = ItemCategory.STONE },
          )
        }
      }

      // Store Catalog Items
      if (filteredItems.isEmpty()) {
        item {
          Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.ShoppingBag,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp),
              )
              Text(
                text = "No items in this category",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Select another filter above to browse Poké Mart inventory.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(filteredItems, key = { it.itemId }) { item ->
          StoreItemCard(
            item = item,
            trainerCoins = trainerCoins,
            isDarkSurface = isDarkSurface,
            onBuyOne = { onBuyItem(item.itemId, 1) },
            onBuyFive = { onBuyItem(item.itemId, 5) },
          )
        }
      }
    }
  }
}

@Composable
private fun StoreMetricPill(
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
private fun StoreCategoryChip(
  label: String,
  selected: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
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
private fun StoreItemCard(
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
  val accentTextColor = if (isDarkSurface) accentColor else lerp(accentColor, MidnightBg, 0.42f)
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

          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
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
