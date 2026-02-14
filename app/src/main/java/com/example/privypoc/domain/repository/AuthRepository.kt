package com.example.privypoc.domain.repository

import com.example.privypoc.domain.model.Resource
import com.example.privypoc.domain.model.UserAccount
import io.privy.auth.PrivyUser
import kotlinx.coroutines.flow.Flow

interface AuthRepository {

    suspend fun sendOtpCode(email: String): Result<Unit>

    suspend fun verifyOtpAndLogin(email: String, code: String): Result<PrivyUser>

    suspend fun getAccessToken(): String?

    suspend fun refreshAccessToken(): Result<String>

    suspend fun getAccountDetails(): Flow<Resource<UserAccount>>

    suspend fun logout()

    fun hasValidSession(): Boolean

    suspend fun reAuthenticate(): Result<Boolean>

    fun getAuthState(): Flow<io.privy.auth.AuthState>
}
