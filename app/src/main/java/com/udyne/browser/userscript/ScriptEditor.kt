package com.udyne.browser.userscript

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
fun ScriptEditor(
    old: UserScript,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (UserScript) -> Unit,
) {
    var name by remember { mutableStateOf(old.name) }
    var patterns by remember { mutableStateOf(old.patterns) }
    var code by remember { mutableStateOf(old.code) }
    // Header ==UserScript== dipakai untuk mengisi nama dan pola yang masih kosong.
    val header = UserScripts.parseHeader(code)
    val finalName = name.ifBlank { header.name }
    val finalPatterns = patterns.ifBlank { header.patterns.joinToString("\n") }
    val ready = finalName.isNotBlank() && finalPatterns.isNotBlank() && code.isNotBlank()
    IosDialog(
        title = stringResource(R.string.userscript),
        cancel = DialogButton(stringResource(R.string.cancel), onClick = onDismiss),
        confirm = DialogButton(stringResource(R.string.save), enabled = ready) {
            onSave(old.copy(name = finalName.trim(), patterns = finalPatterns.trim(), code = code))
        },
        onDismiss = onDismiss,
    ) {
        IosField(name, { name = it }, header.name.ifBlank { stringResource(R.string.name) })
        IosField(
            patterns, { patterns = it },
            header.patterns.firstOrNull() ?: stringResource(R.string.script_match_hint),
            singleLine = false, minLines = 2,
        )
        IosField(code, { code = it }, stringResource(R.string.script_code), singleLine = false, minLines = 6)
        if (old.id != 0L) {
            TextButton(onClick = onDelete) {
                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
