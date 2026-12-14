package com.udyne.browser.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset

const val MOTION_MS = 280

/** Geser pendek dengan pudar; [forward] berarti masuk lebih dalam. */
fun slide(forward: Boolean): ContentTransform {
    val side = if (forward) 1 else -1
    val move = tween<IntOffset>(MOTION_MS, easing = FastOutSlowInEasing)
    return (slideInHorizontally(move) { side * it / 5 } + fadeIn(tween(MOTION_MS))) togetherWith
        (slideOutHorizontally(move) { -side * it / 5 } + fadeOut(tween(MOTION_MS / 2)))
}
