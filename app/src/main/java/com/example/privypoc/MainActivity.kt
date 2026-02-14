package com.example.privypoc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.privypoc.presentation.auth.AuthScreen
import com.example.privypoc.presentation.auth.AuthViewModel
import com.example.privypoc.presentation.auth.AuthViewModelFactory
import com.example.privypoc.ui.theme.PrivyPOCTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PrivyPOCTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val appContainer = PrivyPOCApplication.instance.appContainer
                    val viewModel: AuthViewModel = viewModel(
                        factory = AuthViewModelFactory(appContainer)
                    )

                    AuthScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
