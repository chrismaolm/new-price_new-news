package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsDao {
  @Query("SELECT * FROM news_articles ORDER BY collectedEpochMs DESC")
  fun observeAll(): Flow<List<NewsArticleEntity>>

  @Query("SELECT COUNT(*) FROM news_articles WHERE isRead = 0")
  fun observeUnreadCount(): Flow<Int>

  @Query("SELECT * FROM news_articles")
  suspend fun getAllSnapshot(): List<NewsArticleEntity>

  @Query("SELECT * FROM news_articles WHERE isPlaceholderTranslation = 1 OR titleZh = '' ORDER BY collectedEpochMs DESC")
  suspend fun getPendingTranslationSnapshot(): List<NewsArticleEntity>

  @Query("UPDATE news_articles SET titleZh = :titleZh, summaryZh = :summaryZh, isPlaceholderTranslation = 0 WHERE id = :id")
  suspend fun updateTranslation(id: String, titleZh: String, summaryZh: String)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(items: List<NewsArticleEntity>)

  @Query("UPDATE news_articles SET isRead = 1 WHERE id = :id")
  suspend fun markRead(id: String)

  @Query("UPDATE news_articles SET isRead = 0 WHERE id = :id")
  suspend fun markUnread(id: String)

  @Query("UPDATE news_articles SET isRead = 1 WHERE isRead = 0")
  suspend fun markAllRead()

  @Query("UPDATE news_articles SET isSaved = :saved WHERE id = :id")
  suspend fun setSaved(id: String, saved: Boolean)

  @Query("DELETE FROM news_articles")
  suspend fun clearAll()

  @Transaction
  suspend fun mergeFresh(fresh: List<NewsArticleEntity>) {
    if (fresh.isEmpty()) return
    upsertAll(fresh)
  }
}

@Dao
interface StockDao {
  @Query("SELECT * FROM stocks ORDER BY CASE WHEN role = 'benchmark' THEN 0 ELSE 1 END, COALESCE(marketCap, 0) DESC")
  fun observeAll(): Flow<List<StockEntity>>

  @Query("SELECT symbol FROM stocks WHERE isWatchlisted = 1")
  suspend fun getWatchlistedSymbols(): List<String>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(items: List<StockEntity>)

  @Query("UPDATE stocks SET isWatchlisted = :watchlisted WHERE symbol = :symbol")
  suspend fun setWatchlisted(symbol: String, watchlisted: Boolean)

  @Query("DELETE FROM stocks")
  suspend fun clearAll()
}

@Dao
interface MarketMetaDao {
  @Query("SELECT * FROM market_meta WHERE id = 1")
  fun observeMeta(): Flow<MarketMetaEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(meta: MarketMetaEntity)

  @Query("DELETE FROM market_meta")
  suspend fun clearAll()
}
