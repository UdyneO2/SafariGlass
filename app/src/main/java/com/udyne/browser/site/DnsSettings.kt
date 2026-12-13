package com.udyne.browser.site

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.udyne.browser.R
import com.udyne.browser.dns.DnsChoice
import com.udyne.browser.dns.DnsSwitcher
import com.udyne.browser.ui.theme.fdp

/** Pengalih DNS over HTTPS. Berlaku untuk halaman web di aplikasi ini saja. */
@Composable
fun DnsSettings(selected: DnsChoice, onSelect: (DnsChoice) -> Unit) {
    Column {
        Text(stringResource(R.string.dns_title), style = MaterialTheme.typography.titleMedium)
        if (!DnsSwitcher.supported) {
            Text(stringResource(R.string.dns_unsupported))
            return@Column
        }
        DnsChoice.presets.forEach { choice ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(choice.key == selected.key, role = Role.RadioButton) {
                        onSelect(choice)
                    }
                    .heightIn(min = 44.fdp),
            ) {
                RadioButton(selected = choice.key == selected.key, onClick = null)
                Text(choice.label, Modifier.padding(start = 12.fdp))
            }
        }
        CustomDns(selected, onSelect)
    }
}

@Composable
private fun CustomDns(selected: DnsChoice, onSelect: (DnsChoice) -> Unit) {
    val current = if (selected in DnsChoice.presets) "" else selected.key
    var url by rememberSaveable { mutableStateOf(current) }
    val custom = DnsChoice.custom(url)
    OutlinedTextField(
        value = url,
        onValueChange = { url = it },
        label = { Text(stringResource(R.string.dns_custom)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    TextButton(enabled = custom != null, onClick = { custom?.let(onSelect) }) {
        Text(stringResource(R.string.dns_use))
    }
}
