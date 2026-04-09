package com.youtubedown.alootcold

import android.app.Application
import android.util.Log
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class YoutubeDownApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        CoroutineScope(Dispatchers.IO).launch {
            initYoutubeDL()
        }
    }

    private suspend fun initYoutubeDL() {
        try {
            YoutubeDL.getInstance().init(this@YoutubeDownApplication)
            Log.d(TAG, "YoutubeDL initialized successfully")
        } catch (e: YoutubeDLException) {
            Log.e(TAG, "Failed to initialize YoutubeDL", e)
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during YoutubeDL initialization", e)
        }
    }

    companion object {
        private const val TAG = "YouTubeDownApp"
        
        @Volatile
        private var instance: YoutubeDownApplication? = null
        
        fun getInstance(): YoutubeDownApplication {
            return instance ?: throw IllegalStateException("Application not initialized")
        }
    }
}
