package com.udyne.browser.browser

import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import com.udyne.browser.ui.components.rememberAppearance
import java.util.Locale
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.udyne.browser.accounts.Account
import com.udyne.browser.accounts.AccountStore
import com.udyne.browser.accounts.Autofill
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
import com.udyne.browser.site.DesktopSites
import com.udyne.browser.site.SiteRules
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
    val menu = menuInfo(viewModel, context, state.url)
    val prefs by viewModel.browsingPrefs.collectAsStateWithLifecycle()
    val ui = rememberTabUi(tab.id)
    val immersive = ui.fullscreen && state.url.isNotEmpty()
    LaunchedEffect(web, menu.textZoom) { web.setTextZoom(menu.textZoom) }
    LaunchedEffect(web, prefs) { web.applyBrowsing() }
    ImmersiveBars(immersive)
    BrowserBack(web, state, ui.editing, immersive, { ui.editing = false }) { ui.fullscreen = false }

    val start: StartPageViewModel = viewModel()
    val navigate: (String) -> Unit = { url ->
        web.load(url)
        ui.editing = false
    }
    val base = tabActions(viewModel, site, tab, web, context, navigate)
    val unlock = rememberDeviceLock()
    val appearance = rememberAppearance()
    val actions = screenActions(base, ui, tab, context, navigate, prefs.engine, onOpen).copy(
        showTabs = onShowTabs,
        downloadMany = { web.webView.fileLinks { ui.links = it } },
        newTab = { viewModel.openTab(state.isPrivate, "") },
        home = { web.goHome() },
        savePage = { savePage(context, web, state.url, state.title) },
        playExternal = { web.webView.playExternally(prefs.player) },
        findInPage = { ui.finding = true },
        showMedia = { ui.showMedia = true },
        translate = {
            val language = appearance.language.tag.ifEmpty { Locale.getDefault().language }
            val target = Translate.original(state.url) ?: Translate.url(state.url, language)
            if (target == null) context.toast(R.string.translate_unavailable) else navigate(target)
        },
        pip = { startPictureInPicture(context, web.webView) },
        reader = {
            web.webView.toggleReader { found ->
                if (!found) context.toast(R.string.reader_unavailable)
            }
        },
        fillAccount = {
            unlock {
                val matches = Autofill.matching(AccountStore.of(context).accounts.value, state.url)
                when {
                    matches.isEmpty() -> context.toast(R.string.no_matching_account)
                    matches.size == 1 -> fill(context, web, matches.first())
                    else -> ui.choosing = matches
                }
            }
        },
        addFavorite = {
            val name = state.title.ifBlank { AddressResolver.displayHost(state.url) }
            start.save(null, Favorite(name, state.url))
        },
    )
    AppTheme(state.isPrivate) {
        val shown = if (immersive) state.copy(barCollapsed = true) else state
        Box {
            key(tab.id) { BrowserScreen(shown, ui.editing, ui.draft, menu, actions, web, immersive) }
            if (ui.finding) FindBar(web, { ui.finding = false }, Modifier.statusBarsPadding())
        }
        ui.links?.let { BatchPrompt(it, web) { ui.links = null } }
        ui.choosing?.let { accounts ->
            ChoiceDialog(
                stringResource(R.string.fill_account),
                accounts.map { ChoiceItem(it.user) { fill(context, web, it) } },
                onDismiss = { ui.choosing = null },
            )
        }

        if (ui.showMedia) MediaDialog(web, context) { ui.showMedia = false }
        val target by web.pressed.collectAsStateWithLifecycle()
        target?.let { PressMenu(it, state.isPrivate, viewModel, web, context) { web.pressed.value = null } }
    }
}

private fun fill(context: Context, web: WebController, account: Account) {
    web.webView.fillLogin(account.user, account.password) { done ->
        if (!done) context.toast(R.string.no_login_form)
    }
}

@Composable
private fun PressMenu(
    target: PressTarget,
    isPrivate: Boolean,
    viewModel: BrowserViewModel,
    web: WebController,
    context: Context,
    onDismiss: () -> Unit,
) {
    val link = target.link
    val image = target.image
    val items = buildList {
        if (link != null) {
            add(ChoiceItem(stringResource(R.string.open_new_tab)) { viewModel.openTab(isPrivate, link) })
            add(ChoiceItem(stringResource(R.string.copy_link)) { copyText(context, link) })
            add(ChoiceItem(stringResource(R.string.share_link)) { shareUrl(context, link) })
        }
        if (image != null) {
            add(ChoiceItem(stringResource(R.string.save_image)) { web.downloadFile(image) })
            add(ChoiceItem(stringResource(R.string.copy_image_link)) { copyText(context, image) })
        }
    }
    ChoiceDialog(link ?: image.orEmpty(), items, onDismiss)
}

private fun copyText(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText(null, text))
    context.toast(R.string.link_copied)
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
    finding: MutableState<Boolean>,
    choosing: MutableState<List<Account>?>,
    showMedia: MutableState<Boolean>,
) {
    var editing by editing
    var draft by draft
    var fullscreen by fullscreen
    var links by links
    var finding by finding
    var choosing by choosing
    var showMedia by showMedia
}

@Composable
private fun rememberTabUi(id: Long): TabUi {
    val editing = rememberSaveable(id) { mutableStateOf(false) }
    val draft = rememberSaveable(id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue())
    }
    val fullscreen = rememberSaveable(id) { mutableStateOf(false) }
    val links = remember(id) { mutableStateOf<List<String>?>(null) }
    val finding = remember(id) { mutableStateOf(false) }
    val choosing = remember(id) { mutableStateOf<List<Account>?>(null) }
    val showMedia = remember(id) { mutableStateOf(false) }
    return remember(id) { TabUi(editing, draft, fullscreen, links, finding, choosing, showMedia) }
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
private fun menuInfo(viewModel: BrowserViewModel, context: Context, url: String): MenuInfo {
    val sites by DesktopSites.of(context).sites.collectAsStateWithLifecycle()
    val desktop = hostOf(url)?.let { SiteRules.hostKey(it) in sites } ?: false
    val blocking by viewModel.blocking.collectAsStateWithLifecycle()
    val zoom by viewModel.textZoom.collectAsStateWithLifecycle()
    return MenuInfo(url.isNotEmpty(), zoom, desktop, blocking, Translate.isTranslated(url))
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
    switchTab = viewModel::cycleTab,
    toggleDesktop = {
        hostOf(tab.state.value.url)?.let {
            DesktopSites.of(context).toggle(it)
            web.reload()
        }
    },
)

private fun hostOf(url: String): String? = Uri.parse(url).host

/** WebView milik tab bisa masih menempel pada induk lama setelah pindah layar. */
fun WebController.detachedView() = webView.also { (it.parent as? ViewGroup)?.removeView(it) }

private fun shareUrl(context: Context, url: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, url)
    context.startActivity(Intent.createChooser(send, null))
}

@Composable
private fun MediaDialog(web: WebController, context: Context, onDismiss: () -> Unit) {
    val found by web.media.collectAsStateWithLifecycle()
    var chosen by remember { mutableStateOf<MediaResource?>(null) }
    val resource = chosen
    val title = stringResource(R.string.media_sources)
    when {
        resource != null -> ChoiceDialog(
            title = resource.name,
            items = listOf(
                ChoiceItem(stringResource(R.string.download)) { web.downloadFile(resource.url) },
                ChoiceItem(stringResource(R.string.copy_link)) { copyText(context, resource.url) },
            ),
            onDismiss = {
                chosen = null
                onDismiss()
            },
        )
        found.isEmpty() -> ChoiceDialog(
            title = title,
            items = listOf(ChoiceItem(stringResource(R.string.media_none)) { }),
            onDismiss = onDismiss,
        )
        else -> ChoiceDialog(
            title = title,
            items = found.asReversed().map { ChoiceItem("${it.kind.tag()}  ${it.name}") { chosen = it } },
            onDismiss = onDismiss,
            closeOnPick = false,
        )
    }
}


private fun MediaKind.tag() = when (this) {
    MediaKind.VIDEO -> "VIDEO"
    MediaKind.AUDIO -> "AUDIO"
    MediaKind.STREAM -> "HLS"
}
