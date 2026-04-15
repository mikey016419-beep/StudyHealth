package com.example.studyhealth.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 主题管理器
 * 
 * 用于管理应用的全局主题状态（浅色/深色模式）
 * 使用单例模式确保全局只有一个主题状态
 * 使用 Compose 的 mutableStateOf 实现响应式更新
 */
object ThemeManager {
    /**
     * 当前是否为深色主题
     * 使用 by 委托语法和 mutableStateOf，当值改变时会自动触发 UI 重组
     */
    var isDarkTheme by mutableStateOf(false)
    
    /**
     * 切换主题
     * 在浅色和深色主题之间切换
     */
    fun toggleTheme() {
        isDarkTheme = !isDarkTheme
    }
}

