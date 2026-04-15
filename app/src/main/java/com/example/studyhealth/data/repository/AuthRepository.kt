package com.example.studyhealth.data.repository

import com.example.studyhealth.data.model.User
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.tasks.await

/**
 * 认证仓库
 * 
 * 封装 Firebase Authentication 的操作
 * 提供邮箱密码登录、注册、密码重置等功能
 * 
 * 使用 object 关键字创建单例，确保全局只有一个 Firebase Auth 实例
 */
object AuthRepository {
    /**
     * Firebase Authentication 实例
     * 使用 Kotlin 扩展属性方式获取（推荐）
     * 参考：https://firebase.google.com/docs/auth/android/start?hl=zh-cn#kotlin
     */
    private val auth: FirebaseAuth = Firebase.auth
    
    /**
     * 当前登录用户
     * null 表示未登录
     */
    val currentUser: FirebaseUser?
        get() = auth.currentUser
    
    /**
     * 检查是否已登录
     */
    fun isLoggedIn(): Boolean = currentUser != null
    
    /**
     * 邮箱密码注册
     * 
     * 流程：
     * 1. 使用 Firebase Authentication 创建账号
     * 2. 自动验证邮箱和密码格式
     * 3. 在 Firestore 中创建用户信息文档
     * 4. 返回用户信息
     * 
     * @param email 邮箱地址
     * @param password 密码（Firebase 要求至少6个字符）
     * @param nickname 昵称（可选）
     * @return Result<FirebaseUser> 成功返回用户信息，失败返回错误信息
     * 
     * suspend 关键字：表示这是一个挂起函数，可以在协程中调用
     */
    suspend fun signUpWithEmail(email: String, password: String, nickname: String = ""): Result<FirebaseUser> {
        // 输入验证
        if (email.isBlank() || password.isBlank()) {
            return Result.failure(Exception("Email and password cannot be empty"))
        }
        
        // 验证邮箱格式
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return Result.failure(Exception("Invalid email format"))
        }
        
        // 验证密码长度（Firebase 要求至少6个字符）
        if (password.length < 6) {
            return Result.failure(Exception("Password must be at least 6 characters"))
        }
        
        return try {
            // 步骤1：使用 Firebase Authentication 创建用户账号
            // createUserWithEmailAndPassword 返回 Task<AuthResult>
            // await() 是 Kotlin 协程扩展函数，等待异步操作完成
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            
            // 获取创建的用户信息
            val firebaseUser = authResult.user
                ?: return Result.failure(Exception("Registration failed, unable to get user information"))
            
            // 步骤2：在 Firestore 中创建用户信息文档
            // 创建 User 对象
            val user = User(
                id = firebaseUser.uid,
                email = firebaseUser.email ?: email,
                nickname = nickname,
                avatarUrl = "",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            
            // 调用 UserRepository 创建用户文档
            val createUserResult = UserRepository.createUser(user)
            
            // 如果创建 Firestore 文档失败，删除已创建的 Auth 账号，保持数据一致性
            if (createUserResult.isFailure) {
                firebaseUser.delete().await()
                return Result.failure(createUserResult.exceptionOrNull() ?: Exception("Failed to create user information"))
            }
            
            // 返回成功结果（使用 Kotlin 标准库的 Result）
            Result.success(firebaseUser)
            
        } catch (e: FirebaseAuthException) {
            // Firebase Authentication 特定异常
            // errorCode 是 Firebase 提供的标准错误代码
            val errorMessage = when (e.errorCode) {
                "ERROR_EMAIL_ALREADY_IN_USE" -> "This email is already registered"
                "ERROR_INVALID_EMAIL" -> "Invalid email format"
                "ERROR_WEAK_PASSWORD" -> "Password is too weak (at least 6 characters required)"
                else -> "Registration failed: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
            
        } catch (e: Exception) {
            // 其他异常（如网络错误）
            Result.failure(Exception("Registration failed: ${e.message}"))
        }
    }
    
    /**
     * 邮箱密码登录
     * 
     * 流程：
     * 1. 使用 Firebase Authentication 验证邮箱和密码
     * 2. 验证成功后返回用户信息
     * 
     * @param email 邮箱地址
     * @param password 密码
     * @return Result<FirebaseUser> 成功返回用户信息，失败返回错误信息
     */
    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> {
        // 输入验证
        if (email.isBlank() || password.isBlank()) {
            return Result.failure(Exception("Email and password cannot be empty"))
        }
        
        return try {
            // 使用 Firebase Authentication 验证邮箱和密码
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            
            // 获取登录用户信息
            val firebaseUser = authResult.user
                ?: return Result.failure(Exception("Login failed, unable to get user information"))
            
            // 返回成功结果
            Result.success(firebaseUser)
            
        } catch (e: FirebaseAuthException) {
            // Firebase Authentication 错误处理
            val errorMessage = when (e.errorCode) {
                "ERROR_USER_NOT_FOUND" -> "This email is not registered, please sign up first"
                "ERROR_WRONG_PASSWORD" -> "Wrong password, please check and try again"
                "ERROR_INVALID_EMAIL" -> "Invalid email format"
                "ERROR_USER_DISABLED" -> "This account has been disabled"
                "ERROR_INVALID_CREDENTIAL" -> "Email or password is incorrect, please check and try again"
                else -> {
                    val message = e.message ?: ""
                    when {
                        message.contains("credential is incorrect", ignoreCase = true) ||
                        message.contains("credential is malformed", ignoreCase = true) ||
                        message.contains("credential has expired", ignoreCase = true) -> {
                            "Email or password is incorrect, please confirm if the account is registered"
                        }
                        message.contains("no user record", ignoreCase = true) -> {
                            "This email is not registered, please sign up first"
                        }
                        else -> "Login failed: $message"
                    }
                }
            }
            Result.failure(Exception(errorMessage))
            
        } catch (e: Exception) {
            // 其他异常（如网络错误）
            Result.failure(Exception("Login failed: ${e.message}"))
        }
    }
    
    /**
     * 发送密码重置邮件
     * 
     * Firebase 会向用户邮箱发送密码重置链接
     * 用户点击链接后可以设置新密码
     * 
     * @param email 邮箱地址
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息
     */
    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        // 输入验证
        if (email.isBlank()) {
            return Result.failure(Exception("Email cannot be empty"))
        }
        
        // 验证邮箱格式
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return Result.failure(Exception("Invalid email format"))
        }
        
        return try {
            // 发送密码重置邮件
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
            
        } catch (e: FirebaseAuthException) {
            val errorMessage = when (e.errorCode) {
                "ERROR_USER_NOT_FOUND" -> "This email is not registered"
                "ERROR_INVALID_EMAIL" -> "Invalid email format"
                else -> "Send failed: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
            
        } catch (e: Exception) {
            Result.failure(Exception("Send failed: ${e.message}"))
        }
    }
    
    /**
     * 修改密码
     * 
     * 流程：
     * 1. 使用当前密码重新认证用户（确保安全性）
     * 2. 更新为新密码
     * 
     * @param currentPassword 当前密码
     * @param newPassword 新密码
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息
     */
    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        // 输入验证
        if (currentPassword.isBlank() || newPassword.isBlank()) {
            return Result.failure(Exception("Password cannot be empty"))
        }
        
        // 验证新密码长度
        if (newPassword.length < 6) {
            return Result.failure(Exception("New password must be at least 6 characters"))
        }
        
        // 检查新密码是否与当前密码相同
        if (currentPassword == newPassword) {
            return Result.failure(Exception("New password cannot be the same as current password"))
        }
        
        val user = currentUser
        if (user == null) {
            return Result.failure(Exception("User not logged in"))
        }
        
        val email = user.email
        if (email == null) {
            return Result.failure(Exception("Unable to get user email"))
        }
        
        return try {
            // 步骤1：使用当前密码重新认证（确保是用户本人操作）
            val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()
            
            // 步骤2：更新密码
            user.updatePassword(newPassword).await()
            
            Result.success(Unit)
            
        } catch (e: FirebaseAuthException) {
            val errorMessage = when (e.errorCode) {
                "ERROR_WRONG_PASSWORD" -> "Current password is incorrect"
                "ERROR_WEAK_PASSWORD" -> "New password is too weak (at least 6 characters required)"
                "ERROR_REQUIRES_RECENT_LOGIN" -> "For security reasons, please sign in again before changing password"
                else -> "Failed to change password: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
            
        } catch (e: Exception) {
            Result.failure(Exception("Failed to change password: ${e.message}"))
        }
    }
    
    /**
     * 退出登录
     * 
     * signOut() 是同步方法，会立即清除本地认证状态
     * 不需要 await()，因为它不是异步操作
     */
    fun signOut() {
        auth.signOut()
    }
}

