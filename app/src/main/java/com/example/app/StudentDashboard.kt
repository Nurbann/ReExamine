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
 * Dashboard for students.
 * Allows viewing requests, managing classes, and initiating new deferrals.
 */
@Composable
fun StudentDashboard(
    user: UserProfile,
    onNavigateToDeferralForm: () -> Unit,
    onNavigateToNotifications: () -> Unit
) {
    var unreadCount by remember { mutableIntStateOf(0) }
    var pendingRequests by remember { mutableStateOf<List<DeferralRequest>>(emptyList()) }
    var acceptedRequests by remember { mutableStateOf<List<DeferralRequest>>(emptyList()) }
    var currentCourses by remember { mutableStateOf<List<CourseInfo>>(emptyList()) }
    var showAddCourseDialog by remember { mutableStateOf(false) }

    val isPreview = LocalInspectionMode.current
    LaunchedEffect(user.uid) {
        if (!isPreview) {
            val db = FirebaseFirestore.getInstance()
            
            // Listen for unread notifications
            db.collection("Notifications")
                .whereEqualTo("userId", user.uid)
                .whereEqualTo("read", false)
                .addSnapshotListener { snapshot, _ -> unreadCount = snapshot?.size() ?: 0 }

            // Listen for pending deferral requests
            db.collection("deferralRequests")
                .whereEqualTo("userId", user.uid)
                .whereEqualTo("status", "pending")
                .addSnapshotListener { snapshot, _ ->
                    pendingRequests = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(DeferralRequest::class.java)?.copy(id = doc.id)
                    } ?: emptyList()
                }

            // Listen for accepted or scheduled deferral requests
            db.collection("deferralRequests")
                .whereEqualTo("userId", user.uid)
                .addSnapshotListener { snapshot, _ ->
                    val all = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(DeferralRequest::class.java)?.copy(id = doc.id)
                    } ?: emptyList()
                    acceptedRequests = all.filter { it.status == "accepted" || it.status == "scheduled" }
                }

            // Listen for student's enrolled courses
            db.collection("users").document(user.uid).collection("courses")
                .addSnapshotListener { snapshot, _ ->
                    currentCourses = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(CourseInfo::class.java)?.copy(id = doc.id)
                    } ?: emptyList()
                }
        }
    }

    if (showAddCourseDialog) {
        AddCourseDialog(
            userUid = user.uid,
            onDismiss = { showAddCourseDialog = false }
        )
    }

    Scaffold(
        floatingActionButton = {
            Button(onClick = onNavigateToDeferralForm, modifier = Modifier.padding(16.dp)) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("New Request")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 24.dp, bottom = 80.dp)
        ) {
            item { DashboardHeader("ReExamine", unreadCount, onNavigateToNotifications) }
            
            item { Text("Pending Requests", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            if (pendingRequests.isEmpty() && !isPreview) {
                item { Text("No pending requests.", color = Color.Gray) }
            } else if (isPreview) {
                items(listOf(DeferralRequest(course = "CS101", status = "pending", reason = "Illness"))) { DeferralRequestItem(it) }
            } else {
                items(pendingRequests) { DeferralRequestItem(it) }
            }

            item { Text("Accepted & Scheduled", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            if (acceptedRequests.isEmpty() && !isPreview) {
                item { Text("No accepted requests.", color = Color.Gray) }
            } else if (isPreview) {
                items(listOf(DeferralRequest(course = "MATH202", status = "scheduled", reason = "Family Emergency", roomNumber = "A101", startTime = "10:00", endTime = "12:00", scheduledDate = "12/25/2025"))) { DeferralRequestItem(it) }
            } else {
                items(acceptedRequests) { DeferralRequestItem(it) }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("My Classes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { showAddCourseDialog = true }) { Icon(Icons.Default.Add, "Add Class") }
                }
            }
            if (currentCourses.isEmpty() && !isPreview) {
                item { Text("No classes added.", color = Color.Gray) }
            } else if (isPreview) {
                items(listOf(CourseInfo(courseName = "CS101", professorName = "Dr. Smith"))) { CourseItem(it, {}) }
            } else {
                items(currentCourses) { course ->
                    CourseItem(course, onRemove = {
                        FirebaseFirestore.getInstance().collection("users").document(user.uid)
                            .collection("courses").document(course.id).delete()
                    })
                }
            }
        }
    }
}
