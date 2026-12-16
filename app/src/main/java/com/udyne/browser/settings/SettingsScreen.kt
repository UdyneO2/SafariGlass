package com.udyne.browser.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.udyne.browser.R
import com.udyne.browser.ui.components.slide
import com.udyne.browser.start.SheetHeader
import com.udyne.browser.ui.components.BottomTabItem
import com.udyne.browser.ui.components.LiquidBottomTabs
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

const val TAB_GENERAL = 0
const val TAB_DISPLAY = 1
const val TAB_ADVANCED = 2
const val TAB_MORE = 3

private val TABS = listOf(
    BottomTabItem(R.drawable.ic_settings, R.string.tab_general),
    BottomTabItem(R.drawable.ic_text_size, R.string.tab_display),
    BottomTabItem(R.drawable.ic_shield, R.string.tab_advanced),
    BottomTabItem(R.drawable.ic_info, R.string.tab_more),
)

/** Ruang di bawah daftar agar baris terakhir tidak tertutup kapsul tab. */
@Composable
fun tabBarSpace() =
    84.fdp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

@Composable
fun listBottomSpace() =
    16.fdp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

/** Layar penuh; [content] adalah isi tab yang sedang dipilih. */
@Composable
fun SettingsScreen(
    tab: Int,
    onTab: (Int) -> Unit,
    onClose: () -> Unit,
    content: @Composable (Int, String) -> Unit,
) {
    BackHandler(onBack = onClose)
    var query by rememberSaveable { mutableStateOf("") }
    val backdrop = rememberLayerBackdrop()
    Box(Modifier.fillMaxSize()) {
        Page(
            stringResource(R.string.settings), onClose, Modifier.layerBackdrop(backdrop),
            search = { SettingsSearch(query) { query = it } },
        ) {
            // Isi tab bergeser searah perpindahan kapsul.
            AnimatedContent(
                targetState = tab,
                transitionSpec = { slide(forward = targetState > initialState) },
                label = "settingsTab",
            ) { content(it, query) }
        }
        LiquidBottomTabs(
            items = TABS,
            selected = tab,
            onSelect = onTab,
            backdrop = backdrop,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.fdp, vertical = 12.fdp)
                .widthIn(max = 480.fdp)
                .fillMaxWidth(),
        )
    }
}

/** Layar daftar penuh tanpa kapsul tab: Halaman, Unduhan, Akun, Log. */
@Composable
fun ListScreen(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    BackHandler(onBack = onClose)
    Page(title, onClose, content = content)
}

@Composable
private fun Page(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    search: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(barColors.grouped)
            .statusBarsPadding()
            .imePadding(),
    ) {
        Box(Modifier.padding(horizontal = 8.fdp)) { SheetHeader(title, onClose) }
        search()
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
    }
}
