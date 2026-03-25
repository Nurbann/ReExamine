package com.example.app

import androidx.compose.runtime.Composable

@Composable
fun DashboardScreen(
    user: UserProfile,
    onNavigateToDeferralForm: () -> Unit,
    onNavigateToNotifications: () -> Unit
) {
    when (user.role) {
        "student" -> StudentDashboard(user, onNavigateToDeferralForm, onNavigateToNotifications)
        "faculty" -> FacultyDashboard(user, onNavigateToNotifications)
        "proctor" -> ProctorDashboard(user, onNavigateToNotifications)
        "admin" -> AdminDashboard(user, onNavigateToNotifications)
        else -> StudentDashboard(user, onNavigateToDeferralForm, onNavigateToNotifications)
    }
}