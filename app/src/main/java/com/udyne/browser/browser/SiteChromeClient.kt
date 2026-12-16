package com.udyne.browser.browser

import android.Manifest
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.view.View
import android.webkit.ConsoleMessage
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebChromeClient.CustomViewCallback
import android.webkit.WebView
import android.webkit.WebViewClient
import com.udyne.browser.R
import com.udyne.browser.site.AndroidRequest
import com.udyne.browser.site.SiteGate
import com.udyne.browser.site.SitePermission
import com.udyne.browser.site.SiteRules

private const val LAYOUT_SETTLE_MS = 300L

/** Izin lokasi, kamera, mikrofon, pop-up, dan video layar penuh. */
class SiteChromeClient(
    private val web: WebController,
    private val events: BrowserEvents,
    private val gate: SiteGate,
) : WebChromeClient() {

    override fun onConsoleMessage(message: ConsoleMessage): Boolean {
        val source = "${message.sourceId()}:${message.lineNumber()}"
        events.log("konsol", "${message.messageLevel()} ${message.message()} ($source)")
        return true
    }

    override fun onProgressChanged(view: WebView, newProgress: Int) {
        events.onProgress(newProgress)
        if (newProgress < 100) return
        // Halaman pendek tidak bisa di-scroll, jadi bar dikecilkan agar isinya tidak tertutup.
        view.postDelayed(
            {
                if (!view.canScrollVertically(1) && view.scrollY == 0) events.onBarCollapsed(true)
            },
            LAYOUT_SETTLE_MS,
        )
    }

    override fun onShowCustomView(video: View, callback: CustomViewCallback) =
        web.fullscreen.enter(video, callback)

    override fun onHideCustomView() = web.fullscreen.exit()

    override fun onReceivedTitle(view: WebView, title: String) = events.onTitle(title)

    override fun onReceivedIcon(view: WebView, icon: Bitmap) = events.onIcon(icon)

    override fun onGeolocationPermissionsShowPrompt(
        origin: String,
        callback: GeolocationPermissions.Callback,
    ) {
        val host = SiteRules.hostKey(Uri.parse(origin).host.orEmpty())
        gate.request(listOf(SitePermission.LOCATION), host, origin) { allowed ->
            if (!allowed) {
                callback.invoke(origin, false, false)
                return@request
            }
            val names = listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            )
            gate.withAndroidPermissions(
                AndroidRequest(names, anyIsEnough = true) { callback.invoke(origin, it, false) },
            )
        }
    }

    override fun onPermissionRequest(request: PermissionRequest) {
        val wanted = request.resources.mapNotNull { resource ->
            when (resource) {
                PermissionRequest.RESOURCE_VIDEO_CAPTURE ->
                    Triple(resource, SitePermission.CAMERA, Manifest.permission.CAMERA)
                PermissionRequest.RESOURCE_AUDIO_CAPTURE ->
                    Triple(resource, SitePermission.MICROPHONE, Manifest.permission.RECORD_AUDIO)
                else -> null
            }
        }
        if (wanted.isEmpty()) return request.deny()
        val host = SiteRules.hostKey(request.origin.host.orEmpty())
        gate.request(wanted.map { it.second }, host, request.origin.toString()) { allowed ->
            if (!allowed) return@request request.deny()
            gate.withAndroidPermissions(
                AndroidRequest(wanted.map { it.third }, anyIsEnough = false) { granted ->
                    if (granted) request.grant(wanted.map { it.first }.toTypedArray())
                    else request.deny()
                },
            )
        }
    }

    /** Jendela baru dibuka sebagai tab; pop-up otomatis mengikuti setelan. */
    override fun onCreateWindow(
        view: WebView,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: Message,
    ): Boolean {
        val probe = WebView(view.context)
        probe.webViewClient = object : WebViewClient() {
            override fun onPageStarted(popup: WebView, url: String, favicon: Bitmap?) {
                popup.stopLoading()
                popup.post { popup.destroy() }
                if (url.startsWith("http")) openPopup(view, url, isUserGesture)
            }
        }
        (resultMsg.obj as WebView.WebViewTransport).webView = probe
        resultMsg.sendToTarget()
        return true
    }

    private fun openPopup(view: WebView, url: String, fromUser: Boolean) {
        if (fromUser) return events.openInNewTab(url)
        val host = SiteRules.hostKey(view.url?.let { Uri.parse(it).host }.orEmpty())
        gate.request(listOf(SitePermission.POPUP), host, url) { allowed ->
            if (allowed) events.openInNewTab(url) else web.context.toast(R.string.popup_blocked)
        }
    }
}
