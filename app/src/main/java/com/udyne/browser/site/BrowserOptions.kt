package com.udyne.browser.site

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.udyne.browser.R
import com.udyne.browser.ui.components.DialogButton
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.components.IosDialog
import com.udyne.browser.ui.theme.fdp

const val CLEAR_CACHE = 1
const val CLEAR_COOKIES = 2
const val CLEAR_HISTORY = 4
const val CLEAR_ALL = CLEAR_CACHE or CLEAR_COOKIES or CLEAR_HISTORY

private val CHOICES = listOf(
    CLEAR_CACHE to R.string.data_cache,
    CLEAR_COOKIES to R.string.data_cookies,
    CLEAR_HISTORY to R.string.history,
    CLEAR_ALL to R.string.data_all,
)

/** Satu tombol hapus data; jenisnya dipilih di dialog. */
@Composable
fun BrowserOptions(onClear: (Int) -> Unit) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    GroupedCard {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { confirming = true }
                .heightIn(min = 44.fdp),
        ) {
            Text(stringResource(R.string.clear_data), color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirming) ClearDialog({ confirming = false }, onClear)
}

@Composable
private fun ClearDialog(onDismiss: () -> Unit, onClear: (Int) -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    IosDialog(
        title = stringResource(R.string.clear_data),
        cancel = DialogButton(stringResource(R.string.cancel), onClick = onDismiss),
        confirm = DialogButton(
            stringResource(R.string.delete), enabled = selected != 0, destructive = true,
        ) {
            onClear(selected)
            onDismiss()
        },
        onDismiss = onDismiss,
    ) {
        CHOICES.forEach { (bits, label) ->
            val checked = selected and bits == bits
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(checked, role = Role.Checkbox) {
                        selected = if (checked) selected and bits.inv() else selected or bits
                    }
                    .heightIn(min = 40.fdp),
            ) {
                Text(stringResource(label), Modifier.weight(1f))
                if (checked) {
                    Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.fdp))
                }
            }
        }
        Text(
            stringResource(R.string.clear_data_body),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
    }
}
