package com.udyne.browser.start

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.udyne.browser.R
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

class SectionToggle(val checked: Boolean, val onChange: (Boolean) -> Unit)

/** Frame 1:6595. Baris iCloud dan Shared with You sengaja tidak dibuat. */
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
            SheetHeader(onClose)
            Surface(shape = RoundedCornerShape(10.fdp), color = barColors.card) {
                Column {
                    SectionRow(
                        R.drawable.ic_star, R.string.favorites,
                        favorites.checked, favorites.onChange,
                    )
                    HorizontalDivider(Modifier.padding(start = 56.fdp), color = barColors.disabled)
                    SectionRow(
                        R.drawable.ic_shield, R.string.privacy_report,
                        privacy.checked, privacy.onChange,
                    )
                    UnavailableRows()
                }
            }
        }
    }
}

@Composable
private fun SheetHeader(onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.width(48.fdp))
        Text(
            text = stringResource(R.string.customize_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onClose, modifier = Modifier.size(48.fdp)) {
            Icon(painterResource(R.drawable.ic_close), stringResource(R.string.close))
        }
    }
}

@Composable
private fun UnavailableRows() {
    listOf(
        R.drawable.ic_clock to R.string.frequently_visited,
        R.drawable.ic_glasses to R.string.reading_list,
        R.drawable.ic_tabs to R.string.recently_closed,
    ).forEach { (icon, label) ->
        HorizontalDivider(Modifier.padding(start = 56.fdp), color = barColors.disabled)
        SectionRow(icon, label, checked = false, onChange = null)
    }
}
