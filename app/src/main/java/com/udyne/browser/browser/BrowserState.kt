package com.udyne.browser.browser

import com.udyne.browser.data.BrowsingPrefs
import android.graphics.Bitmap

data class BrowserState(
    val url: String = "",
    val title: String = "",
    val isPrivate: Boolean = false,
    val progress: Int = 100,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val error: String? = null,
    val barCollapsed: Boolean = false,
) {
    val isLoading: Boolean get() = progress < 100
    val isSecure: Boolean get() = url.startsWith("https://") && error == null
}

/** Kejadian dari WebView. */
interface BrowserEvents {
    fun onPageStarted(url: String)
    fun onTitle(title: String)
    fun onIcon(icon: Bitmap)
    fun onProgress(progress: Int)
    fun onHistory(url: String, canGoBack: Boolean, canGoForward: Boolean)
    fun onError(url: String, message: String)
    fun onBarCollapsed(collapsed: Boolean)
    fun isBlockingEnabled(): Boolean
    fun isHttpAllowed(): Boolean
    fun log(tag: String, message: String)
    fun browsing(): BrowsingPrefs
    fun onTrackerBlocked()
    fun openInNewTab(url: String)
}
