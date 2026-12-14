package com.udyne.browser.history

import org.junit.Assert.assertEquals
import org.junit.Test

private val day: (Long) -> Long = { it / 1000 }

class HistoryTest {
    private fun visit(time: Long, url: String, title: String = "") = HistoryEntry(time, url, title)

    @Test fun sameDayRevisitMovesToTopAndKeepsTitle() {
        var list = History.add(emptyList(), visit(1, "https://a.test", "A"), day)
        list = History.add(list, visit(2, "https://b.test"), day)
        list = History.add(list, visit(3, "https://a.test"), day)
        assertEquals(listOf(visit(3, "https://a.test", "A"), visit(2, "https://b.test")), list)
    }

    @Test fun otherDayIsKeptSeparately() {
        val list = History.add(listOf(visit(1, "https://a.test")), visit(5000, "https://a.test"), day)
        assertEquals(2, list.size)
    }

    @Test fun oldEntriesAreDropped() {
        val old = listOf(visit(1, "https://a.test"))
        val list = History.add(old, visit(RETENTION_MS + 100, "https://b.test"), day)
        assertEquals(1, list.size)
    }

    @Test fun nonWebAddressesAreIgnored() =
        assertEquals(emptyList<HistoryEntry>(), History.add(emptyList(), visit(1, "about:blank"), day))

    @Test fun searchAndCodec() {
        val list = listOf(visit(2, "https://a.test", "Resep Soto"), visit(1, "https://b.test", "Berita"))
        assertEquals(listOf(list[0]), History.search(list, "soto"))
        assertEquals(list, History.decode(History.encode(list)))
    }
}
