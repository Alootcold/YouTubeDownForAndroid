plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.20"
    id("com.google.devtools.ksp") version "2.0.20-1.0.24"
}

android {
    namespace = "com.youtubedown.alootcold"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.youtubedown.alootcold"
        minSdk = 31
        targetSdk = 35
        versionCode = 2
        versionName = "2.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // AndroidX核心库
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.core:core-splashscreen:1.1.0-alpha02")

    // Lifecycle
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")

    // Activity Compose
    implementation("androidx.activity:activity-compose:1.8.2")

    // Compose BOM
    val composeBom = platform("androidx.compose:compose-bom:2024.02.00")
    implementation(composeBom)

    // Material 3
    implementation("androidx.compose.material3:material3")

    // UI工具预览
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // Navigation Compose (支持预测性返回)
    implementation("androidx.navigation:navigation-compose:2.8.0-alpha08")

    // 测试依赖
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")

    // ========== 新增依赖项 ==========

    // youtubedl-android 下载引擎 (支持YouTube等多平台视频下载)
    implementation("io.github.junkfood02.youtubedl-android:library:0.18.1")
    implementation("io.github.junkfood02.youtubedl-android:ffmpeg:0.18.1")

    // Material 3 (支持预测性返回动画的组件，版本1.3.0)
    implementation("androidx.compose.material3:material3:1.3.0")

    // Coil 图片加载库 (用于加载视频缩略图等网络图片)
    implementation("io.coil-kt:coil-compose:2.6.0")

    // Room Database (本地数据库存储下载历史等信息)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // DataStore 偏好设置存储 (用于保存用户设置和配置)
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Material Icons Extended (扩展图标库)
    implementation("androidx.compose.material:material-icons-extended:1.6.7")

    // Lifecycle ViewModel Compose (ViewModel与Compose集成)
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.0")

    // WorkManager (后台任务管理，用于后台下载功能)
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // Gson JSON解析 (用于解析API响应数据)
    implementation("com.google.code.gson:gson:2.10.1")
}
