package com.example.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun AppRoot(vm: AuthViewModel = viewModel()) {
    val state = vm.state.collectAsState().value
    var currentScreen by remember { mutableStateOf("welcome") }

    if (state.user == null) {
        when (currentScreen) {
            "welcome" -> WelcomeScreen(
                onNavigateToLogin = { currentScreen = "login" },
                onNavigateToSignUp = { currentScreen = "signup" }
            )
            "login" -> LoginScreen(onNavigateToSignUp = { currentScreen = "signup" })
            "signup" -> SignupScreen(onNavigateToLogin = { currentScreen = "login" })
        }
    } else {
        DashboardScreen(
            user = state.user,
            onSignOut = { 
                vm.signOut()
                currentScreen = "welcome"
            }
        )
    }
}
