package com.udyne.browser.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.data.Appearance
import com.udyne.browser.data.AppearanceStore

@Composable
fun rememberAppearance(): Appearance {
    val appearance by AppearanceStore.of(LocalContext.current).value.collectAsStateWithLifecycle()
    return appearance
}
