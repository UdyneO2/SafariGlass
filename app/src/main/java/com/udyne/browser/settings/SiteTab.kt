package com.udyne.browser.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.udyne.browser.site.ALL_SITES
import com.udyne.browser.site.DnsSettings
import com.udyne.browser.site.PermissionList
import com.udyne.browser.site.SiteViewModel
import com.udyne.browser.ui.components.SegmentedControl
import com.udyne.browser.ui.theme.fdp

/** [host] null berarti belum ada situs, sehingga hanya setelan semua situs. */
@Composable
fun SiteTab(
    site: SiteViewModel,
    host: String?,
    dns: DnsChoice,
    onDns: (DnsChoice) -> Unit,
    onChanged: () -> Unit,
) {
    val policies by site.policies.collectAsStateWithLifecycle()
    var allSites by rememberSaveable { mutableStateOf(false) }
    val target = if (allSites || host == null) ALL_SITES else host
    Column(
        verticalArrangement = Arrangement.spacedBy(16.fdp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.fdp, end = 16.fdp, bottom = tabBarSpace()),
    ) {
        if (host != null) {
            val scopes = listOf(host, stringResource(R.string.all_sites))
            SegmentedControl(scopes, if (allSites) 1 else 0) { allSites = it == 1 }
        }
        PermissionList(policies, target) { permission, policy ->
            site.set(permission, target, policy)
            onChanged()
        }
        Text(
            stringResource(R.string.dns_title),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(start = 16.fdp),
        )
        DnsSettings(dns, onDns)
    }
}
