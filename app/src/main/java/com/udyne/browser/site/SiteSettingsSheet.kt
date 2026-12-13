package com.udyne.browser.site

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.dns.DnsChoice
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

/** [host] null berarti belum ada situs, sehingga hanya setelan semua situs. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteSettingsSheet(
    site: SiteViewModel,
    host: String?,
    dns: DnsChoice,
    onDns: (DnsChoice) -> Unit,
    onChanged: () -> Unit,
    onClose: () -> Unit,
) {
    val policies by site.policies.collectAsStateWithLifecycle()
    var allSites by rememberSaveable { mutableStateOf(false) }
    val target = if (allSites || host == null) ALL_SITES else host
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = barColors.grouped,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.fdp),
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.fdp),
        ) {
            Text(
                stringResource(R.string.settings),
                style = MaterialTheme.typography.titleMedium,
            )
            if (host != null) ScopeSelector(host, allSites) { allSites = it }
            PermissionList(policies, target) { permission, policy ->
                site.set(permission, target, policy)
                onChanged()
            }
            DnsSettings(dns, onDns)
            BrowserOptions(site, onChanged)
        }
    }
}

@Composable
private fun ScopeSelector(host: String, allSites: Boolean, onSelect: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.fdp)) {
        FilterChip(!allSites, { onSelect(false) }, { Text(host, maxLines = 1) })
        FilterChip(allSites, { onSelect(true) }, { Text(stringResource(R.string.all_sites)) })
    }
}
