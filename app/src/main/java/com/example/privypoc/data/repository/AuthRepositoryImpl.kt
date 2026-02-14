package com.example.privypoc.data.repository

import android.util.Log
import com.example.privypoc.data.local.SecurePreferencesManager
import com.example.privypoc.data.remote.ApiService
import com.example.privypoc.domain.model.Resource
import com.example.privypoc.domain.model.UserAccount
import com.example.privypoc.domain.repository.AuthRepository
import io.privy.auth.AuthState
import io.privy.auth.PrivyUser
import io.privy.sdk.Privy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class AuthRepositoryImpl(
    private val privy: Privy,
    private val apiService: ApiService,
    private val securePrefs: SecurePreferencesManager
) : AuthRepository {

    companion object {
        private const val TAG = "AuthRepository"
    }

    override suspend fun sendOtpCode(email: String): Result<Unit> {
        return try {
            privy.email.sendCode(email)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send OTP: ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun verifyOtpAndLogin(email: String, code: String): Result<PrivyUser> {
        return try {
            val result = privy.email.loginWithCode(code, email)

            result.fold(
                onSuccess = { user ->
                    // Save user ID
                    securePrefs.saveUserId(user.id)

                    // Save identity token if available
                    user.identityToken?.let { securePrefs.saveIdentityToken(it) }

                    // Get and save access token
                    user.getAccessToken().fold(
                        onSuccess = { token ->
                            securePrefs.saveAccessToken(token)
                            Log.d(TAG, "Access token saved successfully")
                        },
                        onFailure = { error ->
                            Log.e(TAG, "Failed to get access token: ${error.message}")
                        }
                    )

                    Result.success(user)
                },
                onFailure = { error ->
                    Log.e(TAG, "Login failed: ${error.message}")
                    Result.failure(error)
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Login error: ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun getAccessToken(): String? {
        return securePrefs.getAccessToken()
    }

    override suspend fun refreshAccessToken(): Result<String> {
        return try {
            val authState = privy.getAuthState()
            if (authState is AuthState.Authenticated) {
                authState.user.getAccessToken().fold(
                    onSuccess = { token ->
                        securePrefs.saveAccessToken(token)
                        Result.success(token)
                    },
                    onFailure = { error ->
                        Result.failure(error)
                    }
                )
            } else {
                Result.failure(Exception("User not authenticated"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to refresh token: ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun getAccountDetails(): Flow<Resource<UserAccount>> = flow {
        emit(Resource.Loading())

        try {
            val token = securePrefs.getAccessToken()

            if (token == null) {
                emit(Resource.Error("No access token available"))
                return@flow
            }

            val response = apiService.getAccountDetails("Bearer $token")

            if (response.isSuccessful && response.body() != null) {
                val accountData = response.body()!!.data

                if (accountData != null) {
                    val userAccount = UserAccount(
                        id = accountData.id ?: "",
                        email = accountData.email ?: "",
                        username = accountData.username,
                        createdAt = accountData.createdAt
                    )
                    emit(Resource.Success(userAccount))
                    Log.d(TAG, "Account details fetched successfully: $userAccount")
                } else {
                    emit(Resource.Error("Account data is null"))
                }
            } else {
                val errorMsg = "API Error: ${response.code()} - ${response.message()}"
                Log.e(TAG, errorMsg)
                emit(Resource.Error(errorMsg))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch account details: ${e.message}", e)
            emit(Resource.Error(e.message ?: "Unknown error"))
        }
    }

    override suspend fun logout() {
        try {
            privy.logout()
            securePrefs.clearAll()
            Log.d(TAG, "Logout successful, all data cleared")
        } catch (e: Exception) {
            Log.e(TAG, "Logout error: ${e.message}", e)
            // Clear local data even if Privy logout fails
            securePrefs.clearAll()
        }
    }

    override fun hasValidSession(): Boolean {
        return securePrefs.hasValidSession()
    }

    override suspend fun reAuthenticate(): Result<Boolean> {
        return try {
            if (!hasValidSession()) {
                return Result.success(false)
            }

            val authState = privy.getAuthState()

            when (authState) {
                is AuthState.Authenticated -> {
                    // Refresh the access token
                    authState.user.getAccessToken().fold(
                        onSuccess = { token ->
                            securePrefs.saveAccessToken(token)
                            Log.d(TAG, "Re-authentication successful")
                            Result.success(true)
                        },
                        onFailure = { error ->
                            Log.e(TAG, "Failed to refresh token during re-auth: ${error.message}")
                            securePrefs.clearAll()
                            Result.success(false)
                        }
                    )
                }
                is AuthState.AuthenticatedUnverified -> {
                    // Try to restore network
                    privy.onNetworkRestored()
                    Result.success(true)
                }
                else -> {
                    // Not authenticated, clear stored tokens
                    securePrefs.clearAll()
                    Result.success(false)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Re-authentication error: ${e.message}", e)
            securePrefs.clearAll()
            Result.success(false)
        }
    }

    override fun getAuthState(): Flow<AuthState> {
        return privy.authState
    }
}
