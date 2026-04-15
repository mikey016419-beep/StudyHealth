package com.example.studyhealth.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.studyhealth.data.repository.AuthRepository
import com.example.studyhealth.ui.screens.auth.LoginScreen
import com.example.studyhealth.ui.screens.auth.ProfileScreen
import com.example.studyhealth.ui.screens.auth.RegisterScreen
import com.example.studyhealth.ui.screens.health.HealthRecordScreen
import com.example.studyhealth.ui.screens.health.MeditationScreen
import com.example.studyhealth.ui.screens.health.SleepScreen
import com.example.studyhealth.ui.screens.home.HomeScreen
import com.example.studyhealth.ui.screens.settings.FeedbackScreen
import com.example.studyhealth.ui.screens.settings.SettingsScreen
import com.example.studyhealth.ui.screens.statistics.StatisticsScreen
import com.example.studyhealth.ui.screens.study.NotesScreen
import com.example.studyhealth.ui.screens.study.PomodoroScreen
import com.example.studyhealth.ui.screens.study.TaskListScreen

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController()
) {
    // 应用启动时检查登录状态
    LaunchedEffect(Unit) {
        // 检查是否已登录
        val isLoggedIn = AuthRepository.isLoggedIn()
        if (isLoggedIn) {
            // 如果已登录，导航到主页并清除登录页面
            navController.navigate(Screen.Home.route) {
                // 清除登录页面，避免用户按返回键回到登录页
                popUpTo(0) { inclusive = true }
            }
        }
    }
    
    NavHost(
        navController = navController,
        startDestination = Screen.Login.route
    ) {
        // 认证模块
        composable(Screen.Login.route) {
            LoginScreen(navController = navController)
        }
        composable(Screen.Register.route) {
            RegisterScreen(navController = navController)
        }
        composable(Screen.Profile.route) {
            ProfileScreen(navController = navController)
        }
        
        // 主页
        composable(Screen.Home.route) {
            HomeScreen(navController = navController)
        }
        
        // 学习管理模块
        composable(Screen.Pomodoro.route) {
            PomodoroScreen(navController = navController)
        }
        composable(Screen.TaskList.route) {
            TaskListScreen(navController = navController)
        }
        composable(Screen.Notes.route) {
            NotesScreen(navController = navController)
        }
        
        // 健康管理模块
        composable(Screen.Sleep.route) {
            SleepScreen(navController = navController)
        }
        composable(Screen.HealthRecord.route) {
            HealthRecordScreen(navController = navController)
        }
        composable(Screen.Meditation.route) {
            MeditationScreen(navController = navController)
        }
        
        // 数据统计模块
        composable(Screen.Statistics.route) {
            StatisticsScreen(navController = navController)
        }
        
        // 系统设置模块
        composable(Screen.Settings.route) {
            SettingsScreen(navController = navController)
        }
        composable(Screen.Feedback.route) {
            FeedbackScreen(navController = navController)
        }
    }
}

