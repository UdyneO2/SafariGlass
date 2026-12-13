package com.udyne.browser.start

import androidx.compose.foundation.layout.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.udyne.browser.R
import com.udyne.browser.ui.components.GroupedCard
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

class SectionToggle(val checked: Boolean, val onChange: (Boolean) -> Unit)

/** Frame 1:6595, hanya berisi bagian yang benar-benar ada di aplikasi. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeSheet(favorites: SectionToggle, privacy: SectionToggle, onClose: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = barColors.grouped,
        dragHandle = null,
    ) {
        Column(Modifier.padding(16.fdp), verticalArrangement = Arrangement.spacedBy(16.fdp)) {
            SheetHeader(stringResource(R.string.customize_title), onClose)
            GroupedCard {
                SectionRow(
                    R.drawable.ic_star, R.string.favorites,
                    favorites.checked, favorites.onChange,
                )
                HorizontalDivider(Modifier.padding(start = 54.fdp), color = barColors.separator)
                SectionRow(
                    R.drawable.ic_shield, R.string.privacy_report,
                    privacy.checked, privacy.onChange,
                )
            }
        }
    }
}

@Composable
fun SheetHeader(title: String, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.width(48.fdp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onClose, modifier = Modifier.size(48.fdp)) {
            Icon(painterResource(R.drawable.ic_close), stringResource(R.string.close))
        }
    }
}
