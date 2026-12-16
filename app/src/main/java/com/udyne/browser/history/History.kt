package com.udyne.browser.history

const val RETENTION_MS = 90L * 24 * 60 * 60 * 1000
private const val MAX_ENTRIES = 3_000

data class HistoryEntry(val time: Long, val url: String, val title: String)

/** Aturan history tanpa Android agar bisa diuji. Urutan selalu terbaru dulu. */
object History {
    /** Kunjungan ulang di hari yang sama dipindah ke atas, bukan digandakan. */
    fun add(list: List<HistoryEntry>, entry: HistoryEntry, dayOf: (Long) -> Long): List<HistoryEntry> {
        if (!entry.url.startsWith("http")) return list
        val day = dayOf(entry.time)
        val old = list.firstOrNull { it.url == entry.url && dayOf(it.time) == day }
        val title = entry.title.ifBlank { old?.title.orEmpty() }
        val kept = list.filter { it !== old && entry.time - it.time <= RETENTION_MS }
        return (listOf(entry.copy(title = title)) + kept).take(MAX_ENTRIES)
    }

    fun search(list: List<HistoryEntry>, query: String): List<HistoryEntry> =
        if (query.isBlank()) list
        else list.filter { it.url.contains(query, true) || it.title.contains(query, true) }

    fun encode(list: List<HistoryEntry>): String = list.joinToString("\n") {
        "${it.time}\t${clean(it.url)}\t${clean(it.title)}"
    }

    fun decode(text: String): List<HistoryEntry> = text.lines().mapNotNull { line ->
        val columns = line.split('\t')
        val time = columns[0].toLongOrNull()
        if (columns.size != 3 || time == null) null else HistoryEntry(time, columns[1], columns[2])
    }

    private fun clean(value: String) = value.replace('\t', ' ').replace('\n', ' ')
}
