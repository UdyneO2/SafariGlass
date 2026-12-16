package com.udyne.browser.download

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URL
import java.util.concurrent.ConcurrentLinkedDeque
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

private const val TIMEOUT_MS = 30_000
private const val MAX_REDIRECTS = 8
private const val RETRIES = 2
private const val ROUND_DELAY_MS = 500L
private val REFUSED = setOf(403, 429, 503)

class Probe(
    val total: Long,
    val ranges: Boolean,
    val etag: String?,
    val disposition: String?,
    val mime: String?,
)

/** Server menolak koneksi tambahan. */
class Refused(code: Int) : IOException("Server menolak ($code)")

/** Server mengabaikan Range, sehingga potongan tidak bisa digabung. */
class RangeIgnored : IOException("Server tidak mendukung lanjutan")

/** Unduhan satu file dengan beberapa koneksi. Semua fungsi memblokir thread pemanggil. */
class SegmentedDownload(
    private val url: String,
    private val headers: Map<String, String>,
    private val target: File,
    private val proxy: Proxy = Proxy.NO_PROXY,
) : Stoppable {
    @Volatile private var stopped = false

    override fun stop() {
        stopped = true
    }

    fun probe(): Probe {
        val connection = open("bytes=0-0", null)
        try {
            val code = connection.responseCode
            if (code != 200 && code != 206) throw IOException("HTTP $code")
            val total = if (code == 206) {
                connection.getHeaderField("Content-Range")?.substringAfter('/')?.toLongOrNull() ?: -1
            } else {
                connection.getHeaderField("Content-Length")?.toLongOrNull() ?: -1
            }
            return Probe(
                total = total,
                ranges = code == 206 && total > 0,
                etag = connection.getHeaderField("ETag"),
                disposition = connection.getHeaderField("Content-Disposition"),
                mime = connection.contentType?.substringBefore(';')?.trim(),
            )
        } finally {
            connection.disconnect()
        }
    }

    /** true bila semua potongan selesai, false bila dihentikan. */
    fun run(parts: List<Part>, etag: String?): Boolean {
        val queue = ConcurrentLinkedDeque(parts.filterNot { it.complete })
        var workers = queue.size
        while (queue.isNotEmpty() && !stopped) {
            val refused = AtomicInteger()
            val failure = AtomicReference<Throwable>()
            val running = List(minOf(workers, queue.size)) {
                thread { drain(queue, parts.size, etag, refused, failure) }
            }
            running.forEach { it.join() }
            failure.get()?.let { throw it }
            // Server membatasi koneksi: ulangi sisanya dengan pekerja lebih sedikit.
            if (refused.get() > 0) {
                if (running.size == 1) throw Refused(429)
                workers = maxOf(1, running.size - refused.get())
                if (!stopped) Thread.sleep(ROUND_DELAY_MS)
            }
        }
        return !stopped && parts.all { it.complete }
    }

    private fun drain(
        queue: ConcurrentLinkedDeque<Part>,
        count: Int,
        etag: String?,
        refused: AtomicInteger,
        failure: AtomicReference<Throwable>,
    ) {
        while (!stopped && failure.get() == null) {
            val part = queue.poll() ?: return
            try {
                fetchWithRetry(part, count, etag)
            } catch (_: Refused) {
                queue.addFirst(part)
                refused.incrementAndGet()
                return
            } catch (error: Exception) {
                failure.compareAndSet(null, error)
            }
        }
    }

    private fun fetchWithRetry(part: Part, count: Int, etag: String?) {
        var attempt = 0
        while (true) {
            try {
                return fetch(part, count, etag)
            } catch (error: Refused) {
                throw error
            } catch (error: RangeIgnored) {
                throw error
            } catch (error: IOException) {
                if (stopped) return
                if (++attempt > RETRIES) throw error
            }
        }
    }

    private fun fetch(part: Part, count: Int, etag: String?) {
        val ranged = part.end >= 0 && (count > 1 || part.done > 0)
        val range = if (ranged) "bytes=${part.start + part.done}-${part.end}" else null
        if (!ranged) part.reset()
        val connection = open(range, etag)
        try {
            val code = connection.responseCode
            if (code in REFUSED && count > 1) throw Refused(code)
            if (code != 200 && code != 206) throw IOException("HTTP $code")
            if (ranged && code == 200) {
                // Satu potongan boleh mulai ulang; banyak potongan tidak bisa.
                if (count > 1) throw RangeIgnored()
                part.reset()
            }
            save(connection, part)
        } finally {
            connection.disconnect()
        }
    }

    private fun save(connection: HttpURLConnection, part: Part) {
        RandomAccessFile(target, "rw").use { file ->
            file.seek(part.start + part.done)
            val buffer = ByteArray(32 * 1024)
            connection.inputStream.use { input ->
                while (!stopped) {
                    val left = if (part.length < 0) buffer.size.toLong() else part.length - part.done
                    if (left <= 0) break
                    val read = input.read(buffer, 0, minOf(left, buffer.size.toLong()).toInt())
                    if (read < 0) break
                    file.write(buffer, 0, read)
                    part.done += read
                }
            }
        }
        if (stopped) return
        if (part.length >= 0 && part.done < part.length) throw IOException("Koneksi terputus")
        part.finished = true
    }

    /** Pengalihan diikuti manual agar cookie tidak ikut terkirim ke host lain. */
    private fun open(range: String?, etag: String?): HttpURLConnection {
        var current = URL(url)
        repeat(MAX_REDIRECTS) {
            val connection = current.openConnection(proxy) as HttpURLConnection
            connection.instanceFollowRedirects = false
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("Accept-Encoding", "identity")
            val sameHost = current.host == URL(url).host
            headers.filterKeys { sameHost || it != "Cookie" }
                .forEach { (name, value) -> connection.setRequestProperty(name, value) }
            if (range != null) {
                connection.setRequestProperty("Range", range)
                if (etag != null && !etag.startsWith("W/")) {
                    connection.setRequestProperty("If-Range", etag)
                }
            }
            if (connection.responseCode !in 300..399) return connection
            val location = connection.getHeaderField("Location")
            connection.disconnect()
            current = URL(current, location ?: throw IOException("Pengalihan tanpa tujuan"))
        }
        throw IOException("Terlalu banyak pengalihan")
    }
}
