package com.udyneos.safari.engine

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.udyneos.safari.data.ChromeExtensionItem
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.zip.ZipInputStream

object ChromeExtensionLoader {
    fun loadFromUri(context: Context, uri: Uri): Result<ChromeExtensionItem> = runCatching {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to read selected extension package")

        val zipBytes = stripCrxHeaderIfNeeded(rawBytes)
        val entries = mutableMapOf<String, ByteArray>()

        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val cleanName = entry.name.replace('\\', '/').removePrefix("./").removePrefix("/")
                    entries[cleanName] = zis.readBytes()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        // Support both root manifest.json and single top-level folder zip archives
        val manifestKey = entries.keys.firstOrNull { it.equals("manifest.json", ignoreCase = true) }
            ?: entries.keys.filter { it.endsWith("/manifest.json", ignoreCase = true) }
                .minByOrNull { it.length }
            ?: error("manifest.json not found inside extension archive")

        val rootPrefix = manifestKey.substringBeforeLast("manifest.json", "")
        val manifestRaw = entries[manifestKey]?.toString(Charsets.UTF_8)
            ?: error("Unable to decode manifest.json")
        val manifest = JSONObject(manifestRaw)

        val fallbackName = DocumentFile.fromSingleUri(context, uri)?.name
            ?.substringBeforeLast(".")
            ?: "Chrome Extension"

        val extName = resolveLocalizedName(manifest.optString("name", fallbackName), entries, rootPrefix)
        val version = manifest.optString("version", "1.0.0")
        val manifestVersion = manifest.optInt("manifest_version", 3)

        val permsList = mutableListOf<String>()
        manifest.optJSONArray("permissions")?.let { arr ->
            for (i in 0 until arr.length()) permsList.add(arr.optString(i))
        }
        val permSummary = if (permsList.isEmpty()) "activeTab, scripting" else permsList.take(3).joinToString(", ")

        var matchPattern = "*"
        val jsBuilder = StringBuilder()
        manifest.optJSONArray("content_scripts")?.let { csArr ->
            for (i in 0 until csArr.length()) {
                val csObj = csArr.optJSONObject(i) ?: continue
                val matches = csObj.optJSONArray("matches")
                if (matches != null && matches.length() > 0 && matchPattern == "*") {
                    val firstMatch = matches.optString(0)
                    matchPattern = extractHostPattern(firstMatch)
                }
                val jsFiles = csObj.optJSONArray("js") ?: continue
                for (j in 0 until jsFiles.length()) {
                    val relPath = jsFiles.optString(j).removePrefix("./").removePrefix("/")
                    val codeBytes = entries["$rootPrefix$relPath"] ?: entries[relPath]
                    val code = codeBytes?.toString(Charsets.UTF_8)
                    if (!code.isNullOrBlank()) {
                        jsBuilder.append("\ntry {\n// [$extName: $relPath]\n")
                            .append(code)
                            .append("\n} catch(e) { console.warn('MV3 Ext Error:', e); }\n")
                    }
                }
            }
        }

        ChromeExtensionItem(
            id = "ext_${UUID.randomUUID()}",
            name = extName,
            version = version,
            manifestVersion = manifestVersion,
            permissionsSummary = permSummary,
            matchPattern = matchPattern,
            contentScriptJs = jsBuilder.toString(),
            enabled = true
        )
    }

    fun buildChromePolyfillJs(extensions: List<ChromeExtensionItem>, host: String): String {
        val activeExts = extensions.filter {
            it.enabled && (it.matchPattern == "*" || host.contains(it.matchPattern, ignoreCase = true))
        }
        if (activeExts.isEmpty()) return ""

        val polyfill = """
            (function() {
                if (!window.chrome) window.chrome = {};
                if (!window.chrome.runtime) {
                    window.chrome.runtime = {
                        id: 'safari-mv3-bridge',
                        getURL: function(p) { return p; },
                        sendMessage: function(_, cb) { if (typeof cb === 'function') cb({}); }
                    };
                }
                if (!window.chrome.storage) {
                    window.chrome.storage = {
                        local: {
                            get: function(k, cb) { if (typeof cb === 'function') cb({}); },
                            set: function(v, cb) { if (typeof cb === 'function') cb(); }
                        }
                    };
                }
            })();
        """.trimIndent()

        val scripts = activeExts.mapNotNull { ext ->
            if (ext.id == "ext_dark_reader" && ext.contentScriptJs.isBlank()) {
                UserScriptBank.FORCE_DARK_JS
            } else {
                ext.contentScriptJs.takeIf { it.isNotBlank() }
            }
        }.joinToString("\n")

        return if (scripts.isBlank()) polyfill else "$polyfill\n$scripts"
    }

    private fun stripCrxHeaderIfNeeded(data: ByteArray): ByteArray {
        if (data.size < 16 || data[0] != 0x43.toByte() || data[1] != 0x72.toByte() ||
            data[2] != 0x32.toByte() || data[3] != 0x34.toByte()
        ) {
            return data
        }
        val buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        val version = buf.getInt(4)
        val zipOffset = when (version) {
            2 -> {
                val pubKeyLen = buf.getInt(8)
                val sigLen = buf.getInt(12)
                16 + pubKeyLen + sigLen
            }
            3 -> {
                val headerSize = buf.getInt(8)
                12 + headerSize
            }
            else -> 0
        }
        return if (zipOffset in 1 until data.size) data.copyOfRange(zipOffset, data.size) else data
    }

    private fun resolveLocalizedName(rawName: String, entries: Map<String, ByteArray>, rootPrefix: String): String {
        if (!rawName.startsWith("__MSG_") || !rawName.endsWith("__")) return rawName
        val key = rawName.removePrefix("__MSG_").removeSuffix("__")
        val msgBytes = entries["${rootPrefix}_locales/en/messages.json"]
            ?: entries["${rootPrefix}_locales/en_US/messages.json"]
            ?: entries["_locales/en/messages.json"]
            ?: entries["_locales/en_US/messages.json"]
            ?: return key
        return runCatching {
            JSONObject(msgBytes.toString(Charsets.UTF_8)).getJSONObject(key).getString("message")
        }.getOrDefault(key)
    }

    private fun extractHostPattern(matchUrl: String): String {
        if (matchUrl == "<all_urls>" || matchUrl.contains("*://*/*")) return "*"
        val afterScheme = matchUrl.substringAfter("://", matchUrl)
        val hostPart = afterScheme.substringBefore("/").removePrefix("*.")
        return if (hostPart == "*" || hostPart.isBlank()) "*" else hostPart
    }
}
