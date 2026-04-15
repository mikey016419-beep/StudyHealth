package com.example.studyhealth.ui.navigation

/**
 * 应用路由定义
 * 
 * 使用密封类（sealed class）定义所有导航路由
 * 密封类的优势：
 * 1. 类型安全：编译时检查路由是否存在
 * 2. 穷举性：when 表达式可以检查是否覆盖所有情况
 * 3. 清晰的层级结构
 */
sealed class Screen(val route: String) {
    // ============ 认证模块 ============
    object Login : Screen("login")  // 登录界面
    object Register : Screen("register")  // 注册界面
    object Profile : Screen("profile")  // 个人资料界面
    
    // ============ 主界面 ============
    object Home : Screen("home")  // 主页（包含底部导航栏）
    
    // ============ 学习管理模块 ============
    object Pomodoro : Screen("pomodoro")  // 番茄专注界面
    object TaskList : Screen("task_list")  // 任务清单界面
    // 任务详情（带参数路由，用于查看/编辑特定任务）
    object TaskDetail : Screen("task_detail/{taskId}") {
        fun createRoute(taskId: String) = "task_detail/$taskId"
    }
    object Notes : Screen("notes")  // 学习笔记列表界面
    // 笔记详情（带参数路由，用于查看/编辑特定笔记）
    object NoteDetail : Screen("note_detail/{noteId}") {
        fun createRoute(noteId: String) = "note_detail/$noteId"
    }
    
    // ============ 健康管理模块 ============
    object Sleep : Screen("sleep")  // 作息管理界面
    object HealthRecord : Screen("health_record")  // 健康记录界面
    object Meditation : Screen("meditation")  // 呼吸冥想界面
    
    // ============ 数据统计模块 ============
    object Statistics : Screen("statistics")  // 数据统计界面
    
    // ============ 系统设置模块 ============
    object Settings : Screen("settings")  // 系统设置界面
    object Feedback : Screen("feedback")  // 意见反馈界面
}

