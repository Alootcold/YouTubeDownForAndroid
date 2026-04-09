package com.youtubedown.alootcold.data.youtubedl

import java.io.File

interface DownloadProgressListener {
    fun onProgress(progress: Float, downloadedBytes: Long, totalBytes: Long)
    fun onSpeedUpdate(speedBytesPerSecond: Long)
    fun onComplete(file: File)
    fun onError(exception: Exception)
    fun onCancelled()
}
