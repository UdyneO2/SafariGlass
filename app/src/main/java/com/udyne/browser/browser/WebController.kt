package com.udyne.browser.browser

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebView
import com.udyne.browser.tabs.PrivateProfile
import com.udyne.browser.site.Policy
import com.udyne.browser.site.SiteGate
import com.udyne.browser.site.SitePermission
import com.udyne.browser.site.SiteRules

private const val SCROLL_THRESHOLD_DP = 48
private const val RESIZE_HOLD_MS = 400L

/** Pemilik WebView: konfigurasi aman, navigasi, dan penyimpanan riwayat saat rotasi. */
@SuppressLint("SetJavaScriptEnabled")
class WebController(
    val context: Context,
    private val events: BrowserEvents,
    siteGate: SiteGate,
    private val isPrivate: Boolean,
) {
    private val gate = TabGate(siteGate, isPrivate)
    private var scrolled = 0
    private var holdUntil = 0L
    private var desktop = false
    private val client = PageClient(this, events, gate)
    val fullscreen = FullscreenVideo(context)

    val webView = WebView(context).apply {
        if (isPrivate) {
            PrivateProfile.attach(this)
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
        }
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.setSupportMultipleWindows(true)
        settings.javaScriptCanOpenWindowsAutomatically = true
    }

    init {
        webView.webViewClient = client
        webView.webChromeClient = SiteChromeClient(this, events, gate)
        webView.setOnScrollChangeListener { _, _, y, _, oldY -> onScroll(y - oldY) }
        webView.setDownloadListener { url, _, _, _, _ -> download(url) }
    }

    /** Terapkan setelan milik situs tujuan sebelum halamannya dimuat. */
    fun prepare(url: String) {
        client.expect(url)
        val host = Uri.parse(url).host?.let(SiteRules::hostKey)
        webView.settings.javaScriptEnabled =
            gate.policy(SitePermission.JAVASCRIPT, host) != Policy.BLOCK
    }

    fun load(url: String) {
        prepare(url)
        webView.loadUrl(url)
    }

    fun goBack() = webView.goBack()
    fun goForward() = webView.goForward()
    fun stop() = webView.stopLoading()
    fun setTextZoom(percent: Int) { webView.settings.textZoom = percent }

    fun reload() {
        webView.url?.let(::prepare)
        webView.reload()
    }

    fun setDesktopMode(enabled: Boolean) {
        if (enabled == desktop) return
        desktop = enabled
        val mobile = WebSettings.getDefaultUserAgent(context)
        webView.settings.userAgentString = if (enabled) {
            mobile.replace(Regex("""\(Linux; Android[^)]*\)"""), "(X11; Linux x86_64)")
                .replace(" Mobile", "")
        } else {
            mobile
        }
        reload()
    }

    /** Abaikan scroll akibat perubahan ukuran WebView agar bar tidak bolak-balik. */
    fun holdScroll() {
        scrolled = 0
        holdUntil = SystemClock.uptimeMillis() + RESIZE_HOLD_MS
    }

    fun setActive(active: Boolean) {
        if (!active) {
            fullscreen.exit()
            gate.cancelPrompts()
        }
        gate.active = active
        if (active) webView.onResume() else webView.onPause()
    }

    fun destroy() {
        fullscreen.exit()
        gate.cancelPrompts()
        if (isPrivate) webView.clearCache(true)
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
    }

    private fun download(url: String) {
        val host = SiteRules.hostKey(webView.url?.let { Uri.parse(it).host }.orEmpty())
        gate.request(listOf(SitePermission.DOWNLOAD), host, url) { allowed ->
            if (allowed) context.openExternal(Uri.parse(url))
        }
    }

    private fun onScroll(delta: Int) {
        if (SystemClock.uptimeMillis() < holdUntil) return
        if (!webView.canScrollVertically(1)) events.onAtEnd(true)
        if (webView.scrollY == 0) {
            events.onBarCollapsed(false)
            return
        }
        // Akumulasi searah agar bar tidak berkedip saat scroll kecil.
        scrolled = if ((delta > 0) == (scrolled > 0)) scrolled + delta else delta
        val threshold = SCROLL_THRESHOLD_DP * context.resources.displayMetrics.density
        if (scrolled > threshold) events.onBarCollapsed(true)
        if (scrolled < -threshold) {
            events.onBarCollapsed(false)
            events.onAtEnd(false)
        }
    }
}
