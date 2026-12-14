package com.udyne.browser.settings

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
import com.udyne.browser.R
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

private val LICENSES = listOf(
    "Inter" to "SIL Open Font License 1.1",
    "Lucide" to "ISC License",
    "AndroidLiquidGlass (backdrop)" to "Apache License 2.0",
    "AndroidX dan Jetpack Compose" to "Apache License 2.0",
)

@Composable
fun AboutTab() {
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
        Text(stringResource(R.string.version, version.orEmpty()))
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
