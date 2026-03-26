package com.example.app

import androidx.compose.runtime.Composable

/**
 * A main entry point for the dashboard UI that branches into role-specific dashboards.
 *
 * This component acts as a router, displaying the appropriate dashboard based on the
 * user's role (student, faculty, proctor, or admin).
 *
 * @param user The profile of the currently logged-in user.
 * @param onNavigateToDeferralForm Callback to navigate to the Deferral Form screen (primarily for students).
 * @param onNavigateToNotifications Callback to navigate to the Notifications screen.
 */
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
        // Default to StudentDashboard if the role is unrecognized.
        else -> StudentDashboard(user, onNavigateToDeferralForm, onNavigateToNotifications)
    }
}
