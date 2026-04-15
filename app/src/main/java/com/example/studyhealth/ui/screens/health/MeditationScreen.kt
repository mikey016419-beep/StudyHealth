package com.example.studyhealth.ui.screens.health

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.delay

enum class BreathPhase {
    INHALE,    // 吸气
    HOLD,      // 屏息
    EXHALE     // 呼气
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeditationScreen(navController: NavController) {
    var isRunning by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var currentPhase by remember { mutableStateOf(BreathPhase.INHALE) }
    var phaseSeconds by remember { mutableStateOf(4) }
    var totalCycles by remember { mutableStateOf(0) }
    var totalSeconds by remember { mutableStateOf(0) }
    val targetCycles = 15  // 3分钟约15个循环

    // 呼吸动画
    val infiniteTransition = rememberInfiniteTransition(label = "breath")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    // 呼吸计时逻辑
    LaunchedEffect(isRunning, isPaused) {
        if (isRunning && !isPaused) {
            while (totalCycles < targetCycles) {
                // 吸气阶段
                currentPhase = BreathPhase.INHALE
                phaseSeconds = 4
                repeat(4) {
                    delay(1000)
                    if (!isRunning || isPaused) return@LaunchedEffect
                    phaseSeconds--
                    totalSeconds++
                }

                // 屏息阶段
                currentPhase = BreathPhase.HOLD
                phaseSeconds = 4
                repeat(4) {
                    delay(1000)
                    if (!isRunning || isPaused) return@LaunchedEffect
                    phaseSeconds--
                    totalSeconds++
                }

                // 呼气阶段
                currentPhase = BreathPhase.EXHALE
                phaseSeconds = 4
                repeat(4) {
                    delay(1000)
                    if (!isRunning || isPaused) return@LaunchedEffect
                    phaseSeconds--
                    totalSeconds++
                }

                totalCycles++
            }

            // 完成
            isRunning = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Breath Meditation") },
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
                Text(
                    text = "Guided breathing exercise",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "4s inhale → 4s hold → 4s exhale",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 进度显示
                LinearProgressIndicator(
                    progress = { totalCycles.toFloat() / targetCycles },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "${totalCycles} / ${targetCycles} cycles",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 呼吸动画圆圈
            Box(
                modifier = Modifier.size(300.dp),
                contentAlignment = Alignment.Center
            ) {
                // 使用动画缩放的圆圈
                if (isRunning && !isPaused) {
                    Canvas(modifier = Modifier.size(300.dp * scale)) {
                        drawCircle(
                            color = when (currentPhase) {
                                BreathPhase.INHALE -> Color(0xFF6750A4)
                                BreathPhase.HOLD -> Color(0xFF7D5260)
                                BreathPhase.EXHALE -> Color(0xFF625B71)
                            },
                            alpha = 0.3f
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isRunning) {
                        Text(
                            text = when (currentPhase) {
                                BreathPhase.INHALE -> "Inhale"
                                BreathPhase.HOLD -> "Hold"
                                BreathPhase.EXHALE -> "Exhale"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        if (!isPaused) {
                            Text(
                                text = "$phaseSeconds",
                                style = MaterialTheme.typography.displayLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text(
                                text = "Paused",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(80.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = if (totalCycles >= targetCycles) "Exercise complete!" else "Ready to start",
                            style = MaterialTheme.typography.titleLarge,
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
                if (totalCycles >= targetCycles && !isRunning) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "🎉 Great!",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "You have completed ${totalSeconds / 60} minutes of breathing exercise",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Keep deep breathing, relax body and mind",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            totalCycles = 0
                            totalSeconds = 0
                            currentPhase = BreathPhase.INHALE
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Text("Start over", style = MaterialTheme.typography.titleMedium)
                    }
                } else if (!isRunning) {
                    // 介绍卡片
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
                                text = "Breathing exercise instructions",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "• Find a quiet and comfortable place\n" +
                                        "• Sit or lie down and relax\n" +
                                        "• Follow the on-screen prompts to breathe\n" +
                                        "• Exercise duration is about 3 minutes",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            isRunning = true
                            isPaused = false
                            totalCycles = 0
                            totalSeconds = 0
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
                            onClick = { isPaused = !isPaused },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                        ) {
                            Icon(
                                if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isPaused) "Resume" else "Pause")
                        }

                        Button(
                            onClick = {
                                isRunning = false
                                isPaused = false
                                totalCycles = 0
                                totalSeconds = 0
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

