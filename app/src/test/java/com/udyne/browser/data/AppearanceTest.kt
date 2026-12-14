package com.udyne.browser.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceTest {
    @Test
    fun unknownChoiceFallsBack() {
        assertTrue(parseChoice("BIRU", ThemeMode.SYSTEM) == ThemeMode.SYSTEM)
        assertTrue(parseChoice(null, Language.SYSTEM) == Language.SYSTEM)
        assertTrue(parseChoice("LANDSCAPE", Orientation.AUTO) == Orientation.LANDSCAPE)
    }

    @Test
    fun privateIsAlwaysDark() = assertTrue(isDark(ThemeMode.LIGHT, false, true))

    @Test
    fun themeOverridesSystem() {
        assertFalse(isDark(ThemeMode.LIGHT, true, false))
        assertTrue(isDark(ThemeMode.DARK, false, false))
        assertTrue(isDark(ThemeMode.SYSTEM, true, false))
    }
}
