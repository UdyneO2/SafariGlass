package com.udyne.browser.browser

import android.graphics.Bitmap
import com.udyne.browser.userscript.ScriptInstaller
import com.udyne.browser.userscript.UserScriptStore
import com.udyne.browser.userscript.UserScripts
import android.net.Uri
import android.net.http.SslError
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.udyne.browser.R
import com.udyne.browser.site.Policy
import com.udyne.browser.site.SiteGate
import com.udyne.browser.site.SitePermission
import com.udyne.browser.site.SiteRules
import java.io.ByteArrayInputStream

/** Navigasi: pengalihan, aplikasi luar, pelacak, dan error. */
class PageClient(
    private val web: WebController,
    private val events: BrowserEvents,
    private val gate: SiteGate,
) : WebViewClient() {
    @Volatile private var mainUrl: String? = null

    fun expect(url: String) {
        mainUrl = url
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val scheme = request.url.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") {
            if (scheme != null && scheme !in BLOCKED_SCHEMES) askExternal(view, request.url)
            return true
        }
        if (!request.isForMainFrame) return false
        val url = request.url.toString()
        if (UserScripts.isScriptUrl(url)) {
            ScriptInstaller.request(url)
            return true
        }
        // Termasuk pengalihan server dari HTTPS ke HTTP.
        if (web.refuseHttp(url)) return true
        val from = view.url?.let { Uri.parse(it).host }
        val automatic = !request.hasGesture() && !request.isRedirect
        if (automatic && from != null && !SiteRules.sameSite(from, request.url.host)) {
            return handleRedirect(from, url)
        }
        web.prepare(url)
        return false
    }

    /** true berarti navigasi ditahan. */
    private fun handleRedirect(from: String, url: String): Boolean {
        val host = SiteRules.hostKey(from)
        when (gate.policy(SitePermission.REDIRECT, host)) {
            Policy.ALLOW -> {
                web.prepare(url)
                return false
            }
            Policy.BLOCK -> web.context.toast(R.string.redirect_blocked)
            Policy.ASK -> gate.request(listOf(SitePermission.REDIRECT), host, url) {
                if (it) web.load(url)
            }
        }
        return true
    }

    private fun askExternal(view: WebView, uri: Uri) {
        val host = SiteRules.hostKey(view.url?.let { Uri.parse(it).host }.orEmpty())
        gate.request(listOf(SitePermission.EXTERNAL_APP), host, uri.toString()) { allowed ->
            if (allowed) web.context.openExternal(uri)?.let(web::load)
        }
    }

    // Dipanggil di thread latar belakang.
    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest,
    ): WebResourceResponse? {
        if (request.isForMainFrame) return interceptPage(view, request.url.toString())
        web.sniff(request.url.toString())
        if (!events.isBlockingEnabled()) return null
        val pageHost = mainUrl?.let { Uri.parse(it).host }
        val url = request.url.toString()
        if (!TrackerBlocker.isTracker(request.url.host, pageHost) && !AdBlock.blocks(url, pageHost)) {
            return null
        }
        events.onTrackerBlocked()
        return empty()
    }

    /** Menutup jalur yang tidak lewat load(), misalnya mundur dan muat ulang. */
    private fun interceptPage(view: WebView, url: String): WebResourceResponse? {
        if (!blocksHttp(url, events.isHttpAllowed())) return null
        view.post { web.refuseHttp(url) }
        return empty()
    }

    private fun empty() =
        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))

    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
        web.prepare(url)
        gate.cancelPrompts()
        events.onPageStarted(url)
        // Halaman HTTP yang ditahan lewat jalur intercept tetap menampilkan pesannya.
        web.refuseHttp(url)
    }

    override fun onPageCommitVisible(view: WebView, url: String) = hideAds(view, url)

    /** Menyembunyikan elemen iklan; aman dipanggil berulang karena stylenya diganti, bukan ditambah. */
    private fun hideAds(view: WebView, url: String) {
        if (!url.startsWith("http") || !events.isBlockingEnabled()) return
        val css = AdBlock.css(Uri.parse(url).host)
        if (css.isEmpty()) return
        view.evaluateJavascript(
            "(function(){var s=document.getElementById('__peramban_ads');" +
                "if(!s){s=document.createElement('style');s.id='__peramban_ads';" +
                "(document.head||document.documentElement).appendChild(s);}" +
                "s.textContent=" + UserScripts.jsString(css) + ";})()",
            null,
        )
    }

    override fun onPageFinished(view: WebView, url: String) {
        hideAds(view, url)
        if (url.startsWith("http")) {
            UserScripts.applicable(UserScriptStore.of(web.context).scripts.value, url)
                .forEach { view.evaluateJavascript(UserScripts.wrap(it), null) }
        }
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
        if (error.url == mainUrl) {
            events.onError(error.url, web.context.getString(R.string.bad_certificate))
        }
    }
}
