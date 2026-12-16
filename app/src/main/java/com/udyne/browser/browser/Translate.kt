package com.udyne.browser.browser

/**
 * Terjemah halaman lewat Google Translate (translate.goog): host situs diubah menjadi
 * "host-situs.translate.goog" dan halaman diterjemahkan di sisi Google. Tanpa Android agar bisa diuji.
 */
object Translate {
    private const val SUFFIX = ".translate.goog"
    private const val PARAM_PREFIX = "_x_tr_"

    fun isTranslated(url: String) = AdRules.hostOf(url)?.endsWith(SUFFIX) == true

    /** null bila halaman tidak bisa diterjemahkan: bukan http, memakai port, atau sudah diterjemahkan. */
    fun url(page: String, language: String): String? {
        if (!page.startsWith("http") || language.isBlank()) return null
        val afterScheme = page.substringAfter("://")
        val authority = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        if (':' in authority || '@' in authority || authority.isEmpty() || authority.endsWith(SUFFIX)) return null
        val rest = afterScheme.substring(authority.length)
        val fragment = rest.substringAfter('#', "").let { if (it.isEmpty()) "" else "#$it" }
        val path = rest.substringBefore('#')
        val host = authority.lowercase().replace("-", "--").replace('.', '-') + SUFFIX
        val joiner = if ('?' in path) '&' else '?'
        return "https://$host$path${joiner}${PARAM_PREFIX}sl=auto&${PARAM_PREFIX}tl=$language" +
            "&${PARAM_PREFIX}hl=$language&${PARAM_PREFIX}pto=wapp$fragment"
    }

    /** Alamat asli dari alamat terjemahan, atau null bila [url] bukan halaman terjemahan. */
    fun original(url: String): String? {
        if (!isTranslated(url)) return null
        val afterScheme = url.substringAfter("://")
        val authority = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        val host = authority.removeSuffix(SUFFIX).replace("--", "\u0000").replace('-', '.').replace("\u0000", "-")
        val rest = afterScheme.substring(authority.length)
        val fragment = rest.substringAfter('#', "").let { if (it.isEmpty()) "" else "#$it" }
        val path = rest.substringBefore('#').substringBefore('?')
        val query = rest.substringBefore('#').substringAfter('?', "")
            .split('&').filter { it.isNotEmpty() && !it.startsWith(PARAM_PREFIX) }
        val joined = if (query.isEmpty()) "" else "?" + query.joinToString("&")
        return "https://$host$path$joined$fragment"
    }
}
