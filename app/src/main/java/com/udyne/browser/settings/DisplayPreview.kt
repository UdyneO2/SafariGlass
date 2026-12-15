package com.udyne.browser.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.browser.icon
import com.udyne.browser.data.Appearance
import com.udyne.browser.data.BarPosition
import com.udyne.browser.start.HomeBackdrop
import com.udyne.browser.ui.components.SegmentedControl
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

/** Pratinjau kecil dengan dua mode: Beranda dan Jelajah. Hanya dipakai di tab Tampilan. */
@Composable
fun BrowserPreview(appearance: Appearance) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val shape = RoundedCornerShape(14.fdp)
    val labels = listOf(R.string.preview_home, R.string.preview_browse)
    Column(verticalArrangement = Arrangement.spacedBy(8.fdp)) {
        SegmentedControl(labels.map { stringResource(it) }, mode) { mode = it }
        Box(
            Modifier
                .fillMaxWidth()
                .height(190.fdp)
                .clip(shape)
                .border(1.fdp, barColors.glassBorder, shape),
        ) {
            if (mode == 0) HomePreview(appearance) else BrowsePreview(appearance)
        }
    }
}

private val Appearance.top get() = barPosition == BarPosition.TOP

@Composable
private fun HomePreview(appearance: Appearance) {
    HomeBackdrop(Modifier.fillMaxSize())
    Column(
        verticalArrangement = Arrangement.spacedBy(6.fdp),
        modifier = Modifier.fillMaxSize().padding(10.fdp),
    ) {
        if (appearance.top) AddressPill(Modifier.fillMaxWidth())
        Column(
            verticalArrangement = Arrangement.spacedBy(6.fdp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f),
        ) {
            repeat(2) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.fdp)) {
                    repeat(4) { Tile() }
                }
            }
            Box(Modifier.fillMaxWidth().height(22.fdp).background(barColors.glass, RoundedCornerShape(8.fdp)))
            Box(Modifier.size(width = 44.fdp, height = 14.fdp).background(barColors.pill, CircleShape))
        }
        if (appearance.barPosition == BarPosition.COMPACT) {
            MiniCompact()
        } else {
            if (!appearance.top) AddressPill(Modifier.fillMaxWidth())
            MiniToolbar(appearance)
        }
    }
}

@Composable
private fun BrowsePreview(appearance: Appearance) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.fdp),
            modifier = Modifier.padding(12.fdp),
        ) {
            repeat(5) { i ->
                Box(Modifier.fillMaxWidth(if (i % 2 == 0) 0.9f else 0.6f).height(8.fdp).background(barColors.glass, CircleShape))
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(6.fdp),
            modifier = Modifier.align(Alignment.BottomCenter).padding(10.fdp),
        ) {
            AddressPill(Modifier.align(Alignment.CenterHorizontally).width(130.fdp), "🔒 domain.com")
        }
    }
}

@Composable
private fun AddressPill(modifier: Modifier, text: String = "🔒 domain.com") {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.height(22.fdp).background(barColors.glass, CircleShape)
            .border(1.fdp, barColors.glassBorder, CircleShape),
    ) { Text(text, style = MaterialTheme.typography.labelSmall) }
}

@Composable
private fun MiniToolbar(appearance: Appearance) {
    val height = if (appearance.barPosition == BarPosition.COMPACT) 22.fdp else 28.fdp
    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(height).background(barColors.glass, CircleShape),
    ) {
        appearance.toolbar.forEach {
            Icon(painterResource(it.icon), null, Modifier.size(13.fdp), tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun Tile() {
    val shape = RoundedCornerShape(7.fdp)
    Box(Modifier.size(26.fdp).background(barColors.glass, shape).border(1.fdp, barColors.glassBorder, shape))
}

/** Aa, pill, muat ulang: dua tombol bulat mengapit pill alamat. */
@Composable
private fun MiniCompact() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.fdp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(Modifier.size(24.fdp).background(barColors.glass, CircleShape).border(1.fdp, barColors.glassBorder, CircleShape))
        AddressPill(Modifier.weight(1f))
        Box(Modifier.size(24.fdp).background(barColors.glass, CircleShape).border(1.fdp, barColors.glassBorder, CircleShape))
    }
}
