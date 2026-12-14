package com.udyne.browser.start

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.udyne.browser.R
import com.udyne.browser.ui.components.IosField
import com.udyne.browser.ui.components.SegmentedControl
import com.udyne.browser.ui.theme.fdp
import kotlinx.coroutines.launch

private const val AUTO = 0
private const val TEXT = 1
private const val PICTURE = 2

/** Memilih ikon bookmark; [preview] dipakai untuk menampilkan hasilnya. */
@Composable
fun IconPicker(preview: Favorite, onChange: (String) -> Unit) {
    var mode by rememberSaveable {
        mutableIntStateOf(
            when {
                preview.icon.startsWith("t:") -> TEXT
                preview.icon.startsWith("f:") -> PICTURE
                else -> AUTO
            },
        )
    }
    Box(Modifier.size(48.fdp).clip(RoundedCornerShape(8.fdp))) { SiteIcon(preview, false) }
    val modes = listOf(R.string.rotate_auto, R.string.icon_text, R.string.icon_picture)
    SegmentedControl(modes.map { stringResource(it) }, mode) {
        mode = it
        if (it == AUTO) onChange("")
    }
    if (mode == TEXT) {
        IosField(
            preview.icon.takeIf { it.startsWith("t:") }?.removePrefix("t:").orEmpty(),
            { typed -> onChange(iconText(typed).let { if (it.isEmpty()) "" else "t:$it" }) },
            stringResource(R.string.icon_text_hint),
        )
    }
    if (mode == PICTURE) PicturePicker(onChange)
}

@Composable
private fun PicturePicker(onChange: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { Icons.import(context, uri)?.let(onChange) }
    }
    TextButton(onClick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }) {
        Text(stringResource(R.string.choose_picture))
    }
}
