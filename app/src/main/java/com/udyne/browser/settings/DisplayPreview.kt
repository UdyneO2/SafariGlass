package com.udyne.browser.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import com.udyne.browser.R
import com.udyne.browser.browser.BrowserActions
import com.udyne.browser.browser.BrowserState
import com.udyne.browser.browser.ExpandedBar
import com.udyne.browser.browser.MenuInfo
import com.udyne.browser.data.Appearance
import com.udyne.browser.data.BarPosition
import com.udyne.browser.start.HomeBackdrop
import com.udyne.browser.ui.components.LocalBackdrop
import com.udyne.browser.ui.components.SegmentedControl
import com.udyne.browser.ui.components.backdropSource
import com.udyne.browser.ui.components.rememberBackdrop
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

private val PREVIEW_MENU = MenuInfo(hasPage = true, textZoom = 100, desktop = false, blocking = true)

private val PREVIEW_ACTIONS = BrowserActions(
    reload = { }, back = { }, forward = { }, share = { }, zoom = { },
    toggleBlocking = { }, open = { }, toggleDesktop = { },
)

/**
 * Pratinjau memakai bilah asli aplikasi, jadi gaya, posisi, tombol, dan tema persis seperti
 * yang sedang aktif. Semua tombolnya tidak melakukan apa pun.
 */
@Composable
fun BrowserPreview(appearance: Appearance) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val shape = RoundedCornerShape(14.fdp)
    val labels = listOf(R.string.preview_home, R.string.preview_browse)
    Column(verticalArrangement = Arrangement.spacedBy(8.fdp)) {
        SegmentedControl(labels.map { stringResource(it) }, mode) { mode = it }
        Box(
            Modifier
                .fillMaxWidth()
                .height(260.fdp)
                .clip(shape)
                .border(1.fdp, barColors.glassBorder, shape),
        ) {
            val backdrop = rememberBackdrop()
            val home = mode == 0
            Box(Modifier.fillMaxSize().backdropSource(backdrop)) {
                if (home) HomeBackdrop(Modifier.fillMaxSize()) else PageLines()
            }
            val state = if (home) BrowserState() else BrowserState(url = "https://domain.com", title = "domain.com")
            CompositionLocalProvider(LocalBackdrop provides backdrop) {
                Box(
                    Modifier
                        .align(if (appearance.barPosition == BarPosition.TOP) Alignment.TopCenter else Alignment.BottomCenter)
                        .consumeWindowInsets(WindowInsets.systemBars.union(WindowInsets.ime)),
                ) {
                    ExpandedBar(
                        state, false, TextFieldValue(), PREVIEW_MENU, PREVIEW_ACTIONS,
                        onHeight = { }, fieldModifier = Modifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun PageLines() {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.fdp),
            modifier = Modifier.padding(16.fdp),
        ) {
            repeat(8) { i ->
                Box(
                    Modifier.fillMaxWidth(if (i % 2 == 0) 0.9f else 0.6f).height(8.fdp)
                        .background(barColors.glass, CircleShape),
                )
            }
        }
    }
}
