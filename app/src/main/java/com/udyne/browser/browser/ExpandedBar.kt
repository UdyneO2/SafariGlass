package com.udyne.browser.browser

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.input.TextFieldValue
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
        if (!editing) Toolbar(state, actions)
    }
}
