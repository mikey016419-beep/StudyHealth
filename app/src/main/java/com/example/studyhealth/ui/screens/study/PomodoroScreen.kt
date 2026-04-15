package com.example.studyhealth.ui.screens.study

import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyhealth.viewmodel.PomodoroViewModel
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PomodoroScreen(
    navController: NavController,
    viewModel: PomodoroViewModel = viewModel()
) {
    val context = LocalContext.current
    val errorMessage by viewModel.errorMessage.collectAsState()
    val todayStatistics by viewModel.todayStatistics.collectAsState()
    
    // 监听错误消息
    LaunchedEffect(errorMessage) {
        errorMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            viewModel.clearErrorMessage()
        }
    }
    
    // 开始监听专注记录
    LaunchedEffect(Unit) {
        viewModel.startObservingSessions()
    }
    var focusMinutes by remember { mutableStateOf(25) }
    var breakMinutes by remember { mutableStateOf(5) }
    var currentSeconds by remember { mutableStateOf(focusMinutes * 60) }
    var isRunning by remember { mutableStateOf(false) }
    var isPause by remember { mutableStateOf(false) }
    var isFocusMode by remember { mutableStateOf(true) }
    
    // 追踪实际的开始时间和初始时长
    var sessionStartTime by remember { mutableStateOf(0L) }
    var initialSeconds by remember { mutableStateOf(0) }

    // 保存当前会话的函数
    fun saveCurrentSession(isCompleted: Boolean) {
        if (sessionStartTime > 0 && isFocusMode) {
            val endTime = System.currentTimeMillis()
            val actualDuration = ((initialSeconds - currentSeconds) / 60).coerceAtLeast(1) // 至少1分钟
            
            viewModel.saveSession(
                startTime = sessionStartTime,
                endTime = endTime,
                duration = actualDuration,
                isCompleted = isCompleted,
                type = "FOCUS"
            )
        }
        sessionStartTime = 0L
        initialSeconds = 0
    }

    // 计时器逻辑
    LaunchedEffect(isRunning, isPause) {
        if (isRunning && !isPause) {
            while (currentSeconds > 0) {
                delay(1000)
                currentSeconds--
                
                if (currentSeconds == 0) {
                    // 时间到
                    if (isFocusMode) {
                        // 专注时间结束，保存完成的记录
                        saveCurrentSession(isCompleted = true)
                        isFocusMode = false
                        currentSeconds = breakMinutes * 60
                    } else {
                        isFocusMode = true
                        currentSeconds = focusMinutes * 60
                    }
                    isRunning = false
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pomodoro") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 状态指示
                Text(
                    text = if (isFocusMode) "Focus time" else "Break time",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isFocusMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // 显示今日统计数据（从Firebase读取）
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Today completed: ${todayStatistics.completedSessions} Pomodoros",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (todayStatistics.totalMinutes > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Today focus: ${todayStatistics.totalMinutes} min",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
            
            // 圆形计时器
            Box(
                modifier = Modifier.size(280.dp),
                contentAlignment = Alignment.Center
            ) {
                val totalSeconds = if (isFocusMode) focusMinutes * 60 else breakMinutes * 60
                val progress = currentSeconds.toFloat() / totalSeconds
                
                CircularTimer(
                    progress = progress,
                    color = if (isFocusMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                )
                
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = formatTime(currentSeconds),
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    if (isRunning) {
                        Text(
                            text = if (isPause) "Paused" else "Running",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
            // 控制按钮
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!isRunning) {
                    // 时间设置卡片
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "Time settings",
                                style = MaterialTheme.typography.titleMedium
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // 专注时长
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Focus duration")
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { if (focusMinutes > 5) focusMinutes -= 5 }) {
                                        Text("-", style = MaterialTheme.typography.headlineSmall)
                                    }
                                    Text(
                                        text = "$focusMinutes min",
                                        modifier = Modifier.width(80.dp),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    IconButton(onClick = { if (focusMinutes < 60) focusMinutes += 5 }) {
                                        Text("+", style = MaterialTheme.typography.headlineSmall)
                                    }
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // 休息时长
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Break duration")
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { if (breakMinutes > 3) breakMinutes -= 1 }) {
                                        Text("-", style = MaterialTheme.typography.headlineSmall)
                                    }
                                    Text(
                                        text = "$breakMinutes min",
                                        modifier = Modifier.width(80.dp),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    IconButton(onClick = { if (breakMinutes < 30) breakMinutes += 1 }) {
                                        Text("+", style = MaterialTheme.typography.headlineSmall)
                                    }
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    // 开始按钮
                    Button(
                        onClick = {
                            isRunning = true
                            isPause = false
                            currentSeconds = focusMinutes * 60
                            isFocusMode = true
                            // 记录开始时间和初始秒数
                            sessionStartTime = System.currentTimeMillis()
                            initialSeconds = currentSeconds
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Start", style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    // 暂停/继续和停止按钮
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedButton(
                            onClick = { isPause = !isPause },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                        ) {
                            Icon(
                                if (isPause) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isPause) "Resume" else "Pause")
                        }
                        
                        Button(
                            onClick = {
                                // 保存未完成的记录
                                saveCurrentSession(isCompleted = false)
                                isRunning = false
                                isPause = false
                                currentSeconds = focusMinutes * 60
                                isFocusMode = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Stop")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CircularTimer(
    progress: Float,
    color: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 20.dp.toPx()
        val size = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)
        
        // 背景圆
        drawArc(
            color = color.copy(alpha = 0.1f),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = size,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
        
        // 进度圆
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * progress,
            useCenter = false,
            topLeft = topLeft,
            size = size,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
    }
}

fun formatTime(seconds: Int): String {
    val minutes = seconds / 60
    val secs = seconds % 60
    return String.format("%02d:%02d", minutes, secs)
}

