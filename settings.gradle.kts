pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    resolutionStrategy {
        plugins {
            id("com.google.devtools.ksp") version "2.0.20-1.0.24"
        }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // JitPack仓库 (用于获取GitHub开源库，如youtubedl-android)
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "YouTubeDown"
include(":app")
