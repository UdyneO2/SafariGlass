package com.udyne.browser.userscript

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.components.IosSwitch
import com.udyne.browser.ui.theme.fdp

private val NEW = UserScript(0, "", "", "")

@Composable
fun UserScriptList(bottomSpace: Dp) {
    val store = UserScriptStore.of(LocalContext.current)
    val scripts by store.scripts.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<UserScript?>(null) }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.fdp),
        contentPadding = PaddingValues(start = 16.fdp, end = 16.fdp, bottom = bottomSpace),
    ) {
        item { TextButton(onClick = { editing = NEW }) { Text(stringResource(R.string.add)) } }
        if (scripts.isEmpty()) item { Text(stringResource(R.string.scripts_empty)) }
        items(scripts, key = { it.id }) { script ->
            ScriptRow(script, { editing = script }, { store.remove(script) }) { store.save(script.copy(enabled = it)) }
        }
        item {
            Text(
                stringResource(R.string.scripts_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    editing?.let { script ->
        ScriptEditor(
            script,
            onDismiss = { editing = null },
            onDelete = {
                store.remove(script)
                editing = null
            },
        ) {
            store.save(it)
            editing = null
        }
    }
}

@Composable
private fun ScriptRow(
    script: UserScript,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onEnabled: (Boolean) -> Unit,
) {
    GroupedCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.fdp, end = 12.fdp),
        ) {
            Column(
                Modifier.weight(1f).clickable(role = Role.Button, onClick = onEdit)
                    .padding(vertical = 8.fdp),
            ) {
                Text(script.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    script.patterns.lines().firstOrNull().orEmpty(),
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
                    Modifier.size(18.fdp),
                )
            }
            Box(Modifier.toggleable(script.enabled, role = Role.Switch) { onEnabled(it) }) {
                IosSwitch(script.enabled)
            }
        }
    }
}
