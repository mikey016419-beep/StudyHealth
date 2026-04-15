package com.example.studyhealth.ui.screens.health

import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.studyhealth.data.model.SleepRecord
import com.example.studyhealth.utils.SleepReminderTestHelper
import com.example.studyhealth.viewmodel.SleepViewModel
import java.util.Calendar

/**
 * 场景：用户添加一条睡眠记录
 * 1. 用户操作->点击“添加”按钮->填入睡眠时间 ->点击确认
 * 2. UI层-》onAdd回调触发=》viewModel.createSleepRecord(date, bedTime, wakeTime, duration)
 * 3. ViewModel 层=》验证输入数据=》创建 SleepRecord 对象=》SleepRepository.createSleepRecord(sleepRecord)
 * 4. Repository 层=》生成 UUID 作为记录 ID=》firestore.collection("sleepRecords").document(id).set(record).await()=》 数据写入 Firestore
 * 5. Firestore 数据库=》数据保存成功=》触发 addSnapshotListener 回调（因为之前监听了这个集合）
 * 6. Repository 层 (回调)=》 addSnapshotListener 被触发=》snapshot.toObjects(SleepRecord::class.java) 解析数据=》trySend(Result.success(records)) 发送到 Flow
 * 7. ViewModel 层 (收集 Flow)=》collectLatest { result -> ... } 接收到新数据=》_sleepRecords.value = records 更新状态
 * 8. UI 层 (响应式更新)=》sleepRecords.collectAsState() 检测到状态变化=》Compose 自动重组=》LazyColumn 显示新的睡眠记录列表
 * 9. 用户看到=》新添加的睡眠记录出现在列表中=》平均睡眠时长自动更新
 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepScreen(
    navController: NavController,
    viewModel: SleepViewModel = viewModel()
) {
    val context = LocalContext.current

    // 从 ViewModel 收集数据，核心机制：使用 collectAsState() 实现响应式 UI
    //collectAsState()：将 StateFlow 转换为 Compose 状态
    //by：委托属性，自动订阅
    //状态变化时，Compose 自动重组
    val sleepRecords by viewModel.sleepRecords.collectAsState()       // 睡眠记录列表
    val averageSleepDuration by viewModel.averageSleepDuration.collectAsState() // 平均时长
    val isLoading by viewModel.isLoading.collectAsState()             // 加载状态
    val errorMessage by viewModel.errorMessage.collectAsState()       // 错误信息
    val operationState by viewModel.operationState.collectAsState()   // 操作状态
    val reminderSettings by viewModel.reminderSettings.collectAsState() // 提醒设置
    val showTimePicker by viewModel.showTimePicker.collectAsState()    // 时间选择器

    var showAddDialog by remember { mutableStateOf(false) }

    //进入页面时执行一次，生命周期管理
    LaunchedEffect(Unit) {
        viewModel.startObservingSleepRecords()  // 开始监听数据
        viewModel.startObservingThisWeekSleepRecords() // 监听本周数据
        viewModel.loadReminderSettings() // 加载提醒设置
        viewModel.startObservingReminderSettings() // 开始实时监听提醒设置变化
    }

    // 监听错误消息
    LaunchedEffect(errorMessage) {
        errorMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            viewModel.clearErrorMessage()
        }
    }

    // 监听操作状态
    LaunchedEffect(operationState) {
        when (operationState) {
            is SleepViewModel.OperationState.Success -> {
                viewModel.resetOperationState()
            }
            is SleepViewModel.OperationState.Error -> {
                viewModel.resetOperationState()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sleep Schedule") },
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
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add record")
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 统计卡片
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bedtime,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Text(
                            text = "This week's average sleep",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        Text(
                            text = String.format("%.1f hours", averageSleepDuration),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            text = when {
                                averageSleepDuration >= 8.0 -> "Enough sleep, keep good habits!"
                                averageSleepDuration >= 7.0 -> "Sleep time is acceptable, could add a bit more"
                                else -> "Insufficient sleep, please rest"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // 作息提醒卡片
            item {
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        // 提醒开关
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sleep Reminder",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Switch(
                                checked = reminderSettings.enabled,
                                onCheckedChange = { enabled ->
                                    viewModel.toggleReminder(enabled)
                                }
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // 起床提醒
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = reminderSettings.enabled) {
                                    if (reminderSettings.enabled) {
                                        viewModel.showTimePicker(SleepViewModel.TimePickerType.WAKE_UP)
                                    }
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.WbSunny,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Wake up reminder")
                            }
                            Text(
                                text = reminderSettings.wakeUpTime,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (reminderSettings.enabled) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                }
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // 睡觉提醒
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = reminderSettings.enabled) {
                                    if (reminderSettings.enabled) {
                                        viewModel.showTimePicker(SleepViewModel.TimePickerType.BED_TIME)
                                    }
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.NightsStay,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Bedtime reminder")
                            }
                            Text(
                                text = reminderSettings.bedTime,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (reminderSettings.enabled) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                }
                            )
                        }
                        
                        // 测试按钮（仅用于开发测试）
                        Spacer(modifier = Modifier.height(16.dp))
                        Divider()
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Text(
                            text = "Test reminder (in 1 minute)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    SleepReminderTestHelper.setTestReminder(
                                        context,
                                        minutesFromNow = 1,
                                        type = "wake_up"
                                    )
                                    Toast.makeText(
                                        context,
                                        "Test wake up reminder set (in 1 minute)",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Test wake up", style = MaterialTheme.typography.bodySmall)
                            }
                            
                            Button(
                                onClick = {
                                    SleepReminderTestHelper.setTestReminder(
                                        context,
                                        minutesFromNow = 1,
                                        type = "bed_time"
                                    )
                                    Toast.makeText(
                                        context,
                                        "Test bedtime reminder set (in 1 minute)",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Test bedtime", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // 睡眠记录列表
            item {
                Text(
                    text = "Sleep records",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            if (isLoading && sleepRecords.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (sleepRecords.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No sleep records",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(sleepRecords) { record ->
                    SleepRecordItem(
                        record = record,
                        onDelete = {
                            viewModel.deleteSleepRecord(record.id)
                        }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddSleepRecordDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { date, bedTime, wakeTime, duration ->
                viewModel.createSleepRecord(date, bedTime, wakeTime, duration)
                showAddDialog = false
            }
        )
    }
    
    // 时间选择器对话框
    showTimePicker?.let { type ->
        val currentTime = when (type) {
            SleepViewModel.TimePickerType.WAKE_UP -> reminderSettings.wakeUpTime
            SleepViewModel.TimePickerType.BED_TIME -> reminderSettings.bedTime
        }
        val (hour, minute) = parseTimeString(currentTime)
        
        // 使用 LaunchedEffect 显示时间选择器
        LaunchedEffect(type) {
            val dialog = TimePickerDialog(
                context,
                { _, selectedHour, selectedMinute ->
                    val timeString = String.format("%02d:%02d", selectedHour, selectedMinute)
                    when (type) {
                        SleepViewModel.TimePickerType.WAKE_UP -> {
                            viewModel.updateWakeUpTime(timeString)
                        }
                        SleepViewModel.TimePickerType.BED_TIME -> {
                            viewModel.updateBedTime(timeString)
                        }
                    }
                    viewModel.hideTimePicker()
                },
                hour,
                minute,
                true // 24小时制
            )
            dialog.setOnDismissListener {
                viewModel.hideTimePicker()
            }
            dialog.show()
        }
    }
}

/**
 * 解析时间字符串为小时和分钟
 */
private fun parseTimeString(timeString: String): Pair<Int, Int> {
    val parts = timeString.split(":")
    if (parts.size != 2) return Pair(7, 0)
    return Pair(parts[0].toIntOrNull() ?: 7, parts[1].toIntOrNull() ?: 0)
}

@Composable
fun SleepRecordItem(
    record: SleepRecord,
    onDelete: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = record.getDateStringCN(),
                    style = MaterialTheme.typography.titleMedium
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.NightsStay,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = record.bedTime,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.WbSunny,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = record.wakeTime,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = "Sleep duration: ${record.duration} hours",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            
            IconButton(onClick = { showDeleteConfirm = true }) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Confirm Delete") },
            text = { Text("Are you sure you want to delete this sleep record?") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete()
                    showDeleteConfirm = false
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun AddSleepRecordDialog(
    onDismiss: () -> Unit,
    onAdd: (Long, String, String, Float) -> Unit
) {
    val context = LocalContext.current
    val calendar = remember { Calendar.getInstance() }
    
    // 默认时间：入睡时间 23:00，起床时间 07:00
    var bedHour by remember { mutableStateOf(23) }
    var bedMinute by remember { mutableStateOf(0) }
    var wakeHour by remember { mutableStateOf(7) }
    var wakeMinute by remember { mutableStateOf(0) }
    var selectedDate by remember { mutableStateOf(System.currentTimeMillis() - 86400000) } // 默认昨天
    
    var showBedTimePicker by remember { mutableStateOf(false) }
    var showWakeTimePicker by remember { mutableStateOf(false) }
    
    // 格式化时间为 HH:MM
    val bedTimeString = remember(bedHour, bedMinute) {
        String.format("%02d:%02d", bedHour, bedMinute)
    }
    val wakeTimeString = remember(wakeHour, wakeMinute) {
        String.format("%02d:%02d", wakeHour, wakeMinute)
    }
    
    // 时间选择器
    if (showBedTimePicker) {
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                bedHour = hourOfDay
                bedMinute = minute
                showBedTimePicker = false
            },
            bedHour,
            bedMinute,
            true // 24小时制
        ).show()
    }
    
    if (showWakeTimePicker) {
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                wakeHour = hourOfDay
                wakeMinute = minute
                showWakeTimePicker = false
            },
            wakeHour,
            wakeMinute,
            true // 24小时制
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Sleep Record") },
        text = {
            Column {
                Text(
                    text = "Please select sleep time",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // 入睡时间选择
                OutlinedTextField(
                    value = bedTimeString,
                    onValueChange = { }, // 只读，点击打开时间选择器
                    readOnly = true,
                    label = { Text("Bed time") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showBedTimePicker = true },
                    trailingIcon = {
                        IconButton(onClick = { showBedTimePicker = true }) {
                            Icon(Icons.Default.AccessTime, contentDescription = "Select time")
                        }
                    }
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // 起床时间选择
                OutlinedTextField(
                    value = wakeTimeString,
                    onValueChange = { }, // 只读，点击打开时间选择器
                    readOnly = true,
                    label = { Text("Wake up time") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showWakeTimePicker = true },
                    trailingIcon = {
                        IconButton(onClick = { showWakeTimePicker = true }) {
                            Icon(Icons.Default.AccessTime, contentDescription = "Select time")
                        }
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    // 计算睡眠时长
                    val bedMinutes = bedHour * 60 + bedMinute
                    val wakeMinutes = wakeHour * 60 + wakeMinute
                    val durationMinutes = if (wakeMinutes >= bedMinutes) {
                        wakeMinutes - bedMinutes
                    } else {
                        24 * 60 - bedMinutes + wakeMinutes
                    }
                    val duration = durationMinutes / 60.0f
                    
                    // 使用选择的日期（默认是昨天，因为通常记录的是昨晚的睡眠）
                    onAdd(selectedDate, bedTimeString, wakeTimeString, duration)
                }
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

