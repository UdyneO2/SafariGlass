package com.udyne.browser.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.history.HistoryEntry
import com.udyne.browser.history.HistoryStore
import com.udyne.browser.saved.SavedPages
import com.udyne.browser.start.FavoriteEditor
import com.udyne.browser.start.StartPageViewModel
import com.udyne.browser.ui.components.SectionHeader
import com.udyne.browser.ui.theme.fdp

private const val BOOKMARKS = 1
private const val SAVED = 2
private const val HISTORY = 4

/** Layar Halaman: bookmark, halaman tersimpan, dan riwayat yang bisa dilipat. */
@Composable
fun PagesList(
    start: StartPageViewModel,
    isPrivate: Boolean,
    bottomSpace: Dp,
    onOpen: (String) -> Unit,
) {
    val context = LocalContext.current
    val saved = SavedPages.of(context)
    val history = HistoryStore.of(context)
    val bookmarks by start.favorites.collectAsStateWithLifecycle()
    val pages by saved.entries.collectAsStateWithLifecycle()
    val visits by history.entries.collectAsStateWithLifecycle()
    var open by rememberSaveable { mutableIntStateOf(BOOKMARKS) }
    var query by rememberSaveable { mutableStateOf("") }
    var confirming by rememberSaveable { mutableStateOf(false) }
    // null: editor tertutup; kosong: bookmark baru.
    var editingUrl by rememberSaveable { mutableStateOf<String?>(null) }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.fdp),
        contentPadding = PaddingValues(start = 16.fdp, end = 16.fdp, bottom = bottomSpace),
    ) {
        val toggle: (Int) -> Unit = { open = open xor it }
        header(R.string.bookmarks, open, BOOKMARKS, toggle)
        if (open and BOOKMARKS != 0) {
            bookmarkItems(bookmarks, isPrivate, onOpen, start) { editingUrl = it }
        }
        header(R.string.saved_pages, open, SAVED, toggle)
        if (open and SAVED != 0) savedItems(pages, saved, onOpen)
        header(R.string.history, open, HISTORY, toggle)
        if (open and HISTORY != 0) {
            historyItems(visits, query, { query = it }, onOpen, history::remove) {
                confirming = true
            }
        }
    }
    editingUrl?.let { url ->
        val old = bookmarks.firstOrNull { it.url == url }
        FavoriteEditor(old, onDismiss = { editingUrl = null }) {
            start.save(old, it)
            editingUrl = null
        }
    }
    if (confirming) {
        ConfirmClearHistory({ confirming = false }) {
            history.clear()
            confirming = false
        }
    }
}

private fun LazyListScope.header(title: Int, open: Int, bit: Int, onToggle: (Int) -> Unit) {
    item(key = "section$bit") {
        SectionHeader(stringResource(title), open and bit != 0, onToggle = { onToggle(bit) })
    }
}

private fun LazyListScope.savedItems(
    pages: List<HistoryEntry>,
    saved: SavedPages,
    onOpen: (String) -> Unit,
) {
    if (pages.isEmpty()) item(key = "noSaved") { Text(stringResource(R.string.saved_empty)) }
    items(pages, key = { "s${it.time}" }) { entry ->
        Box(Modifier.animateItem()) {
            EntryRow(entry, onOpen = { onOpen(saved.urlOf(entry)) }) { saved.remove(entry) }
        }
    }
}
