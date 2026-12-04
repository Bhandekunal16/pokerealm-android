package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.MidnightBg

/**
 * Unified colorful, RPG-themed popup dialog shell used across PokéRealm for story events,
 * quests, puzzles, treasures, signposts, evolutions, item selection, and account confirmations.
 */
@Composable
fun PokeRealmPopupDialog(
  title: String,
  badgeText: String,
  icon: ImageVector,
  accentColor: Color,
  secondaryAccent: Color = accentColor,
  subtitle: String? = null,
  testTagPrefix: String,
  dismissible: Boolean = true,
  onDismiss: () -> Unit,
  primaryButtonLabel: String? = null,
  primaryButtonEnabled: Boolean = true,
  primaryButtonColor: Color = accentColor,
  primaryButtonTestTag: String? = null,
  onPrimaryClick: (() -> Unit)? = null,
  secondaryButtonLabel: String? = null,
  secondaryButtonTestTag: String? = null,
  onSecondaryClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
  val readableAccent = if (isDarkSurface) accentColor else lerp(accentColor, MidnightBg, 0.42f)
  val readableSecondary =
    if (isDarkSurface) secondaryAccent else lerp(secondaryAccent, MidnightBg, 0.42f)
  val primaryContentColor =
    if (primaryButtonColor.luminance() > 0.45f) MidnightBg else Color.White

  Dialog(
    onDismissRequest = { if (dismissible) onDismiss() },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Card(
      shape = RoundedCornerShape(26.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.72f)),
      elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 20.dp)
          .widthIn(max = 460.dp)
          .testTag("${testTagPrefix}_dialog"),
    ) {
      Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        // Colorful Gradient Hero Header
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.linearGradient(
                  colors =
                    listOf(
                      accentColor.copy(alpha = if (isDarkSurface) 0.34f else 0.26f),
                      secondaryAccent.copy(alpha = if (isDarkSurface) 0.22f else 0.18f),
                      MaterialTheme.colorScheme.surface,
                    )
                )
              )
              .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 14.dp),
        ) {
          Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.55f)
            drawCircle(
              color = accentColor.copy(alpha = 0.12f),
              radius = size.minDimension * 0.42f,
              center = center,
              style = Stroke(width = 4f),
            )
            drawCircle(
              color = secondaryAccent.copy(alpha = 0.09f),
              radius = size.minDimension * 0.60f,
              center = center,
              style = Stroke(width = 2.5f),
            )
            drawPopupSparkle(Offset(size.width * 0.16f, size.height * 0.44f), 8f, accentColor.copy(alpha = 0.50f))
            drawPopupSparkle(Offset(size.width * 0.84f, size.height * 0.48f), 9f, secondaryAccent.copy(alpha = 0.50f))
          }

          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = RoundedCornerShape(50),
                color = accentColor.copy(alpha = if (isDarkSurface) 0.22f else 0.16f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.62f)),
              ) {
                Text(
                  text = badgeText.uppercase(),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = readableAccent,
                  maxLines = 1,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
              }

              if (dismissible) {
                IconButton(
                  onClick = onDismiss,
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .testTag("${testTagPrefix}_close_icon"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close $title",
                    tint = MaterialTheme.colorScheme.onSurface,
                  )
                }
              } else {
                Spacer(modifier = Modifier.height(48.dp))
              }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Luminous Emblem Crest
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
              Box(
                modifier =
                  Modifier.size(72.dp)
                    .background(
                      Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.36f), Color.Transparent)
                      ),
                      shape = CircleShape,
                    )
              )
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(2.dp, accentColor.copy(alpha = 0.85f)),
                shadowElevation = 5.dp,
                modifier = Modifier.size(56.dp),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier =
                    Modifier.background(
                      Brush.linearGradient(
                        colors =
                          listOf(
                            accentColor.copy(alpha = 0.24f),
                            secondaryAccent.copy(alpha = 0.20f),
                          )
                      )
                    ),
                ) {
                  Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = readableAccent,
                    modifier = Modifier.size(28.dp),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
              text = title,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(end = 8.dp),
            )

            if (!subtitle.isNullOrBlank()) {
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = subtitle,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = readableSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(end = 8.dp),
              )
            }
          }
        }

        // Body & Action Buttons
        Column(
          modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          content()

          if (primaryButtonLabel != null || secondaryButtonLabel != null) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (secondaryButtonLabel != null && onSecondaryClick != null) {
                OutlinedButton(
                  onClick = onSecondaryClick,
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.55f)),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                  modifier =
                    Modifier.weight(1f)
                      .defaultMinSize(minHeight = 48.dp)
                      .then(
                        if (secondaryButtonTestTag != null) Modifier.testTag(secondaryButtonTestTag)
                        else Modifier
                      ),
                ) {
                  Text(
                    text = secondaryButtonLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              if (primaryButtonLabel != null && onPrimaryClick != null) {
                Button(
                  onClick = onPrimaryClick,
                  enabled = primaryButtonEnabled,
                  shape = RoundedCornerShape(14.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = primaryButtonColor,
                      contentColor = primaryContentColor,
                    ),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                  modifier =
                    Modifier.weight(1f)
                      .defaultMinSize(minHeight = 48.dp)
                      .then(
                        if (primaryButtonTestTag != null) Modifier.testTag(primaryButtonTestTag)
                        else Modifier
                      ),
                ) {
                  Text(
                    text = primaryButtonLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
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
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPopupSparkle(
  center: Offset,
  radius: Float,
  color: Color,
) {
  val inner = radius * 0.34f
  val path =
    Path().apply {
      moveTo(center.x, center.y - radius)
      lineTo(center.x + inner, center.y - inner)
      lineTo(center.x + radius, center.y)
      lineTo(center.x + inner, center.y + inner)
      lineTo(center.x, center.y + radius)
      lineTo(center.x - inner, center.y + inner)
      lineTo(center.x - radius, center.y)
      lineTo(center.x - inner, center.y - inner)
      close()
    }
  drawPath(path = path, color = color)
}
