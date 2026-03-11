package com.example.app

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.app.ui.theme.AppTheme
import androidx.compose.runtime.*
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun DashboardScreen(
    user: UserProfile,
    onNavigateToDeferralForm: () -> Unit,
    onNavigateToNotifications: () -> Unit
) {

    var unreadCount by remember { mutableStateOf(0) }

    // Fix: Wrap Firebase initialization in a check for LocalInspectionMode.current.
    // Firebase services cannot be initialized in the Compose Preview environment,
    // so we skip the Firebase-related logic when rendering in the IDE.
    val isPreview = LocalInspectionMode.current
    LaunchedEffect(Unit) {
        if (!isPreview) {
            val db = FirebaseFirestore.getInstance()
            val firebaseUser = FirebaseAuth.getInstance().currentUser

            if (firebaseUser != null) {
                db.collection("Notifications")
                    .whereEqualTo("userId", firebaseUser.uid)
                    .whereEqualTo("read", false)
                    .addSnapshotListener { snapshot, _ ->
                        unreadCount = snapshot?.size() ?: 0
                    }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Dashboard", style = MaterialTheme.typography.headlineMedium)

                BadgedBox(
                    badge = {
                        if (unreadCount > 0) {
                            Badge {
                                Text(unreadCount.toString())
                            }
                        }
                    }
                ) {
                    IconButton(onClick = onNavigateToNotifications) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Text("Signed in as: ${user.email}")
            Text("Role: ${user.role}")
        }

        Button(
            onClick = onNavigateToDeferralForm,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Text("Start Exam Deferral Request")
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
                onNavigateToDeferralForm = {},
                onNavigateToNotifications = {}
            )
        }
    }
}
