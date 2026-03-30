package com.example.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.app.ui.theme.AppTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import android.widget.Toast

@Composable
fun ProfileScreen(
    user: UserProfile? = null,
    onNavigateToSettings: () -> Unit
) {
    var studentId by remember { mutableStateOf("") }
    var program by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }

    var isEditing by remember { mutableStateOf(false) }

    val context = LocalContext.current

    LaunchedEffect(user?.uid) {
        val uid = user?.uid ?: FirebaseAuth.getInstance().currentUser?.uid ?: return@LaunchedEffect
        val db = FirebaseFirestore.getInstance()

        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    studentId = document.getString("studentId") ?: ""
                    program = document.getString("program") ?: ""
                    contact = document.getString("contact") ?: ""
                }
            }
    }

    val displayName = remember(user) {
        if (user != null && user.firstName.isNotBlank() && user.lastName.isNotBlank()) {
            "${user.firstName} ${user.lastName}"
        } else {
            user?.email?.split("@")?.get(0)?.replaceFirstChar { it.uppercase() } ?: "User"
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.headlineMedium.copy(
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
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))

            // Avatar & Basic Info Section
            Box(contentAlignment = Alignment.BottomEnd) {
                Surface(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                
                SmallFloatingActionButton(
                    onClick = onNavigateToSettings,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.offset(x = 4.dp, y = 4.dp)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = displayName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Text(
                    text = user?.role?.uppercase() ?: "",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            Spacer(Modifier.height(32.dp))

            // Info Sections
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Personal Information",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                
                if (user?.role == "student") {
                    TextButton(
                        onClick = { 
                            if (isEditing) {
                                // Save logic
                                val uid = user.uid
                                val db = FirebaseFirestore.getInstance()
                                val profileData = hashMapOf(
                                    "studentId" to studentId,
                                    "program" to program,
                                    "contact" to contact
                                )
                                db.collection("users").document(uid).set(profileData, SetOptions.merge())
                                    .addOnSuccessListener {
                                        Toast.makeText(context, "Profile Updated", Toast.LENGTH_SHORT).show()
                                        isEditing = false
                                    }
                            } else {
                                isEditing = true
                            }
                        }
                    ) {
                        Icon(if (isEditing) Icons.Default.Check else Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isEditing) "Save" else "Edit")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            ProfileInfoCard(
                icon = Icons.Default.Email,
                label = "Email Address",
                value = user?.email ?: "Not available"
            )

            if (user?.role == "student") {
                Spacer(Modifier.height(12.dp))
                if (isEditing) {
                    EditableField("Student ID", studentId, Icons.Default.Badge) { studentId = it }
                    Spacer(Modifier.height(12.dp))
                    EditableField("Program", program, Icons.Default.School) { program = it }
                    Spacer(Modifier.height(12.dp))
                    EditableField("Contact Number", contact, Icons.Default.Phone) { contact = it }
                } else {
                    ProfileInfoCard(
                        icon = Icons.Default.Badge,
                        label = "Student ID",
                        value = studentId.ifEmpty { "Not set" }
                    )
                    Spacer(Modifier.height(12.dp))
                    ProfileInfoCard(
                        icon = Icons.Default.School,
                        label = "Program",
                        value = program.ifEmpty { "Not set" }
                    )
                    Spacer(Modifier.height(12.dp))
                    ProfileInfoCard(
                        icon = Icons.Default.Phone,
                        label = "Contact Number",
                        value = contact.ifEmpty { "Not set" }
                    )
                }
            }
            
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun ProfileInfoCard(icon: ImageVector, label: String, value: String) {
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
            Column {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    value,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun EditableField(label: String, value: String, icon: ImageVector, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        leadingIcon = { Icon(icon, null, modifier = Modifier.size(20.dp)) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
        )
    )
}

@Preview(showBackground = true)
@Composable
fun ProfileScreenPreview() {
    AppTheme {
        ProfileScreen(
            user = UserProfile(
                uid = "1",
                email = "student@university.edu",
                role = "student",
                firstName = "John",
                lastName = "Doe"
            ),
            onNavigateToSettings = {}
        )
    }
}
