package com.udyne.browser.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.udyne.browser.R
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
    val history: () -> Unit,
    val siteChanged: () -> Unit,
    val dataCleared: () -> Unit,
)

private val SECTIONS = listOf(
    R.string.section_site, R.string.section_data, R.string.downloads, R.string.section_misc,
)

/** Tidak boleh berisi LazyColumn karena seluruh kolom sudah bisa digulir. */
@Composable
fun GeneralTab(
    site: SiteViewModel,
    host: String?,
    dns: DnsChoice,
    blocking: Boolean,
    actions: GeneralActions,
) {
    // Satu bit per bagian; semuanya tertutup di awal.
    var open by rememberSaveable { mutableIntStateOf(0) }
    Column(
        verticalArrangement = Arrangement.spacedBy(12.fdp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.fdp, end = 16.fdp, bottom = tabBarSpace()),
    ) {
        SECTIONS.forEachIndexed { index, title ->
            val bit = 1 shl index
            CollapsibleSection(stringResource(title), open and bit != 0, { open = open xor bit }) {
                when (index) {
                    0 -> SiteSection(site, host, actions.siteChanged)
                    1 -> DataSection(site, actions)
                    2 -> DownloadSection()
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
private fun DataSection(site: SiteViewModel, actions: GeneralActions) {
    GroupedCard {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = actions.history)
                .heightIn(min = 44.fdp)
                .padding(horizontal = 16.fdp),
        ) {
            Text(stringResource(R.string.history))
        }
    }
    BrowserOptions(site, actions.dataCleared)
}

@Composable
private fun DownloadSection() {
    val downloads = Downloads.of(LocalContext.current)
    val parts by downloads.partsPerFile.collectAsStateWithLifecycle()
    val active by downloads.maxActive.collectAsStateWithLifecycle()
    StepperRow(stringResource(R.string.parts_per_file), parts, MAX_PARTS, downloads::setPartsPerFile)
    StepperRow(
        stringResource(R.string.max_active), active, MAX_ACTIVE_LIMIT, downloads::setMaxActive,
    )
}
