package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.AppShapes
import com.example.ui.theme.SiliconTheme
import kotlin.math.abs

/**
 * In-place expanding pill search bar (no separate SearchScreen route).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpandableSearchBar(
  expanded: Boolean,
  query: String,
  placeholder: String,
  onQueryChange: (String) -> Unit,
  onCollapse: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String = "search_input",
) {
  val focusRequester = remember { FocusRequester() }
  val colors = SiliconTheme.colors
  val isImeVisible = WindowInsets.isImeVisible
  var hasImeBeenVisible by remember { mutableStateOf(false) }

  val exitSearch: () -> Unit = {
    hasImeBeenVisible = false
    onCollapse()
  }

  BackHandler(enabled = expanded) {
    exitSearch()
  }

  LaunchedEffect(expanded) {
    if (expanded) {
      hasImeBeenVisible = false
      focusRequester.requestFocus()
    } else {
      hasImeBeenVisible = false
    }
  }

  LaunchedEffect(isImeVisible, expanded) {
    if (!expanded) {
      hasImeBeenVisible = false
    } else if (isImeVisible) {
      hasImeBeenVisible = true
    } else if (hasImeBeenVisible) {
      exitSearch()
    }
  }

  AnimatedVisibility(
    visible = expanded,
    enter = fadeIn(tween(200)) + scaleIn(tween(220), initialScale = 0.94f),
    exit = fadeOut(tween(150)) + scaleOut(tween(160), targetScale = 0.96f),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .clip(AppShapes.SearchBar)
        .background(colors.island, AppShapes.SearchBar)
        .padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FeedbackIconButton(
        icon = Icons.AutoMirrored.Rounded.ArrowBack,
        contentDescription = stringResource(R.string.cd_back),
        onClick = exitSearch,
        iconSize = 20.dp,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Box(
        modifier = Modifier.weight(1f),
        contentAlignment = Alignment.CenterStart,
      ) {
        if (query.isEmpty()) {
          Text(
            text = placeholder,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        BasicTextField(
          value = query,
          onValueChange = onQueryChange,
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onSurface,
          ),
          cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(onSearch = { /* keep live results active */ }),
          modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag(testTag),
        )
      }
      if (query.isNotEmpty()) {
        FeedbackIconButton(
          icon = Icons.Rounded.Close,
          contentDescription = stringResource(R.string.cd_clear_search),
          onClick = { onQueryChange("") },
          iconSize = 18.dp,
          contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

data class OverflowAction(
  val label: String,
  val icon: ImageVector,
  val isDestructive: Boolean = false,
  val onClick: () -> Unit,
)

/**
 * Floating island 3-dot overflow menu with zero dividers and destructive action spaced at bottom.
 */
@Composable
fun ItemOverflowMenu(
  actions: List<OverflowAction>,
  modifier: Modifier = Modifier,
  iconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
  testTag: String? = null,
) {
  var expanded by remember { mutableStateOf(false) }
  val colors = SiliconTheme.colors
  val normalActions = remember(actions) { actions.filterNot { it.isDestructive } }
  val destructiveActions = remember(actions) { actions.filter { it.isDestructive } }

  Box(modifier = modifier) {
    FeedbackIconButton(
      icon = Icons.Rounded.MoreVert,
      contentDescription = stringResource(R.string.cd_more_options),
      onClick = { expanded = true },
      iconSize = 20.dp,
      contentColor = iconColor,
      testTag = testTag,
    )

    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      offset = DpOffset(x = (-4).dp, y = 4.dp),
      shape = AppShapes.OverflowMenu,
      containerColor = colors.island,
      tonalElevation = 0.dp,
      shadowElevation = if (colors.isDark) 2.dp else 6.dp,
      modifier = Modifier.widthIn(min = 160.dp, max = 220.dp),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        normalActions.forEach { action ->
          OverflowMenuItemRow(
            action = action,
            onInvoke = {
              expanded = false
              action.onClick()
            },
          )
        }
        if (normalActions.isNotEmpty() && destructiveActions.isNotEmpty()) {
          Spacer(modifier = Modifier.height(6.dp))
        }
        destructiveActions.forEach { action ->
          OverflowMenuItemRow(
            action = action,
            onInvoke = {
              expanded = false
              action.onClick()
            },
          )
        }
      }
    }
  }
}

@Composable
private fun OverflowMenuItemRow(
  action: OverflowAction,
  onInvoke: () -> Unit,
) {
  val contentColor = if (action.isDestructive) {
    MaterialTheme.colorScheme.error
  } else {
    MaterialTheme.colorScheme.onSurface
  }
  val bgColor = Color.Transparent

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 44.dp)
      .bouncyClickable(
        shape = AppShapes.MenuItem,
        backgroundColor = bgColor,
        pressedScale = 0.98f,
        role = Role.Button,
        onClick = onInvoke,
      )
      .padding(horizontal = 14.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = action.icon,
      contentDescription = null,
      tint = contentColor,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = action.label,
      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Company logo fetched from Silicon Floor's public logo route with deterministic monogram fallback.
 */
@Composable
fun CompanyAvatar(
  symbol: String,
  logoVersion: Long?,
  modifier: Modifier = Modifier,
  size: Dp = 42.dp,
) {
  val colors = SiliconTheme.colors
  val tintPalette = remember(colors.isDark) {
    if (colors.isDark) {
      listOf(
        Color(0xFF1F384D) to Color(0xFF9ACBEF),
        Color(0xFF1D3B36) to Color(0xFF83D5C9),
        Color(0xFF2D3148) to Color(0xFFB5BDF0),
        Color(0xFF3A3122) to Color(0xFFE6C38A),
        Color(0xFF382734) to Color(0xFFE0B0D5),
      )
    } else {
      listOf(
        Color(0xFFDDEBF6) to Color(0xFF225275),
        Color(0xFFDAF0EC) to Color(0xFF1B665D),
        Color(0xFFE5E6F6) to Color(0xFF3D4580),
        Color(0xFFF5EBD8) to Color(0xFF7A581B),
        Color(0xFFF3E2EE) to Color(0xFF723B61),
      )
    }
  }
  val (bg, fg) = tintPalette[abs(symbol.hashCode()) % tintPalette.size]
  val cleanLabel = remember(symbol) { symbol.substringBefore(".").take(3) }

  val fallback: @Composable () -> Unit = {
    Box(
      modifier = Modifier
        .size(size)
        .clip(AppShapes.InnerChip)
        .background(bg),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = cleanLabel,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = fg,
        maxLines = 1,
      )
    }
  }

  if (logoVersion != null && logoVersion > 0L) {
    val logoUrl = remember(symbol, logoVersion) {
      "https://siliconfloor.com/api/v1/logos/${symbol}?v=$logoVersion"
    }
    SubcomposeAsyncImage(
      model = ImageRequest.Builder(LocalContext.current)
        .data(logoUrl)
        .crossfade(true)
        .build(),
      contentDescription = "$symbol logo",
      contentScale = ContentScale.Fit,
      loading = { fallback() },
      error = { fallback() },
      modifier = modifier
        .size(size)
        .clip(AppShapes.InnerChip)
        .background(if (colors.isDark) Color(0xFFF0F4F8) else Color(0xFFF7F9FC))
        .padding(5.dp),
    )
  } else {
    Box(modifier = modifier) { fallback() }
  }
}

/**
 * Dynamic Canvas sparkline sized strictly from DrawScope.size.
 */
@Composable
fun SparklineChart(
  values: List<Double>,
  isPositive: Boolean,
  modifier: Modifier = Modifier,
) {
  val lineColor = if (isPositive) SiliconTheme.colors.gain else SiliconTheme.colors.loss

  Canvas(modifier = modifier) {
    if (values.size < 2) {
      val midY = size.height / 2f
      drawLine(
        color = lineColor.copy(alpha = 0.4f),
        start = Offset(0f, midY),
        end = Offset(size.width, midY),
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round,
      )
      return@Canvas
    }

    val minV = values.minOrNull() ?: 0.0
    val maxV = values.maxOrNull() ?: 1.0
    val range = (maxV - minV).takeIf { it > 0.00001 } ?: 1.0
    val padY = size.height * 0.12f
    val usableHeight = (size.height - padY * 2f).coerceAtLeast(1f)
    val stepX = size.width / (values.size - 1).coerceAtLeast(1)

    val linePath = Path()
    val fillPath = Path()

    values.forEachIndexed { idx, value ->
      val x = idx * stepX
      val normalized = ((value - minV) / range).toFloat()
      val y = padY + (1f - normalized) * usableHeight
      if (idx == 0) {
        linePath.moveTo(x, y)
        fillPath.moveTo(x, size.height)
        fillPath.lineTo(x, y)
      } else {
        linePath.lineTo(x, y)
        fillPath.lineTo(x, y)
      }
    }
    fillPath.lineTo(size.width, size.height)
    fillPath.close()

    drawPath(
      path = fillPath,
      brush = Brush.verticalGradient(
        colors = listOf(lineColor.copy(alpha = 0.22f), lineColor.copy(alpha = 0.0f)),
      ),
    )
    drawPath(
      path = linePath,
      color = lineColor,
      style = Stroke(
        width = 1.75.dp.toPx(),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
      ),
    )
  }
}

/**
 * Compact tinted status pill with zero border and zero shadow.
 */
@Composable
fun SoftPillBadge(
  text: String,
  backgroundColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
) {
  Row(
    modifier = modifier
      .clip(AppShapes.Pill)
      .background(backgroundColor, AppShapes.Pill)
      .padding(horizontal = 10.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(13.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = contentColor,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
