package com.udyne.browser.browser

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import com.udyne.browser.R
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

@Composable
fun AddressBar(
    state: BrowserState,
    editing: Boolean,
    draft: TextFieldValue,
    menu: MenuInfo,
    actions: BrowserActions,
    fieldModifier: Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 28.fdp, end = if (editing) 8.fdp else 28.fdp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.fdp),
            color = barColors.field,
            shadowElevation = 6.fdp,
            modifier = Modifier.weight(1f).then(fieldModifier).height(44.fdp),
        ) {
            if (editing) {
                AddressInput(draft, actions.draftChange, actions.submit)
            } else {
                AddressDisplay(state, menu, actions)
            }
        }
        if (editing) {
            TextButton(onClick = actions.cancel) { Text(stringResource(R.string.cancel)) }
        }
    }
}

@Composable
private fun AddressDisplay(state: BrowserState, menu: MenuInfo, actions: BrowserActions) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 8.fdp, end = 6.fdp),
    ) {
        PageMenu(menu, actions)
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).fillMaxHeight().clickable(onClick = actions.startEdit),
        ) {
            SiteLabel(state, MaterialTheme.typography.bodyLarge)
        }
        if (state.url.isEmpty()) Spacer(Modifier.size(32.fdp))
        else IconButton(
            onClick = actions.reload,
            modifier = Modifier.size(32.fdp),
        ) {
            Icon(
                painterResource(if (state.isLoading) R.drawable.ic_close else R.drawable.ic_reload),
                stringResource(if (state.isLoading) R.string.stop else R.string.reload),
                Modifier.size(18.fdp),
            )
        }
    }
}

/** Gembok hanya untuk HTTPS tanpa error. */
@Composable
fun SiteLabel(state: BrowserState, style: TextStyle) {
    if (state.isSecure) {
        Icon(
            painterResource(R.drawable.ic_lock),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            modifier = Modifier.padding(end = 4.fdp).size(12.fdp),
        )
    }
    Text(
        text = if (state.url.isEmpty()) {
            stringResource(R.string.address_hint)
        } else {
            AddressResolver.displayHost(state.url)
        },
        style = style,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
