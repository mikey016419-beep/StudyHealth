package com.example.studyhealth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyhealth.data.model.HealthLog
import com.example.studyhealth.data.model.WaterRecord
import com.example.studyhealth.data.repository.AuthRepository
import com.example.studyhealth.data.repository.HealthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 健康记录管理 ViewModel
 *
 * 管理健康记录相关的 UI 状态和业务逻辑
 * 包括饮水记录和健康日志的增删改查
 */
class HealthViewModel : ViewModel() {

    // ============================================
    // 饮水记录相关状态
    // ============================================

    /**
     * 所有饮水记录列表
     */
    private val _waterRecords = MutableStateFlow<List<WaterRecord>>(emptyList())
    val waterRecords: StateFlow<List<WaterRecord>> = _waterRecords.asStateFlow()

    /**
     * 今日饮水记录列表
     */
    private val _todayWaterRecords = MutableStateFlow<List<WaterRecord>>(emptyList())
    val todayWaterRecords: StateFlow<List<WaterRecord>> = _todayWaterRecords.asStateFlow()

    /**
     * 今日总饮水量（毫升）
     */
    private val _todayWaterIntake = MutableStateFlow(0)
    val todayWaterIntake: StateFlow<Int> = _todayWaterIntake.asStateFlow()

    init {
        // 监听今日饮水记录变化，自动计算总饮水量
        viewModelScope.launch {
            _todayWaterRecords.collectLatest { records ->
                val total = records.sumOf { it.amount }
                _todayWaterIntake.value = total
            }
        }
    }

    /**
     * 饮水目标（毫升）
     */
    val targetWaterIntake = 2000

    // ============================================
    // 健康日志相关状态
    // ============================================

    /**
     * 健康日志列表
     */
    private val _healthLogs = MutableStateFlow<List<HealthLog>>(emptyList())
    val healthLogs: StateFlow<List<HealthLog>> = _healthLogs.asStateFlow()

    // ============================================
    // 通用状态
    // ============================================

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

    // ============================================
    // 饮水记录相关方法
    // ============================================

    /**
     * 开始实时监听饮水记录
     */
    fun startObservingWaterRecords() {
        viewModelScope.launch {
            _isLoading.value = true

            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in"
                _isLoading.value = false
                return@launch
            }

            // 监听所有饮水记录
            HealthRepository.getWaterRecordsStream(userId).collectLatest { result ->
                result.onSuccess { records ->
                    _waterRecords.value = records
                    _isLoading.value = false
                }.onFailure { exception ->
                    _errorMessage.value = exception.localizedMessage ?: "Failed to load water records"
                    _isLoading.value = false
                }
            }
        }
    }

    /**
     * 开始实时监听今日饮水记录
     */
    fun startObservingTodayWaterRecords() {
        viewModelScope.launch {
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in"
                return@launch
            }

            // 监听今日饮水记录
            HealthRepository.getTodayWaterRecordsStream(userId).collectLatest { result ->
                result.onSuccess { records ->
                    _todayWaterRecords.value = records
                }.onFailure { exception ->
                    _errorMessage.value = exception.localizedMessage ?: "Failed to load today's water records"
                }
            }
        }
    }

    /**
     * 添加饮水记录
     *
     * @param amount 饮水量（毫升），必须为正数
     */
    fun addWaterRecord(amount: Int) {
        if (amount <= 0) {
            _errorMessage.value = "Water amount must be greater than 0"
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

            val result = HealthRepository.addWaterRecord(userId, amount)
            result.onSuccess {
                _operationState.value = OperationState.Success
            }.onFailure { exception ->
                _errorMessage.value = exception.localizedMessage ?: "Failed to add water record"
                _operationState.value = OperationState.Error(exception.localizedMessage ?: "Add failed")
            }
        }
    }

    /**
     * 删除饮水记录
     *
     * @param recordId 记录 ID
     */
    fun deleteWaterRecord(recordId: String) {
        viewModelScope.launch {
            _operationState.value = OperationState.Loading

            val result = HealthRepository.deleteWaterRecord(recordId)
            result.onSuccess {
                _operationState.value = OperationState.Success
            }.onFailure { exception ->
                _errorMessage.value = exception.localizedMessage ?: "Failed to delete water record"
                _operationState.value = OperationState.Error(exception.localizedMessage ?: "Delete failed")
            }
        }
    }

    // ============================================
    // 健康日志相关方法
    // ============================================

    /**
     * 开始实时监听健康日志
     */
    fun startObservingHealthLogs() {
        viewModelScope.launch {
            _isLoading.value = true

            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in"
                _isLoading.value = false
                return@launch
            }

            // 实时监听健康日志列表
            HealthRepository.getHealthLogsStream(userId).collectLatest { result ->
                result.onSuccess { logs ->
                    _healthLogs.value = logs
                    _isLoading.value = false
                }.onFailure { exception ->
                    _errorMessage.value = exception.localizedMessage ?: "Failed to load health logs"
                    _isLoading.value = false
                }
            }
        }
    }

    /**
     * 创建健康日志
     *
     * @param status 健康状态
     * @param note 备注信息
     */
    fun createHealthLog(status: HealthLog.HealthStatus, note: String) {
        if (note.isBlank()) {
            _errorMessage.value = "Note cannot be empty"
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

            val healthLog = HealthLog(
                userId = userId,
                status = status,
                note = note,
                date = System.currentTimeMillis()
            )

            val result = HealthRepository.createHealthLog(healthLog)
            result.onSuccess {
                _operationState.value = OperationState.Success
            }.onFailure { exception ->
                _errorMessage.value = exception.localizedMessage ?: "Failed to create health log"
                _operationState.value = OperationState.Error(exception.localizedMessage ?: "Create failed")
            }
        }
    }

    /**
     * 删除健康日志
     *
     * @param logId 日志 ID
     */
    fun deleteHealthLog(logId: String) {
        viewModelScope.launch {
            _operationState.value = OperationState.Loading

            val result = HealthRepository.deleteHealthLog(logId)
            result.onSuccess {
                _operationState.value = OperationState.Success
            }.onFailure { exception ->
                _errorMessage.value = exception.localizedMessage ?: "Failed to delete health log"
                _operationState.value = OperationState.Error(exception.localizedMessage ?: "Delete failed")
            }
        }
    }

    // ============================================
    // 通用方法
    // ============================================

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
     * 操作状态
     */
    sealed class OperationState {
        object Idle : OperationState()
        object Loading : OperationState()
        object Success : OperationState()
        data class Error(val message: String) : OperationState()
    }
}

