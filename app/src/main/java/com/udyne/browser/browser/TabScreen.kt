package com.udyne.browser.browser

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import com.udyne.browser.site.SiteRules
import com.udyne.browser.site.SiteSettingsSheet
import com.udyne.browser.site.SiteViewModel
import com.udyne.browser.start.BookmarksSheet
import com.udyne.browser.start.Favorite
import com.udyne.browser.start.StartPageViewModel
import com.udyne.browser.tabs.Tab

@Composable
fun TabScreen(viewModel: BrowserViewModel, site: SiteViewModel, tab: Tab, onShowTabs: () -> Unit) {
    val state by tab.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val web = remember(tab.id, context) { viewModel.web(tab, context, site) }
    val desktop by site.desktopMode.collectAsStateWithLifecycle()
    val blocking by viewModel.blocking.collectAsStateWithLifecycle()
    val zoom by viewModel.textZoom.collectAsStateWithLifecycle()
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var bookmarksOpen by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable(tab.id) { mutableStateOf(false) }
    var draft by rememberSaveable(tab.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue())
    }
    LaunchedEffect(web, zoom) { web.setTextZoom(zoom) }
    LaunchedEffect(web, desktop) { web.setDesktopMode(desktop) }
    LaunchedEffect(web, state.barCollapsed, state.atEnd) { web.holdScroll() }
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
        openSettings = { settingsOpen = true },
        showTabs = onShowTabs,
        showBookmarks = { bookmarksOpen = true },
        addFavorite = {
            val name = state.title.ifBlank { AddressResolver.displayHost(state.url) }
            start.save(null, Favorite(name, state.url))
        },
    )
    val menu = MenuInfo(state.url.isNotEmpty(), zoom, desktop, blocking)
    AppTheme(state.isPrivate) {
        key(tab.id) { BrowserScreen(state, editing, draft, menu, actions, web) }
        if (settingsOpen) Settings(viewModel, site, web, state.url) { settingsOpen = false }
        if (bookmarksOpen) Bookmarks(start, state.isPrivate, navigate) { bookmarksOpen = false }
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

@Composable
private fun Bookmarks(
    start: StartPageViewModel,
    isPrivate: Boolean,
    navigate: (String) -> Unit,
    onClose: () -> Unit,
) {
    val open: (String) -> Unit = {
        navigate(it)
        onClose()
    }
    BookmarksSheet(start, isPrivate, open, onClose)
}

@Composable
private fun Settings(
    viewModel: BrowserViewModel,
    site: SiteViewModel,
    web: WebController,
    url: String,
    onClose: () -> Unit,
) {
    val dns by viewModel.dns.collectAsStateWithLifecycle()
    val host = Uri.parse(url).host?.let(SiteRules::hostKey)
    SiteSettingsSheet(site, host, dns, viewModel::setDns, web::reload, onClose)
}

/** WebView milik tab bisa masih menempel pada induk lama setelah pindah layar. */
fun WebController.detachedView() = webView.also { (it.parent as? ViewGroup)?.removeView(it) }

private fun shareUrl(context: Context, url: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, url)
    context.startActivity(Intent.createChooser(send, null))
}
