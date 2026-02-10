package com.example.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun AppRoot(vm: AuthViewModel = viewModel()) {
    val state = vm.state.collectAsState().value

    if (state.user == null) {
        LoginScreen()
    } else {
        DashboardScreen(
            user = state.user,
            onSignOut = { vm.signOut() }
        )
    }
}
