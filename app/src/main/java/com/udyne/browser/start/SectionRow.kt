package com.udyne.browser.start

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.udyne.browser.R
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

private val SwitchGreen = Color(0xFF34C759)

/** [onChange] null berarti bagian belum tersedia. */
@Composable
fun SectionRow(icon: Int, label: Int, checked: Boolean, onChange: ((Boolean) -> Unit)?) {
    val enabled = onChange != null
    val content = if (enabled) MaterialTheme.colorScheme.onSurface else barColors.disabled
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, enabled, Role.Switch) { onChange?.invoke(it) }
            .heightIn(min = 50.fdp)
            .padding(horizontal = 16.fdp),
    ) {
        Icon(painterResource(icon), null, Modifier.size(24.fdp), tint = content)
        Column(Modifier.weight(1f).padding(horizontal = 16.fdp)) {
            Text(stringResource(label), color = content)
            if (!enabled) {
                Text(
                    text = stringResource(R.string.coming_later),
                    style = MaterialTheme.typography.labelSmall,
                    color = content,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = SwitchGreen),
        )
    }
}
