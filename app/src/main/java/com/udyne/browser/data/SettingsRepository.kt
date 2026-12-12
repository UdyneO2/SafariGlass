package com.udyne.browser.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private val showFavorites = booleanPreferencesKey("show_favorites")

    private val showPrivacy = booleanPreferencesKey("show_privacy")
    private val blockTrackers = booleanPreferencesKey("block_trackers")
    private val blockedCount = intPreferencesKey("blocked_count")

    private val preferences: Flow<Preferences> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    val favoritesVisible = preferences.map { it[showFavorites] ?: true }
    val privacyVisible = preferences.map { it[showPrivacy] ?: true }
    val blockingEnabled = preferences.map { it[blockTrackers] ?: true }
    val totalBlocked = preferences.map { it[blockedCount] ?: 0 }

    suspend fun setFavoritesVisible(visible: Boolean) {
        context.dataStore.edit { it[showFavorites] = visible }
    }

    suspend fun setPrivacyVisible(visible: Boolean) {
        context.dataStore.edit { it[showPrivacy] = visible }
    }

    suspend fun setBlockingEnabled(enabled: Boolean) {
        context.dataStore.edit { it[blockTrackers] = enabled }
    }

    suspend fun addBlocked(count: Int) {
        context.dataStore.edit { it[blockedCount] = (it[blockedCount] ?: 0) + count }
    }
}
