package com.udyne.browser.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.webkit.WebViewFeature
import com.udyne.browser.R
import com.udyne.browser.data.BrowsingPrefs
import com.udyne.browser.dns.DnsChoice
import com.udyne.browser.download.Downloads
import com.udyne.browser.download.MAX_ACTIVE_LIMIT
import com.udyne.browser.download.MAX_PARTS
import com.udyne.browser.site.BrowserOptions
import com.udyne.browser.site.DnsSettings
import com.udyne.browser.site.SiteViewModel
import com.udyne.browser.ui.components.CollapsibleSection
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.theme.fdp

class GeneralActions(
    val dns: (DnsChoice) -> Unit,
    val toggleBlocking: () -> Unit,
    val accounts: () -> Unit,
    val siteChanged: () -> Unit,
    val dataCleared: (Int) -> Unit,
    val browsing: (BrowsingPrefs) -> Unit,
)

private val SECTIONS = listOf(
    R.string.section_site, R.string.section_data, R.string.section_privacy,
    R.string.downloads, R.string.section_misc,
)

private val SECTION_ICONS = listOf(
    R.drawable.ic_globe, R.drawable.ic_download, R.drawable.ic_shield,
    R.drawable.ic_download, R.drawable.ic_settings,
)

/** Tidak boleh berisi LazyColumn karena seluruh kolom sudah bisa digulir. */
@Composable
fun GeneralTab(
    site: SiteViewModel,
    host: String?,
    dns: DnsChoice,
    blocking: Boolean,
    prefs: BrowsingPrefs,
    actions: GeneralActions,
    query: String,
) {
    // Satu bit per bagian; semuanya tertutup di awal.
    var open by rememberSaveable { mutableIntStateOf(0) }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.fdp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.fdp, end = 16.fdp, bottom = tabBarSpace()),
    ) {
        if (query.isBlank()) QuickGrid(blocking, prefs, actions)
        SECTIONS.forEachIndexed { index, title ->
            val bit = 1 shl index
            val name = stringResource(title)
            if (!matches(query, name)) return@forEachIndexed
            // Hasil pencarian dibuka agar isinya langsung terlihat.
            val expanded = open and bit != 0 || query.isNotBlank()
            CollapsibleSection(name, expanded, { open = open xor bit }, SECTION_ICONS[index]) {
                when (index) {
                    0 -> SiteSection(site, host, actions.siteChanged)
                    1 -> DataSection(actions)
                    2 -> PrivacySection(prefs, actions.browsing)
                    3 -> DownloadSection()
                    else -> {
                        DnsSettings(dns, actions.dns)
                        SwitchRow(
                            stringResource(R.string.tracker_blocker), blocking,
                            actions.toggleBlocking,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DataSection(actions: GeneralActions) {
    GroupedCard {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = actions.accounts)
                .heightIn(min = 44.fdp)
                .padding(horizontal = 16.fdp),
        ) {
            Text(stringResource(R.string.accounts))
        }
    }
    BrowserOptions(actions.dataCleared)
}

@Composable
private fun DownloadSection() {
    val downloads = Downloads.of(LocalContext.current)
    val parts by downloads.partsPerFile.collectAsStateWithLifecycle()
    val active by downloads.maxActive.collectAsStateWithLifecycle()
    FolderRow()
    StepperRow(stringResource(R.string.parts_per_file), parts, MAX_PARTS, downloads::setPartsPerFile)
    StepperRow(
        stringResource(R.string.max_active), active, MAX_ACTIVE_LIMIT, downloads::setMaxActive,
    )
}

@Composable
private fun PrivacySection(prefs: BrowsingPrefs, onChange: (BrowsingPrefs) -> Unit) {
    SwitchRow(stringResource(R.string.do_not_track), prefs.doNotTrack) {
        onChange(prefs.copy(doNotTrack = !prefs.doNotTrack))
    }
    SwitchRow(stringResource(R.string.block_webrtc), prefs.blockWebRtc) {
        onChange(prefs.copy(blockWebRtc = !prefs.blockWebRtc))
    }
    val supported = WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
    Text(
        stringResource(if (supported) R.string.privacy_note else R.string.privacy_unsupported),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.fdp),
    )
}
