package com.udyne.browser.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
    onToggleHttp: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.fdp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.fdp, end = 16.fdp, bottom = tabBarSpace()),
    ) {
        SwitchRow(stringResource(R.string.allow_http), allowHttp, onToggleHttp)
        Note(R.string.allow_http_risk)
        Heading(R.string.search_engine)
        ChoiceCard(SearchEngine.entries.map { it.label }, prefs.engine.ordinal) {
            onChange(prefs.copy(engine = SearchEngine.entries[it]))
        }
        Heading(R.string.user_agent)
        UserAgentSetting(prefs, onChange)
        Heading(R.string.external_player_heading)
        PlayerSetting(prefs, onChange)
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
    ChoiceCard(names, prefs.agent.ordinal) {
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
    ChoiceCard(labels, selected) {
        onChange(prefs.copy(player = players.getOrNull(it - 1)?.packageName.orEmpty()))
    }
    Note(R.string.external_player_note)
}

/** Daftar pilihan tunggal dengan centang. */
@Composable
private fun ChoiceCard(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    GroupedCard {
        labels.forEachIndexed { index, label ->
            if (index > 0) HorizontalDivider(color = barColors.separator)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(index == selected, role = Role.RadioButton) { onSelect(index) }
                    .heightIn(min = 44.fdp)
                    .padding(horizontal = 16.fdp),
            ) {
                Text(label, Modifier.weight(1f))
                if (index == selected) {
                    Icon(
                        painterResource(R.drawable.ic_check), null, Modifier.size(18.fdp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun Heading(text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(start = 16.fdp, top = 12.fdp),
    )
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
