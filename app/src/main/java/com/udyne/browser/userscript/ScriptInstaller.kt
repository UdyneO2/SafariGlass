package com.udyne.browser.userscript

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udyne.browser.R
import com.udyne.browser.browser.toast
import com.udyne.browser.ui.components.DialogButton
import com.udyne.browser.ui.components.IosDialog
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

private const val MAX_BYTES = 1_000_000
private const val TIMEOUT_MS = 15_000

/** Permintaan pasang userscript dari tautan .user.js, menunggu konfirmasi pengguna. */
object ScriptInstaller {
    private val mutablePending = MutableStateFlow<String?>(null)
    val pending = mutablePending.asStateFlow()

    fun request(url: String) {
        mutablePending.value = url
    }

    fun clear() {
        mutablePending.value = null
    }
}

private sealed interface Fetched {
    data object Loading : Fetched
    data object Failed : Fetched
    data object Insecure : Fetched
    class Ready(val code: String) : Fetched
}

/** Membaca paling banyak MAX_BYTES + 1 byte, cukup untuk mendeteksi file terlalu besar. */
private fun readLimited(input: java.io.InputStream): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (out.size() <= MAX_BYTES) {
        val read = input.read(buffer)
        if (read < 0) break
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}

private suspend fun fetch(url: String): Fetched = withContext(Dispatchers.IO) {
    // Skrip berjalan dengan akses penuh ke halaman, jadi jangan percaya sumber yang bisa disadap.
    if (!url.startsWith("https://")) return@withContext Fetched.Insecure
    runCatching {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        try {
            check(connection.responseCode == 200)
            val bytes = connection.inputStream.use { readLimited(it) }
            check(bytes.size <= MAX_BYTES)
            Fetched.Ready(String(bytes, Charsets.UTF_8))
        } finally {
            connection.disconnect()
        }
    }.getOrDefault(Fetched.Failed)
}

/** Dialog pasang. Skrip dengan nama yang sama diganti, bukan digandakan. */
@Composable
fun ScriptInstallDialog() {
    val url by ScriptInstaller.pending.collectAsStateWithLifecycle()
    val link = url ?: return
    val fetched by produceState<Fetched>(Fetched.Loading, link) { value = fetch(link) }
    val context = LocalContext.current
    val ready = fetched as? Fetched.Ready
    val header = ready?.let { UserScripts.parseHeader(it.code) }
    val name = header?.name?.ifBlank { fileName(link) }.orEmpty()
    val patterns = header?.patterns.orEmpty()
    val canInstall = ready != null && patterns.isNotEmpty()
    IosDialog(
        title = stringResource(R.string.script_install_title),
        cancel = DialogButton(stringResource(R.string.cancel), onClick = ScriptInstaller::clear),
        confirm = DialogButton(stringResource(R.string.script_install), enabled = canInstall) {
            install(context, name, patterns, ready!!.code)
            ScriptInstaller.clear()
        },
        onDismiss = ScriptInstaller::clear,
    ) {
        val text = when {
            fetched is Fetched.Loading -> stringResource(R.string.script_fetching)
            fetched is Fetched.Insecure -> stringResource(R.string.script_https_only)
            fetched is Fetched.Failed -> stringResource(R.string.script_fetch_failed)
            patterns.isEmpty() -> stringResource(R.string.script_no_match)
            else -> name + "\n" + patterns.joinToString("\n")
        }
        Text(text, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        if (ready != null && "GM_xmlhttpRequest" in ready.code) {
            Text(
                stringResource(R.string.script_gm_note),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun fileName(url: String) =
    url.substringBefore('?').substringAfterLast('/').removeSuffix(".user.js")

private fun install(context: Context, name: String, patterns: List<String>, code: String) {
    val store = UserScriptStore.of(context)
    val old = store.scripts.value.firstOrNull { it.name == name }
    store.save(UserScript(old?.id ?: 0, name, patterns.joinToString("\n"), code, true))
    context.toast(R.string.script_installed)
}
