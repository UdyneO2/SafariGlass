package com.udyne.browser.tabs

import android.content.MutableContextWrapper
import android.graphics.Bitmap
import com.udyne.browser.browser.BrowserEvents
import com.udyne.browser.browser.BrowserState
import com.udyne.browser.browser.WebController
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
        state.update { it.copy(url = url, title = "", error = null, barCollapsed = false) }
        owner.onTabChanged()
    }

    override fun onHistory(url: String, canGoBack: Boolean, canGoForward: Boolean) {
        state.update { it.copy(url = url, canGoBack = canGoBack, canGoForward = canGoForward) }
        if (!isPrivate) owner.onVisit(url, "")
        owner.onTabChanged()
    }

    override fun onTitle(title: String) {
        state.update { it.copy(title = title) }
        if (!isPrivate) owner.onVisit(state.value.url, title)
    }

    override fun onIcon(icon: Bitmap) {
        this.icon.value = icon
    }

    override fun onProgress(progress: Int) = state.update { it.copy(progress = progress) }

    override fun onError(url: String, message: String) =
        state.update { it.copy(url = url, error = message, progress = 100) }

    override fun onBarCollapsed(collapsed: Boolean) =
        state.update { it.copy(barCollapsed = collapsed) }

    override fun isBlockingEnabled(): Boolean = owner.blockingEnabled

    override fun isHttpAllowed(): Boolean = owner.httpAllowed

    override fun onTrackerBlocked() = owner.onTrackerBlocked()

    override fun openInNewTab(url: String) = owner.openTab(isPrivate, url)
}

/** Yang dibutuhkan sebuah tab dari pengelolanya. */
interface TabHost {
    val blockingEnabled: Boolean
    val httpAllowed: Boolean
    fun onTrackerBlocked()
    fun onTabChanged()
    fun onVisit(url: String, title: String)
    fun openTab(isPrivate: Boolean, url: String)
}
