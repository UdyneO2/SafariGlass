package com.udyne.browser.dns

import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.Proxy
import java.net.URL
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap

private val IP_LITERAL = Regex("""^(\d{1,3}(\.\d{1,3}){3}|[0-9a-fA-F:]*:[0-9a-fA-F:.]*)$""")

/** Resolver DNS over HTTPS dengan cache sesuai TTL. Tidak jatuh ke DNS sistem. */
class DohResolver(private val exchange: (ByteArray) -> ByteArray) {
    private class Entry(val addresses: List<InetAddress>, val expiresAt: Long)

    private val cache = ConcurrentHashMap<String, Entry>()

    constructor(endpoint: String) : this({ query -> post(endpoint, query) })

    fun resolve(host: String): List<InetAddress> {
        if (IP_LITERAL.matches(host)) return listOf(InetAddress.getByName(host))
        val now = System.currentTimeMillis()
        cache[host]?.let { if (it.expiresAt > now) return it.addresses }
        val answers = lookup(host, TYPE_A).ifEmpty { lookup(host, TYPE_AAAA) }
        if (answers.isEmpty()) throw UnknownHostException(host)
        val ttl = answers.minOf { it.ttlSeconds }.coerceIn(30, 3600)
        val addresses = answers.map { it.address }
        cache[host] = Entry(addresses, now + ttl * 1000)
        return addresses
    }

    private fun lookup(host: String, type: Int) =
        DnsMessage.answers(exchange(DnsMessage.query(host, type)))

    private companion object {
        fun post(endpoint: String, query: ByteArray): ByteArray {
            val connection = URL(endpoint).openConnection(Proxy.NO_PROXY) as HttpURLConnection
            return try {
                connection.connectTimeout = 5_000
                connection.readTimeout = 5_000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/dns-message")
                connection.setRequestProperty("Accept", "application/dns-message")
                connection.outputStream.use { it.write(query) }
                if (connection.responseCode != 200) throw IOException("Server DNS menolak")
                connection.inputStream.use { it.readBytes() }
            } finally {
                connection.disconnect()
            }
        }
    }
}
