package com.udyne.browser.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp

/** Rekaman konten di belakang kaca beserta posisinya di layar. */
class Backdrop(val layer: GraphicsLayer) {
    var origin by mutableStateOf(Offset.Zero)
}

val LocalBackdrop = compositionLocalOf<Backdrop?> { null }

@Composable
fun rememberBackdrop(): Backdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { Backdrop(layer) }
}

fun Modifier.backdropSource(backdrop: Backdrop): Modifier = this
    .onGloballyPositioned { backdrop.origin = it.positionInRoot() }
    .drawWithContent {
        backdrop.layer.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.layer)
    }

/**
 * Bahan "liquid glass": konten di belakang diburamkan, warnanya diperkuat,
 * dan (Android 13+) dibiaskan di tepi. Tanpa [LocalBackdrop] (di atas halaman web) atau
 * di bawah Android 12, permukaan hanya berwarna buram.
 * Panggil setelah clip agar mengikuti bentuk permukaan.
 */
@Composable
fun Modifier.liquidGlass(tint: Color): Modifier {
    val backdrop = LocalBackdrop.current
    if (backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return drawWithCache { onDrawBehind { drawRect(tint.copy(alpha = 0.92f)) } }
    }
    val glass = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    return onGloballyPositioned { position = it.positionInRoot() }.drawWithCache {
        glass.renderEffect = glassEffect(size, 14.dp.toPx(), 18.dp.toPx()).asComposeRenderEffect()
        onDrawBehind {
            val shift = backdrop.origin - position
            glass.record { translate(shift.x, shift.y) { drawLayer(backdrop.layer) } }
            drawLayer(glass)
            drawRect(tint)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun glassEffect(size: Size, blur: Float, band: Float): RenderEffect {
    val soft = RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP)
    val vivid = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(1.8f) })
    val base = RenderEffect.createColorFilterEffect(vivid, soft)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return base
    return RenderEffect.createChainEffect(lensEffect(size, band), base)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun lensEffect(size: Size, band: Float): RenderEffect {
    val shader = RuntimeShader(LENS)
    shader.setFloatUniform("size", size.width, size.height)
    shader.setFloatUniform("band", band)
    return RenderEffect.createRuntimeShaderEffect(shader, "content")
}

/** Pembiasan pada tepi kapsul: piksel diambil lebih ke dalam, makin kuat ke arah tepi. */
private const val LENS = """
uniform shader content;
uniform float2 size;
uniform float band;

half4 main(float2 p) {
    float radius = min(size.x, size.y) * 0.5;
    float2 c = p - size * 0.5;
    float2 q = abs(c) - (size * 0.5 - radius);
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
    float t = clamp(1.0 + d / band, 0.0, 1.0);
    float2 normal = max(q, 0.0);
    if (length(normal) < 0.001) {
        normal = q.x > q.y ? float2(1.0, 0.0) : float2(0.0, 1.0);
    }
    float2 offset = normalize(normal) * sign(c) * t * t * band;
    return content.eval(p - offset);
}
"""
