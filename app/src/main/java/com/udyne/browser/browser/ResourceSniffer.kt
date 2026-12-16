package com.udyne.browser.browser

import java.net.URLDecoder

enum class MediaKind { VIDEO, AUDIO, STREAM }

class MediaResource(val url: String, val kind: MediaKind) {
    /** Nama berkas dari alamat; bila kosong dipakai nama host. */
    val name: String
        get() {
            val path = url.substringBefore('#').substringBefore('?').substringAfter("://")
            val last = path.substringAfterLast('/').ifEmpty { path.substringBefore('/') }
            return runCatching { URLDecoder.decode(last, "UTF-8") }.getOrDefault(last)
        }
}

/** Mengenali alamat video dan audio dari permintaan jaringan halaman. Tanpa Android agar bisa diuji. */
object ResourceSniffer {
    const val MAX = 60

    private val VIDEO = setOf("mp4", "webm", "mkv", "mov", "m4v", "3gp", "flv", "avi")
    private val AUDIO = setOf("mp3", "m4a", "aac", "ogg", "oga", "opus", "wav", "flac")
    private val STREAM = setOf("m3u8", "mpd")

    fun classify(url: String): MediaKind? {
        if (!url.startsWith("http")) return null
        val path = url.substringBefore('#').substringBefore('?')
        val file = path.substringAfterLast('/')
        if (!file.contains('.')) return null
        return when (file.substringAfterLast('.').lowercase()) {
            in VIDEO -> MediaKind.VIDEO
            in AUDIO -> MediaKind.AUDIO
            in STREAM -> MediaKind.STREAM
            else -> null
        }
    }

    /** Daftar baru dengan [url] ditambahkan, atau daftar yang sama bila bukan media atau sudah ada. */
    fun add(list: List<MediaResource>, url: String): List<MediaResource> {
        val kind = classify(url) ?: return list
        if (list.any { it.url == url } || list.size >= MAX) return list
        return list + MediaResource(url, kind)
    }
}
