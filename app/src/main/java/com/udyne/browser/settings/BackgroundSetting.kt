package com.udyne.browser.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.browser.toast
import com.udyne.browser.data.Appearance
import com.udyne.browser.data.HomeBackground
import com.udyne.browser.start.saveHomePhoto
import com.udyne.browser.ui.components.SegmentedControl
import kotlinx.coroutines.launch

@Composable
fun BackgroundSetting(appearance: Appearance, update: UpdateAppearance) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Pilihan Foto baru disimpan setelah fotonya berhasil disalin.
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            if (context.saveHomePhoto(uri)) {
                update {
                    it.copy(
                        background = HomeBackground.PHOTO,
                        photoVersion = System.currentTimeMillis(),
                    )
                }
            } else {
                context.toast(R.string.photo_failed)
            }
        }
    }
    val choose = { pick.launch(arrayOf("image/*")) }
    val labels = listOf(R.string.background_gradient, R.string.background_plain, R.string.background_photo)
    SegmentedControl(labels.map { stringResource(it) }, appearance.background.ordinal) { index ->
        val choice = HomeBackground.entries[index]
        if (choice == HomeBackground.PHOTO && appearance.photoVersion == 0L) choose()
        else update { it.copy(background = choice) }
    }
    if (appearance.background == HomeBackground.PHOTO) {
        TextButton(onClick = choose) { Text(stringResource(R.string.choose_picture)) }
    }
}
