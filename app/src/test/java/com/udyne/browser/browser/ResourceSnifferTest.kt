package com.udyne.browser.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResourceSnifferTest {
    @Test
    fun classifiesByExtensionIgnoringQuery() {
        assertEquals(MediaKind.VIDEO, ResourceSniffer.classify("https://a.test/v/Film.MP4?x=1"))
        assertEquals(MediaKind.AUDIO, ResourceSniffer.classify("https://a.test/lagu.mp3#t"))
        assertEquals(MediaKind.STREAM, ResourceSniffer.classify("https://a.test/hls/index.m3u8"))
        assertNull(ResourceSniffer.classify("https://a.test/seg1.ts"))
        assertNull(ResourceSniffer.classify("https://a.test/page"))
        assertNull(ResourceSniffer.classify("blob:https://a.test/x.mp4"))
    }

    @Test
    fun addSkipsDuplicatesAndNonMedia() {
        val one = ResourceSniffer.add(emptyList(), "https://a.test/a.mp4")
        assertEquals(1, one.size)
        assertTrue(one === ResourceSniffer.add(one, "https://a.test/a.mp4"))
        assertTrue(one === ResourceSniffer.add(one, "https://a.test/style.css"))
    }

    @Test
    fun addStopsAtLimit() {
        var list = emptyList<MediaResource>()
        repeat(ResourceSniffer.MAX + 5) { list = ResourceSniffer.add(list, "https://a.test/$it.mp4") }
        assertEquals(ResourceSniffer.MAX, list.size)
    }

    @Test
    fun nameIsDecodedFileName() {
        assertEquals("film baru.mp4", MediaResource("https://a.test/x/film%20baru.mp4?t=1", MediaKind.VIDEO).name)
    }
}
