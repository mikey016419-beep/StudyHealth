package com.example.studyhealth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyhealth.data.repository.AuthRepository
import com.example.studyhealth.data.repository.FocusSessionRepository
import com.example.studyhealth.data.repository.HealthRepository
import com.example.studyhealth.data.repository.SleepRepository
import com.example.studyhealth.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * 统计数据 ViewModel
 * 
 * 负责计算和管理学习数据的统计信息
 */
class StatisticsViewModel : ViewModel() {

    // 本周每日专注时长（分钟）
    private val _weeklyFocusMinutes = MutableStateFlow<List<Float>>(emptyList())
    val weeklyFocusMinutes: StateFlow<List<Float>> = _weeklyFocusMinutes.asStateFlow()

    // 任务完成率（已完成任务数/总任务数）
    private val _taskCompletionRate = MutableStateFlow(0f)
    val taskCompletionRate: StateFlow<Float> = _taskCompletionRate.asStateFlow()

    // 已完成和未完成任务数
    private val _completedTaskCount = MutableStateFlow(0)
    val completedTaskCount: StateFlow<Int> = _completedTaskCount.asStateFlow()
    
    private val _uncompletedTaskCount = MutableStateFlow(0)
    val uncompletedTaskCount: StateFlow<Int> = _uncompletedTaskCount.asStateFlow()

    // 本周总专注时长（分钟）
    private val _totalFocusMinutes = MutableStateFlow(0)
    val totalFocusMinutes: StateFlow<Int> = _totalFocusMinutes.asStateFlow()

    // 本周平均每日专注时长（分钟）
    private val _averageDailyFocus = MutableStateFlow(0)
    val averageDailyFocus: StateFlow<Int> = _averageDailyFocus.asStateFlow()

    // 错误消息
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // 加载状态
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    // ============ 健康数据统计 ============
    
    // 本周每日睡眠时长（小时）
    private val _weeklySleepHours = MutableStateFlow<List<Float>>(emptyList())
    val weeklySleepHours: StateFlow<List<Float>> = _weeklySleepHours.asStateFlow()
    
    // 本周平均睡眠时长（小时）
    private val _averageSleepHours = MutableStateFlow(0.0)
    val averageSleepHours: StateFlow<Double> = _averageSleepHours.asStateFlow()
    
    // 健康数据加载状态
    private val _isHealthDataLoading = MutableStateFlow(false)
    val isHealthDataLoading: StateFlow<Boolean> = _isHealthDataLoading.asStateFlow()
    
    // 本周每日饮水量（毫升）
    private val _weeklyWaterIntake = MutableStateFlow<List<Float>>(emptyList())
    val weeklyWaterIntake: StateFlow<List<Float>> = _weeklyWaterIntake.asStateFlow()
    
    // 本周平均饮水量（毫升）
    private val _averageWaterIntake = MutableStateFlow(0)
    val averageWaterIntake: StateFlow<Int> = _averageWaterIntake.asStateFlow()
    
    // 健康状态分布（良好、疲劳、不适的天数）
    private val _healthStatusDistribution = MutableStateFlow(Triple(0, 0, 0))
    val healthStatusDistribution: StateFlow<Triple<Int, Int, Int>> = _healthStatusDistribution.asStateFlow()

    /**
     * 开始监听并计算统计数据
     */
    fun startObservingStatistics() {
        observeFocusSessions()
        observeTasks()
        observeSleepRecords()
        observeWaterRecords()
        observeHealthLogs()
    }

    /**
     * 监听专注会话记录并计算统计数据
     */
    private fun observeFocusSessions() {
        viewModelScope.launch {
            _isLoading.value = true
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in"
                _isLoading.value = false
                return@launch
            }

            FocusSessionRepository.getFocusSessionsStream(userId).collectLatest { result ->
                result.onSuccess { sessions ->
                    // 调试日志
                    android.util.Log.d("StatisticsViewModel", "收到 ${sessions.size} 条专注记录")
                    
                    // 统计所有专注类型的会话（包括完成和未完成的）
                    // 只过滤出专注类型（FOCUS），不过滤完成状态
                    val focusSessions = sessions.filter { it.type == "FOCUS" }
                    android.util.Log.d("StatisticsViewModel", "过滤后有 ${focusSessions.size} 条FOCUS记录")
                    
                    // 计算本周每日专注时长
                    val weeklyData = calculateWeeklyFocusMinutes(focusSessions)
                    android.util.Log.d("StatisticsViewModel", "本周数据: $weeklyData")
                    _weeklyFocusMinutes.value = weeklyData
                    
                    // 计算本周总时长和平均时长
                    val total = weeklyData.sum().toInt()
                    _totalFocusMinutes.value = total
                    _averageDailyFocus.value = if (weeklyData.isNotEmpty()) total / 7 else 0
                    
                    android.util.Log.d("StatisticsViewModel", "总时长: $total 分钟")
                    
                    _isLoading.value = false
                }.onFailure { error ->
                    android.util.Log.e("StatisticsViewModel", "加载失败: ${error.message}", error)
                    _errorMessage.value = error.localizedMessage ?: "Failed to load focus records"
                    _isLoading.value = false
                }
            }
        }
    }

    /**
     * 监听任务并计算完成率
     */
    private fun observeTasks() {
        viewModelScope.launch {
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in"
                return@launch
            }

            TaskRepository.getTasksStream(userId).collectLatest { result ->
                result.onSuccess { tasks ->
                    val completedCount = tasks.count { it.completed }
                    val totalCount = tasks.size
                    
                    _completedTaskCount.value = completedCount
                    _uncompletedTaskCount.value = totalCount - completedCount
                    
                    _taskCompletionRate.value = if (totalCount > 0) {
                        completedCount.toFloat() / totalCount.toFloat()
                    } else {
                        0f
                    }
                }.onFailure { error ->
                    _errorMessage.value = error.localizedMessage ?: "Failed to load task list"
                }
            }
        }
    }

    /**
     * 计算本周每日专注时长（从周一到周日）
     */
    private fun calculateWeeklyFocusMinutes(sessions: List<com.example.studyhealth.data.model.FocusSession>): List<Float> {
        val calendar = Calendar.getInstance()

        // 修复：正确获取本周一的开始时间（无论当前是周几，都定位到本周一0点）
        // 1. 先获取当前是周几（1=周日，2=周一，3=周二...7=周六）
        val currentDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        // 2. 计算需要回退的天数，确保定位到本周一
        // - 周一（2）：回退0天；周二（3）：回退1天；...；周日（1）：回退6天
        val daysToSubtract = when (currentDayOfWeek) {
            Calendar.SUNDAY -> 6  // 周日，回退6天到本周一
            else -> currentDayOfWeek - Calendar.MONDAY  // 周一到周六，回退对应天数
        }
        calendar.add(Calendar.DAY_OF_MONTH, -daysToSubtract)
        // 3. 设置为周一的0点0分0秒
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val weekStartTime = calendar.timeInMillis

        // 按天分组统计（0=周一，6=周日）
        val dailyMinutes = mutableMapOf<Int, Float>().apply {
            for (i in 0 until 7) {
                this[i] = 0f
            }
        }

        sessions.forEach { session ->
            // 只有本周的记录才会被统计（时间戳 >= 本周一0点）
            if (session.startTime >= weekStartTime) {
                val dayOfWeek = getDayOfWeekIndex(session.startTime)
                dailyMinutes[dayOfWeek] = (dailyMinutes[dayOfWeek] ?: 0f) + session.duration.toFloat()
            }
        }

        // 按周一到周日的顺序返回
        return (0 until 7).map { dailyMinutes[it] ?: 0f }
    }

    /**
     * 获取给定时间戳是本周的第几天（0=周一，6=周日）
     */
    private fun getDayOfWeekIndex(timestamp: Long): Int {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = timestamp
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        // Calendar.SUNDAY = 1, Calendar.MONDAY = 2, ..., Calendar.SATURDAY =7
        // 转换为 0=周一, 1=周二,..., 6=周日
        return when (dayOfWeek) {
            Calendar.SUNDAY -> 6
            else -> dayOfWeek - 2
        }
    }

    /**
     * 监听睡眠记录并计算统计数据
     */
    private fun observeSleepRecords() {
        viewModelScope.launch {
            _isHealthDataLoading.value = true
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in"
                _isHealthDataLoading.value = false
                return@launch
            }

            SleepRepository.getThisWeekSleepRecordsStream(userId).collectLatest { result ->
                result.onSuccess { records ->
                    // 计算本周每日睡眠时长
                    val weeklyData = calculateWeeklySleepHours(records)
                    _weeklySleepHours.value = weeklyData
                    
                    // 计算本周平均睡眠时长
                    val avg = if (weeklyData.isNotEmpty() && weeklyData.any { it > 0 }) {
                        weeklyData.filter { it > 0 }.average()
                    } else {
                        0.0
                    }
                    _averageSleepHours.value = avg
                    
                    _isHealthDataLoading.value = false
                }.onFailure { error ->
                    _errorMessage.value = error.localizedMessage ?: "Failed to load sleep records"
                    _isHealthDataLoading.value = false
                }
            }
        }
    }
    
    /**
     * 计算本周每日睡眠时长（从周一到周日）
     * 
     * @param records 本周的睡眠记录列表
     * @return List<Float> 周一到周日的睡眠时长（小时），如果某天没有记录则为 0
     */
    private fun calculateWeeklySleepHours(records: List<com.example.studyhealth.data.model.SleepRecord>): List<Float> {
        val calendar = Calendar.getInstance()
        
        // 获取本周一的开始时间
        val currentDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val daysToSubtract = when (currentDayOfWeek) {
            Calendar.SUNDAY -> 6
            else -> currentDayOfWeek - Calendar.MONDAY
        }
        calendar.add(Calendar.DAY_OF_MONTH, -daysToSubtract)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val weekStartTime = calendar.timeInMillis
        
        // 按天分组统计（0=周一，6=周日）
        val dailyHours = mutableMapOf<Int, Float>().apply {
            for (i in 0 until 7) {
                this[i] = 0f
            }
        }
        
        records.forEach { record ->
            // 获取记录日期是本周的第几天
            val dayOfWeek = getDayOfWeekIndex(record.date)
            // 累加该天的睡眠时长
            dailyHours[dayOfWeek] = (dailyHours[dayOfWeek] ?: 0f) + record.duration
        }
        
        // 按周一到周日的顺序返回
        return (0 until 7).map { dailyHours[it] ?: 0f }
    }

    /**
     * 监听饮水记录并计算统计数据
     */
    private fun observeWaterRecords() {
        viewModelScope.launch {
            _isHealthDataLoading.value = true
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in"
                _isHealthDataLoading.value = false
                return@launch
            }

            HealthRepository.getThisWeekWaterRecordsStream(userId).collectLatest { result ->
                result.onSuccess { records ->
                    // 计算本周每日饮水量
                    val weeklyData = calculateWeeklyWaterIntake(records)
                    _weeklyWaterIntake.value = weeklyData
                    
                    // 计算本周平均饮水量
                    val avg = if (weeklyData.isNotEmpty() && weeklyData.any { it > 0 }) {
                        weeklyData.filter { it > 0 }.average().toInt()
                    } else {
                        0
                    }
                    _averageWaterIntake.value = avg
                    
                    _isHealthDataLoading.value = false
                }.onFailure { error ->
                    _errorMessage.value = error.localizedMessage ?: "Failed to load water records"
                    _isHealthDataLoading.value = false
                }
            }
        }
    }
    
    /**
     * 计算本周每日饮水量（从周一到周日）
     * 
     * @param records 本周的饮水记录列表
     * @return List<Float> 周一到周日的饮水量（毫升），如果某天没有记录则为 0
     */
    private fun calculateWeeklyWaterIntake(records: List<com.example.studyhealth.data.model.WaterRecord>): List<Float> {
        val calendar = Calendar.getInstance()
        
        // 获取本周一的开始时间
        val currentDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val daysToSubtract = when (currentDayOfWeek) {
            Calendar.SUNDAY -> 6
            else -> currentDayOfWeek - Calendar.MONDAY
        }
        calendar.add(Calendar.DAY_OF_MONTH, -daysToSubtract)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val weekStartTime = calendar.timeInMillis
        
        // 按天分组统计（0=周一，6=周日）
        val dailyIntake = mutableMapOf<Int, Float>().apply {
            for (i in 0 until 7) {
                this[i] = 0f
            }
        }
        
        records.forEach { record ->
            // 获取记录日期是本周的第几天
            val dayOfWeek = getDayOfWeekIndex(record.timestamp)
            // 累加该天的饮水量（只累加正数，因为已经移除了减少功能）
            if (record.amount > 0) {
                dailyIntake[dayOfWeek] = (dailyIntake[dayOfWeek] ?: 0f) + record.amount.toFloat()
            }
        }
        
        // 按周一到周日的顺序返回
        return (0 until 7).map { dailyIntake[it] ?: 0f }
    }
    
    /**
     * 监听健康日志并计算健康状态分布
     */
    private fun observeHealthLogs() {
        viewModelScope.launch {
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in"
                return@launch
            }

            HealthRepository.getThisWeekHealthLogsStream(userId).collectLatest { result ->
                result.onSuccess { logs ->
                    // 计算健康状态分布
                    val distribution = calculateHealthStatusDistribution(logs)
                    _healthStatusDistribution.value = distribution
                }.onFailure { error ->
                    _errorMessage.value = error.localizedMessage ?: "Failed to load health logs"
                }
            }
        }
    }
    
    /**
     * 计算本周健康状态分布
     * 
     * @param logs 本周的健康日志列表
     * @return Triple<良好数量, 疲劳数量, 不适数量>
     */
    private fun calculateHealthStatusDistribution(logs: List<com.example.studyhealth.data.model.HealthLog>): Triple<Int, Int, Int> {
        // 统计所有日志的状态数量（不过滤，有多少计算多少）
        var goodCount = 0
        var tiredCount = 0
        var uncomfortableCount = 0
        
        logs.forEach { log ->
            when (log.status) {
                com.example.studyhealth.data.model.HealthLog.HealthStatus.GOOD -> goodCount++
                com.example.studyhealth.data.model.HealthLog.HealthStatus.TIRED -> tiredCount++
                com.example.studyhealth.data.model.HealthLog.HealthStatus.UNCOMFORTABLE -> uncomfortableCount++
            }
        }
        
        return Triple(goodCount, tiredCount, uncomfortableCount)
    }

    /**
     * 清除错误消息
     */
    fun clearErrorMessage() {
        _errorMessage.value = null
    }
}

