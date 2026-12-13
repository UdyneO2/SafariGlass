package com.udyne.browser.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun BrowserScreen(
    state: BrowserState,
    editing: Boolean,
    draft: TextFieldValue,
    menu: MenuInfo,
    actions: BrowserActions,
    web: WebController,
) {
    var barHeight by remember { mutableIntStateOf(0) }
    val navigationInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Ukuran WebView berubah sekali saja; animasi berjalan di lapisan bar.
    val bottomSpace = if (state.barCollapsed && !editing) {
        navigationInset
    } else {
        with(LocalDensity.current) { barHeight.toDp() }
    }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.fillMaxSize().statusBarsPadding().padding(bottom = bottomSpace)) {
            AndroidView(factory = { web.detachedView() }, modifier = Modifier.fillMaxSize())
            PageOverlay(state, editing, { web.load(state.url) }, actions.open)
        }
        BottomBar(
            state, editing, draft, menu, actions,
            onExpandedHeight = { barHeight = it },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
