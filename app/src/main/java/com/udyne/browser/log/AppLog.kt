package com.udyne.browser.log

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/**
 * Log hanya di memori dan hilang saat aplikasi ditutup; yang ditulis ke file
 * hanya jejak mogok terakhir. Tab private tidak pernah dicatat.
 */
object AppLog {
    private val mutableEntries = MutableStateFlow(emptyList<LogEntry>())
    private val mutableDeveloper = MutableStateFlow(false)
    private var installed = false

    val entries = mutableEntries.asStateFlow()
    val developer = mutableDeveloper.asStateFlow()

    fun add(tag: String, message: String) {
        val entry = LogEntry(System.currentTimeMillis(), tag, LogRules.clean(message))
        mutableEntries.update { LogRules.add(it, entry) }
    }

    fun clear() {
        mutableEntries.value = emptyList()
    }

    fun setDeveloper(context: Context, enabled: Boolean) {
        mutableDeveloper.value = enabled
        prefs(context).edit().putBoolean("developer", enabled).apply()
    }

    /** Aman dipanggil berulang. */
    fun install(context: Context) {
        if (installed) return
        installed = true
        mutableDeveloper.value = prefs(context).getBoolean("developer", false)
        val crash = File(context.filesDir, "crash.txt")
        if (crash.exists()) {
            add("mogok", crash.readText())
            crash.delete()
        }
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { crash.writeText(LogRules.clean(error.stackTraceToString())) }
            previous?.uncaughtException(thread, error)
        }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences("log", Context.MODE_PRIVATE)
}
