package com.example.ui.screens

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MarketMetaEntity
import com.example.data.local.StockEntity
import com.example.ui.StockSortOption
import com.example.ui.StocksUiState
import com.example.ui.TagFilterChip
import com.example.ui.components.CompactFilterStrip
import com.example.ui.components.CompactSortBar
import com.example.ui.components.CompactTabItem
import com.example.ui.components.CompanyAvatar
import com.example.ui.components.ExpandableSearchBar
import com.example.ui.components.FeedbackIconButton
import com.example.ui.components.FeedbackPillButton
import com.example.ui.components.FilterTabDensity
import com.example.ui.components.FilterTabVariant
import com.example.ui.components.ItemOverflowMenu
import com.example.ui.components.OverflowAction
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.SparklineChart
import com.example.ui.components.bouncyClickable
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.LaunchedEffect
import com.example.ui.components.ScrollRevealTopBar
import com.example.ui.components.rememberScrollRevealState
import com.example.ui.theme.AppShapes
import com.example.ui.theme.SiliconTheme
import com.example.ui.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StocksScreen(
  state: StocksUiState,
  bottomContentPadding: PaddingValues,
  onSearchExpandedChange: (Boolean) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSelectTag: (String) -> Unit,
  onSelectSort: (StockSortOption) -> Unit,
  onRefresh: () -> Unit,
  onOpenDetail: (StockEntity) -> Unit,
  onCloseDetail: () -> Unit,
  onToggleWatchlist: (StockEntity) -> Unit,
  onOpenNewsForSymbol: (String) -> Unit,
  modifier: Modifier = Modifier,
  scrollToTopTrigger: Int = 0,
) {
  val colors = SiliconTheme.colors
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

  LaunchedEffect(state.isSearchExpanded, state.isLoading, state.errorMessage, state.stocks.isEmpty()) {
    if (state.isSearchExpanded || state.isLoading || state.errorMessage != null || state.stocks.isEmpty()) {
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
        .imePadding(),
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
        state.isLoading -> StocksSkeletonList(totalTopInset, bottomContentPadding)
        state.errorMessage != null && state.stocks.isEmpty() -> {
          StocksErrorState(
            message = state.errorMessage,
            onRetry = onRefresh,
          )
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
              .testTag("stocks_list"),
            contentPadding = PaddingValues(
              start = 16.dp,
              end = 16.dp,
              top = totalTopInset + 4.dp,
              bottom = adjustedNavBottom + 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            state.marketMeta?.let { meta ->
              item(key = "market_overview", contentType = "overview") {
                MarketOverviewIsland(meta = meta)
              }
            }

            item(key = "filter_and_sort", contentType = "controls") {
              val tagItems = remember(state.tagChips) {
                state.tagChips.map { CompactTabItem(it.id, it.label, it.count) }
              }
              val sortItems = remember {
                StockSortOption.entries.map { CompactTabItem(it.name, it.label) }
              }
              Column(modifier = Modifier.fillMaxWidth()) {
                if (tagItems.isNotEmpty()) {
                  CompactFilterStrip(
                    items = tagItems,
                    selectedId = state.selectedTagId,
                    onSelect = onSelectTag,
                    variant = FilterTabVariant.GHOST_PILL,
                    density = FilterTabDensity.REGULAR,
                  )
                }
                CompactSortBar(
                  items = sortItems,
                  selectedId = state.sortOption.name,
                  onSelect = { id ->
                    StockSortOption.entries.firstOrNull { it.name == id }?.let(onSelectSort)
                  },
                  leadingText = "${state.stocks.size} 只标的",
                  variant = FilterTabVariant.GHOST_PILL,
                  density = FilterTabDensity.COMPACT,
                )
              }
            }

            if (state.stocks.isEmpty()) {
              item(key = "empty_filter", contentType = "empty") {
                StocksEmptyFilterState(
                  onClear = {
                    onSelectTag("all")
                    onSearchQueryChange("")
                  },
                )
              }
            } else {
              items(
                items = state.stocks,
                key = { it.symbol },
                contentType = { "stock_row" },
              ) { stock ->
                StockIslandCard(
                  stock = stock,
                  onClick = { onOpenDetail(stock) },
                  onToggleWatchlist = { onToggleWatchlist(stock) },
                  onOpenNews = { onOpenNewsForSymbol(stock.symbol) },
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
          label = "stocks_topbar",
        ) { expanded ->
          if (expanded) {
            ExpandableSearchBar(
              expanded = true,
              query = state.searchQuery,
              placeholder = stringResource(R.string.search_stocks_hint),
              onQueryChange = onSearchQueryChange,
              onCollapse = exitSearch,
              testTag = "stocks_search_input",
            )
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "硅脉",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                modifier = Modifier.weight(1f),
              )
              FeedbackIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.cd_search),
                onClick = {
                  if (revealState.isVisible || state.isSearchExpanded) {
                    onSearchExpandedChange(true)
                  }
                },
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                iconSize = 24.dp,
                testTag = "stocks_search_button",
              )
              FeedbackIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.cd_refresh),
                onClick = {
                  if (revealState.isVisible || state.isSearchExpanded) {
                    onRefresh()
                  }
                },
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                iconSize = 24.dp,
                testTag = "stocks_refresh_button",
              )
            }
          }
        }
      }
    }
  }

  state.selectedStock?.let { stock ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = onCloseDetail,
      sheetState = sheetState,
      shape = AppShapes.BottomSheet,
      containerColor = colors.island,
      tonalElevation = 0.dp,
      scrimColor = colors.glassScrim,
    ) {
      StockDetailSheetContent(
        stock = stock,
        onToggleWatchlist = { onToggleWatchlist(stock) },
        onOpenNews = { onOpenNewsForSymbol(stock.symbol) },
      )
    }
  }
}

@Composable
private fun MarketOverviewIsland(meta: MarketMetaEntity) {
  val colors = SiliconTheme.colors
  val isRiskOn = meta.regimeState.equals("risk_on", ignoreCase = true)
  val avgD1 = meta.avgD1 ?: 0.0
  val isPositive = avgD1 >= 0.0
  val total = (meta.upCount + meta.downCount).coerceAtLeast(1)
  val upRatio = meta.upCount.toFloat() / total.toFloat()

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(AppShapes.Island)
      .background(colors.island, AppShapes.Island)
      .padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SoftPillBadge(
          text = Formatters.regimeToZh(meta.regimeState),
          backgroundColor = if (isRiskOn) colors.gainContainer else colors.lossContainer,
          contentColor = if (isRiskOn) colors.gain else colors.loss,
          icon = if (isRiskOn) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
        )
        SoftPillBadge(
          text = if (meta.usMarketOpen) "美股盘中" else "美股休市",
          backgroundColor = colors.recessed,
          contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Text(
        text = "均值 ${Formatters.formatPct(meta.avgD1)}",
        style = MaterialTheme.typography.labelLarge,
        color = if (isPositive) colors.gain else colors.loss,
      )
    }

    // Breadth proportion bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(8.dp)
        .clip(AppShapes.Pill)
        .background(colors.lossContainer),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth(upRatio.coerceIn(0.03f, 0.97f))
          .height(8.dp)
          .clip(AppShapes.Pill)
          .background(colors.gain),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "涨 ${meta.upCount} · 跌 ${meta.downCount}",
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "站上 MA50 ${Formatters.formatPct(meta.above50, showPlus = false)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "MA200 ${Formatters.formatPct(meta.above200, showPlus = false)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun StockIslandCard(
  stock: StockEntity,
  onClick: () -> Unit,
  onToggleWatchlist: () -> Unit,
  onOpenNews: () -> Unit,
) {
  val colors = SiliconTheme.colors
  val d1 = stock.d1 ?: 0.0
  val isGain = d1 >= 0.0
  val sparkPoints = remember(stock.sparkCsv) { Formatters.parseSpark(stock.sparkCsv) }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .bouncyClickable(
        shape = AppShapes.Card,
        backgroundColor = colors.island,
        pressedScale = 0.98f,
        role = Role.Button,
        onClick = onClick,
      )
      .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    CompanyAvatar(
      symbol = stock.symbol,
      logoVersion = stock.logoVersion,
      size = 42.dp,
    )
    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Text(
          text = stock.symbol,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
        )
        if (stock.isWatchlisted) {
          Icon(
            imageVector = Icons.Rounded.Bookmark,
            contentDescription = stringResource(R.string.cd_watchlist),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
          )
        }
        if (stock.breakout) {
          SoftPillBadge(
            text = "突破",
            backgroundColor = colors.gainContainer,
            contentColor = colors.gain,
          )
        }
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = "${stock.name} · ${stock.themeLabel}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Spacer(modifier = Modifier.width(8.dp))

    SparklineChart(
      values = sparkPoints,
      isPositive = isGain,
      modifier = Modifier
        .width(52.dp)
        .height(28.dp),
    )

    Spacer(modifier = Modifier.width(10.dp))

    Column(
      horizontalAlignment = Alignment.End,
      modifier = Modifier.widthIn(min = 68.dp),
    ) {
      Text(
        text = Formatters.formatPrice(stock.lastPrice, stock.currency),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
      Spacer(modifier = Modifier.height(3.dp))
      SoftPillBadge(
        text = Formatters.formatPct(stock.d1),
        backgroundColor = if (isGain) colors.gainContainer else colors.lossContainer,
        contentColor = if (isGain) colors.gain else colors.loss,
      )
    }

    ItemOverflowMenu(
      actions = listOf(
        OverflowAction(
          label = "查看详情",
          icon = Icons.Rounded.ShowChart,
          onClick = onClick,
        ),
        OverflowAction(
          label = if (stock.isWatchlisted) "取消自选" else "加入自选",
          icon = if (stock.isWatchlisted) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
          onClick = onToggleWatchlist,
        ),
        OverflowAction(
          label = "相关新闻",
          icon = Icons.Rounded.Newspaper,
          onClick = onOpenNews,
        ),
      ),
    )
  }
}

@Composable
private fun StockDetailSheetContent(
  stock: StockEntity,
  onToggleWatchlist: () -> Unit,
  onOpenNews: () -> Unit,
) {
  val colors = SiliconTheme.colors
  val isGain = (stock.d1 ?: 0.0) >= 0.0
  val sparkPoints = remember(stock.sparkCsv) { Formatters.parseSpark(stock.sparkCsv) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      CompanyAvatar(
        symbol = stock.symbol,
        logoVersion = stock.logoVersion,
        size = 48.dp,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = stock.symbol,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          SoftPillBadge(
            text = stock.themeLabel,
            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
        Text(
          text = "${stock.name} · ${stock.market}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    // Price + Sparkline island
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(AppShapes.Card)
        .background(colors.recessed, AppShapes.Card)
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = Formatters.formatPrice(stock.lastPrice, stock.currency),
          style = MaterialTheme.typography.displaySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          SoftPillBadge(
            text = Formatters.formatPct(stock.d1),
            backgroundColor = if (isGain) colors.gainContainer else colors.lossContainer,
            contentColor = if (isGain) colors.gain else colors.loss,
          )
          if (stock.trend.isNotBlank()) {
            SoftPillBadge(
              text = Formatters.trendToZh(stock.trend),
              backgroundColor = colors.island,
              contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      SparklineChart(
        values = sparkPoints,
        isPositive = isGain,
        modifier = Modifier
          .fillMaxWidth()
          .height(92.dp),
      )
    }

    // Performance metrics grid
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(AppShapes.Card)
        .background(colors.recessed, AppShapes.Card)
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "阶段表现与估值",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricCell("周涨跌", Formatters.formatPct(stock.w1), Modifier.weight(1f))
        MetricCell("月涨跌", Formatters.formatPct(stock.m1), Modifier.weight(1f))
        MetricCell("今年以来", Formatters.formatPct(stock.ytd), Modifier.weight(1f))
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricCell("市值", Formatters.formatMarketCap(stock.marketCap), Modifier.weight(1f))
        MetricCell("营收增速", Formatters.formatPct(stock.revenueGrowthYoy), Modifier.weight(1f))
        MetricCell("毛利率", Formatters.formatPct(stock.grossMargin, showPlus = false), Modifier.weight(1f))
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricCell("52周高点", Formatters.formatPrice(stock.high52w, stock.currency), Modifier.weight(1f))
        MetricCell("距高点", Formatters.formatPct(stock.fromHigh52w), Modifier.weight(1f))
        MetricCell("RSI 14", stock.rsi14?.let { String.format(java.util.Locale.US, "%.1f", it) } ?: "--", Modifier.weight(1f))
      }
    }

    if (stock.latestNewsTitle.isNotBlank()) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .bouncyClickable(
            shape = AppShapes.Card,
            backgroundColor = colors.recessed,
            onClick = onOpenNews,
          )
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = "近 48 小时动态（${stock.newsCount48h}）",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = stock.latestNewsTitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    // Wrap-content action pills
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      FeedbackPillButton(
        text = if (stock.isWatchlisted) "已加自选" else "加入自选",
        icon = if (stock.isWatchlisted) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
        onClick = onToggleWatchlist,
        elevated = true,
      )
      FeedbackPillButton(
        text = "查看相关新闻",
        icon = Icons.Rounded.Newspaper,
        containerColor = colors.recessed,
        contentColor = MaterialTheme.colorScheme.onSurface,
        onClick = onOpenNews,
      )
    }
  }
}

@Composable
private fun MetricCell(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun StocksSkeletonList(topInset: androidx.compose.ui.unit.Dp, bottomPadding: PaddingValues) {
  val colors = SiliconTheme.colors
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp)
      .padding(top = topInset + 4.dp, bottom = bottomPadding.calculateBottomPadding()),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(106.dp)
        .clip(AppShapes.Island)
        .background(colors.island),
    )
    repeat(7) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(74.dp)
          .clip(AppShapes.Card)
          .background(colors.island.copy(alpha = 0.72f)),
      )
    }
  }
}

@Composable
private fun StocksEmptyFilterState(onClear: () -> Unit) {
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
      imageVector = Icons.Rounded.FilterListOff,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(36.dp),
    )
    Text(
      text = "没有匹配的股票",
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    FeedbackPillButton(
      text = "重置筛选",
      onClick = onClear,
    )
  }
}

@Composable
private fun StocksErrorState(message: String, onRetry: () -> Unit) {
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
        text = "暂时无法加载股票数据",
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
