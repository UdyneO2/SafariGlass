package com.udyneos.safari.engine

import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import com.udyneos.safari.data.BrowserSettings
import okhttp3.Request
import java.io.ByteArrayInputStream

data class DetectedMedia(
    val url: String,
    val title: String,
    val type: String
)

class WebInterceptor(
    private val settingsProvider: () -> BrowserSettings,
    private val onTrackerBlocked: (String) -> Unit,
    private val onMediaDetected: (DetectedMedia) -> Unit
) {
    private val blockedHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "google-analytics.com",
        "googletagmanager.com",
        "adnxs.com",
        "adsrvr.org",
        "taboola.com",
        "outbrain.com",
        "scorecardresearch.com",
        "criteo.com",
        "pubmatic.com",
        "rubiconproject.com",
        "facebook.net"
    )

    private val mediaExtensions = listOf(".m3u8", ".mp4", ".mpd", ".webm", ".m4a", ".mp3")

    fun intercept(request: WebResourceRequest, pageHost: String?): WebResourceResponse? {
        val uri = request.url ?: return null
        val host = uri.host?.lowercase() ?: return null
        val urlString = uri.toString()
        val settings = settingsProvider()

        // 1. Sniff streaming media URLs
        if (settings.autoCaptureMedia && isMediaUrl(urlString)) {
            val ext = mediaExtensions.firstOrNull { urlString.lowercase().contains(it) } ?: "stream"
            val name = uri.lastPathSegment?.takeIf { it.isNotBlank() } ?: "captured_media$ext"
            onMediaDetected(
                DetectedMedia(
                    url = urlString,
                    title = name,
                    type = ext.removePrefix(".").uppercase()
                )
            )
        }

        // 2. Adblock & Tracker filter (respects whitelist)
        if (settings.adblockEnabled && !isWhitelisted(pageHost, settings)) {
            if (isBlockedDomain(host)) {
                onTrackerBlocked(host)
                return WebResourceResponse(
                    "text/plain",
                    "UTF-8",
                    204,
                    "No Content",
                    emptyMap(),
                    ByteArrayInputStream(ByteArray(0))
                )
            }
        }

        // 3. Only intercept GET main-frame requests when Custom DoH is explicitly configured,
        //    preserving WebView CookieManager synchronization so logins & OAuth stay intact.
        if (request.isForMainFrame &&
            request.method.equals("GET", ignoreCase = true) &&
            settings.dohProvider.name == "CUSTOM" &&
            settings.customDohUrl.isNotBlank() &&
            uri.scheme?.startsWith("http") == true
        ) {
            return runCatching {
                val cookieManager = CookieManager.getInstance()
                val cookieHeader = cookieManager.getCookie(urlString)
                val reqBuilder = Request.Builder()
                    .url(urlString)
                    .header("User-Agent", request.requestHeaders["User-Agent"] ?: "Mozilla/5.0")
                if (!cookieHeader.isNullOrBlank()) {
                    reqBuilder.header("Cookie", cookieHeader)
                }
                val response = DohResolver.clientFor(settings).newCall(reqBuilder.build()).execute()
                val setCookies = response.headers("Set-Cookie")
                if (setCookies.isNotEmpty()) {
                    setCookies.forEach { sc -> cookieManager.setCookie(urlString, sc) }
                    cookieManager.flush()
                }
                val body = response.body ?: return null
                val contentType = response.header("Content-Type") ?: "text/html; charset=utf-8"
                val mime = contentType.substringBefore(";").trim()
                val encoding = contentType.substringAfter("charset=", "utf-8").trim()
                WebResourceResponse(mime, encoding, body.byteStream())
            }.getOrNull()
        }

        return null
    }

    fun isSiteWhitelisted(pageHost: String?, settings: BrowserSettings): Boolean {
        return isWhitelisted(pageHost, settings)
    }

    private fun isBlockedDomain(host: String): Boolean {
        return blockedHosts.any { blocked -> host == blocked || host.endsWith(".$blocked") }
    }

    private fun isWhitelisted(pageHost: String?, settings: BrowserSettings): Boolean {
        if (pageHost.isNullOrBlank()) return false
        val cleanPage = pageHost.lowercase()
        val list = settings.whitelistCsv.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        return list.any { cleanPage == it || cleanPage.endsWith(".$it") }
    }

    private fun isMediaUrl(url: String): Boolean {
        val lower = url.lowercase().substringBefore("?")
        return mediaExtensions.any { lower.endsWith(it) }
    }
}

object UserScriptBank {
    const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15"

    const val READER_EXTRACTOR_JS = """
        (function() {
            var title = document.title || 'Article';
            var root = document.querySelector('article') || document.querySelector('main') || document.body;
            var paras = Array.from(root.querySelectorAll('p, h1, h2, h3, li'))
                .map(function(el) { return el.innerText.trim(); })
                .filter(function(t) { return t.length > 25; });
            return JSON.stringify({
                title: title,
                content: paras.join('\n\n')
            });
        })();
    """

    const val FORCE_DARK_JS = """
        (function() {
            if (document.getElementById('__safari_force_dark')) return;
            var st = document.createElement('style');
            st.id = '__safari_force_dark';
            st.innerHTML = 'html, body { background: #111216 !important; color: #e6e6eb !important; } img, video { filter: brightness(0.9); }';
            document.head.appendChild(st);
        })();
    """

    const val ANTI_ADBLOCK_BYPASS_JS = """
        (function() {
            window.canRunAds = true;
            window.isAdBlockActive = false;
        })();
    """
}
