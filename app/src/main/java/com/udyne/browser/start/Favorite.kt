package com.udyne.browser.start

import androidx.compose.runtime.Immutable

@Immutable
data class Favorite(val title: String, val url: String)

val DefaultFavorites = listOf(
    Favorite("Apple", "https://apple.com"),
    Favorite("Google", "https://google.com"),
    Favorite("Bing", "https://bing.com"),
    Favorite("Dmazing", "https://dribbble.com/dmazing"),
)

/** Satu baris per favorit: URL, tab, judul. */
object FavoritesCodec {
    fun encode(favorites: List<Favorite>): String = favorites.joinToString("\n") {
        "${clean(it.url)}\t${clean(it.title)}"
    }

    fun decode(text: String): List<Favorite> = text.lines().mapNotNull { line ->
        val url = line.substringBefore('\t')
        val title = line.substringAfter('\t', "")
        if (url.isBlank() || title.isBlank()) null else Favorite(title, url)
    }

    private fun clean(value: String) = value.replace('\t', ' ').replace('\n', ' ').trim()
}
