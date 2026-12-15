package com.udyne.browser.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.ui.components.softGlow
import com.udyne.browser.ui.components.IosField
import com.udyne.browser.ui.theme.fdp

class SwitcherActions(
    val select: (Tab) -> Unit,
    val close: (Tab) -> Unit,
    val add: (isPrivate: Boolean) -> Unit,
    val done: (isPrivate: Boolean) -> Unit,
    val closeAll: (isPrivate: Boolean) -> Unit,
)

/** Frame 1:6740: pencarian, grid pratinjau, pilihan Private atau tab biasa. */
@Composable
fun TabSwitcher(
    tabs: List<Tab>,
    activeId: Long,
    startPrivate: Boolean,
    actions: SwitcherActions,
) {
    var privateMode by rememberSaveable { mutableStateOf(startPrivate) }
    var query by rememberSaveable { mutableStateOf("") }
    val group = tabs.filter { it.isPrivate == privateMode }
    val shown = group.filter { tab ->
        val state = tab.state.value
        state.title.contains(query, true) || state.url.contains(query, true)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .softGlow()
            .statusBarsPadding(),
    ) {
        IosField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.search_tabs),
            modifier = Modifier.padding(horizontal = 16.fdp, vertical = 12.fdp),
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.fdp),
            contentPadding = PaddingValues(16.fdp),
            horizontalArrangement = Arrangement.spacedBy(16.fdp),
            verticalArrangement = Arrangement.spacedBy(20.fdp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            items(shown, key = { it.id }) { tab ->
                TabCard(tab, tab.id == activeId, { actions.select(tab) }) { actions.close(tab) }
            }
        }
        SwitcherBar(privateMode, tabs.count { !it.isPrivate }, { privateMode = it }, actions)
    }
}
