package com.udyne.browser.browser

/** Daftar dasar domain pelacak dan iklan. Bukan daftar lengkap. */
object TrackerBlocker {
    private val domains = listOf(
        "doubleclick.net", "google-analytics.com", "googletagmanager.com",
        "googlesyndication.com", "googleadservices.com", "adservice.google.com",
        "connect.facebook.net", "scorecardresearch.com", "quantserve.com", "hotjar.com",
        "criteo.com", "criteo.net", "taboola.com", "outbrain.com", "adnxs.com",
        "amazon-adsystem.com", "clarity.ms", "mixpanel.com", "segment.io", "appsflyer.com",
        "adsafeprotected.com", "pubmatic.com", "rubiconproject.com", "openx.net", "moatads.com",
        "casalemedia.com", "smartadserver.com", "popads.net", "propellerads.com",
        "adsterra.com", "mgid.com", "applovin.com",
    )

    /** Permintaan ke domain milik halaman itu sendiri tidak diblokir. */
    fun isTracker(requestHost: String?, pageHost: String?): Boolean {
        val domain = domains.firstOrNull { requestHost.belongsTo(it) } ?: return false
        return !pageHost.belongsTo(domain)
    }

    private fun String?.belongsTo(domain: String): Boolean {
        val host = this?.lowercase() ?: return false
        return host == domain || host.endsWith(".$domain")
    }
}
