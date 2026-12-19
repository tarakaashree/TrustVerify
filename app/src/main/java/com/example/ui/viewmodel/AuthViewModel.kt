package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.UserEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthState
import com.example.data.repository.PendingOtp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val authState: AuthState = AuthState.Unauthenticated,
    val pendingOtp: PendingOtp? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.authState.collect { state ->
                _uiState.value = _uiState.value.copy(
                    authState = state,
                    isLoading = false
                )
            }
        }
        viewModelScope.launch {
            authRepository.pendingOtp.collect { pending ->
                _uiState.value = _uiState.value.copy(
                    pendingOtp = pending
                )
            }
        }
    }

    /**
     * Standard Login with registered email and password.
     */
    fun login(email: String, pass: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            val result = authRepository.login(email, pass)
            result.fold(
                onSuccess = { user ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = "Welcome back, ${user.fullName}"
                    )
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Login failed"
                    )
                }
            )
        }
    }

    /** Email-only login used by the simplified authentication screen. */
    fun loginWithRegisteredEmail(email: String, password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            authRepository.loginWithRegisteredEmail(email, password).fold(
                onSuccess = { user ->
                    _uiState.value = _uiState.value.copy(isLoading = false, successMessage = "Welcome back, ${user.fullName}")
                    onSuccess()
                },
                onFailure = { error -> _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = error.message ?: "Login failed") }
            )
        }
    }

    /** Email-only account creation; intentionally does not send or verify an OTP. */
    fun createAccount(email: String, password: String, name: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            authRepository.registerEmail(email, password, name).fold(
                onSuccess = { user ->
                    _uiState.value = _uiState.value.copy(isLoading = false, successMessage = "Account created for ${user.email}")
                    onSuccess()
                },
                onFailure = { error -> _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = error.message ?: "Could not create account") }
            )
        }
    }

    /**
     * Initiates official registration by validating email and dispatching single-use OTP code.
     */
    fun initiateRegistration(email: String, pass: String, name: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            val result = authRepository.initiateRegistration(email, pass, name)
            result.fold(
                onSuccess = { pending ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        pendingOtp = pending,
                        successMessage = "Verification code requested for ${pending.email}. Check your inbox."
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Sign up initiation failed"
                    )
                }
            )
        }
    }

    /**
     * Requests login via OTP sent to registered email.
     */
    fun requestLoginOtp(email: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            val result = authRepository.requestLoginOtp(email)
            result.fold(
                onSuccess = { pending ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        pendingOtp = pending,
                        successMessage = "Verification code requested for ${pending.email}. Check your inbox."
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Could not request OTP"
                    )
                }
            )
        }
    }

    /**
     * Verifies single-use 6-digit OTP code to complete registration or login.
     */
    fun verifyOtp(enteredCode: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            val result = authRepository.verifyOtp(enteredCode)
            result.fold(
                onSuccess = { user ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        pendingOtp = null,
                        successMessage = "Email verified successfully! Welcome, ${user.fullName}"
                    )
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Verification failed"
                    )
                }
            )
        }
    }

    /**
     * Resends fresh OTP code to registered email.
     */
    fun resendOtp() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            val result = authRepository.resendOtp()
            result.fold(
                onSuccess = { updated ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        pendingOtp = updated,
                        successMessage = "A new verification code was requested for ${updated.email}."
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Failed to resend code"
                    )
                }
            )
        }
    }

    fun cancelOtp() {
        authRepository.cancelOtp()
        _uiState.value = _uiState.value.copy(pendingOtp = null, errorMessage = null, successMessage = null)
    }

    fun continueAsGuest(onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            authRepository.continueAsGuest()
            _uiState.value = _uiState.value.copy(isLoading = false)
            onSuccess()
        }
    }

    fun resetPassword(email: String, newPass: String? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            val result = authRepository.resetPassword(email, newPass)
            result.fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = "Password reset instructions processed for $email"
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Password reset failed"
                    )
                }
            )
        }
    }

    fun logout(onLoggedOut: () -> Unit = {}) {
        viewModelScope.launch {
            authRepository.logout()
            _uiState.value = AuthUiState(authState = AuthState.Unauthenticated)
            onLoggedOut()
        }
    }

    fun deleteAccount(onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = authRepository.deleteAccount()
            result.fold(
                onSuccess = {
                    _uiState.value = AuthUiState(
                        authState = AuthState.Unauthenticated,
                        successMessage = "Your account and all associated documents have been permanently deleted."
                    )
                    onDeleted()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Failed to delete account"
                    )
                }
            )
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
    }
}
