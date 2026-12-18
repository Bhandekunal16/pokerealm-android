package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GoldenCompass
import com.example.ui.viewmodel.GameTab

internal data class RailNavDestination(
  val tab: GameTab,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

/**
 * Collapsible Material 3 left navigation rail for landscape and wide screens.
 * Animates smoothly between expanded (full icons & labels) and collapsed (0.dp hidden)
 * so the game map receives maximum horizontal viewport space.
 */
@Composable
internal fun CollapsibleNavigationRail(
  destinations: List<RailNavDestination>,
  currentTab: GameTab,
  isCollapsed: Boolean,
  onSelectTab: (GameTab) -> Unit,
  onCollapse: () -> Unit,
  modifier: Modifier = Modifier,
  windowInsets: WindowInsets = NavigationRailDefaults.windowInsets,
) {
  AnimatedVisibility(
    visible = !isCollapsed,
    enter =
      expandHorizontally(
        expandFrom = Alignment.Start,
        animationSpec = tween(durationMillis = 220),
      ) + fadeIn(animationSpec = tween(durationMillis = 200)),
    exit =
      shrinkHorizontally(
        shrinkTowards = Alignment.Start,
        animationSpec = tween(durationMillis = 200),
      ) + fadeOut(animationSpec = tween(durationMillis = 160)),
    modifier = modifier,
  ) {
    NavigationRail(
      windowInsets = windowInsets,
      modifier = Modifier.fillMaxHeight().testTag("left_navigation_rail"),
      header = {
        IconButton(
          onClick = onCollapse,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .size(48.dp)
              .testTag("sidebar_collapse_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.MenuOpen,
            contentDescription = stringResource(R.string.sidebar_collapse_desc),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
      },
    ) {
      destinations.forEach { item ->
        val selected = currentTab == item.tab
        val label = stringResource(item.labelRes)
        NavigationRailItem(
          selected = selected,
          onClick = { onSelectTab(item.tab) },
          icon = {
            Icon(
              imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
              contentDescription = label,
            )
          },
          label = {
            Text(
              text = label,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          },
          modifier = Modifier.testTag("rail_${item.tab.name.lowercase()}"),
        )
      }
    }
  }
}

/**
 * Floating 48.dp-compliant reopen button shown along the left edge when the navigation rail is collapsed.
 */
@Composable
internal fun FloatingSidebarExpandButton(
  visible: Boolean,
  onExpand: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.85f, animationSpec = tween(200)),
    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f, animationSpec = tween(150)),
    modifier = modifier,
  ) {
    Surface(
      onClick = onExpand,
      shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp, topStart = 12.dp, bottomStart = 12.dp),
      color = FloatingHudColors.NavyGlass,
      border = BorderStroke(1.2.dp, FloatingHudColors.NavyBorder),
      shadowElevation = 4.dp,
      modifier = Modifier.minimumInteractiveComponentSize().size(48.dp).testTag("sidebar_expand_button"),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Filled.Menu,
          contentDescription = stringResource(R.string.sidebar_expand_desc),
          tint = Color.White,
          modifier = Modifier.size(22.dp),
        )
      }
    }
  }
}

/**
 * Dismissible notice shown when the host window/device stays in portrait orientation
 * (e.g. orientation lock unavailable or split-screen multi-window).
 */
@Composable
internal fun LandscapeRecommendationBanner(
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = FloatingHudColors.NavyGlass,
    border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.65f)),
    shadowElevation = 4.dp,
    modifier = modifier.widthIn(max = 420.dp).testTag("landscape_recommendation_banner"),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.ScreenRotation,
        contentDescription = null,
        tint = GoldenCompass,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = stringResource(R.string.landscape_recommendation_message),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        color = Color.White,
        modifier = Modifier.weight(1f),
      )
      IconButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize().size(48.dp).testTag("dismiss_landscape_recommendation"),
      ) {
        Icon(
          imageVector = Icons.Filled.Close,
          contentDescription = stringResource(R.string.landscape_recommendation_dismiss),
          tint = Color.White.copy(alpha = 0.85f),
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
