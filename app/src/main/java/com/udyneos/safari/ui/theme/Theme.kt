package com.udyneos.safari.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udyneos.safari.R

// Inter FontFamily (res/font/inter_*.ttf)
val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

val SafariTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 41.sp,
        letterSpacing = (-0.5).sp,
        color = Color.White
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
        color = Color.White
    ),
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.25).sp,
        color = Color.White
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.2).sp,
        color = Color.White
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = (-0.1).sp,
        color = Color.White
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = Color.White
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = Color.White.copy(alpha = 0.7f)
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = Color.White.copy(alpha = 0.7f)
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        color = Color.White
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = Color.White.copy(alpha = 0.7f)
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        color = Color.White.copy(alpha = 0.65f)
    )
)

// Liquid Glass Adaptive Color Schemes tuned for Deep Purple -> Magenta -> Cyan/Blue canvas
private val LiquidLightColors = lightColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF001E30),
    primaryContainer = Color(0xFF1B5375),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFE879F9),
    onSecondary = Color(0xFF2E0238),
    background = Color(0xFF1A0B2E),
    surface = Color(0xFF281242),
    surfaceVariant = Color(0xFF3A1A5E),
    surfaceContainerHigh = Color(0xFF2E144B),
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color.White.copy(alpha = 0.7f),
    outline = Color.White.copy(alpha = 0.25f),
    outlineVariant = Color.White.copy(alpha = 0.12f)
)

private val LiquidDarkColors = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF001E30),
    primaryContainer = Color(0xFF1B5375),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFD946EF),
    onSecondary = Color.White,
    background = Color(0xFF1A0B2E),
    surface = Color(0xFF221038),
    surfaceVariant = Color(0xFF321750),
    surfaceContainerHigh = Color(0xFF26123E),
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color.White.copy(alpha = 0.7f),
    outline = Color.White.copy(alpha = 0.25f),
    outlineVariant = Color.White.copy(alpha = 0.12f)
)

@Composable
fun SafariGlassTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) LiquidDarkColors else LiquidLightColors,
        typography = SafariTypography,
        content = content
    )
}

/**
 * Vivid Liquid Gradient Backdrop:
 * Deep Purple (#1A0B2E) -> Magenta (#631B75) -> Cyan/Blue (#1B5375)
 * with a soft blurred radial ambient orb in the center.
 */
@Composable
fun LiquidFluidBackground(modifier: Modifier = Modifier) {
    val verticalLiquidGradient = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1A0B2E), // Deep Purple
                Color(0xFF631B75), // Magenta
                Color(0xFF1B5375)  // Cyan / Blue
            )
        )
    }
    val centerAmbientGlow = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFFA855F7).copy(alpha = 0.45f),
                Color(0xFF06B6D4).copy(alpha = 0.24f),
                Color.Transparent
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(verticalLiquidGradient)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-28).dp)
                .size(360.dp)
                .blur(64.dp)
                .background(brush = centerAmbientGlow, shape = CircleShape)
        )
    }
}

/**
 * Reusable Liquid GlassCard component:
 * - Modifier.blur(16.dp) isolated on the backdrop layer so foreground text stays sharp
 * - Translucent white filling: Color.White.copy(alpha = 0.12f)
 * - Subtle 1.dp specular linear gradient border: White(0.25f) -> White(0.05f)
 * - Clean 24.dp rounded corners
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    blurRadius: Dp = 16.dp,
    fillAlpha: Float = 0.12f,
    content: @Composable BoxScope.() -> Unit
) {
    val glassBorderBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.25f),
                Color.White.copy(alpha = 0.05f)
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .border(width = 1.dp, brush = glassBorderBrush, shape = shape)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .blur(radius = blurRadius)
                .background(Color.White.copy(alpha = fillAlpha))
        )
        content()
    }
}

/**
 * Unified GlassSurface wrapper backed by GlassCard specs across the app.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tonalElevation: Dp = 6.dp,
    blurRadius: Float = 16f,
    glassAlpha: Float = 0.12f,
    content: @Composable BoxScope.() -> Unit
) {
    val glassBorderBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.25f),
                Color.White.copy(alpha = 0.05f)
            )
        )
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        tonalElevation = tonalElevation,
        border = BorderStroke(1.dp, glassBorderBrush)
    ) {
        Box(modifier = Modifier.clip(shape)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .blur(blurRadius.dp)
                    .background(Color.White.copy(alpha = glassAlpha.coerceIn(0.10f, 0.22f)))
            )
            content()
        }
    }
}
