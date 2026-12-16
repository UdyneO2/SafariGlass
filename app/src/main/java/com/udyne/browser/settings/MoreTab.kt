package com.udyne.browser.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.ui.components.CollapsibleSection
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.theme.fdp

/** Tab Lainnya: browser utama, userscript, dan Tentang. */
@Composable
fun MoreTab(query: String, onLog: () -> Unit, onScripts: () -> Unit) {
    var about by rememberSaveable { mutableStateOf(false) }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.fdp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.fdp, end = 16.fdp, bottom = tabBarSpace()),
    ) {
        InfoCard(R.string.default_browser, R.string.default_browser_note, query) {
            DefaultBrowserButton()
        }
        InfoCard(R.string.userscripts, R.string.scripts_summary, query) {
            TextButton(onClick = onScripts) { Text(stringResource(R.string.manage)) }
        }
        val title = stringResource(R.string.tab_about)
        if (matches(query, title)) {
            CollapsibleSection(title, about, { about = !about }, R.drawable.ic_info) {
                AboutContent(onLog)
            }
        }
    }
}

@Composable
private fun InfoCard(
    title: Int,
    note: Int,
    query: String,
    action: @Composable () -> Unit,
) {
    val name = stringResource(title)
    if (!matches(query, name)) return
    GroupedCard {
        Column(Modifier.padding(10.fdp), verticalArrangement = Arrangement.spacedBy(4.fdp)) {
            Text(name, style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            action()
        }
    }
}

@Composable
private fun DefaultBrowserButton() {
    val context = LocalContext.current
    TextButton(
        onClick = {
            val intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        },
    ) { Text(stringResource(R.string.open_system_settings)) }
}
