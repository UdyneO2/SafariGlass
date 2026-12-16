package com.udyne.browser.browser

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.udyne.browser.ui.components.GlassSurface
import com.udyne.browser.ui.theme.fdp

@Composable
fun FloatingPill(state: BrowserState, onExpand: () -> Unit, modifier: Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 8.fdp),
    ) {
        GlassSurface(modifier.widthIn(min = 140.fdp, max = 280.fdp), onClick = onExpand) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.heightIn(min = 40.fdp).padding(horizontal = 18.fdp),
            ) {
                SiteLabel(state, MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
