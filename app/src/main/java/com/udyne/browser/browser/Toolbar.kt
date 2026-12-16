package com.udyne.browser.browser

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.data.BarPosition
import com.udyne.browser.data.ToolbarItem
import com.udyne.browser.ui.components.GlassSurface
import com.udyne.browser.ui.components.rememberAppearance
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

val ToolbarItem.icon: Int
    get() = when (this) {
        ToolbarItem.BACK -> R.drawable.ic_back
        ToolbarItem.FORWARD -> R.drawable.ic_forward
        ToolbarItem.SHARE -> R.drawable.ic_share
        ToolbarItem.PAGES -> R.drawable.ic_bookmarks
        ToolbarItem.TABS -> R.drawable.ic_tabs
        ToolbarItem.RELOAD -> R.drawable.ic_reload
        ToolbarItem.NEW_TAB -> R.drawable.ic_plus
        ToolbarItem.HOME -> R.drawable.ic_home
        ToolbarItem.DOWNLOADS -> R.drawable.ic_download
    }

val ToolbarItem.label: Int
    get() = when (this) {
        ToolbarItem.BACK -> R.string.back
        ToolbarItem.FORWARD -> R.string.forward
        ToolbarItem.SHARE -> R.string.share
        ToolbarItem.PAGES -> R.string.pages
        ToolbarItem.TABS -> R.string.tabs
        ToolbarItem.RELOAD -> R.string.reload
        ToolbarItem.NEW_TAB -> R.string.new_tab
        ToolbarItem.HOME -> R.string.home
        ToolbarItem.DOWNLOADS -> R.string.downloads
    }

/** Kapsul tombol navigasi sesuai susunan pilihan pengguna. */
@Composable
fun Toolbar(state: BrowserState, actions: BrowserActions) {
    val appearance = rememberAppearance()
    val items = appearance.toolbar
    val compact = appearance.barPosition == BarPosition.COMPACT
    GlassSurface(Modifier.fillMaxWidth().height(if (compact) 40.fdp else 50.fdp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.fdp),
        ) {
            items.forEach { ToolbarButton(it, state, actions, compact) }
        }
    }
}

@Composable
private fun ToolbarButton(
    item: ToolbarItem,
    state: BrowserState,
    actions: BrowserActions,
    compact: Boolean,
) {
    val enabled = when (item) {
        ToolbarItem.BACK -> state.canGoBack
        ToolbarItem.FORWARD -> state.canGoForward
        ToolbarItem.SHARE, ToolbarItem.RELOAD, ToolbarItem.HOME -> state.url.isNotEmpty()
        else -> true
    }
    val onClick = when (item) {
        ToolbarItem.BACK -> actions.back
        ToolbarItem.FORWARD -> actions.forward
        ToolbarItem.SHARE -> actions.share
        ToolbarItem.PAGES -> actions.showBookmarks
        ToolbarItem.TABS -> actions.showTabs
        ToolbarItem.RELOAD -> actions.reload
        ToolbarItem.NEW_TAB -> actions.newTab
        ToolbarItem.HOME -> actions.home
        ToolbarItem.DOWNLOADS -> actions.openDownloads
    }
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            painter = painterResource(item.icon),
            contentDescription = stringResource(item.label),
            tint = if (enabled) MaterialTheme.colorScheme.primary else barColors.disabled,
            modifier = Modifier.size(if (compact) 20.fdp else 24.fdp),
        )
    }
}
