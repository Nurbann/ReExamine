package com.example.app

import com.example.app.utils.NotificationHelper
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.app.ui.theme.AppTheme
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

// REQUIRED for toggle checking
suspend fun getStudentNotificationPrefs(userId: String): Triple<Boolean, Boolean, Boolean> {
    val db = FirebaseFirestore.getInstance()
    val doc = db.collection("users").document(userId).get().await()
    val inAppON = doc.getBoolean("inAppNotifications") == true
    val pushON = doc.getBoolean("pushNotifications") == true
    val emailON = doc.getBoolean("emailNotifications") == true
    return Triple(inAppON, pushON, emailON)
}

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

    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current

    LaunchedEffect(user.email) {
        if (!isPreview) {
            val db = FirebaseFirestore.getInstance()

            db.collection("Notifications")
                .whereEqualTo("userId", user.uid)
                .whereEqualTo("read", false)
                .addSnapshotListener { snapshot, _ ->
                    unreadCount = snapshot?.size() ?: 0
                }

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

            db.collection("rooms")
                .addSnapshotListener { snapshot, _ ->
                    availableRooms = snapshot?.documents?.mapNotNull { doc ->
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
        } else {
            unreadCount = 3
            requestsForReview = listOf(
                DeferralRequest(id = "1", firstName = "John", lastName = "Doe", course = "CMPT 395", status = "pending"),
                DeferralRequest(id = "2", firstName = "Jane", lastName = "Smith", course = "CMPT 306", status = "pending")
            )
        }
    }

    // ================= BOOKING =================
    selectedRequestForBooking?.let { request ->
        BookExamDialog(
            request = request,
            rooms = availableRooms,
            onDismiss = { selectedRequestForBooking = null },
            onBook = { roomId, roomNum, date, start, end, file ->
                val db = FirebaseFirestore.getInstance()

                db.collection("deferralRequests")
                    .document(request.id)
                    .update(
                        mapOf(
                            "roomNumber" to roomNum,
                            "scheduledDate" to date,
                            "startTime" to start,
                            "endTime" to end,
                            "examFileName" to file,
                            "status" to "scheduled"
                        )
                    )
                    .addOnSuccessListener {

                        // NEW (does NOT remove teammate logic, just wraps it properly)
                        CoroutineScope(Dispatchers.IO).launch {
                            val (inAppON, pushON, _) = getStudentNotificationPrefs(request.userId)

                            if (inAppON) {
                                NotificationRepository.createNotification(
                                    request.userId,
                                    "Exam Scheduled",
                                    "Your ${request.course} exam has been scheduled."
                                )
                            }

                            if (pushON) {
                                NotificationHelper.sendNotification(
                                    userId = request.userId,
                                    title = "Exam Scheduled",
                                    message = "Your ${request.course} exam has been scheduled.",
                                    type = "EXAM_SCHEDULED"
                                )
                            }
                        }
                    }

                // UNCHANGED teammate logic
                db.collection("rooms").document(roomId).get()
                    .addOnSuccessListener { doc ->
                        val currentCap = doc.getLong("capacity")?.toInt() ?: 0
                        if (currentCap > 0) {
                            db.collection("rooms")
                                .document(roomId)
                                .update("capacity", currentCap - 1)
                        }
                    }

                selectedRequestForBooking = null
            }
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

            item {
                Text("Requests for Review", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }

            if (requestsForReview.isEmpty()) {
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
                                .addOnSuccessListener {

                                    CoroutineScope(Dispatchers.IO).launch {
                                        val (inAppON, pushON, _) = getStudentNotificationPrefs(request.userId)

                                        if (inAppON) {
                                            NotificationRepository.createNotification(
                                                request.userId,
                                                "Deferral Approved",
                                                "Your request for ${request.course} has been approved."
                                            )
                                        }

                                        if (pushON) {
                                            NotificationHelper.sendNotification(
                                                userId = request.userId,
                                                title = "Deferral Approved",
                                                message = "Your request for ${request.course} has been approved.",
                                                type = "DEFERRAL_APPROVED"
                                            )
                                        }
                                    }
                                }
                        },

                        onDeny = {
                            val db = FirebaseFirestore.getInstance()

                            db.collection("deferralRequests")
                                .document(request.id)
                                .update("status", "denied")
                                .addOnSuccessListener {

                                    CoroutineScope(Dispatchers.IO).launch {
                                        val (inAppON, pushON, _) = getStudentNotificationPrefs(request.userId)

                                        if (inAppON) {
                                            NotificationRepository.createNotification(
                                                request.userId,
                                                "Deferral Rejected",
                                                "Your request for ${request.course} was rejected."
                                            )
                                        }

                                        if (pushON) {
                                            NotificationHelper.sendNotification(
                                                userId = request.userId,
                                                title = "Deferral Rejected",
                                                message = "Your request for ${request.course} was rejected.",
                                                type = "DEFERRAL_REJECTED"
                                            )
                                        }
                                    }
                                }
                        }
                    )
                }
            }

            item {
                Text("Accepted (Awaiting Booking)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }

            if (acceptedRequests.isEmpty()) {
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

            item {
                Text("Scheduled & Booked Exams", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }

            if (scheduledExams.isEmpty()) {
                item { Text("No exams booked yet.", color = Color.Gray) }
            } else {
                items(scheduledExams) { request ->
                    DeferralRequestItem(
                        request = request,
                        showStudent = true
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun FacultyDashboardPreview() {
    AppTheme {
        FacultyDashboard(
            user = UserProfile(
                uid = "prof123",
                email = "prof@university.edu",
                firstName = "Dr. Jane",
                lastName = "Smith",
                role = "faculty"
            ),
            onNavigateToNotifications = {}
        )
    }
}