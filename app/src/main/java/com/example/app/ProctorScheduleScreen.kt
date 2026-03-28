package com.example.app

import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.app.ui.theme.AppTheme
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProctorScheduleScreen(user: UserProfile) {
    var availabilityList by remember { mutableStateOf<List<ProctorAvailability>>(emptyList()) }
    var assignedRooms by remember { mutableStateOf<List<RoomInfo>>(emptyList()) }
    var currentMonth by remember { mutableStateOf(Calendar.getInstance()) }
    var selectedDate by remember { mutableStateOf(Calendar.getInstance()) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val isPreview = LocalInspectionMode.current

    // Load availability and assigned rooms from Firebase
    LaunchedEffect(user.uid) {
        if (!isPreview) {
            val db = FirebaseFirestore.getInstance()
            
            // Availability
            db.collection("users")
                .document(user.uid)
                .collection("availability")
                .addSnapshotListener { snapshot, _ ->
                    availabilityList = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(ProctorAvailability::class.java)?.copy(id = doc.id)
                    } ?: emptyList()
                }

            // Assigned Rooms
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
        } else {
            val dateStr = DateUtils.formatDateForComparison(selectedDate.timeInMillis)
            availabilityList = listOf(
                ProctorAvailability(id = "1", date = dateStr, startTime = "09:00", endTime = "12:00")
            )
        }
    }

    val scheduledDates = remember(availabilityList) {
        availabilityList.map { it.date }.toSet()
    }

    val selectedDateString = DateUtils.formatDateForComparison(selectedDate.timeInMillis)
    val availabilityForDay = availabilityList.filter { it.date == selectedDateString }
    val assignedForDay = assignedRooms.filter { it.date == selectedDateString }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Set Availability") },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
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
            Column {
                Text(
                    text = "Schedule",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Add your Supervising Availability",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            // Integrated Calendar View
            CalendarView(
                currentMonth = currentMonth,
                selectedDate = selectedDate,
                onDateSelected = { selectedDate = it },
                onMonthChanged = { currentMonth = it },
                scheduledDates = scheduledDates
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.AccessTime,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Your Day for ${DateUtils.formatDateShort(selectedDate.timeInMillis)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // AVAILABILITY + ASSIGNMENT LIST
            if (availabilityForDay.isEmpty() && assignedForDay.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.EventBusy,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No sessions or availability for this day.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.outline,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(assignedForDay) { room ->
                        AssignedRoomCard(room)
                    }
                    items(availabilityForDay) { availability ->
                        // Check if this availability slot overlaps with any assigned room
                        val isOverlappingAssignment = assignedForDay.any { room ->
                            DateUtils.isOverlapping(
                                proctorStart = availability.startTime,
                                proctorEnd = availability.endTime,
                                roomStart = room.startTime,
                                roomEnd = room.endTime
                            )
                        }
                        
                        AvailabilityCard(
                            availability = availability, 
                            isBooked = isOverlappingAssignment,
                            onRemove = {
                                FirebaseFirestore.getInstance()
                                    .collection("users")
                                    .document(user.uid)
                                    .collection("availability")
                                    .document(availability.id)
                                    .delete()
                            }
                        )
                    }
                }
            }
        }
    }

    // UNIFIED AVAILABILITY DIALOG (SINGLE + BULK)
    if (showCreateDialog) {
        var isBulk by remember { mutableStateOf(false) }
        var startDate by remember { mutableStateOf(selectedDate.timeInMillis) }
        var endDate by remember { mutableStateOf(selectedDate.timeInMillis) }
        var startTime by remember { mutableStateOf("") }
        var endTime by remember { mutableStateOf("") }
        
        var showStartDatePicker by remember { mutableStateOf(false) }
        var showEndDatePicker by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            confirmButton = {
                Button(
                    onClick = {
                        val db = FirebaseFirestore.getInstance()
                        val collectionRef = db.collection("users").document(user.uid).collection("availability")
                        
                        val availabilityData = hashMapOf(
                            "userId" to user.uid,
                            "userEmail" to user.email,
                            "startTime" to startTime,
                            "endTime" to endTime
                        )

                        if (isBulk) {
                            val dates = DateUtils.getDatesBetween(startDate, endDate)
                            val batch = db.batch()
                            dates.forEach { dateStr ->
                                val docRef = collectionRef.document()
                                batch.set(docRef, availabilityData + ("date" to dateStr))
                            }
                            batch.commit()
                        } else {
                            val dateString = DateUtils.formatDateForComparison(startDate)
                            collectionRef.add(availabilityData + ("date" to dateString))
                        }
                        showCreateDialog = false
                    },
                    enabled = startTime.isNotBlank() && endTime.isNotBlank() && (!isBulk || startDate <= endDate)
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel")
                }
            },
            title = { 
                Text(
                    "Set Availability", 
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold 
                ) 
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    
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
                    } else {
                        Text(
                            text = "Date: ${DateUtils.formatDateShort(startDate)}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start Time") },
                        placeholder = { Text("e.g. 09:00") },
                        leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End Time") },
                        placeholder = { Text("e.g. 17:00") },
                        leadingIcon = { Icon(Icons.Default.Update, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    
                    Text(
                        text = "Enter times in 24h format (HH:mm)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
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

// IMPROVED AVAILABILITY CARD
@Composable
fun AvailabilityCard(
    availability: ProctorAvailability, 
    isBooked: Boolean = false,
    onRemove: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isBooked) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = if (isBooked) Color.Gray else MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (isBooked) Icons.Default.EventAvailable else Icons.Default.HistoryToggleOff,
                            contentDescription = null,
                            tint = if (isBooked) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column {
                    Text(
                        text = "${availability.startTime} - ${availability.endTime}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isBooked) "Availability Booked" else "Proctoring Availability",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onRemove,
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Shift")
            }
        }
    }
}

@Composable
fun AssignedRoomCard(room: RoomInfo) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.AssignmentTurnedIn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "Room ${room.roomNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "ASSIGNED: ${room.startTime} - ${room.endTime}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ProctorScheduleScreenPreview() {
    AppTheme {
        Surface {
            ProctorScheduleScreen(
                user = UserProfile(
                    uid = "proctor123",
                    email = "proctor@example.com",
                    role = "proctor"
                )
            )
        }
    }
}
