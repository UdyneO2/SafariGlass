package com.udyne.browser.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.viewinterop.AndroidView
import com.udyne.browser.ui.components.LocalBackdrop
import com.udyne.browser.ui.components.backdropSource
import com.udyne.browser.ui.components.rememberBackdrop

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
    val showsPage = !editing && state.url.isNotEmpty() && state.error == null
    val typing = showsPage && WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val backdrop = rememberBackdrop()
    val background = MaterialTheme.colorScheme.background
    Box(Modifier.fillMaxSize().background(background)) {
        // Halaman mulai di bawah status bar; insetnya nol saat layar penuh.
        val below = Modifier.fillMaxSize().statusBarsPadding()
        val page = if (editing) below else below.imePadding()
        AndroidView(factory = { web.detachedView() }, modifier = page)
        // Hanya konten Compose yang direkam untuk kaca; merekam WebView membuatnya berkedip.
        if (!showsPage) {
            val bottom = with(LocalDensity.current) { barHeight.toDp() }
            Box(Modifier.fillMaxSize().backdropSource(backdrop).background(background)) {
                Box(Modifier.fillMaxSize().statusBarsPadding().padding(bottom = bottom)) {
                    PageOverlay(state, editing, { web.load(state.url) }, actions)
                }
            }
        }
        if (typing) return@Box
        CompositionLocalProvider(LocalBackdrop provides backdrop.takeUnless { showsPage }) {
            BottomBar(
                state, editing, draft, menu, actions,
                onExpandedHeight = { barHeight = it },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
