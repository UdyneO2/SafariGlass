package com.udyne.browser.browser

private const val EXIT_WINDOW_MS = 2_000L

enum class BackStep { LEAVE_FULLSCREEN, CANCEL_EDIT, PAGE_BACK, HOME, CONFIRM_EXIT, EXIT }

/** Urutan tombol kembali: tutup layar penuh/edit, mundur, halaman awal, lalu keluar 2x tekan. */
fun backStep(
    fullscreen: Boolean,
    editing: Boolean,
    hasPage: Boolean,
    canGoBack: Boolean,
    sinceLastPress: Long,
): BackStep = when {
    fullscreen -> BackStep.LEAVE_FULLSCREEN
    editing -> BackStep.CANCEL_EDIT
    hasPage && canGoBack -> BackStep.PAGE_BACK
    hasPage -> BackStep.HOME
    sinceLastPress < EXIT_WINDOW_MS -> BackStep.EXIT
    else -> BackStep.CONFIRM_EXIT
}
