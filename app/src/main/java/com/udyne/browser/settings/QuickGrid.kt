package com.udyne.browser.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.udyne.browser.R
import com.udyne.browser.data.AppearanceStore
import com.udyne.browser.data.BrowsingPrefs
import com.udyne.browser.ui.components.rememberAppearance
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

private class Quick(val icon: Int, val label: Int, val on: Boolean, val toggle: () -> Unit)

/** Empat pintasan 2×2 untuk setelan yang paling sering diubah. */
@Composable
fun QuickGrid(blocking: Boolean, prefs: BrowsingPrefs, actions: GeneralActions) {
    val store = AppearanceStore.of(LocalContext.current)
    val appearance = rememberAppearance()
    val items = listOf(
        Quick(R.drawable.ic_shield, R.string.tracker_blocker, blocking, actions.toggleBlocking),
        Quick(R.drawable.ic_lock, R.string.do_not_track, prefs.doNotTrack) {
            actions.browsing(prefs.copy(doNotTrack = !prefs.doNotTrack))
        },
        Quick(R.drawable.ic_globe, R.string.block_webrtc, prefs.blockWebRtc) {
            actions.browsing(prefs.copy(blockWebRtc = !prefs.blockWebRtc))
        },
        Quick(R.drawable.ic_hide_bar, R.string.auto_pill, appearance.autoPill) {
            store.update { it.copy(autoPill = !it.autoPill) }
        },
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.fdp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.fdp)) {
                row.forEach { QuickTile(it, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun QuickTile(item: Quick, modifier: Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(14.fdp),
        color = if (item.on) accent.copy(alpha = 0.14f) else barColors.glass,
        modifier = modifier.toggleable(item.on, role = Role.Switch) { item.toggle() },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.fdp),
            modifier = Modifier.heightIn(min = 48.fdp).padding(horizontal = 12.fdp, vertical = 8.fdp),
        ) {
            Icon(
                painterResource(item.icon), null, Modifier.size(18.fdp),
                tint = if (item.on) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(item.label), Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Box(
                Modifier
                    .size(8.fdp)
                    .background(if (item.on) accent else barColors.disabled, CircleShape),
            )
        }
    }
}
