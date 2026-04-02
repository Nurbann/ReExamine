package com.example.app

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
    
    val prefs = remember { 
        context.getSharedPreferences("settings", Context.MODE_PRIVATE) 
    }
    
    val userId = remember {
        try { FirebaseAuth.getInstance().currentUser?.uid } catch (e: Exception) { null }
    }
    
    val db = remember {
        try { FirebaseFirestore.getInstance() } catch (e: Exception) { null }
    }

    var darkMode by rememberSaveable {
        mutableStateOf(prefs.getBoolean("dark_mode", ThemeState.isDarkMode.value))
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack, modifier = Modifier.offset(x = (-12).dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack, 
                        contentDescription = "Back"
                    )
                }
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 24.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {

            // APPEARANCE
            SectionHeader("Appearance")
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SwitchItem(
                    icon = Icons.Default.Palette,
                    title = "Dark Mode", 
                    description = "Enable dark theme", 
                    checked = darkMode,
                    onCheckedChange = {
                        darkMode = it
                        prefs.edit { putBoolean("dark_mode", it) }
                        ThemeState.isDarkMode.value = it
                        userId?.let { uid ->
                            db?.collection("users")?.document(uid)?.update("darkMode", it)
                        }
                    }
                )
            }

            // NOTIFICATIONS
            SectionHeader("Notifications")
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SwitchItem(
                    icon = Icons.Default.Email,
                    title = "Email Notifications", 
                    description = "Receive updates via email", 
                    checked = emailNotifications,
                    onCheckedChange = {
                        emailNotifications = it
                        prefs.edit { putBoolean("email_notifications", it) }
                        userId?.let { uid ->
                            db?.collection("users")?.document(uid)?.update("emailNotifications", it)
                        }
                    }
                )

                SwitchItem(
                    icon = Icons.Default.Visibility,
                    title = "In-App Notifications", 
                    description = "Show notifications inside the app", 
                    checked = inAppNotifications,
                    onCheckedChange = {
                        inAppNotifications = it
                        prefs.edit { putBoolean("in_app_notifications", it) }
                        userId?.let { uid ->
                            db?.collection("users")?.document(uid)?.update("inAppNotifications", it)
                        }
                    }
                )

                SwitchItem(
                    icon = Icons.Default.PhoneAndroid,
                    title = "Push Notifications", 
                    description = "Get alerts on your device", 
                    checked = pushNotifications,
                    onCheckedChange = {
                        pushNotifications = it
                        prefs.edit { putBoolean("push_notifications", it) }
                        userId?.let { uid ->
                            db?.collection("users")?.document(uid)?.update("pushNotifications", it)
                        }
                    }
                )
            }

            // ABOUT
            SectionHeader("About")
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("ReExamine Deferral System", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Version 1.0.0",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // LOGOUT
            Button(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text("Log Out", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
fun SwitchItem(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}
