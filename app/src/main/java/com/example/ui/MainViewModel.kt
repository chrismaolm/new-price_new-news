package com.example.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.MarketMetaEntity
import com.example.data.local.NewsArticleEntity
import com.example.data.local.StockEntity
import com.example.data.local.UserPreferences
import com.example.data.repository.SiliconRepository
import com.example.ui.theme.ThemeMode
import com.example.ui.util.Formatters
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class StockSortOption(val label: String) {
  MARKET_CAP("市值"),
  DAY_CHANGE("日涨幅"),
  MONTH_CHANGE("月涨幅"),
  YTD("今年以来"),
}

@Immutable
data class TagFilterChip(
  val id: String,
  val label: String,
  val count: Int = 0,
)

@Immutable
data class StocksUiState(
  val stocks: List<StockEntity> = emptyList(),
  val marketMeta: MarketMetaEntity? = null,
  val tagChips: List<TagFilterChip> = emptyList(),
  val selectedTagId: String = "all",
  val sortOption: StockSortOption = StockSortOption.MARKET_CAP,
  val searchQuery: String = "",
  val isSearchExpanded: Boolean = false,
  val isLoading: Boolean = false,
  val isRefreshing: Boolean = false,
  val errorMessage: String? = null,
  val lastSyncMs: Long = 0L,
  val selectedStock: StockEntity? = null,
)

@Immutable
data class NewsUiState(
  val articles: List<NewsArticleEntity> = emptyList(),
  val totalCount: Int = 0,
  val unreadCount: Int = 0,
  val pendingTranslationCount: Int = 0,
  val isTranslating: Boolean = false,
  val translationError: String? = null,
  val topicChips: List<TagFilterChip> = emptyList(),
  val selectedFilterId: String = "all",
  val searchQuery: String = "",
  val isSearchExpanded: Boolean = false,
  val isLoading: Boolean = false,
  val isRefreshing: Boolean = false,
  val errorMessage: String? = null,
  val lastSyncMs: Long = 0L,
  val selectedArticle: NewsArticleEntity? = null,
  val aiTranslationEnabled: Boolean = true,
)

@Immutable
data class ProfileUiState(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val unreadCount: Int = 0,
  val totalNewsCount: Int = 0,
  val totalStocksCount: Int = 0,
  val watchlistCount: Int = 0,
  val lastNewsSyncMs: Long = 0L,
  val lastStocksSyncMs: Long = 0L,
  val isRefreshingAll: Boolean = false,
  val isAiConfigured: Boolean = true,
)

sealed interface UiEvent {
  data class ShowMessage(val message: String) : UiEvent
  data object NavigateToNews : UiEvent
}

@OptIn(FlowPreview::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = SiliconRepository(
    database = AppDatabase.get(application),
    preferences = UserPreferences(application),
  )

  private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 4)
  val events: SharedFlow<UiEvent> = _events.asSharedFlow()

  val themeMode: StateFlow<ThemeMode> = repository.preferences.themeMode
    .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

  val unreadNewsCount: StateFlow<Int> = repository.unreadCountFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

  // Stock filter controls
  private val stockSearchRaw = MutableStateFlow("")
  private val stockSearchDebounced = stockSearchRaw.debounce(200L).distinctUntilChanged()
    .let { flow -> kotlinx.coroutines.flow.merge(kotlinx.coroutines.flow.flowOf(""), flow).distinctUntilChanged() }
  private val stockSearchExpanded = MutableStateFlow(false)
  private val stockSelectedTag = MutableStateFlow("all")
  private val stockSort = MutableStateFlow(StockSortOption.MARKET_CAP)
  private val stockLoading = MutableStateFlow(false)
  private val stockRefreshing = MutableStateFlow(false)
  private val stockError = MutableStateFlow<String?>(null)
  private val selectedStockSymbol = MutableStateFlow<String?>(null)

  // News filter controls
  private val newsSearchRaw = MutableStateFlow("")
  private val newsSearchDebounced = newsSearchRaw.debounce(200L).distinctUntilChanged()
    .let { flow -> kotlinx.coroutines.flow.merge(kotlinx.coroutines.flow.flowOf(""), flow).distinctUntilChanged() }
  private val newsSearchExpanded = MutableStateFlow(false)
  private val newsSelectedFilter = MutableStateFlow("all")
  private val newsLoading = MutableStateFlow(false)
  private val newsRefreshing = MutableStateFlow(false)
  private val newsError = MutableStateFlow<String?>(null)
  private val selectedArticleId = MutableStateFlow<String?>(null)
  private val newsTranslating = MutableStateFlow(false)
  private val newsTranslationError = MutableStateFlow<String?>(null)

  private val profileRefreshingAll = MutableStateFlow(false)

  private data class StockControlState(
    val query: String,
    val expanded: Boolean,
    val tag: String,
    val sort: StockSortOption,
    val loading: Boolean,
    val refreshing: Boolean,
    val error: String?,
    val selectedSymbol: String?,
  )

  private val stockControlsFlow = combine(
    combine(stockSearchRaw, stockSearchExpanded, stockSelectedTag) { raw, exp, tag ->
      Triple(raw, exp, tag)
    },
    combine(stockSort, stockLoading, stockRefreshing, stockError, selectedStockSymbol) { sort, load, ref, err, sel ->
      StockControlState("", false, "", sort, load, ref, err, sel)
    },
  ) { (raw, exp, tag), rest ->
    rest.copy(query = raw, expanded = exp, tag = tag)
  }

  val stocksUiState: StateFlow<StocksUiState> = combine(
    repository.stocksFlow,
    repository.marketMetaFlow,
    repository.preferences.lastStocksSyncMs,
    stockSearchDebounced,
    stockControlsFlow,
  ) { allStocks, meta, lastSync, debouncedQuery, ctrl ->
    val chips = buildStockTagChips(allStocks)
    val q = debouncedQuery.trim().lowercase()
    val filtered = allStocks.filter { stock ->
      val tagMatch = when (ctrl.tag) {
        "all" -> true
        "watchlist" -> stock.isWatchlisted
        "benchmark" -> stock.role == "benchmark"
        "trend_up" -> stock.trend.equals("up", ignoreCase = true)
        "breakout" -> stock.breakout
        "squeeze" -> stock.squeeze
        else -> stock.themeId == ctrl.tag
      }
      if (!tagMatch) return@filter false
      if (q.isEmpty()) return@filter true
      stock.symbol.lowercase().contains(q) ||
        stock.name.lowercase().contains(q) ||
        stock.themeLabel.lowercase().contains(q) ||
        stock.themeId.lowercase().contains(q) ||
        stock.market.lowercase().contains(q) ||
        (ctrl.query.isNotBlank() && stock.latestNewsTitle.lowercase().contains(q))
    }

    val sorted = when (ctrl.sort) {
      StockSortOption.MARKET_CAP -> filtered.sortedWith(
        compareBy<StockEntity> { if (it.role == "benchmark") 0 else 1 }
          .thenByDescending { it.marketCap ?: -1.0 },
      )
      StockSortOption.DAY_CHANGE -> filtered.sortedByDescending { it.d1 ?: Double.NEGATIVE_INFINITY }
      StockSortOption.MONTH_CHANGE -> filtered.sortedByDescending { it.m1 ?: Double.NEGATIVE_INFINITY }
      StockSortOption.YTD -> filtered.sortedByDescending { it.ytd ?: Double.NEGATIVE_INFINITY }
    }

    val selected = ctrl.selectedSymbol?.let { sym -> allStocks.firstOrNull { it.symbol == sym } }

    StocksUiState(
      stocks = sorted,
      marketMeta = meta,
      tagChips = chips,
      selectedTagId = ctrl.tag,
      sortOption = ctrl.sort,
      searchQuery = ctrl.query,
      isSearchExpanded = ctrl.expanded,
      isLoading = ctrl.loading && allStocks.isEmpty(),
      isRefreshing = ctrl.refreshing,
      errorMessage = if (allStocks.isEmpty()) ctrl.error else null,
      lastSyncMs = lastSync,
      selectedStock = selected,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StocksUiState(isLoading = true))

  private data class NewsControlState(
    val query: String,
    val expanded: Boolean,
    val filter: String,
    val loading: Boolean,
    val refreshing: Boolean,
    val error: String?,
    val selectedId: String?,
    val translating: Boolean,
    val translationError: String?,
  )

  private val newsControlsFlow = combine(
    combine(newsSearchRaw, newsSearchExpanded, newsSelectedFilter) { raw, exp, filter ->
      Triple(raw, exp, filter)
    },
    combine(newsLoading, newsRefreshing, newsError, selectedArticleId) { load, ref, err, sel ->
      NewsControlState("", false, "", load, ref, err, sel, false, null)
    },
    combine(newsTranslating, newsTranslationError) { trans, tErr -> trans to tErr },
  ) { (raw, exp, filter), rest, (trans, tErr) ->
    rest.copy(
      query = raw,
      expanded = exp,
      filter = filter,
      translating = trans,
      translationError = tErr,
    )
  }

  val newsUiState: StateFlow<NewsUiState> = combine(
    repository.newsFlow,
    repository.preferences.lastNewsSyncMs,
    newsSearchDebounced,
    newsControlsFlow,
  ) { allNews, lastSync, debouncedQuery, ctrl ->
    val unread = allNews.count { !it.isRead }
    val pending = allNews.count { it.isPlaceholderTranslation || it.titleZh.isBlank() }
    val chips = buildNewsFilterChips(allNews, unread)
    val q = debouncedQuery.trim().lowercase()

    val filtered = allNews.filter { article ->
      val filterMatch = when (ctrl.filter) {
        "all" -> true
        "unread" -> !article.isRead
        "saved" -> article.isSaved
        else -> {
          val topics = Formatters.parseCsv(article.topicsCsv).map { it.lowercase() }
          article.family.equals(ctrl.filter, ignoreCase = true) ||
            topics.contains(ctrl.filter.lowercase())
        }
      }
      if (!filterMatch) return@filter false
      if (q.isEmpty()) return@filter true
      article.titleEn.lowercase().contains(q) ||
        article.titleZh.lowercase().contains(q) ||
        article.summaryEn.lowercase().contains(q) ||
        article.symbolsCsv.lowercase().contains(q) ||
        article.entitiesCsv.lowercase().contains(q) ||
        article.source.lowercase().contains(q)
    }

    val selected = ctrl.selectedId?.let { id -> allNews.firstOrNull { it.id == id } }

    NewsUiState(
      articles = filtered,
      totalCount = allNews.size,
      unreadCount = unread,
      pendingTranslationCount = pending,
      isTranslating = ctrl.translating,
      translationError = ctrl.translationError,
      topicChips = chips,
      selectedFilterId = ctrl.filter,
      searchQuery = ctrl.query,
      isSearchExpanded = ctrl.expanded,
      isLoading = ctrl.loading && allNews.isEmpty(),
      isRefreshing = ctrl.refreshing,
      errorMessage = if (allNews.isEmpty()) ctrl.error else null,
      lastSyncMs = lastSync,
      selectedArticle = selected,
      aiTranslationEnabled = repository.translationRepository.isAiConfigured,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NewsUiState(isLoading = true))

  val profileUiState: StateFlow<ProfileUiState> = combine(
    combine(themeMode, repository.newsFlow, repository.stocksFlow) { mode, news, stocks ->
      Triple(mode, news, stocks)
    },
    combine(
      repository.preferences.lastNewsSyncMs,
      repository.preferences.lastStocksSyncMs,
      profileRefreshingAll,
    ) { newsSync, stockSync, refreshing ->
      Triple(newsSync, stockSync, refreshing)
    },
  ) { (mode, news, stocks), (newsSync, stockSync, refreshing) ->
    ProfileUiState(
      themeMode = mode,
      unreadCount = news.count { !it.isRead },
      totalNewsCount = news.size,
      totalStocksCount = stocks.size,
      watchlistCount = stocks.count { it.isWatchlisted },
      lastNewsSyncMs = newsSync,
      lastStocksSyncMs = stockSync,
      isRefreshingAll = refreshing,
      isAiConfigured = repository.translationRepository.isAiConfigured,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileUiState())

  init {
    refreshStocks(isPullRefresh = false)
    refreshNews(isPullRefresh = false)
    startHourlyNewsPolling()
  }

  private fun startHourlyNewsPolling() {
    viewModelScope.launch {
      while (isActive) {
        delay(HOURLY_REFRESH_MS)
        val result = repository.refreshNews()
        result.onSuccess { newUnread ->
          triggerPendingTranslation()
          if (newUnread > 0) {
            _events.tryEmit(UiEvent.ShowMessage("已自动更新最新新闻（$newUnread 条未读）"))
          }
        }
      }
    }
  }

  fun refreshStocks(isPullRefresh: Boolean = true) {
    viewModelScope.launch {
      if (isPullRefresh) stockRefreshing.value = true else stockLoading.value = true
      stockError.value = null
      val res = repository.refreshStocks()
      res.onFailure { err ->
        val msg = err.localizedMessage ?: "无法连接 Silicon Floor 接口"
        stockError.value = msg
        if (isPullRefresh) {
          _events.tryEmit(UiEvent.ShowMessage("股票刷新失败，请稍后重试"))
        }
      }
      stockLoading.value = false
      stockRefreshing.value = false
    }
  }

  fun refreshNews(isPullRefresh: Boolean = true) {
    viewModelScope.launch {
      if (isPullRefresh) newsRefreshing.value = true else newsLoading.value = true
      newsError.value = null
      val res = repository.refreshNews()
      res.onSuccess { unread ->
        triggerPendingTranslation()
        if (isPullRefresh) {
          _events.tryEmit(UiEvent.ShowMessage("新闻已更新（当前 $unread 条未读）"))
        }
      }.onFailure { err ->
        val msg = err.localizedMessage ?: "无法获取最新新闻"
        newsError.value = msg
        if (isPullRefresh) {
          _events.tryEmit(UiEvent.ShowMessage("新闻刷新失败，请检查网络"))
        }
      }
      newsLoading.value = false
      newsRefreshing.value = false
    }
  }

  fun retryPendingTranslations() {
    triggerPendingTranslation()
  }

  private fun triggerPendingTranslation() {
    if (newsTranslating.value) return
    viewModelScope.launch {
      newsTranslating.value = true
      newsTranslationError.value = null
      val result = repository.translatePendingNews(batchSize = 8, maxArticlesPerPass = 24)
      result.onFailure { err ->
        newsTranslationError.value = err.localizedMessage ?: "AI 翻译暂时不可用，请重试"
      }
      newsTranslating.value = false
    }
  }

  fun refreshAllFromProfile() {
    viewModelScope.launch {
      profileRefreshingAll.value = true
      val stockRes = repository.refreshStocks()
      val newsRes = repository.refreshNews()
      profileRefreshingAll.value = false
      if (newsRes.isSuccess) {
        triggerPendingTranslation()
      }
      if (stockRes.isSuccess && newsRes.isSuccess) {
        _events.tryEmit(UiEvent.ShowMessage("股票与新闻均已同步"))
      } else {
        _events.tryEmit(UiEvent.ShowMessage("部分数据同步失败，请检查网络"))
      }
    }
  }

  // Stock actions
  fun setStockSearchExpanded(expanded: Boolean) {
    stockSearchExpanded.value = expanded
    if (!expanded) stockSearchRaw.value = ""
  }

  fun onStockSearchQueryChange(query: String) {
    stockSearchRaw.value = query
  }

  fun selectStockTag(tagId: String) {
    stockSelectedTag.value = tagId
  }

  fun selectStockSort(option: StockSortOption) {
    stockSort.value = option
  }

  fun openStockDetail(stock: StockEntity) {
    selectedStockSymbol.value = stock.symbol
  }

  fun closeStockDetail() {
    selectedStockSymbol.value = null
  }

  fun toggleWatchlist(stock: StockEntity) {
    viewModelScope.launch {
      repository.toggleWatchlist(stock.symbol, stock.isWatchlisted)
      val msg = if (stock.isWatchlisted) "已移出自选：${stock.symbol}" else "已加入自选：${stock.symbol}"
      _events.tryEmit(UiEvent.ShowMessage(msg))
    }
  }

  fun openNewsForSymbol(symbol: String) {
    selectedStockSymbol.value = null
    newsSelectedFilter.value = "all"
    newsSearchExpanded.value = true
    newsSearchRaw.value = symbol
    _events.tryEmit(UiEvent.NavigateToNews)
  }

  // News actions
  fun setNewsSearchExpanded(expanded: Boolean) {
    newsSearchExpanded.value = expanded
    if (!expanded) newsSearchRaw.value = ""
  }

  fun onNewsSearchQueryChange(query: String) {
    newsSearchRaw.value = query
  }

  fun selectNewsFilter(filterId: String) {
    newsSelectedFilter.value = filterId
  }

  fun openArticle(article: NewsArticleEntity) {
    selectedArticleId.value = article.id
    if (!article.isRead) {
      viewModelScope.launch { repository.markNewsRead(article.id) }
    }
  }

  fun closeArticle() {
    selectedArticleId.value = null
  }

  fun toggleArticleRead(article: NewsArticleEntity) {
    viewModelScope.launch {
      repository.toggleNewsRead(article.id, article.isRead)
    }
  }

  fun toggleArticleSaved(article: NewsArticleEntity) {
    viewModelScope.launch {
      repository.toggleNewsSaved(article.id, article.isSaved)
    }
  }

  fun markAllNewsRead() {
    viewModelScope.launch {
      repository.markAllNewsRead()
      _events.tryEmit(UiEvent.ShowMessage("已将全部新闻标为已读"))
    }
  }

  // Profile / Settings actions
  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { repository.preferences.setThemeMode(mode) }
  }

  fun clearLocalCache() {
    viewModelScope.launch {
      repository.clearCache()
      _events.tryEmit(UiEvent.ShowMessage("本地缓存已清空，正在重新获取"))
      refreshStocks(isPullRefresh = false)
      refreshNews(isPullRefresh = false)
    }
  }

  private fun buildStockTagChips(stocks: List<StockEntity>): List<TagFilterChip> {
    val chips = mutableListOf<TagFilterChip>()
    chips.add(TagFilterChip("all", "全部", stocks.size))
    val watchCount = stocks.count { it.isWatchlisted }
    if (watchCount > 0) {
      chips.add(TagFilterChip("watchlist", "自选", watchCount))
    }
    val benchCount = stocks.count { it.role == "benchmark" }
    if (benchCount > 0) {
      chips.add(TagFilterChip("benchmark", "基准 ETF", benchCount))
    }
    val upCount = stocks.count { it.trend.equals("up", ignoreCase = true) }
    if (upCount > 0) {
      chips.add(TagFilterChip("trend_up", "上升趋势", upCount))
    }
    val breakoutCount = stocks.count { it.breakout }
    if (breakoutCount > 0) {
      chips.add(TagFilterChip("breakout", "突破", breakoutCount))
    }
    val squeezeCount = stocks.count { it.squeeze }
    if (squeezeCount > 0) {
      chips.add(TagFilterChip("squeeze", "收敛", squeezeCount))
    }

    val themeGroups = stocks
      .filter { it.role != "benchmark" }
      .groupBy { it.themeId to it.themeLabel }
      .entries
      .sortedByDescending { it.value.size }

    themeGroups.forEach { (pair, list) ->
      chips.add(TagFilterChip(pair.first, pair.second, list.size))
    }
    return chips
  }

  private fun buildNewsFilterChips(articles: List<NewsArticleEntity>, unread: Int): List<TagFilterChip> {
    val chips = mutableListOf<TagFilterChip>()
    chips.add(TagFilterChip("all", "全部", articles.size))
    chips.add(TagFilterChip("unread", "未读", unread))
    val savedCount = articles.count { it.isSaved }
    if (savedCount > 0) {
      chips.add(TagFilterChip("saved", "收藏", savedCount))
    }

    val topicCounts = mutableMapOf<String, Int>()
    articles.forEach { article ->
      Formatters.parseCsv(article.topicsCsv).forEach { topic ->
        topicCounts[topic] = (topicCounts[topic] ?: 0) + 1
      }
      if (article.family.isNotBlank()) {
        topicCounts[article.family] = (topicCounts[article.family] ?: 0) + 1
      }
    }
    topicCounts.entries
      .sortedByDescending { it.value }
      .take(8)
      .forEach { (id, count) ->
        chips.add(TagFilterChip(id, Formatters.topicToZh(id), count))
      }
    return chips
  }

  companion object {
    const val HOURLY_REFRESH_MS = 60L * 60L * 1000L
  }
}
