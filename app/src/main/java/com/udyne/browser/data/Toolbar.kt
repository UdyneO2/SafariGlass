package com.udyne.browser.data

enum class BarPosition { BOTTOM, COMPACT, TOP }

enum class BarStyle { GLASS, SOLID }

enum class HomeBackground { GRADIENT, PLAIN, PHOTO }

enum class ToolbarItem { BACK, FORWARD, SHARE, PAGES, TABS, RELOAD, NEW_TAB, HOME, DOWNLOADS }

const val MAX_TOOLBAR = 5

/** Susunan tombol toolbar. Tombol Tab selalu ada karena tidak ada jalan lain ke daftar tab. */
object Toolbar {
    val default = listOf(
        ToolbarItem.BACK, ToolbarItem.FORWARD, ToolbarItem.SHARE, ToolbarItem.PAGES, ToolbarItem.TABS,
    )

    fun decode(text: String?): List<ToolbarItem> {
        val items = text?.split(',').orEmpty()
            .mapNotNull { name -> ToolbarItem.entries.firstOrNull { it.name == name } }
            .distinct()
            .take(MAX_TOOLBAR)
        return if (ToolbarItem.TABS in items) items else default
    }

    fun encode(items: List<ToolbarItem>) = items.joinToString(",") { it.name }

    fun toggle(items: List<ToolbarItem>, item: ToolbarItem): List<ToolbarItem> = when {
        item == ToolbarItem.TABS -> items
        item in items -> items - item
        items.size < MAX_TOOLBAR -> items + item
        else -> items
    }

    fun move(items: List<ToolbarItem>, item: ToolbarItem, delta: Int): List<ToolbarItem> {
        val from = items.indexOf(item)
        if (from < 0) return items
        val to = (from + delta).coerceIn(0, items.lastIndex)
        return items.toMutableList().apply { add(to, removeAt(from)) }
    }
}
