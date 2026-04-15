package com.example.studyhealth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyhealth.data.model.Task
import com.example.studyhealth.data.repository.AuthRepository
import com.example.studyhealth.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 任务管理 ViewModel
 * 
 * 管理任务清单相关的 UI 状态和业务逻辑
 */
class TaskViewModel : ViewModel() {
    
    /**
     * 任务列表状态
     */
    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()
    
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
     * 开始实时监听任务列表
     */
    fun startObservingTasks() {
        viewModelScope.launch {
            _isLoading.value = true
            
            // 获取当前用户 ID
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in"
                _isLoading.value = false
                return@launch
            }
            
            // 实时监听任务列表
            TaskRepository.getTasksStream(userId).collectLatest { result ->
                result.onSuccess { taskList ->
                    _tasks.value = taskList
                    _isLoading.value = false
                }.onFailure { exception ->
                    _errorMessage.value = exception.localizedMessage ?: "Failed to load tasks"
                    _isLoading.value = false
                }
            }
        }
    }
    
    /**
     * 创建任务
     */
    fun createTask(
        title: String,
        description: String = "",
        deadline: Long? = null,
        priority: Task.TaskPriority = Task.TaskPriority.MEDIUM
    ) {
        // 输入验证
        if (title.isBlank()) {
            _operationState.value = OperationState.Error("Task title cannot be empty")
            return
        }
        
        viewModelScope.launch {
            _operationState.value = OperationState.Loading
            
            // 获取当前用户 ID
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _operationState.value = OperationState.Error("User not logged in")
                return@launch
            }
            
            // 调用 Repository 创建任务
            val result = TaskRepository.addTask(
                userId = userId,
                title = title,
                description = description,
                deadline = deadline,
                priority = priority
            )
            
            result.onSuccess {
                _operationState.value = OperationState.Success("Task created")
            }.onFailure { exception ->
                _operationState.value = OperationState.Error(exception.message ?: "Failed to create")
            }
        }
    }
    
    /**
     * 更新任务
     */
    fun updateTask(
        taskId: String,
        title: String? = null,
        description: String? = null,
        deadline: Long? = null,
        priority: Task.TaskPriority? = null
    ) {
        viewModelScope.launch {
            _operationState.value = OperationState.Loading
            
            // 构建更新数据
            val updates = mutableMapOf<String, Any>()
            title?.let { updates["title"] = it }
            description?.let { updates["description"] = it }
            deadline?.let { updates["deadline"] = it }
            priority?.let { updates["priority"] = it }
            
            if (updates.isEmpty()) {
                _operationState.value = OperationState.Error("Nothing to update")
                return@launch
            }
            
            // 调用 Repository 更新任务
            val result = TaskRepository.updateTask(taskId, updates)
            
            result.onSuccess {
                _operationState.value = OperationState.Success("Task updated")
            }.onFailure { exception ->
                _operationState.value = OperationState.Error(exception.message ?: "Update failed")
            }
        }
    }
    
    /**
     * 切换任务完成状态
     */
    fun toggleTaskCompletion(taskId: String, completed: Boolean) {
        viewModelScope.launch {
            val result = TaskRepository.toggleTaskCompletion(taskId, completed)
            
            result.onFailure { exception ->
                _errorMessage.value = exception.message
            }
        }
    }
    
    /**
     * 删除任务
     */
    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            _operationState.value = OperationState.Loading
            
            val result = TaskRepository.deleteTask(taskId)
            
            result.onSuccess {
                _operationState.value = OperationState.Success("Task deleted")
            }.onFailure { exception ->
                _operationState.value = OperationState.Error(exception.message ?: "Failed to delete")
            }
        }
    }
    
    /**
     * 重置操作状态
     */
    fun resetOperationState() {
        _operationState.value = OperationState.Idle
    }
    
    /**
     * 清除错误消息
     */
    fun clearErrorMessage() {
        _errorMessage.value = null
    }
    
    /**
     * 操作状态
     */
    sealed class OperationState {
        object Idle : OperationState()
        object Loading : OperationState()
        data class Success(val message: String) : OperationState()
        data class Error(val message: String) : OperationState()
    }
}

