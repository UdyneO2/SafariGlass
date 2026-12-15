package com.udyne.browser.browser

import android.content.Context
import android.content.Intent
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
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
import com.udyne.browser.R
import com.udyne.browser.download.BatchDialog
import com.udyne.browser.download.fileLinks
import com.udyne.browser.player.playExternally
import com.udyne.browser.saved.SavedPages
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
    onOpen: (Overlay) -> Unit,
) {
    val state by tab.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val web = remember(tab.id, context) { viewModel.web(tab, context, site) }
    val menu = menuInfo(viewModel, site, state.url)
    val prefs by viewModel.browsingPrefs.collectAsStateWithLifecycle()
    val ui = rememberTabUi(tab.id)
    val immersive = ui.fullscreen && state.url.isNotEmpty()
    LaunchedEffect(web, menu.textZoom) { web.setTextZoom(menu.textZoom) }
    LaunchedEffect(web, menu.desktop) { web.setDesktopMode(menu.desktop) }
    LaunchedEffect(web, prefs) { web.applyBrowsing() }
    ImmersiveBars(immersive)
    BrowserBack(web, state, ui.editing, immersive, { ui.editing = false }) { ui.fullscreen = false }

    val start: StartPageViewModel = viewModel()
    val navigate: (String) -> Unit = { url ->
        web.load(url)
        ui.editing = false
    }
    val base = tabActions(viewModel, site, tab, web, context, navigate)
    val actions = screenActions(base, ui, tab, context, navigate, prefs.engine, onOpen).copy(
        showTabs = onShowTabs,
        downloadMany = { web.webView.fileLinks { ui.links = it } },
        newTab = { viewModel.openTab(state.isPrivate, "") },
        home = { web.goHome() },
        savePage = { savePage(context, web, state.url, state.title) },
        playExternal = { web.webView.playExternally(prefs.player) },
        addFavorite = {
            val name = state.title.ifBlank { AddressResolver.displayHost(state.url) }
            start.save(null, Favorite(name, state.url))
        },
    )
    AppTheme(state.isPrivate) {
        val shown = if (immersive) state.copy(barCollapsed = true) else state
        key(tab.id) { BrowserScreen(shown, ui.editing, ui.draft, menu, actions, web, immersive) }
        ui.links?.let { BatchPrompt(it, web) { ui.links = null } }
    }
}

private fun savePage(context: Context, web: WebController, url: String, title: String) {
    val saved = SavedPages.of(context)
    if (saved.owns(url)) return context.toast(R.string.page_saved)
    saved.save(web.webView, url, title.ifBlank { AddressResolver.displayHost(url) }) { done ->
        context.toast(if (done) R.string.page_saved else R.string.page_save_failed)
    }
}

/** Keadaan layar milik satu tab; tidak termasuk keadaan halaman. */
private class TabUi(
    editing: MutableState<Boolean>,
    draft: MutableState<TextFieldValue>,
    fullscreen: MutableState<Boolean>,
    links: MutableState<List<String>?>,
) {
    var editing by editing
    var draft by draft
    var fullscreen by fullscreen
    var links by links
}

@Composable
private fun rememberTabUi(id: Long): TabUi {
    val editing = rememberSaveable(id) { mutableStateOf(false) }
    val draft = rememberSaveable(id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue())
    }
    val fullscreen = rememberSaveable(id) { mutableStateOf(false) }
    val links = remember(id) { mutableStateOf<List<String>?>(null) }
    return remember(id) { TabUi(editing, draft, fullscreen, links) }
}

private fun screenActions(
    base: BrowserActions,
    ui: TabUi,
    tab: Tab,
    context: Context,
    navigate: (String) -> Unit,
    engine: SearchEngine,
    onOpen: (Overlay) -> Unit,
) = base.copy(
    startEdit = {
        val url = tab.state.value.url
        ui.draft = TextFieldValue(url, TextRange(0, url.length))
        ui.editing = true
    },
    draftChange = { ui.draft = it },
    submit = {
        AddressResolver.resolve(ui.draft.text, engine)?.let(navigate) ?: run { ui.editing = false }
    },
    cancel = { ui.editing = false },
    openSettings = { onOpen(Overlay.SETTINGS) },
    openDownloads = { onOpen(Overlay.DOWNLOADS) },
    showBookmarks = { onOpen(Overlay.BOOKMARKS) },
    collapse = {
        ui.fullscreen = true
        context.toast(R.string.fullscreen_hint)
    },
    expand = {
        ui.fullscreen = false
        tab.onBarCollapsed(false)
    },
)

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
