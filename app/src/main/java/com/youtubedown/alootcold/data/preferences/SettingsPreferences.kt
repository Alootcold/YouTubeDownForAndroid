package com.youtubedown.alootcold.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsPreferences(private val context: Context) {

    companion object {
        private val LANGUAGE = stringPreferencesKey("language")
        private val PREDICTIVE_BACK_ENABLED = booleanPreferencesKey("predictive_back_enabled")
        private val DOWNLOAD_PATH = stringPreferencesKey("download_path")
        private val MAX_CONCURRENT_DOWNLOADS = intPreferencesKey("max_concurrent_downloads")
        private val AUTO_UPDATE_ENGINE = booleanPreferencesKey("auto_update_engine")
    }

    fun getLanguage(): Flow<String> {
        return context.dataStore.data.map { preferences ->
            preferences[LANGUAGE] ?: "zh-CN"
        }
    }

    suspend fun setLanguage(language: String) {
        context.dataStore.edit { preferences ->
            preferences[LANGUAGE] = language
        }
    }

    fun isPredictiveBackEnabled(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[PREDICTIVE_BACK_ENABLED] ?: true
        }
    }

    suspend fun setPredictiveBackEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PREDICTIVE_BACK_ENABLED] = enabled
        }
    }

    fun getDownloadPath(): Flow<String> {
        return context.dataStore.data.map { preferences ->
            preferences[DOWNLOAD_PATH] ?: ""
        }
    }

    suspend fun setDownloadPath(path: String) {
        context.dataStore.edit { preferences ->
            preferences[DOWNLOAD_PATH] = path
        }
    }

    fun getMaxConcurrentDownloads(): Flow<Int> {
        return context.dataStore.data.map { preferences ->
            preferences[MAX_CONCURRENT_DOWNLOADS] ?: 3
        }
    }

    suspend fun setMaxConcurrentDownloads(count: Int) {
        context.dataStore.edit { preferences ->
            preferences[MAX_CONCURRENT_DOWNLOADS] = count
        }
    }

    fun isAutoUpdateEngine(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[AUTO_UPDATE_ENGINE] ?: true
        }
    }

    suspend fun setAutoUpdateEngine(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[AUTO_UPDATE_ENGINE] = enabled
        }
    }
}
