package com.udyne.browser.browser

import android.content.Context
import android.net.Uri
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.udyne.browser.R
import com.udyne.browser.accounts.AccountList
import com.udyne.browser.history.HistoryStore
import com.udyne.browser.settings.AdvancedTab
import com.udyne.browser.settings.MoreTab
import com.udyne.browser.settings.PagesList
import com.udyne.browser.settings.TAB_ADVANCED
import com.udyne.browser.settings.DisplayTab
import com.udyne.browser.settings.DownloadList
import com.udyne.browser.settings.GeneralActions
import com.udyne.browser.settings.GeneralTab
import com.udyne.browser.log.AppLog
import com.udyne.browser.settings.ListScreen
import com.udyne.browser.settings.LogList
import com.udyne.browser.settings.SettingsScreen
import com.udyne.browser.settings.TAB_DISPLAY
import com.udyne.browser.settings.TAB_GENERAL
import com.udyne.browser.settings.listBottomSpace
import com.udyne.browser.site.CLEAR_ALL
import com.udyne.browser.userscript.UserScriptList
import com.udyne.browser.site.CLEAR_CACHE
import com.udyne.browser.site.CLEAR_COOKIES
import com.udyne.browser.site.CLEAR_HISTORY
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
        accounts = { onOverlay(Overlay.ACCOUNTS) },
        siteChanged = reload,
        dataCleared = { kinds ->
            clearData(context, site, kinds)
            reload()
        },
    )
    AppTheme(state.isPrivate) {
        SettingsScreen(selected, onTab, onClose = { onOverlay(Overlay.NONE) }) { page, query ->
            when (page) {
                TAB_GENERAL -> GeneralTab(site, host, dns, blocking, prefs, general, query)
                TAB_DISPLAY -> DisplayTab()
                TAB_ADVANCED -> AdvancedTab(allowHttp, prefs, viewModel::setBrowsing, query) {
                    viewModel.setAllowHttp(!allowHttp)
                }
                else -> MoreTab(query, onLog = { onOverlay(Overlay.LOG) }) {
                    onOverlay(Overlay.SCRIPTS)
                }
            }
        }
    }
}

private fun clearData(context: Context, site: SiteViewModel, kinds: Int) {
    if (kinds and CLEAR_HISTORY != 0) HistoryStore.of(context).clear()
    // Cache milik seluruh aplikasi, jadi cukup lewat WebView sementara.
    if (kinds and CLEAR_CACHE != 0) WebView(context).apply { clearCache(true) }.destroy()
    if (kinds and CLEAR_COOKIES != 0) site.clearData(permissions = kinds == CLEAR_ALL)
}

/** Layar Halaman, Unduhan, Akun, atau Log. */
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
        Overlay.BOOKMARKS -> R.string.pages
        Overlay.ACCOUNTS -> R.string.accounts
        Overlay.SCRIPTS -> R.string.userscripts
        Overlay.LOG -> R.string.log
        else -> R.string.downloads
    }
    // Akun dan Log dibuka dari Pengaturan, jadi ditutup kembali ke sana.
    val fromSettings = page == Overlay.ACCOUNTS || page == Overlay.SCRIPTS || page == Overlay.LOG
    val back = if (fromSettings) Overlay.SETTINGS else Overlay.NONE
    AppTheme(state.isPrivate) {
        ListScreen(stringResource(title), onClose = { onOverlay(back) }) {
            when (page) {
                Overlay.BOOKMARKS -> PagesList(start, state.isPrivate, listBottomSpace(), open)
                Overlay.ACCOUNTS -> UnlockGate({ onOverlay(Overlay.SETTINGS) }) {
                    AccountList(listBottomSpace())
                }
                Overlay.SCRIPTS -> UserScriptList(listBottomSpace())
                Overlay.LOG -> LogList(listBottomSpace()) {
                    AppLog.setDeveloper(context, false)
                    onOverlay(Overlay.SETTINGS)
                }
                else -> DownloadList(listBottomSpace())
            }
        }
    }
}
