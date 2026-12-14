package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.OwnedPokemon
import com.example.domain.usecase.TransferPokemonResult
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SapphireSky
import com.example.ui.theme.pokemonTypeColor
import com.example.ui.viewmodel.PokemonTransferUiState

/**
 * Host dialog for the two-stage Pokémon Transfer-to-Professor experience:
 * 1. Explicit confirmation + duplicate detection + optional recipient selection (Party & PC Box)
 * 2. Animated transfer success, duplicate XP reward, and level-up notification summary
 */
@Composable
fun PokemonTransferFlowDialog(
  state: PokemonTransferUiState,
  onSelectRecipient: (Long) -> Unit,
  onConfirmTransfer: () -> Unit,
  onDismiss: () -> Unit,
) {
  when (state) {
    is PokemonTransferUiState.Confirm ->
      TransferConfirmationDialog(
        state = state,
        onSelectRecipient = onSelectRecipient,
        onConfirmTransfer = onConfirmTransfer,
        onDismiss = onDismiss,
      )
    is PokemonTransferUiState.Success ->
      TransferSuccessDialog(
        result = state.result,
        onDismiss = onDismiss,
      )
  }
}

@Composable
private fun TransferConfirmationDialog(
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
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Card(
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.5.dp, CrimsonOrb.copy(alpha = 0.55f)),
      elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 20.dp)
          .widthIn(max = 520.dp)
          .heightIn(max = 720.dp)
          .testTag("transfer_confirm_dialog"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Header with transferred Pokémon artwork & details
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.horizontalGradient(
                  listOf(typeAccent.copy(alpha = 0.24f), CrimsonOrb.copy(alpha = 0.20f)),
                ),
              )
              .padding(16.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            PokemonArtwork(
              imageUrl = target.artworkUrl,
              name = target.displayName,
              primaryType = target.primaryType,
              size = 76.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Transfer to Professor?",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "${target.displayName} • Lv.${target.level}",
                style = MaterialTheme.typography.titleMedium,
                color = typeAccent,
                fontWeight = FontWeight.SemiBold,
              )
              if (!target.nickname.isNullOrBlank() && !target.nickname.equals(formattedSpecies, ignoreCase = true)) {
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

        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Duplicate Detection & Potential Reward Banner
          if (hasDuplicates) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = EmeraldMeadow.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, EmeraldMeadow.copy(alpha = 0.50f)),
              modifier = Modifier.fillMaxWidth().testTag("transfer_duplicate_banner"),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  Icons.Filled.AutoAwesome,
                  contentDescription = null,
                  tint = GoldenCompass,
                  modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text =
                      if (state.duplicates.size == 1) "Duplicate $formattedSpecies detected!"
                      else "${state.duplicates.size} matching $formattedSpecies found!",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldMeadow,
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
                    color = GoldenCompass,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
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

            LazyColumn(
              modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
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
                  tint = SapphireSky,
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

          // Action Row: Cancel & Confirm Transfer
          Row(
            modifier = Modifier.fillMaxWidth(),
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
            Button(
              onClick = onConfirmTransfer,
              enabled = confirmEnabled,
              shape = RoundedCornerShape(14.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = CrimsonOrb,
                  contentColor = Color.White,
                ),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
              modifier =
                Modifier.weight(1.25f)
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("confirm_transfer_button"),
            ) {
              if (state.isSubmitting) {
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
        }
      }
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
        size = 52.dp,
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
              color = if (candidate.isInParty) EmeraldMeadow else SapphireSky,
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

@Composable
private fun TransferSuccessDialog(
  result: TransferPokemonResult.Success,
  onDismiss: () -> Unit,
) {
  var revealed by remember { mutableStateOf(false) }
  LaunchedEffect(result.transferredUid) { revealed = true }

  val popScale by animateFloatAsState(
    targetValue = if (revealed) 1f else 0.72f,
    animationSpec = spring(stiffness = 380f, dampingRatio = 0.62f),
    label = "transfer_success_pop",
  )

  val recipientAfter = result.recipientAfter
  val recipientBefore = result.recipientBefore
  val afterExpFraction =
    if (recipientAfter != null) {
      (recipientAfter.exp.toFloat() / recipientAfter.expForNextLevel.coerceAtLeast(1).toFloat())
        .coerceIn(0.03f, 1f)
    } else 0f
  val animatedExp by animateFloatAsState(
    targetValue = if (revealed) afterExpFraction else 0f,
    animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
    label = "transfer_xp_fill",
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Card(
      shape = RoundedCornerShape(26.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border =
        BorderStroke(
          width = 1.5.dp,
          color = if (result.levelsGained > 0) GoldenCompass else EmeraldMeadow.copy(alpha = 0.7f),
        ),
      elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 20.dp)
          .widthIn(max = 460.dp)
          .scale(popScale)
          .testTag("transfer_success_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(88.dp)
              .clip(CircleShape)
              .background(
                Brush.radialGradient(
                  listOf(
                    (if (result.levelsGained > 0) GoldenCompass else EmeraldMeadow).copy(alpha = 0.30f),
                    Color.Transparent,
                  ),
                ),
              ),
        ) {
          val showcaseMon = recipientAfter
          if (showcaseMon != null) {
            PokemonArtwork(
              imageUrl = showcaseMon.artworkUrl,
              name = showcaseMon.displayName,
              primaryType = showcaseMon.primaryType,
              size = 76.dp,
            )
          } else {
            Icon(
              Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = EmeraldMeadow,
              modifier = Modifier.size(56.dp),
            )
          }
        }

        Text(
          text = if (result.levelsGained > 0) "Level Up!" else "Transfer Complete",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.ExtraBold,
          color = if (result.levelsGained > 0) GoldenCompass else EmeraldMeadow,
        )

        Text(
          text = "Your ${result.transferredName} Lv. ${result.transferredLevel} was transferred to Professor.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )

        if (result.hasDuplicateReward && recipientBefore != null && recipientAfter != null) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, ExpCyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "Your ${recipientBefore.displayName} Lv. ${recipientBefore.level} received ${result.xpAwarded} XP!",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = ExpCyan,
                textAlign = TextAlign.Center,
              )
              if (result.levelsGained > 0) {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = GoldenCompass.copy(alpha = 0.22f),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      Icons.Filled.AutoAwesome,
                      contentDescription = null,
                      tint = GoldenCompass,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = "Congratulations! ${recipientAfter.displayName} reached Level ${recipientAfter.level}!",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = GoldenCompass,
                    )
                  }
                }
              }
              LinearProgressIndicator(
                progress = { animatedExp },
                color = ExpCyan,
                trackColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
              )
              Text(
                text = "Lv.${recipientAfter.level} • XP ${recipientAfter.exp} / ${recipientAfter.expForNextLevel}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (result.autoLearnedMoves.isNotEmpty()) {
                Text(
                  text = "Learned: ${result.autoLearnedMoves.joinToString { it.name }}",
                  style = MaterialTheme.typography.labelSmall,
                  color = EmeraldMeadow,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              if (result.evolvedTo != null) {
                Text(
                  text = "Evolved into ${result.evolvedTo.name.replaceFirstChar { it.uppercase() }}!",
                  style = MaterialTheme.typography.labelSmall,
                  color = GoldenCompass,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        } else {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Pokémon successfully transferred. No matching Pokémon was found to receive bonus XP.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        Button(
          onClick = onDismiss,
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = if (result.levelsGained > 0) GoldenCompass else EmeraldMeadow,
              contentColor = MidnightBg,
            ),
          modifier =
            Modifier.fillMaxWidth()
              .defaultMinSize(minHeight = 48.dp)
              .testTag("transfer_success_ok_button"),
        ) {
          Text(
            text = if (result.evolvedTo != null) "Continue to Evolution" else "Awesome!",
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}
