package com.udyne.browser.start

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.browser.AddressResolver
import com.udyne.browser.ui.components.DialogButton
import com.udyne.browser.ui.components.IosDialog
import com.udyne.browser.ui.components.IosField

@Composable
fun FavoriteEditor(old: Favorite?, onDismiss: () -> Unit, onSave: (Favorite) -> Unit) {
    var title by rememberSaveable { mutableStateOf(old?.title.orEmpty()) }
    var address by rememberSaveable { mutableStateOf(old?.url.orEmpty()) }
    var icon by rememberSaveable { mutableStateOf(old?.icon.orEmpty()) }
    // Teks yang akan menjadi pencarian tidak diterima sebagai alamat.
    val url = AddressResolver.resolve(address)?.takeUnless(AddressResolver::isSearch)
    val ready = url != null && title.isNotBlank()
    IosDialog(
        title = stringResource(if (old == null) R.string.add_favorite else R.string.edit),
        cancel = DialogButton(stringResource(R.string.cancel), onClick = onDismiss),
        confirm = DialogButton(stringResource(R.string.save), enabled = ready) {
            url?.let { onSave(Favorite(title.trim(), it, icon)) }
        },
        onDismiss = onDismiss,
    ) {
        IconPicker(Favorite(title, url.orEmpty(), icon)) { icon = it }
        IosField(title, { title = it }, stringResource(R.string.name))
        IosField(
            value = address,
            onValueChange = { address = it },
            placeholder = stringResource(R.string.address),
            isError = address.isNotBlank() && url == null,
        )
    }
}
