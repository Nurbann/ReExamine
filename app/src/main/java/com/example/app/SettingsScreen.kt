package com.example.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.app.ui.theme.AppTheme
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import com.example.app.ThemeState

@Composable
fun SettingsScreen(
    onSignOut: () -> Unit,
    onNavigateBack: () -> Unit
) {

    val context = LocalContext.current
    val prefs = context.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)

    var emailNotifications by rememberSaveable {
        mutableStateOf(prefs.getBoolean("email_notifications", false))
    }
    var inAppNotifications by rememberSaveable {
        mutableStateOf(prefs.getBoolean("in_app_notifications", false))
    }
    var pushNotifications by rememberSaveable {
        mutableStateOf(prefs.getBoolean("push_notifications", false))
    }
    var darkMode by rememberSaveable {
        mutableStateOf(prefs.getBoolean("dark_mode", false))
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp)
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    "Settings",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            Text(
                "Notifications",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(vertical = 16.dp)
            )

            Text("Appearance", style = MaterialTheme.typography.titleLarge)

            NotificationSettingItem(
                title = "Dark Mode",
                description = "Enable dark theme",
                checked = darkMode,
                onCheckedChange = {
                    darkMode = it
                    prefs.edit().putBoolean("dark_mode", it).apply()

                    // THIS LINE = LIVE UPDATE
                    ThemeState.isDarkMode.value = it
                }
            )

            NotificationSettingItem(
                title = "Email Notifications",
                description = "Receive updates via email",
                checked = emailNotifications,
                onCheckedChange = {
                    emailNotifications = it
                    prefs.edit().putBoolean("email_notifications", it).apply()
                }
            )

            NotificationSettingItem(
                title = "In-App Notifications",
                description = "Show notifications inside the app",
                checked = inAppNotifications,
                onCheckedChange = {
                    inAppNotifications = it
                    prefs.edit().putBoolean("in_app_notifications", it).apply()
                }
            )

            NotificationSettingItem(
                title = "Push Notifications",
                description = "Get alerts on your device",
                checked = pushNotifications,
                onCheckedChange = {
                    pushNotifications = it
                    prefs.edit().putBoolean("push_notifications", it).apply()
                }
            )

            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(32.dp))

            Button(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth() .padding(bottom = 16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Log Out")
            }
        }
    }
}

@Composable
fun NotificationSettingItem(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    AppTheme(dynamicColor = false) {
        SettingsScreen(onSignOut = {}, onNavigateBack = {})
    }
}
