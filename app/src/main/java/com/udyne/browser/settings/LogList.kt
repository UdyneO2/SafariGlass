package com.udyne.browser.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.log.AppLog
import com.udyne.browser.log.LogEntry
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.theme.fdp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LogList(bottomSpace: Dp, onDisable: () -> Unit) {
    val entries by AppLog.entries.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.fdp),
        contentPadding = PaddingValues(start = 16.fdp, end = 16.fdp, bottom = bottomSpace),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.fdp)) {
                TextButton(onClick = { copy(context, entries) }) {
                    Text(stringResource(R.string.copy_all))
                }
                TextButton(onClick = AppLog::clear) { Text(stringResource(R.string.delete)) }
                TextButton(onClick = onDisable) { Text(stringResource(R.string.disable_developer)) }
            }
        }
        if (entries.isEmpty()) item { Text(stringResource(R.string.log_empty)) }
        items(entries) { LogRow(it) }
    }
}

@Composable
private fun LogRow(entry: LogEntry) {
    GroupedCard {
        SelectionContainer {
            Text(
                format(entry),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(12.fdp),
            )
        }
    }
}

private fun format(entry: LogEntry): String {
    val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(entry.time))
    return "$time [${entry.tag}] ${entry.message}"
}

private fun copy(context: Context, entries: List<LogEntry>) {
    val text = entries.joinToString("\n", transform = ::format).take(100_000)
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText("log", text))
}
