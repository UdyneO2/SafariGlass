package com.udyne.browser.settings

import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.data.AppearanceStore
import com.udyne.browser.data.Language
import com.udyne.browser.data.Orientation
import com.udyne.browser.data.ThemeMode
import com.udyne.browser.ui.components.SegmentedControl
import com.udyne.browser.ui.theme.fdp

@Composable
fun DisplayTab() {
    val context = LocalContext.current
    val store = AppearanceStore.of(context)
    val appearance by store.value.collectAsStateWithLifecycle()
    Column(
        verticalArrangement = Arrangement.spacedBy(8.fdp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.fdp, end = 16.fdp, bottom = tabBarSpace()),
    ) {
        val themes = listOf(R.string.theme_system, R.string.theme_light, R.string.theme_dark)
        Label(R.string.theme)
        SegmentedControl(themes.map { stringResource(it) }, appearance.theme.ordinal) { index ->
            store.update { it.copy(theme = ThemeMode.entries[index]) }
        }
        Label(R.string.language)
        // Nama bahasa sengaja tidak diterjemahkan.
        val languages = listOf(stringResource(R.string.theme_system), "Indonesia", "English")
        SegmentedControl(languages, appearance.language.ordinal) { index ->
            if (index != appearance.language.ordinal) {
                store.update { it.copy(language = Language.entries[index]) }
                (context as? Activity)?.recreate()
            }
        }
        val rotations = listOf(R.string.rotate_auto, R.string.portrait, R.string.landscape)
        Label(R.string.orientation)
        SegmentedControl(rotations.map { stringResource(it) }, appearance.orientation.ordinal) { index ->
            store.update { it.copy(orientation = Orientation.entries[index]) }
        }
    }
}

@Composable
private fun Label(text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(start = 4.fdp, top = 12.fdp),
    )
}
