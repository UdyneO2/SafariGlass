package com.udyne.browser.start

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.udyne.browser.R
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FavoriteTile(
    favorite: Favorite,
    isPrivate: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    viewModel: StartPageViewModel,
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        TileLayout(
            label = favorite.title,
            modifier = Modifier.combinedClickable(onClick = onOpen, onLongClick = { menu = true }),
        ) {
            SiteIcon(favorite, isPrivate)
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            val items = listOf<Pair<Int, () -> Unit>>(
                R.string.edit to onEdit,
                R.string.move_left to { viewModel.move(favorite, -1) },
                R.string.move_right to { viewModel.move(favorite, 1) },
                R.string.delete to { viewModel.remove(favorite) },
            )
            items.forEach { (label, action) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    onClick = {
                        menu = false
                        action()
                    },
                )
            }
        }
    }
}

@Composable
fun AddTile(onClick: () -> Unit) {
    TileLayout(
        label = stringResource(R.string.add),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Box(Modifier.fillMaxSize(), Alignment.Center) {
            Icon(painterResource(R.drawable.ic_plus), null, Modifier.size(28.fdp))
        }
    }
}

@Composable
private fun TileLayout(label: String, modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.fdp),
        modifier = Modifier.width(72.fdp).then(modifier),
    ) {
        Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.fdp),
            color = barColors.card,
            shadowElevation = 4.fdp,
            modifier = Modifier.size(64.fdp),
            content = content,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
