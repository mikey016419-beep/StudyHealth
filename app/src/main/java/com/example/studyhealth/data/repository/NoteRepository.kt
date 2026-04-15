package com.example.studyhealth.data.repository

import com.example.studyhealth.data.model.Note
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * 笔记数据仓库
 * 
 * 负责管理笔记的 Firestore 操作
 * 包括：创建、读取、更新、删除笔记
 */
object NoteRepository {
    private val firestore: FirebaseFirestore = Firebase.firestore
    private const val NOTES_COLLECTION = "notes"
    
    /**
     * 创建笔记
     */
    suspend fun createNote(note: Note): Result<String> {
        return try {
            val docRef = firestore.collection(NOTES_COLLECTION).document()
            val noteWithId = note.copy(id = docRef.id)
            docRef.set(noteWithId).await()
            Result.success(docRef.id)
        } catch (e: FirebaseFirestoreException) {
            val errorMessage = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied: Cannot create note"
                FirebaseFirestoreException.Code.UNAVAILABLE -> "Network connection failed"
                else -> "Failed to create note: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
        } catch (e: Exception) {
            Result.failure(Exception("Failed to create note: ${e.message}"))
        }
    }
    
    /**
     * 获取用户的所有笔记（实时监听）
     */
    fun getUserNotesFlow(userId: String): Flow<List<Note>> = callbackFlow {
        val listenerRegistration = firestore.collection(NOTES_COLLECTION)
            .whereEqualTo("userId", userId)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                
                if (snapshot != null) {
                    val notes = snapshot.documents.mapNotNull {
                        it.toObject(Note::class.java)
                    }
                    trySend(notes)
                } else {
                    trySend(emptyList())
                }
            }
        
        awaitClose { listenerRegistration.remove() }
    }
    
    /**
     * 根据分类获取笔记
     */
    fun getNotesByCategoryFlow(userId: String, category: Note.NoteCategory): Flow<List<Note>> = callbackFlow {
        val listenerRegistration = firestore.collection(NOTES_COLLECTION)
            .whereEqualTo("userId", userId)
            .whereEqualTo("category", category)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                
                if (snapshot != null) {
                    val notes = snapshot.documents.mapNotNull {
                        it.toObject(Note::class.java)
                    }
                    trySend(notes)
                } else {
                    trySend(emptyList())
                }
            }
        
        awaitClose { listenerRegistration.remove() }
    }
    
    /**
     * 更新笔记
     */
    suspend fun updateNote(noteId: String, updates: Map<String, Any>): Result<Unit> {
        return try {
            val updatesWithTimestamp = updates.toMutableMap().apply {
                put("updatedAt", System.currentTimeMillis())
            }
            
            firestore.collection(NOTES_COLLECTION)
                .document(noteId)
                .update(updatesWithTimestamp)
                .await()
            
            Result.success(Unit)
        } catch (e: FirebaseFirestoreException) {
            val errorMessage = when (e.code) {
                FirebaseFirestoreException.Code.NOT_FOUND -> "Note does not exist"
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied"
                else -> "Failed to update note: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
        } catch (e: Exception) {
            Result.failure(Exception("Failed to update note: ${e.message}"))
        }
    }
    
    /**
     * 删除笔记
     */
    suspend fun deleteNote(noteId: String): Result<Unit> {
        return try {
            firestore.collection(NOTES_COLLECTION)
                .document(noteId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to delete note: ${e.message}"))
        }
    }
    
    /**
     * 搜索笔记（客户端过滤）
     * 注意：Firestore 不支持全文搜索，这里在客户端进行过滤
     */
    suspend fun searchNotes(userId: String, keyword: String): Result<List<Note>> {
        return try {
            val snapshot = firestore.collection(NOTES_COLLECTION)
                .whereEqualTo("userId", userId)
                .get()
                .await()
            
            val notes = snapshot.documents.mapNotNull {
                it.toObject(Note::class.java)
            }.filter { note ->
                note.contains(keyword)
            }
            
            Result.success(notes)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to search notes: ${e.message}"))
        }
    }
}

