# Privy SDK Integration Guide for Android Jetpack Compose

## Table of Contents
1. [Overview](#overview)
2. [Prerequisites](#prerequisites)
3. [Installation](#installation)
4. [Configuration](#configuration)
5. [Architecture Setup](#architecture-setup)
6. [Authentication Methods](#authentication-methods)
7. [Token Management](#token-management)
8. [Wallet Integration](#wallet-integration)
9. [Best Practices](#best-practices)
10. [Troubleshooting](#troubleshooting)

---

## Overview

Privy is a user authentication and wallet infrastructure platform that enables seamless Web3 onboarding. This guide covers integrating the Privy Android SDK with Jetpack Compose applications.

### Key Features
- 🔐 Multiple authentication methods (Email, SMS, Social, Passkeys)
- 💼 Embedded wallet creation (Ethereum & Solana)
- 🎫 JWT token management
- 🔄 Session persistence
- 🌐 Cross-platform compatibility

---

## Prerequisites

### System Requirements
- **Android API Level**: 28+ (Android 9.0 Pie or higher)
- **Kotlin Version**: 2.1.0+
- **Java Version**: 17+
- **Gradle**: 8.0+

### Privy Dashboard Setup
1. Create an account at [Privy Dashboard](https://dashboard.privy.io/)
2. Create a new application
3. Obtain your credentials:
   - **App ID**: Found in App Settings → Basics
   - **Client ID**: Found in App Settings → Clients (create one for mobile)

---

## Installation

### Step 1: Update `build.gradle.kts` (Project Level)

```kotlin
// settings.gradle.kts
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
```

### Step 2: Update `build.gradle.kts` (App Level)

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.privypoc"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.privypoc"
        minSdk = 28  // Privy requires minimum API 28
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    // Privy SDK
    implementation("io.privy:privy-core:0.9.2-beta.1")

    // Jetpack Compose
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.8.2")

    // ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
}
```

### Step 3: Update `gradle.properties`

```properties
# Enable Java 17
org.gradle.java.home=/usr/lib/jvm/java-17-openjdk-amd64
```

### Step 4: Sync Project
```bash
./gradlew sync
```

---

## Configuration

### Step 1: Update AndroidManifest.xml

Add internet permission:

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <!-- Required for Privy SDK -->
    <uses-permission android:name="android.permission.INTERNET" />

    <application
        android:name=".PrivyPOCApplication"
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:theme="@style/Theme.PrivyPOC">

        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

### Step 2: Initialize Privy in Application Class

Create `PrivyPOCApplication.kt`:

```kotlin
package com.example.privypoc

import android.app.Application
import io.privy.logging.PrivyLogLevel
import io.privy.sdk.Privy
import io.privy.sdk.PrivyConfig

class PrivyPOCApplication : Application() {

    companion object {
        lateinit var privy: Privy
            private set
    }

    override fun onCreate() {
        super.onCreate()

        // Initialize Privy SDK (must be called on main thread)
        privy = Privy.init(
            context = applicationContext,
            config = PrivyConfig(
                appId = "YOUR_APP_ID",           // From Privy Dashboard
                appClientId = "YOUR_CLIENT_ID",  // From Privy Dashboard
                logLevel = PrivyLogLevel.VERBOSE // Use NONE in production
            )
        )
    }
}
```

**⚠️ Important Notes:**
- Must be initialized on the **main (UI) thread**
- Maintain a **single Privy instance** throughout app lifecycle
- Use `PrivyLogLevel.NONE` in production builds

---

## Architecture Setup

### MVVM Pattern with Clean Architecture

#### 1. Repository Interface (Domain Layer)

```kotlin
package com.example.privypoc.domain.repository

import io.privy.auth.AuthState
import io.privy.auth.PrivyUser
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    suspend fun sendOtpCode(email: String): Result<Unit>
    suspend fun verifyOtpAndLogin(email: String, code: String): Result<PrivyUser>
    suspend fun getAccessToken(): String?
    suspend fun logout()
    fun getAuthState(): Flow<AuthState>
}
```

#### 2. Repository Implementation (Data Layer)

```kotlin
package com.example.privypoc.data.repository

import io.privy.auth.AuthState
import io.privy.auth.PrivyUser
import io.privy.sdk.Privy
import kotlinx.coroutines.flow.Flow

class AuthRepositoryImpl(
    private val privy: Privy
) : AuthRepository {

    override suspend fun sendOtpCode(email: String): Result<Unit> {
        return privy.email.sendCode(email)
    }

    override suspend fun verifyOtpAndLogin(
        email: String,
        code: String
    ): Result<PrivyUser> {
        return privy.email.loginWithCode(code, email)
    }

    override suspend fun getAccessToken(): String? {
        val authState = privy.getAuthState()
        return if (authState is AuthState.Authenticated) {
            authState.user.getAccessToken().getOrNull()
        } else {
            null
        }
    }

    override suspend fun logout() {
        privy.logout()
    }

    override fun getAuthState(): Flow<AuthState> {
        return privy.authState
    }
}
```

#### 3. ViewModel (Presentation Layer)

```kotlin
package com.example.privypoc.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.privypoc.domain.repository.AuthRepository
import io.privy.auth.AuthState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val email: String = "",
    val otpCode: String = "",
    val showOtpInput: Boolean = false,
    val errorMessage: String? = null,
    val userId: String? = null
)

class AuthViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState

    init {
        observeAuthState()
    }

    private fun observeAuthState() {
        viewModelScope.launch {
            repository.getAuthState().collect { authState ->
                _uiState.value = _uiState.value.copy(
                    isAuthenticated = authState is AuthState.Authenticated,
                    userId = (authState as? AuthState.Authenticated)?.user?.id
                )
            }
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
            _uiState.value = _uiState.value.copy(isLoading = true)

            repository.sendOtpCode(_uiState.value.email).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        showOtpInput = true,
                        isLoading = false
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        errorMessage = error.message,
                        isLoading = false
                    )
                }
            )
        }
    }

    fun verifyOtp() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            repository.verifyOtpAndLogin(
                _uiState.value.email,
                _uiState.value.otpCode
            ).fold(
                onSuccess = { user ->
                    _uiState.value = _uiState.value.copy(
                        isAuthenticated = true,
                        userId = user.id,
                        showOtpInput = false,
                        isLoading = false
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        errorMessage = error.message,
                        isLoading = false
                    )
                }
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _uiState.value = AuthUiState()
        }
    }
}
```

#### 4. Compose UI

```kotlin
package com.example.privypoc.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AuthScreen(viewModel: AuthViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Privy Authentication",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (!uiState.isAuthenticated) {
            if (!uiState.showOtpInput) {
                // Email Input
                OutlinedTextField(
                    value = uiState.email,
                    onValueChange = { viewModel.updateEmail(it) },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { viewModel.sendOtp() },
                    enabled = !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Send OTP")
                }
            } else {
                // OTP Input
                OutlinedTextField(
                    value = uiState.otpCode,
                    onValueChange = { viewModel.updateOtpCode(it) },
                    label = { Text("OTP Code") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { viewModel.verifyOtp() },
                    enabled = !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Verify")
                }
            }
        } else {
            Text("Authenticated as: ${uiState.userId}")

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { viewModel.logout() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Logout")
            }
        }

        // Error Message
        uiState.errorMessage?.let { error ->
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
```

---

## Authentication Methods

### 1. Email Authentication

```kotlin
// Send OTP
val result = privy.email.sendCode(email = "user@example.com")

// Login with code
val loginResult = privy.email.loginWithCode(
    code = "123456",
    email = "user@example.com"
)

loginResult.fold(
    onSuccess = { user ->
        println("User ID: ${user.id}")
    },
    onFailure = { error ->
        println("Error: ${error.message}")
    }
)
```

### 2. SMS Authentication

```kotlin
// Send OTP via SMS
val result = privy.sms.sendCode(phoneNumber = "+14155552671")

// Login with SMS code
val loginResult = privy.sms.loginWithCode(
    code = "123456",
    phoneNumber = "+14155552671"
)
```

### 3. Social Login (OAuth)

```kotlin
// Google OAuth
privy.oAuth.login(
    provider = OAuthProvider.GOOGLE,
    activity = this
)

// Other providers: TWITTER, DISCORD, GITHUB, etc.
```

### 4. Passkey Authentication

```kotlin
// Create passkey
privy.passkey.create(activity = this)

// Login with passkey
privy.passkey.login(activity = this)
```

---

## Token Management

### Access Token

```kotlin
// Get access token
suspend fun getAccessToken(): String? {
    val authState = privy.getAuthState()

    return if (authState is AuthState.Authenticated) {
        authState.user.getAccessToken().getOrNull()
    } else {
        null
    }
}

// Use token in API calls
val token = getAccessToken()
val response = apiService.getData("Bearer $token")
```

### Identity Token

```kotlin
suspend fun getIdentityToken(): String? {
    val authState = privy.getAuthState()

    return if (authState is AuthState.Authenticated) {
        authState.user.identityToken
    } else {
        null
    }
}
```

### Secure Token Storage

```kotlin
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecureTokenStorage(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPrefs = EncryptedSharedPreferences.create(
        context,
        "privy_tokens",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun saveAccessToken(token: String) {
        sharedPrefs.edit().putString("access_token", token).apply()
    }

    fun getAccessToken(): String? {
        return sharedPrefs.getString("access_token", null)
    }

    fun clearTokens() {
        sharedPrefs.edit().clear().apply()
    }
}
```

---

## Wallet Integration

### Create Ethereum Wallet

```kotlin
suspend fun createEthereumWallet() {
    val authState = privy.getAuthState()

    if (authState is AuthState.Authenticated) {
        authState.user.createEthereumWallet(
            allowAdditional = false
        ).fold(
            onSuccess = { wallet ->
                println("Wallet Address: ${wallet.address}")
            },
            onFailure = { error ->
                println("Error: ${error.message}")
            }
        )
    }
}
```

### Create Solana Wallet

```kotlin
suspend fun createSolanaWallet() {
    val authState = privy.getAuthState()

    if (authState is AuthState.Authenticated) {
        authState.user.createSolanaWallet().fold(
            onSuccess = { wallet ->
                println("Wallet Address: ${wallet.address}")
            },
            onFailure = { error ->
                println("Error: ${error.message}")
            }
        )
    }
}
```

### Sign Message (Ethereum)

```kotlin
suspend fun signMessage(message: String) {
    val user = privy.getUser()
    val wallet = user?.embeddedEthereumWallets?.firstOrNull()

    wallet?.provider?.request(
        EthereumRpcRequest.personalSign(message, wallet.address)
    )?.fold(
        onSuccess = { response ->
            println("Signature: ${response.result}")
        },
        onFailure = { error ->
            println("Error: ${error.message}")
        }
    )
}
```

---

## Best Practices

### 1. Session Management

```kotlin
// Check if user has active session on app start
class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    init {
        checkExistingSession()
    }

    private fun checkExistingSession() {
        viewModelScope.launch {
            val authState = privy.getAuthState()

            when (authState) {
                is AuthState.Authenticated -> {
                    // User has valid session
                    handleAuthenticated(authState.user)
                }
                is AuthState.AuthenticatedUnverified -> {
                    // Session exists but needs network verification
                    privy.onNetworkRestored()
                }
                else -> {
                    // No session
                }
            }
        }
    }
}
```

### 2. Error Handling

```kotlin
sealed class AuthError {
    data class NetworkError(val message: String) : AuthError()
    data class InvalidOtp(val message: String) : AuthError()
    data class UserCancelled(val message: String) : AuthError()
    data class Unknown(val throwable: Throwable) : AuthError()
}

fun handleAuthError(error: Throwable): AuthError {
    return when {
        error.message?.contains("network") == true ->
            AuthError.NetworkError(error.message!!)
        error.message?.contains("invalid") == true ->
            AuthError.InvalidOtp(error.message!!)
        else ->
            AuthError.Unknown(error)
    }
}
```

### 3. Logout Best Practices

```kotlin
suspend fun performLogout() {
    try {
        // Clear user session
        privy.logout()

        // Clear local storage
        secureStorage.clearTokens()

        // Clear any cached data
        localDatabase.clearAll()

        // Navigate to login screen
        navigateToLogin()

    } catch (e: Exception) {
        // Even if Privy logout fails, clear local data
        secureStorage.clearTokens()
        localDatabase.clearAll()
    }
}
```

### 4. Network State Handling

```kotlin
// Handle network connectivity changes
privy.networkStateManager.observeNetworkRestored().collect {
    // Network restored, refresh auth state
    privy.onNetworkRestored()
}
```

### 5. Production Configuration

```kotlin
// Build-specific configuration
val config = if (BuildConfig.DEBUG) {
    PrivyConfig(
        appId = DEBUG_APP_ID,
        appClientId = DEBUG_CLIENT_ID,
        logLevel = PrivyLogLevel.VERBOSE
    )
} else {
    PrivyConfig(
        appId = PROD_APP_ID,
        appClientId = PROD_CLIENT_ID,
        logLevel = PrivyLogLevel.NONE
    )
}
```

---

## Troubleshooting

### Common Issues

#### 1. Initialization Error
```
Error: Privy must be initialized on main thread
```
**Solution**: Ensure `Privy.init()` is called in `Application.onCreate()`

#### 2. Min SDK Error
```
Error: Privy requires minSdk 28
```
**Solution**: Update `build.gradle.kts`:
```kotlin
defaultConfig {
    minSdk = 28
}
```

#### 3. Network Issues
```
Error: AuthState.NotReady persists
```
**Solution**: Check internet permission and network connectivity

#### 4. Token Refresh Failed
```kotlin
// Manually refresh token
val user = privy.getUser()
user?.getAccessToken()?.fold(
    onSuccess = { newToken ->
        // Save new token
    },
    onFailure = { error ->
        // Re-authenticate user
        privy.logout()
    }
)
```

### Debugging Tips

#### Enable Logging
```kotlin
PrivyConfig(
    appId = "...",
    appClientId = "...",
    logLevel = PrivyLogLevel.VERBOSE
)
```

#### Check Auth State
```kotlin
viewModelScope.launch {
    privy.authState.collect { state ->
        when (state) {
            is AuthState.NotReady -> Log.d("Privy", "Initializing...")
            is AuthState.Authenticated -> Log.d("Privy", "User: ${state.user.id}")
            is AuthState.Unauthenticated -> Log.d("Privy", "Not authenticated")
            is AuthState.AuthenticatedUnverified -> Log.d("Privy", "Offline session")
        }
    }
}
```

---

## Complete Example

### MainActivity.kt

```kotlin
package com.example.privypoc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.privypoc.presentation.AuthScreen
import com.example.privypoc.presentation.AuthViewModel
import com.example.privypoc.ui.theme.PrivyPOCTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            PrivyPOCTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    val viewModel: AuthViewModel = viewModel()

                    AuthScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
    }
}
```

---

## Resources

### Official Documentation
- [Privy Docs](https://docs.privy.io/)
- [Android SDK Quickstart](https://docs.privy.io/basics/android/quickstart)
- [API Reference](https://docs.privy.io/basics/android/installation)

### SDK Repository
- [Privy GitHub](https://github.com/privy-io)
- [Maven Central](https://central.sonatype.com/artifact/io.privy/privy-core)

### Support
- [Privy Dashboard](https://dashboard.privy.io/)
- [Discord Community](https://discord.gg/privy)
- [GitHub Issues](https://github.com/privy-io/android-sdk/issues)

---

## Version History

| Version | Date | Notes |
|---------|------|-------|
| 0.9.2-beta.1 | 2026-01 | Latest stable release |
| 0.9.0 | 2025-12 | Added Jetpack Compose support |
| 0.8.0 | 2025-11 | Initial Android SDK release |

---

## License

This documentation is provided as-is for educational purposes. Privy SDK is proprietary software by Privy Inc.

---

**Last Updated**: February 11, 2026
**SDK Version**: 0.9.2-beta.1
**Author**: PrivyPOC Development Team
