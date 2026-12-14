package com.udyne.browser.download

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.udyne.browser.R
import com.udyne.browser.ui.components.DialogButton
import com.udyne.browser.ui.components.IosDialog
import com.udyne.browser.ui.theme.fdp

/** Pilih beberapa file dari halaman untuk diunduh sekaligus. */
@Composable
fun BatchDialog(links: List<String>, onDismiss: () -> Unit, onDownload: (List<String>) -> Unit) {
    var chosen by remember(links) { mutableStateOf(emptySet<String>()) }
    IosDialog(
        title = stringResource(R.string.download_many),
        cancel = DialogButton(stringResource(R.string.cancel), onClick = onDismiss),
        confirm = DialogButton(
            stringResource(R.string.download_count, chosen.size),
            enabled = chosen.isNotEmpty(),
        ) { onDownload(links.filter { it in chosen }) },
        onDismiss = onDismiss,
    ) {
        if (links.isEmpty()) {
            Text(stringResource(R.string.no_file_links))
            return@IosDialog
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.fdp)) {
            items(links) { link ->
                LinkRow(link, link in chosen) {
                    chosen = if (it) chosen + link else chosen - link
                }
            }
        }
    }
}

@Composable
private fun LinkRow(link: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Checkbox, onValueChange = onChange)
            .heightIn(min = 40.fdp),
    ) {
        Text(
            link.substringBefore('?').substringAfterLast('/'),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.MiddleEllipsis,
            modifier = Modifier.weight(1f),
        )
        if (checked) {
            Icon(
                painterResource(R.drawable.ic_check), null, Modifier.size(16.fdp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
