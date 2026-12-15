package com.udyne.browser.browser

import android.content.Context
import androidx.compose.foundation.background
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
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
import com.udyne.browser.data.BarPosition
import com.udyne.browser.start.HomeBackdrop
import com.udyne.browser.ui.components.LocalBackdrop
import com.udyne.browser.ui.components.rememberAppearance
import com.udyne.browser.ui.theme.fdp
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
    immersive: Boolean,
) {
    var barHeight by remember { mutableIntStateOf(0) }
    val appearance = rememberAppearance()
    // Layar penuh selalu memakai pill di bawah, apa pun posisi bar.
    val top = appearance.barPosition == BarPosition.TOP && !immersive
    val shown = if (appearance.autoPill || immersive) state else state.copy(barCollapsed = false)
    val showsPage = !editing && state.url.isNotEmpty() && state.error == null
    val typing = showsPage && WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val backdrop = rememberBackdrop()
    val background = MaterialTheme.colorScheme.background
    val topSpace = if (top) TOP_BAR_SPACE.fdp else 0.fdp
    Box(Modifier.fillMaxSize().background(background)) {
        // Halaman mulai di bawah status bar; insetnya nol saat layar penuh.
        val below = Modifier.fillMaxSize().statusBarsPadding().padding(top = topSpace)
        val page = if (editing) below else below.imePadding()
        AndroidView(factory = { refreshable(it, web) }, modifier = page)
        // Hanya konten Compose yang direkam untuk kaca; merekam WebView membuatnya berkedip.
        if (!showsPage) {
            val bottom = with(LocalDensity.current) { barHeight.toDp() }
            Box(Modifier.fillMaxSize().backdropSource(backdrop)) {
                // Latar menutup seluruh layar, termasuk di balik status bar dan bilah.
                if (state.url.isEmpty() || editing) HomeBackdrop(Modifier.fillMaxSize())
                else Box(Modifier.fillMaxSize().background(background))
                val content = Modifier.fillMaxSize().statusBarsPadding()
                Box(content.padding(top = topSpace, bottom = bottom)) {
                    PageOverlay(state, editing, { web.load(state.url) }, actions)
                }
            }
        }
        CompositionLocalProvider(LocalBackdrop provides backdrop.takeUnless { showsPage }) {
            if (top) {
                val toolbar = !shown.barCollapsed && !editing && !typing
                TopBars(shown, editing, draft, menu, actions, toolbar) { barHeight = it }
            } else if (!typing) {
                BottomBar(
                    shown, editing, draft, menu, actions,
                    onExpandedHeight = { barHeight = it },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}

/** Tarik ke bawah untuk memuat ulang; aktif hanya saat halaman berada di paling atas. */
private fun refreshable(context: Context, web: WebController) = SwipeRefreshLayout(context).apply {
    addView(web.detachedView())
    setOnChildScrollUpCallback { _, _ -> web.webView.scrollY > 0 }
    setOnRefreshListener {
        web.reload()
        isRefreshing = false
    }
}
