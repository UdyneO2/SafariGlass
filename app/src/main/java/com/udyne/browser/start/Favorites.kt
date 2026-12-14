package com.udyne.browser.start

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.ui.theme.fdp

private const val COLUMNS = 4
private const val SHOWN = 8

/** Ketuk untuk membuka, tahan untuk edit, geser, atau hapus. */
@Composable
fun Favorites(
    isPrivate: Boolean,
    onOpen: (String) -> Unit,
    onShowAll: () -> Unit,
    viewModel: StartPageViewModel,
) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    var editingUrl by rememberSaveable { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.fdp)) {
        Text(stringResource(R.string.favorites), style = MaterialTheme.typography.titleLarge)
        // null adalah petak tambah.
        (favorites.take(SHOWN) + null).chunked(COLUMNS).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { favorite ->
                    if (favorite == null) {
                        AddTile { editingUrl = "" }
                    } else {
                        FavoriteTile(
                            favorite = favorite,
                            isPrivate = isPrivate,
                            onOpen = { onOpen(favorite.url) },
                            onEdit = { editingUrl = favorite.url },
                            viewModel = viewModel,
                        )
                    }
                }
                repeat(COLUMNS - row.size) { Spacer(Modifier.width(72.fdp)) }
            }
        }
        if (favorites.size > SHOWN) {
            TextButton(onClick = onShowAll) { Text(stringResource(R.string.show_all)) }
        }
    }
    editingUrl?.let { url ->
        val old = favorites.firstOrNull { it.url == url }
        FavoriteEditor(old, onDismiss = { editingUrl = null }) {
            viewModel.save(old, it)
            editingUrl = null
        }
    }
}
