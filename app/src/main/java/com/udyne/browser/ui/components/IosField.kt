package com.udyne.browser.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

/** Kolom teks polos dengan isian abu, pengganti OutlinedTextField Material. */
@Composable
fun IosField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = if (isError) colors.error else colors.onSurface,
        ),
        cursorBrush = SolidColor(colors.primary),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { input ->
            Surface(
                shape = RoundedCornerShape(10.fdp),
                color = barColors.disabled.copy(alpha = 0.14f),
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier.heightIn(min = 38.fdp).padding(horizontal = 10.fdp),
                ) {
                    if (value.isEmpty()) {
                        Text(placeholder, color = colors.onSurfaceVariant, maxLines = 1)
                    }
                    input()
                }
            }
        },
    )
}
