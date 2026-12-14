package com.udyne.browser

import android.os.Bundle
import android.webkit.CookieManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.udyne.browser.browser.BrowserRoute
import com.udyne.browser.ui.theme.PerambanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { PerambanTheme { BrowserRoute() } }
    }

    override fun onStop() {
        // Simpan cookie login ke disk sekarang, sebelum proses bisa dimatikan.
        CookieManager.getInstance().flush()
        super.onStop()
    }
}
