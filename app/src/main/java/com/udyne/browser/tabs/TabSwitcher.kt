package com.udyne.browser.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as rowItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.udyne.browser.browser.ChoiceDialog
import com.udyne.browser.browser.ChoiceItem
import com.udyne.browser.ui.components.DialogButton
import com.udyne.browser.ui.components.IosDialog
import com.udyne.browser.ui.theme.barColors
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
    val setGroup: (Tab, String) -> Unit,
)

/** Frame 1:6740: pencarian, grid pratinjau, pilihan Private atau tab biasa. */
@Composable
fun TabSwitcher(
    tabs: List<Tab>,
    activeId: Long,
    startPrivate: Boolean,
    groups: Map<Long, String>,
    actions: SwitcherActions,
) {
    var privateMode by rememberSaveable { mutableStateOf(startPrivate) }
    var query by rememberSaveable { mutableStateOf("") }
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    var grouping by remember { mutableStateOf<Tab?>(null) }
    var naming by remember { mutableStateOf<Tab?>(null) }
    val group = tabs.filter { it.isPrivate == privateMode }
    val names = group.mapNotNull { groups[it.id] }.distinct()
    // Grup yang sudah kosong tidak boleh menyisakan filter tanpa hasil.
    val filter = picked?.takeIf { it in names }
    val shown = group.filter { tab ->
        val state = tab.state.value
        (filter == null || groups[tab.id] == filter) &&
            (state.title.contains(query, true) || state.url.contains(query, true))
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
        if (names.isNotEmpty()) GroupChips(names, filter) { picked = it }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.fdp),
            contentPadding = PaddingValues(16.fdp),
            horizontalArrangement = Arrangement.spacedBy(16.fdp),
            verticalArrangement = Arrangement.spacedBy(20.fdp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            items(shown, key = { it.id }) { tab ->
                TabCard(
                    tab, tab.id == activeId, groups[tab.id],
                    onSelect = { actions.select(tab) },
                    onLongPress = { grouping = tab },
                ) { actions.close(tab) }
            }
        }
        SwitcherBar(privateMode, tabs.count { !it.isPrivate }, { privateMode = it }, actions)
    }
    grouping?.let { tab ->
        val items = names.map { name -> ChoiceItem(name) { actions.setGroup(tab, name) } } +
            ChoiceItem(stringResource(R.string.group_new)) { naming = tab } +
            (if (groups[tab.id] != null) {
                listOf(ChoiceItem(stringResource(R.string.group_remove)) { actions.setGroup(tab, "") })
            } else {
                emptyList()
            })
        ChoiceDialog(stringResource(R.string.group_move), items, onDismiss = { grouping = null })
    }
    naming?.let { tab -> GroupNameDialog({ naming = null }) { actions.setGroup(tab, it) } }
}

@Composable
private fun GroupChips(names: List<String>, selected: String?, onPick: (String?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.fdp),
        horizontalArrangement = Arrangement.spacedBy(8.fdp),
    ) {
        item { GroupChip(stringResource(R.string.group_all), selected == null) { onPick(null) } }
        rowItems(names) { name -> GroupChip(name, name == selected) { onPick(name) } }
    }
}

@Composable
private fun GroupChip(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) MaterialTheme.colorScheme.primary else barColors.disabled.copy(alpha = 0.16f),
        contentColor = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.fdp, vertical = 7.fdp),
        )
    }
}

@Composable
private fun GroupNameDialog(onDismiss: () -> Unit, onName: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    IosDialog(
        title = stringResource(R.string.group_new),
        cancel = DialogButton(stringResource(R.string.cancel), onClick = onDismiss),
        confirm = DialogButton(stringResource(R.string.add), enabled = name.isNotBlank()) {
            onName(name)
            onDismiss()
        },
        onDismiss = onDismiss,
    ) {
        IosField(name, { name = it }, stringResource(R.string.group_name_hint))
    }
}
