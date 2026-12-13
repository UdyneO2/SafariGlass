package com.udyne.browser.browser

import java.net.URI
import java.net.URLEncoder

/** Mengubah teks address bar menjadi URL: alamat situs atau pencarian Google. */
object AddressResolver {
    private const val SEARCH_URL = "https://www.google.com/search?q="
    private val webUrl = Regex("""^https?://\S+$""", RegexOption.IGNORE_CASE)
    private val domain = Regex("""^([\p{L}\p{N}-]+\.)+\p{L}{2,}(:\d{1,5})?([/?#]\S*)?$""")
    private val localHost = Regex("""^(localhost|(\d{1,3}\.){3}\d{1,3})(:\d{1,5})?([/?#]\S*)?$""")

    fun resolve(input: String): String? {
        val text = input.trim()
        return when {
            text.isEmpty() -> null
            webUrl.matches(text) -> text
            domain.matches(text) || localHost.matches(text) -> "https://$text"
            else -> SEARCH_URL + URLEncoder.encode(text, "UTF-8")
        }
    }

    fun isSearch(url: String): Boolean = url.startsWith(SEARCH_URL)

    fun displayHost(url: String): String =
        runCatching { URI(url).host }.getOrNull()?.removePrefix("www.") ?: url
}
