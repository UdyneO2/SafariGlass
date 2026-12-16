package com.udyne.browser.site

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.ui.components.DialogButton
import com.udyne.browser.ui.components.IosDialog
import com.udyne.browser.ui.components.IosSwitch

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
    IosDialog(
        title = stringResource(R.string.prompt_title, prompt.host, names),
        cancel = DialogButton(stringResource(R.string.block)) { onAnswer(false, keep) },
        confirm = DialogButton(stringResource(R.string.allow)) { onAnswer(true, keep) },
        onDismiss = { onAnswer(false, false) },
    ) {
        Text(
            prompt.detail,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        if (prompt.canRemember) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(keep, role = Role.Switch) { keep = it },
            ) {
                Text(stringResource(R.string.remember_site), Modifier.weight(1f))
                IosSwitch(keep)
            }
        }
    }
}
