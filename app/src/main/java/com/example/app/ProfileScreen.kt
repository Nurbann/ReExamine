package com.example.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.app.ui.theme.AppTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext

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

    LaunchedEffect(Unit) {

        val currentUser = FirebaseAuth.getInstance().currentUser ?: return@LaunchedEffect
        val db = FirebaseFirestore.getInstance()

        db.collection("users")
            .document(currentUser.uid)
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

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Profile",
                style = MaterialTheme.typography.headlineMedium
            )

            Row {

                if (!isEditing) {
                    TextButton(onClick = { isEditing = true }) {
                        Text("Edit")
                    }
                }

                IconButton(onClick = onNavigateToSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(32.dp))

            // Avatar Placeholder
            Surface(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(Modifier.height(24.dp))

            Text( //Text for username
                text = displayName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Text( //Text for user role
                text = user?.role?.replaceFirstChar { it.uppercase() } ?: "",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.secondary
            )

            Spacer(Modifier.height(32.dp))

            // Info Cards
            ProfileInfoCard( //card for profile info (email)
                icon = Icons.Default.Email,
                label = "Email",
                value = user?.email ?: "Not available"
            )

            if (user?.role == "student") {

                if (!isEditing) {

                    Spacer(Modifier.height(12.dp))

                    ProfileInfoCard(
                        icon = Icons.Default.Shield,
                        label = "Student ID",
                        value = studentId
                    )

                    Spacer(Modifier.height(12.dp))

                    ProfileInfoCard(
                        icon = Icons.Default.Person,
                        label = "Program",
                        value = program
                    )

                    Spacer(Modifier.height(12.dp))

                    ProfileInfoCard(
                        icon = Icons.Default.Person,
                        label = "Contact",
                        value = contact
                    )
                }

                if (isEditing) {

                    Spacer(Modifier.height(12.dp))

                    EditableField("Student ID", studentId) {
                        if (it.all { c -> c.isDigit() }) studentId = it
                    }

                    Spacer(Modifier.height(12.dp))

                    EditableField("Program", program) {
                        program = it
                    }

                    Spacer(Modifier.height(12.dp))

                    EditableField("Contact", contact) {
                        contact = it
                    }

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {

                            val currentUser =
                                FirebaseAuth.getInstance().currentUser ?: return@Button
                            val db = FirebaseFirestore.getInstance()

                            val profileData = hashMapOf(
                                "email" to currentUser.email,
                                "studentId" to studentId,
                                "program" to program,
                                "contact" to contact
                            )

                            db.collection("users")
                                .document(currentUser.uid)
                                .set(profileData, SetOptions.merge())
                                .addOnSuccessListener {
                                    Toast.makeText(context, "Profile saved", Toast.LENGTH_SHORT)
                                        .show()
                                    isEditing = false
                                }

                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}
            @Composable
            fun ProfileInfoCard(icon: ImageVector, label: String, value: String) {
                Card( //card for profile info
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Row( //row for profile info
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon( //icon for profile info
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                value,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            @Composable
            fun EditableField(label: String, value: String, onChange: (String) -> Unit) {

                Column {

                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = value,
                        onValueChange = onChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }

            @Preview(showBackground = true)
            @Composable
            fun ProfileScreenPreview() {
                AppTheme(dynamicColor = false) {
                    ProfileScreen(
                        user = UserProfile(
                            uid = "1",
                            email = "student@university.edu",
                            role = "student"
                        ),
                        onNavigateToSettings = {}
                    )
                }
            }
