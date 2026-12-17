package com.udyne.browser.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HlsTest {
    private val base = "https://cdn.test/v/index.m3u8?t=1"

    @Test
    fun recognisesPlaylistUrls() {
        assertTrue(Hls.isPlaylistUrl("https://a.test/x/Master.M3U8?token=1#t"))
        assertFalse(Hls.isPlaylistUrl("https://a.test/x.mp4"))
        assertFalse(Hls.isPlaylistUrl("blob:https://a.test/x.m3u8"))
    }

    @Test
    fun masterListsVariantsWithBandwidth() {
        val text = "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=800000,RESOLUTION=640x360\nlow/p.m3u8\n" +
            "#EXT-X-STREAM-INF:BANDWIDTH=2400000\n/hi/p.m3u8\n"
        val playlist = Hls.parse(text, base)
        assertEquals(
            listOf("https://cdn.test/v/low/p.m3u8" to 800000L, "https://cdn.test/hi/p.m3u8" to 2400000L),
            playlist.variants,
        )
        assertTrue(playlist.segments.isEmpty())
    }

    @Test
    fun mediaPlaylistResolvesSegmentsAndSequence() {
        val text = "#EXTM3U\n#EXT-X-MEDIA-SEQUENCE:7\n#EXT-X-MAP:URI=\"init.mp4\"\n" +
            "#EXTINF:4,\na.m4s\n#EXTINF:4,\nhttps://other.test/b.m4s\n#EXT-X-ENDLIST\n"
        val playlist = Hls.parse(text, base)
        assertEquals("https://cdn.test/v/init.mp4", playlist.init)
        assertEquals(
            listOf("https://cdn.test/v/a.m4s", "https://other.test/b.m4s"),
            playlist.segments.map { it.url },
        )
        assertEquals(listOf(7L, 8L), playlist.segments.map { it.sequence })
    }

    @Test
    fun keyAppliesToFollowingSegmentsUntilNone() {
        val text = "#EXTM3U\n#EXT-X-KEY:METHOD=AES-128,URI=\"k.bin\",IV=0x01\n#EXTINF:4,\na.ts\n" +
            "#EXT-X-KEY:METHOD=NONE\n#EXTINF:4,\nb.ts\n"
        val segments = Hls.parse(text, base).segments
        assertEquals("https://cdn.test/v/k.bin", segments[0].key?.uri)
        assertNull(segments[1].key)
    }

    @Test
    fun sampleAesIsRejected() {
        try {
            Hls.parse("#EXTM3U\n#EXT-X-KEY:METHOD=SAMPLE-AES,URI=\"k\"\n#EXTINF:4,\na.ts\n", base)
            throw AssertionError("harus ditolak")
        } catch (_: java.io.IOException) {
        }
    }

    @Test
    fun ivComesFromAttributeOrSequence() {
        val withIv = Hls.iv(HlsKey("k", "0x0A"), 5)
        assertEquals(10, withIv[15].toInt())
        assertEquals(16, withIv.size)
        val bySequence = Hls.iv(HlsKey("k", null), 258)
        assertEquals(1, bySequence[14].toInt())
        assertEquals(2, bySequence[15].toInt())
    }

    @Test
    fun outputNameReplacesExtension() {
        assertEquals("film.ts", Hls.outputName("film.m3u8", false))
        assertEquals("film.mp4", Hls.outputName("film.m3u8", true))
    }

    @Test
    fun codecKeepsResumableFlagAndReadsOldLines() {
        val item = DownloadItem(1, "https://a.test/f", "", "f.zip", "", DownloadState.PAUSED, resumable = false)
        val back = DownloadCodec.decode(DownloadCodec.encode(listOf(DownloadRecord(item, emptyList(), "")))).single()
        assertEquals(false, back.item.resumable)
        val old = listOf("2", "PAUSED", "10", "5", "https://a.test/o", "", "o.zip", "", "", "", "")
            .joinToString("\t")
        assertNull(DownloadCodec.decode(old).single().item.resumable)
    }
}
