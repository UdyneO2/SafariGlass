package com.udyne.browser.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TabCard(
    tab: Tab,
    active: Boolean,
    group: String?,
    onSelect: () -> Unit,
    onLongPress: () -> Unit,
    onClose: () -> Unit,
) {
    val state by tab.state.collectAsStateWithLifecycle()
    val thumbnail by tab.thumbnail.collectAsStateWithLifecycle()
    val title = state.title.ifBlank { state.url.ifBlank { stringResource(R.string.new_tab) } }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.fdp),
    ) {
        Box {
            Surface(
                shape = RoundedCornerShape(16.fdp),
                color = barColors.card,
                shadowElevation = 8.fdp,
                border = if (active) {
                    BorderStroke(2.fdp, MaterialTheme.colorScheme.primary)
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth().height(225.fdp)
                    .combinedClickable(onClick = onSelect, onLongClick = onLongPress),
            ) {
                thumbnail?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                    )
                }
            }
            if (group != null) GroupBadge(group, Modifier.align(Alignment.TopStart))
            CloseButton(onClose, Modifier.align(Alignment.TopEnd))
        }
        TabTitle(tab, title)
    }
}

@Composable
private fun GroupBadge(name: String, modifier: Modifier) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = Color.White,
        modifier = modifier.padding(6.fdp),
    ) {
        Text(
            name,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 90.fdp).padding(horizontal = 8.fdp, vertical = 3.fdp),
        )
    }
}

@Composable
private fun CloseButton(onClose: () -> Unit, modifier: Modifier) {
    Surface(
        onClick = onClose,
        shape = CircleShape,
        color = barColors.grouped,
        modifier = modifier.padding(4.fdp).size(28.fdp),
    ) {
        Icon(
            painterResource(R.drawable.ic_close),
            stringResource(R.string.close_tab),
            Modifier.padding(6.fdp),
        )
    }
}

@Composable
private fun TabTitle(tab: Tab, title: String) {
    val icon by tab.icon.collectAsStateWithLifecycle()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.fdp),
    ) {
        icon?.let { Image(it.asImageBitmap(), null, Modifier.size(16.fdp)) }
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
