package com.udyne.browser.start

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

/** Frame 1:6484. Angka adalah jumlah permintaan yang benar-benar diblokir. */
@Composable
fun PrivacyReport(blocked: Int) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.fdp)) {
        Text(stringResource(R.string.privacy_report), style = MaterialTheme.typography.titleLarge)
        Surface(
            shape = RoundedCornerShape(10.fdp),
            color = barColors.card,
            shadowElevation = 4.fdp,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.fdp),
                modifier = Modifier.fillMaxWidth().padding(16.fdp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_shield), null, Modifier.size(20.fdp))
                    Text("$blocked", style = MaterialTheme.typography.headlineMedium)
                }
                Text(
                    text = stringResource(R.string.privacy_summary, blocked),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
