package com.udyne.browser.site

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Situs yang dibuka dengan tampilan desktop. Disimpan per situs, bukan untuk seluruh aplikasi. */
class DesktopSites private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("desktop_sites", Context.MODE_PRIVATE)
    private val mutableSites = MutableStateFlow(
        prefs.getStringSet(KEY, emptySet()).orEmpty().toSet(),
    )
    val sites = mutableSites.asStateFlow()

    fun contains(host: String) = SiteRules.hostKey(host) in mutableSites.value

    fun toggle(host: String) {
        val key = SiteRules.hostKey(host)
        val current = mutableSites.value
        val next = if (key in current) current - key else current + key
        mutableSites.value = next
        prefs.edit { putStringSet(KEY, next) }
    }

    companion object {
        private const val KEY = "hosts"
        @Volatile private var instance: DesktopSites? = null

        fun of(context: Context): DesktopSites = instance ?: synchronized(this) {
            instance ?: DesktopSites(context.applicationContext).also { instance = it }
        }
    }
}
