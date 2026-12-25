package com.example.data.repository

import android.util.Log
import com.example.data.ai.GeminiTranslationRepository
import com.example.data.ai.TranslationInput
import com.example.data.ai.TranslationRepository
import com.example.data.local.AppDatabase
import com.example.data.local.MarketMetaEntity
import com.example.data.local.NewsArticleEntity
import com.example.data.local.StockEntity
import com.example.data.local.UserPreferences
import com.example.data.remote.SiliconFloorApi
import com.example.data.remote.SiliconFloorNetwork
import com.example.data.remote.StockItemDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private const val TAG = "SiliconRepository"

object ThemeLabelMapper {
  private val zhLabels = mapOf(
    "compute" to "芯片算力",
    "interconnect" to "高速互联",
    "optics" to "光模块",
    "memory" to "存储芯片",
    "systems" to "服务器系统",
    "power" to "电力与散热",
    "neocloud" to "智算中心",
    "equipment" to "设备与测试",
    "software" to "AI 软件",
    "platform" to "云与巨头",
    "other" to "其他",
    "benchmark" to "行业基准",
  )

  fun toZh(id: String?, fallback: String? = null): String =
    zhLabels[id] ?: fallback?.takeIf { it.isNotBlank() } ?: "其他"
}

class SiliconRepository(
  private val database: AppDatabase,
  val preferences: UserPreferences,
  private val api: SiliconFloorApi = SiliconFloorNetwork.api,
  val translationRepository: TranslationRepository = GeminiTranslationRepository(),
) {
  private val newsDao = database.newsDao()
  private val stockDao = database.stockDao()
  private val metaDao = database.marketMetaDao()

  val stocksFlow: Flow<List<StockEntity>> = stockDao.observeAll()
  val marketMetaFlow: Flow<MarketMetaEntity?> = metaDao.observeMeta()
  val newsFlow: Flow<List<NewsArticleEntity>> = newsDao.observeAll()
  val unreadCountFlow: Flow<Int> = newsDao.observeUnreadCount()

  suspend fun refreshStocks(): Result<Int> = withContext(Dispatchers.IO) {
    runCatching {
      val response = retryOnce { api.getDesk(lang = "en") }
      val watchlisted = stockDao.getWatchlistedSymbols().toSet()
      val catalogMap = response.themeCatalog.orEmpty().associateBy({ it.id }, { it.label })

      val allDtos = buildList {
        response.benchmarks.orEmpty().forEach { add(it) }
        response.items.orEmpty().forEach { add(it) }
      }

      val entities = allDtos.map { dto -> dto.toEntity(catalogMap, dto.symbol in watchlisted) }
      if (entities.isNotEmpty()) {
        stockDao.upsertAll(entities)
      }

      val usOpen = response.markets?.firstOrNull { it.id.equals("US", ignoreCase = true) }?.open ?: false
      val euOpen = response.markets?.firstOrNull { it.id.equals("EURONEXT", ignoreCase = true) }?.open ?: false
      val breadth = response.breadth
      val now = System.currentTimeMillis()
      metaDao.upsert(
        MarketMetaEntity(
          id = 1,
          regimeState = response.regime?.state ?: "neutral",
          benchTrend = response.regime?.benchTrend ?: "flat",
          totalCount = breadth?.count ?: response.items.orEmpty().size,
          upCount = breadth?.up ?: 0,
          downCount = breadth?.down ?: 0,
          above50 = breadth?.above50,
          above200 = breadth?.above200,
          avgD1 = breadth?.avgD1,
          usMarketOpen = usOpen,
          euMarketOpen = euOpen,
          updatedAtMs = now,
        ),
      )
      preferences.setLastStocksSyncMs(now)
      entities.size
    }
  }

  /**
   * Immediately persists fresh news items so the list renders without blocking on Gemini.
   * Existing real translations and read/saved flags are preserved.
   */
  suspend fun refreshNews(limit: Int = 60): Result<Int> = withContext(Dispatchers.IO) {
    runCatching {
      val response = retryOnce { api.getNews(limit = limit) }
      val existingById = newsDao.getAllSnapshot().associateBy { it.id }

      val entities = response.articles.orEmpty().map { dto ->
        val existing = existingById[dto.id]
        val titleEn = dto.title.orEmpty().trim()
        val summaryEn = dto.summary.orEmpty().trim()
        val symbols = dto.symbols.orEmpty().filter { it.isNotBlank() }

        val hasRealTranslation = existing != null &&
          !existing.isPlaceholderTranslation &&
          existing.titleZh.isNotBlank()

        NewsArticleEntity(
          id = dto.id,
          titleEn = titleEn,
          summaryEn = summaryEn,
          titleZh = if (hasRealTranslation) existing!!.titleZh else "",
          summaryZh = if (hasRealTranslation) existing!!.summaryZh else "",
          isPlaceholderTranslation = !hasRealTranslation,
          link = dto.link.orEmpty(),
          publishedIso = dto.published.orEmpty(),
          collectedIso = dto.collected.orEmpty(),
          collectedEpochMs = parseIsoMillis(dto.collected ?: dto.published),
          source = dto.source?.ifBlank { "Silicon Floor" } ?: "Silicon Floor",
          family = dto.family.orEmpty(),
          symbolsCsv = symbols.joinToString(","),
          entitiesCsv = dto.entities.orEmpty().filter { it.isNotBlank() }.joinToString(","),
          topicsCsv = dto.topics.orEmpty().filter { it.isNotBlank() }.joinToString(","),
          relevance = dto.relevance ?: 0.0,
          isRead = existing?.isRead ?: false,
          isSaved = existing?.isSaved ?: false,
        )
      }

      newsDao.mergeFresh(entities)
      preferences.setLastNewsSyncMs(System.currentTimeMillis())
      entities.count { !it.isRead }
    }
  }

  /**
   * Translates pending (untranslated or previously placeholder) articles via Gemini in small batches.
   * Propagates real errors directly so the UI can surface authentic status messages.
   */
  suspend fun translatePendingNews(
    batchSize: Int = 8,
    maxArticlesPerPass: Int = 24,
  ): Result<Int> = withContext(Dispatchers.IO) {
    try {
      val pending = newsDao.getPendingTranslationSnapshot().take(maxArticlesPerPass)
      if (pending.isEmpty()) return@withContext Result.success(0)

      var translatedTotal = 0
      pending.chunked(batchSize).forEach { chunk ->
        val inputs = chunk.map { article ->
          TranslationInput(
            id = article.id,
            title = article.titleEn,
            summary = article.summaryEn,
            symbols = article.symbolsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
          )
        }
        val translated = translationRepository.translateBatch(inputs)
        translated.forEach { result ->
          newsDao.updateTranslation(
            id = result.id,
            titleZh = result.titleZh,
            summaryZh = result.summaryZh,
          )
        }
        translatedTotal += translated.size
      }
      Result.success(translatedTotal)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Gemini batch translation failed", e)
      Result.failure(e)
    }
  }

  suspend fun markNewsRead(id: String) = withContext(Dispatchers.IO) {
    newsDao.markRead(id)
  }

  suspend fun toggleNewsRead(id: String, currentlyRead: Boolean) = withContext(Dispatchers.IO) {
    if (currentlyRead) newsDao.markUnread(id) else newsDao.markRead(id)
  }

  suspend fun markAllNewsRead() = withContext(Dispatchers.IO) {
    newsDao.markAllRead()
  }

  suspend fun toggleNewsSaved(id: String, currentlySaved: Boolean) = withContext(Dispatchers.IO) {
    newsDao.setSaved(id, !currentlySaved)
  }

  suspend fun toggleWatchlist(symbol: String, currentlyWatchlisted: Boolean) = withContext(Dispatchers.IO) {
    stockDao.setWatchlisted(symbol, !currentlyWatchlisted)
  }

  suspend fun clearCache() = withContext(Dispatchers.IO) {
    newsDao.clearAll()
    stockDao.clearAll()
    metaDao.clearAll()
    preferences.clearSyncTimestamps()
  }

  private fun StockItemDto.toEntity(
    catalogMap: Map<String, String>,
    isWatchlisted: Boolean,
  ): StockEntity {
    val resolvedRole = role ?: "stock"
    val resolvedThemeId = if (resolvedRole == "benchmark") "benchmark" else (theme ?: "other")
    val resolvedThemeLabel = ThemeLabelMapper.toZh(resolvedThemeId, catalogMap[resolvedThemeId])
    return StockEntity(
      symbol = symbol,
      name = name?.ifBlank { symbol } ?: symbol,
      themeId = resolvedThemeId,
      themeLabel = resolvedThemeLabel,
      role = resolvedRole,
      currency = currency ?: "USD",
      market = market ?: "US",
      lastPrice = metrics?.last,
      asOf = metrics?.asOf.orEmpty(),
      d1 = metrics?.d1,
      w1 = metrics?.w1,
      m1 = metrics?.m1,
      m3 = metrics?.m3,
      ytd = metrics?.ytd,
      rsi14 = metrics?.rsi14,
      ma50 = metrics?.ma50,
      ma200 = metrics?.ma200,
      high52w = metrics?.high52w,
      low52w = metrics?.low52w,
      fromHigh52w = metrics?.fromHigh52w,
      volume = metrics?.volume,
      trend = metrics?.trend.orEmpty(),
      squeeze = metrics?.squeeze == true,
      breakout = metrics?.breakout == true,
      minervini = metrics?.minervini,
      marketCap = fundamentals?.marketCap,
      priceToSales = fundamentals?.priceToSales,
      revenueGrowthYoy = fundamentals?.revenueGrowthYoy,
      grossMargin = fundamentals?.grossMargin,
      operatingMargin = fundamentals?.operatingMargin,
      rsRating = rsRating,
      newsCount48h = news?.count48h ?: 0,
      latestNewsTitle = news?.latest?.title.orEmpty(),
      logoVersion = logo,
      sparkCsv = spark.orEmpty().joinToString(","),
      isWatchlisted = isWatchlisted,
    )
  }

  private suspend fun <T> retryOnce(block: suspend () -> T): T {
    return try {
      block()
    } catch (e: IOException) {
      delay(600L)
      block()
    }
  }

  private fun parseIsoMillis(iso: String?): Long {
    if (iso.isNullOrBlank()) return System.currentTimeMillis()
    val patterns = listOf(
      "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
      "yyyy-MM-dd'T'HH:mm:ss'Z'",
    )
    for (pattern in patterns) {
      val parsed = runCatching {
        val sdf = SimpleDateFormat(pattern, Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        sdf.parse(iso)?.time
      }.getOrNull()
      if (parsed != null) return parsed
    }
    return System.currentTimeMillis()
  }
}
