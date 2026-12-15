package com.udyne.browser.settings

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.udyne.browser.R
import com.udyne.browser.browser.openExternal
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

private val LICENSES = listOf(
    "Inter" to "SIL Open Font License 1.1",
    "Lucide" to "ISC License",
    "AndroidLiquidGlass (backdrop)" to "Apache License 2.0",
    "AndroidX, Jetpack Compose" to "Apache License 2.0",
)

/** Label, nama yang tampil, alamat. */
private val DEVELOPER_LINKS = listOf(
    Triple("Telegram", "t.me/mnrdnn", "https://t.me/mnrdnn"),
    Triple("GitHub", "udyneO2", "https://github.com/udyneO2"),
)

@Composable
fun AboutTab(onLog: () -> Unit) {
    val context = LocalContext.current
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.fdp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.fdp, end = 16.fdp, bottom = tabBarSpace()),
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        DeveloperEntry(version.orEmpty(), onLog)
        DeveloperInfo()
        GroupedCard {
            LICENSES.forEachIndexed { index, (name, license) ->
                if (index > 0) HorizontalDivider(color = barColors.separator)
                Column(Modifier.padding(horizontal = 16.fdp, vertical = 10.fdp)) {
                    Text(name)
                    Text(
                        license,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DeveloperInfo() {
    val context = LocalContext.current
    GroupedCard {
        DEVELOPER_LINKS.forEachIndexed { index, (label, handle, url) ->
            if (index > 0) HorizontalDivider(color = barColors.separator)
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { context.openExternal(Uri.parse(url)) }
                    .heightIn(min = 44.fdp)
                    .padding(horizontal = 16.fdp),
            ) {
                Text(label)
                Text(handle, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
