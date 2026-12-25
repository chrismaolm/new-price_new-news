package com.example.ui.components

import android.animation.ValueAnimator
import android.os.SystemClock
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppShapes
import com.example.ui.theme.SiliconTheme

private fun animationsEnabled(): Boolean = runCatching {
  ValueAnimator.areAnimatorsEnabled()
}.getOrDefault(true)

/**
 * Unified pressable surface modifier adhering strictly to:
 * graphicsLayer -> shadow -> clip -> background -> clickable(ripple(bounded = true))
 */
@Composable
fun Modifier.bouncyClickable(
  shape: Shape = AppShapes.Card,
  backgroundColor: Color = Color.Transparent,
  pressedScale: Float = 0.98f,
  baseElevation: Dp = 0.dp,
  shadowTint: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
  enableHaptics: Boolean = true,
  debounceMs: Long = 350L,
  role: Role? = null,
  enabled: Boolean = true,
  onClick: () -> Unit,
): Modifier {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val haptics = LocalHapticFeedback.current
  val motionEnabled = remember { animationsEnabled() }
  var lastClickAt by remember { mutableLongStateOf(0L) }

  val scale by animateFloatAsState(
    targetValue = if (isPressed && motionEnabled && enabled) pressedScale else 1f,
    animationSpec = spring(
      dampingRatio = 0.65f,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "press_scale",
  )

  val elevation by animateDpAsState(
    targetValue = if (isPressed || !enabled) 0.dp else baseElevation,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "press_elevation",
  )

  val shadowMod = if (baseElevation > 0.dp) {
    Modifier.shadow(
      elevation = elevation,
      shape = shape,
      clip = false,
      ambientColor = shadowTint,
      spotColor = shadowTint,
    )
  } else {
    Modifier
  }

  return this
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
    }
    .then(shadowMod)
    .clip(shape)
    .background(backgroundColor, shape)
    .clickable(
      interactionSource = interactionSource,
      indication = ripple(bounded = true),
      enabled = enabled,
      role = role,
      onClick = {
        val now = SystemClock.elapsedRealtime()
        if (now - lastClickAt >= debounceMs) {
          lastClickAt = now
          if (enableHaptics) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          }
          onClick()
        }
      },
    )
}

@Composable
fun FeedbackIconButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  containerColor: Color = Color.Transparent,
  contentColor: Color = MaterialTheme.colorScheme.onSurface,
  shape: Shape = AppShapes.Pill,
  iconSize: Dp = 22.dp,
  elevated: Boolean = false,
  testTag: String? = null,
) {
  val isDark = SiliconTheme.colors.isDark
  val baseElevation = if (elevated && !isDark) 4.dp else 0.dp

  Box(
    modifier = modifier
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
      .bouncyClickable(
        shape = shape,
        backgroundColor = containerColor,
        pressedScale = if (elevated) 0.92f else 0.90f,
        baseElevation = baseElevation,
        role = Role.Button,
        onClick = onClick,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = contentColor,
      modifier = Modifier.size(iconSize),
    )
  }
}

@Composable
fun FeedbackPillButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
  contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
  elevated: Boolean = false,
  enabled: Boolean = true,
  contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
  testTag: String? = null,
) {
  val isDark = SiliconTheme.colors.isDark
  val baseElevation = if (elevated && !isDark) 3.dp else 0.dp
  val effectiveContainer = if (enabled) containerColor else containerColor.copy(alpha = 0.45f)
  val effectiveContent = if (enabled) contentColor else contentColor.copy(alpha = 0.45f)

  Row(
    modifier = modifier
      .wrapContentWidth()
      .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
      .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
      .bouncyClickable(
        shape = AppShapes.Pill,
        backgroundColor = effectiveContainer,
        pressedScale = 0.96f,
        baseElevation = baseElevation,
        role = Role.Button,
        enabled = enabled,
        onClick = onClick,
      )
      .padding(contentPadding),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = effectiveContent,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge,
      color = effectiveContent,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
