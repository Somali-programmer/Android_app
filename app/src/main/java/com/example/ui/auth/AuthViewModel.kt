package com.example.ui.auth

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.repository.AuthError
import com.example.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    SIGN_IN,
    SIGN_UP
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    @param:StringRes val errorMessageRes: Int? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun setMode(mode: AuthMode) {
        _uiState.update {
            it.copy(mode = mode, errorMessageRes = null)
        }
    }

    fun onFullNameChange(value: String) {
        _uiState.update { it.copy(fullName = value, errorMessageRes = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessageRes = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessageRes = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, errorMessageRes = null) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.isLoading) return

        val validationError = when (state.mode) {
            AuthMode.SIGN_IN -> validateSignIn(state)
            AuthMode.SIGN_UP -> validateSignUp(state)
        }
        if (validationError != null) {
            _uiState.update { it.copy(errorMessageRes = validationError) }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessageRes = null) }
        viewModelScope.launch {
            val result = when (state.mode) {
                AuthMode.SIGN_IN -> authRepository.signIn(state.email, state.password)
                AuthMode.SIGN_UP -> authRepository.signUp(state.fullName, state.email, state.password)
            }
            result.onSuccess {
                _uiState.update { it.copy(isLoading = false, password = "", confirmPassword = "") }
            }.onFailure { error ->
                val errorRes = when (error) {
                    is AuthError.EmailAlreadyExists -> R.string.auth_error_email_exists
                    is AuthError.InvalidCredentials -> R.string.auth_error_invalid_credentials
                    else -> R.string.auth_error_generic
                }
                _uiState.update { it.copy(isLoading = false, errorMessageRes = errorRes) }
            }
        }
    }

    private fun validateSignIn(state: AuthUiState): Int? = when {
        !emailRegex.matches(state.email.trim()) -> R.string.auth_error_email_invalid
        state.password.length < 6 -> R.string.auth_error_password_short
        else -> null
    }

    private fun validateSignUp(state: AuthUiState): Int? = when {
        state.fullName.trim().isEmpty() -> R.string.auth_error_name_required
        !emailRegex.matches(state.email.trim()) -> R.string.auth_error_email_invalid
        state.password.length < 6 -> R.string.auth_error_password_short
        state.password != state.confirmPassword -> R.string.auth_error_password_mismatch
        else -> null
    }
}
