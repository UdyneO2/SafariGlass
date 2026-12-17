package com.udyne.browser.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ToolbarTest {
    private val all = Toolbar.default

    @Test
    fun tabsButtonCannotBeRemoved() = assertEquals(all, Toolbar.toggle(all, ToolbarItem.TABS))

    @Test
    fun limitIsEnforced() = assertEquals(all, Toolbar.toggle(all, ToolbarItem.HOME))

    @Test
    fun removeThenAdd() {
        val fewer = Toolbar.toggle(all, ToolbarItem.SHARE)
        assertEquals(4, fewer.size)
        assertEquals(fewer + ToolbarItem.HOME, Toolbar.toggle(fewer, ToolbarItem.HOME))
    }

    @Test
    fun moveStaysInRange() {
        assertEquals(all, Toolbar.move(all, ToolbarItem.BACK, -1))
        assertEquals(ToolbarItem.BACK, Toolbar.move(all, ToolbarItem.BACK, 1)[1])
    }

    @Test
    fun decodeWithoutTabsFallsBackToDefault() =
        assertEquals(all, Toolbar.decode("BACK,HOME,garbage"))
}
