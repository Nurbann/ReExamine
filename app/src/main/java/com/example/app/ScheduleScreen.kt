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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.app.ui.theme.AppTheme
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

/**
 * Screen displaying the user's exam schedule with a custom calendar view.
 * For students, it shows their scheduled deferral exams.
 * For faculty, it shows exams they are proctoring/overseeing and all available rooms.
 */
@Composable
fun ScheduleScreen(user: UserProfile) {
    var scheduledRequests by remember { mutableStateOf<List<DeferralRequest>>(emptyList()) }
    var availableRooms by remember { mutableStateOf<List<RoomInfo>>(emptyList()) }
    val isPreview = LocalInspectionMode.current

    // Fetch scheduled exam requests and available rooms from Firestore
    LaunchedEffect(user.uid, user.email, user.role) {
        if (!isPreview) {
            val db = FirebaseFirestore.getInstance()
            
            if (user.role == "faculty") {
                // Faculty: Fetch exams where they are the professor
                db.collection("deferralRequests")
                    .whereEqualTo("professorEmail", user.email)
                    .whereEqualTo("status", "scheduled")
                    .addSnapshotListener { snapshot, _ ->
                        scheduledRequests = snapshot?.documents?.mapNotNull { doc ->
                            doc.toObject(DeferralRequest::class.java)?.copy(id = doc.id)
                        } ?: emptyList()
                    }
                
                // Faculty: Also see all rooms (available for booking or viewing)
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
                // Student: Fetch scheduled exam requests for the specific user
                db.collection("deferralRequests")
                    .whereEqualTo("userId", user.uid)
                    .whereEqualTo("status", "scheduled")
                    .addSnapshotListener { snapshot, _ ->
                        scheduledRequests = snapshot?.documents?.mapNotNull { doc ->
                            doc.toObject(DeferralRequest::class.java)?.copy(id = doc.id)
                        } ?: emptyList()
                    }
            }
        } else {
            // Mock data for previewing the UI
            val today = Calendar.getInstance()
            val day2 = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 2) }
            scheduledRequests = listOf(
                DeferralRequest(
                    course = "CS101",
                    status = "scheduled",
                    scheduledDate = DateUtils.formatDateForComparison(today.timeInMillis),
                    startTime = "09:00",
                    endTime = "11:00",
                    roomNumber = "A101"
                )
            )
            availableRooms = listOf(
                RoomInfo(
                    roomNumber = "B202",
                    date = DateUtils.formatDateForComparison(day2.timeInMillis),
                    startTime = "13:00",
                    endTime = "15:00",
                    capacity = 30
                )
            )
        }
    }

    var currentMonth by remember { mutableStateOf(Calendar.getInstance()) }
    var selectedDate by remember { mutableStateOf(Calendar.getInstance()) }

    // Set of date strings that have scheduled items (exams or rooms) for quick lookup
    val scheduledDates = remember(scheduledRequests, availableRooms) {
        (scheduledRequests.map { it.scheduledDate } + availableRooms.map { it.date }).toSet()
    }

    val selectedDateStr = DateUtils.formatDateForComparison(selectedDate.timeInMillis)
    val sessionsOnSelectedDate = remember(selectedDateStr, scheduledRequests) {
        scheduledRequests.filter { it.scheduledDate == selectedDateStr }
    }
    val roomsOnSelectedDate = remember(selectedDateStr, availableRooms) {
        availableRooms.filter { it.date == selectedDateStr }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "My Schedule",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        // Custom Calendar View with Indicators for scheduled exams or available rooms
        CalendarView(
            currentMonth = currentMonth,
            selectedDate = selectedDate,
            onDateSelected = { selectedDate = it },
            onMonthChanged = { currentMonth = it },
            scheduledDates = scheduledDates
        )

        // Title for the sessions list below the calendar
        Text(
            text = "Sessions for ${DateUtils.formatDateShort(selectedDate.timeInMillis)}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        // Display sessions and/or available rooms
        if (sessionsOnSelectedDate.isEmpty() && roomsOnSelectedDate.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No sessions or available rooms for this day.",
                    color = Color.Gray,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (sessionsOnSelectedDate.isNotEmpty()) {
                    item {
                        Text(
                            "Scheduled Exams",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(sessionsOnSelectedDate) { request ->
                        ScheduledSessionItem(request)
                    }
                }
                
                if (roomsOnSelectedDate.isNotEmpty()) {
                    item {
                        if (sessionsOnSelectedDate.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        }
                        Text(
                            "Available Rooms",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    items(roomsOnSelectedDate) { room ->
                        RoomItem(room)
                    }
                }
            }
        }
    }
}

/**
 * A custom calendar component that displays a grid of days for a month.
 * Scheduled exam dates are marked with a small primary-colored dot.
 */
@Composable
fun CalendarView(
    currentMonth: Calendar,
    selectedDate: Calendar,
    onDateSelected: (Calendar) -> Unit,
    onMonthChanged: (Calendar) -> Unit,
    scheduledDates: Set<String>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), MaterialTheme.shapes.medium)
            .padding(12.dp)
    ) {
        // Month navigation header (Previous Month, Month Name, Next Month)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val monthYearFormatter = java.text.SimpleDateFormat("MMMM yyyy", Locale.getDefault())
            Text(
                text = monthYearFormatter.format(currentMonth.time),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row {
                IconButton(onClick = {
                    val newMonth = currentMonth.clone() as Calendar
                    newMonth.add(Calendar.MONTH, -1)
                    onMonthChanged(newMonth)
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Month")
                }
                IconButton(onClick = {
                    val newMonth = currentMonth.clone() as Calendar
                    newMonth.add(Calendar.MONTH, 1)
                    onMonthChanged(newMonth)
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Month")
                }
            }
        }

        // Days of week row (Sun, Mon, Tue, etc.)
        Row(modifier = Modifier.fillMaxWidth()) {
            val days = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
            days.forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Grid of days in the month
        val daysInMonth = currentMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        val monthCopy = currentMonth.clone() as Calendar
        monthCopy.set(Calendar.DAY_OF_MONTH, 1)
        val firstDayOfMonth = monthCopy.get(Calendar.DAY_OF_WEEK) - 1
        
        val totalCells = 42 // Standard 6x7 grid for most months
        
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.height(240.dp),
            userScrollEnabled = false
        ) {
            items(totalCells) { index ->
                val day = index - firstDayOfMonth + 1
                if (day in 1..daysInMonth) {
                    val date = (currentMonth.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day) }
                    val dateStr = DateUtils.formatDateForComparison(date.timeInMillis)
                    val isScheduled = scheduledDates.contains(dateStr)
                    val isSelected = selectedDate.get(Calendar.YEAR) == date.get(Calendar.YEAR) &&
                                     selectedDate.get(Calendar.DAY_OF_YEAR) == date.get(Calendar.DAY_OF_YEAR)

                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .padding(2.dp)
                            .background(
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { onDateSelected(date) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = day.toString(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (isScheduled) FontWeight.Bold else FontWeight.Normal
                            )
                            // Indicator dot for scheduled exams
                            if (isScheduled) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .background(
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.aspectRatio(1f))
                }
            }
        }
    }
}

/**
 * Reusable card item representing a single scheduled exam session.
 */
@Composable
fun ScheduledSessionItem(request: DeferralRequest) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = request.course,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.extraSmall
                ) {
                    Text(
                        text = "Scheduled",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Room: ${request.roomNumber}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "${request.startTime} - ${request.endTime}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * Reusable card item representing an available exam room.
 */
@Composable
fun RoomItem(room: RoomInfo) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "Room: ${room.roomNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.extraSmall
                ) {
                    Text(
                        text = "Available",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Capacity: ${room.capacity}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.width(16.dp))
                Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${room.startTime} - ${room.endTime}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ScheduleScreenPreview() {
    AppTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            ScheduleScreen(user = UserProfile(uid = "student_123", role = "student"))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun FacultyScheduleScreenPreview() {
    AppTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            ScheduleScreen(user = UserProfile(uid = "faculty_123", email = "prof@test.com", role = "faculty"))
        }
    }
}
