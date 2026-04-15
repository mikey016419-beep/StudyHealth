package com.example.studyhealth

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.studyhealth.ui.navigation.AppNavigation
import com.example.studyhealth.ui.theme.StudyHealthTheme

/**
 * 应用主 Activity
 * 
 * 学习与健康支持系统的入口 Activity
 * 使用 Jetpack Compose 构建 UI，不需要传统的 XML 布局文件
 * 
 * 功能：
 * 1. 启用边到边（Edge to Edge）显示模式
 * 2. 应用主题
 * 3. 初始化导航系统
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 启用边到边显示模式，让内容延伸到状态栏和导航栏后面
        enableEdgeToEdge()
        
        // 使用 Compose 设置界面内容
        setContent {
            // 应用自定义主题
            StudyHealthTheme {
                // Surface 提供背景色和形状
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // 初始化导航系统，这是整个应用的根 Composable
                    AppNavigation()
                }
            }
        }
    }
}