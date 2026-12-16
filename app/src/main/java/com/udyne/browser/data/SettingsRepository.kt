package com.udyne.browser.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.udyne.browser.browser.AgentChoice
import com.udyne.browser.browser.SearchEngine
import com.udyne.browser.site.SitePolicies
import com.udyne.browser.start.DefaultFavorites
import com.udyne.browser.start.Favorite
import com.udyne.browser.start.FavoritesCodec
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

/** Tab biasa yang dipulihkan saat aplikasi dibuka lagi. Tab private tidak disimpan. */
data class Session(val urls: List<String>, val active: Int, val groups: List<String> = emptyList())

class SettingsRepository(private val context: Context) {
    private val showFavorites = booleanPreferencesKey("show_favorites")
    private val showPrivacy = booleanPreferencesKey("show_privacy")
    private val blockTrackers = booleanPreferencesKey("block_trackers")
    private val blockedCount = intPreferencesKey("blocked_count")
    private val siteRules = stringSetPreferencesKey("site_policies")
    private val http = booleanPreferencesKey("allow_http")
    private val track = booleanPreferencesKey("do_not_track")
    private val webRtc = booleanPreferencesKey("block_webrtc")
    private val engine = stringPreferencesKey("search_engine")
    private val agent = stringPreferencesKey("user_agent")
    private val customAgent = stringPreferencesKey("custom_user_agent")
    private val player = stringPreferencesKey("external_player")
    private val desktop = booleanPreferencesKey("desktop_mode")
    private val favoriteList = stringPreferencesKey("favorites")
    private val dns = stringPreferencesKey("dns")
    private val sessionUrls = stringPreferencesKey("session_urls")
    private val sessionActive = intPreferencesKey("session_active")
    private val sessionGroups = stringPreferencesKey("session_groups")

    private val preferences: Flow<Preferences> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    val favoritesVisible = preferences.map { it[showFavorites] ?: true }
    val privacyVisible = preferences.map { it[showPrivacy] ?: true }
    val blockingEnabled = preferences.map { it[blockTrackers] ?: true }
    val totalBlocked = preferences.map { it[blockedCount] ?: 0 }
    val sitePolicies = preferences.map { SitePolicies.decode(it[siteRules].orEmpty()) }
    val allowHttp = preferences.map { it[http] ?: true }
    val browsing = preferences.map {
        BrowsingPrefs(
            doNotTrack = it[track] ?: false,
            blockWebRtc = it[webRtc] ?: false,
            engine = parseChoice(it[engine], SearchEngine.GOOGLE),
            agent = parseChoice(it[agent], AgentChoice.DEFAULT),
            customAgent = it[customAgent].orEmpty(),
            player = it[player].orEmpty(),
        )
    }
    val desktopMode = preferences.map { it[desktop] ?: false }
    val dnsKey = preferences.map { it[dns] }
    val favorites = preferences.map { prefs ->
        prefs[favoriteList]?.let(FavoritesCodec::decode) ?: DefaultFavorites
    }
    val session = preferences.map { prefs ->
        val urls = prefs[sessionUrls]?.split('\n').orEmpty()
        Session(urls, prefs[sessionActive] ?: 0, prefs[sessionGroups]?.split('\n').orEmpty())
    }

    suspend fun setFavoritesVisible(visible: Boolean) = put(showFavorites, visible)
    suspend fun setPrivacyVisible(visible: Boolean) = put(showPrivacy, visible)
    suspend fun setBlockingEnabled(enabled: Boolean) = put(blockTrackers, enabled)
    suspend fun setSitePolicies(policies: SitePolicies) = put(siteRules, policies.encode())
    suspend fun setAllowHttp(allowed: Boolean) = put(http, allowed)
    suspend fun setBrowsing(value: BrowsingPrefs) {
        context.dataStore.edit {
            it[track] = value.doNotTrack
            it[webRtc] = value.blockWebRtc
            it[engine] = value.engine.name
            it[agent] = value.agent.name
            it[customAgent] = value.customAgent
            it[player] = value.player
        }
    }

    suspend fun setDesktopMode(enabled: Boolean) = put(desktop, enabled)
    suspend fun setDns(key: String) = put(dns, key)

    suspend fun addBlocked(count: Int) {
        context.dataStore.edit { it[blockedCount] = (it[blockedCount] ?: 0) + count }
    }

    suspend fun editFavorites(change: (List<Favorite>) -> List<Favorite>) {
        context.dataStore.edit { prefs ->
            val current = prefs[favoriteList]?.let(FavoritesCodec::decode) ?: DefaultFavorites
            prefs[favoriteList] = FavoritesCodec.encode(change(current))
        }
    }

    suspend fun setSession(session: Session) {
        context.dataStore.edit {
            it[sessionUrls] = session.urls.joinToString("\n")
            it[sessionActive] = session.active
            it[sessionGroups] = session.groups.joinToString("\n")
        }
    }

    private suspend fun <T> put(key: Preferences.Key<T>, value: T) {
        context.dataStore.edit { it[key] = value }
    }
}
