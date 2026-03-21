package com.example.app

import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScheduleScreen() {

    var selectedDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var sessions by remember { mutableStateOf<List<RoomInfo>>(emptyList()) }

    // Load from Firebase
    LaunchedEffect(Unit) {
        FirebaseFirestore.getInstance()
            .collection("rooms")
            .addSnapshotListener { snapshot, _ ->
                sessions = snapshot?.documents?.mapNotNull { doc ->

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

    val selectedDateString = formatDateForComparison(selectedDate)

    val sessionsForDay = sessions.filter {
        it.date == selectedDateString
    }

    // MAIN LAYOUT
    Box(modifier = Modifier.fillMaxSize()) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {

            // HEADER
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Schedule", style = MaterialTheme.typography.headlineMedium)

                IconButton(onClick = { showDatePicker = true }) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // DATE NAVIGATION
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedDate -= 86400000 }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }

                Text(
                    text = formatDate(selectedDate),
                    style = MaterialTheme.typography.titleLarge
                )

                IconButton(onClick = { selectedDate += 86400000 }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Sessions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            // SESSION LIST
            if (sessionsForDay.isEmpty()) {
                Text("No sessions for this day.", color = Color.Gray)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(sessionsForDay) { session ->
                        SessionCard(session)
                    }
                }
            }
        }

        // FLOATING BUTTON (CORRECT POSITION)
        FloatingActionButton(
            onClick = { showCreateDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Session")
        }
    }

    // CREATE SESSION DIALOG
    if (showCreateDialog) {

        var room by remember { mutableStateOf("") }
        var startTime by remember { mutableStateOf("") }
        var endTime by remember { mutableStateOf("") }
        var capacity by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            confirmButton = {
                TextButton(onClick = {

                    val dateString = formatDateForComparison(selectedDate)

                    val newSession = hashMapOf(
                        "roomNumber" to room,
                        "date" to dateString,
                        "startTime" to startTime,
                        "endTime" to endTime,
                        "capacity" to (capacity.toIntOrNull() ?: 0),
                        "assignedProctorId" to "",
                        "studentCount" to 0
                    )

                    FirebaseFirestore.getInstance()
                        .collection("rooms")
                        .add(newSession)

                    showCreateDialog = false

                }) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel")
                }
            },
            title = { Text("Create Session") },
            text = {
                Column {

                    Text("Date: ${formatDate(selectedDate)}")

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = room,
                        onValueChange = { room = it },
                        label = { Text("Room Number") }
                    )

                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start Time") }
                    )

                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End Time") }
                    )

                    OutlinedTextField(
                        value = capacity,
                        onValueChange = { capacity = it },
                        label = { Text("Capacity") }
                    )
                }
            }
        )
    }

    // DATE PICKER
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val selectedMillis = datePickerState.selectedDateMillis
                    if (selectedMillis != null) {
                        selectedDate = selectedMillis
                    }
                    showDatePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

// SESSION CARD
@Composable
fun SessionCard(session: RoomInfo) {

    ElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            Text(
                text = "Room ${session.roomNumber}",
                fontWeight = FontWeight.Bold
            )

            Text("Date: ${session.date}")
            Text("Time: ${session.startTime} - ${session.endTime}")
            Text("Capacity: ${session.capacity}")

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Scheduled",
                color = Color(0xFF4CAF50),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// DATE FORMATTERS
fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(timestamp))
}

fun formatDateForComparison(timestamp: Long): String {
    val sdf = SimpleDateFormat("MM/dd/yyyy", Locale.getDefault())
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(timestamp))
}