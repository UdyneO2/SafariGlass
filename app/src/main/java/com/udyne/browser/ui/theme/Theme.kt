package com.udyne.browser.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udyne.browser.R

private const val BASE_WIDTH = 393f

/** Token URL bar dari frame Figma 1:7903 (light) dan 1:7908 (dark). */
@Immutable
data class BarColors(
    val bar: Color,
    val field: Color,
    val separator: Color,
    val disabled: Color,
    val card: Color,
    val grouped: Color,
    val pill: Color,
)

private val LightBar = BarColors(
    bar = Color(0xFFEDEDF0),
    field = Color(0xFFFFFFFF),
    separator = Color(0x40111111),
    disabled = Color(0x4D3C3C43),
    card = Color(0xFFFFFFFF),
    grouped = Color(0xFFE8E8E8),
    pill = Color(0xFF343436),
)

private val DarkBar = BarColors(
    bar = Color(0xFF252525),
    field = Color(0xFF404040),
    separator = Color(0x4DFFFFFF),
    disabled = Color(0x4DEBEBF5),
    card = Color(0xFF2C2C2E),
    grouped = Color(0xFF1C1C1E),
    pill = Color(0xFF3A3A3C),
)

private val LocalBarColors = staticCompositionLocalOf { LightBar }
private val LocalScale = staticCompositionLocalOf { 1f }

val barColors: BarColors
    @Composable @ReadOnlyComposable get() = LocalBarColors.current

/** px Figma (frame 393) ke dp. */
val Int.fdp: Dp
    @Composable @ReadOnlyComposable get() = (this * LocalScale.current).dp

private val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private fun typography(scale: Float): Typography {
    fun style(size: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
        fontFamily = Inter,
        fontWeight = weight,
        fontSize = (size * scale).sp,
        lineHeight = (size * scale * 1.3f).sp,
    )
    return Typography(
        headlineMedium = style(28, FontWeight.SemiBold),
        titleLarge = style(22, FontWeight.Bold),
        titleMedium = style(18, FontWeight.SemiBold),
        labelSmall = style(12, FontWeight.SemiBold),
        bodyLarge = style(16),
        bodyMedium = style(14),
        labelLarge = style(16, FontWeight.Medium),
    )
}

@Composable
fun PerambanTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val width = LocalConfiguration.current.smallestScreenWidthDp
    val scale = (width / BASE_WIDTH).coerceIn(0.85f, 1.15f)
    val scheme = if (dark) {
        darkColorScheme(
            primary = Color(0xFF0A84FF),
            background = Color(0xFF1C1C1E),
            surface = Color(0xFF1C1C1E),
        )
    } else {
        lightColorScheme(primary = Color(0xFF007AFF), background = Color.White, surface = Color.White)
    }
    CompositionLocalProvider(
        LocalScale provides scale,
        LocalBarColors provides if (dark) DarkBar else LightBar,
    ) {
        MaterialTheme(colorScheme = scheme, typography = typography(scale), content = content)
    }
}
