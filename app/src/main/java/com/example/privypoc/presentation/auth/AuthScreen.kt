package com.example.privypoc.presentation.auth

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Privy Authentication",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // Auth Status Card
        AuthStatusCard(uiState = uiState)

        Spacer(modifier = Modifier.height(16.dp))

        // Authentication Forms
        if (!uiState.isAuthenticated) {
            if (!uiState.showOtpInput) {
                EmailInputSection(
                    email = uiState.email,
                    isLoading = uiState.isLoading,
                    onEmailChange = { viewModel.updateEmail(it) },
                    onSendOtp = { viewModel.sendOtp() }
                )
            } else {
                OtpInputSection(
                    otpCode = uiState.otpCode,
                    isLoading = uiState.isLoading,
                    onOtpChange = { viewModel.updateOtpCode(it) },
                    onVerifyOtp = { viewModel.verifyOtp() },
                    onUseDifferentEmail = { viewModel.useDifferentEmail() }
                )
            }
        }

        // Status Message
        if (uiState.statusMessage.isNotEmpty()) {
            Text(
                text = uiState.statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 16.dp)
            )
        }

        // Error Message
        if (uiState.error != null) {
            Text(
                text = uiState.error!!,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 16.dp)
            )
        }

        // Account Details
        if (uiState.accountDetails != null) {
            Spacer(modifier = Modifier.height(16.dp))
            AccountDetailsCard(userAccount = uiState.accountDetails!!)
        }

        // Logout Button
        if (uiState.isAuthenticated) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { viewModel.logout() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Logout")
            }
        }
    }
}

@Composable
fun AuthStatusCard(uiState: AuthUiState) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Status:",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = if (uiState.isAuthenticated) "✓ Authenticated" else "✗ Not Authenticated",
                style = MaterialTheme.typography.bodyLarge,
                color = if (uiState.isAuthenticated) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )

            if (uiState.isAuthenticated && uiState.userId != null) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "User ID:",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = uiState.userId,
                    style = MaterialTheme.typography.bodySmall
                )

                if (uiState.accessToken != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Access Token:",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = "${uiState.accessToken.take(50)}...",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun EmailInputSection(
    email: String,
    isLoading: Boolean,
    onEmailChange: (String) -> Unit,
    onSendOtp: () -> Unit
) {
    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = { Text("Email Address") },
        placeholder = { Text("user@example.com") },
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        enabled = !isLoading
    )

    Button(
        onClick = onSendOtp,
        modifier = Modifier.fillMaxWidth(),
        enabled = email.isNotEmpty() && !isLoading
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text("Send OTP")
        }
    }
}

@Composable
fun OtpInputSection(
    otpCode: String,
    isLoading: Boolean,
    onOtpChange: (String) -> Unit,
    onVerifyOtp: () -> Unit,
    onUseDifferentEmail: () -> Unit
) {
    OutlinedTextField(
        value = otpCode,
        onValueChange = onOtpChange,
        label = { Text("Enter OTP Code") },
        placeholder = { Text("123456") },
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        enabled = !isLoading
    )

    Button(
        onClick = onVerifyOtp,
        modifier = Modifier.fillMaxWidth(),
        enabled = otpCode.isNotEmpty() && !isLoading
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text("Verify OTP")
        }
    }

    TextButton(
        onClick = onUseDifferentEmail,
        enabled = !isLoading,
        modifier = Modifier.padding(top = 8.dp)
    ) {
        Text("Use Different Email")
    }
}

@Composable
fun AccountDetailsCard(userAccount: com.example.privypoc.domain.model.UserAccount) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Account Details:",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Text(
                text = "Email: ${userAccount.email}",
                style = MaterialTheme.typography.bodyMedium
            )

            if (userAccount.username != null) {
                Text(
                    text = "Name: ${userAccount.username}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Text(
                text = "ID: ${userAccount.id}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
