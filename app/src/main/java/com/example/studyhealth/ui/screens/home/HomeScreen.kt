package com.example.studyhealth.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.studyhealth.ui.navigation.Screen

/**
 * 主页界面
 * 
 * 采用底部导航栏设计，包含4个主要标签页：
 * 1. 学习 - 番茄专注、任务清单、学习笔记
 * 2. 健康 - 作息管理、健康记录、呼吸冥想
 * 3. 统计 - 数据可视化分析
 * 4. 我的 - 个人设置和反馈
 */

/**
 * 底部导航项定义
 * 
 * @property route 路由标识（仅用于内部标签切换，不是真实的导航路由）
 * @property title 显示标题
 * @property icon 图标
 */
sealed class BottomNavItem(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    object Study : BottomNavItem("home_study", "Study", Icons.Default.School)
    object Health : BottomNavItem("home_health", "Health", Icons.Default.Favorite)
    object Statistics : BottomNavItem("home_statistics", "Statistics", Icons.Default.Analytics)
    object Settings : BottomNavItem("home_settings", "Me", Icons.Default.Person)
}

/**
 * 主页界面 Composable
 * 
 * @param navController 导航控制器，用于跳转到其他页面
 * 
 * 使用 rememberSaveable 保存选中的标签索引，
 * 确保在导航到其他页面返回时保持标签状态
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController) {
    // 使用 rememberSaveable 保存选中的标签，防止返回时重置
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    
    // 底部导航栏的4个标签
    val bottomNavItems = listOf(
        BottomNavItem.Study,
        BottomNavItem.Health,
        BottomNavItem.Statistics,
        BottomNavItem.Settings
    )

    Scaffold(
        // 顶部应用栏：显示当前标签标题
        topBar = {
            TopAppBar(
                title = { Text(bottomNavItems[selectedTab].title) },
                actions = {
                    // 个人资料入口
                    IconButton(onClick = { navController.navigate(Screen.Profile.route) }) {
                        Icon(Icons.Default.Person, contentDescription = "Profile")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        // 底部导航栏：4个主要标签
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEachIndexed { index, item ->
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.title) },
                        label = { Text(item.title) },
                        selected = selectedTab == index,
                        onClick = { selectedTab = index }
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 根据选中的标签显示对应的内容
            when (selectedTab) {
                0 -> StudyTab(navController)  // 学习标签
                1 -> HealthTab(navController)  // 健康标签
                2 -> StatisticsTab(navController)  // 统计标签
                3 -> SettingsTab(navController)  // 我的标签
            }
        }
    }
}

/**
 * 学习标签页
 * 显示学习相关的功能入口
 */
@Composable
fun StudyTab(navController: NavController) {
    val studyItems = listOf(
        MenuItem("Pomodoro", "Stay focused, study efficiently", Icons.Default.Timer, Screen.Pomodoro.route),
        MenuItem("Task List", "Manage todos, stay organized", Icons.Default.CheckCircle, Screen.TaskList.route),
        MenuItem("Notes", "Record knowledge for review", Icons.Default.Note, Screen.Notes.route)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(studyItems) { item ->
            MenuListItem(item = item, onClick = { navController.navigate(item.route) })
        }
    }
}

/**
 * 健康标签页
 * 显示健康相关的功能入口
 */
@Composable
fun HealthTab(navController: NavController) {
    val healthItems = listOf(
        MenuItem("Sleep Schedule", "Track sleep, maintain routine", Icons.Default.Bedtime, Screen.Sleep.route),
        MenuItem("Health Record", "Water tracking, log body status", Icons.Default.LocalDrink, Screen.HealthRecord.route),
        MenuItem("Breath Meditation", "Relax body and mind, relieve stress", Icons.Default.SelfImprovement, Screen.Meditation.route)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(healthItems) { item ->
            MenuListItem(item = item, onClick = { navController.navigate(item.route) })
        }
    }
}

/**
 * 统计标签页
 * 显示数据统计功能入口
 */
@Composable
fun StatisticsTab(navController: NavController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MenuListItem(
            item = MenuItem(
                "Statistics",
                "View study and health analytics",
                Icons.Default.Analytics,
                Screen.Statistics.route
            ),
            onClick = { navController.navigate(Screen.Statistics.route) }
        )
    }
}

/**
 * 我的标签页
 * 显示个人设置和反馈入口
 */
@Composable
fun SettingsTab(navController: NavController) {
    val settingsItems = listOf(
        MenuItem("Profile", "View and edit personal info", Icons.Default.Person, Screen.Profile.route),
        MenuItem("Settings", "Notifications, theme and app config", Icons.Default.Settings, Screen.Settings.route),
        MenuItem("Feedback", "Submit suggestions and issues", Icons.Default.Feedback, Screen.Feedback.route)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(settingsItems) { item ->
            MenuListItem(item = item, onClick = { navController.navigate(item.route) })
        }
    }
}

/**
 * 菜单项数据类
 * 
 * @property title 标题
 * @property description 描述文字
 * @property icon 图标
 * @property route 跳转路由
 */
data class MenuItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val route: String
)

/**
 * 菜单列表项 Composable
 * 
 * 显示一个可点击的功能卡片
 * 包含图标、标题、描述和右侧箭头
 */
@Composable
fun MenuListItem(
    item: MenuItem,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

