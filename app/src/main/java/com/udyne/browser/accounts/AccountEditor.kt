package com.udyne.browser.accounts

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.ui.components.DialogButton
import com.udyne.browser.ui.components.IosDialog
import com.udyne.browser.ui.components.IosField

@Composable
fun AccountEditor(
    old: Account,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (Account) -> Unit,
) {
    var site by remember { mutableStateOf(old.site) }
    var user by remember { mutableStateOf(old.user) }
    var password by remember { mutableStateOf(old.password) }
    var visible by remember { mutableStateOf(false) }
    val ready = site.isNotBlank() && password.isNotEmpty()
    IosDialog(
        title = stringResource(R.string.account),
        cancel = DialogButton(stringResource(R.string.cancel), onClick = onDismiss),
        confirm = DialogButton(stringResource(R.string.save), enabled = ready) {
            onSave(old.copy(site = site.trim(), user = user.trim(), password = password))
        },
        onDismiss = onDismiss,
    ) {
        IosField(site, { site = it }, stringResource(R.string.address))
        IosField(user, { user = it }, stringResource(R.string.username))
        IosField(password, { password = it }, stringResource(R.string.password), secret = !visible)
        TextButton(onClick = { visible = !visible }) {
            Text(stringResource(if (visible) R.string.hide else R.string.show))
        }
        if (old.id != 0L) {
            TextButton(onClick = onDelete) {
                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
