package com.udyne.browser.browser

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.ui.components.GlassSurface
import com.udyne.browser.ui.theme.fdp

/** Gaya Ringkas: tombol Aa bulat, pill alamat, lalu tombol muat ulang bulat dalam satu baris. */
@Composable
fun CompactBar(
    state: BrowserState,
    menu: MenuInfo,
    actions: BrowserActions,
    fieldModifier: Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.fdp),
    ) {
        GlassSurface(Modifier.size(44.fdp)) {
            Box(contentAlignment = Alignment.Center) { PageMenu(menu, actions) }
        }
        GlassSurface(
            Modifier.weight(1f).then(fieldModifier).height(44.fdp),
            onClick = actions.startEdit,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SiteLabel(state, MaterialTheme.typography.bodyMedium)
                }
                if (state.isLoading) LoadingLine(state.progress, Modifier.matchParentSize())
            }
        }
        GlassSurface(Modifier.size(44.fdp)) { ReloadButton(state, actions) }
    }
}

@Composable
private fun ReloadButton(state: BrowserState, actions: BrowserActions) {
    val loading = state.isLoading
    IconButton(onClick = actions.reload, enabled = state.url.isNotEmpty()) {
        Icon(
            painterResource(if (loading) R.drawable.ic_close else R.drawable.ic_reload),
            stringResource(if (loading) R.string.stop else R.string.reload),
            Modifier.size(20.fdp),
        )
    }
}
