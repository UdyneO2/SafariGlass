package com.udyne.browser.browser

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import com.udyne.browser.R
import com.udyne.browser.download.Downloads
import com.udyne.browser.site.SiteGate
import com.udyne.browser.userscript.ScriptInstaller
import com.udyne.browser.userscript.UserScripts
import kotlinx.coroutines.flow.MutableStateFlow
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.WebResponse

/** Satu GeckoRuntime untuk seluruh proses; membuatnya dua kali melempar IllegalStateException. */
private object GeckoHost {
    private var runtime: GeckoRuntime? = null

    fun runtime(context: Context): GeckoRuntime = runtime ?: GeckoRuntime.create(
        context.applicationContext,
        GeckoRuntimeSettings.Builder()
            .contentBlocking(
                ContentBlocking.Settings.Builder()
                    .antiTracking(ContentBlocking.AntiTracking.DEFAULT)
                    .build(),
            )
            .build(),
    ).also { runtime = it }
}

/**
 * Mesin halaman berbasis GeckoView. Tahap 2: navigasi, progres, tab private, unduhan, cari,
 * tekan lama dan thumbnail. JavaScript dari aplikasi (userscript, sumber media, reader, autofill,
 * PiP) menunggu tahap 3 dan sementara tidak berjalan; simpan halaman (MHTML) tidak didukung Gecko.
 */
class GeckoController(
    override val context: Context,
    private val events: BrowserEvents,
    siteGate: SiteGate,
    private val isPrivate: Boolean,
) : PageEngine {
    private val gate = TabGate(siteGate, isPrivate)
    private val main = Handler(Looper.getMainLooper())
    private val runtime = GeckoHost.runtime(context)
    private val session = GeckoSession(
        GeckoSessionSettings.Builder().usePrivateMode(isPrivate).build(),
    )

    private var url = ""
    private var title = ""
    private var canBack = false
    private var canForward = false
    private var applied: com.udyne.browser.data.BrowsingPrefs? = null
    private var found: ((Int, Int) -> Unit)? = null
    private var shot: Bitmap? = null

    override var coversPage = false
        private set
    override val pressed = MutableStateFlow<PressTarget?>(null)
    override val media = MutableStateFlow<List<MediaResource>>(emptyList())

    private val view = GeckoView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
    }

    init {
        session.navigationDelegate = navigation()
        session.progressDelegate = progress()
        session.contentDelegate = content()
        session.open(runtime)
        view.setSession(session)
        applyBrowsing()
    }

    private fun navigation() = object : GeckoSession.NavigationDelegate {
        override fun onLocationChange(
            session: GeckoSession,
            url: String?,
            perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
            hasUserGesture: Boolean,
        ) {
            this@GeckoController.url = url.orEmpty()
            events.onPageStarted(this@GeckoController.url)
            reportHistory()
        }

        override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
            canBack = canGoBack
            reportHistory()
        }

        override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
            canForward = canGoForward
            reportHistory()
        }

        override fun onLoadRequest(
            session: GeckoSession,
            request: GeckoSession.NavigationDelegate.LoadRequest,
        ): GeckoResult<AllowOrDeny>? {
            if (refuseHttp(request.uri)) return GeckoResult.fromValue(AllowOrDeny.DENY)
            return GeckoResult.fromValue(AllowOrDeny.ALLOW)
        }

        override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession>? {
            events.openInNewTab(uri)
            return null
        }
    }

    private fun progress() = object : GeckoSession.ProgressDelegate {
        override fun onPageStart(session: GeckoSession, url: String) {
            coversPage = false
            media.value = emptyList()
            this@GeckoController.url = url
            events.onPageStarted(url)
        }

        override fun onProgressChange(session: GeckoSession, progress: Int) = events.onProgress(progress)

        override fun onPageStop(session: GeckoSession, success: Boolean) {
            events.onProgress(100)
            if (success) capture()
        }
    }

    private fun content() = object : GeckoSession.ContentDelegate {
        override fun onTitleChange(session: GeckoSession, title: String?) {
            this@GeckoController.title = title.orEmpty()
            events.onTitle(this@GeckoController.title)
        }

        override fun onContextMenu(
            session: GeckoSession,
            screenX: Int,
            screenY: Int,
            element: GeckoSession.ContentDelegate.ContextElement,
        ) {
            val link = element.linkUri
            val image = if (element.type == GeckoSession.ContentDelegate.ContextElement.TYPE_IMAGE) element.srcUri else null
            if (link != null || image != null) pressed.value = PressTarget(link, image)
        }

        override fun onExternalResponse(session: GeckoSession, response: WebResponse) =
            download(response.uri, null, response.headers["Content-Type"])

        override fun onCrash(session: GeckoSession) = events.onError(url, "Mesin halaman berhenti")
        override fun onKill(session: GeckoSession) = events.onError(url, "Mesin halaman dihentikan sistem")
    }

    private fun reportHistory() = events.onHistory(url, canBack, canForward)

    private fun refuseHttp(target: String): Boolean {
        if (!blocksHttp(target, events.isHttpAllowed())) return false
        events.onError(target, context.getString(R.string.http_blocked))
        coversPage = url.isNotEmpty() && url != target
        return true
    }

    override fun detachedView(): View = view.also { (it.parent as? ViewGroup)?.removeView(it) }

    override fun load(url: String) {
        if (UserScripts.isScriptUrl(url)) return ScriptInstaller.request(url)
        if (refuseHttp(url)) return
        coversPage = false
        applyBrowsing()
        session.loadUri(url)
    }

    override fun reload() = session.reload()
    override fun stop() = session.stop()
    override fun goBack() = if (coversPage) uncover() else session.goBack()
    override fun goForward() = session.goForward()
    override fun goHome() = session.loadUri("about:blank")

    private fun uncover() {
        coversPage = false
        events.onPageStarted(url)
        events.onTitle(title)
        events.onProgress(100)
    }

    override fun setTextZoom(percent: Int) {
        runtime.settings.fontSizeFactor = percent / 100f
    }

    override fun applyBrowsing() {
        val prefs = events.browsing()
        if (prefs == applied) return
        val first = applied == null
        applied = prefs
        val override = prefs.customAgent.takeIf { it.isNotBlank() }
        session.settings.userAgentOverride = override
        if (!first) reload()
    }

    override fun setActive(active: Boolean) {
        session.setActive(active)
        if (active) view.requestFocus()
    }

    override fun destroy() {
        view.releaseSession()
        session.close()
    }

    override fun downloadAll(urls: List<String>) {
        if (urls.isEmpty()) return
        urls.forEach { download(it, null, null) }
    }

    override fun downloadFile(url: String) = download(url, null, null)

    private fun download(target: String, disposition: String?, mime: String?) {
        if (!target.startsWith("http")) {
            context.toast(R.string.download_unsupported)
            return
        }
        val replaced = Downloads.of(context).enqueue(target, url, disposition, mime, isPrivate)
        context.toast(if (replaced) R.string.link_updated else R.string.download_started)
    }

    // JavaScript di halaman butuh WebExtension (tahap 3); hasil kosong membuat fitur itu berhenti dengan tenang.
    override fun evaluate(script: String, onResult: (String?) -> Unit) = onResult(null)

    override fun pageUrl() = url
    override fun pageTitle() = title
    override fun userAgent() = ""

    /** Gecko hanya bisa memotret secara asinkron, jadi thumbnail terakhir yang dikembalikan. */
    override fun capture(scale: Float): Bitmap? {
        view.capturePixels().accept { bitmap ->
            if (bitmap != null) {
                shot = Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true,
                )
            }
        }
        return shot
    }

    private fun capture() { capture(0.33f) }

    override fun saveArchive(path: String, onDone: (String?) -> Unit) = onDone(null)

    override fun find(query: String) {
        if (query.isEmpty()) return clearFind()
        session.finder.find(query, 0).accept { result ->
            if (result != null) found?.invoke(result.current, result.total)
        }
    }

    override fun findNext(forward: Boolean) {
        val flags = if (forward) 0 else GeckoSession.FINDER_FIND_BACKWARDS
        session.finder.find(null, flags).accept { result ->
            if (result != null) found?.invoke(result.current, result.total)
        }
    }

    override fun clearFind() = session.finder.clear()
    override fun onFound(listener: ((Int, Int) -> Unit)?) { found = listener }

    override fun postDelayed(delayMs: Long, action: () -> Unit) {
        main.postDelayed(action, delayMs)
    }
}
