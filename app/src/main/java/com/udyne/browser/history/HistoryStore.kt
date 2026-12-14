package com.udyne.browser.history

import android.content.Context
import java.io.File
import java.util.TimeZone
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val DAY_MS = 24L * 60 * 60 * 1000

/** Nomor hari menurut zona waktu HP. */
fun localDay(time: Long): Long = (time + TimeZone.getDefault().getOffset(time)) / DAY_MS

/** Disimpan di file lokal; semua perubahan berurutan di satu thread. */
class HistoryStore private constructor(private val file: File) {
    private val worker = Executors.newSingleThreadExecutor()
    private val mutableEntries = MutableStateFlow(emptyList<HistoryEntry>())
    val entries = mutableEntries.asStateFlow()

    init {
        worker.execute {
            val text = runCatching { file.readText() }.getOrDefault("")
            val oldest = System.currentTimeMillis() - RETENTION_MS
            mutableEntries.value = History.decode(text).filter { it.time >= oldest }
        }
    }

    fun visit(url: String, title: String) = edit {
        History.add(it, HistoryEntry(System.currentTimeMillis(), url, title), ::localDay)
    }

    fun remove(entry: HistoryEntry) = edit { it - entry }

    fun clear() = edit { emptyList() }

    private fun edit(change: (List<HistoryEntry>) -> List<HistoryEntry>) {
        worker.execute {
            val next = change(mutableEntries.value)
            if (next == mutableEntries.value) return@execute
            mutableEntries.value = next
            runCatching { file.writeText(History.encode(next)) }
        }
    }

    companion object {
        @Volatile private var instance: HistoryStore? = null

        fun of(context: Context): HistoryStore = instance ?: synchronized(this) {
            instance ?: HistoryStore(File(context.applicationContext.filesDir, "history.txt"))
                .also { instance = it }
        }
    }
}
