package com.udyne.browser.download

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URL
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val HLS_TIMEOUT_MS = 30_000
private const val HLS_RETRIES = 3
private const val HLS_MAX_PLAYLIST = 2_000_000

/** Hal yang bisa dihentikan oleh daftar unduhan. */
interface Stoppable {
    fun stop()
}

/**
 * Unduhan HLS: segmen diambil satu per satu lalu disambung ke satu berkas. [Part.done] menghitung
 * segmen yang sudah selesai, sehingga jeda dan lanjut bekerja per segmen.
 */
class HlsDownload(
    private val url: String,
    private val headers: Map<String, String>,
    private val target: File,
    private val proxy: Proxy = Proxy.NO_PROXY,
) : Stoppable {
    @Volatile private var stopped = false

    override fun stop() {
        stopped = true
    }

    /** Playlist induk dipersempit ke varian dengan bitrate tertinggi. */
    fun load(): HlsPlaylist {
        var address = url
        repeat(3) {
            val playlist = Hls.parse(String(fetch(address, HLS_MAX_PLAYLIST), Charsets.UTF_8), address)
            if (playlist.segments.isNotEmpty()) return playlist
            address = playlist.variants.maxByOrNull { it.second }?.first
                ?: throw IOException("Playlist kosong")
        }
        throw IOException("Playlist bersarang terlalu dalam")
    }

    /** true bila semua segmen selesai, false bila dihentikan. */
    fun run(playlist: HlsPlaylist, part: Part): Boolean {
        val keys = HashMap<String, ByteArray>()
        if (part.done == 0L) {
            target.delete()
            playlist.init?.let { target.appendBytes(fetch(it, Int.MAX_VALUE)) }
        }
        for (index in part.done.toInt() until playlist.segments.size) {
            if (stopped) return false
            val segment = playlist.segments[index]
            var bytes = fetch(segment.url, Int.MAX_VALUE)
            segment.key?.let { key ->
                val secret = keys.getOrPut(key.uri) { fetch(key.uri, 64) }
                val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    SecretKeySpec(secret, "AES"),
                    IvParameterSpec(Hls.iv(key, segment.sequence)),
                )
                bytes = cipher.doFinal(bytes)
            }
            if (stopped) return false
            target.appendBytes(bytes)
            part.done = index + 1L
        }
        part.finished = true
        return true
    }

    private fun fetch(address: String, limit: Int): ByteArray {
        var last: IOException? = null
        repeat(HLS_RETRIES) {
            if (stopped) throw IOException("Dihentikan")
            try {
                return read(address, limit)
            } catch (error: IOException) {
                last = error
            }
        }
        throw last ?: IOException("Gagal mengambil $address")
    }

    private fun read(address: String, limit: Int): ByteArray {
        var current = URL(address)
        repeat(8) {
            val connection = current.openConnection(proxy) as HttpURLConnection
            connection.instanceFollowRedirects = false
            connection.connectTimeout = HLS_TIMEOUT_MS
            connection.readTimeout = HLS_TIMEOUT_MS
            val sameHost = current.host == URL(url).host
            headers.filterKeys { sameHost || it != "Cookie" }
                .forEach { (name, value) -> connection.setRequestProperty(name, value) }
            try {
                val code = connection.responseCode
                if (code in 300..399) {
                    val location = connection.getHeaderField("Location")
                        ?: throw IOException("Pengalihan tanpa tujuan")
                    current = URL(current, location)
                } else {
                    if (code != 200) throw IOException("HTTP $code")
                    val bytes = connection.inputStream.use { it.readBytes() }
                    if (bytes.size > limit) throw IOException("Berkas terlalu besar")
                    return bytes
                }
            } finally {
                connection.disconnect()
            }
        }
        throw IOException("Terlalu banyak pengalihan")
    }
}
