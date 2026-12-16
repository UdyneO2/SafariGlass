package com.udyne.browser.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.browser.toast
import com.udyne.browser.log.AppLog
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.theme.fdp

private const val TAPS_TO_UNLOCK = 7

/** Nomor versi; diketuk tujuh kali membuka mode pengembang, lalu baris Log muncul. */
@Composable
fun DeveloperEntry(version: String, onLog: () -> Unit) {
    val context = LocalContext.current
    val developer by AppLog.developer.collectAsStateWithLifecycle()
    var taps by remember { mutableIntStateOf(0) }
    Text(
        stringResource(R.string.version, version),
        modifier = Modifier
            .clickable(interactionSource = null, indication = null) {
                if (!developer && ++taps >= TAPS_TO_UNLOCK) {
                    taps = 0
                    AppLog.setDeveloper(context, true)
                    context.toast(R.string.developer_on)
                }
            }
            .padding(8.fdp),
    )
    if (developer) {
        GroupedCard {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onLog)
                    .heightIn(min = 44.fdp)
                    .padding(horizontal = 16.fdp),
            ) {
                Text(stringResource(R.string.log))
            }
        }
    }
}
