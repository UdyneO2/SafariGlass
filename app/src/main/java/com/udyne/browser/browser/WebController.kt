package com.udyne.browser.browser

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Bundle
import android.os.SystemClock
import android.view.ViewGroup
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.saveable.Saver
import java.io.ByteArrayInputStream

private const val SCROLL_THRESHOLD_DP = 48
private const val RESIZE_HOLD_MS = 400L
private val EXTERNAL_SCHEMES = setOf("tel", "mailto", "sms", "geo")

/** Pemilik WebView: konfigurasi aman, navigasi, dan penyimpanan riwayat saat rotasi. */
@SuppressLint("SetJavaScriptEnabled")
class WebController(private val context: Context, private val events: BrowserEvents) {
    @Volatile private var mainUrl: String? = null
    private var scrolled = 0
    private var holdUntil = 0L

    val webView = WebView(context).apply {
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
    }

    init {
        webView.webViewClient = client()
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) =
                events.onProgress(newProgress)
        }
        webView.setOnScrollChangeListener { _, _, y, _, oldY -> onScroll(y - oldY) }
        webView.setDownloadListener { url, _, _, _, _ -> openExternal(Uri.parse(url)) }
    }

    /** Abaikan scroll akibat perubahan ukuran WebView agar bar tidak bolak-balik. */
    fun holdScroll() {
        scrolled = 0
        holdUntil = SystemClock.uptimeMillis() + RESIZE_HOLD_MS
    }

    fun load(url: String) {
        mainUrl = url
        webView.loadUrl(url)
    }

    fun goBack() = webView.goBack()
    fun goForward() = webView.goForward()
    fun reload() = webView.reload()
    fun stop() = webView.stopLoading()
    fun setTextZoom(percent: Int) { webView.settings.textZoom = percent }

    fun destroy() {
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
    }

    private fun onScroll(delta: Int) {
        if (SystemClock.uptimeMillis() < holdUntil) return
        if (webView.scrollY == 0) {
            events.onBarCollapsed(false)
            return
        }
        // Akumulasi searah agar bar tidak berkedip saat scroll kecil.
        scrolled = if ((delta > 0) == (scrolled > 0)) scrolled + delta else delta
        val threshold = SCROLL_THRESHOLD_DP * context.resources.displayMetrics.density
        if (scrolled > threshold) events.onBarCollapsed(true)
        if (scrolled < -threshold) events.onBarCollapsed(false)
    }

    private fun openExternal(uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun client() = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val scheme = request.url.scheme?.lowercase()
            if (scheme == "http" || scheme == "https") {
                if (request.isForMainFrame) mainUrl = request.url.toString()
                return false
            }
            if (scheme in EXTERNAL_SCHEMES) openExternal(request.url)
            return true
        }

        // Dipanggil di thread latar belakang.
        override fun shouldInterceptRequest(
            view: WebView,
            request: WebResourceRequest,
        ): WebResourceResponse? {
            if (request.isForMainFrame || !events.isBlockingEnabled()) return null
            val pageHost = mainUrl?.let { Uri.parse(it).host }
            if (!TrackerBlocker.isTracker(request.url.host, pageHost)) return null
            events.onTrackerBlocked()
            return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            mainUrl = url
            events.onPageStarted(url)
        }

        override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) =
            events.onHistory(url, view.canGoBack(), view.canGoForward())

        override fun onReceivedError(
            view: WebView,
            request: WebResourceRequest,
            error: WebResourceError,
        ) {
            if (request.isForMainFrame) {
                events.onError(request.url.toString(), error.description.toString())
            }
        }

        override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
            handler.cancel()
            if (error.url == mainUrl) events.onError(error.url, "Sertifikat situs tidak valid")
        }
    }

    companion object {
        fun saver(context: Context, events: BrowserEvents) = Saver<WebController, Bundle>(
            save = { controller -> Bundle().also { controller.webView.saveState(it) } },
            restore = { state ->
                WebController(context, events).also { it.webView.restoreState(state) }
            },
        )
    }
}
