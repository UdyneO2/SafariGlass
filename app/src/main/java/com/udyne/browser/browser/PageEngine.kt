package com.udyne.browser.browser

import android.content.Context
import android.graphics.Bitmap
import android.view.View
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Semua yang dibutuhkan UI dari mesin halaman. Kode di luar paket mesin hanya boleh bergantung
 * pada antarmuka ini, supaya mesin lain (misalnya GeckoView) bisa dipasang tanpa mengubah UI.
 */
interface PageEngine {
    val context: Context

    /** true selama pesan HTTP menutupi halaman lain yang masih termuat. */
    val coversPage: Boolean

    /** Tautan atau gambar yang sedang ditekan lama; null bila tidak ada. */
    val pressed: MutableStateFlow<PressTarget?>

    /** Video dan audio yang diminta halaman ini. */
    val media: StateFlow<List<MediaResource>>

    /** View mesin, dilepas dari induk lamanya agar bisa dipasang ulang oleh Compose. */
    fun detachedView(): View

    fun load(url: String)
    fun reload()
    fun stop()
    fun goBack()
    fun goForward()
    fun goHome()
    fun setTextZoom(percent: Int)
    fun applyBrowsing()
    fun setActive(active: Boolean)
    fun destroy()

    fun downloadAll(urls: List<String>)
    fun downloadFile(url: String)

    /** Menjalankan JavaScript di halaman; hasilnya berupa JSON mentah atau null. */
    fun evaluate(script: String, onResult: (String?) -> Unit)

    fun pageUrl(): String
    fun pageTitle(): String
    fun userAgent(): String

    /** Pratinjau halaman yang sedang tampil, atau null bila belum punya ukuran. */
    fun capture(scale: Float): Bitmap?

    /** Menyimpan halaman ke [path] sebagai arsip; [onDone] menerima path, atau null bila gagal. */
    fun saveArchive(path: String, onDone: (String?) -> Unit)

    fun find(query: String)
    fun findNext(forward: Boolean)
    fun clearFind()

    /** Pendengar hasil cari: (indeks aktif, jumlah). null melepas pendengar. */
    fun onFound(listener: ((Int, Int) -> Unit)?)

    fun postDelayed(delayMs: Long, action: () -> Unit)
}
