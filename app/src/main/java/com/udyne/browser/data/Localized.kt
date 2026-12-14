package com.udyne.browser.data

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** Context dengan bahasa pilihan pengguna; SYSTEM mengikuti bahasa HP. */
fun Context.localized(language: Language): Context {
    if (language == Language.SYSTEM) return this
    // Hanya bahasa yang ditimpa, agar ukuran dan orientasi layar tetap ikut perubahan.
    val config = Configuration()
    config.fontScale = 0f
    config.setLocale(Locale.forLanguageTag(language.tag))
    return createConfigurationContext(config)
}
