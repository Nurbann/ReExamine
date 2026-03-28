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
                items(listOf(RoomInfo(roomNumber = "A101", date = "12/25/2025", startTime = "10:00", endTime = "12:00", capacity = 30))) { RoomItem(it) }
            } else {
                items(assignedRooms) { room ->
                    RoomItem(room)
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
