package com.example.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch


data class AuthUiState(
    val loading: Boolean = false,
    val user: UserProfile? = null,
    val error: String? = null
)

class AuthViewModel(
    private val repo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state

    fun signIn(email: String, password: String) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            try {
                val user = repo.signIn(email.trim(), password)
                _state.value = AuthUiState(user = user)
            } catch (e: Exception) {
                _state.value = AuthUiState(error = e.message ?: "Sign-in failed")
            }
        }
    }

    fun signUp(email: String, password: String, requestedRole: String, firstName: String, lastName: String) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            try {
                val user = repo.signUp(email.trim(), password, requestedRole, firstName, lastName)
                _state.value = AuthUiState(user = user)
            } catch (e: Exception) {
                _state.value = AuthUiState(error = e.message ?: "Sign-up failed")
            }
        }
    }

    fun signOut() {
        repo.signOut()
        _state.value = AuthUiState()
    }

    fun sendPasswordReset(email: String) {
        _state.value = _state.value.copy(loading = true, error = null)

        viewModelScope.launch {
            try {
                repo.sendPasswordReset(email.trim())

                _state.value = _state.value.copy(
                    loading = false,
                    error = "Password reset email sent."
                )

            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message ?: "Failed to send reset email"
                )
            }
        }
    }
}
