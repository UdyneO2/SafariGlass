package com.udyne.browser.start

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext

private val TINTS = listOf(0xFF1C1C1E, 0xFF1A73E8, 0xFF0F7C8C, 0xFF7B3FE4, 0xFFC2410C)

/** Ikon pilihan pengguna atau ikon situs; monogram dipakai bila tidak ada gambar. */
@Composable
fun SiteIcon(favorite: Favorite, isPrivate: Boolean) {
    val context = LocalContext.current
    val chosen = favorite.icon
    val icon by produceState<Bitmap?>(null, favorite.url, chosen, isPrivate) {
        value = when {
            chosen.startsWith("t:") -> null
            chosen.startsWith("f:") -> Icons.load(context, chosen)
            // Mode private tidak membuat permintaan atau cache ikon.
            isPrivate -> null
            else -> Favicons.load(context, favorite.url)
        }
    }
    val bitmap = icon
    if (bitmap != null) {
        Image(bitmap.asImageBitmap(), null, Modifier.fillMaxSize())
    } else {
        val text = if (chosen.startsWith("t:")) chosen.removePrefix("t:")
        else favorite.title.take(1).uppercase()
        Monogram(text, favorite.title)
    }
}

@Composable
private fun Monogram(text: String, title: String) {
    val tint = TINTS[title.hashCode().mod(TINTS.size)]
    Box(Modifier.fillMaxSize().background(Color(tint)), Alignment.Center) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            maxLines = 1,
        )
    }
}
