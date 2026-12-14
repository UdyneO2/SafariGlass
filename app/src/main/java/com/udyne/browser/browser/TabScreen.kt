package com.udyne.browser.browser

import android.content.Context
import android.content.Intent
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.udyne.browser.download.BatchDialog
import com.udyne.browser.download.fileLinks
import com.udyne.browser.settings.TAB_EXPLORE
import com.udyne.browser.settings.TAB_SITE
import com.udyne.browser.site.SiteViewModel
import com.udyne.browser.start.Favorite
import com.udyne.browser.start.StartPageViewModel
import com.udyne.browser.tabs.Tab

@Composable
fun TabScreen(
    viewModel: BrowserViewModel,
    site: SiteViewModel,
    tab: Tab,
    onShowTabs: () -> Unit,
    onSettings: (Int) -> Unit,
) {
    val state by tab.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val web = remember(tab.id, context) { viewModel.web(tab, context, site) }
    val menu = menuInfo(viewModel, site, state.url)
    var links by remember(tab.id) { mutableStateOf<List<String>?>(null) }
    var editing by rememberSaveable(tab.id) { mutableStateOf(false) }
    var draft by rememberSaveable(tab.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue())
    }
    LaunchedEffect(web, menu.textZoom) { web.setTextZoom(menu.textZoom) }
    LaunchedEffect(web, menu.desktop) { web.setDesktopMode(menu.desktop) }
    BackHandler(enabled = editing || state.canGoBack) {
        if (editing) editing = false else web.goBack()
    }

    val start: StartPageViewModel = viewModel()
    val navigate: (String) -> Unit = { url ->
        web.load(url)
        editing = false
    }
    val actions = tabActions(viewModel, site, tab, web, context, navigate).copy(
        startEdit = {
            draft = TextFieldValue(state.url, TextRange(0, state.url.length))
            editing = true
        },
        draftChange = { draft = it },
        submit = { AddressResolver.resolve(draft.text)?.let(navigate) ?: run { editing = false } },
        cancel = { editing = false },
        openSettings = { onSettings(TAB_SITE) },
        downloadMany = { web.webView.fileLinks { links = it } },
        showTabs = onShowTabs,
        showBookmarks = { onSettings(TAB_EXPLORE) },
        addFavorite = {
            val name = state.title.ifBlank { AddressResolver.displayHost(state.url) }
            start.save(null, Favorite(name, state.url))
        },
    )
    AppTheme(state.isPrivate) {
        key(tab.id) { BrowserScreen(state, editing, draft, menu, actions, web) }
        links?.let { BatchPrompt(it, web) { links = null } }
    }
}

@Composable
private fun menuInfo(viewModel: BrowserViewModel, site: SiteViewModel, url: String): MenuInfo {
    val desktop by site.desktopMode.collectAsStateWithLifecycle()
    val blocking by viewModel.blocking.collectAsStateWithLifecycle()
    val zoom by viewModel.textZoom.collectAsStateWithLifecycle()
    return MenuInfo(url.isNotEmpty(), zoom, desktop, blocking)
}

@Composable
private fun BatchPrompt(links: List<String>, web: WebController, onClose: () -> Unit) {
    BatchDialog(links, onDismiss = onClose) {
        web.downloadAll(it)
        onClose()
    }
}

/** Aksi yang hanya bergantung pada tab; aksi terkait state layar diisi pemanggil. */
private fun tabActions(
    viewModel: BrowserViewModel,
    site: SiteViewModel,
    tab: Tab,
    web: WebController,
    context: Context,
    navigate: (String) -> Unit,
) = BrowserActions(
    reload = { if (tab.state.value.isLoading) web.stop() else web.reload() },
    back = web::goBack,
    forward = web::goForward,
    share = { shareUrl(context, tab.state.value.url) },
    zoom = viewModel::changeTextZoom,
    toggleBlocking = {
        viewModel.toggleBlocking()
        web.reload()
    },
    expand = { tab.onBarCollapsed(false) },
    collapse = { tab.onBarCollapsed(true) },
    open = navigate,
    toggleDesktop = { site.setDesktopMode(!site.desktopMode.value) },
)

/** WebView milik tab bisa masih menempel pada induk lama setelah pindah layar. */
fun WebController.detachedView() = webView.also { (it.parent as? ViewGroup)?.removeView(it) }

private fun shareUrl(context: Context, url: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, url)
    context.startActivity(Intent.createChooser(send, null))
}
