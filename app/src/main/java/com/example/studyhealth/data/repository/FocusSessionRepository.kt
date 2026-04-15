package com.example.studyhealth.data.repository

import com.example.studyhealth.data.model.FocusSession
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * 番茄专注记录数据仓库
 *
 * 负责处理与用户番茄专注会话记录（存储在 Firestore 中）相关的数据操作。
 * 提供添加、获取和实时监听专注记录的功能。
 */
object FocusSessionRepository {

    private val firestore: FirebaseFirestore = Firebase.firestore
    private const val FOCUS_SESSIONS_COLLECTION = "focusSessions"

    /**
     * 添加一个新的专注会话记录。
     *
     * @param session 要添加的 FocusSession 对象。
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息。
     */
    suspend fun addFocusSession(session: FocusSession): Result<Unit> {
        return try {
            firestore.collection(FOCUS_SESSIONS_COLLECTION)
                .document(session.id) // 使用模型中提供的ID
                .set(session)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to add focus session: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    /**
     * 实时监听指定用户的所有专注会话记录。
     * 记录按开始时间降序排序。
     *
     * @param userId 用户的唯一ID。
     * @return Flow<Result<List<FocusSession>>> 实时返回专注记录列表或错误信息。
     */
    fun getFocusSessionsStream(userId: String): Flow<Result<List<FocusSession>>> = callbackFlow {
        val registration = firestore.collection(FOCUS_SESSIONS_COLLECTION)
            .whereEqualTo("userId", userId)
            .orderBy("startTime", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(Exception("Failed to listen to focus sessions: ${error.localizedMessage ?: "Unknown error"}")))
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val sessions = snapshot.toObjects(FocusSession::class.java)
                    trySend(Result.success(sessions))
                } else {
                    trySend(Result.success(emptyList())) // 没有数据时返回空列表
                }
            }
        awaitClose { registration.remove() }
    }

    /**
     * 获取指定用户在某个时间范围内的专注总时长。
     *
     * @param userId 用户的唯一ID。
     * @param startTimeMillis 范围开始时间戳（包含）。
     * @param endTimeMillis 范围结束时间戳（包含）。
     * @return Result<Long> 成功返回总时长（分钟），失败返回错误信息。
     */
    suspend fun getTotalFocusDuration(
        userId: String,
        startTimeMillis: Long,
        endTimeMillis: Long
    ): Result<Long> {
        return try {
            val querySnapshot = firestore.collection(FOCUS_SESSIONS_COLLECTION)
                .whereEqualTo("userId", userId)
                .whereEqualTo("type", "FOCUS") // 只统计专注会话
                .whereGreaterThanOrEqualTo("startTime", startTimeMillis)
                .whereLessThanOrEqualTo("endTime", endTimeMillis)
                .get()
                .await()

            val totalDuration = querySnapshot.documents.sumOf {
                it.toObject(FocusSession::class.java)?.duration?.toLong() ?: 0L
            }
            Result.success(totalDuration)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to get total focus duration: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }
}
