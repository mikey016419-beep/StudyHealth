package com.example.studyhealth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyhealth.data.model.Note
import com.example.studyhealth.data.repository.AuthRepository
import com.example.studyhealth.data.repository.NoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NoteViewModel : ViewModel() {
    
    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _operationState = MutableStateFlow<OperationState>(OperationState.Idle)
    val operationState: StateFlow<OperationState> = _operationState.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    fun startObservingNotes() {
        viewModelScope.launch {
            _isLoading.value = true
            
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _errorMessage.value = "User not logged in"
                _isLoading.value = false
                return@launch
            }
            
            try {
                NoteRepository.getUserNotesFlow(userId).collect { noteList ->
                    _notes.value = noteList
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _errorMessage.value = "Failed to load notes: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun createNote(title: String, content: String, category: Note.NoteCategory) {
        if (title.isBlank()) {
            _operationState.value = OperationState.Error("Note title cannot be empty")
            return
        }
        
        viewModelScope.launch {
            _operationState.value = OperationState.Loading
            
            val userId = AuthRepository.currentUser?.uid
            if (userId == null) {
                _operationState.value = OperationState.Error("User not logged in")
                return@launch
            }
            
            val note = Note(
                userId = userId,
                title = title,
                content = content,
                category = category,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            
            val result = NoteRepository.createNote(note)
            
            result.onSuccess {
                _operationState.value = OperationState.Success("Note created")
            }.onFailure { exception ->
                _operationState.value = OperationState.Error(exception.message ?: "Failed to create")
            }
        }
    }
    
    fun updateNote(noteId: String, title: String, content: String, category: Note.NoteCategory) {
        viewModelScope.launch {
            _operationState.value = OperationState.Loading
            
            val updates = mapOf(
                "title" to title,
                "content" to content,
                "category" to category
            )
            
            val result = NoteRepository.updateNote(noteId, updates)
            
            result.onSuccess {
                _operationState.value = OperationState.Success("Note updated")
            }.onFailure { exception ->
                _operationState.value = OperationState.Error(exception.message ?: "Update failed")
            }
        }
    }
    
    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            _operationState.value = OperationState.Loading
            
            val result = NoteRepository.deleteNote(noteId)
            
            result.onSuccess {
                _operationState.value = OperationState.Success("Note deleted")
            }.onFailure { exception ->
                _operationState.value = OperationState.Error(exception.message ?: "Failed to delete")
            }
        }
    }
    
    fun resetOperationState() {
        _operationState.value = OperationState.Idle
    }
    
    fun clearErrorMessage() {
        _errorMessage.value = null
    }
    
    sealed class OperationState {
        object Idle : OperationState()
        object Loading : OperationState()
        data class Success(val message: String) : OperationState()
        data class Error(val message: String) : OperationState()
    }
}

