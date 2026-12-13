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
import com.udyne.browser.ui.theme.fdp

private const val PILL_SPACE = 56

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
    val showsPage = !editing && state.url.isNotEmpty() && state.error == null
    // Ukuran WebView tidak berubah saat scroll; hanya halaman pendek yang diberi ruang penuh.
    val bottomSpace = if (showsPage && state.scrollable) {
        navigationInset + PILL_SPACE.fdp
    } else {
        with(LocalDensity.current) { barHeight.toDp() }
    }
    val backdrop = rememberBackdrop()
    val background = MaterialTheme.colorScheme.background
    Box(Modifier.fillMaxSize().background(background)) {
        val page = Modifier.fillMaxSize().statusBarsPadding().padding(bottom = bottomSpace)
        Box(page) {
            AndroidView(factory = { web.detachedView() }, modifier = Modifier.fillMaxSize())
        }
        // Hanya konten Compose yang direkam untuk kaca; merekam WebView membuatnya berkedip.
        if (!showsPage) {
            Box(Modifier.fillMaxSize().backdropSource(backdrop).background(background)) {
                Box(page) { PageOverlay(state, editing, { web.load(state.url) }, actions.open) }
            }
        }
        CompositionLocalProvider(LocalBackdrop provides backdrop.takeUnless { showsPage }) {
            BottomBar(
                state, editing, draft, menu, actions,
                onExpandedHeight = { barHeight = it },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
