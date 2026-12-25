package com.example.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

private const val DIRECTION_THRESHOLD_PX = 8f
private const val REVEAL_DURATION_MS = 210

@Stable
class ScrollRevealState {
  var isVisible by mutableStateOf(true)
    private set

  private var accumulatedDelta = 0f

  fun show() {
    accumulatedDelta = 0f
    if (!isVisible) isVisible = true
  }

  fun hide() {
    accumulatedDelta = 0f
    if (isVisible) isVisible = false
  }

  val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
      val dy = available.y
      if (dy == 0f) return Offset.Zero

      // Reset accumulator whenever direction flips so reveal feels instantaneous on downward drag
      if ((dy > 0f && accumulatedDelta < 0f) || (dy < 0f && accumulatedDelta > 0f)) {
        accumulatedDelta = 0f
      }
      accumulatedDelta += dy

      if (accumulatedDelta < -DIRECTION_THRESHOLD_PX) {
        // Swiping content UP (reading further down) -> fade out header
        isVisible = false
        accumulatedDelta = 0f
      } else if (accumulatedDelta > DIRECTION_THRESHOLD_PX) {
        // Swiping content DOWN (anywhere in the list) -> immediately reveal header
        isVisible = true
        accumulatedDelta = 0f
      }
      return Offset.Zero
    }
  }
}

@Composable
fun rememberScrollRevealState(): ScrollRevealState = remember { ScrollRevealState() }

/**
 * Floating top chrome that fades and translates purely in the graphicsLayer draw phase
 * (zero per-frame recomposition). Always visible when [forceVisible] is true (e.g., search open).
 */
@Composable
fun BoxScope.ScrollRevealTopBar(
  revealState: ScrollRevealState,
  forceVisible: Boolean,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val effectiveVisible = forceVisible || revealState.isVisible
  val motionEnabled = remember {
    runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)
  }
  val animDuration = if (motionEnabled) REVEAL_DURATION_MS else 0
  val density = LocalDensity.current
  var measuredHeightPx by remember {
    mutableFloatStateOf(with(density) { 68.dp.toPx() })
  }

  val progress: State<Float> = animateFloatAsState(
    targetValue = if (effectiveVisible) 1f else 0f,
    animationSpec = tween(
      durationMillis = animDuration,
      easing = FastOutSlowInEasing,
    ),
    label = "topbar_reveal_progress",
  )

  val bgColor = MaterialTheme.colorScheme.background

  Box(
    modifier = modifier
      .fillMaxWidth()
      .onSizeChanged { size ->
        if (size.height > 0) measuredHeightPx = size.height.toFloat()
      }
      .graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = -(1f - p) * (measuredHeightPx * 0.48f)
      }
      .background(
        brush = Brush.verticalGradient(
          0f to bgColor.copy(alpha = 0.96f),
          0.78f to bgColor.copy(alpha = 0.90f),
          1f to Color.Transparent,
        ),
      )
      .statusBarsPadding(),
  ) {
    content()
  }
}
