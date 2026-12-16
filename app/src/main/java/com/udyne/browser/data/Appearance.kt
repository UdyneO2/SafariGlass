package com.udyne.browser.data

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class Language(val tag: String) { SYSTEM(""), ID("id"), EN("en") }

enum class Orientation { AUTO, PORTRAIT, LANDSCAPE }

data class Appearance(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val language: Language = Language.SYSTEM,
    val orientation: Orientation = Orientation.AUTO,
    val barPosition: BarPosition = BarPosition.BOTTOM,
    val barStyle: BarStyle = BarStyle.GLASS,
    val autoPill: Boolean = true,
    val toolbar: List<ToolbarItem> = Toolbar.default,
    val background: HomeBackground = HomeBackground.GRADIENT,
    /** Berubah setiap foto latar diganti agar gambar dimuat ulang. */
    val photoVersion: Long = 0,
    /** Skala teks aplikasi dalam persen. */
    val textScale: Int = 100,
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
