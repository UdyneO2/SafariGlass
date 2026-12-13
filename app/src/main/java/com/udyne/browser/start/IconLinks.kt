package com.udyne.browser.start

import java.net.URI

/** Mengambil alamat ikon dari tag link di HTML; ikon sentuh didahulukan. */
object IconLinks {
    private val tag = Regex("""<link\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val attribute = Regex("""(rel|href)\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)

    fun parse(html: String, baseUrl: String): List<String> {
        val base = runCatching { URI(baseUrl) }.getOrNull() ?: return emptyList()
        return tag.findAll(html).mapNotNull { match ->
            val values = attribute.findAll(match.value).associate {
                it.groupValues[1].lowercase() to it.groupValues[2]
            }
            val rel = values["rel"]?.lowercase() ?: return@mapNotNull null
            val href = values["href"] ?: return@mapNotNull null
            if ("icon" !in rel || "mask-icon" in rel || href.endsWith(".svg")) {
                return@mapNotNull null
            }
            val url = runCatching { base.resolve(href.trim()).toString() }.getOrNull()
            url?.takeIf { it.startsWith("https://") }?.let { ("apple" in rel) to it }
        }.sortedByDescending { it.first }.map { it.second }.toList()
    }
}
