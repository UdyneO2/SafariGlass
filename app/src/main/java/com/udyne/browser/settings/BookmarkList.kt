package com.udyne.browser.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.start.Favorite
import com.udyne.browser.start.FavoriteEditor
import com.udyne.browser.start.SiteIcon
import com.udyne.browser.start.StartPageViewModel
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.theme.fdp

@Composable
fun BookmarkList(
    start: StartPageViewModel,
    isPrivate: Boolean,
    bottomSpace: Dp,
    onOpen: (String) -> Unit,
) {
    val bookmarks by start.favorites.collectAsStateWithLifecycle()
    // null: editor tertutup; kosong: bookmark baru.
    var editingUrl by rememberSaveable { mutableStateOf<String?>(null) }
    val keys = bookmarks.mapIndexed { index, item ->
        item.url + "#" + bookmarks.take(index).count { it.url == item.url }
    }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.fdp),
        contentPadding = PaddingValues(start = 16.fdp, end = 16.fdp, bottom = bottomSpace),
    ) {
        item {
            TextButton(onClick = { editingUrl = "" }) { Text(stringResource(R.string.add)) }
        }
        if (bookmarks.isEmpty()) item { Text(stringResource(R.string.favorites_empty)) }
        itemsIndexed(bookmarks, key = { index, _ -> keys[index] }) { _, bookmark ->
            Box(Modifier.animateItem()) {
                GroupedCard {
                    BookmarkRow(bookmark, isPrivate, onOpen, start) { editingUrl = bookmark.url }
                }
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
}

@Composable
private fun BookmarkRow(
    bookmark: Favorite,
    isPrivate: Boolean,
    onOpen: (String) -> Unit,
    start: StartPageViewModel,
    onEdit: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.fdp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { onOpen(bookmark.url) }
            .padding(start = 16.fdp, top = 6.fdp, bottom = 6.fdp),
    ) {
        Box(Modifier.size(32.fdp).clip(RoundedCornerShape(6.fdp))) {
            SiteIcon(bookmark, isPrivate)
        }
        Column(Modifier.weight(1f)) {
            Text(bookmark.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                bookmark.url,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BookmarkMenu(bookmark, start, onEdit)
    }
}

@Composable
private fun BookmarkMenu(bookmark: Favorite, start: StartPageViewModel, onEdit: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) { Text(stringResource(R.string.edit)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            val actions = listOf<Pair<Int, () -> Unit>>(
                R.string.edit to onEdit,
                R.string.move_up to { start.move(bookmark, -1) },
                R.string.move_down to { start.move(bookmark, 1) },
                R.string.delete to { start.remove(bookmark) },
            )
            actions.forEach { (label, action) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    onClick = {
                        open = false
                        action()
                    },
                )
            }
        }
    }
}
