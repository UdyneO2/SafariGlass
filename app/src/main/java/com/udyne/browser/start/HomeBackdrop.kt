package com.udyne.browser.start

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.udyne.browser.data.HomeBackground
import com.udyne.browser.ui.components.rememberAppearance
import com.udyne.browser.ui.components.softGlow
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MAX_SIDE = 2048

private fun Context.photoFile() = File(filesDir, "home_background")

/** Menyalin foto pilihan ke folder aplikasi agar tetap bisa dibaca setelah aplikasi ditutup. */
suspend fun Context.saveHomePhoto(uri: Uri): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val temp = File(filesDir, "home_background.tmp")
        contentResolver.openInputStream(uri)!!.use { input ->
            temp.outputStream().use(input::copyTo)
        }
        requireNotNull(decodeScaled(temp))
        check(temp.renameTo(photoFile()))
    }.isSuccess
}

private fun decodeScaled(file: File) = BitmapFactory.Options().let { options ->
    options.inJustDecodeBounds = true
    BitmapFactory.decodeFile(file.path, options)
    var sample = 1
    while (maxOf(options.outWidth, options.outHeight) / sample > MAX_SIDE) sample *= 2
    options.inJustDecodeBounds = false
    options.inSampleSize = sample
    BitmapFactory.decodeFile(file.path, options)
}

/** Latar halaman awal: gradasi, polos, atau foto dengan lapisan tipis agar teks terbaca. */
@Composable
fun HomeBackdrop(modifier: Modifier = Modifier) {
    val appearance = rememberAppearance()
    val context = LocalContext.current
    val background = MaterialTheme.colorScheme.background
    val photo by produceState<ImageBitmap?>(null, appearance.background, appearance.photoVersion) {
        value = if (appearance.background != HomeBackground.PHOTO) null
        else withContext(Dispatchers.IO) { decodeScaled(context.photoFile())?.asImageBitmap() }
    }
    val glow = if (appearance.background == HomeBackground.GRADIENT) Modifier.softGlow()
    else Modifier
    Box(modifier.background(background).then(glow)) {
        photo?.let {
            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(background.copy(alpha = 0.35f)))
        }
    }
}
