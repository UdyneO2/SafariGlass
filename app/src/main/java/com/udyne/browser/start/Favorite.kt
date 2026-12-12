package com.udyne.browser.start

import androidx.compose.runtime.Immutable

@Immutable
data class Favorite(val title: String, val url: String, val tint: Long)

/** Urutan sesuai frame 1:6484. Logo merek diganti monogram. */
val DefaultFavorites = listOf(
    Favorite("Apple", "https://apple.com", 0xFF1C1C1E),
    Favorite("Google", "https://google.com", 0xFF1A73E8),
    Favorite("Bing", "https://bing.com", 0xFF0F7C8C),
    Favorite("Dmazing", "https://dribbble.com/dmazing", 0xFF000000),
)
