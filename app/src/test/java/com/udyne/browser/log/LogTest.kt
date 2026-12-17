package com.udyne.browser.log

import org.junit.Assert.assertEquals
import org.junit.Test

class LogTest {
    @Test
    fun bufferKeepsNewestFirstAndDropsOldest() {
        var list = emptyList<LogEntry>()
        repeat(5) { list = LogRules.add(list, LogEntry(it.toLong(), "nav", "$it"), max = 3) }
        assertEquals(listOf("4", "3", "2"), list.map { it.message })
    }

    @Test
    fun queryStringsAndLongTextAreNotKept() {
        assertEquals("buka https://a.com/p?… selesai", LogRules.clean("buka https://a.com/p?token=rahasia selesai"))
        assertEquals("https://a.com/#…", LogRules.clean("https://a.com/#access_token=abc"))
        assertEquals(1000, LogRules.clean("x".repeat(5000)).length)
    }
}
