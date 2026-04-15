package com.example.studyhealth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyhealth.data.model.FocusSession
import com.example.studyhealth.data.repository.AuthRepository
import com.example.studyhealth.data.repository.FocusSessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

/**
 * PomodoroViewModel 负责管理番茄专注计时器的业务逻辑和 UI 状态。
 */
class PomodoroViewModel : ViewModel() {
    
    private val _sessions = MutableStateFlow<List<FocusSession>>(emptyList())
    val sessions: StateFlow<List<FocusSession>> = _sessions.asStateFlow()
    
    private val _todayStatistics = MutableStateFlow<TodayStatistics>(TodayStatistics())
    val todayStatistics: StateFlow<TodayStatistics> = _todayStatistics.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    /**
     * 开始监听专注会话记录
     */
    fun startObservingSessions() {
        viewModelScope.launch {
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in"
                return@launch
            }
            
            FocusSessionRepository.getFocusSessionsStream(userId).collectLatest { result ->
                result.onSuccess { sessionList ->
                    _sessions.value = sessionList
                    updateTodayStatistics(sessionList)
                }.onFailure { exception ->
                    _errorMessage.value = "Failed to load focus records: ${exception.localizedMessage}"
                }
            }
        }
    }
    
    /**
     * 保存专注会话记录
     */
    fun saveSession(
        startTime: Long,
        endTime: Long,
        duration: Int,
        isCompleted: Boolean,
        type: String
    ) {
        viewModelScope.launch {
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in"
                android.util.Log.e("PomodoroViewModel", "保存失败：用户未登录")
                return@launch
            }
            
            val sessionId = UUID.randomUUID().toString()
            val session = FocusSession(
                id = sessionId,
                userId = userId,
                startTime = startTime,
                endTime = endTime,
                duration = duration,
                completed = isCompleted,  // 注意：FocusSession 的属性名是 completed
                type = type,
                createdAt = startTime
            )
            
            android.util.Log.d("PomodoroViewModel", "准备保存专注记录: duration=$duration 分钟, isCompleted=$isCompleted")
            
            FocusSessionRepository.addFocusSession(session)
                .onSuccess {
                    android.util.Log.d("PomodoroViewModel", "✅ 专注记录保存成功: $sessionId")
                }
                .onFailure { exception ->
                    android.util.Log.e("PomodoroViewModel", "❌ 保存专注记录失败: ${exception.message}", exception)
                    _errorMessage.value = "Failed to save focus record: ${exception.localizedMessage}"
                }
        }
    }
    
    /**
     * 更新今日统计数据
     */
    private fun updateTodayStatistics(sessions: List<FocusSession>) {
        val todayStart = getTodayStartTime()
        val todaySessions = sessions.filter { 
            it.startTime >= todayStart && it.completed && it.type == "FOCUS"
        }
        
        val totalMinutes = todaySessions.sumOf { it.duration }
        val completedCount = todaySessions.size
        
        _todayStatistics.value = TodayStatistics(
            totalMinutes = totalMinutes,
            completedSessions = completedCount
        )
    }
    
    /**
     * 获取今天开始时间（00:00:00）
     */
    private fun getTodayStartTime(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
    
    /**
     * 清除错误消息
     */
    fun clearErrorMessage() {
        _errorMessage.value = null
    }
    
    /**
     * 今日统计数据
     */
    data class TodayStatistics(
        val totalMinutes: Int = 0,
        val completedSessions: Int = 0
    ) {
        fun getTotalHours(): Float = totalMinutes / 60f
    }
}
