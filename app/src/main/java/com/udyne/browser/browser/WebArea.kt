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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.udyne.browser.ui.components.LocalBackdrop
import com.udyne.browser.ui.components.backdropSource
import com.udyne.browser.ui.components.rememberBackdrop
import com.udyne.browser.ui.theme.fdp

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
    // Halaman mengalir di belakang kaca; di ujung halaman diberi ruang agar tidak tertutup.
    val bottomSpace = when {
        showsPage && !state.atEnd -> 0.dp
        state.barCollapsed && !editing -> navigationInset + 56.fdp
        else -> with(LocalDensity.current) { barHeight.toDp() }
    }
    val backdrop = rememberBackdrop()
    Box(Modifier.fillMaxSize()) {
        val background = MaterialTheme.colorScheme.background
        Box(Modifier.fillMaxSize().backdropSource(backdrop).background(background)) {
            Box(Modifier.fillMaxSize().statusBarsPadding().padding(bottom = bottomSpace)) {
                AndroidView(factory = { web.detachedView() }, modifier = Modifier.fillMaxSize())
                PageOverlay(state, editing, { web.load(state.url) }, actions.open)
            }
        }
        CompositionLocalProvider(LocalBackdrop provides backdrop) {
            BottomBar(
                state, editing, draft, menu, actions,
                onExpandedHeight = { barHeight = it },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
