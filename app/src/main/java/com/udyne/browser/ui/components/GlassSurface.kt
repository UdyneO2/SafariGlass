package com.udyne.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.udyne.browser.data.BarStyle
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

/** Kapsul kaca dengan kilau di tepi atas dan bawah. */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val tint = if (dark) Color(0x801C1C1E) else Color(0x8CFFFFFF)
    val shine = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (dark) 0.35f else 0.9f),
            Color.White.copy(alpha = 0.08f),
            Color.White.copy(alpha = if (dark) 0.18f else 0.5f),
        ),
    )
    val solid = rememberAppearance().barStyle == BarStyle.SOLID
    val fill = if (solid) Modifier.background(barColors.card) else Modifier.liquidGlass(tint)
    val tap = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Box(
        propagateMinConstraints = true,
        modifier = modifier
            .shadow(10.fdp, CircleShape, clip = false)
            .clip(CircleShape)
            .then(fill)
            .border(1.dp, shine, CircleShape)
            .then(tap),
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
            content = content,
        )
    }
}
