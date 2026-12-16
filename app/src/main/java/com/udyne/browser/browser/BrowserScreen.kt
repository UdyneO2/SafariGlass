package com.udyne.browser.browser

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.udyne.browser.data.AppearanceStore
import com.udyne.browser.data.isDark
import com.udyne.browser.settings.TAB_GENERAL
import com.udyne.browser.site.SitePrompts
import com.udyne.browser.site.SiteViewModel
import com.udyne.browser.tabs.SwitcherActions
import com.udyne.browser.tabs.Tab
import com.udyne.browser.tabs.TabSwitcher
import com.udyne.browser.userscript.ScriptInstallDialog
import com.udyne.browser.ui.theme.PerambanTheme

/** Layar penuh di atas tab. */
enum class Overlay { NONE, SETTINGS, BOOKMARKS, DOWNLOADS, ACCOUNTS, SCRIPTS, LOG }

@Composable
fun BrowserRoute(viewModel: BrowserViewModel = viewModel()) {
    val site: SiteViewModel = viewModel()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeId by viewModel.activeId.collectAsStateWithLifecycle()
    var switching by rememberSaveable { mutableStateOf(false) }
    var overlay by rememberSaveable { mutableStateOf(Overlay.NONE) }
    var settingsTab by rememberSaveable { mutableStateOf(TAB_GENERAL) }
    // Bagian yang terbuka di pengaturan bertahan saat pindah ke Riwayat lalu kembali.
    val saved = rememberSaveableStateHolder()
    LaunchedEffect(overlay) { if (overlay == Overlay.NONE) saved.removeState("settings") }
    DisposableEffect(viewModel) { onDispose { viewModel.detach() } }
    // Tautan dari aplikasi lain dibuka di tab baru setelah sesi selesai dipulihkan.
    LaunchedEffect(viewModel) {
        viewModel.tabs.first { it.isNotEmpty() }
        IncomingLinks.pending.collect { url ->
            if (url != null) {
                viewModel.openTab(false, url)
                switching = false
                overlay = Overlay.NONE
                IncomingLinks.consume()
            }
        }
    }
    // null selama sesi dipulihkan.
    val tab = tabs.firstOrNull { it.id == activeId }
    if (tab == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }
    val screen = Screen(overlay, switching && overlay == Overlay.NONE)
    ScreenTransition(screen) { shown ->
        when {
            shown.overlay == Overlay.SETTINGS -> saved.SaveableStateProvider("settings") {
                Settings(viewModel, site, tab, settingsTab, { settingsTab = it }) { overlay = it }
            }
            shown.overlay != Overlay.NONE ->
                ListPage(viewModel, site, tab, shown.overlay) { overlay = it }
            shown.switching -> Switcher(viewModel, tabs, tab) { switching = false }
            else -> TabScreen(
                viewModel, site, tab,
                onShowTabs = {
                    viewModel.captureActive()
                    switching = true
                },
                onOpen = {
                    settingsTab = TAB_GENERAL
                    overlay = it
                },
            )
        }
    }
    SitePrompts(site)
    ScriptInstallDialog()
}

@Composable
private fun Switcher(viewModel: BrowserViewModel, tabs: List<Tab>, active: Tab, onClose: () -> Unit) {
    val actions = SwitcherActions(
        select = {
            viewModel.select(it.id)
            onClose()
        },
        close = { viewModel.close(it.id) },
        add = {
            viewModel.openTab(it, "")
            onClose()
        },
        setGroup = { tab, name -> viewModel.setGroup(tab.id, name) },
        closeAll = { isPrivate ->
            viewModel.closeAll(isPrivate)
            onClose()
        },
        done = { isPrivate ->
            val target = tabs.lastOrNull { it.isPrivate == isPrivate }
            when {
                active.isPrivate == isPrivate -> Unit
                target != null -> viewModel.select(target.id)
                else -> viewModel.openTab(isPrivate, "")
            }
            onClose()
        },
    )
    BackHandler(onBack = onClose)
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    AppTheme(active.isPrivate) { TabSwitcher(tabs, active.id, active.isPrivate, groups, actions) }
}

/** Mode private selalu memakai tampilan gelap, termasuk ikon status bar. */
@Composable
fun AppTheme(isPrivate: Boolean, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val appearance by AppearanceStore.of(context).value.collectAsStateWithLifecycle()
    val dark = isDark(appearance.theme, isSystemInDarkTheme(), isPrivate)
    val view = LocalView.current
    val window = (context as? Activity)?.window
    SideEffect {
        window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = !dark }
    }
    PerambanTheme(dark, appearance.textScale / 100f, content)
}
