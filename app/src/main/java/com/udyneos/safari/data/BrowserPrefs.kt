package com.udyneos.safari.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "safari_glass_prefs")

enum class ThemeMode { LIGHT, DARK, SYSTEM }

enum class ReaderPaper(val label: String) {
    WHITE("Light"),
    SEPIA("Sepia"),
    DARK("Dark")
}

enum class SearchEngine(val label: String, val queryUrl: String) {
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
    GOOGLE("Google", "https://www.google.com/search?q="),
    BRAVE("Brave Search", "https://search.brave.com/search?q="),
    STARTPAGE("Startpage", "https://www.startpage.com/sp/search?query=")
}

enum class DohProvider(val label: String, val url: String, val bootstrapIps: List<String>) {
    CLOUDFLARE("Cloudflare 1.1.1.1", "https://cloudflare-dns.com/dns-query", listOf("1.1.1.1", "1.0.0.1")),
    GOOGLE("Google Public DNS", "https://dns.google/dns-query", listOf("8.8.8.8", "8.8.4.4")),
    NEXTDNS("NextDNS", "https://dns.nextdns.io", listOf("45.90.28.0", "45.90.30.0")),
    CUSTOM("Custom DoH", "", listOf("1.1.1.1", "8.8.8.8"))
}

data class FavoriteItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String
)

data class HistoryEntry(
    val title: String,
    val url: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class CustomUserScript(
    val id: String,
    val name: String,
    val matchPattern: String,
    val code: String,
    val enabled: Boolean = true
)

data class ChromeExtensionItem(
    val id: String,
    val name: String,
    val version: String,
    val manifestVersion: Int = 3,
    val permissionsSummary: String = "activeTab, scripting",
    val matchPattern: String = "*",
    val contentScriptJs: String = "",
    val enabled: Boolean = true
)

data class BrowserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val dohProvider: DohProvider = DohProvider.CLOUDFLARE,
    val customDohUrl: String = "",
    val adblockEnabled: Boolean = true,
    val blockPopups: Boolean = true,
    val blockTrackers: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val whitelistCsv: String = "github.com,developer.android.com",
    val downloadSegments: Int = 8,
    val maxConcurrentDownloads: Int = 3,
    val downloadTreeUri: String = "",
    val autoCaptureMedia: Boolean = true,
    val forceDarkWeb: Boolean = false,
    val antiAdblockBypass: Boolean = true,
    val clearHistoryOnExit: Boolean = false,
    val readerFontSize: Int = 18,
    val readerPaper: ReaderPaper = ReaderPaper.SEPIA,
    val devModeUnlocked: Boolean = false,
    val favorites: List<FavoriteItem> = defaultFavorites(),
    val userScripts: List<CustomUserScript> = emptyList(),
    val chromeExtensionsEnabled: Boolean = true,
    val chromeExtensions: List<ChromeExtensionItem> = defaultChromeExtensions()
)

fun defaultFavorites(): List<FavoriteItem> = listOf(
    FavoriteItem(id = "fav_github", title = "GitHub", url = "https://github.com"),
    FavoriteItem(id = "fav_android", title = "Android Dev", url = "https://developer.android.com"),
    FavoriteItem(id = "fav_ddg", title = "DuckDuckGo", url = "https://duckduckgo.com"),
    FavoriteItem(id = "fav_wiki", title = "Wikipedia", url = "https://www.wikipedia.org")
)

fun defaultChromeExtensions(): List<ChromeExtensionItem> = listOf(
    ChromeExtensionItem(
        id = "ext_ublock_lite",
        name = "uBlock Origin Lite",
        version = "2026.11.2",
        manifestVersion = 3,
        permissionsSummary = "declarativeNetRequest, scripting",
        matchPattern = "*",
        contentScriptJs = "window.__ubol_mv3_active = true;",
        enabled = true
    ),
    ChromeExtensionItem(
        id = "ext_dark_reader",
        name = "Dark Reader MV3",
        version = "4.9.92",
        manifestVersion = 3,
        permissionsSummary = "scripting, storage",
        matchPattern = "*",
        contentScriptJs = "",
        enabled = false
    )
)

class BrowserPrefsRepository(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val DOH_PROVIDER = stringPreferencesKey("doh_provider")
        val CUSTOM_DOH = stringPreferencesKey("custom_doh")
        val ADBLOCK = booleanPreferencesKey("adblock_enabled")
        val BLOCK_POPUPS = booleanPreferencesKey("block_popups")
        val BLOCK_TRACKERS = booleanPreferencesKey("block_trackers")
        val BLOCK_3P_COOKIES = booleanPreferencesKey("block_3p_cookies")
        val WHITELIST = stringPreferencesKey("whitelist_csv")
        val SEGMENTS = intPreferencesKey("download_segments")
        val MAX_CONCURRENT = intPreferencesKey("max_concurrent")
        val DOWNLOAD_TREE_URI = stringPreferencesKey("download_tree_uri")
        val AUTO_MEDIA = booleanPreferencesKey("auto_media")
        val FORCE_DARK_WEB = booleanPreferencesKey("force_dark_web")
        val ANTI_ADBLOCK = booleanPreferencesKey("anti_adblock")
        val CLEAR_HISTORY_EXIT = booleanPreferencesKey("clear_history_exit")
        val READER_SIZE = intPreferencesKey("reader_size")
        val READER_PAPER = stringPreferencesKey("reader_paper")
        val DEV_MODE_UNLOCKED = booleanPreferencesKey("dev_mode_unlocked")
        val FAVORITES_JSON = stringPreferencesKey("favorites_json")
        val HISTORY_JSON = stringPreferencesKey("history_json")
        val TABS_JSON = stringPreferencesKey("tabs_json")
        val USERSCRIPTS_JSON = stringPreferencesKey("userscripts_json")
        val CHROME_EXT_ENABLED = booleanPreferencesKey("chrome_ext_enabled")
        val CHROME_EXTENSIONS_JSON = stringPreferencesKey("chrome_extensions_json")
        val DOWNLOADS_JSON = stringPreferencesKey("downloads_json")
    }

    val settingsFlow: Flow<BrowserSettings> = context.dataStore.data.map { p ->
        BrowserSettings(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
            searchEngine = runCatching { SearchEngine.valueOf(p[Keys.SEARCH_ENGINE] ?: "DUCKDUCKGO") }.getOrDefault(SearchEngine.DUCKDUCKGO),
            dohProvider = runCatching { DohProvider.valueOf(p[Keys.DOH_PROVIDER] ?: "CLOUDFLARE") }.getOrDefault(DohProvider.CLOUDFLARE),
            customDohUrl = p[Keys.CUSTOM_DOH] ?: "",
            adblockEnabled = p[Keys.ADBLOCK] ?: true,
            blockPopups = p[Keys.BLOCK_POPUPS] ?: true,
            blockTrackers = p[Keys.BLOCK_TRACKERS] ?: true,
            blockThirdPartyCookies = p[Keys.BLOCK_3P_COOKIES] ?: true,
            whitelistCsv = p[Keys.WHITELIST] ?: "github.com,developer.android.com",
            downloadSegments = (p[Keys.SEGMENTS] ?: 8).coerceIn(1, 32),
            maxConcurrentDownloads = (p[Keys.MAX_CONCURRENT] ?: 3).coerceIn(1, 10),
            downloadTreeUri = p[Keys.DOWNLOAD_TREE_URI] ?: "",
            autoCaptureMedia = p[Keys.AUTO_MEDIA] ?: true,
            forceDarkWeb = p[Keys.FORCE_DARK_WEB] ?: false,
            antiAdblockBypass = p[Keys.ANTI_ADBLOCK] ?: true,
            clearHistoryOnExit = p[Keys.CLEAR_HISTORY_EXIT] ?: false,
            readerFontSize = (p[Keys.READER_SIZE] ?: 18).coerceIn(14, 28),
            readerPaper = runCatching { ReaderPaper.valueOf(p[Keys.READER_PAPER] ?: "SEPIA") }.getOrDefault(ReaderPaper.SEPIA),
            devModeUnlocked = p[Keys.DEV_MODE_UNLOCKED] ?: false,
            favorites = p[Keys.FAVORITES_JSON]?.let { parseFavorites(it) } ?: defaultFavorites(),
            userScripts = parseScripts(p[Keys.USERSCRIPTS_JSON] ?: "[]"),
            chromeExtensionsEnabled = p[Keys.CHROME_EXT_ENABLED] ?: true,
            chromeExtensions = p[Keys.CHROME_EXTENSIONS_JSON]?.let { parseExtensions(it) } ?: defaultChromeExtensions()
        )
    }

    val historyFlow: Flow<List<HistoryEntry>> = context.dataStore.data.map { p ->
        parseHistory(p[Keys.HISTORY_JSON] ?: "[]")
    }

    val savedTabsFlow: Flow<List<Triple<String, String, String>>> = context.dataStore.data.map { p ->
        val arr = runCatching { JSONArray(p[Keys.TABS_JSON] ?: "[]") }.getOrDefault(JSONArray())
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    Triple(
                        obj.optString("title", "Start Page"),
                        obj.optString("url", ""),
                        obj.optString("group", "Personal")
                    )
                )
            }
        }
    }

    val savedDownloadsJsonFlow: Flow<String> = context.dataStore.data.map { p ->
        p[Keys.DOWNLOADS_JSON] ?: "[]"
    }

    suspend fun saveDownloadsJson(raw: String) {
        context.dataStore.edit { it[Keys.DOWNLOADS_JSON] = raw }
    }

    suspend fun saveTabs(tabs: List<Triple<String, String, String>>) {
        val arr = JSONArray()
        tabs.forEach { (title, url, group) ->
            arr.put(JSONObject().apply {
                put("title", title)
                put("url", url)
                put("group", group)
            })
        }
        context.dataStore.edit { it[Keys.TABS_JSON] = arr.toString() }
    }

    suspend fun recordHistory(title: String, url: String) {
        if (url.isBlank()) return
        context.dataStore.edit { p ->
            val existing = parseHistory(p[Keys.HISTORY_JSON] ?: "[]").filterNot { it.url == url }
            val updated = (listOf(HistoryEntry(title.ifBlank { url }, url)) + existing).take(60)
            val arr = JSONArray()
            updated.forEach { h ->
                arr.put(JSONObject().apply {
                    put("title", h.title)
                    put("url", h.url)
                    put("timestamp", h.timestamp)
                })
            }
            p[Keys.HISTORY_JSON] = arr.toString()
        }
    }

    suspend fun clearHistory() {
        context.dataStore.edit { it[Keys.HISTORY_JSON] = "[]" }
    }

    suspend fun update(transform: (BrowserSettings) -> BrowserSettings) {
        context.dataStore.edit { p ->
            val current = BrowserSettings(
                themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
                searchEngine = runCatching { SearchEngine.valueOf(p[Keys.SEARCH_ENGINE] ?: "DUCKDUCKGO") }.getOrDefault(SearchEngine.DUCKDUCKGO),
                dohProvider = runCatching { DohProvider.valueOf(p[Keys.DOH_PROVIDER] ?: "CLOUDFLARE") }.getOrDefault(DohProvider.CLOUDFLARE),
                customDohUrl = p[Keys.CUSTOM_DOH] ?: "",
                adblockEnabled = p[Keys.ADBLOCK] ?: true,
                blockPopups = p[Keys.BLOCK_POPUPS] ?: true,
                blockTrackers = p[Keys.BLOCK_TRACKERS] ?: true,
                blockThirdPartyCookies = p[Keys.BLOCK_3P_COOKIES] ?: true,
                whitelistCsv = p[Keys.WHITELIST] ?: "github.com,developer.android.com",
                downloadSegments = p[Keys.SEGMENTS] ?: 8,
                maxConcurrentDownloads = p[Keys.MAX_CONCURRENT] ?: 3,
                downloadTreeUri = p[Keys.DOWNLOAD_TREE_URI] ?: "",
                autoCaptureMedia = p[Keys.AUTO_MEDIA] ?: true,
                forceDarkWeb = p[Keys.FORCE_DARK_WEB] ?: false,
                antiAdblockBypass = p[Keys.ANTI_ADBLOCK] ?: true,
                clearHistoryOnExit = p[Keys.CLEAR_HISTORY_EXIT] ?: false,
                readerFontSize = p[Keys.READER_SIZE] ?: 18,
                readerPaper = runCatching { ReaderPaper.valueOf(p[Keys.READER_PAPER] ?: "SEPIA") }.getOrDefault(ReaderPaper.SEPIA),
                devModeUnlocked = p[Keys.DEV_MODE_UNLOCKED] ?: false,
                favorites = p[Keys.FAVORITES_JSON]?.let { parseFavorites(it) } ?: defaultFavorites(),
                userScripts = parseScripts(p[Keys.USERSCRIPTS_JSON] ?: "[]"),
                chromeExtensionsEnabled = p[Keys.CHROME_EXT_ENABLED] ?: true,
                chromeExtensions = p[Keys.CHROME_EXTENSIONS_JSON]?.let { parseExtensions(it) } ?: defaultChromeExtensions()
            )
            val next = transform(current)
            p[Keys.THEME] = next.themeMode.name
            p[Keys.SEARCH_ENGINE] = next.searchEngine.name
            p[Keys.DOH_PROVIDER] = next.dohProvider.name
            p[Keys.CUSTOM_DOH] = next.customDohUrl
            p[Keys.ADBLOCK] = next.adblockEnabled
            p[Keys.BLOCK_POPUPS] = next.blockPopups
            p[Keys.BLOCK_TRACKERS] = next.blockTrackers
            p[Keys.BLOCK_3P_COOKIES] = next.blockThirdPartyCookies
            p[Keys.WHITELIST] = next.whitelistCsv
            p[Keys.SEGMENTS] = next.downloadSegments.coerceIn(1, 32)
            p[Keys.MAX_CONCURRENT] = next.maxConcurrentDownloads.coerceIn(1, 10)
            p[Keys.DOWNLOAD_TREE_URI] = next.downloadTreeUri
            p[Keys.AUTO_MEDIA] = next.autoCaptureMedia
            p[Keys.FORCE_DARK_WEB] = next.forceDarkWeb
            p[Keys.ANTI_ADBLOCK] = next.antiAdblockBypass
            p[Keys.CLEAR_HISTORY_EXIT] = next.clearHistoryOnExit
            p[Keys.READER_SIZE] = next.readerFontSize.coerceIn(14, 28)
            p[Keys.READER_PAPER] = next.readerPaper.name
            p[Keys.DEV_MODE_UNLOCKED] = next.devModeUnlocked
            p[Keys.FAVORITES_JSON] = serializeFavorites(next.favorites)
            p[Keys.USERSCRIPTS_JSON] = serializeScripts(next.userScripts)
            p[Keys.CHROME_EXT_ENABLED] = next.chromeExtensionsEnabled
            p[Keys.CHROME_EXTENSIONS_JSON] = serializeExtensions(next.chromeExtensions)
        }
    }

    fun exportProfileJson(s: BrowserSettings): String {
        return JSONObject().apply {
            put("themeMode", s.themeMode.name)
            put("searchEngine", s.searchEngine.name)
            put("dohProvider", s.dohProvider.name)
            put("customDohUrl", s.customDohUrl)
            put("adblockEnabled", s.adblockEnabled)
            put("blockThirdPartyCookies", s.blockThirdPartyCookies)
            put("whitelistCsv", s.whitelistCsv)
            put("downloadSegments", s.downloadSegments)
            put("maxConcurrentDownloads", s.maxConcurrentDownloads)
            put("autoCaptureMedia", s.autoCaptureMedia)
            put("forceDarkWeb", s.forceDarkWeb)
            put("antiAdblockBypass", s.antiAdblockBypass)
            put("clearHistoryOnExit", s.clearHistoryOnExit)
            put("devModeUnlocked", s.devModeUnlocked)
            put("favorites", JSONArray(serializeFavorites(s.favorites)))
            put("userScripts", JSONArray(serializeScripts(s.userScripts)))
            put("chromeExtensionsEnabled", s.chromeExtensionsEnabled)
            put("chromeExtensions", JSONArray(serializeExtensions(s.chromeExtensions)))
        }.toString(2)
    }

    suspend fun importProfileJson(raw: String): Boolean {
        return runCatching {
            val obj = JSONObject(raw)
            update { cur ->
                cur.copy(
                    themeMode = runCatching { ThemeMode.valueOf(obj.optString("themeMode", cur.themeMode.name)) }.getOrDefault(cur.themeMode),
                    searchEngine = runCatching { SearchEngine.valueOf(obj.optString("searchEngine", cur.searchEngine.name)) }.getOrDefault(cur.searchEngine),
                    dohProvider = runCatching { DohProvider.valueOf(obj.optString("dohProvider", cur.dohProvider.name)) }.getOrDefault(cur.dohProvider),
                    customDohUrl = obj.optString("customDohUrl", cur.customDohUrl),
                    adblockEnabled = obj.optBoolean("adblockEnabled", cur.adblockEnabled),
                    blockThirdPartyCookies = obj.optBoolean("blockThirdPartyCookies", cur.blockThirdPartyCookies),
                    whitelistCsv = obj.optString("whitelistCsv", cur.whitelistCsv),
                    downloadSegments = obj.optInt("downloadSegments", cur.downloadSegments).coerceIn(1, 32),
                    maxConcurrentDownloads = obj.optInt("maxConcurrentDownloads", cur.maxConcurrentDownloads).coerceIn(1, 10),
                    autoCaptureMedia = obj.optBoolean("autoCaptureMedia", cur.autoCaptureMedia),
                    forceDarkWeb = obj.optBoolean("forceDarkWeb", cur.forceDarkWeb),
                    antiAdblockBypass = obj.optBoolean("antiAdblockBypass", cur.antiAdblockBypass),
                    clearHistoryOnExit = obj.optBoolean("clearHistoryOnExit", cur.clearHistoryOnExit),
                    devModeUnlocked = obj.optBoolean("devModeUnlocked", cur.devModeUnlocked),
                    favorites = obj.optJSONArray("favorites")?.let { parseFavorites(it.toString()) } ?: cur.favorites,
                    userScripts = obj.optJSONArray("userScripts")?.let { parseScripts(it.toString()) } ?: cur.userScripts,
                    chromeExtensionsEnabled = obj.optBoolean("chromeExtensionsEnabled", cur.chromeExtensionsEnabled),
                    chromeExtensions = obj.optJSONArray("chromeExtensions")?.let { parseExtensions(it.toString()) } ?: cur.chromeExtensions
                )
            }
        }.isSuccess
    }

    private fun parseFavorites(raw: String): List<FavoriteItem> {
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    FavoriteItem(
                        id = obj.optString("id", "fav_$i"),
                        title = obj.optString("title", "Favorite"),
                        url = obj.optString("url", "https://duckduckgo.com")
                    )
                )
            }
        }
    }

    private fun serializeFavorites(list: List<FavoriteItem>): String {
        val arr = JSONArray()
        list.forEach { f ->
            arr.put(JSONObject().apply {
                put("id", f.id)
                put("title", f.title)
                put("url", f.url)
            })
        }
        return arr.toString()
    }

    private fun parseHistory(raw: String): List<HistoryEntry> {
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(HistoryEntry(obj.optString("title", ""), obj.optString("url", ""), obj.optLong("timestamp", 0L)))
            }
        }
    }

    private fun parseScripts(raw: String): List<CustomUserScript> {
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    CustomUserScript(
                        id = obj.optString("id", "$i"),
                        name = obj.optString("name", "Script"),
                        matchPattern = obj.optString("matchPattern", "*"),
                        code = obj.optString("code", ""),
                        enabled = obj.optBoolean("enabled", true)
                    )
                )
            }
        }
    }

    private fun serializeScripts(list: List<CustomUserScript>): String {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("matchPattern", s.matchPattern)
                put("code", s.code)
                put("enabled", s.enabled)
            })
        }
        return arr.toString()
    }

    private fun parseExtensions(raw: String): List<ChromeExtensionItem> {
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    ChromeExtensionItem(
                        id = obj.optString("id", "$i"),
                        name = obj.optString("name", "Chrome Extension"),
                        version = obj.optString("version", "1.0.0"),
                        manifestVersion = obj.optInt("manifestVersion", 3),
                        permissionsSummary = obj.optString("permissionsSummary", "activeTab, scripting"),
                        matchPattern = obj.optString("matchPattern", "*"),
                        contentScriptJs = obj.optString("contentScriptJs", ""),
                        enabled = obj.optBoolean("enabled", true)
                    )
                )
            }
        }
    }

    private fun serializeExtensions(list: List<ChromeExtensionItem>): String {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("name", e.name)
                put("version", e.version)
                put("manifestVersion", e.manifestVersion)
                put("permissionsSummary", e.permissionsSummary)
                put("matchPattern", e.matchPattern)
                put("contentScriptJs", e.contentScriptJs)
                put("enabled", e.enabled)
            })
        }
        return arr.toString()
    }
}
