package com.example.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.app.ui.theme.AppTheme
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Dashboard for admins.
 * Provides system overview, room management, and proctor management.
 */
@Composable
fun AdminDashboard(
    user: UserProfile,
    onNavigateToNotifications: () -> Unit
) {
    var unreadCount by remember { mutableIntStateOf(0) }
    var allRequests by remember { mutableStateOf<List<DeferralRequest>>(emptyList()) }
    var rooms by remember { mutableStateOf<List<RoomInfo>>(emptyList()) }
    var selectedRoomForExams by remember { mutableStateOf<RoomInfo?>(null) }

    val isPreview = LocalInspectionMode.current

    LaunchedEffect(user.uid) {
        if (!isPreview) {
            val db = FirebaseFirestore.getInstance()

            // Notifications
            db.collection("Notifications")
                .whereEqualTo("userId", user.uid)
                .whereEqualTo("read", false)
                .addSnapshotListener { snapshot, _ ->
                    unreadCount = snapshot?.size() ?: 0
                }

            // Requests
            db.collection("deferralRequests")
                .addSnapshotListener { snapshot, _ ->
                    allRequests = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(DeferralRequest::class.java)?.copy(id = doc.id)
                    } ?: emptyList()
                }

            // Rooms (safe mapping)
            db.collection("rooms")
                .addSnapshotListener { snapshot, _ ->
                    rooms = snapshot?.documents?.mapNotNull { doc ->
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

    if (selectedRoomForExams != null) {
        RoomExamsDialog(
            room = selectedRoomForExams!!,
            onDismiss = { selectedRoomForExams = null }
        )
    }

    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 24.dp)
        ) {

            item {
                DashboardHeader("ReExamine", unreadCount, onNavigateToNotifications)
            }

            // System Overview
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "System Overview",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(8.dp))

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Active Requests", color = Color.Gray)
                                Text(
                                    "${allRequests.count { it.status == "accepted" || it.status == "scheduled" }}",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Column {
                                Text("Pending Requests", color = Color.Gray)
                                Text(
                                    "${allRequests.count { it.status == "pending" }}",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            // upcoming sessions
            item {
                Text(
                    "Upcoming Sessions",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // EMPTY STATE
            if (rooms.isEmpty() && !isPreview) {
                item {
                    Text("No upcoming sessions.", color = Color.Gray)
                }
            } else if (isPreview && rooms.isEmpty()) {
                 // Mock data for preview
                 val mockRooms = listOf(
                     RoomInfo(roomNumber = "A101", date = "10/27/2023", startTime = "09:00", endTime = "11:00", capacity = 50),
                     RoomInfo(roomNumber = "B202", date = "10/28/2023", startTime = "13:00", endTime = "15:00", capacity = 30)
                 )
                 items(mockRooms) { room ->
                     RoomItem(room, onRemove = null, onClick = { selectedRoomForExams = room })
                 }
            } else {
                items(rooms) { room ->
                    RoomItem(room, onRemove = null, onClick = { selectedRoomForExams = room })
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AdminDashboardPreview() {
    AppTheme {
        AdminDashboard(
            user = UserProfile(uid = "admin_uid", email = "admin@example.com", role = "admin"),
            onNavigateToNotifications = {}
        )
    }
}
