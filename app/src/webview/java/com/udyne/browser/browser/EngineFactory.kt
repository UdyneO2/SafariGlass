package com.udyne.browser.browser

import android.content.Context
import com.udyne.browser.site.SiteGate

/** Varian webview: mesin halaman adalah WebView sistem. */
fun createEngine(context: Context, events: BrowserEvents, gate: SiteGate, isPrivate: Boolean): PageEngine =
    WebController(context, events, gate, isPrivate)
