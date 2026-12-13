package com.udyne.browser.site

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

@Composable
fun PermissionList(
    policies: SitePolicies,
    target: String,
    onSelect: (SitePermission, Policy?) -> Unit,
) {
    Surface(shape = RoundedCornerShape(10.fdp), color = barColors.card) {
        Column {
            SitePermission.entries.forEachIndexed { index, permission ->
                if (index > 0) HorizontalDivider(color = barColors.disabled)
                PermissionRow(permission, policies, target) { onSelect(permission, it) }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    permission: SitePermission,
    policies: SitePolicies,
    target: String,
    onSelect: (Policy?) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val selected = policies.override(permission, target)
    // JavaScript diputuskan sebelum halaman dimuat, jadi tidak bisa "Tanya".
    val choices = Policy.entries.filter {
        permission != SitePermission.JAVASCRIPT || it != Policy.ASK
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 16.fdp),
    ) {
        Text(stringResource(permission.label), Modifier.weight(1f))
        Box {
            TextButton(onClick = { open = true }) {
                Text(stringResource(selected?.label ?: R.string.default_choice))
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                (listOf<Policy?>(null) + choices).forEach { choice ->
                    DropdownMenuItem(
                        text = { Text(stringResource(choice?.label ?: R.string.default_choice)) },
                        onClick = {
                            open = false
                            onSelect(choice)
                        },
                    )
                }
            }
        }
    }
}
