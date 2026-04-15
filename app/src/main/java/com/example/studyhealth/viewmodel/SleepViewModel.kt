package com.example.studyhealth.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyhealth.data.model.SleepRecord
import com.example.studyhealth.data.model.SleepReminderSettings
import com.example.studyhealth.data.repository.AuthRepository
import com.example.studyhealth.data.repository.SleepRepository
import com.example.studyhealth.data.repository.SleepReminderSettingsRepository
import com.example.studyhealth.utils.SleepReminderManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 睡眠记录管理 ViewModel
 *
 * 管理睡眠记录相关的 UI 状态和业务逻辑
 */
class SleepViewModel(application: Application) : AndroidViewModel(application) {
    
    private val applicationContext: Application = application

    /**
     * 睡眠记录列表,其中设置private是为了只提供给该类下进行访问，可进行变化
     */
    private val _sleepRecords = MutableStateFlow<List<SleepRecord>>(emptyList())
    // 只公开读取，无法改变，asStateFlow(),防止外部修改
    val sleepRecords: StateFlow<List<SleepRecord>> = _sleepRecords.asStateFlow()

    /**
     * 本周睡眠记录列表
     */
    private val _thisWeekSleepRecords = MutableStateFlow<List<SleepRecord>>(emptyList())
    val thisWeekSleepRecords: StateFlow<List<SleepRecord>> = _thisWeekSleepRecords.asStateFlow()

    /**
     * 本周平均睡眠时长（小时）
     */
    private val _averageSleepDuration = MutableStateFlow(0.0)
    val averageSleepDuration: StateFlow<Double> = _averageSleepDuration.asStateFlow()

    init {
        // 监听本周睡眠记录变化，自动计算平均睡眠时长
        viewModelScope.launch {
            _thisWeekSleepRecords.collectLatest { records ->
                val avg = if (records.isNotEmpty()) {
                    records.map { it.duration.toDouble() }.average()
                } else {
                    0.0
                }
                _averageSleepDuration.value = avg
            }
        }
    }

    /**
     * 加载状态
     */
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    /**
     * 操作状态
     */
    private val _operationState = MutableStateFlow<OperationState>(OperationState.Idle)
    val operationState: StateFlow<OperationState> = _operationState.asStateFlow()

    /**
     * 错误消息
     */
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    /**
     * 作息提醒设置
     */
    private val _reminderSettings = MutableStateFlow(SleepReminderSettings())
    val reminderSettings: StateFlow<SleepReminderSettings> = _reminderSettings.asStateFlow()
    
    /**
     * 是否显示时间选择对话框
     */
    private val _showTimePicker = MutableStateFlow<TimePickerType?>(null)
    val showTimePicker: StateFlow<TimePickerType?> = _showTimePicker.asStateFlow()
    
    /**
     * 时间选择器类型
     */
    enum class TimePickerType {
        WAKE_UP,  // 起床时间
        BED_TIME  // 睡觉时间
    }

    /**
     * 开始实时监听睡眠记录
     * 数据流：
     * 1 Repository 返回 Flow<Result<List<SleepRecord>>>
     * 2 ViewModel 用 collectLatest 收集
     * 3 成功时更新 _sleepRecords.value
     * 4 UI 通过 collectAsState() 自动响应
     */
    fun startObservingSleepRecords() {
        viewModelScope.launch {
            _isLoading.value = true

            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in"
                _isLoading.value = false
                return@launch
            }

            // 实时监听所有睡眠记录
            SleepRepository.getSleepRecordsStream(userId).collectLatest { result ->
                result.onSuccess { records ->
                    _sleepRecords.value = records
                    _isLoading.value = false
                }.onFailure { exception ->
                    _errorMessage.value = exception.localizedMessage ?: "Failed to load sleep records"
                    _isLoading.value = false
                }
            }
        }
    }

    /**
     * 开始实时监听本周睡眠记录
     */
    fun startObservingThisWeekSleepRecords() {
        // 使用独立的 launch 确保这个方法在独立的协程中执行
        viewModelScope.launch {
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in"
                return@launch
            }

            // 实时监听本周睡眠记录
            SleepRepository.getThisWeekSleepRecordsStream(userId).collectLatest { result ->
                result.onSuccess { records ->
                    _thisWeekSleepRecords.value = records
                }.onFailure { exception ->
                    _errorMessage.value = exception.localizedMessage ?: "Failed to load this week's sleep records"
                }
            }
        }
    }

    /**
     * 创建睡眠记录
     *
     * @param date 记录日期（时间戳，毫秒）
     * @param bedTime 入睡时间（HH:MM 格式）
     * @param wakeTime 起床时间（HH:MM 格式）
     * @param duration 睡眠时长（小时）
     */
    fun createSleepRecord(date: Long, bedTime: String, wakeTime: String, duration: Float) {
        if (bedTime.isBlank() || wakeTime.isBlank()) {
            _errorMessage.value = "Bed time and wake time cannot be empty"
            return
        }
        if (duration <= 0) {
            _errorMessage.value = "Sleep duration must be greater than 0"
            return
        }

        viewModelScope.launch {
            _operationState.value = OperationState.Loading

            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in"
                _operationState.value = OperationState.Idle
                return@launch
            }

            val sleepRecord = SleepRecord(
                userId = userId,
                date = date,
                bedTime = bedTime,
                wakeTime = wakeTime,
                duration = duration
            )

            val result = SleepRepository.createSleepRecord(sleepRecord)
            result.onSuccess {
                _operationState.value = OperationState.Success
            }.onFailure { exception ->
                _errorMessage.value = exception.localizedMessage ?: "Failed to create sleep record"
                _operationState.value = OperationState.Error(exception.localizedMessage ?: "Create failed")
            }
        }
    }

    /**
     * 删除睡眠记录
     *
     * @param recordId 记录 ID
     */
    fun deleteSleepRecord(recordId: String) {
        viewModelScope.launch {
            _operationState.value = OperationState.Loading

            val result = SleepRepository.deleteSleepRecord(recordId)
            result.onSuccess {
                _operationState.value = OperationState.Success
            }.onFailure { exception ->
                _errorMessage.value = exception.localizedMessage ?: "Failed to delete sleep record"
                _operationState.value = OperationState.Error(exception.localizedMessage ?: "Delete failed")
            }
        }
    }

    /**
     * 清除错误消息
     */
    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    /**
     * 重置操作状态
     */
    fun resetOperationState() {
        _operationState.value = OperationState.Idle
    }
    
    /**
     * 加载提醒设置
     * 从 Firestore 加载用户的提醒设置
     */
    fun loadReminderSettings() {
        viewModelScope.launch {
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                // 用户未登录，使用默认设置
                _reminderSettings.value = SleepReminderSettings()
                return@launch
            }
            
            // 从 Firestore 加载设置
            val result = SleepReminderSettingsRepository.getReminderSettings(userId)
            result.onSuccess { settings ->
                _reminderSettings.value = settings
                // 加载后立即应用提醒设置
                SleepReminderManager.setReminders(applicationContext, settings)
            }.onFailure { exception ->
                _errorMessage.value = exception.localizedMessage ?: "Failed to load reminder settings"
                // 加载失败时使用默认设置
                _reminderSettings.value = SleepReminderSettings()
            }
        }
    }
    
    /**
     * 开始实时监听提醒设置变化
     */
    fun startObservingReminderSettings() {
        viewModelScope.launch {
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                return@launch
            }
            
            // 实时监听提醒设置变化
            SleepReminderSettingsRepository.getReminderSettingsStream(userId).collectLatest { result ->
                result.onSuccess { settings ->
                    _reminderSettings.value = settings
                    // 设置变化时，重新应用提醒
                    SleepReminderManager.setReminders(applicationContext, settings)
                }.onFailure { exception ->
                    _errorMessage.value = exception.localizedMessage ?: "Failed to listen to reminder settings"
                }
            }
        }
    }
    
    /**
     * 切换提醒开关
     */
    fun toggleReminder(enabled: Boolean) {
        val newSettings = _reminderSettings.value.copy(enabled = enabled)
        _reminderSettings.value = newSettings
        saveAndApplyReminderSettings(newSettings)
    }
    
    /**
     * 更新起床时间
     */
    fun updateWakeUpTime(timeString: String) {
        if (!_reminderSettings.value.isValidTime(timeString)) {
            _errorMessage.value = "Invalid time format, please use HH:MM"
            return
        }
        val newSettings = _reminderSettings.value.copy(wakeUpTime = timeString)
        _reminderSettings.value = newSettings
        saveAndApplyReminderSettings(newSettings)
    }
    
    /**
     * 更新睡觉时间
     */
    fun updateBedTime(timeString: String) {
        if (!_reminderSettings.value.isValidTime(timeString)) {
            _errorMessage.value = "Invalid time format, please use HH:MM"
            return
        }
        val newSettings = _reminderSettings.value.copy(bedTime = timeString)
        _reminderSettings.value = newSettings
        saveAndApplyReminderSettings(newSettings)
    }
    
    /**
     * 显示时间选择器
     */
    fun showTimePicker(type: TimePickerType) {
        _showTimePicker.value = type
    }
    
    /**
     * 隐藏时间选择器
     */
    fun hideTimePicker() {
        _showTimePicker.value = null
    }
    
    /**
     * 保存并应用提醒设置
     */
    private fun saveAndApplyReminderSettings(settings: SleepReminderSettings) {
        viewModelScope.launch {
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in, cannot save settings"
                return@launch
            }
            
            // 保存到 Firestore
            val result = SleepReminderSettingsRepository.saveReminderSettings(userId, settings)
            result.onSuccess {
                // 保存成功后，应用提醒设置
                SleepReminderManager.setReminders(applicationContext, settings)
            }.onFailure { exception ->
                _errorMessage.value = exception.localizedMessage ?: "Failed to save reminder settings"
                // 即使保存失败，也尝试应用提醒设置（本地生效）
                SleepReminderManager.setReminders(applicationContext, settings)
            }
        }
    }

    /**
     * 操作状态
     */
    sealed class OperationState {
        object Idle : OperationState()
        object Loading : OperationState()
        object Success : OperationState()
        data class Error(val message: String) : OperationState()
    }
}

