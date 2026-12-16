package com.udyne.browser.site

/** Perkiraan "situs" dari host, untuk mengenali pengalihan ke situs lain. */
object SiteRules {
    private val secondLevel = setOf(
        "ac", "co", "com", "edu", "go", "gov", "my", "net", "or", "org", "sch", "web",
    )

    fun hostKey(host: String): String = host.lowercase().removePrefix("www.")

    fun siteOf(host: String): String {
        val key = hostKey(host)
        val labels = key.split('.')
        val isIp = labels.all { label -> label.isNotEmpty() && label.all(Char::isDigit) }
        if (isIp || labels.size <= 2) return key
        val countrySuffix = labels.last().length == 2 && labels[labels.size - 2] in secondLevel
        return labels.takeLast(if (countrySuffix) 3 else 2).joinToString(".")
    }

    fun sameSite(first: String?, second: String?): Boolean =
        first != null && second != null && siteOf(first) == siteOf(second)
}
