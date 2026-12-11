package com.udyneos.safari.ui.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.udyneos.safari.BuildConfig
import com.udyneos.safari.data.DohProvider
import com.udyneos.safari.data.SearchEngine
import com.udyneos.safari.data.ThemeMode
import com.udyneos.safari.engine.DownloadStatus
import com.udyneos.safari.engine.MultiPartDownloadEngine
import com.udyneos.safari.ui.BrowserViewModel
import com.udyneos.safari.ui.theme.GlassSurface

@Composable
private fun CollapsibleSettingsSection(
    title: String,
    subtitle: String,
    icon: ImageVector,
    initiallyExpanded: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    GlassSurface(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.SemiBold)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand"
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(vm: BrowserViewModel, onDismiss: () -> Unit) {
    val prefs by vm.prefsState.collectAsState()
    val blockedCount by vm.blockedCount.collectAsState()
    val blockedDomains by vm.blockedDomains.collectAsState()
    val context = LocalContext.current

    var favTitle by remember { mutableStateOf("") }
    var favUrl by remember { mutableStateOf("") }
    var scriptName by remember { mutableStateOf("") }
    var scriptMatch by remember { mutableStateOf("*") }
    var scriptCode by remember { mutableStateOf("") }
    var buildTapCount by remember { mutableIntStateOf(0) }

    val crxPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vm.installChromeExtensionFromUri(uri) { result ->
                result.onSuccess { label ->
                    Toast.makeText(context, "Loaded extension: $label", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Invalid CRX/ZIP package", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            vm.updateSettings { it.copy(downloadTreeUri = uri.toString()) }
            Toast.makeText(context, "Download folder updated", Toast.LENGTH_SHORT).show()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(vm.exportProfile().toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Profile exported", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text != null) {
                vm.importProfile(text) { ok ->
                    Toast.makeText(context, if (ok) "Profile imported" else "Invalid JSON", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f), contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Safari Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            // 1. UI Theme (Expanded by default)
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Appearance", fontWeight = FontWeight.SemiBold)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = prefs.themeMode == mode,
                                onClick = { vm.updateSettings { it.copy(themeMode = mode) } },
                                shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size)
                            ) {
                                Text(mode.name.lowercase().replaceFirstChar { it.uppercase() })
                            }
                        }
                    }
                }
            }

            // 2. Privacy Report (Expanded by default)
            val topDomains = remember(blockedDomains) {
                blockedDomains.entries.sortedByDescending { it.value }.take(4)
            }
            val whitelistCount = remember(prefs.whitelistCsv) {
                prefs.whitelistCsv.split(",").map { it.trim() }.count { it.isNotEmpty() }
            }
            CollapsibleSettingsSection(
                title = "Privacy Report",
                subtitle = "$blockedCount trackers prevented • ${prefs.dohProvider.label}",
                icon = Icons.Rounded.VerifiedUser,
                initiallyExpanded = true,
                tint = Color(0xFF34C759)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("$blockedCount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF34C759))
                            Text("Trackers Blocked", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("$whitelistCount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Allowed Sites", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (topDomains.isNotEmpty()) {
                    Text("Top Blocked Trackers", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    topDomains.forEach { (domain, hits) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(domain, style = MaterialTheme.typography.bodySmall)
                            Text("$hits blocked", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                } else {
                    Text(
                        "No third-party trackers intercepted yet in this session.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    )
                }
                OutlinedButton(
                    onClick = {
                        vm.resetPrivacyReport()
                        Toast.makeText(context, "Privacy Report counters reset", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset Privacy Report")
                }
            }

            // 3. Custom Favorites (Collapsed by default)
            CollapsibleSettingsSection(
                title = "Custom Favorites",
                subtitle = "${prefs.favorites.size} pinned shortcuts on Start Page",
                icon = Icons.Rounded.Star,
                initiallyExpanded = false
            ) {
                prefs.favorites.forEach { fav ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fav.title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(fav.url, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { vm.removeFavorite(fav.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove Favorite")
                        }
                    }
                }
                OutlinedTextField(
                    value = favTitle,
                    onValueChange = { favTitle = it },
                    label = { Text("Site Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = favUrl,
                    onValueChange = { favUrl = it },
                    label = { Text("URL (https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FilledTonalButton(
                    onClick = {
                        if (favUrl.isNotBlank()) {
                            vm.addFavorite(favTitle, favUrl)
                            favTitle = ""
                            favUrl = ""
                            Toast.makeText(context, "Added to Favorites", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Favorite")
                }
            }

            // 4. Chrome Extensions (MV3) (Collapsed by default)
            val activeExtCount = prefs.chromeExtensions.count { it.enabled }
            CollapsibleSettingsSection(
                title = "Chrome Extensions (MV3)",
                subtitle = if (prefs.chromeExtensionsEnabled) "$activeExtCount active • .crx & .zip runtime" else "Disabled",
                icon = Icons.Rounded.Extension,
                initiallyExpanded = false
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable MV3 Extension Runtime", fontWeight = FontWeight.Medium)
                        Text("Load unpacked .zip or signed .crx WebExtensions", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = prefs.chromeExtensionsEnabled,
                        onCheckedChange = { on -> vm.updateSettings { it.copy(chromeExtensionsEnabled = on) } }
                    )
                }

                prefs.chromeExtensions.forEach { ext ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ext.name} (v${ext.version})", fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("MV${ext.manifestVersion} • ${ext.permissionsSummary}", style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = ext.enabled && prefs.chromeExtensionsEnabled,
                            enabled = prefs.chromeExtensionsEnabled,
                            onCheckedChange = { vm.toggleChromeExtension(ext.id) }
                        )
                        if (!ext.id.startsWith("ext_ublock") && !ext.id.startsWith("ext_dark_reader")) {
                            IconButton(onClick = { vm.removeChromeExtension(ext.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove Extension")
                            }
                        }
                    }
                }

                FilledTonalButton(
                    onClick = { crxPickerLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Extension, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Load .crx / .zip Extension")
                }
            }

            // 5. DNS-over-HTTPS (Collapsed by default)
            CollapsibleSettingsSection(
                title = "DNS-over-HTTPS (DoH)",
                subtitle = prefs.dohProvider.label,
                icon = Icons.Rounded.Dns,
                initiallyExpanded = false
            ) {
                DohProvider.entries.forEach { provider ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.updateSettings { it.copy(dohProvider = provider) } }
                    ) {
                        RadioButton(
                            selected = prefs.dohProvider == provider,
                            onClick = { vm.updateSettings { it.copy(dohProvider = provider) } }
                        )
                        Text(provider.label)
                    }
                }
                if (prefs.dohProvider == DohProvider.CUSTOM) {
                    OutlinedTextField(
                        value = prefs.customDohUrl,
                        onValueChange = { url -> vm.updateSettings { it.copy(customDohUrl = url) } },
                        label = { Text("Custom DoH Endpoint") },
                        placeholder = { Text("https://dns.example.com/dns-query") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 6. Content Blocker & Built-in Page Tweaks (Collapsed by default)
            CollapsibleSettingsSection(
                title = "Content Blocker & Page Tweaks",
                subtitle = if (prefs.adblockEnabled) "Active • $whitelistCount allowed sites" else "Adblock off",
                icon = Icons.Rounded.Shield,
                initiallyExpanded = false
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Content Blocker (Adblock)", fontWeight = FontWeight.SemiBold)
                        Text("Block ad domains and trackers", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = prefs.adblockEnabled,
                        onCheckedChange = { on -> vm.updateSettings { it.copy(adblockEnabled = on) } }
                    )
                }
                OutlinedTextField(
                    value = prefs.whitelistCsv,
                    onValueChange = { csv -> vm.updateSettings { it.copy(whitelistCsv = csv) } },
                    label = { Text("Allowed Sites (comma separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Anti-Adblock Bypass", modifier = Modifier.weight(1f))
                    Switch(
                        checked = prefs.antiAdblockBypass,
                        onCheckedChange = { on -> vm.updateSettings { it.copy(antiAdblockBypass = on) } }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Force Dark Web Pages", modifier = Modifier.weight(1f))
                    Switch(
                        checked = prefs.forceDarkWeb,
                        onCheckedChange = { on -> vm.updateSettings { it.copy(forceDarkWeb = on) } }
                    )
                }
            }

            // 7. Multi-Part Downloads + SAF Folder Picker (Collapsed by default)
            CollapsibleSettingsSection(
                title = "Downloads & Segmenting",
                subtitle = "${prefs.downloadSegments} parallel parts • Max ${prefs.maxConcurrentDownloads} active",
                icon = Icons.Rounded.Download,
                initiallyExpanded = false
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Save Directory", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = if (prefs.downloadTreeUri.isBlank()) "Default (/storage/emulated/0/Download)"
                            else Uri.parse(prefs.downloadTreeUri).lastPathSegment ?: prefs.downloadTreeUri,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    FilledTonalButton(onClick = { folderPickerLauncher.launch(null) }) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Browse")
                    }
                }

                Text("File Segmenting: ${prefs.downloadSegments} parallel parts")
                Slider(
                    value = prefs.downloadSegments.toFloat(),
                    onValueChange = { v -> vm.updateSettings { it.copy(downloadSegments = v.toInt()) } },
                    valueRange = 1f..32f,
                    steps = 30
                )

                Text("Maximum Simultaneous Downloads: ${prefs.maxConcurrentDownloads}")
                Slider(
                    value = prefs.maxConcurrentDownloads.toFloat(),
                    onValueChange = { v -> vm.updateSettings { it.copy(maxConcurrentDownloads = v.toInt()) } },
                    valueRange = 1f..10f,
                    steps = 8
                )
                Text(
                    "Additional downloads beyond ${prefs.maxConcurrentDownloads} are automatically queued.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                )
            }

            // 8. Misc (Expanded by default with extra browser utilities)
            CollapsibleSettingsSection(
                title = "Misc",
                subtitle = "Search engine, cookies, media capture & backup",
                icon = Icons.Rounded.Tune,
                initiallyExpanded = true
            ) {
                Text("Default Search Engine", style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SearchEngine.entries.forEachIndexed { idx, engine ->
                        SegmentedButton(
                            selected = prefs.searchEngine == engine,
                            onClick = { vm.updateSettings { it.copy(searchEngine = engine) } },
                            shape = SegmentedButtonDefaults.itemShape(idx, SearchEngine.entries.size)
                        ) {
                            Text(
                                engine.label.substringBefore(" "),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                HorizontalDivider()

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Capture Video/Audio", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Detects streaming video or audio on web pages and shows a floating download pill.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = prefs.autoCaptureMedia,
                        onCheckedChange = { on -> vm.updateSettings { it.copy(autoCaptureMedia = on) } }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Block Cross-Site Cookies", fontWeight = FontWeight.SemiBold)
                        Text("Prevent third-party tracking cookies in WebView", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = prefs.blockThirdPartyCookies,
                        onCheckedChange = { on -> vm.updateSettings { it.copy(blockThirdPartyCookies = on) } }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Clear History on Exit", fontWeight = FontWeight.SemiBold)
                        Text("Automatically wipe visited history when closing app", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = prefs.clearHistoryOnExit,
                        onCheckedChange = { on -> vm.updateSettings { it.copy(clearHistoryOnExit = on) } }
                    )
                }

                OutlinedButton(
                    onClick = {
                        vm.clearBrowsingData()
                        Toast.makeText(context, "History, cookies & site cache cleared", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Clear History & Cookies Now")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("safari_glass_profile.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Import JSON")
                    }
                }
            }

            // 9. Hidden Developer Mode (Unlocked via 7 taps on Build Footer)
            if (prefs.devModeUnlocked) {
                CollapsibleSettingsSection(
                    title = "Developer Options",
                    subtitle = "${prefs.userScripts.size} custom UserScripts (.js)",
                    icon = Icons.Rounded.Code,
                    initiallyExpanded = true
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Custom UserScripts (.js) injection engine", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            buildTapCount = 0
                            vm.setDevModeUnlocked(false)
                            Toast.makeText(context, "Developer Mode hidden", Toast.LENGTH_SHORT).show()
                        }) {
                            Text("Hide")
                        }
                    }

                    HorizontalDivider()
                    prefs.userScripts.forEach { sc ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sc.name, fontWeight = FontWeight.Medium)
                                Text("@match ${sc.matchPattern}", style = MaterialTheme.typography.labelSmall)
                            }
                            Switch(checked = sc.enabled, onCheckedChange = { vm.toggleCustomScript(sc.id) })
                            IconButton(onClick = { vm.deleteCustomScript(sc.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete Script")
                            }
                        }
                    }
                    OutlinedTextField(
                        value = scriptName,
                        onValueChange = { scriptName = it },
                        label = { Text("Script Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = scriptMatch,
                        onValueChange = { scriptMatch = it },
                        label = { Text("Domain Match (* or example.com)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = scriptCode,
                        onValueChange = { scriptCode = it },
                        label = { Text("JavaScript Code") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    FilledTonalButton(
                        onClick = {
                            vm.addCustomScript(scriptName, scriptMatch, scriptCode)
                            scriptName = ""
                            scriptCode = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add UserScript")
                    }
                }
            }

            // Build Version Footer (7-tap easter egg to reveal Developer Mode)
            Text(
                text = "Safari Glass v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (!prefs.devModeUnlocked) {
                            buildTapCount++
                            val left = 7 - buildTapCount
                            if (left <= 0) {
                                buildTapCount = 0
                                vm.setDevModeUnlocked(true)
                                Toast.makeText(context, "Developer Mode unlocked!", Toast.LENGTH_SHORT).show()
                            } else if (left <= 4) {
                                Toast.makeText(context, "Tap $left more times for Developer Mode", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    .padding(vertical = 8.dp)
            )

            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsSheet(vm: BrowserViewModel, onDismiss: () -> Unit) {
    val tasks by MultiPartDownloadEngine.tasks.collectAsState()

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f), contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Multi-Part Transfers", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (tasks.isEmpty()) {
                Text("No active or queued downloads.", style = MaterialTheme.typography.bodyMedium)
            } else {
                tasks.forEach { task ->
                    GlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(task.fileName, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text("${task.status.name} • ${task.segments} segments", style = MaterialTheme.typography.labelSmall)
                                }
                                if (task.status == DownloadStatus.COMPLETED) {
                                    IconButton(onClick = {
                                        vm.shareFileOrUrl(task.savedUriString ?: task.url, task.fileName)
                                    }) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Send via Ngirim")
                                    }
                                } else if (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.QUEUED) {
                                    IconButton(onClick = { vm.pauseDownload(task.id) }) {
                                        Icon(Icons.Rounded.Pause, contentDescription = "Pause")
                                    }
                                } else if (task.status == DownloadStatus.PAUSED || task.status == DownloadStatus.FAILED) {
                                    IconButton(onClick = { vm.resumeDownload(task.id) }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume")
                                    }
                                }
                                if (task.status != DownloadStatus.COMPLETED) {
                                    IconButton(onClick = { MultiPartDownloadEngine.cancel(task.id) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Cancel")
                                    }
                                }
                            }
                            LinearProgressIndicator(
                                progress = { task.progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                task.segmentProgress.forEach { seg ->
                                    LinearProgressIndicator(
                                        progress = { seg },
                                        modifier = Modifier.weight(1f).height(4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
