package com.example.app

import android.R.attr.onClick
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.app.ui.theme.AppTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.Query
import androidx.compose.foundation.clickable
import com.example.app.NotificationRepository
import com.example.app.NotificationManager
import androidx.compose.ui.platform.LocalContext

/**
 * Data model for a deferral request.
 * Matches the structure used in DeferralForm.kt.
 */
data class DeferralRequest(
    val id: String = "",
    val userId: String = "",
    @get:PropertyName("class") @set:PropertyName("class") var course: String = "",
    val section: String = "",
    val professorEmail: String = "",
    val requestedDate: String = "",
    val reason: String = "",
    val status: String = "pending", // Can be pending, accepted, denied, or scheduled
    val fileName: String? = null,
    val roomNumber: String = "",
    val scheduledDate: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val examFileName: String = ""
)

/**
 * Simplified course information for student tracking.
 */
data class CourseInfo(
    val id: String = "",
    val courseName: String = "",
    val professorName: String = ""
)

/**
 * Data model for proctor's available time slots.
 */
data class ProctorAvailability(
    val id: String = "",
    val date: String = "",
    val startTime: String = "",
    val endTime: String = ""
)

/**
 * Data model for exam rooms managed by admins.
 */
data class  RoomInfo(
    val id: String = "",
    val roomNumber: String = "",
    val date: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val capacity: Int = 0,
    val assignedProctorId: String ="",
    val studentCount: Int = 0
)

/**
 * Main entry point for the Dashboard.
 * Routes the user to the appropriate dashboard based on their role.
 */
@Composable
fun DashboardScreen(
    user: UserProfile,
    onNavigateToDeferralForm: () -> Unit,
    onNavigateToNotifications: () -> Unit
) {
    // Router to specific dashboards based on role
    when (user.role) {
        "student" -> StudentDashboard(user, onNavigateToDeferralForm, onNavigateToNotifications)
        "faculty" -> FacultyDashboard(user, onNavigateToNotifications)
        "proctor" -> ProctorDashboard(user, onNavigateToNotifications)
        "admin" -> AdminDashboard(user, onNavigateToNotifications)
        else -> StudentDashboard(user, onNavigateToDeferralForm, onNavigateToNotifications)
    }
}

/**
 * Reusable header component for all dashboards.
 * Displays the title and a notification icon with an unread badge.
 */
@Composable
fun DashboardHeader(
    title: String,
    unreadCount: Int,
    onNavigateToNotifications: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)

        BadgedBox(
            badge = {
                if (unreadCount > 0) {
                    Badge { Text(unreadCount.toString()) }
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

/**
 * Dashboard for faculty members.
 * Allows reviewing pending requests, booking rooms for accepted requests, and uploading exams.
 */
@Composable
fun FacultyDashboard(
    user: UserProfile,
    onNavigateToNotifications: () -> Unit
) {
    var unreadCount by remember { mutableIntStateOf(0) }
    var requestsForReview by remember { mutableStateOf<List<DeferralRequest>>(emptyList()) }
    var acceptedRequests by remember { mutableStateOf<List<DeferralRequest>>(emptyList()) }
    var scheduledExams by remember { mutableStateOf<List<DeferralRequest>>(emptyList()) }
    var availableRooms by remember { mutableStateOf<List<RoomInfo>>(emptyList()) }
    var selectedRequestForBooking by remember { mutableStateOf<DeferralRequest?>(null) }

    val isPreview = LocalInspectionMode.current
    val context = LocalContext.current
    LaunchedEffect(user.email) {
        if (!isPreview) {
            val db = FirebaseFirestore.getInstance()
            
            // Listen for unread notifications
            db.collection("Notifications").whereEqualTo("userId", user.uid).whereEqualTo("read", false)
                .addSnapshotListener { snapshot, _ -> unreadCount = snapshot?.size() ?: 0 }

            // Listen for requests sent to this professor
            db.collection("deferralRequests")
                .whereEqualTo("professorEmail", user.email)
                .addSnapshotListener { snapshot, _ ->
                    val all = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(DeferralRequest::class.java)?.copy(id = doc.id)
                    } ?: emptyList()
                    
                    requestsForReview = all.filter { it.status == "pending" }
                    acceptedRequests = all.filter { it.status == "accepted" }
                    scheduledExams = all.filter { it.status == "scheduled" }
                }

            // Listen for all scheduled rooms
            db.collection("rooms")
                .addSnapshotListener { snapshot, _ ->
                    availableRooms = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(RoomInfo::class.java)?.copy(id = doc.id)
                    } ?: emptyList()
                }
        }
    }

    if (selectedRequestForBooking != null) {
        BookExamDialog(
            request = selectedRequestForBooking!!,
            rooms = availableRooms,
            onDismiss = { selectedRequestForBooking = null },
            onBook = { roomId, roomNum, date, start, end, file ->
                val db = FirebaseFirestore.getInstance()
                // Update deferral request
                db.collection("deferralRequests")
                    .document(selectedRequestForBooking!!.id)
                    .update(mapOf(
                        "roomNumber" to roomNum,
                        "scheduledDate" to date,
                        "startTime" to start,
                        "endTime" to end,
                        "examFileName" to file,
                        "status" to "scheduled"
                    ))

                // Update room capacity
                db.collection("rooms").document(roomId).get().addOnSuccessListener { doc ->
                    val currentCapStr = doc.getString("capacity") ?: "0"
                    val currentCap = currentCapStr.toIntOrNull() ?: 0
                    if (currentCap > 0) {
                        db.collection("rooms").document(roomId).update("capacity", (currentCap - 1).toString())
                    }
                    NotificationRepository.createNotification(
                        userId = selectedRequestForBooking!!.userId,
                        title = "Exam Scheduled",
                        message = "Your exam for ${selectedRequestForBooking!!.course} is scheduled in room $roomNum on $date."
                    )

                    NotificationManager.showNotification(
                        context,
                        "Exam Scheduled",
                        "Your exam has been scheduled in room $roomNum."
                    )
                }
                
                selectedRequestForBooking = null
            }
        )
    }

    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 24.dp)
        ) {
            item { DashboardHeader("ReExamine", unreadCount, onNavigateToNotifications) }
            
            item { Text("Requests for Review", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            if (requestsForReview.isEmpty() && !isPreview) {
                item { Text("No pending requests.", color = Color.Gray) }
            } else {
                items(requestsForReview) { request ->
                    DeferralRequestItem(
                        request = request,
                        showStudent = true,
                        onAccept = {
                            val db = FirebaseFirestore.getInstance()

                            db.collection("deferralRequests")
                                .document(request.id)
                                .update("status", "accepted")

                            NotificationRepository.createNotification(
                                userId = request.userId,
                                title = "Request Approved",
                                message = "Your request for ${request.course} has been approved."
                            )

                            NotificationManager.showNotification(
                                context,
                                "Request Approved",
                                "Your request for ${request.course} has been approved."
                            )
                        },
                        onDeny = {
                            val db = FirebaseFirestore.getInstance()

                            db.collection("deferralRequests")
                                .document(request.id)
                                .update("status", "denied")

                            NotificationRepository.createNotification(
                                userId = request.userId,
                                title = "Request Denied",
                                message = "Your request for ${request.course} was denied."
                            )

                            NotificationManager.showNotification(
                                context,
                                "Request Denied",
                                "Your request for ${request.course} was denied."
                            )
                        }
                    )
                }
            }

            item { Text("Accepted (Awaiting Booking)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            if (acceptedRequests.isEmpty() && !isPreview) {
                item { Text("No accepted requests to book.", color = Color.Gray) }
            } else {
                items(acceptedRequests) { request ->
                    DeferralRequestItem(
                        request = request,
                        showStudent = true,
                        onBook = { selectedRequestForBooking = request }
                    )
                }
            }

            item { Text("Scheduled & Booked Exams", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            if (scheduledExams.isEmpty() && !isPreview) {
                item { Text("No exams booked yet.", color = Color.Gray) }
            } else {
                items(scheduledExams) { request ->
                    DeferralRequestItem(request = request, showStudent = true)
                }
            }
        }
    }
}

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
                            capacity = (data["capacity"] as? Number)?.toInt() ?: 0
                        )

                    } ?: emptyList()
                }
        }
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

            // System Overview (FIXED — no clickable)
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
            } else {
                items(rooms) { room ->
                    RoomItem(room, onRemove = null)
                }
            }
        }
    }
}

/**
 * Card component to display a single deferral request.
 * Optionally shows student info and action buttons (Accept/Deny/Book).
 */
@Composable
fun DeferralRequestItem(
    request: DeferralRequest,
    showStudent: Boolean = false,
    onAccept: (() -> Unit)? = null,
    onDeny: (() -> Unit)? = null,
    onBook: (() -> Unit)? = null
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = request.course.ifEmpty { "General Request" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                
                // Status badge with dynamic coloring
                val statusColor = when(request.status.lowercase()) {
                    "scheduled" -> Color(0xFF2196F3)
                    "accepted" -> Color(0xFF4CAF50)
                    "pending" -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.error
                }
                Text(text = request.status.uppercase(), style = MaterialTheme.typography.labelLarge, color = statusColor, fontWeight = FontWeight.Bold)
            }
            if (showStudent) {
                Text("Student: ${request.userId.take(8)}...", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            if (request.requestedDate.isNotEmpty()) {
                Text("Requested Date: ${request.requestedDate}", style = MaterialTheme.typography.bodySmall)
            }
            
            // Show booking info if available
            if (request.roomNumber.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(4.dp))
                    val dateText = if (request.scheduledDate.isNotEmpty()) " (${request.scheduledDate})" else ""
                    Text("Room: ${request.roomNumber}$dateText", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(4.dp))
                    Text("Time: ${request.startTime} - ${request.endTime}", style = MaterialTheme.typography.bodySmall)
                }
                if (request.examFileName.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(4.dp))
                        Text("Exam: ${request.examFileName}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Reason: ${request.reason}", style = MaterialTheme.typography.bodyMedium, maxLines = 2)
            if (request.fileName != null) {
                Text(text = "Attached Doc: ${request.fileName}", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            }

            // Conditional action buttons
            if (onAccept != null || onDeny != null || onBook != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onDeny != null) {
                        TextButton(
                            onClick = onDeny,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Deny")
                        }
                    }
                    if (onAccept != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onAccept,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                        ) {
                            Text("Accept")
                        }
                    }
                    if (onBook != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onBook,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.EditCalendar, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Book Room")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Card component for proctor availability slots.
 */
@Composable
fun AvailabilityItem(availability: ProctorAvailability, onRemove: () -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = availability.date, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(text = "${availability.startTime} - ${availability.endTime}", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
            }
            IconButton(onClick = onRemove) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/**
 * Dialog for proctors to add new availability.
 */
@Composable
fun AddAvailabilityDialog(userUid: String, onDismiss: () -> Unit) {
    var date by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf("") }
    var endTime by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Availability") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (MM/DD/YYYY)") })
                OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start Time (HH:mm)") })
                OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End Time (HH:mm)") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (date.isNotBlank() && startTime.isNotBlank() && endTime.isNotBlank()) {
                    FirebaseFirestore.getInstance().collection("users").document(userUid)
                        .collection("availability").add(mapOf("date" to date, "startTime" to startTime, "endTime" to endTime))
                    onDismiss()
                }
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/**
 * Dialog for faculty to book an exam room, set time limit, and upload exam.
 */
@Composable
fun BookExamDialog(
    request: DeferralRequest,
    rooms: List<RoomInfo>,
    onDismiss: () -> Unit,
    onBook: (roomId: String, roomNumber: String, scheduledDate: String, startTime: String, endTime: String, examFileName: String) -> Unit
) {
    val context = LocalContext.current
    var selectedRoomInfo by remember { mutableStateOf<RoomInfo?>(null) }
    var startTime by remember { mutableStateOf("") }
    var endTime by remember { mutableStateOf("") }
    var examFileName by remember { mutableStateOf("") }
    var isUploading by remember { mutableStateOf(false) }

    // Filter rooms to only show those with available capacity
    val selectableRooms = rooms.filter { it.capacity > 0 }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            isUploading = true
            val cursor = context.contentResolver.query(it, null, null, null, null)
            cursor?.use { c ->
                val nameIndex = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1 && c.moveToFirst()) {
                    examFileName = c.getString(nameIndex)
                }
            }
            if (examFileName.isEmpty()) {
                examFileName = it.path?.substringAfterLast('/') ?: "exam_file"
            }
            isUploading = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Book Exam Room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Booking for ${request.course} (Student: ${request.userId.take(8)})", style = MaterialTheme.typography.bodySmall)
                
                Column {
                    Text("Select Available Room", style = MaterialTheme.typography.labelMedium)
                    if (selectableRooms.isEmpty()) {
                        Text("No rooms with available capacity.", color = Color.Red, style = MaterialTheme.typography.bodySmall)
                    } else {
                        selectableRooms.forEach { room ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { selectedRoomInfo = room },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selectedRoomInfo?.id == room.id, onClick = { selectedRoomInfo = room })
                                Text("${room.roomNumber} - ${room.date} (${room.startTime} - ${room.endTime}) [Cap: ${room.capacity}]", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                if (selectedRoomInfo != null) {
                    Text("Room Window: ${selectedRoomInfo!!.startTime} - ${selectedRoomInfo!!.endTime}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { startTime = it },
                            label = { Text("Start (HH:mm)") },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text(selectedRoomInfo!!.startTime) }
                        )
                        OutlinedTextField(
                            value = endTime,
                            onValueChange = { endTime = it },
                            label = { Text("End (HH:mm)") },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text(selectedRoomInfo!!.endTime) }
                        )
                    }
                }

                Button(
                    onClick = { launcher.launch("application/pdf") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                    } else {
                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (examFileName.isEmpty()) "Upload Exam Paper (Optional)" else "Exam Uploaded")
                    }
                }
                if (examFileName.isNotEmpty()) {
                    Text("File: $examFileName", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { 
                    selectedRoomInfo?.let { room ->
                        onBook(room.id, room.roomNumber, room.date, startTime, endTime, examFileName)
                    }
                },
                enabled = selectedRoomInfo != null && startTime.isNotEmpty() && endTime.isNotEmpty()
            ) {
                Text("Confirm Booking")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/**
 * Card component for displaying exam room details.
 */
@Composable
fun RoomItem(room: RoomInfo, onRemove: (() -> Unit)? = null) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Room: ${room.roomNumber}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(text = "Date: ${room.date}", style = MaterialTheme.typography.bodyMedium)
                Text(text = "Time: ${room.startTime} - ${room.endTime}", style = MaterialTheme.typography.bodyMedium)
                Text(text = "Capacity: ${room.capacity}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            if (onRemove != null) {
                IconButton(onClick = onRemove) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

/**
 * Dialog for admins to setup a new exam room.
 */
@Composable
fun AddRoomDialog(onDismiss: () -> Unit) {
    var roomNumber by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf("") }
    var endTime by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Setup New Room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = roomNumber, onValueChange = { roomNumber = it }, label = { Text("Room Number") })
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (MM/DD/YYYY)") })
                OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start Time (HH:mm)") })
                OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End Time (HH:mm)") })
                OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text("Capacity") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (roomNumber.isNotBlank() && date.isNotBlank() && startTime.isNotBlank() && endTime.isNotBlank()) {
                    FirebaseFirestore.getInstance().collection("rooms").add(
                        mapOf(
                            "roomNumber" to roomNumber,
                            "date" to date,
                            "startTime" to startTime,
                            "endTime" to endTime,
                            "capacity" to capacity
                        )
                    )
                    onDismiss()
                }
            }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/**
 * Card component for course items.
 */
@Composable
fun CourseItem(course: CourseInfo, onRemove: () -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = course.courseName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(text = "Professor: ${course.professorName}", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
            }
            IconButton(onClick = onRemove) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/**
 * Dialog for students to add courses to their profile.
 */
@Composable
fun AddCourseDialog(userUid: String, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var prof by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Class") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Course Name") })
                OutlinedTextField(value = prof, onValueChange = { prof = it }, label = { Text("Professor Email") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) {
                    FirebaseFirestore.getInstance().collection("users").document(userUid)
                        .collection("courses").add(mapOf("courseName" to name, "professorName" to prof))
                    onDismiss()
                }
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// Preview sections for IDE development

@Preview(showBackground = true, name = "Student Dashboard")
@Composable
fun StudentDashboardPreview() {
    AppTheme(dynamicColor = false) {
        Surface {
            DashboardScreen(
                user = UserProfile(uid = "123", email = "student@example.com", role = "student"),
                onNavigateToDeferralForm = {},
                onNavigateToNotifications = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Faculty Dashboard")
@Composable
fun FacultyDashboardPreview() {
    AppTheme(dynamicColor = false) {
        Surface {
            DashboardScreen(
                user = UserProfile(uid = "456", email = "faculty@example.com", role = "faculty"),
                onNavigateToDeferralForm = {},
                onNavigateToNotifications = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Proctor Dashboard")
@Composable
fun ProctorDashboardPreview() {
    AppTheme(dynamicColor = false) {
        Surface {
            DashboardScreen(
                user = UserProfile(uid = "789", email = "proctor@example.com", role = "proctor"),
                onNavigateToDeferralForm = {},
                onNavigateToNotifications = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Admin Dashboard")
@Composable
fun AdminDashboardPreview() {
    AppTheme(dynamicColor = false) {
        Surface {
            DashboardScreen(
                user = UserProfile(uid = "000", email = "admin@example.com", role = "admin"),
                onNavigateToDeferralForm = {},
                onNavigateToNotifications = {}
            )
        }
    }
}
