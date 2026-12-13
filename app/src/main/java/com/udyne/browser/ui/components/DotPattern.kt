package com.udyne.browser.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

/** Corak titik halus di latar. Panggil setelah background. */
@Composable
fun Modifier.dotPattern(): Modifier {
    val color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.07f)
    return drawWithCache {
        val step = 16.dp.toPx()
        // Diambil di luar buildList: di dalamnya, size berarti jumlah isi list.
        val canvas = size
        val dots = buildList {
            var y = step / 2
            var row = 0
            while (y < canvas.height) {
                // Baris berselang digeser setengah langkah agar tidak terlihat seperti kisi.
                var x = if (row % 2 == 0) step / 2 else step
                while (x < canvas.width) {
                    add(Offset(x, y))
                    x += step
                }
                y += step
                row++
            }
        }
        onDrawBehind {
            drawPoints(dots, PointMode.Points, color, 2.dp.toPx(), StrokeCap.Round)
        }
    }
}
