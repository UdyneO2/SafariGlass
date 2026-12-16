package com.udyne.browser.start

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.udyne.browser.ui.components.IosSwitch
import com.udyne.browser.ui.theme.fdp

@Composable
fun SectionRow(icon: Int, label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 50.fdp)
            .padding(horizontal = 16.fdp),
    ) {
        Icon(painterResource(icon), null, Modifier.size(22.fdp))
        Text(stringResource(label), Modifier.weight(1f).padding(horizontal = 16.fdp))
        IosSwitch(checked)
    }
}
