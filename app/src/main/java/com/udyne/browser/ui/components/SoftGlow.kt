package com.udyne.browser.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Cahaya: posisi (pecahan lebar dan tinggi), jari-jari (pecahan sisi terpanjang), warna. */
private data class Glow(val x: Float, val y: Float, val radius: Float, val color: Color)

private val GLOWS = listOf(
    Glow(0f, 0.08f, 0.55f, Color(0xFF3D8BFF)),
    Glow(1f, 0.42f, 0.50f, Color(0xFF8B6CFF)),
    Glow(0.15f, 1f, 0.55f, Color(0xFF2EC4B6)),
)

/** Gradasi warna lembut di latar. Panggil setelah background. */
@Composable
fun Modifier.softGlow(): Modifier {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val alpha = if (dark) 0.14f else 0.16f
    return drawWithCache {
        val longest = maxOf(size.width, size.height)
        val brushes = GLOWS.map {
            Brush.radialGradient(
                colors = listOf(it.color.copy(alpha = alpha), it.color.copy(alpha = 0f)),
                center = Offset(size.width * it.x, size.height * it.y),
                radius = (longest * it.radius).coerceAtLeast(1f),
            )
        }
        onDrawBehind { brushes.forEach { drawRect(it) } }
    }
}
