package com.udyne.browser.download

enum class DownloadState { QUEUED, RUNNING, PAUSED, DONE, FAILED }

/** Potret satu unduhan untuk UI dan penyimpanan. Unduhan private tidak disimpan. */
data class DownloadItem(
    val id: Long,
    val url: String,
    val referrer: String,
    val name: String,
    val mime: String,
    val state: DownloadState,
    val total: Long = -1,
    val done: Long = 0,
    val uri: String = "",
    val private: Boolean = false,
    /** null selama belum diketahui. */
    val resumable: Boolean? = null,
)

class DownloadRecord(val item: DownloadItem, val parts: List<Part>, val etag: String)

/** Satu baris per unduhan, kolom dipisah tab. Cookie tidak pernah disimpan. */
object DownloadCodec {
    private const val COLUMNS = 12

    fun encode(records: List<DownloadRecord>): String = records.joinToString("\n") { record ->
        val item = record.item
        val parts = record.parts.joinToString(";") {
            "${it.start}:${it.end}:${it.done}:${if (it.finished) 1 else 0}"
        }
        listOf(
            item.id, item.state.name, item.total, item.done, item.url, item.referrer,
            item.name, item.mime, item.uri, record.etag, parts,
            when (item.resumable) { true -> "1"; false -> "0"; null -> "" },
        ).joinToString("\t") { it.toString().replace('\t', ' ').replace('\n', ' ') }
    }

    fun decode(text: String): List<DownloadRecord> = text.lines().mapNotNull(::line)

    private fun line(text: String): DownloadRecord? {
        val c = text.split('\t')
        // Berkas lama punya 11 kolom, tanpa kemampuan lanjut.
        if (c.size != COLUMNS && c.size != COLUMNS - 1) return null
        val id = c[0].toLongOrNull() ?: return null
        val saved = DownloadState.entries.firstOrNull { it.name == c[1] } ?: return null
        // Proses sudah mati, jadi yang tadinya berjalan menjadi jeda.
        val state = if (saved == DownloadState.RUNNING || saved == DownloadState.QUEUED) {
            DownloadState.PAUSED
        } else {
            saved
        }
        val item = DownloadItem(
            id = id, url = c[4], referrer = c[5], name = c[6], mime = c[7], state = state,
            total = c[2].toLongOrNull() ?: -1, done = c[3].toLongOrNull() ?: 0, uri = c[8],
            resumable = c.getOrNull(11)?.let { if (it == "1") true else if (it == "0") false else null },
        )
        return DownloadRecord(item, parts(c[10]), c[9])
    }

    private fun parts(text: String): List<Part> = text.split(';').mapNotNull { entry ->
        val v = entry.split(':').mapNotNull { it.toLongOrNull() }
        if (v.size != 4) return@mapNotNull null
        Part(v[0], v[1]).also {
            it.done = v[2]
            it.finished = v[3] == 1L
        }
    }
}
