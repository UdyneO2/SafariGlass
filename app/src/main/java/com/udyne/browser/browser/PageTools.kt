package com.udyne.browser.browser

import android.app.Activity
import android.app.KeyguardManager
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.udyne.browser.R
import com.udyne.browser.ui.components.IosField
import com.udyne.browser.ui.theme.barColors
import com.udyne.browser.ui.theme.fdp

/** Bilah cari di halaman. Hasil disorot oleh WebView sendiri. */
@Composable
fun FindBar(web: WebController, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val view = web.webView
    var query by rememberSaveable { mutableStateOf("") }
    var active by remember { mutableStateOf(0) }
    var total by remember { mutableStateOf(0) }
    DisposableEffect(view) {
        view.setFindListener { index, count, _ ->
            active = index
            total = count
        }
        onDispose {
            view.setFindListener(null)
            view.clearMatches()
        }
    }
    LaunchedEffect(query) { if (query.isEmpty()) view.clearMatches() else view.findAllAsync(query) }
    BackHandler(onBack = onClose)
    Surface(
        color = barColors.bar,
        shape = RoundedCornerShape(14.fdp),
        shadowElevation = 8.fdp,
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.fdp, vertical = 6.fdp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 8.fdp, end = 2.fdp, top = 4.fdp, bottom = 4.fdp),
        ) {
            IosField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(R.string.find_hint),
                modifier = Modifier.weight(1f),
            )
            val label = if (query.isEmpty()) "" else if (total == 0) "0" else "${active + 1}/$total"
            Text(label, Modifier.padding(horizontal = 8.fdp), style = MaterialTheme.typography.labelMedium)
            FindButton(R.drawable.ic_back, 90f, R.string.find_previous) { view.findNext(false) }
            FindButton(R.drawable.ic_back, -90f, R.string.find_next) { view.findNext(true) }
            FindButton(R.drawable.ic_close, 0f, R.string.done, onClose)
        }
    }
}

@Composable
private fun FindButton(icon: Int, rotation: Float, description: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(36.fdp)) {
        Icon(
            painterResource(icon),
            stringResource(description),
            Modifier.size(18.fdp).rotate(rotation),
        )
    }
}

/** Daftar pilihan dalam satu dialog, dipakai menu tekan-lama dan pilihan akun. */
class ChoiceItem(val label: String, val run: () -> Unit)

@Composable
fun ChoiceDialog(
    title: String,
    items: List<ChoiceItem>,
    onDismiss: () -> Unit,
    closeOnPick: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column {
                items.forEach { item ->
                    TextButton(
                        onClick = {
                            if (closeOnPick) onDismiss()
                            item.run()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(item.label, Modifier.fillMaxWidth(), maxLines = 1) }
                }
            }
        },
        confirmButton = { },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * Meminta kunci layar perangkat. Mengembalikan fungsi yang menjalankan `onGranted` setelah
 * lolos; tanpa kunci layar langsung lolos.
 */
@Composable
fun rememberDeviceLock(onDenied: () -> Unit = { }): (onGranted: () -> Unit) -> Unit {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val granted = pending
        pending = null
        if (it.resultCode == Activity.RESULT_OK && granted != null) granted() else onDenied()
    }
    return { onGranted ->
        val manager = context.getSystemService(KeyguardManager::class.java)
        val intent = if (manager != null && manager.isDeviceSecure) {
            manager.createConfirmDeviceCredentialIntent(
                context.getString(R.string.app_name),
                context.getString(R.string.unlock_accounts),
            )
        } else null
        if (intent == null) {
            onGranted()
        } else {
            pending = onGranted
            launcher.launch(intent)
        }
    }
}

/** Mode baca: menimpa halaman dengan teks artikel saja. Hasil 1 bila artikel ditemukan. */
fun WebView.toggleReader(onResult: (Boolean) -> Unit) =
    evaluateJavascript(READER_SCRIPT) { onResult(it == "1") }

fun WebView.fillLogin(user: String, password: String, onResult: (Boolean) -> Unit) =
    evaluateJavascript(com.udyne.browser.accounts.Autofill.script(user, password)) {
        onResult(it == "1")
    }

private const val READER_SCRIPT = "(function(){" +
    "var old=document.getElementById('__reader');if(old){old.remove();return 1;}" +
    "var best=null,top=0;" +
    "var list=document.querySelectorAll('article,main,[role=main],section,div');" +
    "for(var i=0;i<list.length;i++){var c=list[i],ps=c.querySelectorAll('p'),n=0;" +
    "for(var j=0;j<ps.length;j++){var t=ps[j].textContent.trim().length;if(t>40)n+=t;}" +
    "var score=n-0.3*(c.textContent.length-n);if(score>top){top=score;best=c;}}" +
    "if(!best||top<300)return 0;" +
    "var box=document.createElement('div');box.id='__reader';" +
    "var css=document.createElement('style');" +
    "css.textContent='#__reader{position:fixed;inset:0;z-index:2147483647;overflow:auto;" +
    "background:#fbfbfa;color:#1c1c1e;padding:24px 20px 64px;box-sizing:border-box;" +
    "font:19px/1.7 Georgia,serif}#__reader .in{max-width:680px;margin:0 auto}" +
    "#__reader img{max-width:100%;height:auto}#__reader h1{font-size:1.5em;line-height:1.25}" +
    "#__reader button{position:fixed;top:12px;right:12px;font:15px sans-serif;padding:6px 14px}" +
    "@media(prefers-color-scheme:dark){#__reader{background:#141416;color:#e5e5e7}}';" +
    "box.appendChild(css);" +
    "var close=document.createElement('button');close.textContent='\\u2715';" +
    "close.onclick=function(){box.remove();};box.appendChild(close);" +
    "var inner=document.createElement('div');inner.className='in';" +
    "var h=document.createElement('h1');h.textContent=document.title;inner.appendChild(h);" +
    "var els=best.querySelectorAll('h2,h3,h4,p,ul,ol,blockquote,pre,img');" +
    "for(var k=0;k<els.length;k++){var e=els[k];" +
    "if(e.closest('nav,footer,aside,header,form'))continue;" +
    "var copy;if(e.tagName==='IMG'){if(!e.src)continue;copy=document.createElement('img');copy.src=e.src;}" +
    "else{copy=document.createElement(e.tagName);copy.textContent=e.textContent;}" +
    "if(e.tagName==='P'&&e.textContent.trim().length<2)continue;" +
    "inner.appendChild(copy);}" +
    "box.appendChild(inner);document.body.appendChild(box);return 1;})()"

/** Isi hanya tampil setelah kunci layar perangkat lolos; bila ditolak, [onDenied] dipanggil. */
@Composable
fun UnlockGate(onDenied: () -> Unit, content: @Composable () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val unlock = rememberDeviceLock(onDenied)
    LaunchedEffect(Unit) { if (!open) unlock { open = true } }
    if (open) content()
}
