package com.example.app

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.core.content.edit
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onSignOut: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    val userId = FirebaseAuth.getInstance().currentUser?.uid
    val db = FirebaseFirestore.getInstance()

    var darkMode by rememberSaveable {
        mutableStateOf(prefs.getBoolean("dark_mode", false))
    }
    var emailNotifications by rememberSaveable {
        mutableStateOf(prefs.getBoolean("email_notifications", false))
    }
    var inAppNotifications by rememberSaveable {
        mutableStateOf(prefs.getBoolean("in_app_notifications", false))
    }
    var pushNotifications by rememberSaveable {
        mutableStateOf(prefs.getBoolean("push_notifications", false))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {

            // APPEARANCE
            SectionCard("Appearance") {
                SwitchItem("Dark Mode", "Enable dark theme", darkMode) {
                    darkMode = it
                    prefs.edit { putBoolean("dark_mode", it) }
                    ThemeState.isDarkMode.value = it

                    userId?.let { uid ->
                        db.collection("users").document(uid)
                            .update("darkMode", it)
                    }
                }
            }

            // NOTIFICATIONS
            SectionCard("Notifications") {

                SwitchItem("Email Notifications", "Receive updates via email", emailNotifications) {
                    emailNotifications = it
                    prefs.edit { putBoolean("email_notifications", it) }

                    userId?.let { uid ->
                        db.collection("users").document(uid)
                            .update("emailNotifications", it)
                    }
                }

                HorizontalDivider()

                SwitchItem("In-App Notifications", "Show notifications inside the app", inAppNotifications) {
                    inAppNotifications = it
                    prefs.edit { putBoolean("in_app_notifications", it) }

                    userId?.let { uid ->
                        db.collection("users").document(uid)
                            .update("inAppNotifications", it)
                    }
                }

                HorizontalDivider()

                SwitchItem("Push Notifications", "Get alerts on your device", pushNotifications) {
                    pushNotifications = it
                    prefs.edit { putBoolean("push_notifications", it) }

                    userId?.let { uid ->
                        db.collection("users").document(uid)
                            .update("pushNotifications", it)
                    }
                }
            }

            // ABOUT
            SectionCard("About") {
                Text("Deferral System App", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Version 1.0",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // HELP
            SectionCard("Help & Support") {
                LinkItem("Contact Support", "Email or reach out for help")
                HorizontalDivider()
                LinkItem("FAQ", "Frequently asked questions")
            }

            // LOGOUT
            Button(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("Log Out")
            }
        }
    }
}

// ---------------- COMPONENTS ----------------

@Composable
fun SectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(6.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
fun SwitchItem(
    title: String,
    description: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onChange
        )
    }
}

@Composable
fun LinkItem(
    title: String,
    description: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp)
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(
            description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}