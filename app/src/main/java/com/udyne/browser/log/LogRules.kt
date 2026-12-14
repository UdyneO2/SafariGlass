package com.udyne.browser.log

data class LogEntry(val time: Long, val tag: String, val message: String)

private const val MAX_LENGTH = 1_000
private val SECRETS = Regex("""([a-zA-Z][\w+.-]*://[^\s?#"']*[?#])[^\s"']+""")

/** Aturan log tanpa Android agar bisa diuji. Terbaru di atas. */
object LogRules {
    fun add(list: List<LogEntry>, entry: LogEntry, max: Int = 500): List<LogEntry> =
        (listOf(entry) + list).take(max)

    /** Query dan fragmen URL sering berisi token, jadi tidak disimpan. */
    fun clean(message: String): String =
        SECRETS.replace(message) { it.groupValues[1] + "…" }.take(MAX_LENGTH)
}
