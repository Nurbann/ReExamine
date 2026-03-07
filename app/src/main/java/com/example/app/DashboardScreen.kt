package com.example.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.app.ui.theme.AppTheme

@Composable
fun DashboardScreen(
    user: UserProfile,
    onSignOut: () -> Unit,
    onNavigateToDeferralForm: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Dashboard", style = MaterialTheme.typography.headlineMedium)
        Text("Signed in as: ${user.email}")
        Text("Role: ${user.role}")

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = onNavigateToDeferralForm,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text("Start Exam Deferral Request")
        }

        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth(),
            //colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text("Sign out")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DashboardScreenPreview() {
    AppTheme(dynamicColor = false) {
        Surface {
            DashboardScreen(
                user = UserProfile(
                    uid = "123",
                    email = "student@example.com",
                    role = "student"
                ),
                onSignOut = {},
                onNavigateToDeferralForm = {}
            )
        }
    }
}
