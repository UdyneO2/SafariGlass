package com.udyne.browser.settings

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.ui.components.IosField
import com.udyne.browser.ui.theme.fdp

/** Kapsul pencarian yang menyaring judul pengaturan. */
@Composable
fun SettingsSearch(query: String, onQuery: (String) -> Unit) {
    Box(Modifier.padding(horizontal = 16.fdp, vertical = 6.fdp)) {
        IosField(query, onQuery, stringResource(R.string.search_settings))
    }
}

/** true bila [query] kosong atau cocok dengan salah satu [texts]. */
fun matches(query: String, vararg texts: String): Boolean =
    query.isBlank() || texts.any { it.contains(query.trim(), ignoreCase = true) }
