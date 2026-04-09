package com.youtubedown.alootcold.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "download_history")
data class DownloadHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val videoId: String,
    val videoTitle: String,
    val thumbnailUrl: String,
    val filePath: String,
    val fileSize: Long,
    val completedAt: Long = System.currentTimeMillis()
)
