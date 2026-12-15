package com.udyne.browser.userscript

import android.content.Context
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Daftar userscript di file lokal. Dibaca sekali saat dibuat, lalu dijaga di memori. */
class UserScriptStore private constructor(private val file: File) {
    private val worker = Executors.newSingleThreadExecutor()
    private val mutableScripts = MutableStateFlow(
        UserScripts.decode(runCatching { file.readText() }.getOrDefault("")),
    )
    val scripts = mutableScripts.asStateFlow()

    fun save(script: UserScript) = edit { list ->
        if (list.any { it.id == script.id }) list.map { if (it.id == script.id) script else it }
        else list + script.copy(id = (list.maxOfOrNull { it.id } ?: 0) + 1)
    }

    fun remove(script: UserScript) = edit { it - script }

    @Synchronized
    private fun edit(change: (List<UserScript>) -> List<UserScript>) {
        val next = change(mutableScripts.value)
        mutableScripts.value = next
        worker.execute { runCatching { file.writeText(UserScripts.encode(next)) } }
    }

    companion object {
        @Volatile private var instance: UserScriptStore? = null

        fun of(context: Context): UserScriptStore = instance ?: synchronized(this) {
            instance ?: UserScriptStore(File(context.applicationContext.filesDir, "userscripts.txt"))
                .also { instance = it }
        }
    }
}
