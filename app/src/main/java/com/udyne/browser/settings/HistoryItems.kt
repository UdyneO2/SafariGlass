package com.udyne.browser.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.udyne.browser.R
import com.udyne.browser.history.History
import com.udyne.browser.history.HistoryEntry
import com.udyne.browser.history.localDay
import com.udyne.browser.ui.components.DialogButton
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.components.IosDialog
import com.udyne.browser.ui.components.IosField
import com.udyne.browser.ui.theme.fdp
import java.text.DateFormat
import java.util.Date

fun LazyListScope.historyItems(
    entries: List<HistoryEntry>,
    query: String,
    onQuery: (String) -> Unit,
    onOpen: (String) -> Unit,
    onRemove: (HistoryEntry) -> Unit,
    onClear: () -> Unit,
) {
    val days = History.search(entries, query).groupBy { localDay(it.time) }
    item(key = "search") { IosField(query, onQuery, stringResource(R.string.search_history)) }
    if (days.isEmpty()) item(key = "noHistory") { Text(stringResource(R.string.history_empty)) }
    days.forEach { (day, visits) ->
        item(key = "day$day") { DayHeader(day, visits.first().time) }
        items(visits, key = { "h${it.time} ${it.url}" }) { entry ->
            Box(Modifier.animateItem()) {
                EntryRow(entry, onOpen = { onOpen(entry.url) }) { onRemove(entry) }
            }
        }
    }
    if (entries.isNotEmpty()) {
        item(key = "clear") {
            TextButton(onClick = onClear) {
                Text(stringResource(R.string.clear_history), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun DayHeader(day: Long, time: Long) {
    val locale = LocalConfiguration.current.locales[0]
    val text = when (localDay(System.currentTimeMillis()) - day) {
        0L -> stringResource(R.string.today)
        1L -> stringResource(R.string.yesterday)
        else -> DateFormat.getDateInstance(DateFormat.LONG, locale).format(Date(time))
    }
    Text(text, style = MaterialTheme.typography.titleSmall)
}

@Composable
fun EntryRow(entry: HistoryEntry, onOpen: () -> Unit, onDelete: () -> Unit) {
    GroupedCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(start = 16.fdp, top = 4.fdp, bottom = 4.fdp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(entry.title.ifBlank { entry.url }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    entry.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    painterResource(R.drawable.ic_close),
                    stringResource(R.string.delete),
                    Modifier.size(16.fdp),
                )
            }
        }
    }
}

@Composable
fun ConfirmClearHistory(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    IosDialog(
        title = stringResource(R.string.clear_history),
        cancel = DialogButton(stringResource(R.string.cancel), onClick = onDismiss),
        confirm = DialogButton(stringResource(R.string.delete), destructive = true, onClick = onConfirm),
        onDismiss = onDismiss,
    ) {
        Text(stringResource(R.string.clear_history_body), textAlign = TextAlign.Center)
    }
}
