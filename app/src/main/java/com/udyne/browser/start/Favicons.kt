package com.udyne.browser.start

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.udyne.browser.dns.DnsSwitcher
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MAX_BYTES = 512 * 1024

/** Ikon diambil langsung dari situsnya (tanpa layanan pihak ketiga), lalu di-cache. */
object Favicons {
    private val memory = LruCache<String, Bitmap>(64)

    suspend fun load(context: Context, pageUrl: String): Bitmap? = withContext(Dispatchers.IO) {
        val host = runCatching { URI(pageUrl).host }.getOrNull() ?: return@withContext null
        memory.get(host) ?: runCatching {
            val file = File(context.cacheDir, "icons/$host.png")
            val bitmap = BitmapFactory.decodeFile(file.path) ?: download(host)?.also {
                file.parentFile?.mkdirs()
                file.outputStream().use { out -> it.compress(Bitmap.CompressFormat.PNG, 100, out) }
            }
            bitmap?.also { memory.put(host, it) }
        }.getOrNull()
    }

    private fun download(host: String): Bitmap? {
        val root = "https://$host"
        image("$root/apple-touch-icon.png")?.let { return it }
        val html = fetch("$root/")?.toString(Charsets.UTF_8).orEmpty()
        return (IconLinks.parse(html, "$root/") + "$root/favicon.ico")
            .firstNotNullOfOrNull(::image)
    }

    private fun image(url: String): Bitmap? {
        val bytes = fetch(url) ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val options = BitmapFactory.Options().apply {
            inSampleSize = (maxOf(bounds.outWidth, bounds.outHeight) / 192).coerceAtLeast(1)
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    private fun fetch(url: String): ByteArray? = runCatching {
        val connection = URL(url).openConnection(DnsSwitcher.javaProxy) as HttpURLConnection
        try {
            connection.connectTimeout = 5_000
            connection.readTimeout = 5_000
            if (connection.responseCode != 200) null
            else connection.inputStream.use { it.readUpTo(MAX_BYTES) }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun InputStream.readUpTo(limit: Int): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        while (output.size() < limit) {
            val read = read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }
}
