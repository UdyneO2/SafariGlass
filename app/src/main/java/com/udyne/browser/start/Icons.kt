package com.udyne.browser.start

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private const val SIZE = 192

/** Gambar ikon pilihan pengguna, diperkecil dan disimpan di dalam aplikasi. */
object Icons {
    private fun folder(context: Context) = File(context.filesDir, "icons")

    /** Mengembalikan nilai [Favorite.icon], atau null bila gambar tidak terbaca. */
    suspend fun import(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val source = decode(context, uri) ?: return@runCatching null
            val side = minOf(source.width, source.height)
            val square = Bitmap.createBitmap(
                source, (source.width - side) / 2, (source.height - side) / 2, side, side,
            )
            val name = "${UUID.randomUUID()}.png"
            folder(context).mkdirs()
            File(folder(context), name).outputStream().use {
                Bitmap.createScaledBitmap(square, SIZE, SIZE, true)
                    .compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            "f:$name"
        }.getOrNull()
    }

    suspend fun load(context: Context, icon: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(folder(context), icon.removePrefix("f:"))
        BitmapFactory.decodeFile(file.path)
    }

    fun delete(context: Context, icon: String) {
        if (icon.startsWith("f:")) File(folder(context), icon.removePrefix("f:")).delete()
    }

    /** Foto besar diperkecil saat dibaca agar tidak kehabisan memori. */
    private fun decode(context: Context, uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val shorter = minOf(info.size.width, info.size.height)
                decoder.setTargetSampleSize((shorter / SIZE).coerceAtLeast(1))
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = (minOf(bounds.outWidth, bounds.outHeight) / SIZE).coerceAtLeast(1)
        }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }
    }
}
