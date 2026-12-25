package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppShapes
import com.example.ui.theme.SiliconTheme

/**
 * Frameless, title-less, close-button-less centered frosted glass modal overlay.
 * Never blurs itself — caller blurs ONLY the background content layer (API 31+).
 * Dismisses cleanly on scrim tap or Back press.
 */
@Composable
fun GlassDialogOverlay(
  visible: Boolean,
  onDismiss: () -> Unit,
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = SiliconTheme.colors

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(220)),
    exit = fadeOut(tween(180)),
  ) {
    BackHandler(enabled = visible, onBack = onDismiss)

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(colors.glassScrim)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismiss,
        )
        .imePadding()
        .padding(horizontal = 24.dp, vertical = 24.dp),
      contentAlignment = Alignment.Center,
    ) {
      AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + scaleIn(tween(240), initialScale = 0.92f),
        exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.95f),
      ) {
        Column(
          modifier = Modifier
            .wrapContentSize()
            .widthIn(min = 220.dp, max = 340.dp)
            .clip(AppShapes.Dialog)
            .background(colors.glassSurface, AppShapes.Dialog)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {},
            )
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
          content = content,
        )
      }
    }
  }
}
