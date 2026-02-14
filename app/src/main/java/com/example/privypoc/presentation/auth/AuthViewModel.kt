package com.example.privypoc.presentation.auth

import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.privypoc.domain.model.Resource
import com.example.privypoc.domain.model.UserAccount
import com.example.privypoc.domain.usecase.*
import io.privy.auth.AuthState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val email: String = "",
    val otpCode: String = "",
    val showOtpInput: Boolean = false,
    val statusMessage: String = "",
    val userId: String? = null,
    val accessToken: String? = null,
    val accountDetails: UserAccount? = null,
    val error: String? = null
)

class AuthViewModel(
    private val sendOtpUseCase: SendOtpUseCase,
    private val verifyOtpUseCase: VerifyOtpUseCase,
    private val getAccountDetailsUseCase: GetAccountDetailsUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val reAuthenticateUseCase: ReAuthenticateUseCase,
    private val hasValidSessionUseCase: HasValidSessionUseCase,
    private val getAccessTokenUseCase: GetAccessTokenUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _authState = mutableStateOf<AuthState>(AuthState.NotReady)
    val authState: State<AuthState> = _authState

    companion object {
        private const val TAG = "AuthViewModel"
    }

    init {
        checkExistingSession()
    }

    private fun checkExistingSession() {
        viewModelScope.launch {
            if (hasValidSessionUseCase()) {
                Log.d(TAG, "Valid session found, attempting re-authentication")
                reAuthenticate()
            } else {
                Log.d(TAG, "No valid session found")
            }
        }
    }

    fun reAuthenticate() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            reAuthenticateUseCase().fold(
                onSuccess = { isAuthenticated ->
                    if (isAuthenticated) {
                        Log.d(TAG, "Re-authentication successful")
                        _uiState.value = _uiState.value.copy(
                            isAuthenticated = true,
                            isLoading = false,
                            statusMessage = "Session restored"
                        )
                        loadUserData()
                    } else {
                        Log.d(TAG, "Re-authentication failed")
                        _uiState.value = _uiState.value.copy(
                            isAuthenticated = false,
                            isLoading = false
                        )
                    }
                },
                onFailure = { error ->
                    Log.e(TAG, "Re-authentication error: ${error.message}")
                    _uiState.value = _uiState.value.copy(
                        isAuthenticated = false,
                        isLoading = false,
                        error = error.message
                    )
                }
            )
        }
    }

    fun updateEmail(email: String) {
        _uiState.value = _uiState.value.copy(email = email)
    }

    fun updateOtpCode(code: String) {
        _uiState.value = _uiState.value.copy(otpCode = code)
    }

    fun sendOtp() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            sendOtpUseCase(_uiState.value.email).fold(
                onSuccess = {
                    Log.d(TAG, "OTP sent successfully to ${_uiState.value.email}")
                    _uiState.value = _uiState.value.copy(
                        showOtpInput = true,
                        isLoading = false,
                        statusMessage = "OTP sent to your email!"
                    )
                },
                onFailure = { error ->
                    Log.e(TAG, "Failed to send OTP: ${error.message}")
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Error: ${error.message}"
                    )
                }
            )
        }
    }

    fun verifyOtp() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            verifyOtpUseCase(_uiState.value.email, _uiState.value.otpCode).fold(
                onSuccess = { user ->
                    Log.d(TAG, "Login successful for user: ${user.id}")

                    // Get access token
                    val token = getAccessTokenUseCase()

                    _uiState.value = _uiState.value.copy(
                        isAuthenticated = true,
                        isLoading = false,
                        showOtpInput = false,
                        statusMessage = "Login successful!",
                        userId = user.id,
                        accessToken = token
                    )

                    loadUserData()
                },
                onFailure = { error ->
                    Log.e(TAG, "Login failed: ${error.message}")
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Error: ${error.message}"
                    )
                }
            )
        }
    }

    private fun loadUserData() {
        viewModelScope.launch {
            getAccountDetailsUseCase().collect { resource ->
                when (resource) {
                    is Resource.Loading -> {
                        Log.d(TAG, "Loading account details...")
                    }
                    is Resource.Success -> {
                        Log.d(TAG, "Account details loaded: ${resource.data}")
                        _uiState.value = _uiState.value.copy(
                            accountDetails = resource.data,
                            statusMessage = "Account details loaded"
                        )
                    }
                    is Resource.Error -> {
                        Log.e(TAG, "Failed to load account details: ${resource.message}")
                        _uiState.value = _uiState.value.copy(
                            error = resource.message
                        )
                    }
                }
            }
        }
    }

    fun useDifferentEmail() {
        _uiState.value = _uiState.value.copy(
            showOtpInput = false,
            otpCode = "",
            statusMessage = ""
        )
    }

    fun logout() {
        viewModelScope.launch {
            logoutUseCase()
            Log.d(TAG, "Logout successful")

            _uiState.value = AuthUiState(
                email = "",
                statusMessage = "Logged out successfully"
            )
            _authState.value = AuthState.Unauthenticated
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
