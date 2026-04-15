package com.example.studyhealth.ui.screens.health

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.studyhealth.data.model.HealthLog
import com.example.studyhealth.viewmodel.HealthViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthRecordScreen(
    navController: NavController,
    viewModel: HealthViewModel = viewModel()
) {
    val context = LocalContext.current

    // 从 ViewModel 收集数据
    val todayWaterIntake by viewModel.todayWaterIntake.collectAsState()
    val targetWaterIntake = viewModel.targetWaterIntake
    val todayWaterRecords by viewModel.todayWaterRecords.collectAsState()
    val healthLogs by viewModel.healthLogs.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val operationState by viewModel.operationState.collectAsState()

    var showAddLogDialog by remember { mutableStateOf(false) }
    var showCustomWaterDialog by remember { mutableStateOf(false) }

    // 开始监听数据
    LaunchedEffect(Unit) {
        viewModel.startObservingTodayWaterRecords()
        viewModel.startObservingHealthLogs()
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
            is HealthViewModel.OperationState.Success -> {
                // 操作成功，可以显示提示（如果需要）
                viewModel.resetOperationState()
            }
            is HealthViewModel.OperationState.Error -> {
                // 错误已在 errorMessage 中处理
                viewModel.resetOperationState()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Health Record") },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 饮水记录卡片
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Today's Water",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "$todayWaterIntake / $targetWaterIntake ml",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            
                            Icon(
                                imageVector = Icons.Default.LocalDrink,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // 进度条
                        LinearProgressIndicator(
                            progress = { (todayWaterIntake.toFloat() / targetWaterIntake).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // 增加饮水按钮
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.addWaterRecord(100) },
                                modifier = Modifier.weight(1f),
                                enabled = operationState !is HealthViewModel.OperationState.Loading
                            ) {
                                Text("+ 100ml")
                            }
                            
                            Button(
                                onClick = { viewModel.addWaterRecord(200) },
                                modifier = Modifier.weight(1f),
                                enabled = operationState !is HealthViewModel.OperationState.Loading
                            ) {
                                Text("+ 200ml")
                            }
                            
                            Button(
                                onClick = { viewModel.addWaterRecord(300) },
                                modifier = Modifier.weight(1f),
                                enabled = operationState !is HealthViewModel.OperationState.Loading
                            ) {
                                Text("+ 300ml")
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        // 自定义饮水按钮
                        OutlinedButton(
                            onClick = { showCustomWaterDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = operationState !is HealthViewModel.OperationState.Loading
                        ) {
                            Text("Custom amount")
                        }
                        
                        if (todayWaterIntake >= targetWaterIntake) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "🎉 Great! Daily water goal achieved!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 健康日志标题和添加按钮
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Health Log",
                        style = MaterialTheme.typography.titleMedium
                    )
                    
                    FilledTonalButton(
                        onClick = { showAddLogDialog = true }
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Log")
                    }
                }
            }

            // 健康日志列表
            if (isLoading && healthLogs.isEmpty()) {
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
            } else if (healthLogs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No health logs",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(healthLogs) { log ->
                    HealthLogItem(
                        log = log,
                        onDelete = {
                            viewModel.deleteHealthLog(log.id)
                        }
                    )
                }
            }
        }
    }

    if (showAddLogDialog) {
        AddHealthLogDialog(
            onDismiss = { showAddLogDialog = false },
            onAdd = { status, note ->
                viewModel.createHealthLog(status, note)
                showAddLogDialog = false
            }
        )
    }

    if (showCustomWaterDialog) {
        CustomWaterDialog(
            onDismiss = { showCustomWaterDialog = false },
            onConfirm = { amount ->
                if (amount != 0) {
                    viewModel.addWaterRecord(amount)
                }
                showCustomWaterDialog = false
            }
        )
    }
}

@Composable
fun HealthLogItem(
    log: HealthLog,
    onDelete: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when (log.status) {
                HealthLog.HealthStatus.GOOD -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                HealthLog.HealthStatus.TIRED -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                HealthLog.HealthStatus.UNCOMFORTABLE -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when (log.status) {
                            HealthLog.HealthStatus.GOOD -> Icons.Default.SentimentSatisfied
                            HealthLog.HealthStatus.TIRED -> Icons.Default.SentimentNeutral
                            HealthLog.HealthStatus.UNCOMFORTABLE -> Icons.Default.SentimentDissatisfied
                        },
                        contentDescription = null,
                        tint = when (log.status) {
                            HealthLog.HealthStatus.GOOD -> MaterialTheme.colorScheme.primary
                            HealthLog.HealthStatus.TIRED -> MaterialTheme.colorScheme.secondary
                            HealthLog.HealthStatus.UNCOMFORTABLE -> MaterialTheme.colorScheme.error
                        }
                    )
                    
                    Text(
                        text = log.getStatusText(),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = log.note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = log.getDateTimeString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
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
            text = { Text("Are you sure you want to delete this health log?") },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomWaterDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var amountText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom Water Amount") },
        text = {
            Column {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { newValue ->
                        // 只允许输入数字
                        if (newValue.all { it.isDigit() }) {
                            amountText = newValue
                        }
                    },
                    label = { Text("Water amount (ml)") },
                    placeholder = { Text("Enter amount") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toIntOrNull() ?: 0
                    if (amount > 0) {
                        onConfirm(amount)
                    }
                },
                enabled = amountText.toIntOrNull()?.let { it > 0 } == true
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddHealthLogDialog(
    onDismiss: () -> Unit,
    onAdd: (HealthLog.HealthStatus, String) -> Unit
) {
    var status by remember { mutableStateOf(HealthLog.HealthStatus.GOOD) }
    var note by remember { mutableStateOf("") }
    var showStatusMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Health Log") },
        text = {
            Column {
                // 状态选择
                ExposedDropdownMenuBox(
                    expanded = showStatusMenu,
                    onExpandedChange = { showStatusMenu = it }
                ) {
                    OutlinedTextField(
                        value = when (status) {
                            HealthLog.HealthStatus.GOOD -> "Good"
                            HealthLog.HealthStatus.TIRED -> "Tired"
                            HealthLog.HealthStatus.UNCOMFORTABLE -> "Uncomfortable"
                        },
                        onValueChange = { },
                        readOnly = true,
                        label = { Text("Physical Status") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = showStatusMenu)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    
                    ExposedDropdownMenu(
                        expanded = showStatusMenu,
                        onDismissRequest = { showStatusMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Good") },
                            onClick = {
                                status = HealthLog.HealthStatus.GOOD
                                showStatusMenu = false
                            },
                            leadingIcon = {
                                Icon(Icons.Default.SentimentSatisfied, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Tired") },
                            onClick = {
                                status = HealthLog.HealthStatus.TIRED
                                showStatusMenu = false
                            },
                            leadingIcon = {
                                Icon(Icons.Default.SentimentNeutral, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Uncomfortable") },
                            onClick = {
                                status = HealthLog.HealthStatus.UNCOMFORTABLE
                                showStatusMenu = false
                            },
                            leadingIcon = {
                                Icon(Icons.Default.SentimentDissatisfied, contentDescription = null)
                            }
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note") },
                    placeholder = { Text("Record today's physical condition...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    maxLines = 5
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (note.isNotBlank()) {
                        onAdd(status, note)
                    }
                },
                enabled = note.isNotBlank()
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

