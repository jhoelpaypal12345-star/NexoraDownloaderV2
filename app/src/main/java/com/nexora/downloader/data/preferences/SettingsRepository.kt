package com.nexora.downloader.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.nexoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexora_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val MAX_CONCURRENT = intPreferencesKey("max_concurrent_downloads")
        val MAX_RETRIES = intPreferencesKey("max_retries")
        val STORAGE_MODE = stringPreferencesKey("storage_mode")
        val CUSTOM_PATH = stringPreferencesKey("custom_download_path")
        val BROWSER_HOME = stringPreferencesKey("browser_home_url")
        val AUTO_OPEN_DOWNLOADS = booleanPreferencesKey("auto_open_downloads")
    }

    val preferencesFlow: Flow<UserPreferences> = context.nexoraDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            val modeName = prefs[Keys.STORAGE_MODE] ?: StorageLocationMode.APP_EXTERNAL.name
            val mode = runCatching { StorageLocationMode.valueOf(modeName) }
                .getOrDefault(StorageLocationMode.APP_EXTERNAL)
            UserPreferences(
                isDarkTheme = prefs[Keys.DARK_THEME] ?: false,
                maxConcurrentDownloads = (prefs[Keys.MAX_CONCURRENT] ?: 3).coerceIn(1, 10),
                maxRetries = (prefs[Keys.MAX_RETRIES] ?: 3).coerceIn(0, 5),
                storageMode = mode,
                customDownloadPath = prefs[Keys.CUSTOM_PATH] ?: "",
                browserHomeUrl = prefs[Keys.BROWSER_HOME] ?: "https://www.google.com",
                autoOpenDownloadsOnStart = prefs[Keys.AUTO_OPEN_DOWNLOADS] ?: true
            )
        }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setMaxConcurrentDownloads(count: Int) {
        context.nexoraDataStore.edit { it[Keys.MAX_CONCURRENT] = count.coerceIn(1, 10) }
    }

    suspend fun setMaxRetries(retries: Int) {
        context.nexoraDataStore.edit { it[Keys.MAX_RETRIES] = retries.coerceIn(0, 5) }
    }

    suspend fun setStorageMode(mode: StorageLocationMode) {
        context.nexoraDataStore.edit { it[Keys.STORAGE_MODE] = mode.name }
    }

    suspend fun setCustomDownloadPath(path: String) {
        context.nexoraDataStore.edit { it[Keys.CUSTOM_PATH] = path.trim() }
    }

    suspend fun setBrowserHomeUrl(url: String) {
        context.nexoraDataStore.edit { it[Keys.BROWSER_HOME] = url.trim() }
    }

    suspend fun setAutoOpenDownloads(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.AUTO_OPEN_DOWNLOADS] = enabled }
    }
}
