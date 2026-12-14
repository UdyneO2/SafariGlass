package com.udyne.browser.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.udyne.browser.R
import com.udyne.browser.start.SheetHeader
import com.udyne.browser.ui.components.BottomTabItem
import com.udyne.browser.ui.components.LiquidBottomTabs
import com.udyne.browser.ui.components.dotPattern
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

const val TAB_SITE = 0
const val TAB_DOWNLOADS = 1
const val TAB_EXPLORE = 2
const val TAB_ABOUT = 3

private val TABS = listOf(
    BottomTabItem(R.drawable.ic_globe, R.string.tab_site),
    BottomTabItem(R.drawable.ic_download, R.string.downloads),
    BottomTabItem(R.drawable.ic_compass, R.string.tab_explore),
    BottomTabItem(R.drawable.ic_info, R.string.tab_about),
)

/** Ruang di bawah daftar agar baris terakhir tidak tertutup kapsul tab. */
@Composable
fun tabBarSpace() =
    96.fdp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

/** Layar penuh; [content] adalah isi tab yang sedang dipilih. */
@Composable
fun SettingsScreen(
    tab: Int,
    onTab: (Int) -> Unit,
    onClose: () -> Unit,
    content: @Composable (Int) -> Unit,
) {
    BackHandler(onBack = onClose)
    val backdrop = rememberLayerBackdrop()
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(barColors.grouped)
                .dotPattern()
                .statusBarsPadding()
                .imePadding(),
        ) {
            Box(Modifier.padding(horizontal = 8.fdp)) {
                SheetHeader(stringResource(TABS[tab].label), onClose)
            }
            Box(Modifier.weight(1f).fillMaxWidth()) { content(tab) }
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
