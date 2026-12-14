package com.udyne.browser.settings

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.download.Downloads
import com.udyne.browser.download.folderLabel
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.theme.fdp

private const val ACCESS =
    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

/** Ketuk untuk memilih folder lewat pemilih sistem. */
@Composable
fun FolderRow() {
    val context = LocalContext.current
    val downloads = Downloads.of(context)
    val folder by downloads.saveFolder.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) {
        if (it != null) {
            context.contentResolver.takePersistableUriPermission(it, ACCESS)
            downloads.setSaveFolder(it.toString())
        }
    }
    val name = if (folder.isEmpty()) stringResource(R.string.default_folder)
    else folderLabel(DocumentsContract.getTreeDocumentId(Uri.parse(folder)))
    GroupedCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { picker.launch(null) }
                .heightIn(min = 52.fdp)
                .padding(start = 16.fdp, end = 4.fdp),
        ) {
            Column(Modifier.weight(1f).padding(vertical = 8.fdp)) {
                Text(stringResource(R.string.download_folder))
                Text(
                    name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                )
            }
            if (folder.isNotEmpty()) {
                TextButton(onClick = { downloads.setSaveFolder("") }) {
                    Text(stringResource(R.string.default_choice))
                }
            }
        }
    }
}
