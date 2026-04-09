package com.youtubedown.alootcold.ui.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Downloads : Screen("downloads")
    object History : Screen("history")
    object Settings : Screen("settings")
    object About : Screen("about")
}
