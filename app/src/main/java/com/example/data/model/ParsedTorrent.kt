package com.example.data.model

import com.squareup.moshi.JsonClass

enum class SourceKind {
    MAGNET,
    TORRENT_FILE,
    INFO_HASH,
    DIRECT_URL,
    TORRENT_URL,
    UNKNOWN
}

@JsonClass(generateAdapter = true)
data class StreamFileItem(
    val id: String,
    val name: String,
    val sizeBytes: Long = 0L,
    val directUrl: String = "",
    val isVideo: Boolean = true,
    val qualityTag: String = ""
)

data class MediaMetadata(
    val cleanTitle: String,
    val resolution: String? = null,
    val source: String? = null,
    val codec: String? = null,
    val hdr: String? = null,
    val audio: String? = null,
    val languages: List<String> = emptyList(),
    val year: String? = null,
    val episodeTag: String? = null
) {
    val qualityBadges: List<String>
        get() = listOfNotNull(resolution, hdr, source, codec, audio)
}

data class ParsedTorrent(
    val rawInput: String,
    val kind: SourceKind,
    val infoHash: String = "",
    val displayName: String = "",
    val trackers: List<String> = emptyList(),
    val files: List<StreamFileItem> = emptyList(),
    val totalSizeBytes: Long = 0L,
    val canonicalMagnet: String = "",
    val directHttpUrl: String = "",
    val metadata: MediaMetadata = MediaMetadata(cleanTitle = ""),
    val isValid: Boolean = false,
    val errorReason: String? = null
) {
    val videoFilesCount: Int get() = files.count { it.isVideo }
}

sealed interface ConversionState {
    data object Idle : ConversionState
    data class InProgress(val stepLabel: String, val progressPercent: Int? = null) : ConversionState
    data class Success(val resultId: Long, val message: String) : ConversionState
    data class Error(val message: String, val hint: String? = null) : ConversionState
}
