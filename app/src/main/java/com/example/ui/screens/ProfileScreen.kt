package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.ui.ProfileUiState
import com.example.ui.auth.AuthUser
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.bouncyClickable
import com.example.ui.theme.AppShapes
import com.example.ui.theme.SettingIconTone
import com.example.ui.theme.SiliconTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.util.Formatters

@Composable
fun ProfileScreen(
  state: ProfileUiState,
  authUser: AuthUser?,
  isSigningIn: Boolean,
  bottomContentPadding: PaddingValues,
  onSignInClick: () -> Unit,
  onSignOutClick: () -> Unit,
  onOpenThemePicker: () -> Unit,
  onSyncAll: () -> Unit,
  onMarkAllRead: () -> Unit,
  onClearCache: () -> Unit,
  modifier: Modifier = Modifier,
  scrollToTopTrigger: Int = 0,
) {
  val colors = SiliconTheme.colors
  val listState = rememberLazyListState()
  val density = LocalDensity.current
  val collapseRangePx = with(density) { 72.dp.toPx() }
  val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

  val collapseProgress by remember {
    derivedStateOf {
      when {
        listState.firstVisibleItemIndex > 0 -> 1f
        collapseRangePx <= 0f -> 0f
        else -> (listState.firstVisibleItemScrollOffset / collapseRangePx).coerceIn(0f, 1f)
      }
    }
  }

  LaunchedEffect(scrollToTopTrigger) {
    if (scrollToTopTrigger > 0) {
      listState.animateScrollToItem(0)
    }
  }

  val avatarStrokeColor = if (colors.isDark) {
    Color.White.copy(alpha = 0.16f)
  } else {
    Color.White.copy(alpha = 0.92f)
  }
  val displayName = authUser?.displayName ?: stringResource(R.string.guest_title)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    LazyColumn(
      state = listState,
      modifier = Modifier
        .fillMaxSize()
        .testTag("profile_list"),
      contentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = statusBarTop + 12.dp,
        bottom = bottomContentPadding.calculateBottomPadding() + 24.dp,
      ),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Open floating profile header (strictly transparent, zero card/border/shadow)
      item(key = "account_header", contentType = "account") {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
              alpha = (1f - collapseProgress * 0.7f).coerceIn(0f, 1f)
              translationY = -collapseProgress * 12.dp.toPx()
            }
            .padding(horizontal = 4.dp, vertical = 18.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          AccountAvatar(
            photoUrl = authUser?.photoUrl,
            contentDescription = displayName,
            size = 54.dp,
            strokeColor = avatarStrokeColor,
          )
          Spacer(modifier = Modifier.width(14.dp))
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Text(
              text = displayName,
              style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
              ),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (authUser != null && authUser.email.isNotBlank() && authUser.email != authUser.displayName) {
              Text(
                text = authUser.email,
                style = MaterialTheme.typography.bodySmall.copy(
                  fontSize = 13.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          if (authUser != null) {
            Row(
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("profile_sign_out_button")
                .bouncyClickable(
                  shape = AppShapes.Pill,
                  backgroundColor = Color.Transparent,
                  pressedScale = 0.96f,
                  role = Role.Button,
                  onClick = onSignOutClick,
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = stringResource(R.string.sign_out_short),
                style = MaterialTheme.typography.labelLarge.copy(
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
              )
            }
          } else if (isSigningIn) {
            Box(
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .padding(horizontal = 12.dp)
                .testTag("profile_sign_in_loading"),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          } else {
            Box(
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("profile_sign_in_button")
                .bouncyClickable(
                  shape = AppShapes.Pill,
                  backgroundColor = Color.Transparent,
                  pressedScale = 0.96f,
                  role = Role.Button,
                  onClick = onSignInClick,
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = stringResource(R.string.sign_in),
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

    // Appearance group
    item(key = "group_appearance", contentType = "settings_group") {
      SettingsIslandGroup(title = "外观") {
        SettingsItemRow(
          icon = Icons.Rounded.Palette,
          tone = colors.iconAppearance,
          title = "深浅色模式",
          trailingText = when (state.themeMode) {
            ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
            ThemeMode.LIGHT -> stringResource(R.string.theme_light)
            ThemeMode.DARK -> stringResource(R.string.theme_dark)
          },
          showChevron = true,
          onClick = onOpenThemePicker,
          testTag = "setting_theme_mode",
        )
      }
    }

    // Data & Sync group — dedicated restrained semantic color per item
    item(key = "group_sync", contentType = "settings_group") {
      SettingsIslandGroup(title = "同步与数据") {
        SettingsItemRow(
          icon = Icons.Rounded.Schedule,
          tone = colors.iconSchedule,
          title = "每小时更新",
          trailingText = Formatters.formatRelativeTime(state.lastNewsSyncMs),
          showChevron = false,
          onClick = null,
        )
        SettingsItemRow(
          icon = Icons.Rounded.AutoAwesome,
          tone = colors.iconAi,
          title = "Gemini 中文翻译",
          trailingText = if (state.isAiConfigured) "已启用" else "未启用",
          showChevron = false,
          onClick = null,
        )
        SettingsItemRow(
          icon = Icons.Rounded.Sync,
          tone = colors.iconSync,
          title = "同步全部",
          trailingContent = if (state.isRefreshingAll) {
            {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = colors.iconSync.content,
              )
            }
          } else null,
          showChevron = !state.isRefreshingAll,
          onClick = if (state.isRefreshingAll) null else onSyncAll,
          testTag = "setting_sync_all",
        )
        if (state.unreadCount > 0) {
          SettingsItemRow(
            icon = Icons.Rounded.DoneAll,
            tone = colors.iconRead,
            title = "全部标为已读",
            trailingBadge = "${state.unreadCount}",
            showChevron = false,
            onClick = onMarkAllRead,
            testTag = "setting_mark_all_read",
          )
        }
      }
    }

    // About group
    item(key = "group_about", contentType = "settings_group") {
      SettingsIslandGroup(title = "关于") {
        SettingsItemRow(
          icon = Icons.Rounded.Public,
          tone = colors.iconSource,
          title = "数据源",
          trailingText = "Silicon Floor",
          showChevron = false,
          onClick = null,
        )
        SettingsItemRow(
          icon = Icons.Rounded.Info,
          tone = colors.iconVersion,
          title = "版本",
          trailingText = "1.0",
          showChevron = false,
          onClick = null,
        )
      }
    }

    // Destructive cache action separated cleanly with spacing
    item(key = "group_danger", contentType = "danger") {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(AppShapes.Island)
          .background(colors.island, AppShapes.Island)
          .padding(6.dp),
      ) {
        SettingsItemRow(
          icon = Icons.Rounded.DeleteOutline,
          tone = colors.iconDanger,
          title = "清空缓存",
          titleColor = MaterialTheme.colorScheme.error,
          showChevron = false,
          onClick = onClearCache,
          testTag = "setting_clear_cache",
        )
      }
    }
    }

    // Scroll-linked compact frosted header bar (strictly invisible/transparent at scroll top)
    val collapsedBg = MaterialTheme.colorScheme.background.copy(alpha = 0.90f)
    Box(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
        .graphicsLayer {
          val p = ((collapseProgress - 0.15f) / 0.85f).coerceIn(0f, 1f)
          alpha = p
          translationY = (1f - p) * (-10.dp.toPx())
        }
        .background(collapsedBg)
        .statusBarsPadding()
        .height(56.dp)
        .padding(horizontal = 20.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AccountAvatar(
          photoUrl = authUser?.photoUrl,
          contentDescription = displayName,
          size = 30.dp,
          strokeColor = avatarStrokeColor,
        )
        Text(
          text = displayName,
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.SemiBold,
          ),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun AccountAvatar(
  photoUrl: String?,
  contentDescription: String,
  size: Dp,
  strokeColor: Color,
) {
  val iconSize = (size.value * 0.54f).dp
  Box(
    modifier = Modifier
      .size(size)
      .clip(CircleShape)
      .background(MaterialTheme.colorScheme.primaryContainer),
    contentAlignment = Alignment.Center,
  ) {
    if (!photoUrl.isNullOrBlank()) {
      SubcomposeAsyncImage(
        model = photoUrl,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .clip(CircleShape),
        loading = {
          Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(iconSize),
          )
        },
        error = {
          Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(iconSize),
          )
        },
      )
    } else {
      Icon(
        imageVector = Icons.Rounded.Person,
        contentDescription = contentDescription,
        tint = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.size(iconSize),
      )
    }
    Box(
      modifier = Modifier
        .matchParentSize()
        .border(width = 1.5.dp, color = strokeColor, shape = CircleShape),
    )
  }
}

@Composable
private fun SettingsIslandGroup(
  title: String,
  content: @Composable () -> Unit,
) {
  val colors = SiliconTheme.colors
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 12.dp),
    )
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(AppShapes.Island)
        .background(colors.island, AppShapes.Island)
        .padding(6.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      content()
    }
  }
}

@Composable
private fun SettingsItemRow(
  icon: ImageVector,
  tone: SettingIconTone,
  title: String,
  trailingText: String? = null,
  trailingBadge: String? = null,
  trailingContent: (@Composable () -> Unit)? = null,
  showChevron: Boolean = true,
  titleColor: Color = MaterialTheme.colorScheme.onSurface,
  testTag: String? = null,
  onClick: (() -> Unit)?,
) {
  val clickableModifier = if (onClick != null) {
    Modifier.bouncyClickable(
      shape = AppShapes.FloatingButton,
      backgroundColor = Color.Transparent,
      pressedScale = 1.0f,
      role = Role.Button,
      onClick = onClick,
    )
  } else {
    Modifier
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 56.dp)
      .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
      .then(clickableModifier)
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(36.dp)
        .clip(CircleShape)
        .background(tone.container),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tone.content,
        modifier = Modifier.size(19.dp),
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
      color = titleColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    if (trailingContent != null) {
      Spacer(modifier = Modifier.width(8.dp))
      trailingContent()
    } else if (!trailingBadge.isNullOrBlank()) {
      Spacer(modifier = Modifier.width(8.dp))
      SoftPillBadge(
        text = trailingBadge,
        backgroundColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
      )
    } else if (!trailingText.isNullOrBlank()) {
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = trailingText,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
    if (showChevron) {
      Spacer(modifier = Modifier.width(4.dp))
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
fun ThemePickerCapsuleContent(
  selectedMode: ThemeMode,
  onSelect: (ThemeMode) -> Unit,
) {
  val colors = SiliconTheme.colors
  val options = listOf(
    Triple(ThemeMode.SYSTEM, Icons.Rounded.BrightnessAuto, stringResource(R.string.theme_system)),
    Triple(ThemeMode.LIGHT, Icons.Rounded.LightMode, stringResource(R.string.theme_light)),
    Triple(ThemeMode.DARK, Icons.Rounded.DarkMode, stringResource(R.string.theme_dark)),
  )

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(AppShapes.Pill)
      .background(colors.recessed, AppShapes.Pill)
      .padding(4.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    options.forEach { (mode, icon, label) ->
      val selected = mode == selectedMode
      Column(
        modifier = Modifier
          .weight(1f)
          .defaultMinSize(minHeight = 64.dp)
          .bouncyClickable(
            shape = AppShapes.Pill,
            backgroundColor = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            pressedScale = 0.96f,
            role = Role.RadioButton,
            onClick = { onSelect(mode) },
          )
          .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          maxLines = 1,
          softWrap = false,
        )
      }
    }
  }
}
