package com.example.studyhealth.data.repository

import com.example.studyhealth.data.model.HealthLog
import com.example.studyhealth.data.model.WaterRecord
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import java.util.UUID
import kotlin.math.log

/**
 * 健康数据仓库
 *
 * 负责处理与用户健康记录（存储在 Firestore 中）相关的数据操作。
 * 包括饮水记录和健康日志的创建、读取、更新、删除和实时监听功能。
 */
object HealthRepository {

    private val firestore: FirebaseFirestore = Firebase.firestore
    private const val WATER_RECORDS_COLLECTION = "waterRecords"
    private const val HEALTH_LOGS_COLLECTION = "healthLogs"

    // ============================================
    // 饮水记录相关操作
    // ============================================

    /**
     * 添加饮水记录
     *
     * @param userId 用户 ID
     * @param amount 饮水量（毫升），必须为正数
     * @return Result<String> 成功返回记录 ID，失败返回错误信息
     */
    suspend fun addWaterRecord(userId: String, amount: Int): Result<String> {
        if (amount <= 0) {
            return Result.failure(Exception("Water amount must be greater than 0"))
        }
        return try {
            val recordId = UUID.randomUUID().toString()
            val record = WaterRecord(
                id = recordId,
                userId = userId,
                amount = amount,
                timestamp = System.currentTimeMillis(),
                createdAt = System.currentTimeMillis()
            )
            firestore.collection(WATER_RECORDS_COLLECTION)
                .document(recordId)
                .set(record)
                .await()
            Result.success(recordId)
        } catch (e: FirebaseFirestoreException) {
            val errorMessage = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied: Cannot add water record"
                FirebaseFirestoreException.Code.UNAVAILABLE -> "Network connection failed"
                else -> "Failed to add water record: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
        } catch (e: Exception) {
            Result.failure(Exception("Failed to add water record: ${e.message}"))
        }
    }

    /**
     * 实时监听指定用户的所有饮水记录
     * 按时间戳降序排序
     *
     * @param userId 用户 ID
     * @return Flow<Result<List<WaterRecord>>> 实时返回饮水记录列表或错误信息
     */
    fun getWaterRecordsStream(userId: String): Flow<Result<List<WaterRecord>>> = callbackFlow {
        val registration = firestore.collection(WATER_RECORDS_COLLECTION)
            .whereEqualTo("userId", userId)
            .orderBy("timestamp", Query.Direction.ASCENDING) // 使用 Ascending 以共用索引
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(Exception("Failed to listen to water records: ${error.localizedMessage ?: "Unknown error"}")))
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val records = snapshot.toObjects(WaterRecord::class.java)
                    // 反转顺序，因为查询是升序，但我们需要降序显示（最新的在前）
                    trySend(Result.success(records.reversed()))
                } else {
                    trySend(Result.success(emptyList()))
                }
            }
        awaitClose { registration.remove() }
    }

    /**
     * 获取指定用户今天的饮水记录
     *
     * @param userId 用户 ID
     * @return Flow<Result<List<WaterRecord>>> 返回今天的饮水记录列表
     */
    fun getTodayWaterRecordsStream(userId: String): Flow<Result<List<WaterRecord>>> = callbackFlow {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startOfDay = calendar.timeInMillis

        calendar.add(Calendar.DAY_OF_YEAR, 1)
        val endOfDay = calendar.timeInMillis

        val registration = firestore.collection(WATER_RECORDS_COLLECTION)
            .whereEqualTo("userId", userId)
            .whereGreaterThanOrEqualTo("timestamp", startOfDay)
            .whereLessThan("timestamp", endOfDay)
            .orderBy("timestamp", Query.Direction.ASCENDING) // 范围查询必须使用 Ascending
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(Exception("Failed to get today's water records: ${error.localizedMessage ?: "Unknown error"}")))
                    android.util.Log.d("HealthRepository", "Failed to get today's water records: ${error.localizedMessage ?: "Unknown error"}")
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val records = snapshot.toObjects(WaterRecord::class.java)
                    // 反转顺序，因为查询是升序，但我们需要降序显示（最新的在前）
                    trySend(Result.success(records.reversed()))
                } else {
                    trySend(Result.success(emptyList()))
                }
            }
        awaitClose { registration.remove() }
    }

    /**
     * 获取指定用户本周的饮水记录
     *
     * @param userId 用户 ID
     * @return Flow<Result<List<WaterRecord>>> 返回本周的饮水记录列表
     */
    fun getThisWeekWaterRecordsStream(userId: String): Flow<Result<List<WaterRecord>>> = callbackFlow {
        val calendar = Calendar.getInstance()
        // 获取本周的第一天（周一）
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
        val startOfWeek = calendar.timeInMillis

        // 获取本周的最后一天（周日）的结束时间
        calendar.add(Calendar.DAY_OF_WEEK, 6)
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        val endOfWeek = calendar.timeInMillis

        val registration = firestore.collection(WATER_RECORDS_COLLECTION)
            .whereEqualTo("userId", userId)
            .whereGreaterThanOrEqualTo("timestamp", startOfWeek)
            .whereLessThanOrEqualTo("timestamp", endOfWeek)
            .orderBy("timestamp", Query.Direction.ASCENDING) // 范围查询必须使用 Ascending
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(Exception("Failed to get this week's water records: ${error.localizedMessage ?: "Unknown error"}")))
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val records = snapshot.toObjects(WaterRecord::class.java)
                    trySend(Result.success(records))
                } else {
                    trySend(Result.success(emptyList()))
                }
            }
        awaitClose { registration.remove() }
    }

    /**
     * 获取指定用户本周的健康日志
     *
     * @param userId 用户 ID
     * @return Flow<Result<List<HealthLog>>> 返回本周的健康日志列表
     * 
     * 注意：此查询需要 Firestore 复合索引：
     * Collection: healthLogs
     * Fields: userId (Ascending), date (Ascending)
     */
    fun getThisWeekHealthLogsStream(userId: String): Flow<Result<List<HealthLog>>> = callbackFlow {
        val calendar = Calendar.getInstance()
        // 获取本周的第一天（周一）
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
        val startOfWeek = calendar.timeInMillis

        // 获取本周的最后一天（周日）的结束时间
        calendar.add(Calendar.DAY_OF_WEEK, 6)
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        val endOfWeek = calendar.timeInMillis

        val registration = firestore.collection(HEALTH_LOGS_COLLECTION)
            .whereEqualTo("userId", userId)
            .whereGreaterThanOrEqualTo("date", startOfWeek)
            .whereLessThanOrEqualTo("date", endOfWeek)
            .orderBy("date", Query.Direction.ASCENDING) // 范围查询必须使用 Ascending
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    // 如果是索引错误，提供更友好的提示
                    val errorMessage = if (error.message?.contains("index") == true || 
                                          error.message?.contains("FAILED_PRECONDITION") == true) {
                        "Firestore index required. Please click the link in the error message to create the index, or contact the administrator."
                    } else {
                        "Failed to get this week's health logs: ${error.localizedMessage ?: "Unknown error"}"
                    }
                    trySend(Result.failure(Exception(errorMessage)))
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val logs = snapshot.toObjects(HealthLog::class.java)
                    trySend(Result.success(logs))
                } else {
                    trySend(Result.success(emptyList()))
                }
            }
        awaitClose { registration.remove() }
    }

    /**
     * 删除饮水记录
     *
     * @param recordId 记录 ID
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息
     */
    suspend fun deleteWaterRecord(recordId: String): Result<Unit> {
        return try {
            firestore.collection(WATER_RECORDS_COLLECTION)
                .document(recordId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to delete water record: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    // ============================================
    // 健康日志相关操作
    // ============================================

    /**
     * 创建健康日志
     *
     * @param healthLog 健康日志对象
     * @return Result<String> 成功返回日志 ID，失败返回错误信息
     */
    suspend fun createHealthLog(healthLog: HealthLog): Result<String> {
        if (healthLog.note.isBlank()) {
            return Result.failure(Exception("Note cannot be empty"))
        }
        return try {
            val logId = if (healthLog.id.isBlank()) {
                UUID.randomUUID().toString()
            } else {
                healthLog.id
            }
            val logWithId = healthLog.copy(
                id = logId,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            firestore.collection(HEALTH_LOGS_COLLECTION)
                .document(logId)
                .set(logWithId)
                .await()
            Result.success(logId)
        } catch (e: FirebaseFirestoreException) {
            val errorMessage = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied: Cannot create health log"
                FirebaseFirestoreException.Code.UNAVAILABLE -> "Network connection failed"
                else -> "Failed to create health log: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
        } catch (e: Exception) {
            Result.failure(Exception("Failed to create health log: ${e.message}"))
        }
    }

    /**
     * 实时监听指定用户的所有健康日志
     * 按日期降序排序
     *
     * @param userId 用户 ID
     * @return Flow<Result<List<HealthLog>>> 实时返回健康日志列表或错误信息
     */
    fun getHealthLogsStream(userId: String): Flow<Result<List<HealthLog>>> = callbackFlow {
        val registration = firestore.collection(HEALTH_LOGS_COLLECTION)
            .whereEqualTo("userId", userId)
            .orderBy("date", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(Exception("Failed to listen to health logs: ${error.localizedMessage ?: "Unknown error"}")))
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val logs = snapshot.toObjects(HealthLog::class.java)
                    trySend(Result.success(logs))
                } else {
                    trySend(Result.success(emptyList()))
                }
            }
        awaitClose { registration.remove() }
    }

    /**
     * 更新健康日志
     *
     * @param logId 日志 ID
     * @param updates 包含要更新字段的 Map
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息
     */
    suspend fun updateHealthLog(logId: String, updates: Map<String, Any>): Result<Unit> {
        return try {
            val updateMap = updates.toMutableMap()
            updateMap["updatedAt"] = System.currentTimeMillis()
            firestore.collection(HEALTH_LOGS_COLLECTION)
                .document(logId)
                .update(updateMap)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to update health log: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    /**
     * 删除健康日志
     *
     * @param logId 日志 ID
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息
     */
    suspend fun deleteHealthLog(logId: String): Result<Unit> {
        return try {
            firestore.collection(HEALTH_LOGS_COLLECTION)
                .document(logId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to delete health log: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }
}

