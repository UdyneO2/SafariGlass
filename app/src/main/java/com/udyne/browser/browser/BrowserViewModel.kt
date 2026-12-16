package com.udyne.browser.browser

import android.app.Application
import android.content.Context
import android.content.MutableContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.udyne.browser.data.Session
import com.udyne.browser.data.SettingsRepository
import com.udyne.browser.data.BrowsingPrefs
import com.udyne.browser.dns.DnsChoice
import com.udyne.browser.dns.DnsSwitcher
import com.udyne.browser.history.HistoryStore
import com.udyne.browser.site.SiteGate
import com.udyne.browser.tabs.PrivateProfile
import com.udyne.browser.tabs.Tab
import com.udyne.browser.tabs.TabHost
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val THUMBNAIL_SCALE = 0.33f

/** Pengelola tab. WebView bertahan di sini saat rotasi layar. */
class BrowserViewModel(application: Application) : AndroidViewModel(application), TabHost {
    private val settings = SettingsRepository(application)
    private val history = HistoryStore.of(application)
    private val pendingBlocked = MutableStateFlow(0)
    private val mutableTabs = MutableStateFlow(emptyList<Tab>())
    private val mutableActive = MutableStateFlow(0L)
    private val mutableDns = MutableStateFlow(DnsChoice.SYSTEM)
    private val mutableBlocking = MutableStateFlow(true)
    private val mutableZoom = MutableStateFlow(100)
    private val mutableHttp = MutableStateFlow(true)
    private val mutableBrowsing = MutableStateFlow(BrowsingPrefs())
    private var nextId = 1L
    private val mutableGroups = MutableStateFlow(emptyMap<Long, String>())

    /** Nama grup tiap tab; tab tanpa grup tidak ada di peta. */
    val groups = mutableGroups.asStateFlow()

    val tabs = mutableTabs.asStateFlow()
    val activeId = mutableActive.asStateFlow()
    val dns = mutableDns.asStateFlow()
    val blocking = mutableBlocking.asStateFlow()
    val textZoom = mutableZoom.asStateFlow()
    val allowHttp = mutableHttp.asStateFlow()
    val browsingPrefs = mutableBrowsing.asStateFlow()
    override val browsing: BrowsingPrefs get() = mutableBrowsing.value
    override val httpAllowed: Boolean get() = mutableHttp.value

    override val blockingEnabled: Boolean get() = mutableBlocking.value

    init {
        viewModelScope.launch { settings.blockingEnabled.collect { mutableBlocking.value = it } }
        viewModelScope.launch {
            pendingBlocked.collect {
                val count = pendingBlocked.getAndUpdate { 0 }
                if (count > 0) settings.addBlocked(count)
                delay(1_000)
            }
        }
        viewModelScope.launch {
            // DNS harus aktif sebelum tab mana pun memuat halaman.
            mutableDns.value = DnsChoice.of(settings.dnsKey.first())
            // Sama dengan DNS: aturan HTTP harus terbaca sebelum tab dipulihkan.
            mutableHttp.value = settings.allowHttp.first()
            mutableBrowsing.value = settings.browsing.first()
            val session = settings.session.first()
            DnsSwitcher.apply(mutableDns.value) { restore(session) }
        }
    }

    private fun restore(session: Session) {
        viewModelScope.launch {
            if (mutableTabs.value.isNotEmpty()) return@launch
            val restored = session.urls.map { create(isPrivate = false, url = it) }
            mutableGroups.value = restored.mapIndexedNotNull { index, tab ->
                session.groups.getOrNull(index)?.takeIf { it.isNotEmpty() }?.let { tab.id to it }
            }.toMap()
            val list = restored.ifEmpty { listOf(create(isPrivate = false, url = "")) }
            mutableTabs.value = list
            mutableActive.value = list.getOrElse(session.active) { list.last() }.id
        }
    }

    private fun create(isPrivate: Boolean, url: String) =
        Tab(nextId++, BrowserState(url = url, isPrivate = isPrivate), this)

    override fun openTab(isPrivate: Boolean, url: String) {
        val tab = create(isPrivate, url)
        mutableTabs.update { it + tab }
        select(tab.id)
    }

    fun select(id: Long) {
        activeTab()?.web?.setActive(false)
        mutableActive.value = id
        activeTab()?.web?.setActive(true)
        onTabChanged()
    }

    fun close(id: Long) {
        val tab = mutableTabs.value.firstOrNull { it.id == id } ?: return
        val index = mutableTabs.value.indexOf(tab)
        mutableTabs.update { it - tab }
        tab.web?.destroy()
        tab.web = null
        val remaining = mutableTabs.value
        if (tab.isPrivate && remaining.none { it.isPrivate }) PrivateProfile.clear()
        val peers = remaining.filter { it.isPrivate == tab.isPrivate }
        when {
            peers.isEmpty() && remaining.none { !it.isPrivate } -> openTab(false, "")
            mutableActive.value != id -> onTabChanged()
            peers.isNotEmpty() -> select(peers[(index - 1).coerceIn(0, peers.lastIndex)].id)
            else -> select(remaining.last().id)
        }
    }

    fun setGroup(id: Long, name: String) {
        val clean = name.replace('\n', ' ').trim().take(24)
        mutableGroups.update { if (clean.isEmpty()) it - id else it + (id to clean) }
        onTabChanged()
    }

    /** Pindah ke tab berikutnya (+1) atau sebelumnya (-1) dalam mode yang sama, melingkar. */
    fun cycleTab(delta: Int) {
        val current = activeTab() ?: return
        val peers = mutableTabs.value.filter { it.isPrivate == current.isPrivate }
        if (peers.size < 2) return
        captureActive()
        val index = peers.indexOf(current)
        select(peers[Math.floorMod(index + delta, peers.size)].id)
    }

    /** Tutup semua tab biasa atau semua tab private; tab dari mode lain tetap. */
    fun closeAll(isPrivate: Boolean) {
        mutableTabs.value.filter { it.isPrivate == isPrivate }.forEach { close(it.id) }
    }

    private fun activeTab() = mutableTabs.value.firstOrNull { it.id == mutableActive.value }

    /** WebView memakai MutableContextWrapper agar tidak menahan Activity lama. */
    fun web(tab: Tab, activity: Context, gate: SiteGate): WebController {
        tab.context?.baseContext = activity
        return tab.web ?: MutableContextWrapper(activity).let { wrapper ->
            tab.context = wrapper
            WebController(wrapper, tab, gate, tab.isPrivate).also {
                tab.web = it
                if (tab.state.value.url.isNotEmpty()) it.load(tab.state.value.url)
            }
        }
    }

    fun detach() {
        mutableTabs.value.forEach { it.context?.baseContext = getApplication() }
    }

    fun captureActive() {
        val tab = activeTab() ?: return
        val view = tab.web?.webView ?: return
        if (tab.state.value.url.isEmpty() || view.width == 0 || view.height == 0) return
        val bitmap = Bitmap.createBitmap(
            (view.width * THUMBNAIL_SCALE).toInt(),
            (view.height * THUMBNAIL_SCALE).toInt(),
            Bitmap.Config.RGB_565,
        )
        Canvas(bitmap).apply {
            scale(THUMBNAIL_SCALE, THUMBNAIL_SCALE)
            translate(-view.scrollX.toFloat(), -view.scrollY.toFloat())
            view.draw(this)
        }
        tab.thumbnail.value = bitmap
    }

    override fun onTabChanged() {
        val normal = mutableTabs.value.filterNot { it.isPrivate }
        val active = normal.indexOfFirst { it.id == mutableActive.value }.coerceAtLeast(0)
        val groups = mutableGroups.value
        val session = Session(normal.map { it.state.value.url }, active, normal.map { groups[it.id].orEmpty() })
        viewModelScope.launch { settings.setSession(session) }
    }

    override fun onVisit(url: String, title: String) = history.visit(url, title)

    override fun onTrackerBlocked() = pendingBlocked.update { it + 1 }

    fun toggleBlocking() {
        mutableBlocking.value = !mutableBlocking.value
        val enabled = mutableBlocking.value
        viewModelScope.launch { settings.setBlockingEnabled(enabled) }
    }

    fun changeTextZoom(delta: Int) =
        mutableZoom.update { (it + delta).coerceIn(50, 200) }

    fun setAllowHttp(allowed: Boolean) {
        mutableHttp.value = allowed
        viewModelScope.launch { settings.setAllowHttp(allowed) }
    }

    fun setBrowsing(value: BrowsingPrefs) {
        mutableBrowsing.value = value
        viewModelScope.launch { settings.setBrowsing(value) }
    }

    fun setDns(choice: DnsChoice) {
        mutableDns.value = choice
        viewModelScope.launch { settings.setDns(choice.key) }
        DnsSwitcher.apply(choice) { activeTab()?.web?.reload() }
    }

    override fun onCleared() {
        mutableTabs.value.forEach { it.web?.destroy() }
    }
}
