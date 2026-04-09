package com.youtubedown.alootcold.ui.navigation

import android.content.Context
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.youtubedown.alootcold.data.database.DownloadHistoryDao
import com.youtubedown.alootcold.data.preferences.SettingsPreferences
import com.youtubedown.alootcold.data.repository.DownloadRepository
import com.youtubedown.alootcold.data.youtubedl.YoutubeDLManager
import com.youtubedown.alootcold.ui.components.FloatingBottomNavBar
import com.youtubedown.alootcold.ui.screen.AboutScreen
import com.youtubedown.alootcold.ui.screen.DownloadListScreen
import com.youtubedown.alootcold.ui.screen.HomeScreen
import com.youtubedown.alootcold.ui.screen.HistoryScreen
import com.youtubedown.alootcold.ui.screen.SettingsScreen
import com.youtubedown.alootcold.ui.theme.YouTubeDownTheme
import android.app.Activity

@Composable
fun YouTubeDownApp(
    navController: NavHostController = rememberNavController(),
    youtubeDLManager: YoutubeDLManager,
    downloadRepository: DownloadRepository,
    downloadHistoryDao: DownloadHistoryDao,
    settingsPreferences: SettingsPreferences
) {
    val context = LocalContext.current
    var selectedItemIndex by rememberSaveable { mutableIntStateOf(0) }
    val isPredictiveBackEnabled by PredictiveBackManager.isEnabled.collectAsState()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(currentRoute) {
        selectedItemIndex = when (currentRoute) {
            Screen.Home.route -> 0
            Screen.Downloads.route -> 1
            Screen.History.route -> 2
            else -> selectedItemIndex
        }
    }

    BackHandler(enabled = !isPredictiveBackEnabled) {
        if (!navController.popBackStack()) {
            (context as? Activity)?.finish()
        }
    }

    YouTubeDownTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                modifier = Modifier.fillMaxSize(),
                enterTransition = {
                    scaleIn(
                        initialScale = 0.9f,
                        transformOrigin = TransformOrigin(0.5f, 0.5f),
                        animationSpec = tween(300)
                    ) + fadeIn(animationSpec = tween(300))
                },
                exitTransition = {
                    scaleOut(
                        targetScale = 0.9f,
                        transformOrigin = TransformOrigin(0.5f, 0.5f),
                        animationSpec = tween(300)
                    ) + fadeOut(animationSpec = tween(300))
                },
                popEnterTransition = {
                    scaleIn(
                        initialScale = 0.9f,
                        transformOrigin = TransformOrigin(0.5f, 0.5f),
                        animationSpec = tween(300)
                    ) + fadeIn(animationSpec = tween(300))
                },
                popExitTransition = {
                    scaleOut(
                        targetScale = 0.9f,
                        transformOrigin = TransformOrigin(0.5f, 0.5f),
                        animationSpec = tween(300)
                    ) + fadeOut(animationSpec = tween(300))
                }
            ) {
                composable(Screen.Home.route) {
                    HomeScreen(
                        navController = navController,
                        youtubeDLManager = youtubeDLManager,
                        downloadRepository = downloadRepository
                    )
                }

                composable(Screen.Downloads.route) {
                    DownloadListScreen(
                        downloadRepository = downloadRepository,
                        onNavigateBack = {
                            selectedItemIndex = 0
                            navController.popBackStack()
                        },
                        onNavigateToHome = {
                            selectedItemIndex = 0
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Home.route) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Screen.History.route) {
                    HistoryScreen(
                        downloadHistoryDao = downloadHistoryDao,
                        onNavigateBack = {
                            selectedItemIndex = 0
                            navController.popBackStack()
                        }
                    )
                }

                composable(Screen.Settings.route) {
                    SettingsScreen(
                        navController = navController,
                        settingsPreferences = settingsPreferences,
                        youtubeDLManager = youtubeDLManager
                    )
                }

                composable(Screen.About.route) {
                    AboutScreen(
                        onNavigateBack = {
                            navController.popBackStack()
                        }
                    )
                }
            }

            FloatingBottomNavBar(
                selectedItemIndex = selectedItemIndex,
                onItemClick = { index ->
                    selectedItemIndex = index
                    when (index) {
                        0 -> navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                            launchSingleTop = true
                        }
                        1 -> navController.navigate(Screen.Downloads.route) {
                            popUpTo(Screen.Home.route)
                            launchSingleTop = true
                        }
                        2 -> navController.navigate(Screen.History.route) {
                            popUpTo(Screen.Home.route)
                            launchSingleTop = true
                        }
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter).offset(y = (-24).dp)
            )
        }
    }
}
