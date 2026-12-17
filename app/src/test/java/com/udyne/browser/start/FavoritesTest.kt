package com.udyne.browser.start

import org.junit.Assert.assertEquals
import org.junit.Test

class FavoritesTest {
    @Test
    fun customIconsSurviveEncodingAndOldDataStillLoads() {
        val list = listOf(Favorite("Satu", "https://a.test", "t:🔥"), Favorite("Dua", "https://b.test"))
        assertEquals(list, FavoritesCodec.decode(FavoritesCodec.encode(list)))
        assertEquals(
            listOf(Favorite("Lama", "https://c.test")),
            FavoritesCodec.decode("https://c.test\tLama"),
        )
    }

    @Test
    fun iconTextIsShortAndNeverHalfAnEmoji() {
        assertEquals("AB", iconText("  ABCD "))
        assertEquals("🔥🔥", iconText("🔥🔥🔥"))
    }

    @Test
    fun favoritesSurviveEncoding() {
        val list = listOf(Favorite("Satu", "https://a.test"), Favorite("Dua", "https://b.test"))
        assertEquals(list, FavoritesCodec.decode(FavoritesCodec.encode(list)))
    }

    @Test
    fun touchIconComesFirstAndSvgIsSkipped() {
        val html = """<link rel="icon" href="/f.png"><link rel="icon" href="/f.svg">
            <link href="t.png" rel="apple-touch-icon">"""
        assertEquals(
            listOf("https://a.test/t.png", "https://a.test/f.png"),
            IconLinks.parse(html, "https://a.test/"),
        )
    }
}
