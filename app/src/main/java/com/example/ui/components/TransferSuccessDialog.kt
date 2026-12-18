package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.domain.usecase.TransferPokemonResult
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.ExpCyan
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.rememberAdaptiveLayoutMetrics

@Composable
internal fun TransferSuccessDialog(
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
      val compact = metrics.useCompactDialogHeader
      val pad = if (metrics.isNarrowPhone) 14.dp else 18.dp

      Card(
        shape = RoundedCornerShape(if (metrics.isNarrowPhone) 20.dp else 26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border =
          BorderStroke(
            width = 1.5.dp,
            color = if (result.levelsGained > 0) GoldenCompass else EmeraldMeadow.copy(alpha = 0.7f),
          ),
        elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = metrics.dialogHorizontalPadding)
            .widthIn(max = metrics.dialogMaxWidth)
            .heightIn(max = metrics.dialogMaxHeight)
            .scale(popScale)
            .testTag("transfer_success_dialog"),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = pad, vertical = if (compact) 12.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(if (compact) 64.dp else 88.dp)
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
                  size = if (compact) 54.dp else 76.dp,
                )
              } else {
                Icon(
                  Icons.Filled.CheckCircle,
                  contentDescription = null,
                  tint = adaptiveAccent(EmeraldMeadow),
                  modifier = Modifier.size(if (compact) 42.dp else 56.dp),
                )
              }
            }

            Text(
              text = if (result.levelsGained > 0) "Level Up!" else "Transfer Complete",
              style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.ExtraBold,
              color = adaptiveAccent(if (result.levelsGained > 0) GoldenCompass else EmeraldMeadow),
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
                  modifier = Modifier.padding(12.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "Your ${recipientBefore.displayName} Lv. ${recipientBefore.level} received ${result.xpAwarded} XP!",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = adaptiveAccent(ExpCyan),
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
                          tint = adaptiveAccent(GoldenCompass),
                          modifier = Modifier.size(16.dp),
                        )
                        Text(
                          text = "Congratulations! ${recipientAfter.displayName} reached Level ${recipientAfter.level}!",
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.Bold,
                          color = adaptiveAccent(GoldenCompass),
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
                      color = adaptiveAccent(EmeraldMeadow),
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                  if (result.evolvedTo != null) {
                    Text(
                      text = "Evolved into ${result.evolvedTo.name.replaceFirstChar { it.uppercase() }}!",
                      style = MaterialTheme.typography.labelSmall,
                      color = adaptiveAccent(GoldenCompass),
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
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = pad, vertical = if (compact) 10.dp else 14.dp),
          ) {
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
