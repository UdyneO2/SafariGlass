package com.udyne.browser.browser

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Info daftar filter untuk layar pengaturan. */
data class AdInfo(val rules: Int = 0, val updatedAt: Long = 0)

/** Pemblokir iklan: daftar bawaan di assets ditambah daftar unduhan (EasyList dan sejenisnya). */
object AdBlock {
    private const val EXTRA_FILE = "adblock_extra.txt"
    private val LISTS = listOf(
        "https://easylist.to/easylist/easylist.txt",
        "https://easylist-downloads.adblockplus.org/abpindo.txt",
    )

    @Volatile private var bundled = AdRules.EMPTY
    @Volatile private var extra = AdRules.EMPTY
    @Volatile private var loaded = false
    private val mutableInfo = MutableStateFlow(AdInfo())
    val info = mutableInfo.asStateFlow()

    fun blocks(url: String, pageHost: String?): Boolean =
        bundled.blocks(url, pageHost) || extra.blocks(url, pageHost)

    fun css(pageHost: String?): String {
        val parts = listOf(bundled.css(pageHost), extra.css(pageHost)).filter { it.isNotEmpty() }
        return parts.joinToString("\n")
    }

    /** Memuat daftar di thread latar belakang, sekali saja. */
    @Synchronized
    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val app = context.applicationContext
        thread(isDaemon = true) { load(app) }
    }

    private fun load(context: Context) {
        bundled = runCatching {
            context.assets.open("adblock.txt").bufferedReader().use {
                AdRules.parse(it.lineSequence().toList().asSequence(), allowGeneric = true)
            }
        }.getOrDefault(AdRules.EMPTY)
        val file = File(context.filesDir, EXTRA_FILE)
        extra = if (file.exists()) {
            runCatching { file.bufferedReader().use { AdRules.parse(it.lineSequence().toList().asSequence()) } }
                .getOrDefault(AdRules.EMPTY)
        } else {
            AdRules.EMPTY
        }
        mutableInfo.value = AdInfo(bundled.size + extra.size, file.takeIf { it.exists() }?.lastModified() ?: 0)
    }

    /** Mengunduh daftar terbaru. [onDone] dipanggil di thread latar belakang. */
    fun update(context: Context, onDone: (Boolean) -> Unit) {
        val app = context.applicationContext
        thread(isDaemon = true) {
            val ok = runCatching {
                val temp = File(app.filesDir, "$EXTRA_FILE.tmp")
                temp.bufferedWriter().use { out ->
                    LISTS.forEach { address ->
                        val connection = URL(address).openConnection() as HttpURLConnection
                        connection.connectTimeout = 20_000
                        connection.readTimeout = 30_000
                        try {
                            check(connection.responseCode == 200)
                            connection.inputStream.bufferedReader().use { it.copyTo(out) }
                            out.newLine()
                        } finally {
                            connection.disconnect()
                        }
                    }
                }
                check(temp.renameTo(File(app.filesDir, EXTRA_FILE)))
            }.isSuccess
            if (ok) load(app)
            onDone(ok)
        }
    }
}
