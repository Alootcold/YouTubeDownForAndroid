package com.youtubedown.alootcold

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import com.youtubedown.alootcold.data.database.AppDatabase
import com.youtubedown.alootcold.data.preferences.SettingsPreferences
import com.youtubedown.alootcold.data.repository.DownloadRepository
import com.youtubedown.alootcold.data.youtubedl.YoutubeDLManager
import com.youtubedown.alootcold.ui.navigation.YouTubeDownApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import kotlinx.coroutines.flow.first
import com.youtubedown.alootcold.ui.navigation.PredictiveBackManager
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        var isInitializing = true
        splashScreen.setKeepOnScreenCondition { isInitializing }

        val youtubeDLManager = YoutubeDLManager.getInstance(this)
        val database = AppDatabase.getInstance(this)
        val downloadTaskDao = database.downloadTaskDao()
        val downloadHistoryDao = database.downloadHistoryDao()
        val settingsPreferences = SettingsPreferences(this)
        val downloadRepository = DownloadRepository(
            youtubeDLManager = youtubeDLManager,
            downloadTaskDao = downloadTaskDao,
            downloadHistoryDao = downloadHistoryDao,
            settingsPreferences = settingsPreferences,
            context = this
        )

        lifecycleScope.launch {
            val isPredictiveBackEnabled = settingsPreferences.isPredictiveBackEnabled().first()
            PredictiveBackManager.setEnabled(isPredictiveBackEnabled)
            
            withContext(Dispatchers.IO) {
                val result = youtubeDLManager.initialize()
                if (result.isFailure) {
                    Log.e("MainActivity", "Failed to initialize YoutubeDL", result.exceptionOrNull())
                } else {
                    Log.d("MainActivity", "YoutubeDL initialized successfully")
                }
            }

            isInitializing = false
            setContent {
                YouTubeDownApp(
                    youtubeDLManager = youtubeDLManager,
                    downloadRepository = downloadRepository,
                    downloadHistoryDao = downloadHistoryDao,
                    settingsPreferences = settingsPreferences
                )
            }
        }
    }
}
