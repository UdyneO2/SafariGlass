package com.udyne.browser.download

import java.io.IOException
import java.net.URI

class HlsKey(val uri: String, val iv: String?)

class HlsSegment(val url: String, val key: HlsKey?, val sequence: Long)

/** Hasil baca satu berkas .m3u8: daftar varian (playlist induk) atau daftar segmen. */
class HlsPlaylist(
    val variants: List<Pair<String, Long>>,
    val segments: List<HlsSegment>,
    val init: String?,
)

/** Pembaca playlist HLS tanpa Android agar bisa diuji. */
object Hls {
    private val ATTRIBUTE = Regex("""([A-Z0-9-]+)=("[^"]*"|[^,]*)""")

    fun isPlaylistUrl(url: String): Boolean {
        if (!url.startsWith("http")) return false
        return url.substringBefore('#').substringBefore('?').lowercase().endsWith(".m3u8")
    }

    private fun attributes(line: String): Map<String, String> =
        ATTRIBUTE.findAll(line.substringAfter(':')).associate {
            it.groupValues[1] to it.groupValues[2].trim('"')
        }

    private fun resolve(base: String, ref: String): String = URI(base).resolve(ref.trim()).toString()

    /** Lempar [IOException] untuk enkripsi yang belum didukung. */
    fun parse(text: String, base: String): HlsPlaylist {
        val variants = mutableListOf<Pair<String, Long>>()
        val segments = mutableListOf<HlsSegment>()
        var init: String? = null
        var key: HlsKey? = null
        var sequence = 0L
        var pendingBandwidth: Long? = null
        var expectSegment = false
        for (raw in text.lines()) {
            val line = raw.trim()
            when {
                line.startsWith("#EXT-X-MEDIA-SEQUENCE") ->
                    sequence = line.substringAfter(':').trim().toLongOrNull() ?: 0
                line.startsWith("#EXT-X-STREAM-INF") ->
                    pendingBandwidth = attributes(line)["BANDWIDTH"]?.toLongOrNull() ?: 0
                line.startsWith("#EXT-X-MAP") ->
                    init = attributes(line)["URI"]?.let { resolve(base, it) }
                line.startsWith("#EXT-X-KEY") -> {
                    val values = attributes(line)
                    key = when (val method = values["METHOD"]) {
                        "NONE", null -> null
                        "AES-128" -> HlsKey(
                            resolve(base, values["URI"] ?: throw IOException("Kunci tanpa alamat")),
                            values["IV"],
                        )
                        else -> throw IOException("Enkripsi $method belum didukung")
                    }
                }
                line.startsWith("#EXTINF") -> expectSegment = true
                line.isEmpty() || line.startsWith("#") -> Unit
                pendingBandwidth != null -> {
                    variants += resolve(base, line) to pendingBandwidth
                    pendingBandwidth = null
                }
                expectSegment -> {
                    segments += HlsSegment(resolve(base, line), key, sequence + segments.size)
                    expectSegment = false
                }
            }
        }
        return HlsPlaylist(variants, segments, init)
    }

    /** IV 16 byte: nilai heksadesimal dari playlist, atau nomor urut segmen bila tidak ada. */
    fun iv(key: HlsKey, sequence: Long): ByteArray {
        val bytes = ByteArray(16)
        val hex = key.iv?.removePrefix("0x")?.removePrefix("0X")
        if (hex != null) {
            val padded = hex.padStart(32, '0').takeLast(32)
            for (i in 0 until 16) bytes[i] = padded.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        } else {
            for (i in 0 until 8) bytes[15 - i] = (sequence shr (8 * i)).toByte()
        }
        return bytes
    }

    /** Nama berkas hasil: ekstensi .m3u8 diganti .mp4 (segmen fMP4) atau .ts. */
    fun outputName(name: String, fragmented: Boolean): String =
        name.removeSuffix(".m3u8").removeSuffix(".M3U8") + if (fragmented) ".mp4" else ".ts"
}
