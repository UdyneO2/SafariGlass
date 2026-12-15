package com.udyne.browser.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.saved.SavedPages
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.udyne.browser.R
import com.udyne.browser.start.StartPage
import com.udyne.browser.ui.theme.fdp

/** Start page tampil pada tab kosong dan saat alamat sedang diedit. */
@Composable
fun PageOverlay(
    state: BrowserState,
    editing: Boolean,
    onRetry: () -> Unit,
    actions: BrowserActions,
) {
    when {
        editing || state.url.isEmpty() -> StartPage(state.isPrivate, actions.open, actions.showBookmarks)
        state.error != null -> ErrorPage(state.error, state.url, onRetry, actions.open)
    }
}

@Composable
private fun ErrorPage(message: String, url: String, onRetry: () -> Unit, onOpen: (String) -> Unit) {
    val saved = SavedPages.of(LocalContext.current)
    val entries by saved.entries.collectAsStateWithLifecycle()
    val copy = entries.firstOrNull { it.url == url }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.fdp, Alignment.CenterVertically),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.fdp),
    ) {
        Text(
            text = stringResource(R.string.load_failed),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Text(message, textAlign = TextAlign.Center)
        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        if (copy != null) {
            TextButton(onClick = { onOpen(saved.urlOf(copy)) }) {
                Text(stringResource(R.string.open_saved_page))
            }
        }
    }
}
