package com.udyne.browser.site

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.ui.theme.fdp

/** Dialog izin situs dan permintaan izin Android. */
@Composable
fun SitePrompts(site: SiteViewModel) {
    val prompt by site.prompt.collectAsStateWithLifecycle()
    val android by site.androidRequest.collectAsStateWithLifecycle()
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
        site::androidResult,
    )
    LaunchedEffect(android) { android?.let { launcher.launch(it.names.toTypedArray()) } }
    prompt?.let { PermissionDialog(it, site::answer) }
}

@Composable
private fun PermissionDialog(prompt: SitePrompt, onAnswer: (Boolean, Boolean) -> Unit) {
    var keep by remember(prompt) { mutableStateOf(false) }
    val names = prompt.permissions.map { stringResource(it.label) }.joinToString()
    AlertDialog(
        onDismissRequest = { onAnswer(false, false) },
        title = { Text(stringResource(R.string.prompt_title, prompt.host, names)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.fdp)) {
                Text(prompt.detail, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (prompt.canRemember) Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.toggleable(keep, role = Role.Checkbox) { keep = it },
                ) {
                    Checkbox(checked = keep, onCheckedChange = null)
                    Text(stringResource(R.string.remember_site), Modifier.padding(start = 8.fdp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAnswer(true, keep) }) {
                Text(stringResource(R.string.allow))
            }
        },
        dismissButton = {
            TextButton(onClick = { onAnswer(false, keep) }) {
                Text(stringResource(R.string.block))
            }
        },
    )
}
