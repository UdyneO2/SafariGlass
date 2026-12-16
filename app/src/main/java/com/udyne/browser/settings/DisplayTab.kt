package com.udyne.browser.settings

import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.data.Appearance
import com.udyne.browser.data.AppearanceStore
import com.udyne.browser.data.BarPosition
import com.udyne.browser.data.BarStyle
import com.udyne.browser.data.Language
import com.udyne.browser.data.Orientation
import com.udyne.browser.data.ThemeMode
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.components.CollapsibleSection
import com.udyne.browser.ui.components.SegmentedControl
import com.udyne.browser.ui.components.rememberAppearance
import com.udyne.browser.ui.theme.fdp

typealias UpdateAppearance = ((Appearance) -> Appearance) -> Unit

@Composable
fun DisplayTab() {
    val store = AppearanceStore.of(LocalContext.current)
    val appearance = rememberAppearance()
    val update: UpdateAppearance = store::update
    Column(
        verticalArrangement = Arrangement.spacedBy(8.fdp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.fdp, end = 16.fdp, bottom = tabBarSpace()),
    ) {
        BrowserPreview(appearance)
        GroupedCard {
            Column(Modifier.padding(10.fdp), verticalArrangement = Arrangement.spacedBy(6.fdp)) {
                MainControls(appearance, update)
            }
        }
        MoreLayout(appearance, update)
        OtherSettings(appearance, update)
    }
}

@Composable
private fun MainControls(appearance: Appearance, update: UpdateAppearance) {
    Label(R.string.theme)
    val themes = listOf(R.string.theme_system, R.string.theme_light, R.string.theme_dark)
    SegmentedControl(themes.map { stringResource(it) }, appearance.theme.ordinal) { index ->
        update { it.copy(theme = ThemeMode.entries[index]) }
    }
    Label(R.string.bar_layout)
    val bars = listOf(R.string.position_bottom, R.string.position_compact, R.string.position_top)
    SegmentedControl(bars.map { stringResource(it) }, appearance.barPosition.ordinal) { index ->
        update { it.copy(barPosition = BarPosition.entries[index]) }
    }
    Label(R.string.text_scale)
    TextScale(appearance.textScale) { value -> update { it.copy(textScale = value) } }
}

/** Skala 85-130% dengan langkah 5. */
@Composable
private fun TextScale(value: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { onChange(value - 5) }, enabled = value > 85) { Text("−") }
        Text("$value%", Modifier.weight(1f), textAlign = TextAlign.Center)
        TextButton(onClick = { onChange(value + 5) }, enabled = value < 130) { Text("+") }
    }
}

@Composable
private fun MoreLayout(appearance: Appearance, update: UpdateAppearance) {
    var open by rememberSaveable { mutableStateOf(false) }
    CollapsibleSection(stringResource(R.string.layout_more), open, { open = !open }, R.drawable.ic_hide_bar) {
        Label(R.string.bar_style)
        val styles = listOf(R.string.style_glass, R.string.style_solid)
        SegmentedControl(styles.map { stringResource(it) }, appearance.barStyle.ordinal) { index ->
            update { it.copy(barStyle = BarStyle.entries[index]) }
        }
        Label(R.string.toolbar_buttons)
        ToolbarEditor(appearance.toolbar) { items -> update { it.copy(toolbar = items) } }
        Label(R.string.home_background)
        BackgroundSetting(appearance, update)
    }
}

@Composable
private fun OtherSettings(appearance: Appearance, update: UpdateAppearance) {
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf(false) }
    CollapsibleSection(stringResource(R.string.section_misc), open, { open = !open }, R.drawable.ic_settings) {
        Label(R.string.language)
        // Nama bahasa sengaja tidak diterjemahkan.
        val languages = listOf(stringResource(R.string.theme_system), "Indonesia", "English")
        SegmentedControl(languages, appearance.language.ordinal) { index ->
            if (index != appearance.language.ordinal) {
                update { it.copy(language = Language.entries[index]) }
                (context as? Activity)?.recreate()
            }
        }
        Label(R.string.orientation)
        val rotations = listOf(R.string.rotate_auto, R.string.portrait, R.string.landscape)
        SegmentedControl(rotations.map { stringResource(it) }, appearance.orientation.ordinal) { index ->
            update { it.copy(orientation = Orientation.entries[index]) }
        }
    }
}

@Composable
private fun Label(text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.fdp, top = 6.fdp),
    )
}
