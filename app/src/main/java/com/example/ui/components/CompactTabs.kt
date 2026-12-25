package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SiliconTheme

enum class FilterTabVariant {
  GHOST_PILL,
  UNDERLINE,
}

enum class FilterTabDensity {
  COMPACT,
  REGULAR,
}

data class CompactTabItem(
  val id: String,
  val label: String,
  val count: Int = 0,
)

/**
 * Reusable ultra-clean filter / sort tab:
 * - Unselected: transparent background, zero border, muted secondary text.
 * - Selected: compact soft-tinted container (GHOST_PILL) or 2dp bottom bar (UNDERLINE).
 * - Preserves 48dp invisible touch target while compressing visible container to 24-32dp.
 */
@Composable
fun CompactTabChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  count: Int = 0,
  variant: FilterTabVariant = FilterTabVariant.GHOST_PILL,
  density: FilterTabDensity = FilterTabDensity.REGULAR,
  role: Role = Role.Tab,
) {
  val isDark = SiliconTheme.colors.isDark
  val primary = MaterialTheme.colorScheme.primary
  val interactionSource = remember { MutableInteractionSource() }

  val visualHeight = when (density) {
    FilterTabDensity.REGULAR -> 30.dp
    FilterTabDensity.COMPACT -> 26.dp
  }
  val horizontalPadding = when (density) {
    FilterTabDensity.REGULAR -> 10.dp
    FilterTabDensity.COMPACT -> 8.dp
  }
  val verticalPadding = when (density) {
    FilterTabDensity.REGULAR -> 3.dp
    FilterTabDensity.COMPACT -> 2.dp
  }
  val chipShape = when (density) {
    FilterTabDensity.REGULAR -> RoundedCornerShape(9.dp)
    FilterTabDensity.COMPACT -> RoundedCornerShape(7.dp)
  }

  val targetBg = if (selected && variant == FilterTabVariant.GHOST_PILL) {
    primary.copy(alpha = if (isDark) 0.18f else 0.11f)
  } else {
    Color.Transparent
  }
  val targetFg = if (selected) {
    primary
  } else {
    MaterialTheme.colorScheme.onSurfaceVariant
  }

  val animatedBg by animateColorAsState(
    targetValue = targetBg,
    animationSpec = tween(durationMillis = 180),
    label = "tab_bg",
  )
  val animatedFg by animateColorAsState(
    targetValue = targetFg,
    animationSpec = tween(durationMillis = 180),
    label = "tab_fg",
  )
  val indicatorProgress by animateFloatAsState(
    targetValue = if (selected && variant == FilterTabVariant.UNDERLINE) 1f else 0f,
    animationSpec = tween(durationMillis = 180),
    label = "tab_underline",
  )

  val textStyle = when (density) {
    FilterTabDensity.REGULAR -> MaterialTheme.typography.labelLarge
    FilterTabDensity.COMPACT -> MaterialTheme.typography.labelMedium
  }.copy(
    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
  )

  // Invisible >=48dp touch target wrapping the tight 26-30dp visible pill
  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        role = role,
        onClick = onClick,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .height(visualHeight)
        .clip(chipShape)
        .background(animatedBg, chipShape)
        .indication(interactionSource = interactionSource, indication = ripple(bounded = true))
        .padding(horizontal = horizontalPadding, vertical = verticalPadding),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = label,
          style = textStyle,
          color = animatedFg,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
        if (count > 0) {
          Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            ),
            color = animatedFg.copy(alpha = if (selected) 0.78f else 0.56f),
            maxLines = 1,
            softWrap = false,
          )
        }
      }

      if (variant == FilterTabVariant.UNDERLINE && indicatorProgress > 0.01f) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .graphicsLayer {
              alpha = indicatorProgress
              scaleX = indicatorProgress
            }
            .width(18.dp)
            .height(2.dp)
            .clip(RoundedCornerShape(1.dp))
            .background(primary),
        )
      }
    }
  }
}

/**
 * Single-row horizontally scrollable filter strip with transparent unselected items.
 */
@Composable
fun CompactFilterStrip(
  items: List<CompactTabItem>,
  selectedId: String,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
  variant: FilterTabVariant = FilterTabVariant.GHOST_PILL,
  density: FilterTabDensity = FilterTabDensity.REGULAR,
  hideCountForIds: Set<String> = setOf("all"),
) {
  LazyRow(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    contentPadding = PaddingValues(horizontal = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    items(items = items, key = { it.id }, contentType = { "compact_filter_tab" }) { item ->
      CompactTabChip(
        label = item.label,
        count = if (item.id in hideCountForIds) 0 else item.count,
        selected = item.id == selectedId,
        variant = variant,
        density = density,
        role = Role.Tab,
        onClick = { onSelect(item.id) },
      )
    }
  }
}

/**
 * Compact sort / dimension bar pairing optional left summary text with right-aligned sort tabs.
 */
@Composable
fun CompactSortBar(
  items: List<CompactTabItem>,
  selectedId: String,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
  leadingText: String? = null,
  variant: FilterTabVariant = FilterTabVariant.GHOST_PILL,
  density: FilterTabDensity = FilterTabDensity.COMPACT,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    if (!leadingText.isNullOrBlank()) {
      Text(
        text = leadingText,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        softWrap = false,
      )
    }
    Row(
      modifier = Modifier.horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      items.forEach { item ->
        CompactTabChip(
          label = item.label,
          selected = item.id == selectedId,
          variant = variant,
          density = density,
          role = Role.Button,
          onClick = { onSelect(item.id) },
        )
      }
    }
  }
}
