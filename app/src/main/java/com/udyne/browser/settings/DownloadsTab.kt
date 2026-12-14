package com.udyne.browser.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.browser.toast
import com.udyne.browser.download.DownloadItem
import com.udyne.browser.download.DownloadState
import com.udyne.browser.download.Downloads
import com.udyne.browser.download.MAX_PARTS
import com.udyne.browser.download.formatBytes
import com.udyne.browser.download.label
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.theme.fdp

@Composable
fun DownloadsTab() {
    val context = LocalContext.current
    val downloads = Downloads.of(context)
    val items by downloads.items.collectAsStateWithLifecycle()
    val parts by downloads.partsPerFile.collectAsStateWithLifecycle()
    val visible = items.filterNot { it.private }.asReversed()
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.fdp),
        contentPadding = PaddingValues(start = 16.fdp, end = 16.fdp, bottom = tabBarSpace()),
    ) {
        item { PartsSetting(parts, downloads::setPartsPerFile) }
        if (visible.isEmpty()) item { Text(stringResource(R.string.downloads_empty)) }
        items(visible, key = { it.id }) { DownloadRow(it, downloads) }
    }
}

@Composable
private fun PartsSetting(parts: Int, onChange: (Int) -> Unit) {
    GroupedCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.fdp, end = 4.fdp),
        ) {
            Text(stringResource(R.string.parts_per_file), Modifier.weight(1f))
            TextButton(onClick = { onChange(parts - 1) }, enabled = parts > 1) { Text("−") }
            Text("$parts")
            TextButton(onClick = { onChange(parts + 1) }, enabled = parts < MAX_PARTS) { Text("+") }
        }
    }
}

@Composable
private fun DownloadRow(item: DownloadItem, downloads: Downloads) {
    GroupedCard {
        Column(Modifier.padding(start = 16.fdp, end = 8.fdp, top = 12.fdp)) {
            Text(item.name, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
            Text(
                stringResource(label(item.state)) + "  " + formatBytes(item.done) +
                    " / " + formatBytes(item.total),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (item.state != DownloadState.DONE && item.total > 0) {
                LinearProgressIndicator(
                    progress = { item.done.toFloat() / item.total },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.fdp, end = 8.fdp),
                )
            }
            DownloadActions(item, downloads)
        }
    }
}

@Composable
private fun DownloadActions(item: DownloadItem, downloads: Downloads) {
    val context = LocalContext.current
    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
        when (item.state) {
            DownloadState.RUNNING, DownloadState.QUEUED ->
                TextButton(onClick = { downloads.pause(item.id) }) {
                    Text(stringResource(R.string.pause))
                }
            DownloadState.PAUSED, DownloadState.FAILED ->
                TextButton(onClick = { downloads.resume(item.id) }) {
                    Text(stringResource(R.string.resume))
                }
            DownloadState.DONE -> TextButton(onClick = { context.open(item) }) {
                Text(stringResource(R.string.open))
            }
        }
        TextButton(onClick = { downloads.remove(item.id) }) {
            val text = if (item.state == DownloadState.DONE) R.string.delete else R.string.cancel
            Text(stringResource(text), color = MaterialTheme.colorScheme.error)
        }
    }
}

private fun Context.open(item: DownloadItem) {
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(Uri.parse(item.uri), item.mime.ifEmpty { "*/*" })
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        toast(R.string.no_app)
    }
}
