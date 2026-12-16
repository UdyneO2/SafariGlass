package com.udyne.browser.accounts

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.udyne.browser.R
import com.udyne.browser.browser.toast
import com.udyne.browser.ui.components.DialogButton
import com.udyne.browser.ui.components.IosDialog
import com.udyne.browser.ui.components.IosField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val FILE_NAME = "peramban-akun.pra"
private const val MAX_IMPORT = 2 * 1024 * 1024

/** Tombol Ekspor dan Impor beserta dialog frasa sandinya. */
@Composable
fun AccountTransfer(store: AccountStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }
    var passphrase by remember { mutableStateOf("") }
    var imported by remember { mutableStateOf<ByteArray?>(null) }
    val create = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        val secret = passphrase
        passphrase = ""
        if (uri != null) scope.launch { context.exportTo(uri, store, secret) }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        imported = uri?.let { context.readSmall(it) }
    }
    TextButton(onClick = { exporting = true }) { Text(stringResource(R.string.export_accounts)) }
    TextButton(onClick = { pick.launch(arrayOf("*/*")) }) {
        Text(stringResource(R.string.import_accounts))
    }
    if (exporting) {
        PassphraseDialog(R.string.export_accounts, MIN_PASSPHRASE, { exporting = false }) {
            passphrase = it
            exporting = false
            create.launch(FILE_NAME)
        }
    }
    imported?.let { data ->
        PassphraseDialog(R.string.import_accounts, 1, { imported = null }) {
            imported = null
            scope.launch { context.importFrom(data, store, it) }
        }
    }
}

private suspend fun Context.exportTo(uri: Uri, store: AccountStore, passphrase: String) {
    val done = withContext(Dispatchers.IO) {
        runCatching {
            val plain = Accounts.encode(store.accounts.value).toByteArray()
            val sealed = AccountCrypto.seal(plain, passphrase)
            contentResolver.openOutputStream(uri, "wt")!!.use { it.write(sealed) }
        }.isSuccess
    }
    toast(if (done) R.string.export_done else R.string.export_failed)
}

private suspend fun Context.importFrom(data: ByteArray, store: AccountStore, passphrase: String) {
    val plain = withContext(Dispatchers.Default) { AccountCrypto.open(data, passphrase) }
    if (plain != null) store.import(Accounts.decode(String(plain)))
    toast(if (plain != null) R.string.import_done else R.string.import_failed)
}

/** File yang terlalu besar pasti bukan hasil ekspor. */
private fun Context.readSmall(uri: Uri): ByteArray? = runCatching {
    contentResolver.openInputStream(uri)!!.use { input ->
        val buffer = ByteArray(MAX_IMPORT)
        var total = 0
        while (total < buffer.size) {
            val read = input.read(buffer, total, buffer.size - total)
            if (read < 0) break
            total += read
        }
        buffer.copyOf(total)
    }
}.getOrNull()

@Composable
private fun PassphraseDialog(
    title: Int,
    minLength: Int,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    IosDialog(
        title = stringResource(title),
        cancel = DialogButton(stringResource(R.string.cancel), onClick = onDismiss),
        confirm = DialogButton(stringResource(R.string.save_ok), enabled = text.length >= minLength) {
            onConfirm(text)
        },
        onDismiss = onDismiss,
    ) {
        Text(
            stringResource(R.string.passphrase_body, MIN_PASSPHRASE),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
        IosField(text, { text = it }, stringResource(R.string.passphrase), secret = true)
    }
}
