package com.example.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import com.example.app.ui.theme.AppTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.LocalContext

@Composable
fun AppRoot(vm: AuthViewModel = viewModel()) {
    val state = vm.state.collectAsState().value
    val user = state.user
    val context = LocalContext.current
    val connectivityObserver = remember { ConnectivityObserver(context) }
    val connectionStatus by connectivityObserver.observe()
        .collectAsState(initial = ConnectionStatus.Available)

    var currentScreen by remember { mutableStateOf("welcome") }
    var showSettings by remember { mutableStateOf(false) }
    var showDeferralForm by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }

    var openConversationId by remember { mutableStateOf<String?>(null) }
    var openChatParticipants by remember { mutableStateOf<List<String>?>(null) }

    if (state.user == null) {
        // Force Light Theme for pre-login screens
        AppTheme(darkTheme = false) {
            when (currentScreen) {
                "welcome" -> WelcomeScreen(
                    onNavigateToLogin = { currentScreen = "login" },
                    onNavigateToSignUp = { currentScreen = "signup" }
                )

                "login" -> LoginScreen(
                    onNavigateBack = { currentScreen = "welcome" },
                    onNavigateToSignUp = { currentScreen = "signup" },
                    onNavigateToForgotPassword = { currentScreen = "forgot_password" }
                )

                "signup" -> SignupScreen(
                    onNavigateBack = { currentScreen = "welcome" },
                    onNavigateToLogin = { currentScreen = "login" }
                )

                "forgot_password" -> ForgotPasswordScreen(
                    onNavigateBack = { currentScreen = "login" }
                )
            }
        }
    } else {
        var selectedTab by remember { mutableStateOf("home") }

        // Use the saved theme preference for post-login screens
        AppTheme(darkTheme = ThemeState.isDarkMode.value) {
            if (showSettings) {
                SettingsScreen(
                    onSignOut = {
                        vm.signOut()
                        currentScreen = "welcome"
                        showSettings = false
                    },
                    onNavigateBack = { showSettings = false }
                )
            } else if (showDeferralForm) {
                DeferralForm(
                    onNavigateBack = { showDeferralForm = false }
                )
            } else if (showNotifications) {
                NotificationScreen(
                    onNavigateBack = { showNotifications = false }
                )
            } else if (openConversationId != null && openChatParticipants != null) {
                ChatScreen(
                    conversationId = openConversationId!!,
                    participants = openChatParticipants!!,
                    onNavigateBack = {
                        openConversationId = null
                        openChatParticipants = null
                    }
                )
            } else {
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = selectedTab == "home",
                                onClick = { selectedTab = "home" },
                                icon = { Icon(Icons.Default.Home, null) },
                                label = { Text("Home") }
                            )

                            NavigationBarItem(
                                selected = selectedTab == "schedule",
                                onClick = { selectedTab = "schedule" },
                                icon = { Icon(Icons.Default.DateRange, null) },
                                label = { Text("Schedule") }
                            )

                            NavigationBarItem(
                                selected = selectedTab == "messages",
                                onClick = { selectedTab = "messages" },
                                icon = { Icon(Icons.Default.ChatBubbleOutline, null) },
                                label = { Text("Messages") }
                            )

                            NavigationBarItem(
                                selected = selectedTab == "profile",
                                onClick = { selectedTab = "profile" },
                                icon = { Icon(Icons.Default.Person, null) },
                                label = { Text("Profile") }
                            )
                        }
                    }
                ) { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {

                        // global offline banner
                        if (connectionStatus == ConnectionStatus.Unavailable) {
                            OfflineBanner()
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            when (selectedTab) {

                                "home" -> DashboardScreen(
                                    user = state.user,
                                    onNavigateToDeferralForm = { showDeferralForm = true },
                                    onNavigateToNotifications = { showNotifications = true }
                                )

                                "schedule" -> {
                                    when (user.role) {
                                        "admin" -> AdminScheduleScreen()
                                        "proctor" -> ProctorScheduleScreen(user)
                                        else -> ScheduleScreen(user)
                                    }
                                }

                                "messages" -> MessageScreen(
                                    currentUser = user,
                                    onOpenChat = { conversationId, participants ->
                                        openConversationId = conversationId
                                        openChatParticipants = participants
                                    }
                                )

                                "profile" -> ProfileScreen(
                                    user = state.user,
                                    onNavigateToSettings = { showSettings = true }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
