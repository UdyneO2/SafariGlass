package com.udyne.browser.browser

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.udyne.browser.site.SitePrompts
import com.udyne.browser.site.SiteViewModel
import com.udyne.browser.tabs.SwitcherActions
import com.udyne.browser.tabs.Tab
import com.udyne.browser.tabs.TabSwitcher
import com.udyne.browser.ui.theme.PerambanTheme

private const val NO_SETTINGS = -1

@Composable
fun BrowserRoute(viewModel: BrowserViewModel = viewModel()) {
    val site: SiteViewModel = viewModel()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeId by viewModel.activeId.collectAsStateWithLifecycle()
    var switching by rememberSaveable { mutableStateOf(false) }
    var settingsTab by rememberSaveable { mutableStateOf(NO_SETTINGS) }
    DisposableEffect(viewModel) { onDispose { viewModel.detach() } }
    // null selama sesi dipulihkan.
    val tab = tabs.firstOrNull { it.id == activeId }
    if (tab == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }
    when {
        settingsTab != NO_SETTINGS -> Settings(viewModel, site, tab, settingsTab) { settingsTab = it }
        switching -> Switcher(viewModel, tabs, tab) { switching = false }
        else -> TabScreen(
            viewModel, site, tab,
            onShowTabs = {
                viewModel.captureActive()
                switching = true
            },
            onSettings = { settingsTab = it },
        )
    }
    SitePrompts(site)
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
    AppTheme(active.isPrivate) { TabSwitcher(tabs, active.id, active.isPrivate, actions) }
}

/** Mode private selalu memakai tampilan gelap, termasuk ikon status bar. */
@Composable
fun AppTheme(isPrivate: Boolean, content: @Composable () -> Unit) {
    val dark = isPrivate || isSystemInDarkTheme()
    val view = LocalView.current
    val window = (LocalContext.current as? Activity)?.window
    SideEffect {
        window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = !dark }
    }
    PerambanTheme(dark, content)
}
