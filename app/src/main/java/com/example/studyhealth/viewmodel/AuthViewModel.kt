package com.example.studyhealth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyhealth.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 认证 ViewModel
 * 
 * 管理登录、注册、密码重置等认证相关的 UI 状态和业务逻辑
 * 使用 StateFlow 实现响应式状态管理
 * 
 * MVVM 架构说明：
 * - View（UI层）：只负责显示数据和用户交互
 * - ViewModel（业务逻辑层）：处理业务逻辑，管理 UI 状态
 * - Repository（数据层）：封装数据来源（Firebase、本地数据库等）
 */
class AuthViewModel : ViewModel() {
    /**
     * 认证仓库实例
     * AuthRepository 是 object 单例，直接使用即可
     */
    
    // ============ UI 状态 ============
    
    // 登录状态
    private val _loginState = MutableStateFlow<AuthState>(AuthState.Idle)
    val loginState: StateFlow<AuthState> = _loginState.asStateFlow()
    
    // 注册状态
    private val _registerState = MutableStateFlow<AuthState>(AuthState.Idle)
    val registerState: StateFlow<AuthState> = _registerState.asStateFlow()
    
    // 密码重置状态
    private val _resetPasswordState = MutableStateFlow<AuthState>(AuthState.Idle)
    val resetPasswordState: StateFlow<AuthState> = _resetPasswordState.asStateFlow()
    
    // 修改密码状态
    private val _changePasswordState = MutableStateFlow<AuthState>(AuthState.Idle)
    val changePasswordState: StateFlow<AuthState> = _changePasswordState.asStateFlow()
    
    /**
     * 检查是否已登录
     */
    fun isLoggedIn(): Boolean = AuthRepository.isLoggedIn()
    
    /**
     * 邮箱密码登录
     * 
     * @param email 邮箱地址
     * @param password 密码
     * 
     * viewModelScope.launch：在 ViewModel 的协程作用域中启动协程
     * - 当 ViewModel 销毁时，协程会自动取消
     * - 避免内存泄漏
     */
    fun signIn(email: String, password: String) {
        // 输入验证
        if (!validateEmail(email)) {
            _loginState.value = AuthState.Error("Please enter a valid email format")
            return
        }
        
        if (!validatePassword(password)) {
            _loginState.value = AuthState.Error("Password cannot be empty")
            return
        }
        
        // 开始登录
        viewModelScope.launch {
            _loginState.value = AuthState.Loading
            
            // 调用 Repository 进行登录
            // 使用 Kotlin 标准库的 Result 类型
            val result = AuthRepository.signInWithEmail(email, password)
            
            // 处理结果
            result.onSuccess { firebaseUser ->
                _loginState.value = AuthState.Success("Login successful")
            }.onFailure { exception ->
                _loginState.value = AuthState.Error(exception.message ?: "Login failed")
            }
        }
    }
    
    /**
     * 邮箱密码注册
     * 
     * @param email 邮箱地址
     * @param password 密码
     * @param confirmPassword 确认密码
     */
    fun signUp(email: String, password: String, confirmPassword: String) {
        // 输入验证
        if (!validateEmail(email)) {
            _registerState.value = AuthState.Error("请输入正确的邮箱格式")
            return
        }
        
        if (!validatePassword(password)) {
            _registerState.value = AuthState.Error("Password must be at least 6 characters")
            return
        }
        
        if (password != confirmPassword) {
            _registerState.value = AuthState.Error("Passwords do not match")
            return
        }
        
        // 开始注册
        viewModelScope.launch {
            _registerState.value = AuthState.Loading
            
            // 调用 Repository 进行注册
            val result = AuthRepository.signUpWithEmail(email, password)
            
            // 处理结果
            result.onSuccess { firebaseUser ->
                _registerState.value = AuthState.Success("Registration successful")
            }.onFailure { exception ->
                _registerState.value = AuthState.Error(exception.message ?: "Registration failed")
            }
        }
    }
    
    /**
     * 发送密码重置邮件
     * 
     * @param email 邮箱地址
     */
    fun sendPasswordResetEmail(email: String) {
        // 输入验证
        if (!validateEmail(email)) {
            _resetPasswordState.value = AuthState.Error("请输入正确的邮箱格式")
            return
        }
        
        // 发送重置邮件
        viewModelScope.launch {
            _resetPasswordState.value = AuthState.Loading
            
            // 调用 Repository 发送邮件
            val result = AuthRepository.sendPasswordResetEmail(email)
            
            // 处理结果
            result.onSuccess {
                _resetPasswordState.value = AuthState.Success("Password reset email sent")
            }.onFailure { exception ->
                _resetPasswordState.value = AuthState.Error(exception.message ?: "Send failed")
            }
        }
    }
    
    /**
     * 退出登录
     */
    fun signOut() {
        AuthRepository.signOut()
    }
    
    /**
     * 重置登录状态
     * 用于清除错误信息或成功提示
     */
    fun resetLoginState() {
        _loginState.value = AuthState.Idle
    }
    
    /**
     * 重置注册状态
     */
    fun resetRegisterState() {
        _registerState.value = AuthState.Idle
    }
    
    /**
     * 重置密码重置状态
     */
    fun resetPasswordResetState() {
        _resetPasswordState.value = AuthState.Idle
    }
    
    /**
     * 修改密码
     * 
     * @param currentPassword 当前密码
     * @param newPassword 新密码
     * @param confirmPassword 确认新密码
     */
    fun changePassword(currentPassword: String, newPassword: String, confirmPassword: String) {
        // 输入验证
        if (currentPassword.isBlank()) {
            _changePasswordState.value = AuthState.Error("Please enter current password")
            return
        }
        
        if (!validatePassword(newPassword)) {
            _changePasswordState.value = AuthState.Error("New password must be at least 6 characters")
            return
        }
        
        if (newPassword != confirmPassword) {
            _changePasswordState.value = AuthState.Error("New passwords do not match")
            return
        }
        
        // 开始修改密码
        viewModelScope.launch {
            _changePasswordState.value = AuthState.Loading
            
            // 调用 Repository 修改密码
            val result = AuthRepository.changePassword(currentPassword, newPassword)
            
            // 处理结果
            result.onSuccess {
                _changePasswordState.value = AuthState.Success("Password changed successfully")
            }.onFailure { exception ->
                _changePasswordState.value = AuthState.Error(exception.message ?: "Failed to change password")
            }
        }
    }
    
    /**
     * 重置修改密码状态
     */
    fun resetChangePasswordState() {
        _changePasswordState.value = AuthState.Idle
    }
    
    // ============ 输入验证 ============
    
    /**
     * 验证邮箱格式
     */
    private fun validateEmail(email: String): Boolean {
        if (email.isBlank()) return false
        // 简单的邮箱格式验证
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }
    
    /**
     * 验证密码
     * Firebase Auth 要求密码至少6个字符
     */
    private fun validatePassword(password: String): Boolean {
        return password.length >= 6
    }
}

/**
 * 认证状态
 * 
 * 表示认证操作的各种状态
 */
sealed class AuthState {
    /** 空闲状态 */
    object Idle : AuthState()
    
    /** 加载中状态 */
    object Loading : AuthState()
    
    /** 成功状态 */
    data class Success(val message: String) : AuthState()
    
    /** 错误状态 */
    data class Error(val message: String) : AuthState()
}

