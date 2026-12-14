package com.udyne.browser.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Memakai SharedPreferences, bukan DataStore, karena bahasa harus terbaca
 * sebelum layar pertama dibuat.
 */
class AppearanceStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    private val mutable = MutableStateFlow(
        Appearance(
            parseChoice(prefs.getString("theme", null), ThemeMode.SYSTEM),
            parseChoice(prefs.getString("language", null), Language.SYSTEM),
            parseChoice(prefs.getString("orientation", null), Orientation.AUTO),
        ),
    )
    val value = mutable.asStateFlow()

    fun update(change: (Appearance) -> Appearance) {
        val next = change(mutable.value)
        mutable.value = next
        prefs.edit()
            .putString("theme", next.theme.name)
            .putString("language", next.language.name)
            .putString("orientation", next.orientation.name)
            .apply()
    }

    companion object {
        @Volatile private var instance: AppearanceStore? = null

        fun of(context: Context): AppearanceStore = instance ?: synchronized(this) {
            // attachBaseContext dipanggil sebelum applicationContext tersedia.
            instance ?: AppearanceStore(context.applicationContext ?: context)
                .also { instance = it }
        }
    }
}
