package com.udyne.browser.browser

import com.udyne.browser.site.SiteGate
import com.udyne.browser.site.SitePermission

/** Tab di latar tidak boleh memunculkan dialog; tab private tidak menyimpan pilihan. */
class TabGate(
    private val gate: SiteGate,
    private val isPrivate: Boolean,
) : SiteGate by gate {
    var active = true

    override fun request(
        permissions: List<SitePermission>,
        host: String,
        detail: String,
        canRemember: Boolean,
        onResult: (Boolean) -> Unit,
    ) {
        if (!active) onResult(false)
        else gate.request(permissions, host, detail, canRemember && !isPrivate, onResult)
    }

    override fun cancelPrompts() {
        if (active) gate.cancelPrompts()
    }
}
