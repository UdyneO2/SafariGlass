package com.udyne.browser.tabs

import android.webkit.WebView
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

private const val PRIVATE_PROFILE = "private"

/** Cookie dan penyimpanan tab private dipisah bila WebView mendukung banyak profil. */
object PrivateProfile {
    val supported: Boolean
        get() = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

    /** Harus dipanggil sebelum WebView dipakai. */
    fun attach(webView: WebView) {
        if (supported) WebViewCompat.setProfile(webView, PRIVATE_PROFILE)
    }

    /** Dipanggil saat tab private terakhir ditutup. */
    fun clear() {
        if (!supported) return
        val profile = ProfileStore.getInstance().getProfile(PRIVATE_PROFILE) ?: return
        profile.cookieManager.removeAllCookies(null)
        profile.webStorage.deleteAllData()
        profile.geolocationPermissions.clearAll()
    }
}
