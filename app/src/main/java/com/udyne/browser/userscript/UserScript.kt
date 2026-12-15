package com.udyne.browser.userscript

import java.util.Base64

data class UserScript(
    val id: Long,
    val name: String,
    /** Satu pola per baris; tanda bintang cocok dengan apa pun. */
    val patterns: String,
    val code: String,
    val enabled: Boolean = true,
)

/** Header metadata gaya Tampermonkey. */
data class ScriptHeader(val name: String, val patterns: List<String>)

/** Aturan userscript tanpa Android agar bisa diuji. */
object UserScripts {
    private val ENTRY = Regex("""^\s*//\s*@(\w+)\s+(.+?)\s*$""")

    fun parseHeader(code: String): ScriptHeader {
        val lines = code.lines()
        val start = lines.indexOfFirst { it.contains("==UserScript==") }
        val end = lines.indexOfFirst { it.contains("==/UserScript==") }
        if (start < 0 || end < start) return ScriptHeader("", emptyList())
        val entries = lines.subList(start + 1, end).mapNotNull { ENTRY.find(it)?.destructured }
        return ScriptHeader(
            name = entries.firstOrNull { it.component1() == "name" }?.component2().orEmpty(),
            patterns = entries.filter { it.component1() in setOf("match", "include") }
                .map { it.component2() },
        )
    }

    /** Pola bintang cocok dengan seluruh URL; "*://" berarti http atau https. */
    fun matches(pattern: String, url: String): Boolean {
        val text = pattern.trim()
        if (text.isEmpty()) return false
        if (text == "<all_urls>") return url.startsWith("http")
        val regex = text.split("*").joinToString(".*") { Regex.escape(it) }
        // "*://" berarti http atau https.
        val full = if (text.startsWith("*://")) "https?" + regex.removePrefix(".*") else regex
        return Regex(full, RegexOption.IGNORE_CASE).matches(url)
    }

    fun applicable(scripts: List<UserScript>, url: String): List<UserScript> =
        scripts.filter { script ->
            script.enabled && script.patterns.lines().any { matches(it, url) }
        }

    /** true bila [url] menunjuk ke berkas userscript, mis. tautan Install di Greasy Fork. */
    fun isScriptUrl(url: String): Boolean {
        val path = url.substringBefore('#').substringBefore('?')
        return (path.startsWith("http://") || path.startsWith("https://")) &&
            path.endsWith(".user.js", ignoreCase = true)
    }

    /** Literal string JavaScript yang aman disisipkan ke dalam kode. */
    fun jsString(text: String): String = buildString {
        append('"')
        text.forEach {
            when (it) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\u2028' -> append("\\u2028")
                '\u2029' -> append("\\u2029")
                '<' -> append("\\u003c")
                else -> append(it)
            }
        }
        append('"')
    }

    /**
     * Dijalankan terisolasi supaya galat satu skrip tidak menghentikan skrip lain.
     * Beberapa fungsi GM_* disediakan; GM_xmlhttpRequest tidak karena terhalang CORS.
     */
    fun wrap(script: UserScript): String {
        val name = jsString(script.name)
        return "(function(){try{\nvar unsafeWindow=window;" +
            "var GM_info={script:{name:$name}};" +
            "function GM_log(){console.log.apply(console,arguments)}" +
            "function GM_addStyle(c){var s=document.createElement('style');s.textContent=c;" +
            "(document.head||document.documentElement).appendChild(s);return s}" +
            "function GM_getValue(k,d){var v=localStorage.getItem('gm:'+$name+':'+k);" +
            "return v===null?d:JSON.parse(v)}" +
            "function GM_setValue(k,v){localStorage.setItem('gm:'+$name+':'+k,JSON.stringify(v))}" +
            "function GM_deleteValue(k){localStorage.removeItem('gm:'+$name+':'+k)}" +
            "function GM_openInTab(u){window.open(u)}" +
            "function GM_registerMenuCommand(){}\n" +
            "${script.code}\n}catch(e){console.error('[userscript]',$name,e)}})();"
    }

    fun encode(list: List<UserScript>): String = list.joinToString("\n") { s ->
        listOf(s.name, s.patterns, s.code).joinToString(
            "\t", prefix = "${s.id}\t${if (s.enabled) 1 else 0}\t",
        ) { Base64.getEncoder().encodeToString(it.toByteArray()) }
    }

    fun decode(text: String): List<UserScript> = text.lines().mapNotNull { line ->
        runCatching {
            val c = line.split('\t')
            require(c.size == 5)
            val (name, patterns, code) = c.drop(2).map { String(Base64.getDecoder().decode(it)) }
            UserScript(c[0].toLong(), name, patterns, code, c[1] == "1")
        }.getOrNull()
    }
}
