package com.udyne.browser.browser

import android.content.Context
import com.udyne.browser.site.SiteGate

/** Varian gecko: mesin halaman adalah GeckoView yang ikut dikemas di APK. */
fun createEngine(context: Context, events: BrowserEvents, gate: SiteGate, isPrivate: Boolean): PageEngine =
    GeckoController(context, events, gate, isPrivate)
