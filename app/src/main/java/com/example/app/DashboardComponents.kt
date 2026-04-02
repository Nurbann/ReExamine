package com.example.app

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore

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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.reexamine_logo_updated_nobackground),
                contentDescription = "App Logo",
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            )
        }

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
    val context = LocalContext.current
    
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = request.course.ifEmpty { "General Request" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                
                val statusColor = when(request.status.lowercase()) {
                    "scheduled" -> Color(0xFF2196F3)
                    "accepted" -> Color(0xFF4CAF50)
                    "pending" -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.error
                }
                Text(text = request.status.uppercase(), style = MaterialTheme.typography.labelLarge, color = statusColor, fontWeight = FontWeight.Bold)
            }
            if (showStudent) {
                val studentName = "${request.firstName} ${request.lastName}".trim()
                val displayName = studentName.ifEmpty { "Unknown Student" }
                val studentIdDisplay = if (request.studentId.isNotEmpty()) " (ID: ${request.studentId})" else ""
                
                Text(
                    text = "Student: $displayName$studentIdDisplay",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
            if (request.requestedDate.isNotEmpty()) {
                Text("Requested Date: ${request.requestedDate}", style = MaterialTheme.typography.bodySmall)
            }
            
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
            
            if (request.fileUrl != null && request.fileUrl.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(request.fileUrl))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(text = "View Evidence: ${request.fileName ?: "Document"}", style = MaterialTheme.typography.labelMedium)
                }
            } else if (request.fileName != null) {
                Text(text = "Attached Doc: ${request.fileName} (No Link)", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            }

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
    onBook: (roomId: String, roomNumber: String, scheduledDate: String, startTime: String, endTime: String, examFileName: String, examFileUri: Uri?) -> Unit
) {
    val context = LocalContext.current
    var selectedRoomInfo by remember { mutableStateOf<RoomInfo?>(null) }
    var startTime by remember { mutableStateOf("") }
    var endTime by remember { mutableStateOf("") }
    var examFileName by remember { mutableStateOf("") }
    var examFileUri by remember { mutableStateOf<Uri?>(null) }
    var isUploading by remember { mutableStateOf(false) }

    val selectableRooms = rooms.filter { it.capacity > 0 }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            examFileUri = it
            isUploading = true
            val cursor = context.contentResolver.query(it, null, null, null, null)
            cursor?.use { c ->
                val nameIndex = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1 && c.moveToFirst()) {
                    examFileName = c.getString(nameIndex)
                }
            }
            if (examFileName.isEmpty()) {
                examFileName = it.path?.substringAfterLast('/') ?: "file"
            }
            isUploading = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Book Exam Room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val studentName = "${request.firstName} ${request.lastName}".trim().ifEmpty { "Unknown Student" }
                Text("Booking for ${request.course} (Student: $studentName)", style = MaterialTheme.typography.bodySmall)
                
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
                    onClick = { launcher.launch("*/*") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                    } else {
                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (examFileName.isEmpty()) "Upload File (Optional)" else "File Uploaded")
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
                        onBook(room.id, room.roomNumber, room.date, startTime, endTime, examFileName, examFileUri)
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
 * Reverts capacity display to a single number (total capacity) for Admins and Proctors.
 */
@Composable
fun RoomItem(
    room: RoomInfo,
    onRemove: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.MeetingRoom,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column {
                    Text(
                        text = "Room ${room.roomNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${room.date} | ${room.startTime} - ${room.endTime}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Groups, null, modifier = Modifier.size(14.dp), tint = Color.Gray)
                            Spacer(Modifier.width(4.dp))
                            // REVERTED: Show only total capacity for Admin/Proctor dashboards
                            Text("Capacity: ${room.capacity}", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        }
                        
                        if (room.assignedProctorIds.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Person, null, modifier = Modifier.size(14.dp), tint = Color.Gray)
                                Spacer(Modifier.width(4.dp))
                                Text("${room.assignedProctorIds.size} Proctors", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                            }
                        }
                    }
                }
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
 * Dialog for admins to set up a new exam room.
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
 * Dialog for admins to view exams uploaded for a specific room.
 */
@Composable
fun RoomExamsDialog(room: RoomInfo, onDismiss: () -> Unit) {
    var exams by remember { mutableStateOf<List<DeferralRequest>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val context = LocalContext.current

    LaunchedEffect(room.roomNumber) {
        FirebaseFirestore.getInstance().collection("deferralRequests")
            .whereEqualTo("roomNumber", room.roomNumber)
            .whereEqualTo("status", "scheduled")
            .get()
            .addOnSuccessListener { snapshot ->
                exams = snapshot.documents.mapNotNull { it.toObject(DeferralRequest::class.java)?.copy(id = it.id) }
                    .filter { it.examFileName.isNotEmpty() }
                isLoading = false
            }
            .addOnFailureListener {
                isLoading = false
            }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Exams for Room ${room.roomNumber}") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (isLoading) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (exams.isEmpty()) {
                    Text("No exams uploaded for this room yet.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                        items(exams) { exam ->
                            ListItem(
                                headlineContent = { Text(exam.course, fontWeight = FontWeight.Bold) },
                                supportingContent = { 
                                    val name = "${exam.firstName} ${exam.lastName}".trim()
                                    Column {
                                        Text("Student: ${name.ifEmpty { "Unknown" }}")
                                        if (!exam.examFileUrl.isNullOrEmpty()) {
                                            Text(
                                                text = "File: ${exam.examFileName}",
                                                color = MaterialTheme.colorScheme.primary,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    textDecoration = TextDecoration.Underline
                                                ),
                                                modifier = Modifier.clickable {
                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(exam.examFileUrl))
                                                    context.startActivity(intent)
                                                }
                                            )
                                        } else {
                                            Text("File: ${exam.examFileName}")
                                        }
                                    }
                                },
                                leadingContent = { Icon(Icons.Default.Description, null) }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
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
