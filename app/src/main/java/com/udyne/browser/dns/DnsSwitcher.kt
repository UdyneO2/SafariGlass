package com.udyne.browser.dns

import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.Executor

/** ProxyController berlaku untuk seluruh proses, jadi pengelolanya satu. */
object DnsSwitcher {
    private var proxy: LocalDnsProxy? = null
    private val direct = Executor { it.run() }

    val supported: Boolean
        get() = WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)

    /** Untuk unduhan di luar WebView (ikon), agar memakai DNS yang sama. */
    val javaProxy: Proxy
        get() = proxy?.let {
            Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", it.port))
        } ?: Proxy.NO_PROXY

    fun apply(choice: DnsChoice, onReady: () -> Unit = {}) {
        if (!supported) return onReady()
        val previous = proxy
        val endpoint = choice.endpoint
        if (endpoint == null) {
            proxy = null
            ProxyController.getInstance().clearProxyOverride(direct) {
                previous?.close()
                onReady()
            }
            return
        }
        val next = LocalDnsProxy(DohResolver(endpoint)::resolve).also { it.start() }
        proxy = next
        val config = ProxyConfig.Builder().addProxyRule("127.0.0.1:${next.port}").build()
        ProxyController.getInstance().setProxyOverride(config, direct) {
            previous?.close()
            onReady()
        }
    }
}
