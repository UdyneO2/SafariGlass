package com.udyne.browser

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.webkit.CookieManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.browser.BrowserRoute
import com.udyne.browser.browser.IncomingLinks
import com.udyne.browser.browser.MediaService
import com.udyne.browser.browser.Playback
import com.udyne.browser.browser.enterPip
import com.udyne.browser.data.AppearanceStore
import com.udyne.browser.log.AppLog
import com.udyne.browser.data.Orientation
import com.udyne.browser.data.isDark
import com.udyne.browser.data.localized
import com.udyne.browser.ui.theme.PerambanTheme

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        val language = AppearanceStore.of(newBase).value.value.language
        super.attachBaseContext(newBase.localized(language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        AppLog.install(applicationContext)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        IncomingLinks.accept(intent)
        Playback.load(this)
        val store = AppearanceStore.of(this)
        setContent {
            val appearance by store.value.collectAsStateWithLifecycle()
            // Hanya saat pilihan berubah; SideEffect akan menimpa rotasi layar penuh video.
            LaunchedEffect(appearance.orientation) {
                requestedOrientation = appearance.orientation.screen()
            }
            val dark = isDark(appearance.theme, isSystemInDarkTheme(), false)
            PerambanTheme(dark, appearance.textScale / 100f) { BrowserRoute() }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        IncomingLinks.accept(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Playback.videoFullscreen) enterPip()
    }

    override fun onStart() {
        super.onStart()
        MediaService.end(this)
    }

    override fun onStop() {
        if (Playback.background && getSystemService(AudioManager::class.java).isMusicActive) {
            MediaService.start(this)
        }
        // Simpan cookie login ke disk sekarang, sebelum proses bisa dimatikan.
        CookieManager.getInstance().flush()
        super.onStop()
    }
}

private fun Orientation.screen() = when (this) {
    Orientation.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    Orientation.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    Orientation.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
}
