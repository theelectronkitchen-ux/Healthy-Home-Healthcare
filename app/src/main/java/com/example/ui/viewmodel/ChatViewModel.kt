package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.HealthcareRepository
import com.example.data.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(
    private val repository: HealthcareRepository,
    val conversation: Conversation,
    participantKey: String,
    viewerUid: String
) : ViewModel() {

    private val _sending = MutableStateFlow(false)
    val sending: StateFlow<Boolean> = _sending.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    val messages: StateFlow<List<ChatMessage>> =
        repository.observeMessages(conversation.id, participantKey, viewerUid)
            .catch { err ->
                val firestoreError = generateSequence(err) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && err is CancellationException) throw err
                Log.w("ChatViewModel", "Message stream error", firestoreError ?: err)
                _error.value = (firestoreError ?: err).localizedMessage
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun send(senderName: String, senderRole: UserRole, text: String, onSent: () -> Unit = {}) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _sending.value = true
            val res = repository.sendMessage(conversation, senderName, senderRole, text)
            _sending.value = false
            res.onSuccess {
                _error.value = null
                onSent()
            }.onFailure { err ->
                _error.value = err.localizedMessage ?: "Failed to send message"
            }
        }
    }
}
