package com.udyne.browser.ui.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.udyne.browser.ui.theme.fdp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val PRESSED_GROWTH = 0.15f

class BottomTabItem(val icon: Int, val label: Int)

/** Posisi indikator (dalam satuan tab) dan seberapa kuat ia sedang ditekan. */
private class TabMotion(initial: Float) {
    val position = Animatable(initial)
    val press = Animatable(0f)

    suspend fun glideTo(target: Float) {
        position.animateTo(target, spring(dampingRatio = 0.75f, stiffness = 380f))
    }

    suspend fun follow(target: Float) = position.snapTo(target)

    suspend fun setPressed(pressed: Boolean) {
        press.animateTo(if (pressed) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 500f))
    }
}

/** Kapsul tab melayang. [backdrop] harus merekam konten di belakangnya, bukan bilah ini. */
@Composable
fun LiquidBottomTabs(
    items: List<BottomTabItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    backdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val motion = remember { TabMotion(selected.toFloat()) }
    val select by rememberUpdatedState(onSelect)
    val labels = rememberLayerBackdrop()
    LaunchedEffect(selected) { motion.glideTo(selected.toFloat()) }
    BoxWithConstraints(
        modifier
            .height(64.fdp)
            .glassContainer(backdrop)
            .padding(4.fdp)
            .tabGestures(items.size, motion, scope) { select(it) },
    ) {
        val width = maxWidth / items.size
        Row(Modifier.fillMaxSize().layerBackdrop(labels)) {
            items.forEachIndexed { index, item ->
                TabCell(item, index == selected, Modifier.weight(1f)) { select(index) }
            }
        }
        val widthPx = with(LocalDensity.current) { width.toPx() }
        Box(
            Modifier
                .offset { IntOffset((motion.position.value * widthPx).roundToInt(), 0) }
                .width(width)
                .fillMaxHeight()
                .glassIndicator(rememberCombinedBackdrop(backdrop, labels), motion),
        )
    }
}

@Composable
private fun Modifier.glassContainer(backdrop: Backdrop): Modifier {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val base = if (dark) Color(0xFF121212) else Color(0xFFFAFAFA)
    // Tanpa blur (di bawah Android 12) permukaan harus pekat agar terbaca.
    val tint = base.copy(alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.3f else 0.95f)
    return drawBackdrop(
        backdrop = backdrop,
        shape = { CircleShape },
        effects = {
            vibrancy()
            blur(4.dp.toPx())
            lens(16.dp.toPx(), 24.dp.toPx())
        },
        onDrawSurface = { drawRect(tint) },
    )
}

/** Indikator bening; saat ditekan membesar dan pembiasan serta dispersi tepinya menguat. */
@Composable
private fun Modifier.glassIndicator(backdrop: Backdrop, motion: TabMotion): Modifier {
    val accent = MaterialTheme.colorScheme.primary
    return drawBackdrop(
        backdrop = backdrop,
        shape = { CircleShape },
        effects = {
            val press = motion.press.value
            lens(
                (8f + 6f * press).dp.toPx(),
                (10f + 14f * press).dp.toPx(),
                chromaticAberration = press > 0.01f,
            )
        },
        layerBlock = {
            val scale = 1f + PRESSED_GROWTH * motion.press.value
            scaleX = scale
            scaleY = scale
        },
        onDrawSurface = { drawRect(accent.copy(alpha = 0.12f * (1f - motion.press.value * 0.7f))) },
    )
}

@Composable
private fun TabCell(item: BottomTabItem, active: Boolean, modifier: Modifier, onTap: () -> Unit) {
    val color = if (active) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurface
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.fdp, Alignment.CenterVertically),
        modifier = modifier.fillMaxHeight().semantics(mergeDescendants = true) {
            role = Role.Tab
            selected = active
            onClick {
                onTap()
                true
            }
        },
    ) {
        Icon(painterResource(item.icon), null, Modifier.size(22.fdp), tint = color)
        Text(stringResource(item.label), style = MaterialTheme.typography.labelSmall, color = color)
    }
}

/** Ketuk atau geser; indikator mengikuti jari lalu menempel ke tab terdekat. */
private fun Modifier.tabGestures(
    count: Int,
    motion: TabMotion,
    scope: CoroutineScope,
    onSelect: (Int) -> Unit,
): Modifier = pointerInput(count) {
    val width = size.width.toFloat() / count
    val indexAt = { x: Float -> (x / width).toInt().coerceIn(0, count - 1) }
    awaitEachGesture {
        val down = awaitFirstDown()
        var x = down.position.x
        var dragging = false
        scope.launch { motion.setPressed(true) }
        scope.launch { motion.glideTo(indexAt(x).toFloat()) }
        val completed = horizontalDrag(down.id) { change ->
            x = change.position.x
            dragging = dragging || abs(x - down.position.x) > viewConfiguration.touchSlop
            if (dragging) {
                change.consume()
                scope.launch { motion.follow((x / width - 0.5f).coerceIn(0f, count - 1f)) }
            }
        }
        scope.launch { motion.setPressed(false) }
        if (completed) {
            val target = indexAt(x)
            scope.launch { motion.glideTo(target.toFloat()) }
            onSelect(target)
        }
    }
}
