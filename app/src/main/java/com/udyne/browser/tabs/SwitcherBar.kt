package com.udyne.browser.tabs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import com.udyne.browser.ui.components.DialogButton
import com.udyne.browser.ui.components.IosDialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

@Composable
fun SwitcherBar(
    privateMode: Boolean,
    normalCount: Int,
    onMode: (Boolean) -> Unit,
    actions: SwitcherActions,
) {
    var confirmClose by rememberSaveable { mutableStateOf(false) }
    if (confirmClose) {
        IosDialog(
            title = stringResource(R.string.close_all_title),
            cancel = DialogButton(stringResource(R.string.cancel)) { confirmClose = false },
            confirm = DialogButton(stringResource(R.string.close_all), destructive = true) {
                confirmClose = false
                actions.closeAll(privateMode)
            },
            onDismiss = { confirmClose = false },
        ) {
            Text(
                stringResource(R.string.close_all_note),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
    }
    Surface(color = barColors.bar) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 8.fdp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.fdp)) {
                Segment(stringResource(R.string.private_tabs), privateMode) { onMode(true) }
                Segment(stringResource(R.string.tab_count, normalCount), !privateMode) {
                    onMode(false)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.fdp),
            ) {
                IconButton(onClick = { actions.add(privateMode) }) {
                    Icon(
                        painterResource(R.drawable.ic_plus),
                        stringResource(R.string.new_tab),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                TextButton(onClick = { confirmClose = true }) {
                    Text(
                        stringResource(R.string.close_all),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                TextButton(onClick = { actions.done(privateMode) }) {
                    Text(stringResource(R.string.done))
                }
            }
        }
    }
}

@Composable
private fun Segment(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.fdp),
        color = if (selected) barColors.field else Color.Transparent,
        shadowElevation = if (selected) 6.fdp else 0.fdp,
        modifier = Modifier.width(132.fdp).height(44.fdp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}
