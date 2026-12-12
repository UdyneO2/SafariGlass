package com.udyne.browser.browser

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

@Composable
fun FloatingPill(state: BrowserState, onExpand: () -> Unit, modifier: Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 8.fdp),
    ) {
        Surface(
            onClick = onExpand,
            shape = CircleShape,
            color = barColors.field.copy(alpha = 0.96f),
            border = BorderStroke(1.fdp / 2, barColors.separator),
            shadowElevation = 8.fdp,
            modifier = modifier.widthIn(min = 140.fdp, max = 280.fdp),
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.heightIn(min = 36.fdp).padding(horizontal = 16.fdp),
            ) {
                SiteLabel(state, MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
