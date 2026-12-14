package com.udyne.browser.download

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebSettings
import androidx.core.content.ContextCompat
import com.udyne.browser.dns.DnsSwitcher
import com.udyne.browser.log.AppLog
import java.io.File
import java.io.IOException
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TICK_MS = 1_000L
private const val PARTS_KEY = "parts"
private const val ACTIVE_KEY = "active"
private const val FOLDER_KEY = "folder"

/** Antrean unduhan untuk seluruh proses; jumlah file aktif dibatasi [maxActive]. */
class Downloads private constructor(private val context: Context) {
    private class Job(var item: DownloadItem, var parts: List<Part>, var etag: String) {
        var engine: SegmentedDownload? = null
    }

    private val prefs = context.getSharedPreferences("downloads", Context.MODE_PRIVATE)
    private val index = File(context.filesDir, "downloads.txt")
    private val folder = File(context.filesDir, "downloads").apply { mkdirs() }
    private val jobs = LinkedHashMap<Long, Job>()
    private var ticking = false
    private val mutableItems = MutableStateFlow(emptyList<DownloadItem>())
    private val mutableParts =
        MutableStateFlow(prefs.getInt(PARTS_KEY, DEFAULT_PARTS).coerceIn(1, MAX_PARTS))

    private val mutableActive =
        MutableStateFlow(clampActive(prefs.getInt(ACTIVE_KEY, DEFAULT_ACTIVE)))

    private val mutableFolder = MutableStateFlow(prefs.getString(FOLDER_KEY, "").orEmpty())

    val items = mutableItems.asStateFlow()
    /** URI pohon folder pilihan pengguna; kosong berarti folder Download. */
    val saveFolder = mutableFolder.asStateFlow()
    val maxActive = mutableActive.asStateFlow()
    val partsPerFile = mutableParts.asStateFlow()

    init {
        val text = if (index.exists()) runCatching { index.readText() }.getOrDefault("") else ""
        DownloadCodec.decode(text).forEach { jobs[it.item.id] = Job(it.item, it.parts, it.etag) }
        publish()
    }

    /** Berlaku untuk unduhan yang belum dipecah. */
    fun setPartsPerFile(value: Int) {
        mutableParts.value = value.coerceIn(1, MAX_PARTS)
        prefs.edit().putInt(PARTS_KEY, mutableParts.value).apply()
    }

    /** Menurunkan batas tidak menghentikan unduhan yang sudah berjalan. */
    fun setMaxActive(value: Int) {
        mutableActive.value = clampActive(value)
        prefs.edit().putInt(ACTIVE_KEY, mutableActive.value).apply()
        pump()
    }

    /** Izin baca-tulis harus sudah dipegang permanen oleh pemanggil. */
    fun setSaveFolder(tree: String) {
        mutableFolder.value = tree
        prefs.edit().putString(FOLDER_KEY, tree).apply()
    }

    fun enqueue(url: String, referrer: String, disposition: String?, mime: String?, private: Boolean) {
        val name = safeFileName(URLUtil.guessFileName(url, disposition, mime))
        synchronized(this) {
            var id = System.currentTimeMillis()
            while (id in jobs) id++
            val item = DownloadItem(
                id, url, referrer, name, mime.orEmpty(), DownloadState.QUEUED, private = private,
            )
            jobs[id] = Job(item, emptyList(), "")
        }
        changed()
        startService()
        pump()
    }

    fun pause(id: Long) = update(id) { job ->
        if (job.item.state == DownloadState.DONE) return@update
        job.engine?.stop()
        job.item = job.item.copy(state = DownloadState.PAUSED)
    }

    fun pauseAll() = items.value
        .filter { it.state == DownloadState.RUNNING || it.state == DownloadState.QUEUED }
        .forEach { pause(it.id) }

    fun resume(id: Long) {
        update(id) { job ->
            if (job.item.state != DownloadState.DONE) {
                job.item = job.item.copy(state = DownloadState.QUEUED)
            }
        }
        startService()
    }

    /** Menghapus dari daftar, beserta file yang sudah atau sedang diunduh. */
    fun remove(id: Long) {
        val job = synchronized(this) { jobs.remove(id) } ?: return
        job.engine?.stop()
        if (job.engine == null) part(id).delete()
        FileSaver.delete(context, job.item.uri)
        changed()
        pump()
    }

    private fun update(id: Long, change: (Job) -> Unit) {
        synchronized(this) { jobs[id]?.let(change) }
        changed()
        pump()
    }

    private fun part(id: Long) = File(folder, "$id.part")

    private fun pump() {
        synchronized(this) {
            var active = jobs.values.count { it.engine != null }
            jobs.values
                .filter { it.item.state == DownloadState.QUEUED && it.engine == null }
                .forEach { job ->
                    if (active >= mutableActive.value) return@forEach
                    active++
                    start(job)
                }
        }
        changed()
    }

    private fun start(job: Job) {
        val engine = SegmentedDownload(
            job.item.url, headers(job.item), part(job.item.id), DnsSwitcher.javaProxy,
        )
        job.engine = engine
        job.item = job.item.copy(state = DownloadState.RUNNING)
        thread { run(job, engine) }
        tick()
    }

    private fun run(job: Job, engine: SegmentedDownload) {
        val id = job.item.id
        try {
            prepare(job, engine)
            if (engine.run(job.parts, job.etag.ifEmpty { null })) finish(job)
        } catch (_: RangeIgnored) {
            synchronized(this) {
                val total = job.item.total
                job.parts = listOf(Part(0, total - 1))
                part(id).delete()
                if (job.item.state == DownloadState.RUNNING) {
                    job.item = job.item.copy(state = DownloadState.QUEUED)
                }
            }
        } catch (_: IOException) {
            fail(job)
        } catch (_: RuntimeException) {
            fail(job)
        } finally {
            synchronized(this) {
                job.engine = null
                if (id !in jobs) part(id).delete()
            }
            pump()
        }
    }

    private fun prepare(job: Job, engine: SegmentedDownload) {
        val temp = part(job.item.id)
        if (job.parts.isNotEmpty()) {
            if (!temp.exists()) job.parts.forEach { it.reset() }
            return
        }
        val probe = engine.probe()
        val mime = probe.mime ?: job.item.mime
        val name = probe.disposition
            ?.let { safeFileName(URLUtil.guessFileName(job.item.url, it, mime)) }
        synchronized(this) {
            job.parts = planParts(probe.total, mutableParts.value, probe.ranges)
            job.etag = probe.etag.orEmpty()
            job.item = job.item.copy(name = name ?: job.item.name, mime = mime, total = probe.total)
        }
    }

    private fun finish(job: Job) {
        val temp = part(job.item.id)
        if (synchronized(this) { job.item.id !in jobs }) return
        val uri = FileSaver.save(context, temp, job.item.name, job.item.mime, mutableFolder.value)
        temp.delete()
        synchronized(this) {
            val size = job.parts.sumOf { it.done }
            job.item = job.item.copy(
                state = DownloadState.DONE, uri = uri.toString(), done = size, total = size,
            )
        }
    }

    private fun fail(job: Job) = synchronized(this) {
        // Jeda atau batal juga bisa memutus koneksi; itu bukan kegagalan.
        if (job.item.state == DownloadState.RUNNING) {
            job.item = job.item.copy(state = DownloadState.FAILED)
            if (!job.item.private) AppLog.add("unduhan", "gagal: ${job.item.name}")
        }
    }

    private fun headers(item: DownloadItem): Map<String, String> = buildMap {
        put("User-Agent", WebSettings.getDefaultUserAgent(context))
        // Cookie tab private ada di profil terpisah dan tidak dipakai di sini.
        if (!item.private) {
            CookieManager.getInstance().getCookie(item.url)?.let { put("Cookie", it) }
        }
        if (item.referrer.startsWith("http")) put("Referer", item.referrer)
    }

    private fun tick() {
        if (ticking) return
        ticking = true
        thread(isDaemon = true) {
            while (synchronized(this) { jobs.values.any { it.engine != null }.also { ticking = it } }) {
                Thread.sleep(TICK_MS)
                changed()
            }
        }
    }

    private fun changed() {
        synchronized(this) {
            jobs.values.forEach { job ->
                if (job.item.state != DownloadState.DONE && job.parts.isNotEmpty()) {
                    job.item = job.item.copy(done = job.parts.sumOf { it.done })
                }
            }
            publish()
            val saved = jobs.values.filterNot { it.item.private }
                .map { DownloadRecord(it.item, it.parts, it.etag) }
            runCatching { index.writeText(DownloadCodec.encode(saved)) }
        }
    }

    private fun publish() {
        mutableItems.value = synchronized(this) { jobs.values.map { it.item } }
    }

    private fun startService() {
        // Gagal bila aplikasi di latar; tombol notifikasi memulai layanan lewat PendingIntent.
        runCatching {
            ContextCompat.startForegroundService(context, Intent(context, DownloadService::class.java))
        }
    }

    companion object {
        // Aman: hanya menyimpan application context.
        @SuppressLint("StaticFieldLeak")
        @Volatile private var instance: Downloads? = null

        fun of(context: Context): Downloads = instance ?: synchronized(this) {
            instance ?: Downloads(context.applicationContext).also { instance = it }
        }
    }
}
