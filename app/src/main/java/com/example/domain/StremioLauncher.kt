package com.example.domain

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.example.data.model.StreamFileItem
import org.json.JSONArray
import org.json.JSONObject

object StremioLauncher {

    const val STREMIO_PACKAGE = "com.stremio.one"

    fun isStremioInstalled(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    STREMIO_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(STREMIO_PACKAGE, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    /**
     * Builds a Stremio-compatible deep link URI.
     * - For direct HTTP/HTTPS URLs: Stremio can play them directly via video intent.
     * - For magnet / infoHash: `stremio:///detail/other/{hash}` or direct magnet handoff.
     */
    fun buildStremioDeepLink(infoHash: String, directUrl: String, canonicalMagnet: String): String {
        return when {
            canonicalMagnet.isNotBlank() -> {
                if (infoHash.isNotBlank()) "stremio:///detail/other/${infoHash.lowercase()}"
                else canonicalMagnet
            }
            directUrl.startsWith("http", ignoreCase = true) -> directUrl
            infoHash.isNotBlank() -> "stremio:///detail/other/${infoHash.lowercase()}"
            else -> ""
        }
    }

    /**
     * Launches a stream URL directly in Stremio (preferred) or falls back to a video chooser.
     * Returns true if an activity was successfully started.
     */
    fun openInStremio(
        context: Context,
        streamUrl: String,
        title: String,
        preferStremio: Boolean = true,
        isDirectHttp: Boolean = streamUrl.startsWith("http", ignoreCase = true)
    ): Boolean {
        val uri = Uri.parse(streamUrl)

        // 1. Try launching Stremio directly if requested and installed
        if (preferStremio && isStremioInstalled(context)) {
            val stremioIntent = Intent(Intent.ACTION_VIEW).apply {
                if (isDirectHttp) {
                    setDataAndType(uri, "video/*")
                } else {
                    data = uri
                }
                setPackage(STREMIO_PACKAGE)
                putExtra("title", title)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(stremioIntent)
                return true
            } catch (_: ActivityNotFoundException) {
                // Fall through to generic handler
            } catch (_: Exception) {
                // Fall through
            }
        }

        // 2. Fallback: open with system/chooser intent (video/* for HTTP, plain VIEW for magnet/stremio)
        return openInExternalPlayer(context, streamUrl, title, isDirectHttp)
    }

    fun openInExternalPlayer(
        context: Context,
        streamUrl: String,
        title: String,
        isDirectHttp: Boolean = streamUrl.startsWith("http", ignoreCase = true)
    ): Boolean {
        val uri = Uri.parse(streamUrl)
        val baseIntent = Intent(Intent.ACTION_VIEW).apply {
            if (isDirectHttp) {
                setDataAndType(uri, "video/*")
            } else {
                data = uri
            }
            putExtra("title", title)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(baseIntent, title.ifBlank { "Abrir stream" }).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun readFromClipboard(context: Context): String? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    fun shareText(context: Context, title: String, text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "Compartir enlace").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(chooser)
        } catch (_: Exception) {
            // No share target
        }
    }

    /**
     * Generates a valid Stremio Addon Stream JSON object for immediate reuse or testing.
     */
    fun buildStremioStreamJson(
        title: String,
        providerLabel: String,
        infoHash: String,
        directUrl: String,
        qualityBadges: List<String>,
        files: List<StreamFileItem>
    ): String {
        val root = JSONObject()
        val streams = JSONArray()
        val badgeText = if (qualityBadges.isNotEmpty()) qualityBadges.joinToString(" · ") else "Directo"

        val playableFiles = files.filter { it.directUrl.isNotBlank() }
        if (playableFiles.isNotEmpty()) {
            playableFiles.forEachIndexed { idx, file ->
                val obj = JSONObject()
                obj.put("name", "$providerLabel\n$badgeText")
                obj.put(
                    "title",
                    buildString {
                        append(file.name.substringAfterLast('/'))
                        if (file.sizeBytes > 0L) {
                            append("\n💾 ${TorrentParser.formatBytes(file.sizeBytes)}")
                        }
                    }
                )
                obj.put("url", file.directUrl)
                val behaviorHints = JSONObject()
                behaviorHints.put("bingeGroup", "torstream-${infoHash.ifBlank { idx.toString() }}")
                behaviorHints.put("notWebReady", file.name.endsWith(".mkv", ignoreCase = true))
                obj.put("behaviorHints", behaviorHints)
                streams.put(obj)
            }
        } else {
            val obj = JSONObject()
            obj.put("name", "$providerLabel\n$badgeText")
            obj.put("title", title)
            if (directUrl.startsWith("http", ignoreCase = true)) {
                obj.put("url", directUrl)
            } else if (infoHash.isNotBlank()) {
                obj.put("infoHash", infoHash.lowercase())
            }
            streams.put(obj)
        }

        root.put("streams", streams)
        return root.toString(2)
    }

    /**
     * Generates an #EXTM3U playlist containing all direct stream URLs.
     */
    fun buildM3uPlaylist(
        title: String,
        directUrl: String,
        files: List<StreamFileItem>
    ): String {
        val sb = StringBuilder("#EXTM3U\n")
        val playable = files.filter { it.directUrl.startsWith("http", ignoreCase = true) }
        if (playable.isNotEmpty()) {
            playable.forEach { file ->
                val name = file.name.substringAfterLast('/').replace(',', ' ')
                sb.append("#EXTINF:-1,$name\n")
                sb.append("${file.directUrl}\n")
            }
        } else if (directUrl.isNotBlank()) {
            sb.append("#EXTINF:-1,${title.replace(',', ' ')}\n")
            sb.append("$directUrl\n")
        }
        return sb.toString().trim()
    }
}
