package com.udyne.browser.browser

import com.udyne.browser.site.SiteRules

/**
 * Aturan pemblokir iklan dari daftar bergaya EasyList. Hanya sebagian sintaks yang dipahami:
 * aturan `||host^`, `||host/jalur`, pengecualian `@@||host^`, opsi `third-party`, dan penyembunyi
 * elemen `##selector`. Aturan lain dilewati agar pencocokan tetap cepat. Tanpa Android agar bisa diuji.
 */
class AdRules private constructor(
    private val hosts: Set<String>,
    private val thirdPartyHosts: Set<String>,
    private val hostPaths: Map<String, List<String>>,
    private val generic: List<String>,
    private val allowed: Set<String>,
    private val hide: List<String>,
    private val hideByHost: Map<String, List<String>>,
) {
    val size: Int
        get() = hosts.size + thirdPartyHosts.size + hostPaths.values.sumOf { it.size } +
            generic.size + hide.size + hideByHost.values.sumOf { it.size }

    /** [pageHost] dipakai untuk aturan third-party; null berarti tidak diketahui. */
    fun blocks(url: String, pageHost: String?): Boolean {
        val host = hostOf(url) ?: return false
        val chain = suffixes(host)
        if (chain.any { it in allowed }) return false
        if (chain.any { it in hosts }) return true
        val third = pageHost != null && !SiteRules.sameSite(host, pageHost)
        if (third && chain.any { it in thirdPartyHosts }) return true
        val path = url.substringAfter("://").substringAfter('/', "").let { "/$it" }
        if (chain.any { suffix -> hostPaths[suffix]?.any { path.startsWith(it) } == true }) return true
        return generic.any { url.contains(it) }
    }

    /** CSS yang menyembunyikan elemen iklan untuk [pageHost]; setiap selector punya aturan sendiri. */
    fun css(pageHost: String?): String {
        val selectors = hide + (pageHost?.let { suffixes(it) }.orEmpty())
            .flatMap { hideByHost[it].orEmpty() }
        return selectors.joinToString("\n") { "$it{display:none!important}" }
    }

    companion object {
        val EMPTY = AdRules(emptySet(), emptySet(), emptyMap(), emptyList(), emptySet(), emptyList(), emptyMap())

        private const val MAX_GENERIC_HIDE = 3000
        private val SKIP_COSMETIC = listOf(":-abp", ":has-text", ":xpath", "+js(", ":matches-css", ":upward")
        private val OPTIONS = setOf(
            "third-party", "3p", "script", "image", "stylesheet", "subdocument",
            "xmlhttprequest", "ping", "media", "font", "other",
        )

        fun hostOf(url: String): String? {
            if (!url.startsWith("http")) return null
            return url.substringAfter("://").substringBefore('/').substringBefore('?')
                .substringBefore('#').substringAfter('@').substringBefore(':').lowercase()
                .takeIf { it.isNotEmpty() }
        }

        /** "a.b.c.com" menjadi [a.b.c.com, b.c.com, c.com]. */
        private fun suffixes(host: String): List<String> {
            val labels = host.split('.')
            return List((labels.size - 1).coerceAtLeast(1)) { labels.drop(it).joinToString(".") }
        }

        /** [allowGeneric] hanya untuk daftar bawaan; aturan umum dari daftar besar terlalu lambat dan berisiko. */
        fun parse(lines: Sequence<String>, allowGeneric: Boolean = false): AdRules {
            val hosts = HashSet<String>()
            val third = HashSet<String>()
            val paths = HashMap<String, MutableList<String>>()
            val generic = ArrayList<String>()
            val allowed = HashSet<String>()
            val hide = ArrayList<String>()
            val byHost = HashMap<String, MutableList<String>>()
            for (raw in lines) {
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("!") || line.startsWith("[")) continue
                val cosmetic = line.indexOf("##")
                if (cosmetic >= 0) {
                    cosmetic(line, cosmetic, hide, byHost)
                    continue
                }
                if ("#@#" in line || "#?#" in line || "#$#" in line) continue
                val exception = line.startsWith("@@")
                val body = if (exception) line.substring(2) else line
                val dollar = body.lastIndexOf('$')
                val options = if (dollar >= 0) body.substring(dollar + 1).split(',') else emptyList()
                if (options.any { it !in OPTIONS }) continue
                val pattern = if (dollar >= 0) body.substring(0, dollar) else body
                val isThird = "third-party" in options || "3p" in options
                if (pattern.startsWith("||")) {
                    val rest = pattern.substring(2)
                    val host = rest.takeWhile { it.isLetterOrDigit() || it == '.' || it == '-' }.lowercase()
                    if ('.' !in host) continue
                    val tail = rest.substring(host.length).removeSuffix("|")
                    when {
                        exception -> if (tail.isEmpty() || tail == "^") allowed += host
                        tail.isEmpty() || tail == "^" -> if (isThird) third += host else hosts += host
                        tail.startsWith("/") && tail.none { it == '*' || it == '^' || it == '|' } ->
                            paths.getOrPut(host) { ArrayList() } += tail
                    }
                } else if (allowGeneric && !exception && pattern.length >= 5 &&
                    pattern.none { it == '*' || it == '^' || it == '|' }
                ) {
                    generic += pattern
                }
            }
            return AdRules(hosts, third, paths, generic, allowed, hide, byHost)
        }

        private fun cosmetic(
            line: String,
            at: Int,
            hide: MutableList<String>,
            byHost: MutableMap<String, MutableList<String>>,
        ) {
            val selector = line.substring(at + 2).trim()
            if (selector.isEmpty() || SKIP_COSMETIC.any { it in selector } || '{' in selector) return
            val domains = line.substring(0, at).split(',').filter { it.isNotEmpty() }
            if (domains.isEmpty()) {
                if (hide.size < MAX_GENERIC_HIDE) hide += selector
            } else {
                domains.filter { !it.startsWith("~") }
                    .forEach { byHost.getOrPut(it.lowercase()) { ArrayList() } += selector }
            }
        }
    }
}
