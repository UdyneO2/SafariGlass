package com.udyne.browser.browser

import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import com.udyne.browser.R
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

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
    Surface(color = barColors.bar, modifier = Modifier.onSizeChanged { onHeight(it.height) }) {
        Column(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars)),
        ) {
            HorizontalDivider(thickness = 1.fdp / 2, color = barColors.separator)
            if (state.isLoading) {
                LinearProgressIndicator(
                    progress = { state.progress / 100f },
                    modifier = Modifier.fillMaxWidth().height(2.fdp),
                )
            }
            Spacer(Modifier.height(8.fdp))
            AddressBar(state, editing, draft, menu, actions, fieldModifier)
            if (!editing) Toolbar(state, actions)
            Spacer(Modifier.height(8.fdp))
        }
    }
}

/** Jarak ikon mengikuti frame: pusat ikon 32px dari tepi layar. */
@Composable
private fun Toolbar(state: BrowserState, actions: BrowserActions) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(top = 4.fdp).padding(horizontal = 8.fdp),
    ) {
        ToolbarButton(R.drawable.ic_back, R.string.back, state.canGoBack, actions.back)
        ToolbarButton(R.drawable.ic_forward, R.string.forward, state.canGoForward, actions.forward)
        ToolbarButton(R.drawable.ic_share, R.string.share, state.url.isNotEmpty(), actions.share)
        // Bookmark aktif pada tahap 4.
        ToolbarButton(R.drawable.ic_bookmarks, R.string.bookmarks, false) {}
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
