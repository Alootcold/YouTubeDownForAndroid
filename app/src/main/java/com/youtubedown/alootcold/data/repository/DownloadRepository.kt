package com.youtubedown.alootcold.data.repository

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.youtubedown.alootcold.data.database.AppDatabase
import com.youtubedown.alootcold.data.database.DownloadHistoryDao
import com.youtubedown.alootcold.data.database.DownloadTaskDao
import com.youtubedown.alootcold.data.preferences.SettingsPreferences
import com.youtubedown.alootcold.data.youtubedl.DownloadProgressListener
import com.youtubedown.alootcold.data.youtubedl.YoutubeDLManager
import com.youtubedown.alootcold.model.DownloadHistory
import com.youtubedown.alootcold.model.DownloadStatus
import com.youtubedown.alootcold.model.DownloadTask
import com.youtubedown.alootcold.model.VideoInfo
import com.youtubedown.alootcold.model.VideoFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class DownloadRepository(
    private val youtubeDLManager: YoutubeDLManager,
    private val downloadTaskDao: DownloadTaskDao,
    private val downloadHistoryDao: DownloadHistoryDao,
    private val settingsPreferences: SettingsPreferences,
    private val context: Context
) {

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeDownloads = ConcurrentHashMap<Long, Boolean>()
    private val maxConcurrentDownloads = 3

    sealed class DownloadEvent {
        data class Started(val taskId: Long, val videoTitle: String) : DownloadEvent()
        data class Completed(val taskId: Long, val videoTitle: String, val filePath: String) : DownloadEvent()
        data class Failed(val taskId: Long, val videoTitle: String, val error: String) : DownloadEvent()
        data class Timeout(val taskId: Long, val videoTitle: String) : DownloadEvent()
    }

    private val _downloadEvents = kotlinx.coroutines.flow.MutableStateFlow<DownloadEvent?>(null)
    val downloadEvents: kotlinx.coroutines.flow.StateFlow<DownloadEvent?> = _downloadEvents

    fun clearDownloadEvent() {
        _downloadEvents.value = null
    }

    fun getActiveDownloads(): Flow<List<DownloadTask>> {
        return downloadTaskDao.getActiveTasks()
    }

    fun getAllTasks(): Flow<List<DownloadTask>> {
        return downloadTaskDao.getAllTasks()
    }

    suspend fun startDownload(videoInfo: VideoInfo): Result<Long> =
        withContext(Dispatchers.IO) {
            try {
                if (activeDownloads.size >= maxConcurrentDownloads) {
                    return@withContext Result.failure(
                        IllegalStateException("已达到最大并发下载数限制($maxConcurrentDownloads)")
                    )
                }

                val savePath = getDownloadDirectory().absolutePath
                val task = DownloadTask(
                    videoId = videoInfo.id,
                    videoTitle = videoInfo.title,
                    videoUrl = videoInfo.url,
                    thumbnailUrl = videoInfo.thumbnailUrl,
                    savePath = savePath,
                    format = "best",
                    status = DownloadStatus.PENDING,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )

                val taskId = downloadTaskDao.insertTask(task)
                activeDownloads[taskId] = true

                executeDownload(taskId, videoInfo)

                Result.success(taskId)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun executeDownload(taskId: Long, videoInfo: VideoInfo) {
        repositoryScope.launch {
            try {
                updateTaskStatus(taskId, DownloadStatus.DOWNLOADING)
                Log.d("DownloadRepository", "executeDownload: taskId=$taskId, status=DOWNLOADING")
                _downloadEvents.value = DownloadEvent.Started(taskId, videoInfo.title)

                val taskDir = kotlinx.coroutines.runBlocking { getTaskDownloadDirectory(taskId) }
                val videoFormat = VideoFormat(formatId = "best", formatName = "", ext = "mp4")
                val result = youtubeDLManager.downloadVideo(
                    url = videoInfo.url,
                    outputPath = taskDir.absolutePath,
                    videoFormat = videoFormat,
                    onProgress = { progress, downloadedBytes, totalBytes ->
                        Log.d("DownloadRepository", "onProgress: taskId=$taskId, progress=$progress, downloaded=$downloadedBytes, total=$totalBytes")
                        launch { updateTaskProgress(taskId, progress, downloadedBytes, totalBytes) }
                    },
                    onSpeedUpdate = { speed ->
                        launch { updateTaskSpeed(taskId, speed) }
                    },
                    listener = object : DownloadProgressListener {
                        override fun onProgress(progress: Float, downloadedBytes: Long, totalBytes: Long) {}

                        override fun onSpeedUpdate(speedBytesPerSecond: Long) {}

                        override fun onComplete(file: File) {
                            Log.d("DownloadRepository", "onComplete: taskId=$taskId, file=${file.absolutePath}")
                            launch {
                                updateTaskStatus(taskId, DownloadStatus.COMPLETED)
                                val savedPath = moveToHistoryAndGetPath(taskId, file)
                                _downloadEvents.value = DownloadEvent.Completed(taskId, videoInfo.title, savedPath)
                                activeDownloads.remove(taskId)
                            }
                        }

                        override fun onError(exception: Exception) {
                            Log.e("DownloadRepository", "onError: taskId=$taskId, error=${exception.message}")
                            val errorMsg = exception.message ?: "Unknown error"
                            val isTimeout = errorMsg.contains("timed out", ignoreCase = true)
                            launch {
                                updateTaskStatus(taskId, DownloadStatus.FAILED)
                                if (isTimeout) {
                                    _downloadEvents.value = DownloadEvent.Timeout(taskId, videoInfo.title)
                                } else {
                                    _downloadEvents.value = DownloadEvent.Failed(taskId, videoInfo.title, errorMsg)
                                }
                                activeDownloads.remove(taskId)
                            }
                        }

                        override fun onCancelled() {
                            Log.d("DownloadRepository", "onCancelled: taskId=$taskId")
                            launch {
                                updateTaskStatus(taskId, DownloadStatus.CANCELLED)
                                activeDownloads.remove(taskId)
                            }
                        }
                    }
                )

                result.fold(
                    onSuccess = { _ ->
                        Log.d("DownloadRepository", "executeDownload: taskId=$taskId, result=success")
                    },
                    onFailure = { error ->
                        Log.e("DownloadRepository", "executeDownload: taskId=$taskId, result=failure, error=${error.message}")
                        updateTaskStatus(taskId, DownloadStatus.FAILED)
                    }
                )
                activeDownloads.remove(taskId)
            } catch (e: Exception) {
                Log.e("DownloadRepository", "executeDownload: taskId=$taskId, exception=${e.message}")
                updateTaskStatus(taskId, DownloadStatus.FAILED)
                activeDownloads.remove(taskId)
            }
        }
    }

    suspend fun pauseDownload(taskId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val task = getTaskByIdSync(taskId)
                ?: return@withContext Result.failure(IllegalArgumentException("任务不存在"))

            if (task.status != DownloadStatus.DOWNLOADING) {
                return@withContext Result.failure(IllegalStateException("当前任务不在下载中状态"))
            }

            youtubeDLManager.cancelDownload()
            updateTaskStatus(taskId, DownloadStatus.PAUSED)
            activeDownloads.remove(taskId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resumeDownload(taskId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val task = getTaskByIdSync(taskId)
                ?: return@withContext Result.failure(IllegalArgumentException("任务不存在"))

            if (task.status != DownloadStatus.PAUSED) {
                return@withContext Result.failure(IllegalStateException("当前任务不在暂停状态"))
            }

            val videoInfoResult = youtubeDLManager.getVideoInfo(task.videoUrl)
            videoInfoResult.fold(
                onSuccess = { videoInfo ->
                    activeDownloads[taskId] = true
                    executeDownload(taskId, videoInfo)
                    Result.success(Unit)
                },
                onFailure = { error ->
                    Result.failure(error)
                }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelDownload(taskId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val task = getTaskByIdSync(taskId)
                ?: return@withContext Result.failure(IllegalArgumentException("任务不存在"))

            if (task.status == DownloadStatus.COMPLETED || task.status == DownloadStatus.CANCELLED) {
                return@withContext Result.failure(IllegalStateException("任务已完成或已取消"))
            }

            youtubeDLManager.cancelDownload()
            updateTaskStatus(taskId, DownloadStatus.CANCELLED)
            activeDownloads.remove(taskId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun mergeDownload(taskId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val task = getTaskByIdSync(taskId)
                ?: return@withContext Result.failure(IllegalArgumentException("任务不存在"))

            val videoPath = task.videoFilePath
            val audioPath = task.audioFilePath

            if (videoPath.isNullOrEmpty()) {
                return@withContext Result.failure(IllegalStateException("视频文件路径不存在"))
            }
            if (audioPath.isNullOrEmpty()) {
                return@withContext Result.failure(IllegalStateException("音频文件路径不存在"))
            }

            val videoFile = File(videoPath)
            val audioFile = File(audioPath)

            if (!videoFile.exists()) {
                return@withContext Result.failure(IllegalStateException("视频文件不存在 $videoPath"))
            }
            if (!audioFile.exists()) {
                return@withContext Result.failure(IllegalStateException("音频文件不存在 $audioPath"))
            }

            val outputPath = File(task.savePath, "${task.videoTitle}_merged.mp4").absolutePath

            updateTaskStatus(taskId, DownloadStatus.MERGING)

            val result = youtubeDLManager.mergeVideoAudio(videoPath, audioPath, outputPath)

            result.fold(
                onSuccess = { mergedFile ->
                    videoFile.delete()
                    audioFile.delete()

                    val history = com.youtubedown.alootcold.model.DownloadHistory(
                        videoId = task.videoId,
                        videoTitle = task.videoTitle,
                        thumbnailUrl = task.thumbnailUrl,
                        filePath = mergedFile.absolutePath,
                        fileSize = mergedFile.length(),
                        completedAt = System.currentTimeMillis()
                    )
                    downloadHistoryDao.insertHistory(history)
                    downloadTaskDao.deleteTask(taskId)
                    Result.success(Unit)
                },
                onFailure = { error ->
                    updateTaskStatus(taskId, DownloadStatus.COMPLETED)
                    Result.failure(error)
                }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun mergeVideoAudioFiles(videoPath: String, audioPath: String, outputName: String): Result<File> = withContext(Dispatchers.IO) {
        try {
            val videoFile = File(videoPath)
            val audioFile = File(audioPath)

            if (!videoFile.exists()) {
                return@withContext Result.failure(IllegalStateException("视频文件不存在 $videoPath"))
            }
            if (!audioFile.exists()) {
                return@withContext Result.failure(IllegalStateException("音频文件不存在 $audioPath"))
            }

            val outputDir = File(context.getExternalFilesDir(null), "YouTubeDownloads")
            if (!outputDir.exists()) outputDir.mkdirs()
            val outputPath = File(outputDir, outputName).absolutePath

            val result = youtubeDLManager.mergeVideoAudio(videoPath, audioPath, outputPath)

            result.fold(
                onSuccess = { mergedFile ->
                    Result.success(mergedFile)
                },
                onFailure = { error ->
                    Result.failure(error)
                }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeDownloadProgress(taskId: Long): Flow<DownloadTask?> {
        return downloadTaskDao.getTaskById(taskId)
    }

    private suspend fun updateTaskStatus(taskId: Long, status: DownloadStatus) {
        try {
            val task = getTaskByIdSync(taskId) ?: return
            val updatedTask = task.copy(
                status = status,
                updatedAt = System.currentTimeMillis()
            )
            downloadTaskDao.updateTask(updatedTask)
        } catch (e: Exception) {
        }
    }

    private suspend fun updateTaskProgress(
        taskId: Long,
        progress: Float,
        downloadedBytes: Long,
        totalBytes: Long
    ) {
        try {
            if (downloadedBytes <= 0 || totalBytes <= 0) return
            if (totalBytes < 1024 * 100) return

            val task = getTaskByIdSync(taskId) ?: return
            Log.d("DownloadRepository", "updateTaskProgress: taskId=$taskId, progress=$progress, downloaded=$downloadedBytes, total=$totalBytes")
            val updatedTask = task.copy(
                progress = progress,
                downloadedBytes = downloadedBytes,
                fileSize = totalBytes,
                updatedAt = System.currentTimeMillis()
            )
            downloadTaskDao.updateTask(updatedTask)
            Log.d("DownloadRepository", "updateTaskProgress: updated successfully")
        } catch (e: Exception) {
            Log.e("DownloadRepository", "updateTaskProgress failed", e)
        }
    }

    private suspend fun updateTaskSpeed(taskId: Long, speed: Long) {
        try {
            val task = getTaskByIdSync(taskId) ?: return
            val updatedTask = task.copy(speed = speed, updatedAt = System.currentTimeMillis())
            downloadTaskDao.updateTask(updatedTask)
        } catch (e: Exception) {
        }
    }

    private suspend fun moveToHistory(taskId: Long, file: File) {
        moveToHistoryAndGetPath(taskId, file)
    }

    private suspend fun moveToHistoryAndGetPath(taskId: Long, file: File): String {
        try {
            val task = getTaskByIdSync(taskId) ?: return file.absolutePath
            val customPath = settingsPreferences.getDownloadPath().first()
            Log.d("DownloadRepository", "moveToHistory: taskId=$taskId, customPath=$customPath")

            val (savedFile, savedPath) = if (!customPath.isNullOrEmpty() && customPath.startsWith("content://")) {
                val result = copyFileToContentUri(file, customPath)
                if (result != null) {
                    file.delete()
                    val parentDir = file.parentFile
                    parentDir?.delete()
                    Pair(result.first, result.second)
                } else {
                    val mainDir = getDownloadDirectory()
                    val targetFile = File(mainDir, file.name)
                    file.copyTo(targetFile, overwrite = true)
                    file.delete()
                    file.parentFile?.delete()
                    Pair(targetFile, targetFile.absolutePath)
                }
            } else {
                val mainDir = getDownloadDirectory()
                val targetFile = File(mainDir, file.name)
                if (file.absolutePath != targetFile.absolutePath) {
                    file.copyTo(targetFile, overwrite = true)
                    file.delete()
                    file.parentFile?.delete()
                } else {
                    file.parentFile?.delete()
                }
                Pair(targetFile, targetFile.absolutePath)
            }

            val history = DownloadHistory(
                videoId = task.videoId,
                videoTitle = task.videoTitle,
                thumbnailUrl = task.thumbnailUrl,
                filePath = savedPath,
                fileSize = savedFile.length(),
                completedAt = System.currentTimeMillis()
            )
            downloadHistoryDao.insertHistory(history)
            downloadTaskDao.deleteTask(taskId)
            return savedPath
        } catch (e: Exception) {
            Log.e("DownloadRepository", "moveToHistory: taskId=$taskId, error=${e.message}", e)
            return file.absolutePath
        }
    }

    private fun copyFileToContentUri(sourceFile: File, contentUriString: String): Pair<File, String>? {
        return try {
            Log.d("DownloadRepository", "copyFileToContentUri: source=${sourceFile.absolutePath}, targetUri=$contentUriString")
            val path = extractPathFromContentUri(contentUriString)
            Log.d("DownloadRepository", "Extracted path: $path")
            if (path != null) {
                val destDir = File(path)
                if (!destDir.exists()) {
                    Log.w("DownloadRepository", "Destination directory does not exist: $path")
                    destDir.mkdirs()
                }
                val destFile = File(destDir, sourceFile.name)
                Log.d("DownloadRepository", "Copying to: ${destFile.absolutePath}")
                sourceFile.copyTo(destFile, overwrite = true)
                Log.d("DownloadRepository", "Copy completed successfully")
                Pair(destFile, destFile.absolutePath)
            } else {
                Log.w("DownloadRepository", "Could not extract path from URI, using MediaStore fallback")
                val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                }
                val mimeType = when {
                    sourceFile.name.endsWith(".mp4", true) -> "video/mp4"
                    sourceFile.name.endsWith(".mkv", true) -> "video/x-matroska"
                    sourceFile.name.endsWith(".webm", true) -> "video/webm"
                    else -> "video/mp4"
                }
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, sourceFile.name)
                    put(MediaStore.Video.Media.MIME_TYPE, mimeType)
                    put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/YouTubeDown")
                }
                val insertedUri = context.contentResolver.insert(collection, values)
                if (insertedUri != null) {
                    context.contentResolver.openOutputStream(insertedUri)?.use { outputStream ->
                        sourceFile.inputStream().use { inputStream ->
                            inputStream.copyTo(outputStream)
                        }
                    }
                    Log.d("DownloadRepository", "MediaStore insert successful: $insertedUri")
                    Pair(sourceFile, insertedUri.toString())
                } else {
                    Log.e("DownloadRepository", "MediaStore insert failed")
                    null
                }
            }
        } catch (e: Exception) {
            Log.e("DownloadRepository", "Failed to copy to content URI: ${e.message}", e)
            null
        }
    }

    private fun extractPathFromContentUri(contentUriString: String): String? {
        return try {
            val decodedUri = java.net.URLDecoder.decode(contentUriString, "UTF-8")
            if (decodedUri.contains("document/primary:")) {
                val docId = decodedUri.substringAfter("document/primary:")
                "/storage/emulated/0/$docId"
            } else if (decodedUri.contains("tree/")) {
                val treeId = decodedUri.substringAfter("tree/").substringBefore("/")
                val path = decodedUri.substringAfter("tree/$treeId:")
                when (treeId) {
                    "primary" -> "/storage/emulated/0/$path"
                    "home" -> "/storage/home/$path"
                    else -> "/storage/$treeId/$path"
                }
            } else null
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun getTaskByIdSync(taskId: Long): DownloadTask? {
        return try {
            downloadTaskDao.getTaskById(taskId).first()
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun getDownloadDirectory(): File {
        val customPath = settingsPreferences.getDownloadPath().first()
        if (customPath.isNotEmpty() && !customPath.startsWith("content://")) {
            val customDir = File(customPath)
            if (customDir.exists() && customDir.canWrite()) {
                return customDir
            }
        }
        val downloadDir = File(context.getExternalFilesDir(null), "YouTubeDownloads")
        if (!downloadDir.exists()) {
            downloadDir.mkdirs()
        }
        return downloadDir
    }

    private suspend fun getTaskDownloadDirectory(taskId: Long): File {
        val internalDir = File(context.getExternalFilesDir(null), "YouTubeDownloads")
        val taskDir = File(internalDir, "task_$taskId")
        if (!taskDir.exists()) {
            taskDir.mkdirs()
        }
        return taskDir
    }

    suspend fun insertHistory(history: DownloadHistory) {
        downloadHistoryDao.insertHistory(history)
    }

    fun clearCompletedTasks() {
        repositoryScope.launch {
            try {
                downloadTaskDao.deleteCompletedTasks()
            } catch (e: Exception) {
            }
        }
    }

    fun clearAllTasks() {
        repositoryScope.launch {
            try {
                activeDownloads.keys.forEach { taskId ->
                    youtubeDLManager.cancelDownload()
                }
                activeDownloads.clear()
                downloadTaskDao.clearAll()
            } catch (e: Exception) {
            }
        }
    }

    fun release() {
        try {
            activeDownloads.keys.forEach { _ ->
                youtubeDLManager.cancelDownload()
            }
            activeDownloads.clear()
        } catch (e: Exception) {
        }
    }
}
