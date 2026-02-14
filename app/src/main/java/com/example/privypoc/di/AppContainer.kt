package com.example.privypoc.di

import android.content.Context
import com.example.privypoc.data.local.SecurePreferencesManager
import com.example.privypoc.data.remote.ApiService
import com.example.privypoc.data.repository.AuthRepositoryImpl
import com.example.privypoc.domain.repository.AuthRepository
import com.example.privypoc.domain.usecase.*
import com.example.privypoc.presentation.auth.AuthViewModel
import com.google.gson.GsonBuilder
import io.privy.sdk.Privy
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(
    private val context: Context,
    val privy: Privy
) {

    // Secure Preferences
    val securePreferencesManager: SecurePreferencesManager by lazy {
        SecurePreferencesManager(context)
    }

    // OkHttp Client
    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    // Retrofit
    private val retrofit: Retrofit by lazy {
        val gson = GsonBuilder()
            .setLenient()
            .create()

        Retrofit.Builder()
            .baseUrl(ApiService.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    // API Service
    val apiService: ApiService by lazy {
        retrofit.create(ApiService::class.java)
    }

    // Repository
    val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(
            privy = privy,
            apiService = apiService,
            securePrefs = securePreferencesManager
        )
    }

    // Use Cases
    val sendOtpUseCase: SendOtpUseCase by lazy {
        SendOtpUseCase(authRepository)
    }

    val verifyOtpUseCase: VerifyOtpUseCase by lazy {
        VerifyOtpUseCase(authRepository)
    }

    val getAccountDetailsUseCase: GetAccountDetailsUseCase by lazy {
        GetAccountDetailsUseCase(authRepository)
    }

    val logoutUseCase: LogoutUseCase by lazy {
        LogoutUseCase(authRepository)
    }

    val reAuthenticateUseCase: ReAuthenticateUseCase by lazy {
        ReAuthenticateUseCase(authRepository)
    }

    val hasValidSessionUseCase: HasValidSessionUseCase by lazy {
        HasValidSessionUseCase(authRepository)
    }

    val getAccessTokenUseCase: GetAccessTokenUseCase by lazy {
        GetAccessTokenUseCase(authRepository)
    }

    // ViewModel Factory
    fun provideAuthViewModel(): AuthViewModel {
        return AuthViewModel(
            sendOtpUseCase = sendOtpUseCase,
            verifyOtpUseCase = verifyOtpUseCase,
            getAccountDetailsUseCase = getAccountDetailsUseCase,
            logoutUseCase = logoutUseCase,
            reAuthenticateUseCase = reAuthenticateUseCase,
            hasValidSessionUseCase = hasValidSessionUseCase,
            getAccessTokenUseCase = getAccessTokenUseCase
        )
    }
}
