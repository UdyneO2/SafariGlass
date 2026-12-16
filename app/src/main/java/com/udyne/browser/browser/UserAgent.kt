package com.udyne.browser.browser

enum class AgentChoice(val label: String, val value: String) {
    DEFAULT("", ""),
    IPHONE(
        "Safari iPhone",
        "Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 " +
            "(KHTML, like Gecko) Version/18.0 Mobile/15E148 Safari/604.1",
    ),
    WINDOWS(
        "Chrome Windows",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36",
    ),
    FIREFOX(
        "Firefox Android",
        "Mozilla/5.0 (Android 14; Mobile; rv:133.0) Gecko/133.0 Firefox/133.0",
    ),
    CUSTOM("", ""),
}

/** "Minta situs desktop" mengalahkan pilihan lain. [base] adalah bawaan WebView. */
fun userAgent(choice: AgentChoice, custom: String, base: String, desktop: Boolean): String {
    if (desktop) {
        return base.replace(Regex("""\(Linux; Android[^)]*\)"""), "(X11; Linux x86_64)")
            .replace(" Mobile", "")
    }
    return when (choice) {
        AgentChoice.DEFAULT -> base
        // Baris baru tidak boleh ikut ke header.
        AgentChoice.CUSTOM -> custom.replace(Regex("""[\r\n]"""), " ").trim().ifEmpty { base }
        else -> choice.value
    }
}
