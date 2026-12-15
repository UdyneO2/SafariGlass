package com.udyne.browser.player

/** Mencari alamat video yang sedang diputar di halaman. */
const val VIDEO_SCRIPT = "(function(){var l=[].slice.call(document.querySelectorAll('video'));" +
    "var v=l.filter(function(x){return !x.paused})[0]||l[0];if(!v)return '';" +
    "var s=v.querySelector('source');return v.currentSrc||v.src||(s&&s.src)||''})()"

private val UNICODE = Regex("""\\u([0-9a-fA-F]{4})""")

/** Hasil evaluateJavascript berupa string JSON; null bila tidak bisa dibuka aplikasi lain. */
fun videoLink(result: String?): String? {
    val text = result?.removeSurrounding("\"")
        ?.replace(UNICODE) { it.groupValues[1].toInt(16).toChar().toString() }
        ?.replace("\\/", "/")
    // blob: dan data: hanya hidup di dalam halaman.
    return text?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
}
