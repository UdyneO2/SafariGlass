package com.udyne.browser.browser

import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tautan http(s) yang dikirim aplikasi lain, menunggu dibuka sebagai tab. */
object IncomingLinks {
    private val mutablePending = MutableStateFlow<String?>(null)
    val pending = mutablePending.asStateFlow()

    fun accept(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        if (uri.scheme == "http" || uri.scheme == "https") mutablePending.value = uri.toString()
    }

    fun consume() {
        mutablePending.value = null
    }
}
