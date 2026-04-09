package com.youtubedown.alootcold.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "download_tasks")
data class DownloadTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val videoId: String,
    val videoTitle: String,
    val videoUrl: String,
    val thumbnailUrl: String,
    val savePath: String,
    val format: String,
    val progress: Float = 0f,
    val status: DownloadStatus = DownloadStatus.PENDING,
    val fileSize: Long = 0,
    val downloadedBytes: Long = 0,
    val speed: Long = 0,
    val videoFilePath: String? = null,
    val audioFilePath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class DownloadStatus {
    PENDING, DOWNLOADING, PAUSED, COMPLETED, FAILED, CANCELLED, MERGING
}
