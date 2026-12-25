package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light mode: cool-neutral mist canvas + pure high-luminance floating islands
val LightCanvas = Color(0xFFF1F4F8)
val LightIsland = Color(0xFFFFFFFF)
val LightIslandElevated = Color(0xFFF7F9FC)
val LightRecessed = Color(0xFFE6ECF3)
val LightOnSurface = Color(0xFF141B24)
val LightOnSurfaceVariant = Color(0xFF566272)

val LightPrimary = Color(0xFF28587A)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFD8E8F4)
val LightOnPrimaryContainer = Color(0xFF12334A)

val LightSecondary = Color(0xFF4A6073)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFE0E8F0)
val LightOnSecondaryContainer = Color(0xFF1E3242)

val LightTertiary = Color(0xFF2A6D67)
val LightTertiaryContainer = Color(0xFFD6EEEC)
val LightOnTertiaryContainer = Color(0xFF0E3935)

val LightError = Color(0xFFB34449)
val LightErrorContainer = Color(0xFFF9E5E6)
val LightOnErrorContainer = Color(0xFF5E1B1F)

// Dark mode: deep slate canvas + elevated blue-gray islands
val DarkCanvas = Color(0xFF0E1319)
val DarkIsland = Color(0xFF171E27)
val DarkIslandElevated = Color(0xFF1E2733)
val DarkRecessed = Color(0xFF25303F)
val DarkOnSurface = Color(0xFFE9EFF6)
val DarkOnSurfaceVariant = Color(0xFF94A3B6)

val DarkPrimary = Color(0xFF8CC1E4)
val DarkOnPrimary = Color(0xFF0B2E46)
val DarkPrimaryContainer = Color(0xFF1D3B52)
val DarkOnPrimaryContainer = Color(0xFFCFE6F8)

val DarkSecondary = Color(0xFFB2C7DA)
val DarkOnSecondary = Color(0xFF1D3040)
val DarkSecondaryContainer = Color(0xFF263341)
val DarkOnSecondaryContainer = Color(0xFFD4E2EE)

val DarkTertiary = Color(0xFF7FD0C8)
val DarkTertiaryContainer = Color(0xFF1B3F3C)
val DarkOnTertiaryContainer = Color(0xFFC4EEEA)

val DarkError = Color(0xFFEA8A8E)
val DarkErrorContainer = Color(0xFF3E2023)
val DarkOnErrorContainer = Color(0xFFFAD7D9)

@Immutable
data class SettingIconTone(
  val container: Color,
  val content: Color,
)

@Immutable
data class SiliconColors(
  val gain: Color,
  val gainContainer: Color,
  val loss: Color,
  val lossContainer: Color,
  val warning: Color,
  val warningContainer: Color,
  val unreadDot: Color,
  val glassScrim: Color,
  val glassSurface: Color,
  val island: Color,
  val recessed: Color,
  val isDark: Boolean,
  val iconAppearance: SettingIconTone,
  val iconSchedule: SettingIconTone,
  val iconAi: SettingIconTone,
  val iconSync: SettingIconTone,
  val iconRead: SettingIconTone,
  val iconSource: SettingIconTone,
  val iconVersion: SettingIconTone,
  val iconDanger: SettingIconTone,
)

val LightSiliconColors = SiliconColors(
  gain = Color(0xFF1A7853),
  gainContainer = Color(0xFFE0F2EA),
  loss = Color(0xFFB5454A),
  lossContainer = Color(0xFFFAE6E7),
  warning = Color(0xFF9A6418),
  warningContainer = Color(0xFFF8EEDB),
  unreadDot = Color(0xFF28587A),
  glassScrim = Color(0x52121A24),
  glassSurface = Color(0xE8FFFFFF),
  island = LightIsland,
  recessed = LightRecessed,
  isDark = false,
  iconAppearance = SettingIconTone(Color(0xFFE8E4F7), Color(0xFF5A49A8)),
  iconSchedule = SettingIconTone(Color(0xFFDDEBF8), Color(0xFF286094)),
  iconAi = SettingIconTone(Color(0xFFD8F0EB), Color(0xFF1D7466)),
  iconSync = SettingIconTone(Color(0xFFDCEFF6), Color(0xFF236E85)),
  iconRead = SettingIconTone(Color(0xFFFAF0DA), Color(0xFF9A6A16)),
  iconSource = SettingIconTone(Color(0xFFE3ECFA), Color(0xFF3A5B9A)),
  iconVersion = SettingIconTone(Color(0xFFE9EDF2), Color(0xFF526071)),
  iconDanger = SettingIconTone(Color(0xFFF9E5E6), Color(0xFFB34449)),
)

val DarkSiliconColors = SiliconColors(
  gain = Color(0xFF63D1A3),
  gainContainer = Color(0xFF153629),
  loss = Color(0xFFEC8B90),
  lossContainer = Color(0xFF3B1E21),
  warning = Color(0xFFE3B663),
  warningContainer = Color(0xFF3A2D16),
  unreadDot = Color(0xFF8CC1E4),
  glassScrim = Color(0x73060A0F),
  glassSurface = Color(0xDC1C2530),
  island = DarkIsland,
  recessed = DarkRecessed,
  isDark = true,
  iconAppearance = SettingIconTone(Color(0xFF2C2645), Color(0xFFB9ACF5)),
  iconSchedule = SettingIconTone(Color(0xFF1B334B), Color(0xFF8BC1F0)),
  iconAi = SettingIconTone(Color(0xFF173B35), Color(0xFF7AD5C4)),
  iconSync = SettingIconTone(Color(0xFF1A3642), Color(0xFF82CCE2)),
  iconRead = SettingIconTone(Color(0xFF3A3018), Color(0xFFE6BE6B)),
  iconSource = SettingIconTone(Color(0xFF222E4A), Color(0xFF9AB6EF)),
  iconVersion = SettingIconTone(Color(0xFF252D38), Color(0xFF9EADC0)),
  iconDanger = SettingIconTone(Color(0xFF3E2023), Color(0xFFEA8A8E)),
)

val LocalSiliconColors = staticCompositionLocalOf { LightSiliconColors }
