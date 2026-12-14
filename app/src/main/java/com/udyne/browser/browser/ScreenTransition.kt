package com.udyne.browser.browser

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.udyne.browser.ui.components.MOTION_MS
import com.udyne.browser.ui.components.slide

data class Screen(val overlay: Overlay, val switching: Boolean) {
    /** Makin besar makin dalam; menentukan arah geser. */
    val depth: Int
        get() = when (overlay) {
            Overlay.NONE -> if (switching) 1 else 0
            Overlay.HISTORY, Overlay.LOG -> 2
            else -> 1
        }
}

@Composable
fun ScreenTransition(screen: Screen, content: @Composable (Screen) -> Unit) {
    AnimatedContent(
        targetState = screen,
        transitionSpec = {
            // Pemilih tab membesar-mengecil; layar lain bergeser.
            if (targetState.switching || initialState.switching) {
                (scaleIn(tween(MOTION_MS), initialScale = 0.94f) + fadeIn(tween(MOTION_MS)))
                    .togetherWith(
                        scaleOut(tween(MOTION_MS), targetScale = 0.94f) +
                            fadeOut(tween(MOTION_MS / 2)),
                    )
            } else {
                slide(forward = targetState.depth > initialState.depth)
            }
        },
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        label = "screen",
    ) { content(it) }
}
