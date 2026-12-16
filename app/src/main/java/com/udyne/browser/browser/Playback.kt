package com.udyne.browser.browser

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.util.Rational
import android.view.View
import android.webkit.WebView
import com.udyne.browser.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Keadaan pemutaran yang dibaca Activity dan WebView. */
object Playback {
    /** true selama video tampil layar penuh; dipakai untuk masuk PiP saat pengguna keluar. */
    @Volatile var videoFullscreen = false

    private val mutableBackground = MutableStateFlow(true)
    val backgroundFlow = mutableBackground.asStateFlow()

    /** Lanjutkan audio dan video saat aplikasi di latar. */
    @Volatile var background = true
        private set

    fun load(context: Context) {
        background = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
            .getBoolean("background", true)
        mutableBackground.value = background
    }

    fun setBackground(context: Context, enabled: Boolean) {
        background = enabled
        mutableBackground.value = enabled
        context.getSharedPreferences("playback", Context.MODE_PRIVATE)
            .edit().putBoolean("background", enabled).apply()
    }
}

/** WebView yang tetap menganggap jendelanya terlihat agar media tidak dijeda di latar. */
class PlayableWebView(context: Context) : WebView(context) {
    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(if (Playback.background) View.VISIBLE else visibility)
    }
}

fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

fun Activity.enterPip(): Boolean = runCatching {
    enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())
}.getOrDefault(false)

private const val FULLSCREEN_VIDEO_SCRIPT = "(function(){" +
    "var list=[].slice.call(document.querySelectorAll('video'));" +
    "list.sort(function(a,b){return b.clientWidth*b.clientHeight-a.clientWidth*a.clientHeight});" +
    "var v=list[0];if(!v)return 0;if(v.paused)v.play();" +
    "var r=v.requestFullscreen||v.webkitRequestFullscreen;if(r)r.call(v);return 1;})()"

/** Membuka video terbesar di halaman layar penuh, lalu mengecilkannya menjadi PiP. */
fun startPictureInPicture(context: Context, web: WebView) {
    web.evaluateJavascript(FULLSCREEN_VIDEO_SCRIPT) { found ->
        if (found != "1") return@evaluateJavascript context.toast(R.string.pip_no_video)
        web.postDelayed({
            val activity = context.findActivity()
            if (Playback.videoFullscreen && activity != null) activity.enterPip()
            else context.toast(R.string.pip_hint)
        }, 800)
    }
}
