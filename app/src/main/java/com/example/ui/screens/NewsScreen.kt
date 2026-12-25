package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.NewsArticleEntity
import com.example.ui.NewsUiState
import com.example.ui.TagFilterChip
import com.example.ui.components.CompactFilterStrip
import com.example.ui.components.CompactTabItem
import com.example.ui.components.ExpandableSearchBar
import com.example.ui.components.FeedbackIconButton
import com.example.ui.components.FeedbackPillButton
import com.example.ui.components.FilterTabDensity
import com.example.ui.components.FilterTabVariant
import com.example.ui.components.SoftPillBadge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.example.ui.components.ScrollRevealTopBar
import com.example.ui.components.bouncyClickable
import com.example.ui.components.rememberScrollRevealState
import com.example.ui.theme.AppShapes
import com.example.ui.theme.SiliconTheme
import com.example.ui.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsScreen(
  state: NewsUiState,
  bottomContentPadding: PaddingValues,
  onSearchExpandedChange: (Boolean) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSelectFilter: (String) -> Unit,
  onRefresh: () -> Unit,
  onRetryTranslation: () -> Unit,
  onOpenArticle: (NewsArticleEntity) -> Unit,
  onCloseArticle: () -> Unit,
  onToggleRead: (NewsArticleEntity) -> Unit,
  onToggleSaved: (NewsArticleEntity) -> Unit,
  onMarkAllRead: () -> Unit,
  modifier: Modifier = Modifier,
  scrollToTopTrigger: Int = 0,
) {
  val colors = SiliconTheme.colors
  val context = LocalContext.current
  val focusManager = LocalFocusManager.current
  val listState = rememberLazyListState()
  val revealState = rememberScrollRevealState()
  val topBarContentHeight = 68.dp
  val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val totalTopInset = statusBarTop + topBarContentHeight
  val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
  val adjustedNavBottom = (bottomContentPadding.calculateBottomPadding() - imeBottom).coerceAtLeast(0.dp)
  val pullRefreshState = rememberPullToRefreshState()

  LaunchedEffect(scrollToTopTrigger) {
    if (scrollToTopTrigger > 0) {
      revealState.show()
      listState.animateScrollToItem(0)
    }
  }

  val exitSearch: () -> Unit = {
    focusManager.clearFocus()
    onSearchQueryChange("")
    onSearchExpandedChange(false)
  }

  LaunchedEffect(state.isSearchExpanded, state.isLoading, state.errorMessage, state.articles.isEmpty()) {
    if (state.isSearchExpanded || state.isLoading || state.errorMessage != null || state.articles.isEmpty()) {
      revealState.show()
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .nestedScroll(revealState.nestedScrollConnection),
  ) {
    PullToRefreshBox(
      isRefreshing = state.isRefreshing,
      onRefresh = onRefresh,
      state = pullRefreshState,
      modifier = Modifier
        .fillMaxSize()
        .imePadding()
        .testTag("news_pull_to_refresh"),
      indicator = {
        PullToRefreshDefaults.Indicator(
          state = pullRefreshState,
          isRefreshing = state.isRefreshing,
          modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = totalTopInset),
        )
      },
    ) {
      when {
        state.isLoading -> NewsSkeletonList(totalTopInset, bottomContentPadding)
        state.errorMessage != null && state.articles.isEmpty() -> {
          NewsErrorState(message = state.errorMessage, onRetry = onRefresh)
        }
        else -> {
          LazyColumn(
            state = listState,
            modifier = Modifier
              .fillMaxSize()
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = state.isSearchExpanded,
                onClick = exitSearch,
              )
              .testTag("news_list"),
            contentPadding = PaddingValues(
              start = 16.dp,
              end = 16.dp,
              top = totalTopInset + 4.dp,
              bottom = adjustedNavBottom + 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (state.translationError != null) {
              item(key = "translation_error", contentType = "error") {
                TranslationErrorBar(
                  message = state.translationError,
                  onRetry = onRetryTranslation,
                )
              }
            }

            if (state.topicChips.isNotEmpty()) {
              item(key = "news_filters", contentType = "filters") {
                val tabItems = remember(state.topicChips) {
                  state.topicChips.map { CompactTabItem(it.id, it.label, it.count) }
                }
                CompactFilterStrip(
                  items = tabItems,
                  selectedId = state.selectedFilterId,
                  onSelect = onSelectFilter,
                  variant = FilterTabVariant.GHOST_PILL,
                  density = FilterTabDensity.REGULAR,
                )
              }
            }

            if (state.articles.isEmpty()) {
              item(key = "news_empty", contentType = "empty") {
                NewsEmptyState(
                  showingUnreadOnly = state.selectedFilterId == "unread",
                  onReset = {
                    onSelectFilter("all")
                    onSearchQueryChange("")
                  },
                )
              }
            } else {
              items(
                items = state.articles,
                key = { it.id },
                contentType = { "news_card" },
              ) { article ->
                NewsArticleCard(
                  article = article,
                  onClick = { onOpenArticle(article) },
                )
              }
            }
          }
        }
      }
    }

    ScrollRevealTopBar(
      revealState = revealState,
      forceVisible = state.isSearchExpanded || state.isLoading || state.errorMessage != null,
      modifier = Modifier.align(Alignment.TopCenter),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp)
          .defaultMinSize(minHeight = 52.dp),
        contentAlignment = Alignment.Center,
      ) {
        AnimatedContent(
          targetState = state.isSearchExpanded,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "news_topbar",
        ) { expanded ->
          if (expanded) {
            ExpandableSearchBar(
              expanded = true,
              query = state.searchQuery,
              placeholder = stringResource(R.string.search_news_hint),
              onQueryChange = onSearchQueryChange,
              onCollapse = exitSearch,
              testTag = "news_search_input",
            )
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = stringResource(R.string.tab_news),
                  style = MaterialTheme.typography.headlineMedium,
                  color = MaterialTheme.colorScheme.onBackground,
                  maxLines = 1,
                )
                if (state.unreadCount > 0) {
                  SoftPillBadge(
                    text = "${state.unreadCount}",
                    backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
                if (state.isTranslating) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              if (state.unreadCount > 0) {
                FeedbackIconButton(
                  icon = Icons.Rounded.DoneAll,
                  contentDescription = stringResource(R.string.mark_all_read),
                  onClick = {
                    if (revealState.isVisible || state.isSearchExpanded) {
                      onMarkAllRead()
                    }
                  },
                  containerColor = Color.Transparent,
                  iconSize = 24.dp,
                  testTag = "news_mark_all_read_button",
                )
              }
              FeedbackIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.cd_search),
                onClick = {
                  if (revealState.isVisible || state.isSearchExpanded) {
                    onSearchExpandedChange(true)
                  }
                },
                containerColor = Color.Transparent,
                iconSize = 24.dp,
                testTag = "news_search_button",
              )
              FeedbackIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.cd_refresh),
                onClick = {
                  if (revealState.isVisible || state.isSearchExpanded) {
                    onRefresh()
                  }
                },
                containerColor = Color.Transparent,
                iconSize = 24.dp,
                testTag = "news_refresh_button",
              )
            }
          }
        }
      }
    }
  }

  state.selectedArticle?.let { article ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = onCloseArticle,
      sheetState = sheetState,
      shape = AppShapes.BottomSheet,
      containerColor = colors.island,
      tonalElevation = 0.dp,
      scrimColor = colors.glassScrim,
    ) {
      NewsDetailSheetContent(
        article = article,
        onToggleRead = { onToggleRead(article) },
        onToggleSaved = { onToggleSaved(article) },
        onOpenExternal = { openUrlSafe(context, article.link) },
      )
    }
  }
}

@Composable
private fun TranslationErrorBar(
  message: String,
  onRetry: () -> Unit,
) {
  val colors = SiliconTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(AppShapes.Card)
      .background(colors.lossContainer, AppShapes.Card)
      .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = Icons.Rounded.Translate,
      contentDescription = null,
      tint = colors.loss,
      modifier = Modifier.size(18.dp),
    )
    Text(
      text = message,
      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
      color = colors.loss,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    FeedbackPillButton(
      text = stringResource(R.string.retry),
      containerColor = colors.island,
      contentColor = colors.loss,
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
      onClick = onRetry,
    )
  }
}

@Composable
private fun NewsArticleCard(
  article: NewsArticleEntity,
  onClick: () -> Unit,
) {
  val colors = SiliconTheme.colors
  val symbols = remember(article.symbolsCsv) { Formatters.parseCsv(article.symbolsCsv).take(3) }
  val isUnread = !article.isRead

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .bouncyClickable(
        shape = AppShapes.Card,
        backgroundColor = colors.island,
        pressedScale = 0.98f,
        role = Role.Button,
        onClick = onClick,
      )
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (isUnread) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(colors.unreadDot),
        )
        Spacer(modifier = Modifier.width(6.dp))
        SoftPillBadge(
          text = stringResource(R.string.unread),
          backgroundColor = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Spacer(modifier = Modifier.width(8.dp))
      }
      Text(
        text = article.source,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Icon(
        imageVector = Icons.Rounded.Schedule,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.size(13.dp),
      )
      Spacer(modifier = Modifier.width(3.dp))
      Text(
        text = Formatters.formatRelativeTime(article.collectedEpochMs),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }

    Text(
      text = article.titleZh.ifBlank { article.titleEn },
      style = MaterialTheme.typography.titleMedium.copy(
        fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Medium,
      ),
      color = if (isUnread) {
        MaterialTheme.colorScheme.onSurface
      } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.76f)
      },
      maxLines = 3,
      overflow = TextOverflow.Ellipsis,
    )

    val snippet = article.summaryZh.ifBlank { article.summaryEn }
    if (snippet.isNotBlank()) {
      Text(
        text = snippet,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      symbols.forEach { sym ->
        SoftPillBadge(
          text = sym,
          backgroundColor = colors.recessed,
          contentColor = MaterialTheme.colorScheme.onSurface,
        )
      }
      if (article.family.isNotBlank()) {
        SoftPillBadge(
          text = Formatters.topicToZh(article.family),
          backgroundColor = colors.recessed,
          contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(modifier = Modifier.weight(1f))
      if (article.isSaved) {
        Icon(
          imageVector = Icons.Rounded.Bookmark,
          contentDescription = "已收藏",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun NewsDetailSheetContent(
  article: NewsArticleEntity,
  onToggleRead: () -> Unit,
  onToggleSaved: () -> Unit,
  onOpenExternal: () -> Unit,
) {
  val colors = SiliconTheme.colors
  var showOriginal by remember { mutableStateOf(false) }
  val symbols = remember(article.symbolsCsv) { Formatters.parseCsv(article.symbolsCsv) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "${article.source} · ${Formatters.formatClockTime(article.collectedEpochMs)}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FeedbackPillButton(
        text = if (showOriginal) "中文" else "原文",
        icon = Icons.Rounded.Translate,
        containerColor = colors.recessed,
        contentColor = MaterialTheme.colorScheme.onSurface,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        onClick = { showOriginal = !showOriginal },
      )
    }

    Text(
      text = if (showOriginal) article.titleEn else article.titleZh.ifBlank { article.titleEn },
      style = MaterialTheme.typography.headlineSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )

    val bodyText = if (showOriginal) {
      article.summaryEn
    } else {
      article.summaryZh.ifBlank { article.summaryEn }
    }
    if (bodyText.isNotBlank()) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(AppShapes.Card)
          .background(colors.recessed, AppShapes.Card)
          .padding(16.dp),
      ) {
        Text(
          text = bodyText,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }

    if (symbols.isNotEmpty()) {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(items = symbols, key = { it }) { sym ->
          SoftPillBadge(
            text = sym,
            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (article.link.isNotBlank()) {
        FeedbackPillButton(
          text = "打开链接",
          icon = Icons.Rounded.OpenInNew,
          onClick = onOpenExternal,
          elevated = true,
        )
      }
      FeedbackPillButton(
        text = if (article.isSaved) "已收藏" else "收藏",
        icon = if (article.isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
        containerColor = colors.recessed,
        contentColor = MaterialTheme.colorScheme.onSurface,
        onClick = onToggleSaved,
      )
      FeedbackPillButton(
        text = if (article.isRead) "标未读" else "标已读",
        icon = if (article.isRead) Icons.Rounded.MarkEmailUnread else Icons.Rounded.MarkEmailRead,
        containerColor = colors.recessed,
        contentColor = MaterialTheme.colorScheme.onSurface,
        onClick = onToggleRead,
      )
    }
  }
}

@Composable
private fun NewsSkeletonList(topInset: androidx.compose.ui.unit.Dp, bottomPadding: PaddingValues) {
  val colors = SiliconTheme.colors
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp)
      .padding(top = topInset + 4.dp, bottom = bottomPadding.calculateBottomPadding()),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    repeat(6) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(116.dp)
          .clip(AppShapes.Card)
          .background(colors.island.copy(alpha = 0.72f)),
      )
    }
  }
}

@Composable
private fun NewsEmptyState(showingUnreadOnly: Boolean, onReset: () -> Unit) {
  val colors = SiliconTheme.colors
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(AppShapes.Island)
      .background(colors.island, AppShapes.Island)
      .padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(
      imageVector = if (showingUnreadOnly) Icons.Rounded.DoneAll else Icons.Rounded.Newspaper,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(36.dp),
    )
    Text(
      text = if (showingUnreadOnly) "暂无未读新闻" else "没有匹配的新闻",
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    FeedbackPillButton(
      text = "查看全部",
      onClick = onReset,
    )
  }
}

@Composable
private fun NewsErrorState(message: String, onRetry: () -> Unit) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.CloudOff,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(44.dp),
      )
      Text(
        text = "暂时无法获取最新新闻",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      FeedbackPillButton(
        text = stringResource(R.string.retry),
        icon = Icons.Rounded.Refresh,
        onClick = onRetry,
        elevated = true,
      )
    }
  }
}

private fun openUrlSafe(context: android.content.Context, url: String) {
  if (url.isBlank()) return
  val parsed = runCatching { Uri.parse(url) }.getOrNull() ?: return
  if (parsed.scheme != "https" && parsed.scheme != "http") return
  runCatching {
    val intent = Intent(Intent.ACTION_VIEW, parsed)
    context.startActivity(intent)
  }
}
