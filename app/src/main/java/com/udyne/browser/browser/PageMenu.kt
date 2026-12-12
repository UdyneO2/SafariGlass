package com.udyne.browser.browser

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.ui.theme.fdp

/** Menu "AA": ukuran teks dan pemblokir pelacak. */
@Composable
fun PageMenu(blocking: Boolean, onZoom: (Int) -> Unit, onToggleBlocking: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(32.fdp)) {
            Icon(
                painterResource(R.drawable.ic_text_size),
                stringResource(R.string.page_settings),
                Modifier.size(20.fdp),
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            MenuItem(R.string.text_larger) { onZoom(10) }
            MenuItem(R.string.text_smaller) { onZoom(-10) }
            MenuItem(if (blocking) R.string.blocking_off else R.string.blocking_on) {
                open = false
                onToggleBlocking()
            }
        }
    }
}

@Composable
private fun MenuItem(label: Int, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = onClick)
}
