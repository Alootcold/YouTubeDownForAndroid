package com.youtubedown.alootcold.data.mapper

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.youtubedown.alootcold.model.VideoFormat
import com.youtubedown.alootcold.model.VideoInfo
import java.text.DecimalFormat
import java.util.Locale

object VideoInfoMapper {

    private val gson = Gson()

    fun fromJson(jsonString: String, videoUrl: String): VideoInfo {
        return try {
            val jsonObject = JsonParser.parseString(jsonString).asJsonObject

            val id = jsonObject.get("id")?.asString ?: ""
            val title = jsonObject.get("title")?.asString ?: jsonObject.get("fulltitle")?.asString ?: ""
            val author = extractAuthor(jsonObject)
            val thumbnailUrl = extractBestThumbnail(jsonObject)
            val duration = (jsonObject.get("duration")?.asLong ?: 0) * 1000
            val viewCount = formatCountNumber(
                jsonObject.get("view_count")?.asString
                    ?: jsonObject.get("view_count")?.asLong?.toString()
                    ?: jsonObject.get("views")?.asString
                    ?: "0"
            )
            val likeCount = formatCountNumber(
                jsonObject.get("like_count")?.asString
                    ?: jsonObject.get("like_count")?.asLong?.toString()
                    ?: jsonObject.get("likes")?.asString
                    ?: "0"
            )
            val formats = extractFormats(jsonObject)

            VideoInfo(
                id = id,
                title = title,
                author = author,
                thumbnailUrl = thumbnailUrl,
                duration = duration,
                viewCount = viewCount,
                likeCount = likeCount,
                url = videoUrl,
                formats = formats
            )
        } catch (e: Exception) {
            VideoInfo(url = videoUrl)
        }
    }

    private fun extractAuthor(jsonObject: com.google.gson.JsonObject): String {
        return jsonObject.get("channel")?.asString
            ?: jsonObject.get("uploader")?.asString
            ?: jsonObject.get("author")?.asString
            ?: jsonObject.get("creator")?.asString
            ?: jsonObject.get("uploaded_by")?.asString
            ?: jsonObject.get("channel_id")?.asString
            ?: ""
    }

    private fun extractBestThumbnail(jsonObject: com.google.gson.JsonObject): String {
        return try {
            val thumbnails = jsonObject.get("thumbnails")?.asJsonArray
            if (thumbnails != null && thumbnails.size() > 0) {
                thumbnails.last().asJsonObject.get("url").asString
            } else {
                jsonObject.get("thumbnail")?.asString ?: ""
            }
        } catch (e: Exception) {
            jsonObject.get("thumbnail")?.asString ?: ""
        }
    }

    private fun extractFormats(jsonObject: com.google.gson.JsonObject): List<VideoFormat> {
        return try {
            val formatsArray = jsonObject.get("formats")?.asJsonArray ?: return emptyList()
            val formatListType = object : TypeToken<List<VideoFormat>>() {}.type
            gson.fromJson(formatsArray.toString(), formatListType)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun formatCountNumber(countStr: String): Long {
        return try {
            countStr.replace(",", "").toLongOrNull() ?: 0L
        } catch (e: Exception) {
            0L
        }
    }

    fun formatDuration(seconds: Long): String {
        if (seconds <= 0) return "00:00"
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, secs)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, secs)
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        val index = digitGroups.coerceIn(0, units.size - 1)
        return DecimalFormat("#,##0.#").format(
            bytes / Math.pow(1024.0, index.toDouble())
        ) + " " + units[index]
    }
}
