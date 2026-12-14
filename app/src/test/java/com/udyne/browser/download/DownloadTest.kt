package com.udyne.browser.download

import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Server HTTP mini: mendukung Range, bisa membatasi koneksi bersamaan. */
private class FakeServer(
    val body: ByteArray,
    val ranges: Boolean = true,
    val maxActive: Int = 100,
) : AutoCloseable {
    private val socket = ServerSocket(0, 64, InetAddress.getByName("127.0.0.1"))
    private val active = AtomicInteger()
    val url = "http://127.0.0.1:${socket.localPort}/file.bin"

    init {
        thread(isDaemon = true) {
            while (!socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: continue
                thread(isDaemon = true) { runCatching { client.use { serve(it) } } }
            }
        }
    }

    private fun serve(client: java.net.Socket) {
        val reader = client.getInputStream().bufferedReader()
        var range: String? = null
        while (true) {
            val line = reader.readLine() ?: return
            if (line.isEmpty()) break
            if (line.startsWith("Range:", true)) range = line.substringAfter('=').trim()
        }
        val out = client.getOutputStream()
        try {
            if (active.incrementAndGet() > maxActive) {
                out.write("HTTP/1.1 429 Too Many\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                return
            }
            Thread.sleep(50)
            var from = 0
            var to = body.size - 1
            var status = "200 OK"
            var extra = ""
            if (ranges && range != null) {
                from = range.substringBefore('-').toInt()
                to = range.substringAfter('-').toIntOrNull() ?: to
                status = "206 Partial Content"
                extra = "Content-Range: bytes $from-$to/${body.size}\r\n"
            }
            val head = "HTTP/1.1 $status\r\n${extra}Content-Length: ${to - from + 1}\r\nConnection: close\r\n\r\n"
            out.write(head.toByteArray())
            out.write(body, from, to - from + 1)
            out.flush()
        } finally {
            active.decrementAndGet()
        }
    }

    override fun close() = socket.close()
}

private val BODY = ByteArray(6 * 1024 * 1024) { (it * 31 % 251).toByte() }

private fun download(server: FakeServer, parts: Int): Pair<ByteArray, List<Part>> {
    val file = File.createTempFile("unduh", ".part")
    try {
        val job = SegmentedDownload(server.url, emptyMap(), file)
        val probe = job.probe()
        val plan = planParts(probe.total, parts, probe.ranges)
        assertTrue(job.run(plan, probe.etag))
        return file.readBytes() to plan
    } finally {
        file.delete()
    }
}

class DownloadTest {
    @Test
    fun folderLabelShowsPathWithoutVolume(): Unit {
        assertEquals("Download/Film", folderLabel("primary:Download/Film"))
        assertEquals("1A2B-3C4D", folderLabel("1A2B-3C4D:"))
    }

    @Test
    fun activeLimitIsClamped(): Unit {
        assertEquals(1, clampActive(0))
        assertEquals(5, clampActive(9))
        assertEquals(3, clampActive(DEFAULT_ACTIVE))
    }

    @Test fun splitCoversWholeFile() {
        val parts = planParts(10_000_003, 8, true)
        assertEquals(8, parts.size)
        assertEquals(10_000_003L, parts.sumOf { it.length })
        parts.zipWithNext { a, b -> assertEquals(a.end + 1, b.start) }
    }

    @Test fun smallOrUnrangedFilesAreNotSplit() {
        assertEquals(1, planParts(1024, 8, true).size)
        assertEquals(1, planParts(50_000_000, 8, false).size)
        assertEquals(25, planParts(500_000_000, 99, true).size)
    }

    @Test fun multipartDownloadMatchesSource(): Unit = FakeServer(BODY).use {
        val (bytes, parts) = download(it, 8)
        assertEquals(8, parts.size)
        assertArrayEquals(BODY, bytes)
    }

    @Test fun refusingServerIsRetriedWithFewerConnections(): Unit = FakeServer(BODY, maxActive = 2).use {
        assertArrayEquals(BODY, download(it, 8).first)
    }

    @Test fun serverWithoutRangeUsesOneConnection(): Unit = FakeServer(BODY, ranges = false).use {
        val (bytes, parts) = download(it, 8)
        assertEquals(1, parts.size)
        assertArrayEquals(BODY, bytes)
    }

    @Test fun resumeContinuesFromSavedProgress(): Unit = FakeServer(BODY).use { server ->
        val file = File.createTempFile("lanjut", ".part")
        val parts = planParts(BODY.size.toLong(), 4, true)
        file.writeBytes(BODY.copyOf(1000))
        parts[0].done = 1000
        assertTrue(SegmentedDownload(server.url, emptyMap(), file).run(parts, null))
        assertArrayEquals(BODY, file.readBytes())
        file.delete()
    }

    @Test fun savedRecordsComeBackPaused() {
        val item = DownloadItem(7, "https://a.test/f", "", "f.zip", "application/zip",
            DownloadState.RUNNING, total = 100, done = 40)
        val part = Part(0, 99).also { it.done = 40 }
        val back = DownloadCodec.decode(DownloadCodec.encode(listOf(DownloadRecord(item, listOf(part), "e")))).single()
        assertEquals(item.copy(state = DownloadState.PAUSED), back.item)
        assertEquals(40L, back.parts.single().done)
    }

    @Test fun batchFilterAndNames() {
        assertTrue(isDownloadable("https://a.test/x/buku.PDF?v=1"))
        assertFalse(isDownloadable("https://a.test/artikel"))
        assertFalse(isDownloadable("https://a.zip"))
        assertFalse(isDownloadable("javascript:void(0).pdf"))
        assertEquals("_etc_passwd", safeFileName("../etc/passwd"))
        assertFalse('/' in safeFileName("a/b.txt"))
    }
}
