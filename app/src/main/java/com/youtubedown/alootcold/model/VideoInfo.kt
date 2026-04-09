package com.youtubedown.alootcold.model

data class VideoInfo(
    val id: String = "",
    val title: String = "",
    val author: String = "",
    val thumbnailUrl: String = "",
    val duration: Long = 0,
    val viewCount: Long = 0,
    val likeCount: Long = 0,
    val url: String = "",
    val formats: List<VideoFormat> = emptyList()
)

data class VideoFormat(
    val formatId: String,
    val formatName: String,
    val ext: String,
    val fileSize: Long? = null,
    val resolution: String? = null
)
