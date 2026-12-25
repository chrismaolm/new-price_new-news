package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "news_articles")
data class NewsArticleEntity(
  @PrimaryKey val id: String,
  val titleEn: String,
  val summaryEn: String,
  val titleZh: String,
  val summaryZh: String,
  val isPlaceholderTranslation: Boolean,
  val link: String,
  val publishedIso: String,
  val collectedIso: String,
  val collectedEpochMs: Long,
  val source: String,
  val family: String,
  val symbolsCsv: String,
  val entitiesCsv: String,
  val topicsCsv: String,
  val relevance: Double,
  val isRead: Boolean,
  val isSaved: Boolean,
)

@Entity(tableName = "stocks")
data class StockEntity(
  @PrimaryKey val symbol: String,
  val name: String,
  val themeId: String,
  val themeLabel: String,
  val role: String,
  val currency: String,
  val market: String,
  val lastPrice: Double?,
  val asOf: String,
  val d1: Double?,
  val w1: Double?,
  val m1: Double?,
  val m3: Double?,
  val ytd: Double?,
  val rsi14: Double?,
  val ma50: Double?,
  val ma200: Double?,
  val high52w: Double?,
  val low52w: Double?,
  val fromHigh52w: Double?,
  val volume: Double?,
  val trend: String,
  val squeeze: Boolean,
  val breakout: Boolean,
  val minervini: Int?,
  val marketCap: Double?,
  val priceToSales: Double?,
  val revenueGrowthYoy: Double?,
  val grossMargin: Double?,
  val operatingMargin: Double?,
  val rsRating: Double?,
  val newsCount48h: Int,
  val latestNewsTitle: String,
  val logoVersion: Long?,
  val sparkCsv: String,
  val isWatchlisted: Boolean,
)

@Entity(tableName = "market_meta")
data class MarketMetaEntity(
  @PrimaryKey val id: Int = 1,
  val regimeState: String,
  val benchTrend: String,
  val totalCount: Int,
  val upCount: Int,
  val downCount: Int,
  val above50: Double?,
  val above200: Double?,
  val avgD1: Double?,
  val usMarketOpen: Boolean,
  val euMarketOpen: Boolean,
  val updatedAtMs: Long,
)
