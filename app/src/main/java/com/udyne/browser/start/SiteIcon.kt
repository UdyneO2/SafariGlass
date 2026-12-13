package com.udyne.browser.start

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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

/** Ikon situs; monogram dipakai selagi memuat atau bila situs tidak punya ikon. */
@Composable
fun SiteIcon(favorite: Favorite, isPrivate: Boolean) {
    val context = LocalContext.current
    val icon by produceState<Bitmap?>(null, favorite.url, isPrivate) {
        // Mode private tidak membuat permintaan atau cache ikon.
        value = if (isPrivate) null else Favicons.load(context, favorite.url)
    }
    val bitmap = icon
    if (bitmap != null) {
        Image(bitmap.asImageBitmap(), null, Modifier.fillMaxSize())
    } else {
        val tint = TINTS[favorite.title.hashCode().mod(TINTS.size)]
        Box(Modifier.fillMaxSize().background(Color(tint)), Alignment.Center) {
            Text(
                text = favorite.title.take(1).uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )
        }
    }
}
