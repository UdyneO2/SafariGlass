package com.udyne.browser.browser

/** true bila halaman HTTP polos harus ditahan. */
fun blocksHttp(url: String, allowHttp: Boolean): Boolean =
    !allowHttp && url.startsWith("http://", ignoreCase = true)
