package com.udyne.browser.settings

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.site.BrowserOptions
import com.udyne.browser.site.SiteViewModel
import com.udyne.browser.start.StartPageViewModel
import com.udyne.browser.ui.components.SegmentedControl
import com.udyne.browser.ui.theme.fdp

/** Jelajah: bookmark, history, dan data penjelajahan. */
@Composable
fun ExploreTab(
    start: StartPageViewModel,
    site: SiteViewModel,
    isPrivate: Boolean,
    onOpen: (String) -> Unit,
    onDataCleared: () -> Unit,
) {
    var page by rememberSaveable { mutableStateOf(0) }
    val pages = listOf(R.string.bookmarks, R.string.history, R.string.tab_data)
    Column(verticalArrangement = Arrangement.spacedBy(12.fdp)) {
        Box(Modifier.padding(horizontal = 16.fdp)) {
            SegmentedControl(pages.map { stringResource(it) }, page) { page = it }
        }
        when (page) {
            0 -> BookmarkList(start, isPrivate, onOpen)
            1 -> HistoryList(onOpen)
            else -> Box(Modifier.padding(horizontal = 16.fdp)) {
                BrowserOptions(site, onDataCleared)
            }
        }
    }
}
