package com.udyne.browser.player

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.udyne.browser.R
import com.udyne.browser.browser.PageEngine
import com.udyne.browser.browser.toast

data class Player(val packageName: String, val label: String)

private fun videoIntent(url: String) =
    Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(url), "video/*")

/** Aplikasi terpasang yang bisa memutar video dari alamat web. */
fun Context.videoPlayers(): List<Player> =
    packageManager.queryIntentActivities(videoIntent("https://example.com/video.mp4"), 0)
        .filter { it.activityInfo.packageName != packageName }
        .map { Player(it.activityInfo.packageName, it.loadLabel(packageManager).toString()) }
        .distinctBy { it.packageName }

/** [player] kosong berarti selalu bertanya. */
fun PageEngine.playExternally(player: String) {
    val page = pageUrl()
    val agent = userAgent()
    evaluate(VIDEO_SCRIPT) { result ->
        val link = videoLink(result) ?: return@evaluate run {
            context.toast(R.string.no_video)
        }
        val intent = videoIntent(link)
            .putExtra("title", pageTitle())
            .putExtra("headers", arrayOf("Referer", page, "User-Agent", agent))
        val installed = context.videoPlayers().any { it.packageName == player }
        val target = if (installed) intent.setPackage(player)
        else Intent.createChooser(intent, null)
        try {
            context.startActivity(target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            context.toast(R.string.no_app)
        }
    }
}
