package com.udyne.browser.browser

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue

/** Isi menu "AA". */
data class MenuInfo(
    val hasPage: Boolean,
    val textZoom: Int,
    val desktop: Boolean,
    val blocking: Boolean,
    val translated: Boolean = false,
)

data class BrowserActions(
    val startEdit: () -> Unit = { },
    val draftChange: (TextFieldValue) -> Unit = { _ -> },
    val submit: () -> Unit = { },
    val cancel: () -> Unit = { },
    val reload: () -> Unit,
    val back: () -> Unit,
    val forward: () -> Unit,
    val share: () -> Unit,
    val zoom: (Int) -> Unit,
    val toggleBlocking: () -> Unit,
    val expand: () -> Unit = { },
    val open: (String) -> Unit,
    val openSettings: () -> Unit = { },
    val openDownloads: () -> Unit = { },
    val showTabs: () -> Unit = { },
    val showBookmarks: () -> Unit = { },
    val downloadMany: () -> Unit = { },
    val collapse: () -> Unit = { },
    val addFavorite: () -> Unit = { },
    val savePage: () -> Unit = { },
    val newTab: () -> Unit = { },
    val home: () -> Unit = { },
    val playExternal: () -> Unit = { },
    val findInPage: () -> Unit = { },
    val showMedia: () -> Unit = { },
    val pip: () -> Unit = { },
    val translate: () -> Unit = { },
    val switchTab: (Int) -> Unit = { },
    val reader: () -> Unit = { },
    val fillAccount: () -> Unit = { },
    val toggleDesktop: () -> Unit,
)

/** Kolom alamat berubah bentuk menjadi pill melayang saat halaman di-scroll. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun BottomBar(
    state: BrowserState,
    editing: Boolean,
    draft: TextFieldValue,
    menu: MenuInfo,
    actions: BrowserActions,
    onExpandedHeight: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    SharedTransitionLayout(modifier) {
        AnimatedContent(
            targetState = state.barCollapsed && !editing,
            transitionSpec = {
                (fadeIn(tween(220)) togetherWith fadeOut(tween(160)))
                    .using(SizeTransform(clip = false))
            },
            contentAlignment = Alignment.BottomCenter,
            label = "bottomBar",
        ) { collapsed ->
            val morph = Modifier.sharedBounds(
                rememberSharedContentState(key = "address"),
                this@AnimatedContent,
            )
            if (collapsed) {
                FloatingPill(state, actions.expand, morph)
            } else {
                ExpandedBar(state, editing, draft, menu, actions, onExpandedHeight, morph)
            }
        }
    }
}
