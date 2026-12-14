package com.udyne.browser.start

import androidx.compose.runtime.Immutable

@Immutable
/** [icon] kosong: otomatis; "t:…": teks atau emoji; "f:…": nama file gambar. */
data class Favorite(val title: String, val url: String, val icon: String = "")

/** Paling banyak dua karakter, tanpa memotong emoji di tengah. */
fun iconText(input: String): String {
    val text = input.trim()
    val count = minOf(2, text.codePointCount(0, text.length))
    return text.substring(0, text.offsetByCodePoints(0, count))
}

val DefaultFavorites = listOf(
    Favorite("Apple", "https://apple.com"),
    Favorite("Google", "https://google.com"),
    Favorite("Bing", "https://bing.com"),
    Favorite("Wikipedia", "https://wikipedia.org"),
)

/** Satu baris per favorit: URL, judul, lalu ikon bila ada; dipisah tab. */
object FavoritesCodec {
    fun encode(favorites: List<Favorite>): String = favorites.joinToString("\n") {
        val icon = if (it.icon.isEmpty()) "" else "\t${clean(it.icon)}"
        "${clean(it.url)}\t${clean(it.title)}$icon"
    }

    fun decode(text: String): List<Favorite> = text.lines().mapNotNull { line ->
        val columns = line.split('\t')
        val url = columns[0]
        val title = columns.getOrElse(1) { "" }
        if (url.isBlank() || title.isBlank()) null
        else Favorite(title, url, columns.getOrElse(2) { "" })
    }

    private fun clean(value: String) = value.replace('\t', ' ').replace('\n', ' ').trim()
}
