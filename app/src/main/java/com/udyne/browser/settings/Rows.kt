package com.udyne.browser.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.components.IosSwitch
import com.udyne.browser.ui.theme.fdp

@Composable
fun SwitchRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    GroupedCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .toggleable(checked, role = Role.Switch) { onToggle() }
                .padding(horizontal = 16.fdp, vertical = 8.fdp),
        ) {
            Text(label, Modifier.weight(1f))
            IosSwitch(checked)
        }
    }
}

/** Angka dengan tombol kurang dan tambah, dibatasi 1..[max]. */
@Composable
fun StepperRow(label: String, value: Int, max: Int, onChange: (Int) -> Unit) {
    GroupedCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.fdp, end = 4.fdp),
        ) {
            Text(label, Modifier.weight(1f))
            TextButton(onClick = { onChange(value - 1) }, enabled = value > 1) { Text("−") }
            Text("$value")
            TextButton(onClick = { onChange(value + 1) }, enabled = value < max) { Text("+") }
        }
    }
}
