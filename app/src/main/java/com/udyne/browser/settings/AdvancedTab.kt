package com.udyne.browser.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.ui.theme.fdp

@Composable
fun AdvancedTab(allowHttp: Boolean, onToggle: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.fdp),
        modifier = Modifier.padding(horizontal = 16.fdp),
    ) {
        SwitchRow(stringResource(R.string.allow_http), allowHttp, onToggle)
        Text(
            stringResource(R.string.allow_http_risk),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.fdp),
        )
    }
}
