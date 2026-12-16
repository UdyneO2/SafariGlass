package com.udyne.browser.accounts

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.theme.fdp

private val NEW = Account(0, "", "", "")

@Composable
fun AccountList(bottomSpace: Dp) {
    val store = AccountStore.of(LocalContext.current)
    val accounts by store.accounts.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Account?>(null) }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.fdp),
        contentPadding = PaddingValues(start = 16.fdp, end = 16.fdp, bottom = bottomSpace),
    ) {
        item {
            Row {
                TextButton(onClick = { editing = NEW }) { Text(stringResource(R.string.add)) }
                Spacer(Modifier.weight(1f))
                AccountTransfer(store)
            }
        }
        if (accounts.isEmpty()) item { Text(stringResource(R.string.accounts_empty)) }
        items(accounts, key = { it.id }) { account ->
            AccountRow(account) { editing = account }
        }
        item {
            Text(
                stringResource(R.string.accounts_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    editing?.let { account ->
        AccountEditor(
            account,
            onDismiss = { editing = null },
            onDelete = {
                store.remove(account)
                editing = null
            },
        ) {
            store.save(it)
            editing = null
        }
    }
}

@Composable
private fun AccountRow(account: Account, onEdit: () -> Unit) {
    val context = LocalContext.current
    GroupedCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onEdit)
                .padding(start = 16.fdp, top = 6.fdp, bottom = 6.fdp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(account.site, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    account.user,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = { context.copySecret(account.password) }) {
                Text(stringResource(R.string.copy_password))
            }
        }
    }
}

/** Ditandai sensitif agar Android 13+ tidak menampilkan isinya di pratinjau clipboard. */
private fun Context.copySecret(text: String) {
    val clip = ClipData.newPlainText("", text)
    clip.description.extras = PersistableBundle().apply {
        putBoolean("android.content.extra.IS_SENSITIVE", true)
    }
    getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}
