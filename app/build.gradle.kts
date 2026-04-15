plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.studyhealth"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.studyhealth"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    
    // Jetpack Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)
    
    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // ViewModel for Compose - 用于在 Compose 中创建和管理 ViewModel
    // 这个依赖是必需的，因为我们使用了 viewModel() 函数来创建 ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.6.1")

    // Firebase BOM (Bill of Materials) - 统一管理所有 Firebase 库的版本
    // 使用 BOM 的好处：所有 Firebase 库自动使用兼容的版本，避免版本冲突
    implementation(platform("com.google.firebase:firebase-bom:34.8.0"))


    implementation("com.google.firebase:firebase-storage")

    // TODO: Add the dependencies for Firebase products you want to use
    // When using the BoM, don't specify versions in Firebase dependencies
    implementation("com.google.firebase:firebase-analytics")

    // Firebase Authentication - 用于用户登录认证
    // 支持多种登录方式：邮箱密码、手机号、Google、Facebook 等
    // 我们这里主要使用邮箱密码登录
    implementation("com.google.firebase:firebase-auth")

    // Cloud Firestore - Firebase 的 NoSQL 数据库
    // 用于存储用户信息（如昵称等）
    // 注意：密码不会存储在 Firestore 中，由 Firebase Authentication 管理
    implementation("com.google.firebase:firebase-firestore")

    // Kotlin 协程扩展 - 用于在协程中使用 Firebase Task
    // 这个库提供了 await() 扩展函数，可以将 Firebase 的 Task 转换为 Kotlin 协程
    // 类似于 C# 中的 await，让异步代码更易读
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")

    // MPAndroidChart - 强大的 Android 图表库
    // 支持柱状图、折线图、饼图等多种图表类型
    // 内置动画、缩放、平移等交互功能
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")
}