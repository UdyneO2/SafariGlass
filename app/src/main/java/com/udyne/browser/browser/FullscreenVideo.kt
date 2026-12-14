package com.udyne.browser.browser

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient.CustomViewCallback
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** Menampilkan pemutar video halaman memenuhi layar. */
class FullscreenVideo(private val context: Context) {
    private var view: View? = null
    private var callback: CustomViewCallback? = null
    private var barsWereShown = true
    private var orientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    private val back = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() = exit()
    }

    fun enter(video: View, onHidden: CustomViewCallback) {
        val activity = context.findActivity()
        if (activity == null || view != null) return onHidden.onCustomViewHidden()
        view = video
        callback = onHidden
        orientation = activity.requestedOrientation
        val insets = ViewCompat.getRootWindowInsets(activity.window.decorView)
        barsWereShown = insets?.isVisible(WindowInsetsCompat.Type.statusBars()) != false
        video.setBackgroundColor(Color.BLACK)
        (activity.window.decorView as ViewGroup).addView(
            video,
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        systemBars(activity, video, visible = false)
        activity.onBackPressedDispatcher.addCallback(back)
    }

    /** Aman dipanggil berulang atau saat tidak sedang layar penuh. */
    fun exit() {
        val video = view ?: return
        val activity = context.findActivity()
        view = null
        back.remove()
        (video.parent as? ViewGroup)?.removeView(video)
        if (activity != null) {
            activity.requestedOrientation = orientation
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            systemBars(activity, activity.window.decorView, visible = barsWereShown)
        }
        callback?.onCustomViewHidden()
        callback = null
    }

    private fun systemBars(activity: Activity, anchor: View, visible: Boolean) {
        val controller = WindowCompat.getInsetsController(activity.window, anchor)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        val bars = WindowInsetsCompat.Type.systemBars()
        if (visible) controller.show(bars) else controller.hide(bars)
    }
}

private fun Context.findActivity(): ComponentActivity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is ComponentActivity) return current
        current = current.baseContext
    }
    return null
}
