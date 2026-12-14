package com.udyne.browser.data

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class Language(val tag: String) { SYSTEM(""), ID("id"), EN("en") }

enum class Orientation { AUTO, PORTRAIT, LANDSCAPE }

data class Appearance(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val language: Language = Language.SYSTEM,
    val orientation: Orientation = Orientation.AUTO,
)

/** Nilai simpanan yang tidak dikenal kembali ke [default]. */
inline fun <reified T : Enum<T>> parseChoice(name: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default

/** Mode private selalu gelap. */
fun isDark(theme: ThemeMode, systemDark: Boolean, isPrivate: Boolean): Boolean = when {
    isPrivate -> true
    theme == ThemeMode.SYSTEM -> systemDark
    else -> theme == ThemeMode.DARK
}
