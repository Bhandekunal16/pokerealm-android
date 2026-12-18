package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.OwnedPokemon
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.pokemonTypeColor
import com.example.ui.theme.rememberAdaptiveLayoutMetrics
import com.example.ui.viewmodel.PokemonTransferUiState

@Composable
internal fun TransferConfirmationDialog(
  state: PokemonTransferUiState.Confirm,
  onSelectRecipient: (Long) -> Unit,
  onConfirmTransfer: () -> Unit,
  onDismiss: () -> Unit,
) {
  val target = state.target
  val typeAccent = pokemonTypeColor(target.primaryType)
  val formattedSpecies =
    target.speciesName.split("-").joinToString(" ") { part ->
      part.replaceFirstChar { it.uppercase() }
    }
  val hasDuplicates = state.duplicates.isNotEmpty()
  val confirmEnabled = !state.isSubmitting && (!hasDuplicates || state.selectedRecipientUid != null)

  Dialog(
    onDismissRequest = { if (!state.isSubmitting) onDismiss() },
    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
  ) {
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(vertical = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      val metrics = rememberAdaptiveLayoutMetrics()
      val isCompactHeader = metrics.useCompactDialogHeader
      val bodyPad = if (metrics.isNarrowPhone) 12.dp else 16.dp
      val stackButtons = metrics.maxWidth < 330.dp

      Card(
        shape = RoundedCornerShape(if (metrics.isNarrowPhone) 20.dp else 24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, CrimsonOrb.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = metrics.dialogHorizontalPadding)
            .widthIn(max = 520.dp)
            .heightIn(max = metrics.dialogMaxHeight)
            .testTag("transfer_confirm_dialog"),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          // Header
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .background(
                  Brush.horizontalGradient(
                    listOf(typeAccent.copy(alpha = 0.24f), CrimsonOrb.copy(alpha = 0.20f)),
                  ),
                )
                .padding(if (isCompactHeader) 12.dp else 16.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              PokemonArtwork(
                imageUrl = target.artworkUrl,
                name = target.displayName,
                primaryType = target.primaryType,
                size = if (isCompactHeader) 54.dp else 72.dp,
              )
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                  text = "Transfer to Professor?",
                  style = if (isCompactHeader) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${target.displayName} • Lv.${target.level}",
                  style = if (isCompactHeader) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                  color = adaptiveAccent(typeAccent),
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (!isCompactHeader && !target.nickname.isNullOrBlank() && !target.nickname.equals(formattedSpecies, ignoreCase = true)) {
                  Text(
                    text = "Species: $formattedSpecies",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    Icons.Filled.Warning,
                    contentDescription = null,
                    tint = CrimsonOrb,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = "This action cannot be undone.",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonOrb,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }

          // Scrollable Middle Body
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = bodyPad, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (hasDuplicates) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = EmeraldMeadow.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, EmeraldMeadow.copy(alpha = 0.50f)),
                modifier = Modifier.fillMaxWidth().testTag("transfer_duplicate_banner"),
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = adaptiveAccent(GoldenCompass),
                    modifier = Modifier.size(20.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text =
                        if (state.duplicates.size == 1) "Duplicate $formattedSpecies detected!"
                        else "${state.duplicates.size} matching $formattedSpecies found!",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = adaptiveAccent(EmeraldMeadow),
                    )
                    Text(
                      text = "Bonus Reward: +${state.xpReward} XP for 1 existing $formattedSpecies.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = GoldenCompass.copy(alpha = 0.22f),
                  ) {
                    Text(
                      text = "+${state.xpReward} XP",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = adaptiveAccent(GoldenCompass),
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
              }

              Text(
                text =
                  if (state.duplicates.size == 1) "XP Reward Recipient"
                  else "Choose 1 Recipient (Party & PC Storage)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              val listMaxH = if (isCompactHeader) 150.dp else 220.dp
              LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = listMaxH),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                items(state.duplicates, key = { it.uid }) { candidate ->
                  val selected = candidate.uid == state.selectedRecipientUid
                  DuplicateRecipientCard(
                    candidate = candidate,
                    selected = selected,
                    onClick = { onSelectRecipient(candidate.uid) },
                  )
                }
              }
            } else {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().testTag("transfer_no_duplicate_banner"),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    Icons.Filled.Info,
                    contentDescription = null,
                    tint = adaptiveAccent(SapphireSky),
                    modifier = Modifier.size(22.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "No matching $formattedSpecies found",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = "This Pokémon will be sent to the Professor with no duplicate bonus XP.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }

          // Pinned Footer Buttons
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
          if (stackButtons) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = bodyPad, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ConfirmTransferButton(
                isSubmitting = state.isSubmitting,
                enabled = confirmEnabled,
                onClick = onConfirmTransfer,
                modifier = Modifier.fillMaxWidth(),
              )
              OutlinedButton(
                onClick = onDismiss,
                enabled = !state.isSubmitting,
                shape = RoundedCornerShape(14.dp),
                modifier =
                  Modifier.fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("cancel_transfer_button"),
              ) {
                Text("Cancel", fontWeight = FontWeight.SemiBold)
              }
            }
          } else {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(horizontal = bodyPad, vertical = if (isCompactHeader) 10.dp else 14.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = onDismiss,
                enabled = !state.isSubmitting,
                shape = RoundedCornerShape(14.dp),
                modifier =
                  Modifier.weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("cancel_transfer_button"),
              ) {
                Text("Cancel", fontWeight = FontWeight.SemiBold)
              }
              ConfirmTransferButton(
                isSubmitting = state.isSubmitting,
                enabled = confirmEnabled,
                onClick = onConfirmTransfer,
                modifier = Modifier.weight(1.25f),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ConfirmTransferButton(
  isSubmitting: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Button(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(14.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = CrimsonOrb,
        contentColor = Color.White,
      ),
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .testTag("confirm_transfer_button"),
  ) {
    if (isSubmitting) {
      CircularProgressIndicator(
        color = Color.White,
        strokeWidth = 2.dp,
        modifier = Modifier.size(18.dp),
      )
    } else {
      Icon(
        Icons.AutoMirrored.Filled.Send,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = "Transfer",
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun DuplicateRecipientCard(
  candidate: OwnedPokemon,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val expFraction =
    (candidate.exp.toFloat() / candidate.expForNextLevel.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
  Surface(
    shape = RoundedCornerShape(14.dp),
    color =
      if (selected) SapphireSky.copy(alpha = 0.16f)
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    border =
      BorderStroke(
        width = if (selected) 2.dp else 1.dp,
        color = if (selected) SapphireSky else MaterialTheme.colorScheme.outline,
      ),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag("transfer_recipient_${candidate.uid}"),
  ) {
    Row(
      modifier = Modifier.padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      PokemonArtwork(
        imageUrl = candidate.artworkUrl,
        name = candidate.displayName,
        primaryType = candidate.primaryType,
        size = 48.dp,
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "${candidate.displayName} • Lv.${candidate.level}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Surface(
            shape = RoundedCornerShape(50),
            color =
              if (candidate.isInParty) EmeraldMeadow.copy(alpha = 0.18f)
              else SapphireSky.copy(alpha = 0.18f),
          ) {
            Text(
              text = if (candidate.isInParty) "Party" else "Storage",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = adaptiveAccent(if (candidate.isInParty) EmeraldMeadow else SapphireSky),
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }
        LinearProgressIndicator(
          progress = { expFraction },
          color = ExpCyan,
          trackColor = MaterialTheme.colorScheme.surface,
          modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
        )
        Text(
          text = "XP ${candidate.exp} / ${candidate.expForNextLevel}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(
        imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
        contentDescription = if (selected) "Selected recipient" else "Select recipient",
        tint = if (selected) SapphireSky else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}
