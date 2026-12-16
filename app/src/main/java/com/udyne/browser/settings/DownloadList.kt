package com.udyne.browser.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.browser.toast
import com.udyne.browser.browser.IncomingLinks
import com.udyne.browser.download.DownloadItem
import com.udyne.browser.download.Hls
import com.udyne.browser.download.DownloadState
import com.udyne.browser.download.Downloads
import com.udyne.browser.download.formatBytes
import com.udyne.browser.download.label
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.components.MOTION_MS
import com.udyne.browser.ui.theme.fdp

@Composable
fun DownloadList(bottomSpace: Dp) {
    val downloads = Downloads.of(LocalContext.current)
    val items by downloads.items.collectAsStateWithLifecycle()
    // Yang belum selesai di atas, lalu yang terbaru.
    val visible = items.filterNot { it.private }
        .sortedWith(compareBy<DownloadItem> { it.state == DownloadState.DONE }.thenByDescending { it.id })
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.fdp),
        contentPadding = PaddingValues(start = 16.fdp, end = 16.fdp, bottom = bottomSpace),
    ) {
        item { FolderRow() }
        if (visible.isEmpty()) item { Text(stringResource(R.string.downloads_empty)) }
        items(visible, key = { it.id }) {
            Box(Modifier.animateItem()) { DownloadRow(it, downloads) }
        }
    }
}

@Composable
private fun DownloadRow(item: DownloadItem, downloads: Downloads) {
    GroupedCard {
        Column(Modifier.padding(start = 16.fdp, end = 8.fdp, top = 12.fdp)) {
            Text(item.name, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
            val size = if (Hls.isPlaylistUrl(item.url)) {
                stringResource(R.string.segments_progress, item.done, item.total)
            } else {
                formatBytes(item.done) + " / " + formatBytes(item.total)
            }
            Text(
                stringResource(label(item.state)) + "  " + size,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            item.resumable?.let {
                Text(
                    stringResource(if (it) R.string.can_resume else R.string.cannot_resume),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (item.state != DownloadState.DONE && item.total > 0) {
                val progress by animateFloatAsState(
                    item.done.toFloat() / item.total, tween(MOTION_MS), label = "progress",
                )
                LinearProgressIndicator(
                    progress = { progress },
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
        val stale = item.state == DownloadState.PAUSED || item.state == DownloadState.FAILED
        if (stale && item.referrer.startsWith("http")) {
            TextButton(onClick = {
                downloads.startRefresh(item.id)
                context.toast(R.string.update_link_hint)
                IncomingLinks.open(item.referrer)
            }) { Text(stringResource(R.string.update_link)) }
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
