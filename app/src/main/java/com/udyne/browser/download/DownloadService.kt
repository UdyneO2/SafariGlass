package com.udyne.browser.download

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.udyne.browser.data.AppearanceStore
import com.udyne.browser.data.localized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

private const val SUMMARY_ID = 1

/** Menjaga proses tetap hidup selama ada unduhan yang berjalan atau antre. */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var downloads: Downloads
    private lateinit var notifications: DownloadNotifications

    override fun attachBaseContext(newBase: Context) {
        val language = AppearanceStore.of(newBase).value.value.language
        super.attachBaseContext(newBase.localized(language))
    }

    override fun onCreate() {
        super.onCreate()
        downloads = Downloads.of(this)
        notifications = DownloadNotifications(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Wajib segera, termasuk saat layanan hanya dipakai untuk satu tombol.
        foreground()
        val id = intent?.getLongExtra(EXTRA_ID, 0) ?: 0
        when (intent?.action) {
            ACTION_PAUSE -> downloads.pause(id)
            ACTION_RESUME -> downloads.resume(id)
            ACTION_CANCEL -> downloads.remove(id)
        }
        observe()
        return START_NOT_STICKY
    }

    private var observing = false

    private fun observe() {
        if (observing) return refresh(downloads.items.value)
        observing = true
        scope.launch { downloads.items.collect { refresh(it) } }
    }

    private fun refresh(items: List<DownloadItem>) {
        notifications.update(items)
        if (items.none { it.state == DownloadState.RUNNING || it.state == DownloadState.QUEUED }) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun foreground() {
        val active = downloads.items.value.count { it.state == DownloadState.RUNNING }
        val notification = notifications.summary(active)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(SUMMARY_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(SUMMARY_ID, notification)
        }
    }

    /** Android 15 membatasi durasi layanan dataSync. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        downloads.pauseAll()
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
