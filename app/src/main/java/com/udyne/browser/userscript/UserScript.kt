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

    /** Dijalankan terisolasi supaya galat satu skrip tidak menghentikan skrip lain. */
    fun wrap(script: UserScript): String =
        "(function(){try{\n${script.code}\n}catch(e){console.error('[userscript ${
            script.name.replace(Regex("[^\\w ]"), "")
        }]',e)}})();"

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
