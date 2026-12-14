package com.udyne.browser.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.history.History
import com.udyne.browser.history.HistoryEntry
import com.udyne.browser.history.HistoryStore
import com.udyne.browser.history.localDay
import com.udyne.browser.ui.components.DialogButton
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.components.IosDialog
import com.udyne.browser.ui.components.IosField
import com.udyne.browser.ui.theme.fdp
import java.text.DateFormat
import java.util.Date

@Composable
fun HistoryList(bottomSpace: Dp, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val store = HistoryStore.of(context)
    val entries by store.entries.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var confirming by rememberSaveable { mutableStateOf(false) }
    val days = History.search(entries, query).groupBy { localDay(it.time) }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.fdp),
        contentPadding = PaddingValues(start = 16.fdp, end = 16.fdp, bottom = bottomSpace),
    ) {
        item { IosField(query, { query = it }, stringResource(R.string.search_history)) }
        if (days.isEmpty()) item { Text(stringResource(R.string.history_empty)) }
        days.forEach { (day, visits) ->
            item(key = "day$day") { DayHeader(day, visits.first().time) }
            items(visits, key = { "${it.time} ${it.url}" }) { entry ->
                Box(Modifier.animateItem()) {
                    HistoryRow(entry, onOpen) { store.remove(entry) }
                }
            }
        }
        if (entries.isNotEmpty()) {
            item {
                TextButton(onClick = { confirming = true }) {
                    Text(stringResource(R.string.clear_history), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
    if (confirming) {
        ConfirmClearHistory({ confirming = false }) {
            store.clear()
            confirming = false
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
private fun HistoryRow(entry: HistoryEntry, onOpen: (String) -> Unit, onDelete: () -> Unit) {
    GroupedCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(role = Role.Button) { onOpen(entry.url) }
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
private fun ConfirmClearHistory(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    IosDialog(
        title = stringResource(R.string.clear_history),
        cancel = DialogButton(stringResource(R.string.cancel), onClick = onDismiss),
        confirm = DialogButton(stringResource(R.string.delete), destructive = true, onClick = onConfirm),
        onDismiss = onDismiss,
    ) {
        Text(stringResource(R.string.clear_history_body), textAlign = TextAlign.Center)
    }
}
