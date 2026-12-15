package com.udyne.browser.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.udyne.browser.R
import com.udyne.browser.browser.icon
import com.udyne.browser.browser.label
import com.udyne.browser.data.MAX_TOOLBAR
import com.udyne.browser.data.Toolbar
import com.udyne.browser.data.ToolbarItem
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

/** Tombol terpilih di atas sesuai urutan, cadangan di bawahnya. */
@Composable
fun ToolbarEditor(items: List<ToolbarItem>, onChange: (List<ToolbarItem>) -> Unit) {
    GroupedCard {
        val rows = items + (ToolbarItem.entries - items.toSet())
        rows.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = barColors.separator.copy(alpha = 0.15f))
            ToolbarRow(item, items, onChange)
        }
    }
    Text(
        stringResource(R.string.toolbar_note, MAX_TOOLBAR),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.fdp),
    )
}

@Composable
private fun ToolbarRow(
    item: ToolbarItem,
    items: List<ToolbarItem>,
    onChange: (List<ToolbarItem>) -> Unit,
) {
    val active = item in items
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.fdp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { selected = active }
            .clickable(role = Role.Checkbox) { onChange(Toolbar.toggle(items, item)) }
            .heightIn(min = 44.fdp)
            .padding(start = 16.fdp, end = 4.fdp),
    ) {
        Icon(painterResource(item.icon), null, Modifier.size(20.fdp))
        Text(stringResource(item.label), Modifier.weight(1f))
        if (active) {
            MoveButton(R.string.move_up, -90f) { onChange(Toolbar.move(items, item, -1)) }
            MoveButton(R.string.move_down, 90f) { onChange(Toolbar.move(items, item, 1)) }
            Icon(
                painterResource(R.drawable.ic_check), null,
                Modifier.padding(end = 12.fdp).size(18.fdp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun MoveButton(label: Int, angle: Float, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(32.fdp)) {
        Icon(
            painterResource(R.drawable.ic_forward), stringResource(label),
            Modifier.size(16.fdp).rotate(angle),
        )
    }
}
