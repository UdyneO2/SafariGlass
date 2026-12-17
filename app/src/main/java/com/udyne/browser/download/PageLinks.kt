package com.udyne.browser.download

import com.udyne.browser.browser.PageEngine
import org.json.JSONException
import org.json.JSONTokener

private const val SCRIPT =
    "Array.from(document.querySelectorAll('a[href]'),a=>a.href).join('\\n')"

/** Tautan file di halaman yang sedang tampil, tanpa duplikat. */
fun PageEngine.fileLinks(onResult: (List<String>) -> Unit) {
    evaluate(SCRIPT) { raw ->
        val text = try {
            JSONTokener(raw.orEmpty()).nextValue() as? String
        } catch (_: JSONException) {
            null
        }
        onResult(text.orEmpty().lines().filter(::isDownloadable).distinct())
    }
}
