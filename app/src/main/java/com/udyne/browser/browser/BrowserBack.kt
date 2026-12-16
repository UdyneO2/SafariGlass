package com.udyne.browser.browser

import android.app.Activity
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.udyne.browser.R

@Composable
fun BrowserBack(
    web: WebController,
    state: BrowserState,
    editing: Boolean,
    fullscreen: Boolean,
    onCancelEdit: () -> Unit,
    onLeaveFullscreen: () -> Unit,
) {
    val context = LocalContext.current
    var lastPress by remember { mutableLongStateOf(-10_000L) }
    BackHandler {
        val now = SystemClock.elapsedRealtime()
        val hasPage = state.url.isNotEmpty() || state.error != null
        val canGoBack = state.canGoBack || web.coversPage
        when (backStep(fullscreen, editing, hasPage, canGoBack, now - lastPress)) {
            BackStep.LEAVE_FULLSCREEN -> onLeaveFullscreen()
            BackStep.CANCEL_EDIT -> onCancelEdit()
            BackStep.PAGE_BACK -> web.goBack()
            BackStep.HOME -> web.goHome()
            BackStep.CONFIRM_EXIT -> {
                lastPress = now
                context.toast(R.string.back_again)
            }
            BackStep.EXIT -> (context as? Activity)?.finish()
        }
    }
}

/** Menyembunyikan status bar dan bilah navigasi; geser dari tepi untuk melihat sebentar. */
@Composable
fun ImmersiveBars(hidden: Boolean) {
    val view = LocalView.current
    val window = (LocalContext.current as? Activity)?.window
    DisposableEffect(window, hidden) {
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val bars = WindowInsetsCompat.Type.systemBars()
        if (hidden) {
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(bars)
        }
        onDispose { if (hidden) controller?.show(bars) }
    }
}
