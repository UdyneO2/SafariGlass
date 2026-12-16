package com.udyne.browser.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

class DialogButton(
    val label: String,
    val enabled: Boolean = true,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

/** Dialog gaya iOS: judul di tengah, dua tombol sejajar dipisah garis tipis. */
@Composable
fun IosDialog(
    title: String,
    cancel: DialogButton,
    confirm: DialogButton,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(14.fdp), color = barColors.card) {
            Column(Modifier.widthIn(max = 300.fdp).fillMaxWidth()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.fdp),
                    modifier = Modifier.fillMaxWidth().padding(16.fdp),
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                    )
                    content()
                }
                HorizontalDivider(thickness = 1.fdp / 2, color = barColors.separator)
                Row(Modifier.height(IntrinsicSize.Min)) {
                    ButtonCell(cancel, FontWeight.Normal, Modifier.weight(1f))
                    VerticalDivider(thickness = 1.fdp / 2, color = barColors.separator)
                    ButtonCell(confirm, FontWeight.SemiBold, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ButtonCell(button: DialogButton, weight: FontWeight, modifier: Modifier) {
    val color = when {
        !button.enabled -> barColors.disabled
        button.destructive -> Color(0xFFFF3B30)
        else -> MaterialTheme.colorScheme.primary
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clickable(button.enabled, role = Role.Button, onClick = button.onClick)
            .heightIn(min = 44.fdp),
    ) {
        Text(button.label, color = color, fontWeight = weight)
    }
}
