package com.udyne.browser.site

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R

@Composable
fun BrowserOptions(site: SiteViewModel, onChanged: () -> Unit) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { confirming = true }) {
        Text(stringResource(R.string.clear_data), color = MaterialTheme.colorScheme.error)
    }
    if (confirming) {
        ConfirmClear(
            onConfirm = {
                site.clearData()
                confirming = false
                onChanged()
            },
            onDismiss = { confirming = false },
        )
    }
}

@Composable
private fun ConfirmClear(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.clear_data)) },
        text = { Text(stringResource(R.string.clear_data_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.delete)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
