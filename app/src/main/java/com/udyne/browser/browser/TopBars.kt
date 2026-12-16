package com.udyne.browser.browser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.input.TextFieldValue
import com.udyne.browser.ui.theme.fdp

/** Ruang yang dipakai kolom alamat di atas: tinggi 48 ditambah jarak 8 di atas dan bawah. */
const val TOP_BAR_SPACE = 64

/**
 * Tata letak alamat di atas: kolom alamat tetap di tempat agar halaman tidak berubah ukuran,
 * hanya toolbar bawah yang disembunyikan saat digulir.
 */
@Composable
fun BoxScope.TopBars(
    state: BrowserState,
    editing: Boolean,
    draft: TextFieldValue,
    menu: MenuInfo,
    actions: BrowserActions,
    showToolbar: Boolean,
    onToolbarHeight: (Int) -> Unit,
) {
    Box(
        Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(horizontal = 16.fdp, vertical = 8.fdp),
    ) {
        AddressBar(state, editing, draft, menu, actions, Modifier)
    }
    AnimatedVisibility(
        showToolbar,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
        modifier = Modifier.align(Alignment.BottomCenter),
    ) {
        Box(
            Modifier
                .onSizeChanged { onToolbarHeight(it.height) }
                .navigationBarsPadding()
                .padding(horizontal = 16.fdp, vertical = 8.fdp),
        ) {
            Toolbar(state, actions)
        }
    }
}
