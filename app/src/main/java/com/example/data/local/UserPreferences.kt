package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "silicon_pulse_prefs")

class UserPreferences(private val context: Context) {
  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val LAST_NEWS_SYNC_MS = longPreferencesKey("last_news_sync_ms")
    val LAST_STOCKS_SYNC_MS = longPreferencesKey("last_stocks_sync_ms")
  }

  val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
    ThemeMode.fromStorage(prefs[Keys.THEME_MODE])
  }

  val lastNewsSyncMs: Flow<Long> = context.dataStore.data.map { prefs ->
    prefs[Keys.LAST_NEWS_SYNC_MS] ?: 0L
  }

  val lastStocksSyncMs: Flow<Long> = context.dataStore.data.map { prefs ->
    prefs[Keys.LAST_STOCKS_SYNC_MS] ?: 0L
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { prefs ->
      prefs[Keys.THEME_MODE] = mode.storageValue
    }
  }

  suspend fun setLastNewsSyncMs(epochMs: Long) {
    context.dataStore.edit { prefs ->
      prefs[Keys.LAST_NEWS_SYNC_MS] = epochMs
    }
  }

  suspend fun setLastStocksSyncMs(epochMs: Long) {
    context.dataStore.edit { prefs ->
      prefs[Keys.LAST_STOCKS_SYNC_MS] = epochMs
    }
  }

  suspend fun clearSyncTimestamps() {
    context.dataStore.edit { prefs ->
      prefs.remove(Keys.LAST_NEWS_SYNC_MS)
      prefs.remove(Keys.LAST_STOCKS_SYNC_MS)
    }
  }
}
