package com.udyne.browser.start

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

/** Tombol buku di toolbar: daftar favorit yang bisa langsung dibuka. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksSheet(
    viewModel: StartPageViewModel,
    isPrivate: Boolean,
    onOpen: (String) -> Unit,
    onClose: () -> Unit,
) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = barColors.grouped,
        dragHandle = null,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.fdp),
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.fdp),
        ) {
            SheetHeader(stringResource(R.string.favorites), onClose)
            if (favorites.isEmpty()) {
                Text(stringResource(R.string.favorites_empty))
            } else {
                GroupedCard {
                    favorites.forEachIndexed { index, favorite ->
                        if (index > 0) HorizontalDivider(color = barColors.separator)
                        BookmarkRow(favorite, isPrivate) { onOpen(favorite.url) }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkRow(favorite: Favorite, isPrivate: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.fdp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.fdp, vertical = 10.fdp),
    ) {
        Box(Modifier.size(32.fdp).clip(RoundedCornerShape(6.fdp))) {
            SiteIcon(favorite, isPrivate)
        }
        Column(Modifier.weight(1f)) {
            Text(favorite.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                favorite.url,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
