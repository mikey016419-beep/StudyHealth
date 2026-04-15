package com.example.studyhealth.data.repository

import com.example.studyhealth.data.model.User
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * 用户数据仓库
 * 
 * 负责管理用户信息的 Firestore 操作
 * 包括：创建、读取、更新用户信息
 * 
 * 使用 object 关键字创建单例，确保全局只有一个 Firestore 实例
 * 
 * Firestore 架构说明：
 * - Collection（集合）：类似数据库中的表，这里是 "users"
 * - Document（文档）：类似表中的一行，文档 ID 使用用户的 UID
 * - Field（字段）：文档中的键值对，对应 User 类的属性
 * 
 * 数据结构：
 * users (集合)
 *   └── {userId} (文档 ID = Firebase Auth UID)
 *       ├── email: "user@example.com"
 *       ├── nickname: "用户昵称"
 *       ├── avatarUrl: "https://..."
 *       ├── createdAt: 1234567890
 *       └── updatedAt: 1234567890
 */
object UserRepository {
    /**
     * Cloud Firestore 实例
     * 使用 Kotlin 扩展属性方式获取（推荐）
     */
    private val firestore: FirebaseFirestore = Firebase.firestore
    
    /**
     * Firestore 中用户信息的集合名称
     */
    private const val USERS_COLLECTION = "users"
    
    /**
     * 创建用户信息
     * 
     * 当用户注册成功后调用此方法，在 Firestore 中创建用户文档
     * 
     * @param user 用户信息对象
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息
     * 
     * suspend 关键字：表示这是一个挂起函数，可以在协程中调用
     */
    suspend fun createUser(user: User): Result<Unit> {
        return try {
            // 使用用户 ID 作为文档 ID，方便后续查询
            // set() 方法会自动将 User 对象转换为 Map 存储
            // await() 等待异步操作完成
            firestore.collection(USERS_COLLECTION)
                .document(user.id)
                .set(user)
                .await()
            
            Result.success(Unit)
            
        } catch (e: FirebaseFirestoreException) {
            // Firestore 特定错误
            val errorMessage = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    "Permission denied: Cannot create user information.\n" +
                    "Please configure Firestore security rules in Firebase Console:\n" +
                    "Allow authenticated users to create their own user documents"
                }
                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    "Network connection failed, please check your network and try again"
                }
                else -> "Failed to create user information: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
            
        } catch (e: Exception) {
            Result.failure(Exception("Failed to create user information: ${e.message}"))
        }
    }
    
    /**
     * 获取用户信息（一次性）
     * 
     * 根据用户 ID 从 Firestore 获取用户信息
     * 
     * @param userId 用户 ID（Firebase Auth UID）
     * @return Result<User> 成功返回用户信息，失败返回错误信息
     */
    suspend fun getUser(userId: String): Result<User> {
        return try {
            // 获取指定 ID 的文档
            val document = firestore.collection(USERS_COLLECTION)
                .document(userId)
                .get()
                .await()
            
            // 检查文档是否存在
            if (!document.exists()) {
                return Result.failure(Exception("User information does not exist"))
            }
            
            // 将 Firestore 文档转换为 User 对象
            // toObject() 会自动将 Map 转换为指定类型的对象
            val user = document.toObject(User::class.java)
                ?: return Result.failure(Exception("Unable to parse user information"))
            
            Result.success(user)
            
        } catch (e: FirebaseFirestoreException) {
            val errorMessage = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    "Permission denied: Cannot read user information"
                }
                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    "Network connection failed, please check your network and try again"
                }
                else -> "Failed to get user information: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
            
        } catch (e: Exception) {
            Result.failure(Exception("Failed to get user information: ${e.message}"))
        }
    }
    
    /**
     * 获取用户信息（实时监听）
     * 
     * 使用 Flow 实时监听 Firestore 中的用户信息变化
     * 当 Firestore 中的数据发生变化时，会自动推送新数据
     * 
     * @param userId 用户 ID
     * @return Flow<User> 用户信息流
     * 
     * Flow 说明：
     * - 类似于 RxJava 的 Observable 或 LiveData
     * - 冷流：只有在被收集（collect）时才会开始执行
     * - 支持协程，更符合 Kotlin 风格
     */
    fun getUserFlow(userId: String): Flow<User?> = callbackFlow {
        // 添加 Firestore 快照监听器
        // 每当文档发生变化时，都会触发回调
        val listenerRegistration = firestore.collection(USERS_COLLECTION)
            .document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    // 发生错误，关闭 Flow
                    close(error)
                    return@addSnapshotListener
                }
                
                if (snapshot != null && snapshot.exists()) {
                    // 文档存在，转换为 User 对象并发送
                    val user = snapshot.toObject(User::class.java)
                    trySend(user)
                } else {
                    // 文档不存在，发送 null
                    trySend(null)
                }
            }
        
        // 当 Flow 被取消时，移除监听器，避免内存泄漏
        awaitClose {
            listenerRegistration.remove()
        }
    }
    
    /**
     * 更新用户信息
     * 
     * 更新 Firestore 中的用户信息
     * 
     * @param userId 用户 ID
     * @param updates Map 包含要更新的字段和值
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息
     * 
     * 示例：
     * updateUser(userId, mapOf("nickname" to "新昵称"))
     */
    suspend fun updateUser(userId: String, updates: Map<String, Any>): Result<Unit> {
        return try {
            // 添加最后更新时间
            val updatesWithTimestamp = updates.toMutableMap().apply {
                put("updatedAt", System.currentTimeMillis())
            }
            
            // 使用 update() 方法只更新指定的字段
            // 不会覆盖其他字段
            firestore.collection(USERS_COLLECTION)
                .document(userId)
                .update(updatesWithTimestamp)
                .await()
            
            Result.success(Unit)
            
        } catch (e: FirebaseFirestoreException) {
            val errorMessage = when (e.code) {
                FirebaseFirestoreException.Code.NOT_FOUND -> {
                    "User information does not exist"
                }
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    "Permission denied: Cannot update user information"
                }
                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    "Network connection failed, please check your network and try again"
                }
                else -> "Failed to update user information: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
            
        } catch (e: Exception) {
            Result.failure(Exception("Failed to update user information: ${e.message}"))
        }
    }
    
    /**
     * 更新用户昵称
     * 
     * 便捷方法，专门用于更新昵称
     * 
     * @param userId 用户 ID
     * @param nickname 新昵称
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息
     */
    suspend fun updateNickname(userId: String, nickname: String): Result<Unit> {
        if (nickname.isBlank()) {
            return Result.failure(Exception("Nickname cannot be empty"))
        }
        
        return updateUser(userId, mapOf("nickname" to nickname))
    }
    
    /**
     * 更新用户头像 URL
     * 
     * 便捷方法，专门用于更新头像 URL
     * 
     * @param userId 用户 ID
     * @param avatarUrl 新头像 URL
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息
     */
    suspend fun updateAvatarUrl(userId: String, avatarUrl: String): Result<Unit> {
        return updateUser(userId, mapOf("avatarUrl" to avatarUrl))
    }
    
    /**
     * 删除用户信息
     * 
     * 从 Firestore 中删除用户文档
     * 注意：这不会删除 Firebase Auth 中的账号
     * 
     * @param userId 用户 ID
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息
     */
    suspend fun deleteUser(userId: String): Result<Unit> {
        return try {
            firestore.collection(USERS_COLLECTION)
                .document(userId)
                .delete()
                .await()
            
            Result.success(Unit)
            
        } catch (e: FirebaseFirestoreException) {
            val errorMessage = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    "Permission denied: Cannot delete user information"
                }
                else -> "Failed to delete user information: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
            
        } catch (e: Exception) {
            Result.failure(Exception("Failed to delete user information: ${e.message}"))
        }
    }
}

