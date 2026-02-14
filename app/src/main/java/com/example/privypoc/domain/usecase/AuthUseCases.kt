package com.example.privypoc.domain.usecase

import com.example.privypoc.domain.model.Resource
import com.example.privypoc.domain.model.UserAccount
import com.example.privypoc.domain.repository.AuthRepository
import io.privy.auth.PrivyUser
import kotlinx.coroutines.flow.Flow

class SendOtpUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String): Result<Unit> {
        return repository.sendOtpCode(email)
    }
}

class VerifyOtpUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, code: String): Result<PrivyUser> {
        return repository.verifyOtpAndLogin(email, code)
    }
}

class GetAccountDetailsUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(): Flow<Resource<UserAccount>> {
        return repository.getAccountDetails()
    }
}

class LogoutUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke() {
        repository.logout()
    }
}

class ReAuthenticateUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(): Result<Boolean> {
        return repository.reAuthenticate()
    }
}

class HasValidSessionUseCase(private val repository: AuthRepository) {
    operator fun invoke(): Boolean {
        return repository.hasValidSession()
    }
}

class GetAccessTokenUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(): String? {
        return repository.getAccessToken()
    }
}
