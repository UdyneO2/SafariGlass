package com.udyne.browser.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.udyne.browser.R
import com.udyne.browser.ui.theme.fdp

/** Baris judul yang bisa diketuk untuk melipat atau membuka isinya. */
@Composable
fun CollapsibleSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    icon: Int? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column {
        SectionHeader(title, expanded, onToggle, icon)
        AnimatedVisibility(expanded) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.fdp),
                modifier = Modifier.padding(top = 8.fdp),
                content = content,
            )
        }
    }
}

@Composable
fun SectionHeader(title: String, expanded: Boolean, onToggle: () -> Unit, icon: Int? = null) {
    val turn by animateFloatAsState(if (expanded) 90f else 0f, label = "chevron")
    val state = stringResource(if (expanded) R.string.expanded else R.string.collapsed)
    GroupedCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics { stateDescription = state }
                .heightIn(min = 44.fdp)
                .padding(horizontal = 16.fdp),
        ) {
            if (icon != null) {
                Icon(
                    painterResource(icon), null, Modifier.padding(end = 10.fdp).size(18.fdp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Icon(
                painterResource(R.drawable.ic_forward), null,
                Modifier.size(16.fdp).rotate(turn),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
