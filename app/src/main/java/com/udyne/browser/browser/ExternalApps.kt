package com.udyne.browser.browser

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.udyne.browser.R

/** Skema yang tidak pernah diteruskan ke aplikasi lain. */
val BLOCKED_SCHEMES = setOf("file", "content", "javascript", "data", "about", "blob")

fun Context.toast(message: Int) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

/**
 * Membuka tautan di aplikasi lain. Intent dari halaman web dibersihkan agar tidak bisa
 * menargetkan komponen tertentu. Mengembalikan URL cadangan bila aplikasi tidak ada.
 */
fun Context.openExternal(uri: Uri): String? {
    val intent = runCatching {
        if (uri.scheme == "intent") Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
        else Intent(Intent.ACTION_VIEW, uri)
    }.getOrNull() ?: return null
    intent.addCategory(Intent.CATEGORY_BROWSABLE)
    intent.component = null
    intent.selector = null
    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
    return try {
        startActivity(intent)
        null
    } catch (_: ActivityNotFoundException) {
        val fallback = intent.getStringExtra("browser_fallback_url")
            ?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
        if (fallback == null) toast(R.string.no_app)
        fallback
    } catch (_: SecurityException) {
        toast(R.string.no_app)
        null
    }
}
