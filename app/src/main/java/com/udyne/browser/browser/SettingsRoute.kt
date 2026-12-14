package com.udyne.browser.browser

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.udyne.browser.R
import com.udyne.browser.history.HistoryStore
import com.udyne.browser.settings.AboutTab
import com.udyne.browser.settings.AdvancedTab
import com.udyne.browser.settings.BookmarkList
import com.udyne.browser.settings.DisplayTab
import com.udyne.browser.settings.DownloadList
import com.udyne.browser.settings.GeneralActions
import com.udyne.browser.settings.GeneralTab
import com.udyne.browser.settings.HistoryList
import com.udyne.browser.log.AppLog
import com.udyne.browser.settings.ListScreen
import com.udyne.browser.settings.LogList
import com.udyne.browser.settings.SettingsScreen
import com.udyne.browser.settings.TAB_ADVANCED
import com.udyne.browser.settings.TAB_DISPLAY
import com.udyne.browser.settings.TAB_GENERAL
import com.udyne.browser.settings.listBottomSpace
import com.udyne.browser.site.SiteRules
import com.udyne.browser.site.SiteViewModel
import com.udyne.browser.start.StartPageViewModel
import com.udyne.browser.tabs.Tab

/** Menghubungkan layar pengaturan dengan tab aktif. */
@Composable
fun Settings(
    viewModel: BrowserViewModel,
    site: SiteViewModel,
    tab: Tab,
    selected: Int,
    onTab: (Int) -> Unit,
    onOverlay: (Overlay) -> Unit,
) {
    val context = LocalContext.current
    val state by tab.state.collectAsStateWithLifecycle()
    val dns by viewModel.dns.collectAsStateWithLifecycle()
    val blocking by viewModel.blocking.collectAsStateWithLifecycle()
    val allowHttp by viewModel.allowHttp.collectAsStateWithLifecycle()
    val prefs by viewModel.browsingPrefs.collectAsStateWithLifecycle()
    val reload = { viewModel.web(tab, context, site).reload() }
    val host = Uri.parse(state.url).host?.let(SiteRules::hostKey)
    val general = GeneralActions(
        dns = viewModel::setDns,
        toggleBlocking = {
            viewModel.toggleBlocking()
            reload()
        },
        browsing = viewModel::setBrowsing,
        history = { onOverlay(Overlay.HISTORY) },
        siteChanged = reload,
        dataCleared = {
            HistoryStore.of(context).clear()
            reload()
        },
    )
    AppTheme(state.isPrivate) {
        SettingsScreen(selected, onTab, onClose = { onOverlay(Overlay.NONE) }) { page ->
            when (page) {
                TAB_GENERAL -> GeneralTab(site, host, dns, blocking, prefs, general)
                TAB_DISPLAY -> DisplayTab()
                TAB_ADVANCED -> AdvancedTab(allowHttp, prefs, viewModel::setBrowsing) {
                    viewModel.setAllowHttp(!allowHttp)
                }
                else -> AboutTab { onOverlay(Overlay.LOG) }
            }
        }
    }
}

/** Layar Bookmark, Riwayat, atau Unduhan. */
@Composable
fun ListPage(
    viewModel: BrowserViewModel,
    site: SiteViewModel,
    tab: Tab,
    page: Overlay,
    onOverlay: (Overlay) -> Unit,
) {
    val context = LocalContext.current
    val state by tab.state.collectAsStateWithLifecycle()
    val start: StartPageViewModel = viewModel()
    val open: (String) -> Unit = {
        viewModel.web(tab, context, site).load(it)
        onOverlay(Overlay.NONE)
    }
    val title = when (page) {
        Overlay.BOOKMARKS -> R.string.bookmarks
        Overlay.HISTORY -> R.string.history
        Overlay.LOG -> R.string.log
        else -> R.string.downloads
    }
    // Riwayat dan Log dibuka dari Pengaturan, jadi ditutup kembali ke sana.
    val fromSettings = page == Overlay.HISTORY || page == Overlay.LOG
    val back = if (fromSettings) Overlay.SETTINGS else Overlay.NONE
    AppTheme(state.isPrivate) {
        ListScreen(stringResource(title), onClose = { onOverlay(back) }) {
            when (page) {
                Overlay.BOOKMARKS -> BookmarkList(start, state.isPrivate, listBottomSpace(), open)
                Overlay.HISTORY -> HistoryList(listBottomSpace(), open)
                Overlay.LOG -> LogList(listBottomSpace()) {
                    AppLog.setDeveloper(context, false)
                    onOverlay(Overlay.SETTINGS)
                }
                else -> DownloadList(listBottomSpace())
            }
        }
    }
}
