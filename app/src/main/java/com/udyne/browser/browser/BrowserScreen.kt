package com.udyne.browser.browser

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun BrowserRoute(viewModel: BrowserViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val web = rememberSaveable(saver = WebController.saver(context, viewModel)) {
        WebController(context, viewModel)
    }
    var editing by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue())
    }
    WebLifecycle(web, state)
    BackHandler(enabled = editing || state.canGoBack) {
        if (editing) editing = false else web.goBack()
    }

    val navigate: (String) -> Unit = { url ->
        web.load(url)
        editing = false
    }
    val actions = BrowserActions(
        startEdit = {
            draft = TextFieldValue(state.url, TextRange(0, state.url.length))
            editing = true
        },
        draftChange = { draft = it },
        submit = { AddressResolver.resolve(draft.text)?.let(navigate) ?: run { editing = false } },
        cancel = { editing = false },
        reload = { if (state.isLoading) web.stop() else web.reload() },
        back = web::goBack,
        forward = web::goForward,
        share = { shareUrl(context, state.url) },
        zoom = viewModel::changeTextZoom,
        toggleBlocking = {
            viewModel.toggleBlocking()
            web.reload()
        },
        expand = { viewModel.onBarCollapsed(false) },
        open = navigate,
    )
    BrowserScreen(state, editing, draft, actions, web)
}

@Composable
private fun WebLifecycle(web: WebController, state: BrowserState) {
    DisposableEffect(web) { onDispose { web.destroy() } }
    LaunchedEffect(web, state.textZoom) { web.setTextZoom(state.textZoom) }
    LaunchedEffect(web, state.barCollapsed) { web.holdScroll() }
}

@Composable
private fun BrowserScreen(
    state: BrowserState,
    editing: Boolean,
    draft: TextFieldValue,
    actions: BrowserActions,
    web: WebController,
) {
    var barHeight by remember { mutableIntStateOf(0) }
    val navigationInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Ukuran WebView berubah sekali saja; animasi berjalan di lapisan bar.
    val bottomSpace = if (state.barCollapsed && !editing) {
        navigationInset
    } else {
        with(LocalDensity.current) { barHeight.toDp() }
    }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.fillMaxSize().statusBarsPadding().padding(bottom = bottomSpace)) {
            AndroidView(factory = { web.webView }, modifier = Modifier.fillMaxSize())
            PageOverlay(state, editing, { web.load(state.url) }, actions.open)
        }
        BottomBar(
            state, editing, draft, actions,
            onExpandedHeight = { barHeight = it },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

private fun shareUrl(context: Context, url: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, url)
    context.startActivity(Intent.createChooser(send, null))
}
