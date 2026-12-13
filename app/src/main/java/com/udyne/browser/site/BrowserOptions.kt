package com.udyne.browser.site

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.udyne.browser.R
import com.udyne.browser.ui.components.DialogButton
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.components.IosDialog
import com.udyne.browser.ui.theme.fdp

@Composable
fun BrowserOptions(site: SiteViewModel, onChanged: () -> Unit) {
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
    if (!confirming) return
    IosDialog(
        title = stringResource(R.string.clear_data),
        cancel = DialogButton(stringResource(R.string.cancel)) { confirming = false },
        confirm = DialogButton(stringResource(R.string.delete), destructive = true) {
            site.clearData()
            confirming = false
            onChanged()
        },
        onDismiss = { confirming = false },
    ) {
        Text(
            stringResource(R.string.clear_data_body),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}
