package com.example.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class WindowWidthClass {
  Compact,
  Medium,
  Expanded,
}

enum class WindowHeightClass {
  Compact,
  Medium,
  Expanded,
}

@Immutable
data class AdaptiveLayoutMetrics(
  val maxWidth: Dp,
  val maxHeight: Dp,
  val widthClass: WindowWidthClass,
  val heightClass: WindowHeightClass,
) {
  val isLandscape: Boolean
    get() = maxWidth > maxHeight

  val isNarrowPhone: Boolean
    get() = maxWidth < 360.dp

  val isCompactHeight: Boolean
    get() = maxHeight < 520.dp

  val isCompactHeightLandscape: Boolean
    get() = isLandscape && maxHeight < 540.dp

  val isTwoColumnLandscape: Boolean
    get() = isLandscape && maxWidth >= 520.dp

  val isTabletOrWide: Boolean
    get() = widthClass != WindowWidthClass.Compact && maxHeight >= 520.dp

  val useBottomNavigationBar: Boolean
    get() = widthClass == WindowWidthClass.Compact && !isLandscape

  val horizontalPadding: Dp
    get() = when {
      isNarrowPhone -> 12.dp
      widthClass == WindowWidthClass.Compact -> 16.dp
      widthClass == WindowWidthClass.Medium -> 24.dp
      else -> 32.dp
    }

  val verticalPadding: Dp
    get() = when {
      maxHeight < 420.dp -> 10.dp
      isCompactHeight -> 14.dp
      else -> 20.dp
    }

  val dialogHorizontalPadding: Dp
    get() = when {
      maxWidth < 360.dp -> 12.dp
      maxWidth < 600.dp -> 18.dp
      else -> 28.dp
    }

  val dialogMaxWidth: Dp
    get() = when {
      isLandscape && maxWidth >= 600.dp -> 540.dp
      isLandscape -> 500.dp
      else -> 440.dp
    }

  val dialogMaxHeight: Dp
    get() = (maxHeight - 20.dp).coerceAtLeast(220.dp)

  val useCompactDialogHeader: Boolean
    get() = maxHeight < 560.dp || isCompactHeightLandscape
}

@Composable
fun BoxWithConstraintsScope.rememberAdaptiveLayoutMetrics(): AdaptiveLayoutMetrics {
  val w = maxWidth
  val h = maxHeight
  return remember(w, h) {
    val widthClass = when {
      w < 600.dp -> WindowWidthClass.Compact
      w < 840.dp -> WindowWidthClass.Medium
      else -> WindowWidthClass.Expanded
    }
    val heightClass = when {
      h < 480.dp -> WindowHeightClass.Compact
      h < 900.dp -> WindowHeightClass.Medium
      else -> WindowHeightClass.Expanded
    }
    AdaptiveLayoutMetrics(
      maxWidth = w,
      maxHeight = h,
      widthClass = widthClass,
      heightClass = heightClass,
    )
  }
}
