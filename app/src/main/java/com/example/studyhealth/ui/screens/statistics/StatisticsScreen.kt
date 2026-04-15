package com.example.studyhealth.ui.screens.statistics

import android.graphics.Color as AndroidColor
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.studyhealth.viewmodel.StatisticsViewModel
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter

/**
 * 数据统计屏幕
 * 
 * 使用 MPAndroidChart 库显示专业的图表
 * 包含学习数据和健康数据两个标签页
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    navController: NavController,
    viewModel: StatisticsViewModel = viewModel()
) {
    val context = LocalContext.current
    
    // 从 ViewModel 收集数据
    val weeklyFocusMinutes by viewModel.weeklyFocusMinutes.collectAsState()
    val taskCompletionRate by viewModel.taskCompletionRate.collectAsState()
    val completedTaskCount by viewModel.completedTaskCount.collectAsState()
    val uncompletedTaskCount by viewModel.uncompletedTaskCount.collectAsState()
    val totalFocusMinutes by viewModel.totalFocusMinutes.collectAsState()
    val averageDailyFocus by viewModel.averageDailyFocus.collectAsState()
    val weeklySleepHours by viewModel.weeklySleepHours.collectAsState()
    val averageSleepHours by viewModel.averageSleepHours.collectAsState()
    val weeklyWaterIntake by viewModel.weeklyWaterIntake.collectAsState()
    val averageWaterIntake by viewModel.averageWaterIntake.collectAsState()
    val healthStatusDistribution by viewModel.healthStatusDistribution.collectAsState()
    val isHealthDataLoading by viewModel.isHealthDataLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    
    // 开始监听统计数据
    LaunchedEffect(Unit) {
        viewModel.startObservingStatistics()
    }
    
    // 监听错误消息
    LaunchedEffect(errorMessage) {
        errorMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            viewModel.clearErrorMessage()
        }
    }
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Study", "Health")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Statistics") },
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
        ) {
            // Tab 选择器
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            // 内容
            when (selectedTab) {
                0 -> StudyStatistics(
                    weeklyFocusMinutes = weeklyFocusMinutes,
                    totalFocusMinutes = totalFocusMinutes,
                    averageDailyFocus = averageDailyFocus,
                    completedTaskCount = completedTaskCount,
                    uncompletedTaskCount = uncompletedTaskCount,
                    taskCompletionRate = taskCompletionRate,
                    isLoading = isLoading
                )
                1 -> HealthStatistics(
                    weeklySleepHours = weeklySleepHours,
                    averageSleepHours = averageSleepHours,
                    weeklyWaterIntake = weeklyWaterIntake,
                    averageWaterIntake = averageWaterIntake,
                    healthStatusDistribution = healthStatusDistribution,
                    isLoading = isHealthDataLoading
                )
            }
        }
    }
}

/**
 * 学习数据统计
 * 显示本周专注时长柱状图和任务完成率饼图
 */
@Composable
fun StudyStatistics(
    weeklyFocusMinutes: List<Float>,
    totalFocusMinutes: Int,
    averageDailyFocus: Int,
    completedTaskCount: Int,
    uncompletedTaskCount: Int,
    taskCompletionRate: Float,
    isLoading: Boolean
) {
    // 准备显示数据
    val weeklyFocusData = if (weeklyFocusMinutes.isEmpty()) {
        listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f)
    } else {
        weeklyFocusMinutes
    }
    val weekDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val totalFocusHours = totalFocusMinutes / 60f
    val avgFocusHours = averageDailyFocus / 60f

    val totalTasks = completedTaskCount + uncompletedTaskCount
    val completionRate = (taskCompletionRate * 100).toInt()

    if (isLoading && weeklyFocusMinutes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 本周统计卡片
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
                    Text(
                        text = "This week's study stats",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        StatItem(
                            label = "Total focus",
                            value = if (totalFocusMinutes >= 60) {
                                "${String.format("%.1f", totalFocusHours)} h"
                            } else {
                                "$totalFocusMinutes min"
                            }
                        )
                        StatItem(
                            label = "Daily avg focus",
                            value = if (averageDailyFocus >= 60) {
                                "${String.format("%.1f", avgFocusHours)} h"
                            } else {
                                "$averageDailyFocus min"
                            }
                        )
                    }
                }
            }
        }

        // 专注时长柱状图（使用 MPAndroidChart）
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Daily focus (minutes)",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    MPBarChart(
                        data = weeklyFocusData,
                        labels = weekDays,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                    )
                }
            }
        }

        // 任务完成率饼图（使用 MPAndroidChart）
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Task completion rate",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (totalTasks > 0) {
                        MPPieChart(
                            completedCount = completedTaskCount,
                            uncompletedCount = uncompletedTaskCount,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No task data",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // 统计信息
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Completed",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$completedTaskCount",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Incomplete",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$uncompletedTaskCount",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Completion rate",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$completionRate%",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 健康数据统计
 * 显示本周饮水量和睡眠时长折线图
 */
@Composable
fun HealthStatistics(
    weeklySleepHours: List<Float> = emptyList(),
    averageSleepHours: Double = 0.0,
    weeklyWaterIntake: List<Float> = emptyList(),
    averageWaterIntake: Int = 0,
    healthStatusDistribution: Triple<Int, Int, Int> = Triple(0, 0, 0),
    isLoading: Boolean = false
) {
    val weekDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    val avgWater = averageWaterIntake
    val avgSleep = averageSleepHours
    
    // 准备睡眠数据，如果为空则使用默认值
    val sleepData = if (weeklySleepHours.isEmpty()) {
        listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f)
    } else {
        weeklySleepHours
    }
    
    // 准备饮水数据，如果为空则使用默认值
    val waterData = if (weeklyWaterIntake.isEmpty()) {
        listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f)
    } else {
        weeklyWaterIntake
    }

    val (goodDays, tiredDays, uncomfortableDays) = healthStatusDistribution

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 本周统计卡片
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "This week's health stats",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        StatItem(
                            label = "Daily avg water",
                            value = "$avgWater ml"
                        )
                        StatItem(
                            label = "Daily avg sleep",
                            value = if (avgSleep > 0) {
                                "${String.format("%.1f", avgSleep)} h"
                            } else {
                                "No data"
                            }
                        )
                    }
                }
            }
        }

        // 日均饮水量折线图（使用 MPAndroidChart）
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Daily water intake (ml)",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isLoading && waterData.all { it == 0f }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else if (waterData.all { it == 0f }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No water data",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        MPLineChart(
                            data = waterData,
                            labels = weekDays,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp),
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        // 睡眠时长折线图（使用 MPAndroidChart）
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Daily sleep (hours)",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isLoading && sleepData.all { it == 0f }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else if (sleepData.all { it == 0f }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No sleep data",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        MPLineChart(
                            data = sleepData,
                            labels = weekDays,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // 健康状态统计
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Health status distribution",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HealthStatusItem("Good", goodDays, "good")
                        HealthStatusItem("Tired", tiredDays, "tired")
                        HealthStatusItem("Uncomfortable", uncomfortableDays, "uncomfortable")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Summary: ${goodDays} good, ${tiredDays} tired, ${uncomfortableDays} uncomfortable",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }
}

/**
 * MPAndroidChart 柱状图组件
 * 
 * @param data 每天的数据值
 * @param labels X轴标签（星期几）
 * @param modifier 修饰符
 */
@Composable
fun MPBarChart(
    data: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f).toArgb()

    AndroidView(
        modifier = modifier,
        factory = { context ->
            BarChart(context).apply {
                // 基本配置
                description.isEnabled = false
                legend.isEnabled = false
                setDrawGridBackground(false)
                setDrawBorders(false)
                setTouchEnabled(true)
                isDragEnabled = true
                setScaleEnabled(false)
                setPinchZoom(false)
                
                // X轴配置
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    setDrawGridLines(false)
                    granularity = 1f
                    valueFormatter = IndexAxisValueFormatter(labels)
                    setTextColor(textColor)
                    setTextSize(10f)
                }
                
                // 左Y轴配置
                axisLeft.apply {
                    setDrawGridLines(true)
                    setGridColor(gridColor)
                    setTextColor(textColor)
                    setTextSize(10f)
                    axisMinimum = 0f
                    setDrawAxisLine(false)
                }
                
                // 右Y轴禁用
                axisRight.isEnabled = false
                
                // 动画效果
                animateY(800)
            }
        },
        update = { chart ->
            // 准备数据
            val entries = data.mapIndexed { index, value ->
                BarEntry(index.toFloat(), value)
            }
            
            val dataSet = BarDataSet(entries, "Focus duration").apply {
                color = primaryColor
                valueTextColor = textColor
                valueTextSize = 10f
                setDrawValues(true)
                // 自定义值格式化器
                valueFormatter = object : ValueFormatter() {
                    override fun getFormattedValue(value: Float): String {
                        return if (value > 0) "${value.toInt()}" else ""
                    }
                }
            }
            
            chart.data = BarData(dataSet).apply {
                barWidth = 0.7f
            }
            
            chart.invalidate() // 刷新图表
        }
    )
}

/**
 * MPAndroidChart 折线图组件
 * 
 * @param data 每天的数据值
 * @param labels X轴标签（星期几）
 * @param modifier 修饰符
 * @param color 折线颜色
 */
@Composable
fun MPLineChart(
    data: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val lineColor = color.toArgb()
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f).toArgb()

    AndroidView(
        modifier = modifier,
        factory = { context ->
            LineChart(context).apply {
                // 基本配置
                description.isEnabled = false
                legend.isEnabled = false
                setDrawGridBackground(false)
                setDrawBorders(false)
                setTouchEnabled(true)
                isDragEnabled = true
                setScaleEnabled(false)
                setPinchZoom(false)
                
                // X轴配置
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    setDrawGridLines(false)
                    granularity = 1f
                    valueFormatter = IndexAxisValueFormatter(labels)
                    setTextColor(textColor)
                    setTextSize(10f)
                }
                
                // 左Y轴配置
                axisLeft.apply {
                    setDrawGridLines(true)
                    setGridColor(gridColor)
                    setTextColor(textColor)
                    setTextSize(10f)
                    setDrawAxisLine(false)
                }
                
                // 右Y轴禁用
                axisRight.isEnabled = false
                
                // 动画效果
                animateX(800)
            }
        },
        update = { chart ->
            // 准备数据
            val entries = data.mapIndexed { index, value ->
                Entry(index.toFloat(), value)
            }
            
            val dataSet = LineDataSet(entries, "Data").apply {
                this.color = lineColor
                valueTextColor = textColor
                valueTextSize = 10f
                lineWidth = 2.5f
                setDrawCircles(true)
                circleRadius = 4f
                setCircleColor(lineColor)
                setDrawCircleHole(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER // 平滑曲线
                setDrawFilled(true) // 填充区域
                fillColor = lineColor
                fillAlpha = 50
                setDrawValues(true)
                // 自定义值格式化器
                valueFormatter = object : ValueFormatter() {
                    override fun getFormattedValue(value: Float): String {
                        return if (value >= 100) {
                            "${value.toInt()}"
                        } else {
                            String.format("%.1f", value)
                        }
                    }
                }
            }
            
            chart.data = LineData(dataSet)
            chart.invalidate() // 刷新图表
        }
    )
}

/**
 * MPAndroidChart 饼图组件
 * 
 * @param completedCount 已完成任务数
 * @param uncompletedCount 未完成任务数
 * @param modifier 修饰符
 */
@Composable
fun MPPieChart(
    completedCount: Int,
    uncompletedCount: Int,
    modifier: Modifier = Modifier
) {
    val completedColor = MaterialTheme.colorScheme.primary.toArgb()
    val uncompletedColor = MaterialTheme.colorScheme.secondaryContainer.toArgb()
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()

    AndroidView(
        modifier = modifier,
        factory = { context ->
            PieChart(context).apply {
                // 基本配置
                description.isEnabled = false
                isDrawHoleEnabled = true
                holeRadius = 58f
                transparentCircleRadius = 61f
                setDrawCenterText(true)
                setCenterTextSize(16f)
                setTouchEnabled(true)
                
                // 图例配置
                legend.apply {
                    isEnabled = true
                    setTextSize(12f)
                    setTextColor(textColor)
                    verticalAlignment = com.github.mikephil.charting.components.Legend.LegendVerticalAlignment.CENTER
                    horizontalAlignment = com.github.mikephil.charting.components.Legend.LegendHorizontalAlignment.RIGHT
                    orientation = com.github.mikephil.charting.components.Legend.LegendOrientation.VERTICAL
                    setDrawInside(false)
                }
                
                // 动画效果
                animateY(1000)
            }
        },
        update = { chart ->
            // 准备数据
            val entries = mutableListOf<PieEntry>()
            if (completedCount > 0) {
                entries.add(PieEntry(completedCount.toFloat(), "Completed"))
            }
            if (uncompletedCount > 0) {
                entries.add(PieEntry(uncompletedCount.toFloat(), "Incomplete"))
            }
            
            if (entries.isNotEmpty()) {
                val dataSet = PieDataSet(entries, "").apply {
                    colors = listOf(completedColor, uncompletedColor)
                    valueTextColor = AndroidColor.WHITE
                    valueTextSize = 12f
                    sliceSpace = 3f
                    selectionShift = 5f
                    // 自定义值格式化器
                    valueFormatter = object : ValueFormatter() {
                        override fun getFormattedValue(value: Float): String {
                            return "${value.toInt()}"
                        }
                    }
                }
                
                chart.data = PieData(dataSet)
                
                // 设置中心文字
                val total = completedCount + uncompletedCount
                val percentage = if (total > 0) (completedCount * 100 / total) else 0
                chart.centerText = "Completion\n$percentage%"
                chart.setCenterTextColor(textColor)
            }
            
            chart.invalidate() // 刷新图表
        }
    )
}

/**
 * 统计项显示组件
 */
@Composable
fun StatItem(label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * 健康状态项显示组件
 */
@Composable
fun HealthStatusItem(label: String, days: Int, colorType: String) {
    val color = when (colorType) {
        "good" -> MaterialTheme.colorScheme.primary
        "tired" -> MaterialTheme.colorScheme.secondary
        "uncomfortable" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(12.dp)) {
                    drawCircle(color = color)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }

        Text(
            text = "$days days",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
