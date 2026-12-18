package com.example.domain

import com.example.data.model.MediaMetadata
import com.example.data.model.ParsedTorrent
import com.example.data.model.SourceKind
import com.example.data.model.StreamFileItem
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

object TorrentParser {

    private val VIDEO_EXTENSIONS = setOf(
        "mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "m4v", "ts", "m2ts", "mpg", "mpeg", "ogv"
    )

    private val HEX_HASH_REGEX = Regex("^[a-fA-F0-9]{40}$")
    private val BASE32_HASH_REGEX = Regex("^[A-Za-z2-7]{32}$")
    private val MAGNET_BTIH_REGEX = Regex("xt=urn:btih:([A-Za-z0-9]+)", RegexOption.IGNORE_CASE)
    private val EMBEDDED_MAGNET_REGEX = Regex("magnet:\\?[^\\s\"'<>]+", RegexOption.IGNORE_CASE)
    private val EMBEDDED_HEX_HASH_REGEX = Regex("\\b([a-fA-F0-9]{40})\\b")

    private val DEFAULT_PUBLIC_TRACKERS = listOf(
        "udp://tracker.opentrackr.org:1337/announce",
        "udp://open.stealth.si:80/announce",
        "udp://tracker.torrent.eu.org:451/announce",
        "udp://tracker.dler.org:6969/announce",
        "udp://exodus.desync.com:6969/announce"
    )

    // Legal Creative Commons sample links (Blender Foundation Open Movies) for optional instant testing
    data class SampleItem(
        val label: String,
        val subtitle: String,
        val value: String
    )

    val LEGAL_SAMPLES = listOf(
        SampleItem(
            label = "Big Buck Bunny (CC)",
            subtitle = "Magnet oficial Blender Foundation",
            value = "magnet:?xt=urn:btih:dd8255ecdc7ca55fb0bbf81323d87062db1f6d1c&dn=Big+Buck+Bunny+1080p+H264+AAC&tr=udp%3A%2F%2Fexplodie.org%3A6969&tr=udp%3A%2F%2Ftracker.coppersurfer.tk%3A6969&tr=udp%3A%2F%2Ftracker.opentrackr.org%3A1337%2Fannounce"
        ),
        SampleItem(
            label = "Sintel (CC)",
            subtitle = "Magnet Blender Open Movie",
            value = "magnet:?xt=urn:btih:08ada5a7a6183aae1e09d831df6748d566095a10&dn=Sintel.2010.1080p.WEB-DL.x264.AAC&tr=udp%3A%2F%2Ftracker.opentrackr.org%3A1337%2Fannounce&tr=udp%3A%2F%2Fopen.stealth.si%3A80%2Fannounce"
        ),
        SampleItem(
            label = "Big Buck Bunny HTTPS",
            subtitle = "Enlace directo MP4 de prueba",
            value = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
        )
    )

    fun parseTextInput(raw: String): ParsedTorrent {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return ParsedTorrent(
                rawInput = raw,
                kind = SourceKind.UNKNOWN,
                isValid = false,
                errorReason = "Campo vacío"
            )
        }

        // Check if text contains an embedded magnet link (useful for shares/search snippets)
        val embeddedMagnet = EMBEDDED_MAGNET_REGEX.find(trimmed)?.value
        if (embeddedMagnet != null) {
            return parseMagnet(embeddedMagnet, raw)
        }

        // Direct HTTP/HTTPS URL
        if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return parseHttpUrl(trimmed)
        }

        // Plain InfoHash (40 hex or 32 base32)
        if (HEX_HASH_REGEX.matches(trimmed)) {
            val hash = trimmed.lowercase(Locale.ROOT)
            return buildFromHash(hash, raw, SourceKind.INFO_HASH)
        }
        if (BASE32_HASH_REGEX.matches(trimmed)) {
            val hash = base32ToHex(trimmed)
            if (hash != null) {
                return buildFromHash(hash, raw, SourceKind.INFO_HASH)
            }
        }

        // Embedded 40-char hex hash inside pasted text
        val embeddedHash = EMBEDDED_HEX_HASH_REGEX.find(trimmed)?.groupValues?.get(1)
        if (embeddedHash != null) {
            val hash = embeddedHash.lowercase(Locale.ROOT)
            val fallbackName = trimmed.replace(embeddedHash, "").trim(' ', '-', ':', '|', '\n', '\r')
            return buildFromHash(hash, raw, SourceKind.INFO_HASH, fallbackName)
        }

        return ParsedTorrent(
            rawInput = raw,
            kind = SourceKind.UNKNOWN,
            isValid = false,
            errorReason = "No se detectó magnet:, hash btih ni URL HTTP(S) válida"
        )
    }

    private fun parseMagnet(magnetUri: String, originalRaw: String): ParsedTorrent {
        val btihMatch = MAGNET_BTIH_REGEX.find(magnetUri)?.groupValues?.get(1)
            ?: return ParsedTorrent(
                rawInput = originalRaw,
                kind = SourceKind.MAGNET,
                isValid = false,
                errorReason = "El enlace magnet no contiene un hash urn:btih válido"
            )

        val hexHash = when {
            HEX_HASH_REGEX.matches(btihMatch) -> btihMatch.lowercase(Locale.ROOT)
            BASE32_HASH_REGEX.matches(btihMatch) -> base32ToHex(btihMatch)
            else -> null
        } ?: return ParsedTorrent(
            rawInput = originalRaw,
            kind = SourceKind.MAGNET,
            isValid = false,
            errorReason = "Formato de hash btih no reconocido (${btihMatch.length} caracteres)"
        )

        val query = magnetUri.substringAfter('?', "")
        val params = query.split('&').mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) null
            else part.substring(0, idx).lowercase(Locale.ROOT) to decodeUrl(part.substring(idx + 1))
        }

        val displayName = params.firstOrNull { it.first == "dn" }?.second?.trim().orEmpty()
            .ifEmpty { "Torrent ${hexHash.take(8).uppercase(Locale.ROOT)}" }
        val trackers = params.filter { it.first == "tr" }
            .map { it.second.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val lengthBytes = params.firstOrNull { it.first == "xl" }?.second?.toLongOrNull() ?: 0L

        val metadata = extractMetadata(displayName)
        val canonicalMagnet = buildCanonicalMagnet(hexHash, displayName, trackers)

        return ParsedTorrent(
            rawInput = originalRaw,
            kind = SourceKind.MAGNET,
            infoHash = hexHash,
            displayName = displayName,
            trackers = trackers,
            files = emptyList(),
            totalSizeBytes = lengthBytes,
            canonicalMagnet = canonicalMagnet,
            metadata = metadata,
            isValid = true
        )
    }

    private fun parseHttpUrl(url: String): ParsedTorrent {
        val cleanPath = url.substringBefore('?').substringBefore('#')
        val isTorrentUrl = cleanPath.endsWith(".torrent", ignoreCase = true)
        val rawFileName = decodeUrl(cleanPath.substringAfterLast('/', ""))
            .ifBlank { url.substringAfter("://").substringBefore('/') }
        val metadata = extractMetadata(rawFileName)

        return ParsedTorrent(
            rawInput = url,
            kind = if (isTorrentUrl) SourceKind.TORRENT_URL else SourceKind.DIRECT_URL,
            displayName = rawFileName,
            directHttpUrl = if (isTorrentUrl) "" else url,
            files = if (isTorrentUrl) emptyList() else listOf(
                StreamFileItem(
                    id = "0",
                    name = rawFileName,
                    sizeBytes = 0L,
                    directUrl = url,
                    isVideo = isVideoFileName(rawFileName) || true,
                    qualityTag = metadata.resolution.orEmpty()
                )
            ),
            metadata = metadata,
            isValid = true
        )
    }

    private fun buildFromHash(
        hash: String,
        raw: String,
        kind: SourceKind,
        optionalName: String = ""
    ): ParsedTorrent {
        val name = optionalName.ifBlank { "Stream ${hash.take(8).uppercase(Locale.ROOT)}" }
        val canonicalMagnet = buildCanonicalMagnet(hash, name, DEFAULT_PUBLIC_TRACKERS)
        return ParsedTorrent(
            rawInput = raw,
            kind = kind,
            infoHash = hash,
            displayName = name,
            trackers = DEFAULT_PUBLIC_TRACKERS,
            canonicalMagnet = canonicalMagnet,
            metadata = extractMetadata(name),
            isValid = true
        )
    }

    fun buildCanonicalMagnet(hash: String, displayName: String, trackers: List<String>): String {
        val sb = StringBuilder("magnet:?xt=urn:btih:${hash.lowercase(Locale.ROOT)}")
        if (displayName.isNotBlank()) {
            sb.append("&dn=").append(encodeUrl(displayName))
        }
        val activeTrackers = if (trackers.isNotEmpty()) trackers else DEFAULT_PUBLIC_TRACKERS
        activeTrackers.take(12).forEach { tracker ->
            sb.append("&tr=").append(encodeUrl(tracker))
        }
        return sb.toString()
    }

    /**
     * Real Bencode parser for `.torrent` binary files.
     * Computes exact SHA-1 of the raw `info` dictionary byte slice.
     */
    @Suppress("UNCHECKED_CAST")
    fun parseTorrentBytes(bytes: ByteArray, fallbackFileName: String = "archivo.torrent"): ParsedTorrent {
        return try {
            val decoder = BencodeDecoder(bytes)
            val root = decoder.decode() as? Map<String, Any>
                ?: return ParsedTorrent(
                    rawInput = fallbackFileName,
                    kind = SourceKind.TORRENT_FILE,
                    isValid = false,
                    errorReason = "El archivo .torrent no tiene un diccionario raíz válido"
                )

            val infoBytes = decoder.infoDictBytes
                ?: return ParsedTorrent(
                    rawInput = fallbackFileName,
                    kind = SourceKind.TORRENT_FILE,
                    isValid = false,
                    errorReason = "No se encontró el diccionario 'info' dentro del .torrent"
                )

            val infoHash = sha1Hex(infoBytes)
            val info = root["info"] as? Map<String, Any> ?: emptyMap()
            val name = (info["name.utf-8"] as? ByteArray)?.toString(StandardCharsets.UTF_8)
                ?: (info["name"] as? ByteArray)?.toString(StandardCharsets.UTF_8)
                ?: fallbackFileName.removeSuffix(".torrent")

            val trackers = linkedSetOf<String>()
            (root["announce"] as? ByteArray)?.toString(StandardCharsets.UTF_8)
                ?.takeIf { it.isNotBlank() }?.let { trackers.add(it) }
            val announceList = root["announce-list"] as? List<*>
            announceList?.forEach { tier ->
                (tier as? List<*>)?.forEach { entry ->
                    (entry as? ByteArray)?.toString(StandardCharsets.UTF_8)
                        ?.takeIf { it.isNotBlank() }?.let { trackers.add(it) }
                }
            }

            val parsedFiles = mutableListOf<StreamFileItem>()
            var totalSize = 0L

            val multiFiles = info["files"] as? List<*>
            if (multiFiles != null && multiFiles.isNotEmpty()) {
                multiFiles.forEachIndexed { idx, entry ->
                    val dict = entry as? Map<String, Any> ?: return@forEachIndexed
                    val length = (dict["length"] as? Long) ?: 0L
                    val pathList = (dict["path.utf-8"] as? List<*>) ?: (dict["path"] as? List<*>)
                    val path = pathList?.mapNotNull { segment ->
                        (segment as? ByteArray)?.toString(StandardCharsets.UTF_8)
                    }?.joinToString("/") ?: "archivo_$idx"
                    val fileName = path.substringAfterLast('/')
                    val meta = extractMetadata(fileName)
                    totalSize += length
                    parsedFiles.add(
                        StreamFileItem(
                            id = (idx + 1).toString(),
                            name = path,
                            sizeBytes = length,
                            isVideo = isVideoFileName(fileName),
                            qualityTag = meta.resolution.orEmpty()
                        )
                    )
                }
            } else {
                val length = (info["length"] as? Long) ?: 0L
                totalSize = length
                val meta = extractMetadata(name)
                parsedFiles.add(
                    StreamFileItem(
                        id = "1",
                        name = name,
                        sizeBytes = length,
                        isVideo = isVideoFileName(name),
                        qualityTag = meta.resolution.orEmpty()
                    )
                )
            }

            val sortedFiles = parsedFiles.sortedWith(
                compareByDescending<StreamFileItem> { it.isVideo }
                    .thenByDescending { it.sizeBytes }
            )
            val trackerList = trackers.toList()
            val canonicalMagnet = buildCanonicalMagnet(infoHash, name, trackerList)

            ParsedTorrent(
                rawInput = fallbackFileName,
                kind = SourceKind.TORRENT_FILE,
                infoHash = infoHash,
                displayName = name,
                trackers = trackerList,
                files = sortedFiles,
                totalSizeBytes = totalSize,
                canonicalMagnet = canonicalMagnet,
                metadata = extractMetadata(name),
                isValid = true
            )
        } catch (e: Exception) {
            ParsedTorrent(
                rawInput = fallbackFileName,
                kind = SourceKind.TORRENT_FILE,
                isValid = false,
                errorReason = "Error al decodificar .torrent: ${e.message ?: "formato inválido"}"
            )
        }
    }

    fun isVideoFileName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return ext in VIDEO_EXTENSIONS
    }

    fun extractMetadata(rawName: String): MediaMetadata {
        val normalized = rawName
            .replace('.', ' ')
            .replace('_', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()

        val resolution = when {
            Regex("\\b(2160p|4k|uhd)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "4K"
            Regex("\\b1080p\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "1080p"
            Regex("\\b720p\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "720p"
            Regex("\\b480p\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "480p"
            else -> null
        }

        val hdr = when {
            Regex("\\b(dv|dovi|dolby\\s*vision)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "Dolby Vision"
            Regex("\\bhdr10\\+\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "HDR10+"
            Regex("\\bhdr\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "HDR"
            else -> null
        }

        val source = when {
            Regex("\\bremux\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "REMUX"
            Regex("\\b(bluray|bdrip|brrip)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "BluRay"
            Regex("\\b(web-dl|webdl)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "WEB-DL"
            Regex("\\bwebrip\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "WEBRip"
            Regex("\\bhdtv\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "HDTV"
            else -> null
        }

        val codec = when {
            Regex("\\b(x265|h265|hevc)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "HEVC"
            Regex("\\bav1\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "AV1"
            Regex("\\b(x264|h264|avc)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "H.264"
            else -> null
        }

        val audio = when {
            Regex("\\batmos\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "Atmos"
            Regex("\\btruehd\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "TrueHD"
            Regex("\\b(dts-hd|dts)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "DTS"
            Regex("\\b(eac3|ddp|dd\\+)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "DD+"
            Regex("\\b(ac3|dd5|5 1)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "5.1"
            Regex("\\baac\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "AAC"
            else -> null
        }

        val languages = mutableListOf<String>()
        if (Regex("\\b(castellano|espa[nñ]ol\\s*esp|spa|esp)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized)) {
            languages.add("Español")
        }
        if (Regex("\\b(latino|lat)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized)) {
            languages.add("Latino")
        }
        if (Regex("\\bdual\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized)) {
            languages.add("Dual")
        }
        if (Regex("\\bmulti\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized)) {
            languages.add("Multi")
        }
        if (Regex("\\b(eng|english)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized)) {
            languages.add("ENG")
        }
        if (Regex("\\b(vose|sub|subs)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized)) {
            languages.add("Subs")
        }

        val year = Regex("\\b(19[5-9]\\d|20[0-3]\\d)\\b").find(normalized)?.value
        val episodeTag = Regex("\\b(S\\d{1,2}E\\d{1,2}|S\\d{1,2})\\b", RegexOption.IGNORE_CASE)
            .find(normalized)?.value?.uppercase(Locale.ROOT)

        // Clean title by cutting before technical tags or year
        val cutRegex = Regex(
            "\\s+(?:19[5-9]\\d|20[0-3]\\d|2160p|4k|uhd|1080p|720p|480p|web-dl|webdl|webrip|bluray|bdrip|remux|hdtv|x264|x265|hevc|av1|h264|h265)\\b",
            RegexOption.IGNORE_CASE
        )
        val rawTitlePart = cutRegex.find(normalized)?.let { normalized.substring(0, it.range.first) } ?: normalized
        val cleanTitle = rawTitlePart
            .removeSuffix(".mp4")
            .removeSuffix(".mkv")
            .removeSuffix(".avi")
            .trim(' ', '-', '[', ']', '(', ')')
            .ifBlank { normalized.take(60) }

        return MediaMetadata(
            cleanTitle = cleanTitle,
            resolution = resolution,
            source = source,
            codec = codec,
            hdr = hdr,
            audio = audio,
            languages = languages.distinct(),
            year = year,
            episodeTag = episodeTag
        )
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    private fun sha1Hex(data: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(data)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun base32ToHex(base32: String): String? {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val clean = base32.uppercase(Locale.ROOT).trimEnd('=')
        val bits = StringBuilder(clean.length * 5)
        for (ch in clean) {
            val idx = alphabet.indexOf(ch)
            if (idx < 0) return null
            bits.append(idx.toString(2).padStart(5, '0'))
        }
        val byteCount = bits.length / 8
        val bytes = ByteArray(byteCount)
        for (i in 0 until byteCount) {
            bytes[i] = bits.substring(i * 8, i * 8 + 8).toInt(2).toByte()
        }
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun decodeUrl(value: String): String = try {
        URLDecoder.decode(value, "UTF-8")
    } catch (_: Exception) {
        value
    }

    private fun encodeUrl(value: String): String = try {
        URLEncoder.encode(value, "UTF-8")
    } catch (_: Exception) {
        value
    }

    private class BencodeDecoder(private val data: ByteArray) {
        private var pos = 0
        var infoDictBytes: ByteArray? = null
            private set

        fun decode(): Any {
            if (pos >= data.size) throw IllegalArgumentException("Fin inesperado de archivo")
            return when (val ch = data[pos].toInt().toChar()) {
                'i' -> decodeInt()
                'l' -> decodeList()
                'd' -> decodeDict(isRoot = (pos == 0))
                in '0'..'9' -> decodeBytes()
                else -> throw IllegalArgumentException("Token Bencode inválido '$ch' en $pos")
            }
        }

        private fun decodeInt(): Long {
            pos++ // skip 'i'
            val end = indexOf('e'.code.toByte())
            val numStr = String(data, pos, end - pos, StandardCharsets.US_ASCII)
            pos = end + 1
            return numStr.toLong()
        }

        private fun decodeBytes(): ByteArray {
            val colon = indexOf(':'.code.toByte())
            val lenStr = String(data, pos, colon - pos, StandardCharsets.US_ASCII)
            val len = lenStr.toInt()
            pos = colon + 1
            if (len < 0 || pos + len > data.size) {
                throw IllegalArgumentException("Longitud Bencode fuera de rango: $len")
            }
            val result = data.copyOfRange(pos, pos + len)
            pos += len
            return result
        }

        private fun decodeList(): List<Any> {
            pos++ // skip 'l'
            val list = mutableListOf<Any>()
            while (pos < data.size && data[pos] != 'e'.code.toByte()) {
                list.add(decode())
            }
            if (pos >= data.size) throw IllegalArgumentException("Lista sin cierre 'e'")
            pos++ // skip 'e'
            return list
        }

        private fun decodeDict(isRoot: Boolean): Map<String, Any> {
            pos++ // skip 'd'
            val map = linkedMapOf<String, Any>()
            while (pos < data.size && data[pos] != 'e'.code.toByte()) {
                val key = String(decodeBytes(), StandardCharsets.UTF_8)
                val valueStart = pos
                val value = decode()
                val valueEnd = pos
                if (isRoot && key == "info") {
                    infoDictBytes = data.copyOfRange(valueStart, valueEnd)
                }
                map[key] = value
            }
            if (pos >= data.size) throw IllegalArgumentException("Diccionario sin cierre 'e'")
            pos++ // skip 'e'
            return map
        }

        private fun indexOf(target: Byte): Int {
            var i = pos
            while (i < data.size) {
                if (data[i] == target) return i
                i++
            }
            throw IllegalArgumentException("Carácter esperado no encontrado")
        }
    }
}
