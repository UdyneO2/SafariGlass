package com.udyneos.safari.engine

import com.udyneos.safari.data.BrowserSettings
import com.udyneos.safari.data.DohProvider
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps
import java.net.InetAddress
import java.util.concurrent.TimeUnit

object DohResolver {
    @Volatile
    private var cachedClient: OkHttpClient? = null
    @Volatile
    private var cachedEndpoint: String = ""

    fun clientFor(settings: BrowserSettings): OkHttpClient {
        val targetUrl = if (settings.dohProvider == DohProvider.CUSTOM) {
            settings.customDohUrl.trim().ifEmpty { DohProvider.CLOUDFLARE.url }
        } else {
            settings.dohProvider.url
        }

        cachedClient?.let {
            if (cachedEndpoint == targetUrl) return it
        }

        val parsed = targetUrl.toHttpUrlOrNull() ?: DohProvider.CLOUDFLARE.url.toHttpUrlOrNull()!!
        val bootstrapClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        val bootstrapAddresses = settings.dohProvider.bootstrapIps.mapNotNull {
            runCatching { InetAddress.getByName(it) }.getOrNull()
        }

        val doh = DnsOverHttps.Builder()
            .client(bootstrapClient)
            .url(parsed)
            .bootstrapDnsHosts(bootstrapAddresses)
            .build()

        val newClient = bootstrapClient.newBuilder()
            .dns(doh)
            .build()

        cachedEndpoint = targetUrl
        cachedClient = newClient
        return newClient
    }
}
