package com.udyneos.safari.engine

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.URI
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

enum class DownloadStatus { QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED }

data class DownloadTask(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val fileName: String,
    val segments: Int,
    val totalBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val segmentBytesDone: List<Long> = List(segments) { 0L },
    val segmentProgress: List<Float> = List(segments) { 0f },
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val savedUriString: String? = null,
    val errorMessage: String? = null
) {
    val progress: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
}

object MultiPartDownloadEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks

    private val jobs = ConcurrentHashMap<String, Job>()
    private val clients = ConcurrentHashMap<String, OkHttpClient>()
    @Volatile
    private var concurrencySemaphore = Semaphore(3)
    @Volatile
    private var currentLimit = 3
    @Volatile
    private var treeUriString: String = ""
    @Volatile
    private var onPersistCallback: ((String) -> Unit)? = null
    @Volatile
    private var lastPersistMillis = 0L

    fun bindPersistence(onPersist: (String) -> Unit) {
        onPersistCallback = onPersist
    }

    fun restoreFromJson(raw: String) {
        if (_tasks.value.isNotEmpty()) return
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        val restored = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val segs = obj.optInt("segments", 4).coerceIn(1, 32)
                val bytesArr = obj.optJSONArray("segmentBytesDone")
                val bytesDone = List(segs) { idx -> bytesArr?.optLong(idx, 0L) ?: 0L }
                val total = obj.optLong("totalBytes", 0L)
                val chunk = if (total > 0) (total / segs).coerceAtLeast(1L) else 1L
                val rawStatus = runCatching {
                    DownloadStatus.valueOf(obj.optString("status", "PAUSED"))
                }.getOrDefault(DownloadStatus.PAUSED)
                val safeStatus = if (rawStatus == DownloadStatus.DOWNLOADING || rawStatus == DownloadStatus.QUEUED) {
                    DownloadStatus.PAUSED
                } else rawStatus

                add(
                    DownloadTask(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        url = obj.optString("url", ""),
                        fileName = obj.optString("fileName", "restored.bin"),
                        segments = segs,
                        totalBytes = total,
                        downloadedBytes = obj.optLong("downloadedBytes", 0L),
                        segmentBytesDone = bytesDone,
                        segmentProgress = List(segs) { idx ->
                            if (safeStatus == DownloadStatus.COMPLETED) 1f
                            else (bytesDone[idx].toFloat() / chunk).coerceIn(0f, 1f)
                        },
                        status = safeStatus,
                        savedUriString = obj.optString("savedUriString", "").ifEmpty { null }
                    )
                )
            }
        }
        if (restored.isNotEmpty()) _tasks.value = restored
    }

    fun updateTreeUri(uriStr: String) {
        treeUriString = uriStr
    }

    fun updateConcurrencyLimit(limit: Int) {
        val clamped = limit.coerceIn(1, 10)
        if (clamped != currentLimit) {
            currentLimit = clamped
            concurrencySemaphore = Semaphore(clamped)
        }
    }

    fun enqueue(context: Context, url: String, fileName: String, segments: Int, client: OkHttpClient) {
        val isHls = url.lowercase().substringBefore("?").endsWith(".m3u8")
        val cleanName = if (isHls && !fileName.endsWith(".mp4")) {
            fileName.substringBeforeLast(".") + ".mp4"
        } else {
            fileName.ifBlank { "download_${System.currentTimeMillis()}.bin" }
        }
        val safeSegments = segments.coerceIn(1, 32)
        val task = DownloadTask(
            url = url,
            fileName = cleanName,
            segments = safeSegments
        )
        clients[task.id] = client
        _tasks.update { listOf(task) + it }
        flushPersist(force = true)
        startServiceIfNeeded(context)
        launchTask(context.applicationContext, task.id, client)
    }

    fun pause(id: String) {
        jobs[id]?.cancel()
        jobs.remove(id)
        updateTask(id, forcePersist = true) {
            if (it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED) {
                it.copy(status = DownloadStatus.PAUSED)
            } else it
        }
    }

    fun resume(context: Context, id: String) {
        val task = _tasks.value.find { it.id == id } ?: return
        if (task.status == DownloadStatus.DOWNLOADING) return
        val client = clients[id] ?: OkHttpClient()
        updateTask(id, forcePersist = true) { it.copy(status = DownloadStatus.QUEUED, errorMessage = null) }
        startServiceIfNeeded(context)
        launchTask(context.applicationContext, id, client)
    }

    fun cancel(id: String) {
        jobs[id]?.cancel()
        jobs.remove(id)
        clients.remove(id)
        _tasks.update { list -> list.filterNot { it.id == id } }
        flushPersist(force = true)
    }

    private fun launchTask(appContext: Context, taskId: String, client: OkHttpClient) {
        val job = scope.launch {
            concurrencySemaphore.withPermit {
                val snapshot = _tasks.value.find { it.id == taskId } ?: return@withPermit
                if (snapshot.status == DownloadStatus.PAUSED) return@withPermit
                updateTask(taskId, forcePersist = true) { it.copy(status = DownloadStatus.DOWNLOADING) }

                try {
                    // Stage in app cache or public Downloads, then mirror to SAF tree URI if chosen
                    val stageDir = if (treeUriString.isNotBlank()) {
                        File(appContext.cacheDir, "dl_stage").apply { mkdirs() }
                    } else {
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).apply { mkdirs() }
                    }
                    val outFile = File(stageDir, snapshot.fileName)

                    if (snapshot.url.lowercase().substringBefore("?").endsWith(".m3u8")) {
                        downloadAndMergeHls(taskId, snapshot, outFile, client)
                    } else {
                        downloadHttpFileWithResume(taskId, snapshot, outFile, client)
                    }

                    var exportedUri: String? = outFile.toURI().toString()
                    if (treeUriString.isNotBlank()) {
                        val tree = DocumentFile.fromTreeUri(appContext, Uri.parse(treeUriString))
                        tree?.findFile(snapshot.fileName)?.delete()
                        val doc = tree?.createFile("application/octet-stream", snapshot.fileName)
                        if (doc != null) {
                            appContext.contentResolver.openOutputStream(doc.uri)?.use { dst ->
                                outFile.inputStream().use { src -> src.copyTo(dst) }
                            }
                            outFile.delete()
                            exportedUri = doc.uri.toString()
                        }
                    }

                    updateTask(taskId, forcePersist = true) {
                        it.copy(
                            status = DownloadStatus.COMPLETED,
                            downloadedBytes = if (it.totalBytes > 0) it.totalBytes else it.downloadedBytes,
                            segmentProgress = List(it.segmentProgress.size) { 1f },
                            savedUriString = exportedUri
                        )
                    }
                } catch (_: CancellationException) {
                } catch (err: Throwable) {
                    updateTask(taskId, forcePersist = true) {
                        it.copy(status = DownloadStatus.FAILED, errorMessage = err.message ?: "Download error")
                    }
                }
            }
        }
        jobs[taskId] = job
    }

    private suspend fun downloadHttpFileWithResume(
        taskId: String,
        snapshot: DownloadTask,
        outFile: File,
        client: OkHttpClient
    ) {
        val headReq = Request.Builder().url(snapshot.url).head().build()
        val headResp = client.newCall(headReq).execute()
        val contentLength = headResp.header("Content-Length")?.toLongOrNull() ?: snapshot.totalBytes
        val acceptRanges = headResp.header("Accept-Ranges")?.equals("bytes", ignoreCase = true) == true
        headResp.close()

        val effectiveSegments = if (contentLength > 0 && acceptRanges) snapshot.segments else 1
        val existingBytesDone = if (snapshot.segmentBytesDone.size == effectiveSegments) {
            snapshot.segmentBytesDone
        } else {
            List(effectiveSegments) { 0L }
        }

        updateTask(taskId, forcePersist = true) {
            it.copy(
                totalBytes = contentLength.coerceAtLeast(0L),
                segmentBytesDone = existingBytesDone,
                segmentProgress = List(effectiveSegments) { idx ->
                    val chunk = if (contentLength > 0) (contentLength / effectiveSegments).coerceAtLeast(1L) else 1L
                    (existingBytesDone[idx].toFloat() / chunk).coerceIn(0f, 1f)
                }
            )
        }

        if (contentLength > 0 && effectiveSegments > 1) {
            RandomAccessFile(outFile, "rw").use { raf -> raf.setLength(contentLength) }
            val downloadedTotal = AtomicLong(existingBytesDone.sum())
            val chunkSize = contentLength / effectiveSegments

            kotlinx.coroutines.coroutineScope {
                (0 until effectiveSegments).map { index ->
                    async(Dispatchers.IO) {
                        val baseStart = index * chunkSize
                        val end = if (index == effectiveSegments - 1) contentLength - 1 else (baseStart + chunkSize - 1)
                        val partLength = (end - baseStart + 1).coerceAtLeast(1L)
                        var partRead = existingBytesDone[index].coerceIn(0L, partLength)
                        val resumeStart = baseStart + partRead

                        if (resumeStart > end) return@async

                        val rangeReq = Request.Builder()
                            .url(snapshot.url)
                            .header("Range", "bytes=$resumeStart-$end")
                            .build()

                        client.newCall(rangeReq).execute().use { resp ->
                            val stream = resp.body?.byteStream() ?: error("Empty range body")
                            RandomAccessFile(outFile, "rw").use { raf ->
                                raf.seek(resumeStart)
                                val buf = ByteArray(16 * 1024)
                                while (isActive) {
                                    val read = stream.read(buf)
                                    if (read == -1) break
                                    raf.write(buf, 0, read)
                                    partRead += read
                                    val totalNow = downloadedTotal.addAndGet(read.toLong())
                                    val partPct = (partRead.toFloat() / partLength).coerceIn(0f, 1f)
                                    val finalPartRead = partRead
                                    updateTask(taskId) { t ->
                                        val updatedSegs = t.segmentProgress.toMutableList()
                                        val updatedBytes = t.segmentBytesDone.toMutableList()
                                        if (index < updatedSegs.size) {
                                            updatedSegs[index] = partPct
                                            updatedBytes[index] = finalPartRead
                                        }
                                        t.copy(
                                            downloadedBytes = totalNow,
                                            segmentProgress = updatedSegs,
                                            segmentBytesDone = updatedBytes
                                        )
                                    }
                                }
                            }
                        }
                    }
                }.awaitAll()
            }
        } else {
            val existingLen = if (acceptRanges && outFile.exists()) outFile.length() else 0L
            val reqBuilder = Request.Builder().url(snapshot.url)
            if (existingLen > 0L) reqBuilder.header("Range", "bytes=$existingLen-")

            client.newCall(reqBuilder.build()).execute().use { resp ->
                val stream = resp.body?.byteStream() ?: error("Empty stream")
                val append = existingLen > 0L && resp.code == 206
                FileOutputStream(outFile, append).use { out ->
                    val buf = ByteArray(16 * 1024)
                    var totalRead = if (append) existingLen else 0L
                    while (true) {
                        val read = stream.read(buf)
                        if (read == -1) break
                        out.write(buf, 0, read)
                        totalRead += read
                        val pct = if (contentLength > 0) (totalRead.toFloat() / contentLength).coerceIn(0f, 1f) else 0.5f
                        updateTask(taskId) {
                            it.copy(
                                downloadedBytes = totalRead,
                                segmentBytesDone = listOf(totalRead),
                                segmentProgress = listOf(pct)
                            )
                        }
                    }
                }
            }
        }
    }

    private suspend fun downloadAndMergeHls(
        taskId: String,
        snapshot: DownloadTask,
        outFile: File,
        client: OkHttpClient
    ) {
        val playlistReq = Request.Builder().url(snapshot.url).build()
        val playlistText = client.newCall(playlistReq).execute().use { it.body?.string() ?: "" }
        val baseUri = URI(snapshot.url)

        val segmentUrls = playlistText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { line -> if (line.startsWith("http")) line else baseUri.resolve(line).toString() }

        if (segmentUrls.isEmpty()) error("Empty HLS playlist")

        val tempParts = Array<ByteArray?>(segmentUrls.size) { null }
        val completedCount = AtomicLong(0L)
        val workers = snapshot.segments.coerceIn(1, 16)
        val workerSem = Semaphore(workers)

        updateTask(taskId, forcePersist = true) {
            it.copy(
                totalBytes = segmentUrls.size.toLong(),
                segmentProgress = List(workers) { 0f }
            )
        }

        kotlinx.coroutines.coroutineScope {
            segmentUrls.mapIndexed { idx, segUrl ->
                async(Dispatchers.IO) {
                    workerSem.withPermit {
                        val segReq = Request.Builder().url(segUrl).build()
                        val bytes = client.newCall(segReq).execute().use { it.body?.bytes() ?: ByteArray(0) }
                        tempParts[idx] = bytes
                        val done = completedCount.incrementAndGet()
                        val lane = idx % workers
                        updateTask(taskId) { t ->
                            val segs = t.segmentProgress.toMutableList()
                            if (lane < segs.size) segs[lane] = (done.toFloat() / segmentUrls.size).coerceIn(0f, 1f)
                            t.copy(downloadedBytes = done, segmentProgress = segs)
                        }
                    }
                }
            }.awaitAll()
        }

        FileOutputStream(outFile).use { out ->
            tempParts.forEach { part -> if (part != null) out.write(part) }
        }
    }

    private fun updateTask(id: String, forcePersist: Boolean = false, block: (DownloadTask) -> DownloadTask) {
        _tasks.update { list -> list.map { if (it.id == id) block(it) else it } }
        flushPersist(force = forcePersist)
    }

    private fun flushPersist(force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && now - lastPersistMillis < 2000L) return
        lastPersistMillis = now
        val arr = JSONArray()
        _tasks.value.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("url", t.url)
                put("fileName", t.fileName)
                put("segments", t.segments)
                put("totalBytes", t.totalBytes)
                put("downloadedBytes", t.downloadedBytes)
                put("status", t.status.name)
                put("savedUriString", t.savedUriString ?: "")
                put("segmentBytesDone", JSONArray(t.segmentBytesDone))
            })
        }
        onPersistCallback?.invoke(arr.toString())
    }

    private fun startServiceIfNeeded(context: Context) {
        val intent = Intent(context, DownloadForegroundService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }
}

class DownloadForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val channelId = "safari_multipart_dl"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java)
            mgr.createNotificationChannel(
                NotificationChannel(channelId, "Multi-Part Downloads", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notif = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Safari Glass Downloader")
            .setContentText("Multi-part transfer engine active")
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setOngoing(true)
            .build()
        startForeground(101, notif)
        return START_NOT_STICKY
    }
}
