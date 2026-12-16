package com.udyne.browser.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.browser.AdBlock
import com.udyne.browser.browser.Playback
import com.udyne.browser.browser.toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.udyne.browser.R
import com.udyne.browser.browser.AgentChoice
import com.udyne.browser.browser.SearchEngine
import com.udyne.browser.data.BrowsingPrefs
import com.udyne.browser.player.videoPlayers
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.components.IosField
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

@Composable
fun AdvancedTab(
    allowHttp: Boolean,
    prefs: BrowsingPrefs,
    onChange: (BrowsingPrefs) -> Unit,
    query: String,
    onToggleHttp: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.fdp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.fdp, end = 16.fdp, bottom = tabBarSpace()),
    ) {
        val http = stringResource(R.string.allow_http)
        if (matches(query, http)) {
            SwitchRow(http, allowHttp, onToggleHttp)
            Note(R.string.allow_http_risk)
        }
        val background = stringResource(R.string.play_in_background)
        if (matches(query, background)) {
            val enabled by Playback.backgroundFlow.collectAsStateWithLifecycle()
            val context = LocalContext.current
            SwitchRow(background, enabled) { Playback.setBackground(context, !enabled) }
            Note(R.string.play_in_background_note)
        }
        Card(R.string.search_engine, query) {
            Chips(SearchEngine.entries.map { it.label }, prefs.engine.ordinal) {
                onChange(prefs.copy(engine = SearchEngine.entries[it]))
            }
        }
        Card(R.string.user_agent, query) { UserAgentSetting(prefs, onChange) }
        Card(R.string.external_player_heading, query) { PlayerSetting(prefs, onChange) }
        Card(R.string.ad_filters, query) { AdFilterSetting() }
    }
}

/** Kartu ringkas berjudul; disembunyikan bila tidak cocok dengan pencarian. */
@Composable
private fun Card(title: Int, query: String, content: @Composable ColumnScope.() -> Unit) {
    val name = stringResource(title)
    if (!matches(query, name)) return
    GroupedCard {
        Column(Modifier.padding(10.fdp), verticalArrangement = Arrangement.spacedBy(8.fdp)) {
            Text(name, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}

/** Pilihan tunggal berupa chip yang turun baris bila tidak muat. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.fdp),
        verticalArrangement = Arrangement.spacedBy(6.fdp),
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Surface(
                shape = CircleShape,
                color = if (active) MaterialTheme.colorScheme.primary
                else barColors.disabled.copy(alpha = 0.16f),
                contentColor = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.selectable(active, role = Role.RadioButton) { onSelect(index) },
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 12.fdp, vertical = 6.fdp),
                )
            }
        }
    }
}

@Composable
private fun UserAgentSetting(prefs: BrowsingPrefs, onChange: (BrowsingPrefs) -> Unit) {
    val names = AgentChoice.entries.map {
        when (it) {
            AgentChoice.DEFAULT -> stringResource(R.string.default_choice)
            AgentChoice.CUSTOM -> stringResource(R.string.custom)
            else -> it.label
        }
    }
    Chips(names, prefs.agent.ordinal) {
        onChange(prefs.copy(agent = AgentChoice.entries[it]))
    }
    // Teks disimpan lokal agar kursor tidak melompat saat setelan diperbarui.
    var custom by rememberSaveable { mutableStateOf(prefs.customAgent) }
    if (prefs.agent == AgentChoice.CUSTOM) {
        IosField(
            custom,
            {
                custom = it
                onChange(prefs.copy(customAgent = it))
            },
            stringResource(R.string.user_agent),
        )
    }
}

@Composable
private fun PlayerSetting(prefs: BrowsingPrefs, onChange: (BrowsingPrefs) -> Unit) {
    val context = LocalContext.current
    val players = remember { context.videoPlayers() }
    val labels = listOf(stringResource(R.string.always_ask)) + players.map { it.label }
    val selected = players.indexOfFirst { it.packageName == prefs.player } + 1
    Chips(labels, selected) {
        onChange(prefs.copy(player = players.getOrNull(it - 1)?.packageName.orEmpty()))
    }
    Note(R.string.external_player_note)
}

@Composable
private fun Note(text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.fdp),
    )
}

@Composable
private fun AdFilterSetting() {
    val context = LocalContext.current
    val info by AdBlock.info.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }
    val handler = remember { Handler(Looper.getMainLooper()) }
    Text(
        stringResource(R.string.ad_filters_info, info.rules),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    TextButton(
        onClick = {
            busy = true
            AdBlock.update(context) { ok ->
                handler.post {
                    busy = false
                    context.toast(if (ok) R.string.ad_filters_done else R.string.ad_filters_failed)
                }
            }
        },
        enabled = !busy,
    ) { Text(stringResource(if (busy) R.string.ad_filters_updating else R.string.ad_filters_update)) }
}
