package com.udyne.browser.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

private val SwitchGreen = Color(0xFF34C759)

/** Tampilan saja; baris induk yang menangani ketukan dan aksesibilitas. */
@Composable
fun IosSwitch(checked: Boolean, enabled: Boolean = true) {
    val track by animateColorAsState(
        if (checked) SwitchGreen else barColors.disabled.copy(alpha = 0.2f),
        label = "track",
    )
    val offset by animateDpAsState(if (checked) 22.fdp else 2.fdp, label = "thumb")
    Box(
        Modifier
            .size(width = 51.fdp, height = 31.fdp)
            .alpha(if (enabled) 1f else 0.4f)
            .background(track, CircleShape),
    ) {
        Box(
            Modifier
                .offset(x = offset, y = 2.fdp)
                .size(27.fdp)
                .shadow(3.fdp, CircleShape)
                .background(Color.White, CircleShape),
        )
    }
}

/** Pilihan beberapa opsi dalam satu bilah, seperti UISegmentedControl. */
@Composable
fun SegmentedControl(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Surface(shape = RoundedCornerShape(9.fdp), color = barColors.disabled.copy(alpha = 0.16f)) {
        Row(Modifier.fillMaxWidth().padding(2.fdp)) {
            labels.forEachIndexed { index, label ->
                val active = index == selected
                Surface(
                    shape = RoundedCornerShape(7.fdp),
                    color = if (active) barColors.field else Color.Transparent,
                    shadowElevation = if (active) 2.fdp else 0.fdp,
                    modifier = Modifier
                        .weight(1f)
                        .selectable(active, role = Role.Tab) { onSelect(index) },
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.fdp, vertical = 6.fdp),
                    )
                }
            }
        }
    }
}

/** Kartu pengelompokan baris, seperti daftar "inset grouped" iOS. */
@Composable
fun GroupedCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.fdp),
        color = barColors.glass,
        border = BorderStroke(1.dp, barColors.glassBorder),
    ) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
}
