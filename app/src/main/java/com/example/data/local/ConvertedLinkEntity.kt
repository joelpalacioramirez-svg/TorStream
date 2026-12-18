package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "converted_links")
data class ConvertedLinkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val originalName: String,
    val infoHash: String,
    val sourceInput: String,
    val sourceKind: String,
    val directUrl: String,
    val stremioDeepLink: String,
    val canonicalMagnet: String,
    val providerId: String,
    val providerLabel: String,
    val status: String,
    val qualityBadgesCsv: String,
    val languageBadgesCsv: String,
    val totalSizeBytes: Long,
    val fileCount: Int,
    val filesJson: String,
    val trackersCsv: String,
    val isHttpsDirect: Boolean,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
