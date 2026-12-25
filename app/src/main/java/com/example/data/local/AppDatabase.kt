package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    NewsArticleEntity::class,
    StockEntity::class,
    MarketMetaEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun newsDao(): NewsDao
  abstract fun stockDao(): StockDao
  abstract fun marketMetaDao(): MarketMetaDao

  companion object {
    @Volatile
    private var instance: AppDatabase? = null

    fun get(context: Context): AppDatabase =
      instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          "silicon_pulse.db",
        )
          .fallbackToDestructiveMigration(dropAllTables = true)
          .build()
          .also { instance = it }
      }
  }
}
