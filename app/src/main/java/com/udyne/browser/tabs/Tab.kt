package com.udyne.browser.tabs

import android.content.MutableContextWrapper
import android.graphics.Bitmap
import com.udyne.browser.browser.BrowserEvents
import com.udyne.browser.browser.BLANK_PAGE
import com.udyne.browser.browser.BrowserState
import com.udyne.browser.browser.WebController
import com.udyne.browser.data.BrowsingPrefs
import com.udyne.browser.log.AppLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Satu tab: state sendiri, WebView dibuat saat pertama kali ditampilkan. */
class Tab(
    val id: Long,
    initial: BrowserState,
    private val owner: TabHost,
) : BrowserEvents {
    val state = MutableStateFlow(initial)
    val thumbnail = MutableStateFlow<Bitmap?>(null)
    val icon = MutableStateFlow<Bitmap?>(null)
    var web: WebController? = null
    var context: MutableContextWrapper? = null

    val isPrivate: Boolean get() = state.value.isPrivate

    override fun onPageStarted(url: String) {
        icon.value = null
        val shown = address(url)
        if (shown.isNotEmpty()) log("halaman", shown)
        // Pratinjau halaman lama tidak mewakili halaman awal.
        if (shown.isEmpty()) thumbnail.value = null
        state.update { it.copy(url = shown, title = "", error = null, barCollapsed = false) }
        owner.onTabChanged()
    }

    override fun onHistory(url: String, canGoBack: Boolean, canGoForward: Boolean) {
        val shown = address(url)
        state.update { it.copy(url = shown, canGoBack = canGoBack, canGoForward = canGoForward) }
        if (!isPrivate) owner.onVisit(shown, "")
        owner.onTabChanged()
    }

    override fun onTitle(title: String) {
        if (state.value.url.isEmpty()) return
        state.update { it.copy(title = title) }
        if (!isPrivate) owner.onVisit(state.value.url, title)
    }

    override fun onIcon(icon: Bitmap) {
        this.icon.value = icon
    }

    override fun onProgress(progress: Int) = state.update { it.copy(progress = progress) }

    override fun onError(url: String, message: String) {
        log("galat", "$message: $url")
        state.update { it.copy(url = url, error = message, progress = 100) }
    }

    override fun onBarCollapsed(collapsed: Boolean) =
        state.update { it.copy(barCollapsed = collapsed) }

    override fun isBlockingEnabled(): Boolean = owner.blockingEnabled

    /** Tab private tidak meninggalkan jejak di log. */
    override fun log(tag: String, message: String) {
        if (!isPrivate) AppLog.add(tag, message)
    }

    override fun isHttpAllowed(): Boolean = owner.httpAllowed

    override fun browsing(): BrowsingPrefs = owner.browsing

    /** Halaman kosong adalah halaman awal aplikasi. */
    private fun address(url: String) = if (url == BLANK_PAGE) "" else url

    override fun onTrackerBlocked() = owner.onTrackerBlocked()

    override fun openInNewTab(url: String) = owner.openTab(isPrivate, url)
}

/** Yang dibutuhkan sebuah tab dari pengelolanya. */
interface TabHost {
    val blockingEnabled: Boolean
    val httpAllowed: Boolean
    val browsing: BrowsingPrefs
    fun onTrackerBlocked()
    fun onTabChanged()
    fun onVisit(url: String, title: String)
    fun openTab(isPrivate: Boolean, url: String)
}
