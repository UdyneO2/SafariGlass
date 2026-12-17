package com.udyne.browser.browser

import android.annotation.SuppressLint
import android.Manifest
import android.content.Context
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.webkit.ScriptHandler
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.udyne.browser.R
import com.udyne.browser.data.BrowsingPrefs
import com.udyne.browser.download.Downloads
import com.udyne.browser.saved.SavedPages
import com.udyne.browser.site.AndroidRequest
import com.udyne.browser.tabs.PrivateProfile
import com.udyne.browser.userscript.ScriptInstaller
import com.udyne.browser.userscript.UserScripts
import com.udyne.browser.site.Policy
import com.udyne.browser.site.SiteGate
import com.udyne.browser.site.DesktopSites
import com.udyne.browser.site.SitePermission
import com.udyne.browser.site.SiteRules

/** Isi menu tekan-lama: [link] dan [image] bisa salah satu null. */
class PressTarget(val link: String?, val image: String?)

private const val SCROLL_THRESHOLD_DP = 48
const val BLANK_PAGE = "about:blank"
private val PRIVACY_HEADERS = mapOf("DNT" to "1", "Sec-GPC" to "1")

/** Pemilik WebView: konfigurasi aman, navigasi, dan penyimpanan riwayat saat rotasi. */
@SuppressLint("SetJavaScriptEnabled")
class WebController(
    override val context: Context,
    private val events: BrowserEvents,
    siteGate: SiteGate,
    private val isPrivate: Boolean,
) : PageEngine {
    private val gate = TabGate(siteGate, isPrivate)
    private var scrolled = 0
    private var desktop = false
    private var applied: BrowsingPrefs? = null
    private var script: ScriptHandler? = null

    /** true selama pesan HTTP menutupi halaman lain yang masih termuat. */
    override var coversPage = false
        private set
    init {
        AdBlock.ensureLoaded(context)
    }

    private val client = PageClient(this, events, gate)
    val fullscreen = FullscreenVideo(context)

    val webView = PlayableWebView(context).apply {
        if (isPrivate) {
            PrivateProfile.attach(this)
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
        }
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        settings.javaScriptEnabled = true
        // Pengelola kata sandi Android boleh mengisi dan menyimpan, kecuali di tab private.
        importantForAutofill = if (isPrivate) View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        else View.IMPORTANT_FOR_AUTOFILL_YES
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

    /** Tautan atau gambar yang sedang ditekan lama; null bila tidak ada. */
    override val pressed = MutableStateFlow<PressTarget?>(null)

    /** Video dan audio yang diminta halaman ini, untuk daftar Sumber media. */
    override val media = MutableStateFlow<List<MediaResource>>(emptyList())

    fun sniff(url: String) {
        val next = ResourceSniffer.add(media.value, url)
        if (next !== media.value) media.value = next
    }

    init {
        webView.setOnLongClickListener { onLongPress() }
        webView.webViewClient = client
        webView.webChromeClient = SiteChromeClient(this, events, gate)
        webView.setOnScrollChangeListener { _, _, y, _, oldY -> onScroll(y - oldY) }
        webView.setDownloadListener { url, _, disposition, mime, _ -> download(url, disposition, mime) }
        applyBrowsing()
    }

    private fun onLongPress(): Boolean {
        val result = webView.hitTestResult
        val extra = result.extra ?: return false
        return when (result.type) {
            WebView.HitTestResult.SRC_ANCHOR_TYPE -> {
                pressed.value = PressTarget(extra, null)
                true
            }
            WebView.HitTestResult.IMAGE_TYPE -> {
                pressed.value = PressTarget(null, extra)
                true
            }
            WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                val handler = Handler(Looper.getMainLooper()) { message ->
                    pressed.value = PressTarget(message.data.getString("url"), extra)
                    true
                }
                webView.requestFocusNodeHref(handler.obtainMessage())
                true
            }
            else -> false
        }
    }

    /** Terapkan setelan milik situs tujuan sebelum halamannya dimuat. */
    fun prepare(url: String) {
        coversPage = false
        if (media.value.isNotEmpty() && url != webView.url) media.value = emptyList()
        client.expect(url)
        val host = Uri.parse(url).host?.let(SiteRules::hostKey)
        webView.settings.javaScriptEnabled =
            gate.policy(SitePermission.JAVASCRIPT, host) != Policy.BLOCK
        val wantsDesktop = host != null && DesktopSites.of(context).contains(host)
        if (wantsDesktop != desktop) {
            desktop = wantsDesktop
            applyAgent()
        }
    }

    /** true bila [url] ditahan karena HTTP tidak diizinkan; pesannya sudah ditampilkan. */
    fun refuseHttp(url: String): Boolean {
        if (!blocksHttp(url, events.isHttpAllowed())) return false
        events.onError(url, context.getString(R.string.http_blocked))
        coversPage = webView.url != null && webView.url != url
        return true
    }

    override fun load(url: String) {
        if (UserScripts.isScriptUrl(url)) return ScriptInstaller.request(url)
        if (refuseHttp(url)) return
        // Akses file hanya untuk WebView yang membuka halaman tersimpan.
        webView.settings.allowFileAccess = SavedPages.of(context).owns(url)
        prepare(url)
        val headers = if (events.browsing().doNotTrack) PRIVACY_HEADERS else emptyMap()
        webView.loadUrl(url, headers)
    }

    /** Halaman awal tetap tercatat di riwayat WebView, jadi maju-mundur konsisten. */
    override fun goHome() = webView.loadUrl(BLANK_PAGE)

    /** Menerapkan privasi dan user agent; memuat ulang bila berubah setelah dibuat. */
    override fun applyBrowsing() {
        val prefs = events.browsing()
        if (prefs == applied) return
        val first = applied == null
        applied = prefs
        script?.remove()
        script = null
        val source = privacyScript(prefs.doNotTrack, prefs.blockWebRtc)
        if (source.isNotEmpty() && WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            script = WebViewCompat.addDocumentStartJavaScript(webView, source, setOf("*"))
        }
        applyAgent()
        if (!first) reload()
    }

    private fun applyAgent() {
        val prefs = events.browsing()
        val base = WebSettings.getDefaultUserAgent(context)
        webView.settings.userAgentString =
            userAgent(prefs.agent, prefs.customAgent, base, desktop)
    }

    override fun goBack() = if (coversPage) uncover() else webView.goBack()
    override fun goForward() = webView.goForward()
    override fun stop() = webView.stopLoading()
    override fun setTextZoom(percent: Int) { webView.settings.textZoom = percent }

    override fun reload() {
        webView.url?.let(::prepare)
        webView.reload()
    }

    override fun detachedView(): View =
        webView.also { (it.parent as? ViewGroup)?.removeView(it) }

    override fun evaluate(script: String, onResult: (String?) -> Unit) =
        webView.evaluateJavascript(script) { onResult(it) }

    override fun pageUrl(): String = webView.url.orEmpty()
    override fun pageTitle(): String = webView.title.orEmpty()
    override fun userAgent(): String = webView.settings.userAgentString.orEmpty()

    override fun capture(scale: Float): Bitmap? {
        val view = webView
        if (view.width == 0 || view.height == 0) return null
        val bitmap = Bitmap.createBitmap(
            (view.width * scale).toInt(),
            (view.height * scale).toInt(),
            Bitmap.Config.RGB_565,
        )
        Canvas(bitmap).apply {
            scale(scale, scale)
            translate(-view.scrollX.toFloat(), -view.scrollY.toFloat())
            view.draw(this)
        }
        return bitmap
    }

    override fun saveArchive(path: String, onDone: (String?) -> Unit) =
        webView.saveWebArchive(path, false) { onDone(it) }

    override fun find(query: String) {
        if (query.isEmpty()) webView.clearMatches() else webView.findAllAsync(query)
    }

    override fun findNext(forward: Boolean) = webView.findNext(forward)
    override fun clearFind() = webView.clearMatches()

    override fun onFound(listener: ((Int, Int) -> Unit)?) = webView.setFindListener(
        listener?.let { found -> WebView.FindListener { active, total, _ -> found(active, total) } },
    )

    override fun postDelayed(delayMs: Long, action: () -> Unit) {
        webView.postDelayed({ action() }, delayMs)
    }

    /** Kembali ke halaman di balik pesan tanpa memuat ulang. */
    private fun uncover() {
        coversPage = false
        events.onPageStarted(webView.url.orEmpty())
        events.onTitle(webView.title.orEmpty())
        events.onProgress(100)
    }

    fun setDesktopMode(enabled: Boolean) {
        if (enabled == desktop) return
        desktop = enabled
        applyAgent()
        reload()
    }

    override fun setActive(active: Boolean) {
        if (!active) {
            fullscreen.exit()
            gate.cancelPrompts()
        }
        gate.active = active
        if (active) webView.onResume() else webView.onPause()
    }

    override fun destroy() {
        fullscreen.exit()
        gate.cancelPrompts()
        if (isPrivate) webView.clearCache(true)
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
    }

    /** Sudah dikonfirmasi pengguna lewat daftar, jadi hanya setelan Blokir yang dihormati. */
    override fun downloadAll(urls: List<String>) {
        if (urls.isEmpty()) return
        if (gate.policy(SitePermission.DOWNLOAD, currentHost()) == Policy.BLOCK) {
            context.toast(R.string.download_blocked)
            return
        }
        withNotifications { urls.forEach { enqueue(it, null, null) } }
    }

    override fun downloadFile(url: String) = download(url, null, null)

    private fun download(url: String, disposition: String?, mime: String?) {
        if (!url.startsWith("http")) {
            context.toast(R.string.download_unsupported)
            return
        }
        gate.request(listOf(SitePermission.DOWNLOAD), currentHost(), url) { allowed ->
            if (allowed) withNotifications { enqueue(url, disposition, mime) }
        }
    }

    private fun enqueue(url: String, disposition: String?, mime: String?) {
        val replaced = Downloads.of(context)
            .enqueue(url, webView.url.orEmpty(), disposition, mime, isPrivate)
        context.toast(if (replaced) R.string.link_updated else R.string.download_started)
    }

    /** Unduhan tetap jalan walau izin notifikasi ditolak. */
    private fun withNotifications(action: () -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return action()
        val names = listOf(Manifest.permission.POST_NOTIFICATIONS)
        gate.withAndroidPermissions(AndroidRequest(names, anyIsEnough = false) { action() })
    }

    private fun currentHost() =
        SiteRules.hostKey(webView.url?.let { Uri.parse(it).host }.orEmpty())

    private fun onScroll(delta: Int) {
        if (webView.scrollY == 0) {
            events.onBarCollapsed(false)
            return
        }
        // Di dasar halaman bar mengecil agar baris terakhir tidak tertutup.
        if (!webView.canScrollVertically(1)) {
            events.onBarCollapsed(true)
            return
        }
        // Akumulasi searah agar bar tidak berkedip saat scroll kecil.
        scrolled = if ((delta > 0) == (scrolled > 0)) scrolled + delta else delta
        val threshold = SCROLL_THRESHOLD_DP * context.resources.displayMetrics.density
        if (scrolled > threshold) events.onBarCollapsed(true)
        if (scrolled < -threshold) events.onBarCollapsed(false)
    }
}
