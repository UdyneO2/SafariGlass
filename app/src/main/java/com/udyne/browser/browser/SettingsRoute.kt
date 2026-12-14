package com.udyne.browser.browser

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.udyne.browser.history.HistoryStore
import com.udyne.browser.settings.AboutTab
import com.udyne.browser.settings.DownloadsTab
import com.udyne.browser.settings.ExploreTab
import com.udyne.browser.settings.SettingsScreen
import com.udyne.browser.settings.SiteTab
import com.udyne.browser.settings.TAB_DOWNLOADS
import com.udyne.browser.settings.TAB_EXPLORE
import com.udyne.browser.settings.TAB_SITE
import com.udyne.browser.site.SiteRules
import com.udyne.browser.site.SiteViewModel
import com.udyne.browser.start.StartPageViewModel
import com.udyne.browser.tabs.Tab

/** Menghubungkan layar pengaturan dengan tab aktif. [onTab] -1 menutup layar. */
@Composable
fun Settings(
    viewModel: BrowserViewModel,
    site: SiteViewModel,
    tab: Tab,
    selected: Int,
    onTab: (Int) -> Unit,
) {
    val context = LocalContext.current
    val state by tab.state.collectAsStateWithLifecycle()
    val dns by viewModel.dns.collectAsStateWithLifecycle()
    val start: StartPageViewModel = viewModel()
    val web = { viewModel.web(tab, context, site) }
    val open: (String) -> Unit = {
        web().load(it)
        onTab(-1)
    }
    val reload = { web().reload() }
    val host = Uri.parse(state.url).host?.let(SiteRules::hostKey)
    AppTheme(state.isPrivate) {
        SettingsScreen(selected, onTab, onClose = { onTab(-1) }) { page ->
            when (page) {
                TAB_SITE -> SiteTab(site, host, dns, viewModel::setDns, reload)
                TAB_DOWNLOADS -> DownloadsTab()
                TAB_EXPLORE -> ExploreTab(start, site, state.isPrivate, open) {
                    HistoryStore.of(context).clear()
                    reload()
                }
                else -> AboutTab()
            }
        }
    }
}
