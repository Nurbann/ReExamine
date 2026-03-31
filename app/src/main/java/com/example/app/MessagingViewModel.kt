package com.example.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class MessagingUiState(
    val conversations: List<ConversationPreview> = emptyList(),
    val messages: List<Message> = emptyList(),
    val recipients: List<UserProfile> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
)

class MessagingViewModel(
    private val repo: MessagingRepository = MessagingRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(MessagingUiState())
    val state: StateFlow<MessagingUiState> = _state

    private var conversationsListener: ListenerRegistration? = null
    private var messageListener: ListenerRegistration? = null

    fun loadConversations() {
        _state.value = _state.value.copy(loading = true, error = null)

        conversationsListener?.remove()
        conversationsListener = repo.listenForConversations(
            onConversationsChanged = { conversations ->
                _state.value = _state.value.copy(
                    conversations = conversations,
                    loading = false,
                    error = null
                )
            },
            onError = { errorMessage ->
                _state.value = _state.value.copy(
                    loading = false,
                    error = errorMessage
                )
            }
        )
    }

    fun loadMessages(conversationId: String) {
        _state.value = _state.value.copy(loading = true, error = null)

        messageListener?.remove()
        messageListener = repo.listenForMessages(
            conversationId = conversationId,
            onMessagesChanged = { messages ->
                _state.value = _state.value.copy(
                    messages = messages,
                    loading = false,
                    error = null
                )
            },
            onError = { errorMessage ->
                _state.value = _state.value.copy(
                    loading = false,
                    error = errorMessage
                )
            }
        )
    }

    fun sendMessage(
        conversationId: String,
        text: String,
        participants: List<String>,
        onSent: () -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                repo.sendMessage(conversationId, text, participants)
                onSent()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    error = e.message ?: "Failed to send message"
                )
            }
        }
    }

    fun startConversationByEmail(
        email: String,
        currentUserUid: String,
        onSuccess: (String, List<String>) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val otherUser = repo.findUserByEmail(email)
                    ?: throw Exception("No user found with that email")

                if (otherUser.uid == currentUserUid) {
                    throw Exception("You cannot message yourself")
                }

                val conversationId = makeConversationId(currentUserUid, otherUser.uid)
                val participants = listOf(currentUserUid, otherUser.uid)

                onSuccess(conversationId, participants)
            } catch (e: Exception) {
                onError(e.message ?: "Failed to start conversation")
            }
        }
    }

    fun loadAvailableRecipients(currentUser: UserProfile) {
        viewModelScope.launch {
            try {
                val recipients = repo.getAvailableRecipients(currentUser)
                _state.value = _state.value.copy(
                    recipients = recipients,
                    error = null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    error = e.message ?: "Failed to load recipients"
                )
            }
        }
    }

    //strtconvo
    fun startConversationWithUser(
        currentUser: UserProfile,
        selectedUser: UserProfile,
        onSuccess: (String, List<String>) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                if (currentUser.uid == selectedUser.uid) {
                    throw Exception("You cannot message yourself")
                }

                val conversationId = makeConversationId(currentUser.uid, selectedUser.uid)
                val participants = listOf(currentUser.uid, selectedUser.uid)

                onSuccess(conversationId, participants)
            } catch (e: Exception) {
                onError(e.message ?: "Failed to start conversation")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        conversationsListener?.remove()
        messageListener?.remove()
    }
}