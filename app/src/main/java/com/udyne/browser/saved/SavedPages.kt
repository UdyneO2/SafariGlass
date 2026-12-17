package com.udyne.browser.saved

import android.content.Context
import android.net.Uri
import com.udyne.browser.browser.PageEngine
import com.udyne.browser.history.History
import com.udyne.browser.history.HistoryEntry
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Halaman yang disimpan sebagai arsip MHTML; daftar memakai format yang sama dengan riwayat. */
class SavedPages private constructor(private val folder: File) {
    private val index = File(folder, "index.txt")
    private val worker = Executors.newSingleThreadExecutor()
    private val mutableEntries = MutableStateFlow(emptyList<HistoryEntry>())
    val entries = mutableEntries.asStateFlow()

    init {
        worker.execute {
            val text = runCatching { index.readText() }.getOrDefault("")
            mutableEntries.value = History.decode(text)
        }
    }

    /** Jalur dengan ".." ditolak agar alamat tidak bisa keluar dari folder halaman tersimpan. */
    fun owns(url: String) =
        url.startsWith(Uri.fromFile(folder).toString() + "/") && ".." !in url && "%2e" !in url.lowercase()

    fun urlOf(entry: HistoryEntry) = Uri.fromFile(file(entry.time)).toString()

    fun save(web: PageEngine, url: String, title: String, onDone: (Boolean) -> Unit) {
        folder.mkdirs()
        val time = System.currentTimeMillis()
        web.saveArchive(file(time).absolutePath) { path ->
            if (path != null) edit { listOf(HistoryEntry(time, url, title)) + it }
            onDone(path != null)
        }
    }

    fun remove(entry: HistoryEntry) {
        edit { it - entry }
        worker.execute { file(entry.time).delete() }
    }

    private fun file(time: Long) = File(folder, "$time.mht")

    private fun edit(change: (List<HistoryEntry>) -> List<HistoryEntry>) {
        worker.execute {
            val next = change(mutableEntries.value)
            mutableEntries.value = next
            runCatching { index.writeText(History.encode(next)) }
        }
    }

    companion object {
        @Volatile private var instance: SavedPages? = null

        fun of(context: Context): SavedPages = instance ?: synchronized(this) {
            instance ?: SavedPages(File(context.applicationContext.filesDir, "pages"))
                .also { instance = it }
        }
    }
}
