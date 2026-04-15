package com.example.studyhealth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyhealth.data.model.User
import com.example.studyhealth.data.repository.AuthRepository
import com.example.studyhealth.data.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 用户信息 ViewModel
 * 
 * 管理用户个人资料相关的 UI 状态和业务逻辑
 * 包括：获取用户信息、更新昵称、更新头像等
 * 
 * MVVM 架构：
 * - View（UI层）：ProfileScreen 等
 * - ViewModel（业务逻辑层）：本类
 * - Repository（数据层）：UserRepository, AuthRepository
 */
class UserViewModel : ViewModel() {
    
    /**
     * 当前用户信息的状态流
     * 
     * MutableStateFlow：可变的状态流，内部可修改
     * StateFlow：只读的状态流，外部只能读取
     * 
     * null 表示未加载或未登录
     */
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()
    
    /**
     * 加载状态
     */
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    /**
     * 更新昵称的状态
     */
    private val _updateNicknameState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateNicknameState: StateFlow<UpdateState> = _updateNicknameState.asStateFlow()
    
    /**
     * 更新头像的状态
     */
    private val _updateAvatarState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateAvatarState: StateFlow<UpdateState> = _updateAvatarState.asStateFlow()
    
    /**
     * 错误消息
     */
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    /**
     * 加载当前用户信息
     * 
     * 从 Firestore 获取当前登录用户的详细信息
     * 如果用户未登录，返回错误
     */
    fun loadCurrentUser() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            // 获取当前登录用户的 UID
            val firebaseUser = AuthRepository.currentUser
            
            if (firebaseUser == null) {
                _errorMessage.value = "User not logged in"
                _isLoading.value = false
                return@launch
            }
            
            // 从 Firestore 获取用户详细信息
            val result = UserRepository.getUser(firebaseUser.uid)
            
            result.onSuccess { user ->
                _currentUser.value = user
            }.onFailure { exception ->
                _errorMessage.value = exception.message
            }
            
            _isLoading.value = false
        }
    }
    
    /**
     * 实时监听当前用户信息
     * 
     * 使用 Flow 实时监听 Firestore 中的用户信息变化
     * 适用于需要实时更新的场景
     */
    fun observeCurrentUser() {
        viewModelScope.launch {
            // 获取当前登录用户的 UID
            val firebaseUser = AuthRepository.currentUser
            
            if (firebaseUser == null) {
                _errorMessage.value = "User not logged in"
                return@launch
            }
            
            // 收集用户信息流
            UserRepository.getUserFlow(firebaseUser.uid).collect { user ->
                _currentUser.value = user
            }
        }
    }
    
    /**
     * 更新用户昵称
     * 
     * @param newNickname 新昵称
     */
    fun updateNickname(newNickname: String) {
        // 输入验证
        if (newNickname.isBlank()) {
            _updateNicknameState.value = UpdateState.Error("Nickname cannot be empty")
            return
        }
        
        if (newNickname.length > 20) {
            _updateNicknameState.value = UpdateState.Error("Nickname cannot exceed 20 characters")
            return
        }
        
        viewModelScope.launch {
            _updateNicknameState.value = UpdateState.Loading
            
            // 获取当前用户 ID
            val firebaseUser = AuthRepository.currentUser
            if (firebaseUser == null) {
                _updateNicknameState.value = UpdateState.Error("User not logged in")
                return@launch
            }
            
            // 调用 Repository 更新昵称
            val result = UserRepository.updateNickname(firebaseUser.uid, newNickname)
            
            result.onSuccess {
                _updateNicknameState.value = UpdateState.Success("Nickname updated")
                // 重新加载用户信息
                loadCurrentUser()
            }.onFailure { exception ->
                _updateNicknameState.value = UpdateState.Error(exception.message ?: "Update failed")
            }
        }
    }
    
    /**
     * 更新用户头像 URL
     * 
     * @param avatarUrl 新头像 URL
     */
    fun updateAvatarUrl(avatarUrl: String) {
        viewModelScope.launch {
            _updateAvatarState.value = UpdateState.Loading
            
            // 获取当前用户 ID
            val firebaseUser = AuthRepository.currentUser
            if (firebaseUser == null) {
                _updateAvatarState.value = UpdateState.Error("User not logged in")
                return@launch
            }
            
            // 调用 Repository 更新头像
            val result = UserRepository.updateAvatarUrl(firebaseUser.uid, avatarUrl)
            
            result.onSuccess {
                _updateAvatarState.value = UpdateState.Success("Avatar updated")
                // 重新加载用户信息
                loadCurrentUser()
            }.onFailure { exception ->
                _updateAvatarState.value = UpdateState.Error(exception.message ?: "Update failed")
            }
        }
    }
    
    /**
     * 创建用户信息
     * 
     * 当用户首次注册后，需要在 Firestore 中创建用户文档
     * 
     * @param email 邮箱地址
     * @param nickname 昵称（可选）
     */
    fun createUser(email: String, nickname: String = "") {
        viewModelScope.launch {
            _isLoading.value = true
            
            // 获取当前用户 ID
            val firebaseUser = AuthRepository.currentUser
            if (firebaseUser == null) {
                _errorMessage.value = "User not logged in"
                _isLoading.value = false
                return@launch
            }
            
            // 创建 User 对象
            val user = User(
                id = firebaseUser.uid,
                email = email,
                nickname = nickname,
                avatarUrl = "",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            
            // 调用 Repository 创建用户
            val result = UserRepository.createUser(user)
            
            result.onSuccess {
                _currentUser.value = user
            }.onFailure { exception ->
                _errorMessage.value = exception.message
            }
            
            _isLoading.value = false
        }
    }
    
    /**
     * 重置更新昵称状态
     * 
     * 在显示完成提示后调用，避免重复显示
     */
    fun resetUpdateNicknameState() {
        _updateNicknameState.value = UpdateState.Idle
    }
    
    /**
     * 重置更新头像状态
     */
    fun resetUpdateAvatarState() {
        _updateAvatarState.value = UpdateState.Idle
    }
    
    /**
     * 清除错误消息
     */
    fun clearErrorMessage() {
        _errorMessage.value = null
    }
    
    /**
     * 更新操作的状态
     */
    sealed class UpdateState {
        /**
         * 空闲状态（初始状态）
         */
        object Idle : UpdateState()
        
        /**
         * 加载中（正在执行更新操作）
         */
        object Loading : UpdateState()
        
        /**
         * 成功（更新完成）
         * 
         * @property message 成功消息
         */
        data class Success(val message: String) : UpdateState()
        
        /**
         * 错误（更新失败）
         * 
         * @property message 错误消息
         */
        data class Error(val message: String) : UpdateState()
    }
}

