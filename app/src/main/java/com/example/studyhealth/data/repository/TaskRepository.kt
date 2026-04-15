package com.example.studyhealth.data.repository

import com.example.studyhealth.data.model.Task
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * 任务数据仓库
 *
 * 负责处理与用户学习任务（存储在 Firestore 中）相关的数据操作。
 * 提供添加、获取、更新、删除和实时监听任务的功能。
 */
object TaskRepository {

    private val firestore: FirebaseFirestore = Firebase.firestore
    private const val TASKS_COLLECTION = "tasks"

    /**
     * 添加一个新的任务。
     *
     * @param userId 任务所属的用户ID。
     * @param title 任务标题。
     * @param description 任务描述。
     * @param deadline 任务截止日期时间戳。
     * @param priority 任务优先级。
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息。
     */
    suspend fun addTask(
        userId: String,
        title: String,
        description: String,
        deadline: Long?,
        priority: Task.TaskPriority
    ): Result<Unit> {
        if (title.isBlank()) {
            return Result.failure(Exception("Task title cannot be empty"))
        }
        return try {
            val taskId = UUID.randomUUID().toString()
            val newTask = Task(
                id = taskId,
                userId = userId,
                title = title,
                description = description,
                deadline = deadline,
                priority = priority,
                completed = false,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            firestore.collection(TASKS_COLLECTION)
                .document(taskId)
                .set(newTask)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to add task: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    /**
     * 实时监听指定用户的所有任务。
     * 任务按创建时间降序排序。
     *
     * @param userId 用户的唯一ID。
     * @return Flow<Result<List<Task>>> 实时返回任务列表或错误信息。
     */
    fun getTasksStream(userId: String): Flow<Result<List<Task>>> = callbackFlow {
        val registration = firestore.collection(TASKS_COLLECTION)
            .whereEqualTo("userId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING) // 默认按创建时间降序
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(Exception("Failed to listen to tasks: ${error.localizedMessage ?: "Unknown error"}")))
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val tasks = snapshot.toObjects(Task::class.java)
                    trySend(Result.success(tasks))
                } else {
                    trySend(Result.success(emptyList()))
                }
            }
        awaitClose { registration.remove() }
    }

    /**
     * 更新任务的某个字段。
     *
     * @param taskId 要更新的任务ID。
     * @param updates 包含要更新字段的 Map。
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息。
     */
    suspend fun updateTask(taskId: String, updates: Map<String, Any?>): Result<Unit> {
        return try {
            firestore.collection(TASKS_COLLECTION)
                .document(taskId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to update task: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    /**
     * 切换任务完成状态。
     *
     * @param taskId 要切换状态的任务ID。
     * @param completed 任务的新完成状态。
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息。
     */
    suspend fun toggleTaskCompletion(taskId: String, completed: Boolean): Result<Unit> {
        val updates = mutableMapOf<String, Any>(
            "completed" to completed,
            "updatedAt" to System.currentTimeMillis()
        )

        if (completed) {
            updates["completedAt"] = System.currentTimeMillis()
        } else {
            // 使用 FieldValue.delete() 来删除字段，而不是设置为 null
            updates["completedAt"] = FieldValue.delete()
        }

        return updateTask(taskId, updates)
    }

    /**
     * 删除任务。
     *
     * @param taskId 要删除的任务ID。
     * @return Result<Unit> 成功返回 Unit，失败返回错误信息。
     */
    suspend fun deleteTask(taskId: String): Result<Unit> {
        return try {
            firestore.collection(TASKS_COLLECTION)
                .document(taskId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to delete task: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }
}
