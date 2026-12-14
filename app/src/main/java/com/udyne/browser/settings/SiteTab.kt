package com.udyne.browser.settings

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.site.ALL_SITES
import com.udyne.browser.site.PermissionList
import com.udyne.browser.site.SiteViewModel
import com.udyne.browser.ui.components.SegmentedControl

/** Izin situs. [host] null berarti belum ada situs, sehingga hanya setelan semua situs. */
@Composable
fun SiteSection(site: SiteViewModel, host: String?, onChanged: () -> Unit) {
    val policies by site.policies.collectAsStateWithLifecycle()
    var allSites by rememberSaveable { mutableStateOf(false) }
    val target = if (allSites || host == null) ALL_SITES else host
    if (host != null) {
        val scopes = listOf(host, stringResource(R.string.all_sites))
        SegmentedControl(scopes, if (allSites) 1 else 0) { allSites = it == 1 }
    }
    PermissionList(policies, target) { permission, policy ->
        site.set(permission, target, policy)
        onChanged()
    }
}
