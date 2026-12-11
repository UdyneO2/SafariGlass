package com.udyneos.safari.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.udyneos.safari.data.BrowserPrefsRepository
import com.udyneos.safari.data.BrowserSettings
import com.udyneos.safari.data.CustomUserScript
import com.udyneos.safari.data.FavoriteItem
import com.udyneos.safari.data.HistoryEntry
import com.udyneos.safari.engine.ChromeExtensionLoader
import com.udyneos.safari.engine.DetectedMedia
import com.udyneos.safari.engine.DohResolver
import com.udyneos.safari.engine.MultiPartDownloadEngine
import com.udyneos.safari.engine.WebInterceptor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Start Page",
    val url: String = "",
    val group: String = "Personal",
    val isDesktopMode: Boolean = false,
    val isStartPage: Boolean = true,
    val blockedOnTab: Int = 0
)

data class ReaderArticle(
    val title: String,
    val content: String
)

class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = BrowserPrefsRepository(application)

    val prefsState: StateFlow<BrowserSettings> = repo.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        BrowserSettings()
    )

    val historyState: StateFlow<List<HistoryEntry>> = repo.historyFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )

    private val _tabs = MutableStateFlow(listOf(BrowserTab()))
    val tabs: StateFlow<List<BrowserTab>> = _tabs

    private val _activeTabId = MutableStateFlow(_tabs.value.first().id)
    val activeTabId: StateFlow<String> = _activeTabId

    private val _blockedCount = MutableStateFlow(0)
    val blockedCount: StateFlow<Int> = _blockedCount

    private val _blockedDomains = MutableStateFlow<Map<String, Int>>(emptyMap())
    val blockedDomains: StateFlow<Map<String, Int>> = _blockedDomains

    private val _detectedMedia = MutableStateFlow<DetectedMedia?>(null)
    val detectedMedia: StateFlow<DetectedMedia?> = _detectedMedia

    private val _readerArticle = MutableStateFlow<ReaderArticle?>(null)
    val readerArticle: StateFlow<ReaderArticle?> = _readerArticle

    val interceptor = WebInterceptor(
        settingsProvider = { prefsState.value },
        onTrackerBlocked = { host ->
            _blockedCount.update { it + 1 }
            _blockedDomains.update { cur ->
                cur + (host to ((cur[host] ?: 0) + 1))
            }
            _tabs.update { list ->
                list.map { if (it.id == _activeTabId.value) it.copy(blockedOnTab = it.blockedOnTab + 1) else it }
            }
        },
        onMediaDetected = { media -> _detectedMedia.value = media }
    )

    init {
        MultiPartDownloadEngine.bindPersistence { json ->
            viewModelScope.launch { repo.saveDownloadsJson(json) }
        }
        viewModelScope.launch {
            val savedDl = repo.savedDownloadsJsonFlow.first()
            MultiPartDownloadEngine.restoreFromJson(savedDl)
        }
        viewModelScope.launch {
            val saved = repo.savedTabsFlow.first()
            if (saved.isNotEmpty()) {
                val restored = saved.map { (title, url, group) ->
                    BrowserTab(
                        title = title,
                        url = url,
                        group = group,
                        isStartPage = url.isBlank()
                    )
                }
                _tabs.value = restored
                _activeTabId.value = restored.first().id
            }
        }
        viewModelScope.launch {
            prefsState.collect { settings ->
                MultiPartDownloadEngine.updateConcurrencyLimit(settings.maxConcurrentDownloads)
                MultiPartDownloadEngine.updateTreeUri(settings.downloadTreeUri)
            }
        }
    }

    fun navigate(input: String) {
        val raw = input.trim()
        if (raw.isEmpty()) return
        val searchBase = prefsState.value.searchEngine.queryUrl
        val resolved = when {
            raw.startsWith("http://") || raw.startsWith("https://") -> raw
            raw.contains(".") && !raw.contains(" ") -> "https://$raw"
            else -> "$searchBase${Uri.encode(raw)}"
        }
        _detectedMedia.value = null
        _readerArticle.value = null
        _tabs.update { list ->
            list.map {
                if (it.id == _activeTabId.value) {
                    it.copy(
                        url = resolved,
                        title = Uri.parse(resolved).host ?: resolved,
                        isStartPage = false,
                        blockedOnTab = 0
                    )
                } else it
            }
        }
        persistTabs()
    }

    fun goHome() {
        _detectedMedia.value = null
        _readerArticle.value = null
        _tabs.update { list ->
            list.map {
                if (it.id == _activeTabId.value) it.copy(url = "", title = "Start Page", isStartPage = true, blockedOnTab = 0) else it
            }
        }
        persistTabs()
    }

    fun onPageLoaded(tabId: String, title: String?, url: String?) {
        val cleanTitle = title?.takeIf { it.isNotBlank() }
        _tabs.update { list ->
            list.map {
                if (it.id == tabId) it.copy(title = cleanTitle ?: it.title, url = url ?: it.url) else it
            }
        }
        persistTabs()
        if (!url.isNullOrBlank()) {
            viewModelScope.launch { repo.recordHistory(cleanTitle ?: url, url) }
        }
    }

    fun toggleDesktopMode() {
        _tabs.update { list ->
            list.map { if (it.id == _activeTabId.value) it.copy(isDesktopMode = !it.isDesktopMode) else it }
        }
    }

    fun toggleDomainWhitelist(host: String) {
        val clean = host.lowercase().trim()
        if (clean.isEmpty()) return
        updateSettings { s ->
            val items = s.whitelistCsv.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toMutableSet()
            if (items.contains(clean)) items.remove(clean) else items.add(clean)
            s.copy(whitelistCsv = items.joinToString(","))
        }
    }

    // Custom Favorites
    fun addFavorite(title: String, rawUrl: String) {
        val cleanUrl = rawUrl.trim().let {
            if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
        }
        val cleanTitle = title.trim().ifEmpty {
            Uri.parse(cleanUrl).host?.removePrefix("www.") ?: "Favorite"
        }
        if (cleanUrl.length <= 8) return
        updateSettings { s ->
            s.copy(favorites = s.favorites + FavoriteItem(title = cleanTitle, url = cleanUrl))
        }
    }

    fun removeFavorite(id: String) {
        updateSettings { s ->
            s.copy(favorites = s.favorites.filterNot { it.id == id })
        }
    }

    // Privacy Report & Data Clearing
    fun resetPrivacyReport() {
        _blockedCount.value = 0
        _blockedDomains.value = emptyMap()
        _tabs.update { list -> list.map { it.copy(blockedOnTab = 0) } }
    }

    fun clearBrowsingData() {
        viewModelScope.launch {
            repo.clearHistory()
            runCatching {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                WebStorage.getInstance().deleteAllData()
            }
        }
    }

    // Developer Mode & UserScripts
    fun setDevModeUnlocked(unlocked: Boolean) {
        updateSettings { it.copy(devModeUnlocked = unlocked) }
    }

    fun addCustomScript(name: String, matchPattern: String, code: String) {
        if (name.isBlank() || code.isBlank()) return
        updateSettings { s ->
            val next = s.userScripts + CustomUserScript(
                id = UUID.randomUUID().toString(),
                name = name.trim(),
                matchPattern = matchPattern.trim().ifEmpty { "*" },
                code = code
            )
            s.copy(userScripts = next)
        }
    }

    fun toggleCustomScript(id: String) {
        updateSettings { s ->
            s.copy(userScripts = s.userScripts.map { if (it.id == id) it.copy(enabled = !it.enabled) else it })
        }
    }

    fun deleteCustomScript(id: String) {
        updateSettings { s ->
            s.copy(userScripts = s.userScripts.filterNot { it.id == id })
        }
    }

    // Chrome Extensions (.crx / .zip)
    fun installChromeExtensionFromUri(uri: Uri, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val loaded = ChromeExtensionLoader.loadFromUri(getApplication(), uri)
            loaded.onSuccess { item ->
                updateSettings { s ->
                    s.copy(
                        chromeExtensionsEnabled = true,
                        chromeExtensions = s.chromeExtensions + item
                    )
                }
                onResult(Result.success("${item.name} v${item.version}"))
            }.onFailure { err ->
                onResult(Result.failure(err))
            }
        }
    }

    fun toggleChromeExtension(id: String) {
        updateSettings { s ->
            s.copy(chromeExtensions = s.chromeExtensions.map {
                if (it.id == id) it.copy(enabled = !it.enabled) else it
            })
        }
    }

    fun removeChromeExtension(id: String) {
        updateSettings { s ->
            s.copy(chromeExtensions = s.chromeExtensions.filterNot { it.id == id })
        }
    }

    fun parseReaderResult(rawJson: String) {
        runCatching {
            val unescaped = if (rawJson.startsWith("\"")) JSONObject("{\"v\":$rawJson}").getString("v") else rawJson
            val obj = JSONObject(unescaped)
            val title = obj.optString("title", "Reader View")
            val body = obj.optString("content", "").ifBlank { "No readable article body found on this page." }
            _readerArticle.value = ReaderArticle(title = title, content = body)
        }
    }

    fun closeReaderMode() {
        _readerArticle.value = null
    }

    fun addTab(group: String = "Personal") {
        val tab = BrowserTab(group = group)
        _tabs.update { it + tab }
        _activeTabId.value = tab.id
        _readerArticle.value = null
        persistTabs()
    }

    fun selectTab(id: String) {
        _activeTabId.value = id
        _readerArticle.value = null
    }

    fun closeTab(id: String) {
        if (_tabs.value.size == 1) {
            goHome()
            return
        }
        val filtered = _tabs.value.filterNot { it.id == id }
        _tabs.value = filtered
        if (_activeTabId.value == id) {
            _activeTabId.value = filtered.last().id
        }
        persistTabs()
    }

    fun enqueueDownload(url: String, fileName: String) {
        val settings = prefsState.value
        val client = DohResolver.clientFor(settings)
        MultiPartDownloadEngine.enqueue(
            context = getApplication(),
            url = url,
            fileName = fileName,
            segments = settings.downloadSegments,
            client = client
        )
    }

    fun pauseDownload(id: String) = MultiPartDownloadEngine.pause(id)

    fun resumeDownload(id: String) = MultiPartDownloadEngine.resume(getApplication(), id)

    fun shareFileOrUrl(target: String, title: String) {
        val app = getApplication<Application>()
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, target)
        }
        val chooser = Intent.createChooser(sendIntent, "Share via Ngirim / Apps").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        app.startActivity(chooser)
    }

    fun dismissMediaBanner() {
        _detectedMedia.value = null
    }

    fun updateSettings(transform: (BrowserSettings) -> BrowserSettings) {
        viewModelScope.launch { repo.update(transform) }
    }

    fun exportProfile(): String = repo.exportProfileJson(prefsState.value)

    fun importProfile(raw: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repo.importProfileJson(raw)
            onDone(ok)
        }
    }

    private fun persistTabs() {
        val snapshot = _tabs.value.map { Triple(it.title, it.url, it.group) }
        viewModelScope.launch { repo.saveTabs(snapshot) }
    }
}
