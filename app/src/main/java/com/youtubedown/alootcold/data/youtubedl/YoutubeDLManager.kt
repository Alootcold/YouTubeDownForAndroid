package com.youtubedown.alootcold.data.youtubedl

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.mapper.VideoInfo as YtVideoInfo
import com.youtubedown.alootcold.data.mapper.VideoInfoMapper
import com.youtubedown.alootcold.model.VideoInfo
import com.youtubedown.alootcold.model.VideoFormat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.lang.ref.WeakReference
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean

class YoutubeDLManager private constructor(private val contextRef: WeakReference<Context>) {

    private val isInitialized = AtomicBoolean(false)
    private val isCancelled = AtomicBoolean(false)
    private var currentDownloadUrl: String? = null
    private var currentTotalBytes: Long = 0L

    companion object {
        @Volatile
        private var INSTANCE: YoutubeDLManager? = null

        fun getInstance(context: Context): YoutubeDLManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: YoutubeDLManager(WeakReference(context.applicationContext)).also { INSTANCE = it }
            }
        }

        private const val TAG = "YoutubeDLManager"
        private const val MAX_RETRY_COUNT = 3
    }

    fun initialize(): Result<Unit> {
        return try {
            val context = contextRef.get()
                ?: return Result.failure(IllegalStateException("Context released"))

            if (isInitialized.get()) return Result.success(Unit)

            YoutubeDL.getInstance().init(context)
            isInitialized.set(true)
            Log.d(TAG, "YoutubeDL initialized successfully")
            Result.success(Unit)
        } catch (e: Exception) {
            isInitialized.set(false)
            Log.e(TAG, "Failed to initialize YoutubeDL", e)
            Result.failure(e)
        }
    }

    private fun ensureInitialized(): Boolean {
        if (isInitialized.get()) return true

        Log.d(TAG, "Engine not initialized, attempting to initialize...")
        var lastException: Throwable? = null

        for (attempt in 1..3) {
            val context = contextRef.get()
            if (context == null) {
                Log.e(TAG, "Context is null, cannot initialize")
                return false
            }

            val result = initialize()
            if (result.isSuccess) {
                Log.d(TAG, "Initialization succeeded on attempt $attempt")
                return true
            }

            lastException = result.exceptionOrNull()
            Log.e(TAG, "Initialization failed on attempt $attempt: ${lastException?.message}", lastException)

            if (attempt < 3) {
                try {
                    Thread.sleep(1000 * attempt.toLong())
                } catch (e: InterruptedException) {
                    break
                }
            }
        }

        Log.e(TAG, "All initialization attempts failed", lastException)
        return false
    }

    suspend fun getVersion(): String? = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) return@withContext null
        try {
            val context = contextRef.get() ?: return@withContext null
            YoutubeDL.getInstance().version(context)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun checkForUpdate(): Boolean = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) return@withContext false
        try {
            val context = contextRef.get() ?: return@withContext false
            val currentVersion = YoutubeDL.getInstance().version(context)
            YoutubeDL.getInstance().updateYoutubeDL(context)
            val newVersion = YoutubeDL.getInstance().version(context)
            currentVersion != newVersion
        } catch (e: Exception) {
            false
        }
    }

    suspend fun updateEngine(): Result<Unit> = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) {
            return@withContext Result.failure(IllegalStateException("Failed to initialize engine"))
        }
        try {
            val context = contextRef.get()
                ?: return@withContext Result.failure(IllegalStateException("Context released"))

            YoutubeDL.getInstance().updateYoutubeDL(context)
            Log.d(TAG, "YoutubeDL updated successfully")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update YoutubeDL", e)
            Result.failure(e)
        }
    }

    suspend fun getVideoInfo(url: String): Result<VideoInfo> = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) {
            return@withContext Result.failure(IllegalStateException("Failed to initialize engine"))
        }

        try {
            val context = contextRef.get()
                ?: return@withContext Result.failure(IllegalStateException("Context released"))

            if (!isValidUrl(url)) return@withContext Result.failure(IllegalArgumentException("Invalid video URL: $url"))

            Log.d(TAG, "Starting getVideoInfo for URL: $url")

            val result = tryGetVideoInfoWithClient(url, null)
            if (result.isSuccess) {
                val formats = result.getOrNull()?.formats ?: emptyList()
                Log.d(TAG, "Got video info with default client, formats: ${formats.size}")
                if (formats.size >= 10) {
                    Log.d(TAG, "Successfully got video info with default client")
                    return@withContext result
                }
            }

            val clientsToTry = listOf(
                "web_safari",
                "web",
                "tv",
                "tv_simply",
                "mweb",
                "ios",
                "android",
                "web_embedded"
            )
            var lastException: Exception? = null

            for (client in clientsToTry) {
                 Log.d(TAG, "Trying player_client: $client")
                 val clientResult = tryGetVideoInfoWithClient(url, client)
                 if (clientResult.isSuccess) {
                     val formats = clientResult.getOrNull()?.formats ?: emptyList()
                     Log.d(TAG, "Got video info with $client, formats: ${formats.size}")
                     Log.d(TAG, "Successfully got video info with client: $client")
                     return@withContext clientResult
                 } else {
                     val e = clientResult.exceptionOrNull() as? Exception
                     lastException = e
                     val msg = e?.message ?: ""
                     Log.w(TAG, "Client $client failed: ${msg.take(200)}")

                    if (msg.contains("HTTP Error 404") || msg.contains("Video unavailable")) {
                        return@withContext Result.failure(IllegalStateException("Video unavailable or link expired"))
                    }
                    if (msg.contains("Unsupported URL")) {
                        return@withContext Result.failure(IllegalArgumentException("Unsupported URL format"))
                    }
                }
            }

            Log.e(TAG, "All clients failed", lastException)
            Result.failure(lastException ?: RuntimeException("Failed to get video info with any client"))
        } catch (e: CancellationException) {
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(TAG, "getVideoInfo outer catch", e)
            Result.failure(e)
        }
    }

    private suspend fun tryGetVideoInfoWithClient(url: String, playerClient: String?): Result<VideoInfo> {
        val context = contextRef.get()
            ?: return Result.failure(IllegalStateException("Context released"))

        val request = YoutubeDLRequest(url)
        request.addOption("--dump-json")
        request.addOption("--no-check-certificate")
        request.addOption("--socket-timeout", "60")
        request.addOption("--retries", "2")
        request.addOption("--no-playlist")
        request.addOption("--no-update")
        request.addOption("--user-agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
        if (playerClient != null) {
            request.addOption("--extractor-args", "youtube:player_client=$playerClient")
        }

        val supportsCookies = playerClient != "android"
        if (hasCookiesFile() && supportsCookies) {
            request.addOption("--cookies", getCookiesFilePath())
        }

        val youtubeDL = YoutubeDL.getInstance()
        Log.d(TAG, "Calling youtubeDL.getInfo with client: ${playerClient ?: "default"} (cookies: ${hasCookiesFile() && supportsCookies})...")

        try {
            val ytInfo = youtubeDL.getInfo(request) as YtVideoInfo
            Log.d(TAG, "getInfo succeeded with client: $playerClient")
            Log.d(TAG, "Raw duration from ytInfo.duration: ${ytInfo.duration}")
            Log.d(TAG, "ytInfo fields: id=${ytInfo.id}, title=${ytInfo.title}")

            val videoFormats = ytInfo.formats?.map { ytFormat ->
                val resolution = when {
                    ytFormat.height > 0 && ytFormat.width > 0 -> "${ytFormat.height}p"
                    ytFormat.height > 0 -> "${ytFormat.height}p"
                    ytFormat.width > 0 -> "${ytFormat.width}x${ytFormat.height}"
                    else -> "unknown"
                }
                com.youtubedown.alootcold.model.VideoFormat(
                    formatId = ytFormat.formatId ?: "",
                    formatName = ytFormat.formatNote ?: ytFormat.ext ?: "",
                    ext = ytFormat.ext ?: "",
                    fileSize = if (ytFormat.fileSize > 0) ytFormat.fileSize else ytFormat.fileSizeApproximate,
                    resolution = resolution
                )
            } ?: emptyList()

            Log.d(TAG, "Total formats found: ${videoFormats.size}")
            videoFormats.take(10).forEach { fmt ->
                Log.d(TAG, "Format: id=${fmt.formatId}, res=${fmt.resolution}, size=${fmt.fileSize}, ext=${fmt.ext}")
            }

            val videoInfo = VideoInfo(
                id = ytInfo.id ?: "",
                title = ytInfo.title ?: ytInfo.fulltitle ?: "",
                author = ytInfo.uploader ?: "",
                thumbnailUrl = extractBestThumbnailFromInfo(ytInfo),
                duration = (ytInfo.duration ?: 0).toLong() * 1000,
                viewCount = try { ytInfo.viewCount?.toLongOrNull() ?: 0L } catch (e: Exception) { 0L },
                likeCount = try { ytInfo.likeCount?.toLongOrNull() ?: 0L } catch (e: Exception) { 0L },
                url = url,
                formats = videoFormats
            )
            Log.d(TAG, "Parsed duration (ms): ${videoInfo.duration}")

            return Result.success(videoInfo)
        } catch (e: Exception) {
            Log.e(TAG, "getInfo failed with client $playerClient", e)
            return Result.failure(e)
        }
    }

    private fun extractBestThumbnailFromInfo(info: YtVideoInfo): String {
        return info.thumbnail ?: ""
    }

    private fun getCookiesFilePath(): String {
        val context = contextRef.get() ?: return ""
        val cookiesFile = File(context.filesDir, "cookies.txt")
        return cookiesFile.absolutePath
    }

    fun hasCookiesFile(): Boolean {
        val context = contextRef.get() ?: return false
        val cookiesFile = File(context.filesDir, "cookies.txt")
        return cookiesFile.exists()
    }

    fun saveCookies(cookiesContent: String): Boolean {
        return try {
            val context = contextRef.get() ?: return false
            val cookiesFile = File(context.filesDir, "cookies.txt")
            cookiesFile.writeText(cookiesContent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save cookies", e)
            false
        }
    }

    suspend fun downloadVideo(
        url: String,
        outputPath: String,
        videoFormat: VideoFormat,
        onProgress: (Float, Long, Long) -> Unit = { _, _, _ -> },
        onSpeedUpdate: (Long) -> Unit = {},
        listener: DownloadProgressListener? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) {
            return@withContext Result.failure(IllegalStateException("Failed to initialize engine"))
        }
        isCancelled.set(false)
        currentDownloadUrl = url

        val videoInfoResult = getVideoInfo(url)
        val formats = videoInfoResult.getOrNull()?.formats ?: emptyList()

        Log.d(TAG, "Available formats count: ${formats.size}")

        val allKnownSizes = formats.mapNotNull { it.fileSize }.filter { it > 1024 * 1024 }
        val maxKnownSize = allKnownSizes.maxOrNull() ?: 0L
        val targetRangeMax = formats.filter {
            val height = it.resolution?.filter { c -> c.isDigit() }?.toIntOrNull() ?: 0
            height in 720..1080
        }.mapNotNull { it.fileSize }.maxOrNull() ?: 0L
        val estimatedAudioSize = 64L * 1024 * 1024

        val estimatedTotalSize = when {
            videoFormat.formatId == "best" && targetRangeMax > 0 -> (targetRangeMax + estimatedAudioSize).coerceAtMost(100L * 1024 * 1024)
            videoFormat.formatId == "best" && maxKnownSize > 0 -> (maxKnownSize * 0.3 + estimatedAudioSize).toLong().coerceAtMost(100L * 1024 * 1024)
            videoFormat.formatId == "best" -> 80L * 1024 * 1024
            videoFormat.fileSize != null && videoFormat.fileSize!! > 1024 * 1024 -> videoFormat.fileSize!!
            maxKnownSize > 0 -> (maxKnownSize + estimatedAudioSize).coerceAtMost(100L * 1024 * 1024)
            else -> 80L * 1024 * 1024
        }

        Log.d(TAG, "Video info fetched, format: ${videoFormat.formatId}, max known size: $maxKnownSize, estimated total: $estimatedTotalSize")

        Log.d(TAG, "downloadVideo trying default (no client) first")
        try {
            val result = tryDownloadWithClient(url, outputPath, videoFormat, estimatedTotalSize, null, onProgress, onSpeedUpdate, listener)
            if (result.isSuccess) {
                Log.d(TAG, "Download succeeded with default client")
                return@withContext result
            }
            val msg = result.exceptionOrNull()?.message ?: ""
            Log.w(TAG, "Download with default client failed: ${msg.take(200)}")
            if (msg.contains("Requested format") && !msg.contains("list-formats")) {
                Log.d(TAG, "Format not available with default client, trying specific clients")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Download with default client exception: ${e.message}")
        }

        val clientsToTry = listOf(
            "web_safari",
            "web",
            "tv",
            "tv_simply",
            "mweb",
            "ios",
            "android",
            "web_embedded"
        )
        var lastException: Exception? = null

        for (client in clientsToTry) {
            Log.d(TAG, "downloadVideo trying client: $client")
            try {
                return@withContext tryDownloadWithClient(url, outputPath, videoFormat, estimatedTotalSize, client, onProgress, onSpeedUpdate, listener)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastException = e
                val msg = e.message ?: ""
                Log.w(TAG, "Download with client $client failed: ${msg.take(200)}")

                if (msg.contains("Requested format")) {
                    Log.d(TAG, "Format not available, falling back to best format")
                    try {
                        val fallbackFormat = VideoFormat(formatId = "best", formatName = "", ext = "mp4")
                        val fallbackResult = tryDownloadWithClient(url, outputPath, fallbackFormat, estimatedTotalSize, client, onProgress, onSpeedUpdate, listener)
                        if (fallbackResult.isSuccess) {
                            Log.d(TAG, "Fallback to best format succeeded with client: $client")
                            return@withContext fallbackResult
                        }
                    } catch (fallbackError: Exception) {
                        Log.w(TAG, "Fallback also failed with client $client: ${fallbackError.message}")
                    }
                }

                if (msg.contains("HTTP Error 404") || msg.contains("Video unavailable")) {
                    return@withContext Result.failure(IllegalStateException("Video unavailable or link expired"))
                }
            }
        }

        Result.failure(lastException ?: RuntimeException("Download failed with all clients"))
    }

    private suspend fun tryDownloadWithClient(
        url: String,
        outputPath: String,
        videoFormat: VideoFormat,
        estimatedTotalSize: Long,
        playerClient: String?,
        onProgress: (Float, Long, Long) -> Unit,
        onSpeedUpdate: (Long) -> Unit,
        listener: DownloadProgressListener?
    ): Result<File> {
        if (isCancelled.get()) {
            listener?.onCancelled()
            throw CancellationException("Download cancelled by user")
        }

        val context = contextRef.get()
            ?: return Result.failure(IllegalStateException("Context released"))

        if (!isValidUrl(url)) return Result.failure(IllegalArgumentException("Invalid video URL: $url"))

        val outputDir = File(outputPath)
        if (!outputDir.exists()) outputDir.mkdirs()

        val request = YoutubeDLRequest(url)
        request.addOption("--no-check-certificate")
        request.addOption("-o", File(outputPath, "%(title)s.%(ext)s").absolutePath)

        val targetHeight = extractHeightFromResolution(videoFormat.resolution ?: "")
        val isWebmFormat = videoFormat.ext.lowercase() == "webm"

        val formatString: String
        val autoMerge: Boolean

        when {
            videoFormat.formatId == "best" -> {
                formatString = "bestvideo[ext=mp4]+bestaudio[ext=m4a]/bestvideo+bestaudio/best[ext=mp4]/best"
                autoMerge = true
            }
            isWebmFormat -> {
                formatString = "bestvideo[ext=webm]+bestaudio[ext=webm]/bestvideo+bestaudio/best"
                autoMerge = true
            }
            else -> {
                formatString = "${videoFormat.formatId}+bestaudio[ext=m4a]/bestvideo+bestaudio/best[ext=mp4]/best"
                autoMerge = true
            }
        }

        request.addOption("-f", formatString)
        if (autoMerge) {
            request.addOption("--merge-output-format", "mkv,webm,mp4")
        }
        request.addOption("--no-playlist")
        request.addOption("--no-update")
        if (playerClient != null) {
            request.addOption("--extractor-args", "youtube:player_client=$playerClient")
        }
        val supportsCookies = playerClient != "android"
        if (hasCookiesFile() && supportsCookies) {
            request.addOption("--cookies", getCookiesFilePath())
        }

        val youtubeDL = YoutubeDL.getInstance()

        Log.d(TAG, "Starting youtubeDL.execute for URL: $url with format: $formatString (isWebm: $isWebmFormat, targetHeight: $targetHeight, resolution: ${videoFormat.resolution})")

        return try {
            var lastKnownSize = 0L
            var lastUpdateTime = System.currentTimeMillis()
            var trackedFile: File? = null
            var progressReported = false
            val minValidSize = 1024L * 100
            var estimatedTotal = estimatedTotalSize
            var updateCount = 0
            var downloadCompleted = false
            var lastCallbackProgress = -1f
            var callbackTotalBytes = 0L
            var lastReportedProgress = -1f

            fun parseSizeToBytes(sizeStr: String): Long {
                return try {
                    val cleaned = sizeStr.trim().replace("i", "").replace("I", "")
                    val number = Regex("([\\d.]+)").find(cleaned)?.value?.toDoubleOrNull() ?: 0.0
                    when {
                        cleaned.endsWith("G", true) -> (number * 1024 * 1024 * 1024).toLong()
                        cleaned.endsWith("M", true) -> (number * 1024 * 1024).toLong()
                        cleaned.endsWith("K", true) -> (number * 1024).toLong()
                        cleaned.endsWith("B", true) -> number.toLong()
                        else -> number.toLong()
                    }
                } catch (e: Exception) {
                    0L
                }
            }

            val downloadJob = GlobalScope.launch(Dispatchers.IO) {
                while (!isCancelled.get() && !downloadCompleted) {
                    delay(100)
                    if (downloadCompleted) break

                    val currentTime = System.currentTimeMillis()
                    val allFiles = outputDir.listFiles()?.filter { it.isFile && it.length() > 10240 }?.sortedByDescending { it.lastModified() } ?: emptyList()
                    val validFiles = allFiles.filter { it.length() >= minValidSize }

                    val targetFile = when {
                        trackedFile != null && trackedFile!!.exists() && trackedFile!!.length() >= minValidSize -> trackedFile
                        validFiles.isNotEmpty() -> validFiles.first()
                        allFiles.isNotEmpty() -> allFiles.first()
                        else -> null
                    }

                    val currentFileSize = targetFile?.length() ?: 0L

                    if (currentFileSize >= minValidSize || (currentFileSize > 0 && !progressReported)) {
                        trackedFile = targetFile
                        val timeDiff = (currentTime - lastUpdateTime) / 1000.0
                        val bytesDiff = (currentFileSize - lastKnownSize).coerceAtLeast(0)
                        val speed = if (timeDiff > 0.5 && bytesDiff > 0) (bytesDiff / timeDiff).toLong() else 0L

                        if (currentFileSize != lastKnownSize || speed > 0) {
                            Log.d(TAG, "File monitor: ${targetFile?.name} - $currentFileSize bytes, speed: $speed B/s, estimatedTotal=$estimatedTotal")
                            if (currentFileSize > estimatedTotal && speed > 0) {
                                estimatedTotal = (currentFileSize * 1.5).toLong()
                                Log.d(TAG, "File size exceeded estimate, updating estimated total to: $estimatedTotal")
                            }
                            if (estimatedTotal > 0) {
                                val progressFraction = currentFileSize.toFloat() / estimatedTotal.toFloat()
                                val clampedProgress = progressFraction.coerceIn(0f, 0.99f)
                                if (kotlin.math.abs(clampedProgress - lastReportedProgress) > 0.005f) {
                                    lastReportedProgress = clampedProgress
                                    onProgress(clampedProgress, currentFileSize, estimatedTotal)
                                }
                            } else {
                                onProgress(1f, currentFileSize, currentFileSize)
                            }
                            onSpeedUpdate(speed)
                            lastKnownSize = currentFileSize
                            lastUpdateTime = currentTime
                            if (currentFileSize >= minValidSize) progressReported = true
                        }
                    }
                }
            }

            youtubeDL.execute(request) { progress, etaInSeconds, line ->
                val progressNormalized = (progress / 100f).coerceIn(0f, 1f)
                Log.d(TAG, "Download progress callback: progress=$progress%, eta=${etaInSeconds}s")

                if (line?.contains("timed out", ignoreCase = true) == true) {
                    Log.w(TAG, "Download timed out, yt-dlp will retry automatically")
                }

                if (progressNormalized >= 0.99f && !downloadCompleted) {
                    downloadCompleted = true
                }
            }

            downloadJob.cancel()

            Log.d(TAG, "Download completed, finding result file")

            val allFiles = outputDir.listFiles()?.filter { it.isFile && it.length() > 10240 } ?: emptyList()
            val validFiles = allFiles.filter { it.length() >= minValidSize }
            val resultFile = when {
                validFiles.isNotEmpty() -> validFiles.maxByOrNull { it.length() }
                allFiles.isNotEmpty() -> allFiles.maxByOrNull { it.length() }
                else -> null
            }

            resultFile?.also { file ->
                if (file.exists()) listener?.onComplete(file)
                else {
                    val err = Exception("Downloaded file not found")
                    listener?.onError(err)
                    throw err
                }
            } ?: run {
                val err = Exception("No downloaded file found")
                listener?.onError(err)
                throw err
            }

            Result.success(resultFile!!)
        } catch (e: CancellationException) {
            listener?.onCancelled()
            Result.failure(e)
        } catch (e: Exception) {
            val msg = e.message ?: ""
            when {
                msg.contains("HTTP Error", ignoreCase = true) ->
                    Result.failure(IllegalStateException("Network error, video inaccessible"))
                msg.contains("ERROR:", ignoreCase = true) ->
                    Result.failure(RuntimeException(msg.substringAfter("ERROR:").trim()))
                else -> Result.failure(e)
            }
        }
    }

    fun cancelDownload() {
        isCancelled.set(true)
    }

    suspend fun mergeVideoAudio(
        videoPath: String,
        audioPath: String,
        outputPath: String,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val videoFile = File(videoPath)
            val audioFile = File(audioPath)

            if (!videoFile.exists()) {
                return@withContext Result.failure(IllegalStateException("Video file not found: $videoPath"))
            }
            if (!audioFile.exists()) {
                return@withContext Result.failure(IllegalStateException("Audio file not found: $audioPath"))
            }

            val isWebMVideo = videoPath.lowercase().endsWith(".webm")
            val actualOutputPath = if (isWebMVideo) {
                outputPath.replace(".mp4", ".mkv")
            } else {
                outputPath
            }
            val outputFile = File(actualOutputPath)
            outputFile.parentFile?.mkdirs()

            Log.d(TAG, "Starting merge with MediaMuxer: video=$videoPath, audio=$audioPath, output=$actualOutputPath, isWebM=$isWebMVideo")

            var videoExtractor: MediaExtractor? = null
            var audioExtractor: MediaExtractor? = null
            var muxer: MediaMuxer? = null

            try {
                videoExtractor = MediaExtractor()
                videoExtractor.setDataSource(videoPath)

                audioExtractor = MediaExtractor()
                audioExtractor.setDataSource(audioPath)

                var videoTrackIndex = -1
                var audioTrackIndex = -1
                var videoFormat: MediaFormat? = null
                var audioFormat: MediaFormat? = null

                for (i in 0 until videoExtractor.trackCount) {
                    val format = videoExtractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                    if (mime.startsWith("video/")) {
                        videoFormat = format
                        videoExtractor.selectTrack(i)
                        videoTrackIndex = i
                        break
                    }
                }

                for (i in 0 until audioExtractor.trackCount) {
                    val format = audioExtractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                    if (mime.startsWith("audio/")) {
                        audioFormat = format
                        audioExtractor.selectTrack(i)
                        audioTrackIndex = i
                        break
                    }
                }

                if (videoFormat == null) {
                    return@withContext Result.failure(IllegalStateException("Could not find video track"))
                }
                if (audioFormat == null) {
                    return@withContext Result.failure(IllegalStateException("Could not find audio track"))
                }

                val muxerFormat = if (isWebMVideo) {
                    MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM
                } else {
                    MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
                }

                Log.d(TAG, "Creating muxer with format: $muxerFormat")
                muxer = MediaMuxer(actualOutputPath, muxerFormat)

                val vIdx = muxer.addTrack(videoFormat)
                val aIdx = muxer.addTrack(audioFormat)

                Log.d(TAG, "Added tracks: video=$vIdx, audio=$aIdx")

                muxer.start()

                val bufferSize = 1024 * 1024
                val buffer = ByteBuffer.allocate(bufferSize)
                val bufferInfo = MediaCodec.BufferInfo()

                var maxPts = 0L
                while (true) {
                    if (isCancelled.get()) {
                        throw CancellationException("Merge cancelled")
                    }

                    val trackIndex = videoExtractor.sampleTrackIndex
                    if (trackIndex < 0) break

                    buffer.clear()
                    val sampleSize = videoExtractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break

                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = videoExtractor.sampleTime
                    bufferInfo.flags = videoExtractor.sampleFlags

                    muxer.writeSampleData(vIdx, buffer, bufferInfo)
                    if (videoExtractor.sampleTime > maxPts) {
                        maxPts = videoExtractor.sampleTime
                    }

                    videoExtractor.advance()
                }

                while (true) {
                    if (isCancelled.get()) {
                        throw CancellationException("Merge cancelled")
                    }

                    val trackIndex = audioExtractor.sampleTrackIndex
                    if (trackIndex < 0) break

                    buffer.clear()
                    val sampleSize = audioExtractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break

                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = audioExtractor.sampleTime
                    bufferInfo.flags = audioExtractor.sampleFlags

                    muxer.writeSampleData(aIdx, buffer, bufferInfo)

                    audioExtractor.advance()
                }

                onProgress(1f)
                Log.d(TAG, "Merge completed successfully: $actualOutputPath")
                Result.success(outputFile)

            } catch (e: Exception) {
                Log.e(TAG, "Merge failed: ${e.message}")
                if (outputFile.exists()) {
                    Result.success(outputFile)
                } else {
                    Result.failure(e)
                }
            } finally {
                try {
                    muxer?.stop()
                    muxer?.release()
                } catch (e: Exception) {
                    Log.w(TAG, "Error releasing muxer: ${e.message}")
                }
                videoExtractor?.release()
                audioExtractor?.release()
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Merge failed: ${e.message}")
            Result.failure(e)
        }
    }

    fun release() {
        cancelDownload()
        isInitialized.set(false)
    }

    private suspend fun <T> retryOperation(maxRetries: Int, operation: suspend () -> T): Result<T> {
        var lastException: Exception? = null
        for (attempt in 0 until maxRetries) {
            try {
                return Result.success(operation())
            } catch (e: CancellationException) {
                return Result.failure(e)
            } catch (e: Exception) {
                lastException = e
                if (isCancelled.get()) break
                if (attempt < maxRetries - 1) {
                    val delayMs = (1000L * Math.pow(2.0, attempt.toDouble())).toLong()
                    kotlinx.coroutines.delay(delayMs)
                }
            }
        }
        return Result.failure(lastException ?: RuntimeException("Unknown error"))
    }

    private fun isValidUrl(url: String): Boolean {
        val patterns = listOf(
            Regex("^https?://(www\\.)?youtube\\.com/watch\\?", RegexOption.IGNORE_CASE),
            Regex("^https?://(www\\.)?youtube\\.com/shorts/", RegexOption.IGNORE_CASE),
            Regex("^https?://youtu\\.be/.*", RegexOption.IGNORE_CASE),
            Regex("^https?://(www\\.)?youtube\\.com/embed/", RegexOption.IGNORE_CASE),
            Regex("^https?://music\\.youtube\\.com/watch\\?", RegexOption.IGNORE_CASE)
        )
        return patterns.any { it.containsMatchIn(url) || it.matches(url) }
    }

    private fun findDownloadedFile(directory: File): File? {
        return try {
            directory.listFiles()
                ?.filter { it.isFile && it.length() > 10240 }
                ?.maxByOrNull { it.lastModified() }
        } catch (e: Exception) {
            null
        }
    }

    class CancellationException(message: String) : Exception(message)

    private fun extractHeightFromResolution(format: String): Int {
        return try {
            when {
                format.endsWith("p") -> format.removeSuffix("p").toIntOrNull() ?: 0
                format.contains("x") -> format.split("x").getOrNull(1)?.toIntOrNull() ?: 0
                else -> 0
            }
        } catch (e: Exception) {
            0
        }
    }
}
