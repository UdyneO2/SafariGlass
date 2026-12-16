package com.udyne.browser.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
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
    val glass: Color,
    val glassBorder: Color,
)

private val LightBar = BarColors(
    bar = Color(0xFFEDEDF0),
    field = Color(0xFFFFFFFF),
    separator = Color(0x40111111),
    disabled = Color(0x4D3C3C43),
    card = Color(0xFFFFFFFF),
    grouped = Color(0xFFF4F5F7),
    pill = Color(0xFF343436),
    glass = Color(0xCCFFFFFF),
    glassBorder = Color(0x14000000),
)

private val DarkBar = BarColors(
    bar = Color(0xFF1A1A1A),
    field = Color(0xFF2C2C2C),
    separator = Color(0x4DFFFFFF),
    disabled = Color(0x4DEBEBF5),
    card = Color(0xFF1E1E1E),
    grouped = Color(0xFF0D0F12),
    pill = Color(0xFF3A3A3C),
    glass = Color(0x0AFFFFFF),
    glassBorder = Color(0x14FFFFFF),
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
        displayLarge = style(34, FontWeight.Bold),
        displayMedium = style(34, FontWeight.Bold),
        displaySmall = style(28, FontWeight.Bold),
        headlineLarge = style(28, FontWeight.Bold),
        headlineMedium = style(24, FontWeight.SemiBold),
        headlineSmall = style(22, FontWeight.SemiBold),
        titleLarge = style(22, FontWeight.Bold),
        titleMedium = style(17, FontWeight.SemiBold),
        titleSmall = style(15, FontWeight.SemiBold),
        bodyLarge = style(16),
        bodyMedium = style(14),
        bodySmall = style(13),
        labelLarge = style(16, FontWeight.Medium),
        labelMedium = style(13, FontWeight.Medium),
        labelSmall = style(12, FontWeight.SemiBold),
    )
}

/** Warna sistem iOS. Semua wadah diisi agar tidak ada sisa warna bawaan Material. */
private fun scheme(dark: Boolean): ColorScheme {
    val blue = Color(0xFF3B82F6)
    val page = Color(if (dark) 0xFF121212 else 0xFFFFFFFF)
    val card = Color(if (dark) 0xFF1E1E1E else 0xFFFFFFFF)
    val fill = Color(if (dark) 0xFF2C2C2C else 0xFFE9E9EB)
    val label = Color(if (dark) 0xFFFFFFFF else 0xFF000000)
    val secondary = Color(if (dark) 0xFF98989F else 0xFF6C6C70)
    val red = Color(if (dark) 0xFFFF453A else 0xFFFF3B30)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = blue, onPrimary = Color.White,
        primaryContainer = fill, onPrimaryContainer = label,
        secondary = blue, secondaryContainer = fill, onSecondaryContainer = label,
        tertiary = blue,
        background = page, onBackground = label,
        surface = page, onSurface = label,
        surfaceVariant = fill, onSurfaceVariant = secondary,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = card, surfaceContainerLow = card, surfaceContainer = card,
        surfaceContainerHigh = card, surfaceContainerHighest = fill,
        outline = secondary, outlineVariant = fill,
        error = red,
    )
}

@Composable
fun PerambanTheme(
    dark: Boolean = isSystemInDarkTheme(),
    textScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val width = LocalConfiguration.current.smallestScreenWidthDp
    val scale = (width / BASE_WIDTH).coerceIn(0.85f, 1.15f)
    val colors = scheme(dark)
    CompositionLocalProvider(
        LocalContentColor provides colors.onBackground,
        LocalScale provides scale,
        LocalBarColors provides if (dark) DarkBar else LightBar,
    ) {
        MaterialTheme(colorScheme = colors, typography = typography(scale * textScale), content = content)
    }
}
