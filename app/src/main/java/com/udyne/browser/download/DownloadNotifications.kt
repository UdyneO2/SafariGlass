package com.udyne.browser.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.udyne.browser.MainActivity
import com.udyne.browser.R

private const val CHANNEL = "downloads"
const val ACTION_PAUSE = "com.udyne.browser.PAUSE"
const val ACTION_RESUME = "com.udyne.browser.RESUME"
const val ACTION_CANCEL = "com.udyne.browser.CANCEL"
const val EXTRA_ID = "download_id"

/** Satu notifikasi ringkas untuk layanan dan satu per file dengan tombolnya. */
class DownloadNotifications(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val shown = HashMap<Long, DownloadItem>()

    init {
        val channel = NotificationChannel(
            CHANNEL, context.getString(R.string.downloads), NotificationManager.IMPORTANCE_LOW,
        )
        manager.createNotificationChannel(channel)
    }

    fun summary(active: Int): Notification = base()
        .setContentTitle(context.getString(R.string.downloading_count, active))
        .setOngoing(true)
        .build()

    @Synchronized
    fun update(items: List<DownloadItem>) {
        val ids = items.map { it.id }.toSet()
        shown.keys.filterNot { it in ids }.forEach { manager.cancel(tag(it), 0) }
        shown.keys.retainAll(ids)
        items.forEach { item ->
            val before = shown[item.id]
            // Unduhan lama yang sudah selesai tidak perlu diberitahukan lagi.
            if (item == before || (before == null && item.state == DownloadState.DONE)) return@forEach
            shown[item.id] = item
            manager.notify(tag(item.id), 0, item(item))
        }
    }

    private fun tag(id: Long) = "download-$id"

    private fun base() = NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_download)
        .setOnlyAlertOnce(true)
        .setContentIntent(
            PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE,
            ),
        )

    private fun item(item: DownloadItem): Notification {
        val builder = base().setContentTitle(item.name)
        val percent = if (item.total > 0) (item.done * 100 / item.total).toInt() else 0
        builder.setContentText(context.getString(label(item.state)))
        if (item.state == DownloadState.RUNNING) {
            builder.setProgress(100, percent, item.total <= 0).setOngoing(true)
            builder.addAction(0, context.getString(R.string.pause), action(ACTION_PAUSE, item.id))
        }
        if (item.state == DownloadState.PAUSED || item.state == DownloadState.FAILED) {
            builder.addAction(0, context.getString(R.string.resume), action(ACTION_RESUME, item.id))
        }
        if (item.state != DownloadState.DONE) {
            builder.addAction(0, context.getString(R.string.cancel), action(ACTION_CANCEL, item.id))
        }
        return builder.build()
    }

    private fun action(name: String, id: Long): PendingIntent {
        val intent = Intent(context, DownloadService::class.java)
            .setAction(name)
            .putExtra(EXTRA_ID, id)
        return PendingIntent.getForegroundService(
            context, "$name$id".hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}

fun label(state: DownloadState): Int = when (state) {
    DownloadState.QUEUED -> R.string.state_queued
    DownloadState.RUNNING -> R.string.state_running
    DownloadState.PAUSED -> R.string.state_paused
    DownloadState.DONE -> R.string.state_done
    DownloadState.FAILED -> R.string.state_failed
}
