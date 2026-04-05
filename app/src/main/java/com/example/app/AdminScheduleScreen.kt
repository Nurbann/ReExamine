package com.example.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.app.ui.theme.AppTheme
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

/**
 * Admin screen to view and manage exam sessions across all rooms.
 * Features an integrated calendar with session indicators.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScheduleScreen() {
    var sessions by remember { mutableStateOf<List<RoomInfo>>(emptyList()) }
    var currentMonth by remember { mutableStateOf(Calendar.getInstance()) }
    var selectedDate by remember { mutableStateOf(Calendar.getInstance()) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showAssignProctorDialog by remember { mutableStateOf<RoomInfo?>(null) }
    var showManageAllowedDates by remember { mutableStateOf(false) }
    
    // Track global availability for all sessions to show "No Proctors" warning
    var allProctorAvailability by remember { mutableStateOf<List<ProctorAvailability>>(emptyList()) }
    var proctorEmails by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var allowedDates by remember { mutableStateOf<List<String>>(emptyList()) }

    val isPreview = LocalInspectionMode.current

    LaunchedEffect(Unit) {
        if (!isPreview) {
            val db = FirebaseFirestore.getInstance()
            
            // Listen for rooms
            db.collection("rooms")
                .addSnapshotListener { snapshot, _ ->
                    sessions = snapshot?.documents?.mapNotNull { doc ->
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
                
            // Listen for ALL proctor availability
            db.collectionGroup("availability")
                .addSnapshotListener { snapshot, _ ->
                    allProctorAvailability = snapshot?.documents?.mapNotNull { doc ->
                        val availability = doc.toObject(ProctorAvailability::class.java)
                        // If userId is missing in the document, infer it from the path: users/{userId}/availability/{docId}
                        val userIdFromPath = doc.reference.parent.parent?.id
                        availability?.copy(
                            id = doc.id,
                            userId = availability.userId.ifEmpty { userIdFromPath ?: "" }
                        )
                    } ?: emptyList()
                }

            // Listen for users to map UID to Email (live updates)
            db.collection("users").whereEqualTo("role", "proctor")
                .addSnapshotListener { userSnapshot, _ ->
                    proctorEmails = userSnapshot?.documents?.associate { doc ->
                        doc.id to (doc.getString("email") ?: "Unknown")
                    } ?: emptyMap()
                }

            // Listen for allowed dates config
            db.collection("config").document("schedule_settings")
                .addSnapshotListener { snapshot, _ ->
                    allowedDates = (snapshot?.get("allowedDates") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                }
        } else {
            val dateStr = DateUtils.formatDateForComparison(selectedDate.timeInMillis)
            sessions = listOf(
                RoomInfo(id = "1", roomNumber = "A101", date = dateStr, startTime = "09:00", endTime = "11:00", capacity = 50),
                RoomInfo(id = "2", roomNumber = "B202", date = dateStr, startTime = "13:00", endTime = "15:00", capacity = 30)
            )
            allProctorAvailability = listOf(
                ProctorAvailability(userId = "p1", userEmail = "proctor1@test.com", date = dateStr, startTime = "08:00", endTime = "12:00"),
                ProctorAvailability(userId = "p2", userEmail = "proctor2@test.com", date = dateStr, startTime = "12:00", endTime = "16:00")
            )
            proctorEmails = mapOf("p1" to "proctor1@test.com", "p2" to "proctor2@test.com")
            allowedDates = listOf(dateStr)
        }
    }

    val scheduledDates = remember(sessions) {
        sessions.map { it.date }.toSet()
    }

    val selectedDateString = DateUtils.formatDateForComparison(selectedDate.timeInMillis)
    val sessionsForDay = sessions.filter { it.date == selectedDateString }
    val proctorsForDay = allProctorAvailability.filter { it.date == selectedDateString }
    val isDateAllowed = allowedDates.isEmpty() || allowedDates.contains(selectedDateString)

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Create Session") },
                containerColor = if (isDateAllowed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (isDateAllowed) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                expanded = isDateAllowed
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Schedule",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Manage global exam sessions",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                
                Button(
                    onClick = { showManageAllowedDates = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.EditCalendar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Set Available\nDates", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Integrated Calendar View
            CalendarView(
                currentMonth = currentMonth,
                selectedDate = selectedDate,
                onDateSelected = { selectedDate = it },
                onMonthChanged = { currentMonth = it },
                scheduledDates = scheduledDates
            )

            if (!isDateAllowed && allowedDates.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "New rooms cannot be created on this date.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            // COMBINED LIST FOR SESSIONS AND PROCTORS
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                // Section: Sessions
                item {
                    val dayFormat = java.text.SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                        Icon(
                            Icons.Default.AccessTime,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sessions for ${dayFormat.format(selectedDate.time)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (sessionsForDay.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.EventBusy,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No sessions found for this day.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                } else {
                    items(sessionsForDay) { session ->
                        val hasAvailableProctors = allProctorAvailability.any { proctor ->
                            proctor.date == session.date && DateUtils.isOverlapping(
                                proctorStart = proctor.startTime,
                                proctorEnd = proctor.endTime,
                                roomStart = session.startTime,
                                roomEnd = session.endTime
                            )
                        }

                        AdminSessionCard(
                            session = session,
                            proctorEmails = proctorEmails,
                            hasAvailableProctors = hasAvailableProctors,
                            onRemove = {
                                 if (!isPreview) {
                                     FirebaseFirestore.getInstance()
                                        .collection("rooms")
                                        .document(session.id)
                                        .delete()
                                 }
                            },
                            onAssignProctor = { showAssignProctorDialog = session }
                        )
                    }
                }

                // Section: Available Proctors
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.People,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Available Proctors",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (proctorsForDay.isEmpty()) {
                    item {
                        Text(
                            text = "No proctors have set availability for this day.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                } else {
                    items(proctorsForDay) { proctor ->
                        val email = proctorEmails[proctor.userId] ?: proctor.userEmail.ifEmpty { "Unknown" }
                        ProctorAvailabilityCard(proctor, email)
                    }
                }
            }
        }
    }

    if (showManageAllowedDates) {
        ManageAllowedDatesDialog(
            allowedDates = allowedDates,
            onDismiss = { showManageAllowedDates = false },
            onUpdate = { newList ->
                if (!isPreview) {
                    FirebaseFirestore.getInstance()
                        .collection("config")
                        .document("schedule_settings")
                        .set(mapOf("allowedDates" to newList))
                }
                showManageAllowedDates = false
            }
        )
    }

    val activeRoom = showAssignProctorDialog?.let { current ->
        sessions.find { it.id == current.id } ?: current
    }
    if (activeRoom != null) {
        AssignProctorDialog(
            room = activeRoom,
            proctorEmails = proctorEmails,
            allProctorAvailability = allProctorAvailability,
            onDismiss = { showAssignProctorDialog = null }
        )
    }

    // CREATE SESSION DIALOG
    if (showCreateDialog) {
        var isBulk by remember { mutableStateOf(false) }
        var startDate by remember { mutableLongStateOf(selectedDate.timeInMillis) }
        var endDate by remember { mutableLongStateOf(selectedDate.timeInMillis) }
        var room by remember { mutableStateOf("") }
        var startTime by remember { mutableStateOf("") }
        var endTime by remember { mutableStateOf("") }
        var capacity by remember { mutableStateOf("") }

        var showStartDatePicker by remember { mutableStateOf(false) }
        var showEndDatePicker by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            confirmButton = {
                val db = if (!isPreview) FirebaseFirestore.getInstance() else null
                val collectionRef = db?.collection("rooms")
                
                Button(
                    onClick = {
                        if (!isPreview) {
                            if (isBulk) {
                                val dates = DateUtils.getDatesBetween(startDate, endDate)
                                val batch = db!!.batch()
                                dates.forEach { dateStr ->
                                    // Check if date is allowed
                                    if (allowedDates.isEmpty() || allowedDates.contains(dateStr)) {
                                        val docRef = collectionRef!!.document()
                                        batch.set(docRef, hashMapOf(
                                            "roomNumber" to room,
                                            "date" to dateStr,
                                            "startTime" to startTime,
                                            "endTime" to endTime,
                                            "capacity" to (capacity.toIntOrNull() ?: 0),
                                            "assignedProctorIds" to emptyList<String>(),
                                            "studentCount" to 0
                                        ))
                                    }
                                }
                                batch.commit()
                            } else {
                                val dateString = DateUtils.formatDateForComparison(startDate)
                                if (allowedDates.isEmpty() || allowedDates.contains(dateString)) {
                                    collectionRef!!.add(hashMapOf(
                                        "roomNumber" to room,
                                        "date" to dateString,
                                        "startTime" to startTime,
                                        "endTime" to endTime,
                                        "capacity" to (capacity.toIntOrNull() ?: 0),
                                        "assignedProctorIds" to emptyList<String>(),
                                        "studentCount" to 0
                                    ))
                                }
                            }
                        }
                        showCreateDialog = false
                    },
                    enabled = room.isNotBlank() && startTime.isNotBlank() && endTime.isNotBlank() && (!isBulk || startDate <= endDate) && (isBulk || isDateAllowed)
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            },
            title = { Text("Create Exam Session", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    
                    if (!isDateAllowed && !isBulk) {
                        Text(
                            "This date is not in the allowed list for new sessions.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isBulk, onCheckedChange = { isBulk = it })
                        Text("Apply to multiple days", style = MaterialTheme.typography.bodyMedium)
                    }

                    if (isBulk) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showStartDatePicker = true }, modifier = Modifier.weight(1f)) {
                                Column {
                                    Text("Start Date", style = MaterialTheme.typography.labelSmall)
                                    Text(DateUtils.formatDateForComparison(startDate))
                                }
                            }
                            OutlinedButton(onClick = { showEndDatePicker = true }, modifier = Modifier.weight(1f)) {
                                Column {
                                    Text("End Date", style = MaterialTheme.typography.labelSmall)
                                    Text(DateUtils.formatDateForComparison(endDate))
                                }
                            }
                        }
                        Text("Note: Sessions will only be created on allowed dates within this range.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    } else {
                        val dayFormat = java.text.SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                        Text("Date: ${dayFormat.format(Date(startDate))}", fontWeight = FontWeight.Medium)
                    }

                    OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Room Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start Time") }, placeholder = { Text("HH:mm") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End Time") }, placeholder = { Text("HH:mm") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text("Capacity") }, modifier = Modifier.fillMaxWidth())
                }
            }
        )

        if (showStartDatePicker) {
            val state = rememberDatePickerState(initialSelectedDateMillis = startDate)
            DatePickerDialog(
                onDismissRequest = { showStartDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { startDate = it }
                        showStartDatePicker = false
                    }) { Text("OK") }
                }
            ) { DatePicker(state = state) }
        }

        if (showEndDatePicker) {
            val state = rememberDatePickerState(initialSelectedDateMillis = endDate)
            DatePickerDialog(
                onDismissRequest = { showEndDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { endDate = it }
                        showEndDatePicker = false
                    }) { Text("OK") }
                }
            ) { DatePicker(state = state) }
        }
    }
}

/**
 * Dialog to manage the list of dates where rooms can be created.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageAllowedDatesDialog(
    allowedDates: List<String>,
    onDismiss: () -> Unit,
    onUpdate: (List<String>) -> Unit
) {
    var dates by remember { mutableStateOf(allowedDates) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Allowed Dates") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Only on these dates can new rooms be created. If empty, all dates are allowed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                
                Button(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add Allowed Date")
                }

                LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                    items(dates) { date ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(date)
                            IconButton(onClick = { dates = dates - date }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onUpdate(dates) }) { Text("Save Changes") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        val dateStr = DateUtils.formatDateForComparison(it)
                        if (!dates.contains(dateStr)) {
                            dates = dates + dateStr
                        }
                    }
                    showDatePicker = false
                }) { Text("OK") }
            }
        ) { DatePicker(state = state) }
    }
}

/**
 * Dialog to assign multiple available proctors to a room.
 */
@Composable
fun AssignProctorDialog(
    room: RoomInfo, 
    proctorEmails: Map<String, String>,
    allProctorAvailability: List<ProctorAvailability>,
    onDismiss: () -> Unit
) {
    val isPreview = LocalInspectionMode.current
    val availableProctors = remember(room.id, allProctorAvailability) {
        allProctorAvailability.filter { proctor ->
            proctor.date == room.date && DateUtils.isOverlapping(
                proctorStart = proctor.startTime,
                proctorEnd = proctor.endTime,
                roomStart = room.startTime,
                roomEnd = room.endTime
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign Proctors - Room ${room.roomNumber}") },
        text = {
            if (availableProctors.isEmpty()) {
                Text("No proctors available for ${room.date} during ${room.startTime}-${room.endTime}.", modifier = Modifier.padding(vertical = 16.dp))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(availableProctors) { proctor ->
                        val isAssigned = room.assignedProctorIds.contains(proctor.userId)
                        val email = proctorEmails[proctor.userId] ?: proctor.userEmail.ifEmpty { "Unknown" }
                        
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (!isPreview) {
                                    val db = FirebaseFirestore.getInstance()
                                    val newlyAssigned = !isAssigned
                                    val newIds = if (isAssigned) {
                                        room.assignedProctorIds.filter { it != proctor.userId }
                                    } else {
                                        room.assignedProctorIds + proctor.userId
                                    }
                                    db.collection("rooms").document(room.id).update("assignedProctorIds", newIds)
                                        .addOnSuccessListener {
                                            if (newlyAssigned) {
                                                // ✅ Integrated Notification (respects settings)
                                                NotificationRepository.sendNotification(
                                                    userId = proctor.userId,
                                                    title = "New Room Assignment",
                                                    message = "You have been assigned to Room ${room.roomNumber} on ${room.date} at ${room.startTime}.",
                                                    type = "ASSIGNMENT_NEW"
                                                )
                                            }
                                        }
                                }
                            }.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = isAssigned, onCheckedChange = null)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(email, fontWeight = FontWeight.Bold)
                                Text("${proctor.startTime} - ${proctor.endTime}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

/**
 * Styled card for admin sessions.
 */
@Composable
fun AdminSessionCard(
    session: RoomInfo, 
    proctorEmails: Map<String, String>,
    hasAvailableProctors: Boolean = true,
    onRemove: () -> Unit, 
    onAssignProctor: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.MeetingRoom,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column {
                    Text(
                        text = "Room ${session.roomNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${session.startTime} - ${session.endTime} (Cap: ${session.capacity})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    if (session.assignedProctorIds.isEmpty()) {
                        if (hasAvailableProctors) {
                            Text(
                                text = "No proctors assigned",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "No proctors available",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    } else {
                        val text = if (session.assignedProctorIds.size == 1) {
                            val assignedId = session.assignedProctorIds.first()
                            "Assigned: ${proctorEmails[assignedId] ?: "Unknown Proctor"}"
                        } else {
                            "${session.assignedProctorIds.size} Proctors assigned"
                        }
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF4CAF50),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row {
                IconButton(onClick = onAssignProctor) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Assign Proctor", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(
                    onClick = onRemove,
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Session")
                }
            }
        }
    }
}

/**
 * Simple card to display proctor availability to admins.
 */
@Composable
fun ProctorAvailabilityCard(
    availability: ProctorAvailability,
    email: String
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column {
                Text(
                    text = email,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Available: ${availability.startTime} - ${availability.endTime}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AdminScheduleScreenPreview() {
    AppTheme {
        AdminScheduleScreen()
    }
}
