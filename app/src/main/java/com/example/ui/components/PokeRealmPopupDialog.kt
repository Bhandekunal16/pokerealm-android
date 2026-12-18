package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.rememberAdaptiveLayoutMetrics

/**
 * Unified colorful, RPG-themed popup dialog shell used across PokéRealm for story events,
 * quests, puzzles, treasures, signposts, evolutions, item selection, and account confirmations.
 *
 * Adapts to any portrait, landscape, narrow, or tablet viewport by pinning header and footer
 * actions outside the scrollable body and bounding height within safeDrawing insets.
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
      val stackButtons = metrics.maxWidth < 340.dp &&
        primaryButtonLabel != null &&
        secondaryButtonLabel != null

      Card(
        shape = RoundedCornerShape(if (metrics.isNarrowPhone) 20.dp else 26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.72f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = metrics.dialogHorizontalPadding)
            .widthIn(max = metrics.dialogMaxWidth)
            .heightIn(max = metrics.dialogMaxHeight)
            .testTag("${testTagPrefix}_dialog"),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          PopupDialogHeader(
            title = title,
            badgeText = badgeText,
            icon = icon,
            accentColor = accentColor,
            secondaryAccent = secondaryAccent,
            subtitle = subtitle,
            testTagPrefix = testTagPrefix,
            dismissible = dismissible,
            isDarkSurface = isDarkSurface,
            isCompactHeader = isCompactHeader,
            readableAccent = readableAccent,
            readableSecondary = readableSecondary,
            onDismiss = onDismiss,
          )

          val hasButtons =
            (primaryButtonLabel != null && onPrimaryClick != null) ||
              (secondaryButtonLabel != null && onSecondaryClick != null)
          val horizontalBodyPad = if (metrics.isNarrowPhone) 14.dp else 18.dp

          Column(
            modifier =
              Modifier.fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(
                  start = horizontalBodyPad,
                  end = horizontalBodyPad,
                  top = if (isCompactHeader) 4.dp else 2.dp,
                  bottom = if (hasButtons) 10.dp else 18.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            content()
          }

          if (hasButtons) {
            HorizontalDivider(
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
            if (stackButtons) {
              Column(
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(horizontal = horizontalBodyPad, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (primaryButtonLabel != null && onPrimaryClick != null) {
                  PopupPrimaryButton(
                    label = primaryButtonLabel,
                    enabled = primaryButtonEnabled,
                    containerColor = primaryButtonColor,
                    contentColor = primaryContentColor,
                    testTag = primaryButtonTestTag,
                    onClick = onPrimaryClick,
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
                if (secondaryButtonLabel != null && onSecondaryClick != null) {
                  PopupSecondaryButton(
                    label = secondaryButtonLabel,
                    accentColor = accentColor,
                    testTag = secondaryButtonTestTag,
                    onClick = onSecondaryClick,
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }
            } else {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(
                      horizontal = horizontalBodyPad,
                      vertical = if (isCompactHeader) 10.dp else 14.dp,
                    ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                if (secondaryButtonLabel != null && onSecondaryClick != null) {
                  PopupSecondaryButton(
                    label = secondaryButtonLabel,
                    accentColor = accentColor,
                    testTag = secondaryButtonTestTag,
                    onClick = onSecondaryClick,
                    modifier = Modifier.weight(1f),
                  )
                }
                if (primaryButtonLabel != null && onPrimaryClick != null) {
                  PopupPrimaryButton(
                    label = primaryButtonLabel,
                    enabled = primaryButtonEnabled,
                    containerColor = primaryButtonColor,
                    contentColor = primaryContentColor,
                    testTag = primaryButtonTestTag,
                    onClick = onPrimaryClick,
                    modifier = Modifier.weight(1f),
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
