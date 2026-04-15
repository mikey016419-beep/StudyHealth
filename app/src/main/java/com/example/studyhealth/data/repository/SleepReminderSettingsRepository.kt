package com.example.studyhealth.data.repository

import com.example.studyhealth.data.model.SleepReminderSettings
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * 作息提醒设置数据仓库
 *
 * 负责管理用户作息提醒设置的 Firestore 操作
 * 包括：创建、读取、更新提醒设置
 *
 * Firestore 数据结构：
 * users/{userId}/settings/sleepReminder/
 *   ├── isEnabled: Boolean
 *   ├── wakeUpTime: String ("HH:MM")
 *   ├── bedTime: String ("HH:MM")
 *   ├── createdAt: Long
 *   └── updatedAt: Long
 */
object SleepReminderSettingsRepository {
    
    private val firestore: FirebaseFirestore = Firebase.firestore
    private const val USERS_COLLECTION = "users"
    private const val SETTINGS_SUBCOLLECTION = "settings"
    private const val SLEEP_REMINDER_DOCUMENT = "sleepReminder"
    
    /**
     * 获取提醒设置（一次性）
     *
     * @param userId 用户 ID
     * @return Result<SleepReminderSettings> 成功返回设置，失败返回错误信息
     */
    suspend fun getReminderSettings(userId: String): Result<SleepReminderSettings> {
        return try {
            val document = firestore.collection(USERS_COLLECTION)
                .document(userId)
                .collection(SETTINGS_SUBCOLLECTION)
                .document(SLEEP_REMINDER_DOCUMENT)
                .get()
                .await()
            
            if (!document.exists()) {
                // 如果文档不存在，返回默认设置
                return Result.success(SleepReminderSettings())
            }
            
            val settings = document.toObject(SleepReminderSettings::class.java)
                ?: return Result.success(SleepReminderSettings())
            
            Result.success(settings)
            
        } catch (e: FirebaseFirestoreException) {
            val errorMessage = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    "Permission denied: Cannot read reminder settings"
                }
                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    "Network connection failed, please check your network and try again"
                }
                else -> "Failed to get reminder settings: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
            
        } catch (e: Exception) {
            Result.failure(Exception("Failed to get reminder settings: ${e.message}"))
        }
    }
    
    /**
     * 获取提醒设置（实时监听）
     *
     * @param userId 用户 ID
     * @return Flow<Result<SleepReminderSettings>> 实时返回提醒设置或错误信息
     */
    fun getReminderSettingsStream(userId: String): Flow<Result<SleepReminderSettings>> = callbackFlow {
        val registration = firestore.collection(USERS_COLLECTION)
            .document(userId)
            .collection(SETTINGS_SUBCOLLECTION)
            .document(SLEEP_REMINDER_DOCUMENT)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(Exception("Failed to listen to reminder settings: ${error.localizedMessage ?: "Unknown error"}")))
                    return@addSnapshotListener
                }
                
                if (snapshot != null && snapshot.exists()) {
                    val settings = snapshot.toObject(SleepReminderSettings::class.java)
                        ?: SleepReminderSettings()
                    trySend(Result.success(settings))
                } else {
                    // 文档不存在，返回默认设置
                    trySend(Result.success(SleepReminderSettings()))
                }
            }
        awaitClose { registration.remove() }
    }
    
    /**
     * 保存提醒设置
     *
     * @param userId 用户 ID
     * @param settings 提醒设置
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息
     */
    suspend fun saveReminderSettings(userId: String, settings: SleepReminderSettings): Result<Unit> {
        return try {
            // 添加时间戳
            val settingsWithTimestamp = settings.copy(
                // 注意：SleepReminderSettings 目前没有时间戳字段
                // 如果需要，可以在模型中添加 createdAt 和 updatedAt
            )
            
            firestore.collection(USERS_COLLECTION)
                .document(userId)
                .collection(SETTINGS_SUBCOLLECTION)
                .document(SLEEP_REMINDER_DOCUMENT)
                .set(settingsWithTimestamp)
                .await()
            
            Result.success(Unit)
            
        } catch (e: FirebaseFirestoreException) {
            val errorMessage = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    "Permission denied: Cannot save reminder settings"
                }
                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    "Network connection failed, please check your network and try again"
                }
                else -> "Failed to save reminder settings: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
            
        } catch (e: Exception) {
            Result.failure(Exception("Failed to save reminder settings: ${e.message}"))
        }
    }
    
    /**
     * 更新提醒设置（部分更新）
     *
     * @param userId 用户 ID
     * @param updates 包含要更新字段的 Map
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息
     */
    suspend fun updateReminderSettings(userId: String, updates: Map<String, Any>): Result<Unit> {
        return try {
            firestore.collection(USERS_COLLECTION)
                .document(userId)
                .collection(SETTINGS_SUBCOLLECTION)
                .document(SLEEP_REMINDER_DOCUMENT)
                .update(updates)
                .await()
            
            Result.success(Unit)
            
        } catch (e: FirebaseFirestoreException) {
            val errorMessage = when (e.code) {
                FirebaseFirestoreException.Code.NOT_FOUND -> {
                    // 文档不存在，使用 set 创建
                    return saveReminderSettings(userId, SleepReminderSettings())
                }
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    "Permission denied: Cannot update reminder settings"
                }
                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    "Network connection failed, please check your network and try again"
                }
                else -> "Failed to update reminder settings: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
            
        } catch (e: Exception) {
            Result.failure(Exception("Failed to update reminder settings: ${e.message}"))
        }
    }
    
    /**
     * 删除提醒设置
     *
     * @param userId 用户 ID
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息
     */
    suspend fun deleteReminderSettings(userId: String): Result<Unit> {
        return try {
            firestore.collection(USERS_COLLECTION)
                .document(userId)
                .collection(SETTINGS_SUBCOLLECTION)
                .document(SLEEP_REMINDER_DOCUMENT)
                .delete()
                .await()
            
            Result.success(Unit)
            
        } catch (e: Exception) {
            Result.failure(Exception("Failed to delete reminder settings: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }
}

