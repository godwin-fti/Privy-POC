package com.example.privypoc.domain.model

data class UserAccount(
    val id: String,
    val email: String,
    val username: String?,
    val createdAt: String?
)

data class AuthState(
    val isAuthenticated: Boolean,
    val userId: String?,
    val accessToken: String?,
    val identityToken: String?
)

sealed class Resource<T> {
    data class Success<T>(val data: T) : Resource<T>()
    data class Error<T>(val message: String) : Resource<T>()
    class Loading<T> : Resource<T>()
}
