package com.udyne.browser.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.browser.AddressResolver
import com.udyne.browser.ui.theme.fdp

@Composable
fun FavoriteEditor(old: Favorite?, onDismiss: () -> Unit, onSave: (Favorite) -> Unit) {
    var title by rememberSaveable { mutableStateOf(old?.title.orEmpty()) }
    var address by rememberSaveable { mutableStateOf(old?.url.orEmpty()) }
    // Teks yang akan menjadi pencarian tidak diterima sebagai alamat.
    val url = AddressResolver.resolve(address)?.takeUnless(AddressResolver::isSearch)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (old == null) R.string.add_favorite else R.string.edit))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.fdp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.name)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(stringResource(R.string.address)) },
                    isError = address.isNotBlank() && url == null,
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = url != null && title.isNotBlank(),
                onClick = { url?.let { onSave(Favorite(title.trim(), it)) } },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
