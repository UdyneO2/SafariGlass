package com.udyne.browser.download

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

/**
 * Android 10+ memakai folder Download publik. Di bawahnya folder Download milik aplikasi,
 * agar tidak perlu izin penyimpanan.
 */
object FileSaver {
    fun save(context: Context, source: File, name: String, mime: String): Uri =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) publish(context, source, name, mime)
        else keep(context, source, name)

    fun delete(context: Context, uri: String) {
        if (uri.isEmpty()) return
        runCatching { context.contentResolver.delete(Uri.parse(uri), null, null) }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun publish(context: Context, source: File, name: String, mime: String): Uri {
        val resolver = context.contentResolver
        val values = ContentValues()
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, name)
        if (mime.isNotEmpty()) values.put(MediaStore.MediaColumns.MIME_TYPE, mime)
        values.put(MediaStore.MediaColumns.IS_PENDING, 1)
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("Tidak bisa membuat file")
        try {
            val output = resolver.openOutputStream(uri) ?: throw IOException("Tidak bisa menulis")
            output.use { out -> source.inputStream().use { it.copyTo(out) } }
        } catch (error: IOException) {
            resolver.delete(uri, null, null)
            throw error
        }
        val ready = ContentValues()
        ready.put(MediaStore.MediaColumns.IS_PENDING, 0)
        resolver.update(uri, ready, null, null)
        return uri
    }

    private fun keep(context: Context, source: File, name: String): Uri {
        val folder = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: throw IOException("Penyimpanan tidak tersedia")
        var file = File(folder, name)
        var index = 1
        while (file.exists()) file = File(folder, "(${index++}) $name")
        source.copyTo(file)
        return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }
}
