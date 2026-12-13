package com.udyne.browser.browser

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import com.udyne.browser.R
import com.udyne.browser.ui.components.GlassSurface
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

/** Dua kapsul kaca melayang: alamat di atas, tombol navigasi di bawah. */
@Composable
fun ExpandedBar(
    state: BrowserState,
    editing: Boolean,
    draft: TextFieldValue,
    menu: MenuInfo,
    actions: BrowserActions,
    onHeight: (Int) -> Unit,
    fieldModifier: Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.fdp),
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { onHeight(it.height) }
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            .padding(horizontal = 16.fdp, vertical = 8.fdp),
    ) {
        AddressBar(state, editing, draft, menu, actions, fieldModifier)
        if (!editing) {
            GlassSurface(Modifier.fillMaxWidth().height(50.fdp)) { Toolbar(state, actions) }
        }
    }
}

@Composable
private fun Toolbar(state: BrowserState, actions: BrowserActions) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 12.fdp),
    ) {
        ToolbarButton(R.drawable.ic_back, R.string.back, state.canGoBack, actions.back)
        ToolbarButton(R.drawable.ic_forward, R.string.forward, state.canGoForward, actions.forward)
        ToolbarButton(R.drawable.ic_share, R.string.share, state.url.isNotEmpty(), actions.share)
        ToolbarButton(R.drawable.ic_bookmarks, R.string.bookmarks, true, actions.showBookmarks)
        ToolbarButton(R.drawable.ic_tabs, R.string.tabs, true, actions.showTabs)
    }
}

@Composable
private fun ToolbarButton(icon: Int, label: Int, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(label),
            tint = if (enabled) MaterialTheme.colorScheme.primary else barColors.disabled,
            modifier = Modifier.size(24.fdp),
        )
    }
}
