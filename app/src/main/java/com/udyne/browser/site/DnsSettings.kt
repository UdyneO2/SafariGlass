package com.udyne.browser.site

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.udyne.browser.R
import com.udyne.browser.dns.DnsChoice
import com.udyne.browser.dns.DnsSwitcher
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.components.IosField
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

/** Pengalih DNS over HTTPS. Berlaku untuk halaman web di aplikasi ini saja. */
@Composable
fun DnsSettings(selected: DnsChoice, onSelect: (DnsChoice) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.fdp)) {
        Text(
            stringResource(R.string.dns_title),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.fdp),
        )
        GroupedCard {
            if (!DnsSwitcher.supported) {
                Text(stringResource(R.string.dns_unsupported), Modifier.padding(16.fdp))
                return@GroupedCard
            }
            DnsChoice.presets.forEach { choice ->
                DnsRow(choice.label, choice.key == selected.key) { onSelect(choice) }
                HorizontalDivider(Modifier.padding(start = 16.fdp), color = barColors.separator)
            }
            CustomDns(selected, onSelect)
        }
    }
}

@Composable
private fun DnsRow(label: String, checked: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(checked, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 44.fdp)
            .padding(horizontal = 16.fdp),
    ) {
        Text(label, Modifier.weight(1f))
        if (checked) {
            Icon(
                painterResource(R.drawable.ic_check),
                null,
                Modifier.size(18.fdp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun CustomDns(selected: DnsChoice, onSelect: (DnsChoice) -> Unit) {
    val current = if (selected in DnsChoice.presets) "" else selected.key
    var url by rememberSaveable { mutableStateOf(current) }
    val custom = DnsChoice.custom(url)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 8.fdp, top = 6.fdp, bottom = 6.fdp),
    ) {
        IosField(url, { url = it }, stringResource(R.string.dns_custom), Modifier.weight(1f))
        val usable = custom != null && custom.key != selected.key
        Text(
            stringResource(R.string.dns_use),
            color = if (usable) MaterialTheme.colorScheme.primary else barColors.disabled,
            modifier = Modifier
                .clickable(usable, role = Role.Button) { custom?.let(onSelect) }
                .padding(horizontal = 12.fdp, vertical = 10.fdp),
        )
    }
}
