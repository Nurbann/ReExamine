package com.example.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Dashboard for proctors.
 * Allows managing personal availability and viewing approved requests to proctor.
 */
@Composable
fun ProctorDashboard(
    user: UserProfile,
    onNavigateToNotifications: () -> Unit
) {
    var unreadCount by remember { mutableIntStateOf(0) }
    var approvedRequests by remember { mutableStateOf<List<DeferralRequest>>(emptyList()) }
    var myAvailability by remember { mutableStateOf<List<ProctorAvailability>>(emptyList()) }
    var showAddAvailabilityDialog by remember { mutableStateOf(false) }

    val isPreview = LocalInspectionMode.current
    LaunchedEffect(user.uid) {
        if (!isPreview) {
            val db = FirebaseFirestore.getInstance()
            
            // Listen for unread notifications
            db.collection("Notifications").whereEqualTo("userId", user.uid).whereEqualTo("read", false)
                .addSnapshotListener { snapshot, _ -> unreadCount = snapshot?.size() ?: 0 }

            // Listen for all accepted/scheduled requests
            db.collection("deferralRequests")
                .addSnapshotListener { snapshot, _ ->
                    val all = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(DeferralRequest::class.java)?.copy(id = doc.id)
                    } ?: emptyList()
                    approvedRequests = all.filter { it.status == "accepted" || it.status == "scheduled" }
                }

            // Listen for proctor's custom availability slots
            db.collection("users").document(user.uid).collection("availability")
                .addSnapshotListener { snapshot, _ ->
                    myAvailability = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(ProctorAvailability::class.java)?.copy(id = doc.id)
                    } ?: emptyList()
                }
        }
    }

    if (showAddAvailabilityDialog) {
        AddAvailabilityDialog(
            userUid = user.uid,
            onDismiss = { showAddAvailabilityDialog = false }
        )
    }

    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 24.dp)
        ) {
            item { DashboardHeader("ReExamine", unreadCount, onNavigateToNotifications) }
            
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("My Availability", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { showAddAvailabilityDialog = true }) { Icon(Icons.Default.Add, "Add Availability") }
                }
            }
            if (myAvailability.isEmpty() && !isPreview) {
                item { Text("No availability set.", color = Color.Gray) }
            } else if (isPreview) {
                items(listOf(ProctorAvailability(date = "12/25/2025", startTime = "09:00", endTime = "12:00"))) { AvailabilityItem(it, {}) }
            } else {
                items(myAvailability) { availability ->
                    AvailabilityItem(availability, onRemove = {
                        FirebaseFirestore.getInstance().collection("users").document(user.uid)
                            .collection("availability").document(availability.id).delete()
                    })
                }
            }

            item { Text("Upcoming Scheduled Exams", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            if (approvedRequests.isEmpty() && !isPreview) {
                item { Text("No approved deferrals to proctor.", color = Color.Gray) }
            } else if (isPreview) {
                items(listOf(DeferralRequest(course = "CS101", userId = "student_1", status = "accepted", requestedDate = "12/25/2023"))) { DeferralRequestItem(it, showStudent = true) }
            } else {
                items(approvedRequests) { DeferralRequestItem(it, showStudent = true) }
            }
        }
    }
}
