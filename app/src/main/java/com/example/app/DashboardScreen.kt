package com.example.app

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.app.ui.theme.AppTheme

/**
 * Main entry point for the Dashboard.
 * Routes the user to the appropriate dashboard based on their role.
 */
@Composable
fun DashboardScreen(
    user: UserProfile,
    onNavigateToDeferralForm: () -> Unit,
    onNavigateToNotifications: () -> Unit
) {
    // Router to specific dashboards based on role
    when (user.role) {
        "student" -> StudentDashboard(user, onNavigateToDeferralForm, onNavigateToNotifications)
        "faculty" -> FacultyDashboard(user, onNavigateToNotifications)
        "proctor" -> ProctorDashboard(user, onNavigateToNotifications)
        "admin" -> AdminDashboard(user, onNavigateToNotifications)
        else -> StudentDashboard(user, onNavigateToDeferralForm, onNavigateToNotifications)
    }
}

// Preview sections for IDE development

@Preview(showBackground = true, name = "Student Dashboard")
@Composable
fun StudentDashboardPreview() {
    AppTheme(dynamicColor = false) {
        Surface {
            DashboardScreen(
                user = UserProfile(uid = "123", email = "student@example.com", role = "student"),
                onNavigateToDeferralForm = {},
                onNavigateToNotifications = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Faculty Dashboard")
@Composable
fun FacultyDashboardPreview() {
    AppTheme(dynamicColor = false) {
        Surface {
            DashboardScreen(
                user = UserProfile(uid = "456", email = "faculty@example.com", role = "faculty"),
                onNavigateToDeferralForm = {},
                onNavigateToNotifications = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Proctor Dashboard")
@Composable
fun ProctorDashboardPreview() {
    AppTheme(dynamicColor = false) {
        Surface {
            DashboardScreen(
                user = UserProfile(uid = "789", email = "proctor@example.com", role = "proctor"),
                onNavigateToDeferralForm = {},
                onNavigateToNotifications = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Admin Dashboard")
@Composable
fun AdminDashboardPreview() {
    AppTheme(dynamicColor = false) {
        Surface {
            DashboardScreen(
                user = UserProfile(uid = "000", email = "admin@example.com", role = "admin"),
                onNavigateToDeferralForm = {},
                onNavigateToNotifications = {}
            )
        }
    }
}
