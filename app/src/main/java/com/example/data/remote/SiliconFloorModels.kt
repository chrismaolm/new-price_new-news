package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class DeskResponseDto(
  val generatedAt: Long? = null,
  val markets: List<MarketStatusDto>? = null,
  val themeCatalog: List<ThemeCatalogDto>? = null,
  val regime: RegimeDto? = null,
  val breadth: BreadthDto? = null,
  val themes: List<ThemeStatDto>? = null,
  val benchmarks: List<StockItemDto>? = null,
  val items: List<StockItemDto>? = null,
  val newsAt: Long? = null,
)

@JsonClass(generateAdapter = true)
data class MarketStatusDto(
  val id: String? = null,
  val label: String? = null,
  val open: Boolean? = null,
  val lastClose: String? = null,
  val nextOpen: String? = null,
)

@JsonClass(generateAdapter = true)
data class ThemeCatalogDto(
  val id: String,
  val label: String,
)

@JsonClass(generateAdapter = true)
data class RegimeDto(
  val state: String? = null,
  val benchTrend: String? = null,
  val above50: Double? = null,
)

@JsonClass(generateAdapter = true)
data class BreadthDto(
  val count: Int? = null,
  val up: Int? = null,
  val down: Int? = null,
  val above50: Double? = null,
  val above200: Double? = null,
  val nearHigh: Int? = null,
  val nearLow: Int? = null,
  val avgD1: Double? = null,
)

@JsonClass(generateAdapter = true)
data class ThemeStatDto(
  val id: String,
  val label: String,
  val count: Int? = null,
  val up: Int? = null,
  val down: Int? = null,
  val avgD1: Double? = null,
)

@JsonClass(generateAdapter = true)
data class StockItemDto(
  val symbol: String,
  val name: String? = null,
  val theme: String? = null,
  val role: String? = null,
  val currency: String? = null,
  val market: String? = null,
  val metrics: StockMetricsDto? = null,
  val spark: List<Double>? = null,
  val fundamentals: StockFundamentalsDto? = null,
  val news: StockNewsMetaDto? = null,
  val logo: Long? = null,
  val rsRating: Double? = null,
)

@JsonClass(generateAdapter = true)
data class StockMetricsDto(
  val last: Double? = null,
  val asOf: String? = null,
  val d1: Double? = null,
  val w1: Double? = null,
  val m1: Double? = null,
  val m3: Double? = null,
  val ytd: Double? = null,
  val rsi14: Double? = null,
  val ma20: Double? = null,
  val ma50: Double? = null,
  val ma200: Double? = null,
  val high52w: Double? = null,
  val low52w: Double? = null,
  val fromHigh52w: Double? = null,
  val volume: Double? = null,
  val squeeze: Boolean? = null,
  val breakout: Boolean? = null,
  val minervini: Int? = null,
  val trend: String? = null,
)

@JsonClass(generateAdapter = true)
data class StockFundamentalsDto(
  val marketCap: Double? = null,
  val priceToSales: Double? = null,
  val revenueGrowthYoy: Double? = null,
  val revenueGrowthTtm: Double? = null,
  val grossMargin: Double? = null,
  val operatingMargin: Double? = null,
)

@JsonClass(generateAdapter = true)
data class StockNewsMetaDto(
  val count48h: Int? = null,
  val latest: StockNewsLatestDto? = null,
)

@JsonClass(generateAdapter = true)
data class StockNewsLatestDto(
  val title: String? = null,
)

@JsonClass(generateAdapter = true)
data class NewsResponseDto(
  val articles: List<NewsArticleDto>? = null,
  val sync: NewsSyncDto? = null,
)

@JsonClass(generateAdapter = true)
data class NewsArticleDto(
  val id: String,
  val title: String? = null,
  val summary: String? = null,
  val link: String? = null,
  val published: String? = null,
  val collected: String? = null,
  val source: String? = null,
  @Json(name = "source_id") val sourceId: String? = null,
  val family: String? = null,
  val lang: String? = null,
  val categories: List<String>? = null,
  val symbols: List<String>? = null,
  val entities: List<String>? = null,
  val topics: List<String>? = null,
  val relevance: Double? = null,
)

@JsonClass(generateAdapter = true)
data class NewsSyncDto(
  val at: Long? = null,
  val hasMore: Boolean? = null,
  val error: String? = null,
)
