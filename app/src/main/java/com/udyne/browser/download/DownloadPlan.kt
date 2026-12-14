package com.udyne.browser.download

const val DEFAULT_PARTS = 8
const val MAX_PARTS = 25
const val DEFAULT_ACTIVE = 3
const val MAX_ACTIVE_LIMIT = 5

/** Jumlah file yang diunduh bersamaan. */
fun clampActive(value: Int): Int = value.coerceIn(1, MAX_ACTIVE_LIMIT)
const val MIN_SPLIT_BYTES = 5L * 1024 * 1024

/** Potongan file [start]..[end] (inklusif). [end] -1 berarti ukuran tidak diketahui. */
class Part(val start: Long, val end: Long) {
    @Volatile var done = 0L
    @Volatile var finished = false

    val length: Long get() = if (end < 0) -1 else end - start + 1
    val complete: Boolean get() = finished || (length >= 0 && done >= length)

    fun reset() {
        done = 0
        finished = false
    }
}

/** File kecil, ukuran tak dikenal, atau server tanpa Range tidak dipecah. */
fun planParts(total: Long, parts: Int, ranges: Boolean): List<Part> {
    if (!ranges || total < MIN_SPLIT_BYTES) {
        return listOf(Part(0, if (total > 0) total - 1 else -1))
    }
    val count = parts.coerceIn(1, MAX_PARTS)
    val size = total / count
    return List(count) { index ->
        Part(index * size, if (index == count - 1) total - 1 else (index + 1) * size - 1)
    }
}

private val DOWNLOADABLE = setOf(
    "pdf", "zip", "rar", "7z", "gz", "tar", "apk", "iso", "exe", "dmg",
    "doc", "docx", "xls", "xlsx", "ppt", "pptx", "csv", "txt", "epub",
    "mp3", "m4a", "flac", "wav", "mp4", "mkv", "webm", "mov", "avi",
    "jpg", "jpeg", "png", "gif", "webp",
)

/** Dipakai "unduh banyak": hanya tautan http(s) yang berakhiran jenis file. */
fun isDownloadable(url: String): Boolean {
    if (!url.startsWith("https://") && !url.startsWith("http://")) return false
    val path = url.substringBefore('?').substringBefore('#').substringAfter("://")
    if ('/' !in path) return false
    return path.substringAfterLast('/').substringAfterLast('.', "").lowercase() in DOWNLOADABLE
}

/** Nama dari header atau URL tidak boleh berisi pemisah folder. */
fun safeFileName(name: String): String {
    val cleaned = name.replace(Regex("""[\\/:*?"<>|\u0000-\u001f]"""), "_").trim().trimStart('.')
    return cleaned.takeLast(120).ifEmpty { "unduhan" }
}

/** "primary:Download/Film" menjadi "Download/Film"; akar kartu SD memakai nama volumenya. */
fun folderLabel(treeId: String): String =
    treeId.substringAfter(':').ifEmpty { treeId.substringBefore(':') }

fun formatBytes(bytes: Long): String = when {
    bytes < 0 -> "?"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    bytes < 1024L * 1024 * 1024 -> "%.1f MB".format(bytes / 1048576.0)
    else -> "%.2f GB".format(bytes / 1073741824.0)
}
