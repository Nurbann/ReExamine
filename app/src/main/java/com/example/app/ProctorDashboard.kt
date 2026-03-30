package com.example.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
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
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Dashboard for proctors.
 * Focuses on viewing assigned exam rooms.
 * Availability management is moved to the Schedule screen.
 * 
 * @param user The profile of the currently logged-in proctor.
 * @param onNavigateToNotifications Callback to navigate to the Notifications screen.
 */
@Composable
fun ProctorDashboard(
    user: UserProfile,
    onNavigateToNotifications: () -> Unit
) {
    var unreadCount by remember { mutableIntStateOf(0) }
    var assignedRooms by remember { mutableStateOf<List<RoomInfo>>(emptyList()) }
    var selectedRoomForDetails by remember { mutableStateOf<RoomInfo?>(null) }

    val isPreview = LocalInspectionMode.current
    LaunchedEffect(user.uid) {
        if (!isPreview) {
            val db = FirebaseFirestore.getInstance()
            
            // Listen for unread notifications
            db.collection("Notifications").whereEqualTo("userId", user.uid).whereEqualTo("read", false)
                .addSnapshotListener { snapshot, _ -> unreadCount = snapshot?.size() ?: 0 }

            // Listen for rooms assigned to this proctor
            db.collection("rooms")
                .whereArrayContains("assignedProctorIds", user.uid)
                .addSnapshotListener { snapshot, _ ->
                    assignedRooms = snapshot?.documents?.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        RoomInfo(
                            id = doc.id,
                            roomNumber = data["roomNumber"] as? String ?: "",
                            date = data["date"] as? String ?: "",
                            startTime = data["startTime"] as? String ?: "",
                            endTime = data["endTime"] as? String ?: "",
                            capacity = (data["capacity"] as? Number)?.toInt() ?: 0,
                            assignedProctorIds = (data["assignedProctorIds"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
                            studentCount = (data["studentCount"] as? Number)?.toInt() ?: 0
                        )
                    } ?: emptyList()
                }
        }
    }

    if (selectedRoomForDetails != null) {
        RoomStudentListScreen(
            room = selectedRoomForDetails!!,
            onBack = { selectedRoomForDetails = null }
        )
    } else {
        Scaffold { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 24.dp)
            ) {
                item { DashboardHeader("ReExamine", unreadCount, onNavigateToNotifications) }
                
                item { Text("Your Assigned Exam Rooms", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                
                if (assignedRooms.isEmpty() && !isPreview) {
                    item { Text("No exam rooms assigned to you yet.", color = Color.Gray) }
                } else if (isPreview) {
                    items(listOf(RoomInfo(roomNumber = "A101", date = "12/25/2025", startTime = "10:00", endTime = "12:00", capacity = 30))) { room ->
                        Box(modifier = Modifier.clickable { selectedRoomForDetails = room }) {
                            RoomItem(room)
                        }
                    }
                } else {
                    items(assignedRooms) { room ->
                        Box(modifier = Modifier.clickable { selectedRoomForDetails = room }) {
                            RoomItem(room)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Screen showing list of students assigned to a specific room.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomStudentListScreen(room: RoomInfo, onBack: () -> Unit) {
    var students by remember { mutableStateOf<List<DeferralRequest>>(emptyList()) }
    val isPreview = LocalInspectionMode.current

    LaunchedEffect(room.id) {
        if (!isPreview) {
            FirebaseFirestore.getInstance()
                .collection("deferralRequests")
                .whereEqualTo("roomNumber", room.roomNumber)
                .whereEqualTo("scheduledDate", room.date)
                .addSnapshotListener { snapshot, _ ->
                    students = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(DeferralRequest::class.java)?.copy(id = doc.id)
                    } ?: emptyList()
                }
        } else {
            students = listOf(
                DeferralRequest(firstName = "John", lastName = "Doe", studentId = "12345678", course = "CS101", status = "scheduled"),
                DeferralRequest(firstName = "Jane", lastName = "Smith", studentId = "87654321", course = "MATH202", status = "scheduled")
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Room ${room.roomNumber} Students") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(horizontal = 16.dp)) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Groups, null, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("Scheduled Students", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${students.size} student(s) confirmed", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (students.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No students scheduled for this room yet.", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(students) { student ->
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Person, null, modifier = Modifier.size(24.dp))
                                    }
                                }
                                Spacer(Modifier.width(16.dp))
                                Column {
                                    val studentName = "${student.firstName} ${student.lastName}".trim()
                                    val displayName = if (studentName.isNotEmpty()) studentName else "Unknown Student"
                                    
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "ID: ${student.studentId} | Course: ${student.course}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ProctorDashboardPreview() {
    AppTheme {
        ProctorDashboard(
            user = UserProfile(uid = "proctor_123", email = "proctor@example.com", role = "proctor"),
            onNavigateToNotifications = {}
        )
    }
}
