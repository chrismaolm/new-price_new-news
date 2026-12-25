package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

enum class ThemeMode(val storageValue: String) {
  SYSTEM("system"),
  LIGHT("light"),
  DARK("dark");

  companion object {
    fun fromStorage(value: String?): ThemeMode =
      entries.firstOrNull { it.storageValue == value } ?: SYSTEM
  }
}

private val SiliconLightScheme: ColorScheme = lightColorScheme(
  primary = LightPrimary,
  onPrimary = LightOnPrimary,
  primaryContainer = LightPrimaryContainer,
  onPrimaryContainer = LightOnPrimaryContainer,
  secondary = LightSecondary,
  onSecondary = LightOnSecondary,
  secondaryContainer = LightSecondaryContainer,
  onSecondaryContainer = LightOnSecondaryContainer,
  tertiary = LightTertiary,
  tertiaryContainer = LightTertiaryContainer,
  onTertiaryContainer = LightOnTertiaryContainer,
  error = LightError,
  errorContainer = LightErrorContainer,
  onErrorContainer = LightOnErrorContainer,
  background = LightCanvas,
  onBackground = LightOnSurface,
  surface = LightIsland,
  onSurface = LightOnSurface,
  surfaceVariant = LightRecessed,
  onSurfaceVariant = LightOnSurfaceVariant,
  surfaceContainerLowest = LightIsland,
  surfaceContainerLow = LightIslandElevated,
  surfaceContainer = LightIsland,
  surfaceContainerHigh = LightRecessed,
  surfaceContainerHighest = LightRecessed,
)

private val SiliconDarkScheme: ColorScheme = darkColorScheme(
  primary = DarkPrimary,
  onPrimary = DarkOnPrimary,
  primaryContainer = DarkPrimaryContainer,
  onPrimaryContainer = DarkOnPrimaryContainer,
  secondary = DarkSecondary,
  onSecondary = DarkOnSecondary,
  secondaryContainer = DarkSecondaryContainer,
  onSecondaryContainer = DarkOnSecondaryContainer,
  tertiary = DarkTertiary,
  tertiaryContainer = DarkTertiaryContainer,
  onTertiaryContainer = DarkOnTertiaryContainer,
  error = DarkError,
  errorContainer = DarkErrorContainer,
  onErrorContainer = DarkOnErrorContainer,
  background = DarkCanvas,
  onBackground = DarkOnSurface,
  surface = DarkIsland,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkRecessed,
  onSurfaceVariant = DarkOnSurfaceVariant,
  surfaceContainerLowest = DarkIsland,
  surfaceContainerLow = DarkIslandElevated,
  surfaceContainer = DarkIsland,
  surfaceContainerHigh = DarkRecessed,
  surfaceContainerHighest = DarkRecessed,
)

@Composable
fun SiliconPulseTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  val targetScheme = if (isDark) SiliconDarkScheme else SiliconLightScheme
  val animSpec = tween<androidx.compose.ui.graphics.Color>(durationMillis = 220)

  val animatedScheme = targetScheme.copy(
    background = animateColorAsState(targetScheme.background, animSpec, label = "bg").value,
    surface = animateColorAsState(targetScheme.surface, animSpec, label = "surface").value,
    surfaceContainerLowest = animateColorAsState(
      targetScheme.surfaceContainerLowest, animSpec, label = "scLowest"
    ).value,
    surfaceContainerLow = animateColorAsState(
      targetScheme.surfaceContainerLow, animSpec, label = "scLow"
    ).value,
    surfaceContainerHigh = animateColorAsState(
      targetScheme.surfaceContainerHigh, animSpec, label = "scHigh"
    ).value,
    onSurface = animateColorAsState(targetScheme.onSurface, animSpec, label = "onSurface").value,
    onSurfaceVariant = animateColorAsState(
      targetScheme.onSurfaceVariant, animSpec, label = "onSurfaceVar"
    ).value,
  )

  val siliconColors = if (isDark) DarkSiliconColors else LightSiliconColors

  CompositionLocalProvider(LocalSiliconColors provides siliconColors) {
    MaterialTheme(
      colorScheme = animatedScheme,
      typography = Typography,
      shapes = SiliconShapes,
      content = content,
    )
  }
}

object SiliconTheme {
  val colors: SiliconColors
    @Composable get() = LocalSiliconColors.current
}
