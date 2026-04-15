package com.example.studyhealth.data.repository

import com.example.studyhealth.data.model.SleepRecord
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

/**
 * 睡眠记录数据仓库
 *
 * 负责处理与用户睡眠记录（存储在 Firestore 中）相关的数据操作。
 * 提供创建、读取、更新、删除和实时监听睡眠记录的功能。
 */
object SleepRepository {

    private val firestore: FirebaseFirestore = Firebase.firestore
    private const val SLEEP_RECORDS_COLLECTION = "sleepRecords"

    /**
     * 创建睡眠记录
     *
     * @param sleepRecord 睡眠记录对象
     * @return Result<String> 成功返回记录 ID，失败返回错误信息
     */
    suspend fun createSleepRecord(sleepRecord: SleepRecord): Result<String> {
        if (sleepRecord.bedTime.isBlank() || sleepRecord.wakeTime.isBlank()) {
            return Result.failure(Exception("Bed time and wake time cannot be empty"))
        }
        if (sleepRecord.duration <= 0) {
            return Result.failure(Exception("Sleep duration must be greater than 0"))
        }
        return try {
            val recordId = if (sleepRecord.id.isBlank()) {
                UUID.randomUUID().toString()
            } else {
                sleepRecord.id
            }
            val recordWithId = sleepRecord.copy(
                id = recordId,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            firestore.collection(SLEEP_RECORDS_COLLECTION)
                .document(recordId)
                .set(recordWithId)
                .await()
            Result.success(recordId)
        } catch (e: FirebaseFirestoreException) {
            val errorMessage = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied: Cannot create sleep record"
                FirebaseFirestoreException.Code.UNAVAILABLE -> "Network connection failed"
                else -> "Failed to create sleep record: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
        } catch (e: Exception) {
            Result.failure(Exception("Failed to create sleep record: ${e.message}"))
        }
    }

    /**
     * 实时监听指定用户的所有睡眠记录
     * 按日期降序排序
     *
     * @param userId 用户 ID
     * @return Flow<Result<List<SleepRecord>>> 实时返回睡眠记录列表或错误信息
     * callbackFlow将 Firestore 的监听器转换为 Flow
     * addSnapshotListener:Firestore 数据变化时自动触发
     * trySend：向 Flow 发送新数据
     * awaitClose：清理监听器，避免泄漏
     */
    fun getSleepRecordsStream(userId: String): Flow<Result<List<SleepRecord>>> = callbackFlow {
        val registration = firestore.collection(SLEEP_RECORDS_COLLECTION)
            .whereEqualTo("userId", userId)
            .orderBy("date", Query.Direction.ASCENDING) // 使用 Ascending 以共用索引
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(Exception("Failed to listen to sleep records: ${error.localizedMessage ?: "Unknown error"}")))
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val records = snapshot.toObjects(SleepRecord::class.java)
                    // 反转顺序，因为查询是升序，但我们需要降序显示（最新的在前）
                    trySend(Result.success(records.reversed()))
                } else {
                    trySend(Result.success(emptyList()))
                }
            }
        awaitClose { registration.remove() }
    }

    /**
     * 获取指定用户本周的睡眠记录
     *
     * @param userId 用户 ID
     * @return Flow<Result<List<SleepRecord>>> 返回本周的睡眠记录列表
     */
    fun getThisWeekSleepRecordsStream(userId: String): Flow<Result<List<SleepRecord>>> = callbackFlow {
        val calendar = Calendar.getInstance()
        // 获取本周的第一天（周一）
        calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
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

        val registration = firestore.collection(SLEEP_RECORDS_COLLECTION)
            .whereEqualTo("userId", userId)
            .whereGreaterThanOrEqualTo("date", startOfWeek)
            .whereLessThanOrEqualTo("date", endOfWeek)
            .orderBy("date", Query.Direction.ASCENDING) // 范围查询必须使用 Ascending
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(Exception("Failed to get this week's sleep records: ${error.localizedMessage ?: "Unknown error"}")))
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val records = snapshot.toObjects(SleepRecord::class.java)
                    trySend(Result.success(records))
                } else {
                    trySend(Result.success(emptyList()))
                }
            }
        awaitClose { registration.remove() }
    }

    /**
     * 更新睡眠记录
     *
     * @param recordId 记录 ID
     * @param updates 包含要更新字段的 Map
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息
     */
    suspend fun updateSleepRecord(recordId: String, updates: Map<String, Any>): Result<Unit> {
        return try {
            val updateMap = updates.toMutableMap()
            updateMap["updatedAt"] = System.currentTimeMillis()
            firestore.collection(SLEEP_RECORDS_COLLECTION)
                .document(recordId)
                .update(updateMap)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to update sleep record: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    /**
     * 删除睡眠记录
     *
     * @param recordId 记录 ID
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息
     */
    suspend fun deleteSleepRecord(recordId: String): Result<Unit> {
        return try {
            firestore.collection(SLEEP_RECORDS_COLLECTION)
                .document(recordId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to delete sleep record: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }
}

