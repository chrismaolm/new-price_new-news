package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SiliconTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class ToastVariant {
  CAPSULE,
  SOFT_SEMANTIC,
  ACTION_PILL,
}

enum class ToastTone {
  NEUTRAL,
  SUCCESS,
  WARNING,
  ERROR,
  INFO,
}

enum class ToastAnchor {
  BOTTOM,
  TOP,
}

@Immutable
data class FloatingToastMessage(
  val id: Long,
  val message: String,
  val variant: ToastVariant = ToastVariant.CAPSULE,
  val tone: ToastTone = ToastTone.NEUTRAL,
  val actionLabel: String? = null,
  val onAction: (() -> Unit)? = null,
  val durationMs: Long = if (actionLabel != null && onAction != null) 3600L else 2200L,
)

@Stable
class FloatingToastController {
  private var nextId = 1L
  val messages = mutableStateListOf<FloatingToastMessage>()

  fun show(
    message: String,
    variant: ToastVariant = ToastVariant.CAPSULE,
    tone: ToastTone = ToastTone.NEUTRAL,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    durationMs: Long? = null,
  ) {
    val hasAction = !actionLabel.isNullOrBlank() && onAction != null
    val resolvedVariant = if (hasAction) ToastVariant.ACTION_PILL else variant
    val resolvedDuration = durationMs ?: if (hasAction) 3600L else 2200L
    // Enforce max 2 concurrent toasts (drop oldest when overflowing)
    while (messages.size >= MAX_CONCURRENT_TOASTS) {
      messages.removeAt(0)
    }
    messages.add(
      FloatingToastMessage(
        id = nextId++,
        message = message,
        variant = resolvedVariant,
        tone = tone,
        actionLabel = actionLabel,
        onAction = onAction,
        durationMs = resolvedDuration,
      ),
    )
  }

  fun dismiss(id: Long) {
    messages.removeAll { it.id == id }
  }

  companion object {
    const val MAX_CONCURRENT_TOASTS = 2
  }
}

@Composable
fun rememberFloatingToastController(): FloatingToastController =
  remember { FloatingToastController() }

/**
 * Lightweight adaptive floating Toast/Snackbar host:
 * - fit-content width capped at 85% of container width
 * - floats 16-24dp above bottom nav bar or below status bar
 * - supports Capsule, Soft Semantic, and Action Pill forms
 * - auto-dismisses in 2.2s (3.6s with action), swipe up/down to dismiss, max 2 concurrent
 */
@Composable
fun FloatingToastHost(
  controller: FloatingToastController,
  modifier: Modifier = Modifier,
  anchor: ToastAnchor = ToastAnchor.BOTTOM,
  bottomOffset: Dp = 18.dp,
  topOffset: Dp = 12.dp,
) {
  if (controller.messages.isEmpty()) return

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .padding(
        top = if (anchor == ToastAnchor.TOP) topOffset else 0.dp,
        bottom = if (anchor == ToastAnchor.BOTTOM) bottomOffset else 0.dp,
      ),
    contentAlignment = if (anchor == ToastAnchor.TOP) Alignment.TopCenter else Alignment.BottomCenter,
  ) {
    val maxToastWidth = maxWidth * 0.85f
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      controller.messages.forEach { toast ->
        key(toast.id) {
          FloatingToastItem(
            toast = toast,
            maxToastWidth = maxToastWidth,
            anchor = anchor,
            onDismiss = { controller.dismiss(toast.id) },
          )
        }
      }
    }
  }
}

@Composable
private fun FloatingToastItem(
  toast: FloatingToastMessage,
  maxToastWidth: Dp,
  anchor: ToastAnchor,
  onDismiss: () -> Unit,
) {
  val colors = SiliconTheme.colors
  val density = LocalDensity.current
  val scope = rememberCoroutineScope()

  val dismissThresholdPx = with(density) { 32.dp.toPx() }
  val initialOffsetPx = with(density) { (if (anchor == ToastAnchor.BOTTOM) 18.dp else -18.dp).toPx() }

  val enterAlpha = remember(toast.id) { Animatable(0f) }
  val enterScale = remember(toast.id) { Animatable(0.92f) }
  val offsetY = remember(toast.id) { Animatable(initialOffsetPx) }

  LaunchedEffect(toast.id) {
    launch { enterAlpha.animateTo(1f, animationSpec = tween(180)) }
    launch { enterScale.animateTo(1f, animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)) }
    launch { offsetY.animateTo(0f, animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)) }
    delay(toast.durationMs)
    launch { enterAlpha.animateTo(0f, animationSpec = tween(160)) }
    offsetY.animateTo(initialOffsetPx * 0.7f, animationSpec = tween(160))
    onDismiss()
  }

  val isDark = colors.isDark
  val (containerColor, contentColor, iconTint, iconVector) = when (toast.variant) {
    ToastVariant.SOFT_SEMANTIC -> when (toast.tone) {
      ToastTone.SUCCESS -> ToastVisuals(
        bg = if (isDark) Color(0xFF1D332B).copy(alpha = 0.94f) else colors.gainContainer.copy(alpha = 0.96f),
        fg = if (isDark) Color(0xFFD5F3E6) else Color(0xFF124D3A),
        tint = colors.gain,
        icon = Icons.Rounded.CheckCircle,
      )
      ToastTone.WARNING -> ToastVisuals(
        bg = if (isDark) Color(0xFF3A3120).copy(alpha = 0.94f) else Color(0xFFFFF3DC).copy(alpha = 0.96f),
        fg = if (isDark) Color(0xFFF6E0B4) else Color(0xFF6B4B12),
        tint = if (isDark) Color(0xFFEBC16A) else Color(0xFFB57C14),
        icon = Icons.Rounded.WarningAmber,
      )
      ToastTone.ERROR -> ToastVisuals(
        bg = if (isDark) Color(0xFF3B2428).copy(alpha = 0.94f) else colors.lossContainer.copy(alpha = 0.96f),
        fg = if (isDark) Color(0xFFF9D5DB) else Color(0xFF6E1F2A),
        tint = colors.loss,
        icon = Icons.Rounded.ErrorOutline,
      )
      ToastTone.INFO -> ToastVisuals(
        bg = if (isDark) Color(0xFF1F3242).copy(alpha = 0.94f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.96f),
        fg = if (isDark) Color(0xFFD6E9FA) else MaterialTheme.colorScheme.onPrimaryContainer,
        tint = MaterialTheme.colorScheme.primary,
        icon = Icons.Rounded.Info,
      )
      ToastTone.NEUTRAL -> defaultCapsuleVisuals(isDark)
    }
    ToastVariant.CAPSULE, ToastVariant.ACTION_PILL -> {
      val base = defaultCapsuleVisuals(isDark)
      val semanticTint = when (toast.tone) {
        ToastTone.SUCCESS -> colors.gain to Icons.Rounded.CheckCircle
        ToastTone.WARNING -> (if (isDark) Color(0xFFEBC16A) else Color(0xFFB57C14)) to Icons.Rounded.WarningAmber
        ToastTone.ERROR -> colors.loss to Icons.Rounded.ErrorOutline
        ToastTone.INFO -> MaterialTheme.colorScheme.primary to Icons.Rounded.Info
        ToastTone.NEUTRAL -> null
      }
      if (semanticTint != null) {
        base.copy(tint = semanticTint.first, icon = semanticTint.second)
      } else {
        base
      }
    }
  }

  val shadowElevation = if (isDark) 6.dp else 10.dp
  val shadowColor = if (isDark) Color.Black.copy(alpha = 0.42f) else Color(0xFF1B2430).copy(alpha = 0.14f)

  val hasAction = toast.variant == ToastVariant.ACTION_PILL && !toast.actionLabel.isNullOrBlank() && toast.onAction != null

  Row(
    modifier = Modifier
      .wrapContentWidth()
      .widthIn(max = maxToastWidth)
      .graphicsLayer {
        val dragFade = (1f - (abs(offsetY.value) / (dismissThresholdPx * 3f))).coerceIn(0.35f, 1f)
        alpha = enterAlpha.value * dragFade
        scaleX = enterScale.value
        scaleY = enterScale.value
        translationY = offsetY.value
      }
      .shadow(
        elevation = shadowElevation,
        shape = CircleShape,
        clip = false,
        ambientColor = shadowColor,
        spotColor = shadowColor,
      )
      .clip(CircleShape)
      .background(containerColor, CircleShape)
      .pointerInput(toast.id) {
        detectVerticalDragGestures(
          onVerticalDrag = { change, dragAmount ->
            change.consume()
            scope.launch {
              offsetY.snapTo(offsetY.value + dragAmount)
            }
          },
          onDragEnd = {
            scope.launch {
              if (abs(offsetY.value) >= dismissThresholdPx) {
                val target = if (offsetY.value < 0f) -dismissThresholdPx * 2.2f else dismissThresholdPx * 2.2f
                launch { enterAlpha.animateTo(0f, tween(140)) }
                offsetY.animateTo(target, tween(140))
                onDismiss()
              } else {
                offsetY.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium))
              }
            }
          },
          onDragCancel = {
            scope.launch {
              offsetY.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium))
            }
          },
        )
      }
      .padding(
        start = if (iconVector != null) 12.dp else 16.dp,
        end = if (hasAction) 6.dp else 16.dp,
        top = if (hasAction) 4.dp else 10.dp,
        bottom = if (hasAction) 4.dp else 10.dp,
      )
      .testTag("floating_toast_item"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (iconVector != null) {
      Icon(
        imageVector = iconVector,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
    }
    Text(
      text = toast.message,
      style = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
      ),
      color = contentColor,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f, fill = false),
    )
    if (hasAction) {
      Spacer(modifier = Modifier.width(6.dp))
      Box(
        modifier = Modifier
          .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
          .bouncyClickable(
            shape = CircleShape,
            backgroundColor = Color.Transparent,
            pressedScale = 0.94f,
            role = Role.Button,
            onClick = {
              toast.onAction?.invoke()
              onDismiss()
            },
          )
          .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = toast.actionLabel!!,
          style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
          ),
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          softWrap = false,
        )
      }
    }
  }
}

private data class ToastVisuals(
  val bg: Color,
  val fg: Color,
  val tint: Color,
  val icon: androidx.compose.ui.graphics.vector.ImageVector?,
)

@Composable
private fun defaultCapsuleVisuals(isDark: Boolean): ToastVisuals = ToastVisuals(
  bg = if (isDark) Color(0xFF282F38).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.95f),
  fg = if (isDark) Color(0xFFEDF1F5) else Color(0xFF1F2732),
  tint = MaterialTheme.colorScheme.primary,
  icon = null,
)
