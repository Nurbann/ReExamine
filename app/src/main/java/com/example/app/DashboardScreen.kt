package com.example.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.app.ui.theme.AppTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

data class DeferralRequest(
    val id: String = "",
    val reason: String = "",
    val status: String = "",
    val fileName: String? = null
)

data class CourseInfo(
    val id: String = "",
    val courseName: String = "",
    val professorName: String = ""
)

@Composable
fun DashboardScreen(
    user: UserProfile,
    onNavigateToDeferralForm: () -> Unit,
    onNavigateToNotifications: () -> Unit
) {

    var unreadCount by remember { mutableIntStateOf(0) }
    var pendingRequests by remember { mutableStateOf<List<DeferralRequest>>(emptyList()) }
    var acceptedRequests by remember { mutableStateOf<List<DeferralRequest>>(emptyList()) }
    var currentCourses by remember { mutableStateOf<List<CourseInfo>>(emptyList()) }

    var showAddCourseDialog by remember { mutableStateOf(false) }
    var newCourseName by remember { mutableStateOf("") }
    var newProfessorName by remember { mutableStateOf("") }

    val isPreview = LocalInspectionMode.current
    LaunchedEffect(Unit) {
        if (!isPreview) {
            val db = FirebaseFirestore.getInstance()
            val firebaseUser = FirebaseAuth.getInstance().currentUser

            if (firebaseUser != null) {
                // Fetch unread notifications
                db.collection("Notifications")
                    .whereEqualTo("userId", firebaseUser.uid)
                    .whereEqualTo("read", false)
                    .addSnapshotListener { snapshot, _ ->
                        unreadCount = snapshot?.size() ?: 0
                    }

                // Fetch pending deferral requests
                db.collection("deferralRequests")
                    .whereEqualTo("userId", firebaseUser.uid)
                    .whereEqualTo("status", "pending")
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .addSnapshotListener { snapshot, _ ->
                        pendingRequests = snapshot?.documents?.mapNotNull { doc ->
                            doc.toObject(DeferralRequest::class.java)?.copy(id = doc.id)
                        } ?: emptyList()
                    }

                // Fetch accepted deferral requests
                db.collection("deferralRequests")
                    .whereEqualTo("userId", firebaseUser.uid)
                    .whereEqualTo("status", "accepted")
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .addSnapshotListener { snapshot, _ ->
                        acceptedRequests = snapshot?.documents?.mapNotNull { doc ->
                            doc.toObject(DeferralRequest::class.java)?.copy(id = doc.id)
                        } ?: emptyList()
                    }

                // Fetch current courses
                db.collection("users")
                    .document(firebaseUser.uid)
                    .collection("courses")
                    .addSnapshotListener { snapshot, _ ->
                        currentCourses = snapshot?.documents?.mapNotNull { doc ->
                            doc.toObject(CourseInfo::class.java)?.copy(id = doc.id)
                        } ?: emptyList()
                    }
            }
        } else {
            // Mock data for preview
            pendingRequests = emptyList()
            acceptedRequests = emptyList()
            currentCourses = emptyList()
        }
    }

    if (showAddCourseDialog) {
        AlertDialog(
            onDismissRequest = { showAddCourseDialog = false },
            title = { Text("Add New Class") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newCourseName,
                        onValueChange = { newCourseName = it },
                        label = { Text("Course Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newProfessorName,
                        onValueChange = { newProfessorName = it },
                        label = { Text("Professor Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newCourseName.isNotBlank() && newProfessorName.isNotBlank()) {
                            val firebaseUser = FirebaseAuth.getInstance().currentUser
                            if (firebaseUser != null) {
                                val db = FirebaseFirestore.getInstance()
                                val course = hashMapOf(
                                    "courseName" to newCourseName,
                                    "professorName" to newProfessorName
                                )
                                db.collection("users")
                                    .document(firebaseUser.uid)
                                    .collection("courses")
                                    .add(course)
                                
                                newCourseName = ""
                                newProfessorName = ""
                                showAddCourseDialog = false
                            }
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCourseDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        floatingActionButton = {
            Button(
                onClick = onNavigateToDeferralForm,
                modifier = Modifier.padding(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("Start Exam Deferral Request")
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 24.dp, bottom = 80.dp)
        ) {
            item {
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
            }

            item {
                Text(
                    "Your Pending Requests",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            if (pendingRequests.isEmpty()) {
                item {
                    Text(
                        "No pending requests found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }
            } else {
                items(pendingRequests) { request ->
                    DeferralRequestItem(request)
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    "Accepted Requests",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            if (acceptedRequests.isEmpty()) {
                item {
                    Text(
                        "No accepted requests found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }
            } else {
                items(acceptedRequests) { request ->
                    DeferralRequestItem(request)
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Current Classes",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { showAddCourseDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Class")
                    }
                }
            }

            if (currentCourses.isEmpty()) {
                item {
                    Text(
                        "No classes added yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }
            } else {
                items(currentCourses) { course ->
                    CourseItem(course)
                }
            }
        }
    }
}

@Composable
fun DeferralRequestItem(request: DeferralRequest) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val statusColor = when(request.status.lowercase()) {
                    "accepted" -> Color(0xFF4CAF50) // Green
                    "pending" -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.error
                }
                
                Text(
                    text = "Status: ${request.status.uppercase()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = statusColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Reason: ${request.reason}",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2
            )
            if (request.fileName != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Attached: ${request.fileName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
fun CourseItem(course: CourseInfo) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            Text(
                text = course.courseName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Professor: ${course.professorName}",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )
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
