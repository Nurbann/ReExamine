package com.example.app

import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.app.ui.theme.AppTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.example.app.utils.NotificationHelper
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeferralForm(onNavigateBack: () -> Unit) {

    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // 🔥 STATE
    var courseClass by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("") }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var studentId by remember { mutableStateOf("") }
    var professorEmail by remember { mutableStateOf("") }
    var requestedDate by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var uploadedFileName by remember { mutableStateOf<String?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }

    var submitted by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var showRoomPicker by remember { mutableStateOf(false) }
    var availableRooms by remember { mutableStateOf<List<RoomInfo>>(emptyList()) }

    // 🔄 Fetch user profile and available rooms
    LaunchedEffect(Unit) {
        val user = FirebaseAuth.getInstance().currentUser ?: return@LaunchedEffect
        val db = FirebaseFirestore.getInstance()
        
        // Fetch user info
        db.collection("users").document(user.uid)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val profileId = doc.getString("studentId") ?: ""
                    if (profileId.isNotEmpty()) {
                        studentId = profileId
                    }
                    firstName = doc.getString("firstName") ?: ""
                    lastName = doc.getString("lastName") ?: ""
                }
            }

        // Fetch available rooms - Using manual mapping to avoid common Firebase Int/Long deserialization crashes
        db.collection("rooms")
            .get()
            .addOnSuccessListener { snapshot ->
                availableRooms = snapshot.documents.mapNotNull { doc ->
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
                }.filter { it.studentCount < it.capacity }
                 .sortedBy { it.date }
            }
    }

    // 📂 File picker
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedUri = uri
        uri?.let {
            val cursor = context.contentResolver.query(it, null, null, null, null)
            cursor?.use { c ->
                val nameIndex = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1 && c.moveToFirst()) {
                    uploadedFileName = c.getString(nameIndex)
                }
            }
            if (uploadedFileName == null) {
                uploadedFileName = it.path?.substringAfterLast('/')
            }
        }
    }

    // 📅 Room Picker Dialog
    if (showRoomPicker) {
        AlertDialog(
            onDismissRequest = { showRoomPicker = false },
            title = { Text("Select Available Exam Session", fontWeight = FontWeight.Bold) },
            text = {
                if (availableRooms.isEmpty()) {
                    Text("No available exam sessions found at this time.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                        items(availableRooms) { room ->
                            ListItem(
                                headlineContent = { Text("Room ${room.roomNumber}", fontWeight = FontWeight.Bold) },
                                supportingContent = {
                                    Text("${room.date} | ${room.startTime} - ${room.endTime}")
                                },
                                trailingContent = {
                                    val slotsLeft = room.capacity - room.studentCount
                                    Text("$slotsLeft slots", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                },
                                modifier = Modifier.clickable {
                                    requestedDate = "${room.date} (${room.startTime}-${room.endTime}) - Room ${room.roomNumber}"
                                    showRoomPicker = false
                                }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRoomPicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Exam Deferral Request", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        if (!submitted) {
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        "Fill out the details below to request a deferral for your exam.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // --- Student Information Section ---
                    FormSection(title = "Student Information", icon = Icons.Default.Person) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = firstName,
                                onValueChange = { firstName = it },
                                label = { Text("First Name") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = lastName,
                                onValueChange = { lastName = it },
                                label = { Text("Last Name") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = studentId,
                            onValueChange = { studentId = it },
                            label = { Text("Student ID") },
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                            singleLine = true
                        )
                    }

                    // --- Course Information Section ---
                    FormSection(title = "Course Information", icon = Icons.Default.School) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = courseClass,
                                onValueChange = { courseClass = it },
                                label = { Text("Class") },
                                placeholder = { Text("e.g. CMPT395") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = section,
                                onValueChange = { section = it },
                                label = { Text("Section") },
                                placeholder = { Text("e.g. AS02") },
                                modifier = Modifier.weight(0.6f),
                                singleLine = true
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = professorEmail,
                            onValueChange = { professorEmail = it },
                            label = { Text("Professor's Email") },
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                            singleLine = true
                        )
                    }

                    // --- Request Details Section ---
                    FormSection(title = "Request Details", icon = Icons.Default.Description) {
                        OutlinedButton(
                            onClick = { showRoomPicker = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (requestedDate.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Icon(if (requestedDate.isNotBlank()) Icons.Default.EventAvailable else Icons.Default.AccessTime, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (requestedDate.isBlank()) "Select Preferred Exam Session" else requestedDate,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text("Reason for Deferral") },
                            placeholder = { Text("Provide a brief explanation...") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            maxLines = 5
                        )
                    }

                    // --- Supporting Documents Section ---
                    FormSection(title = "Supporting Documents", icon = Icons.Default.AttachFile) {
                        OutlinedButton(
                            onClick = { launcher.launch("*/*") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (uploadedFileName != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Icon(if (uploadedFileName != null) Icons.Default.Check else Icons.Default.FileUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(uploadedFileName ?: "Upload Medical Note / Evidence")
                        }
                    }

                    // 🚀 SUBMIT BUTTON
                    Button(
                        onClick = {
                            val user = FirebaseAuth.getInstance().currentUser ?: return@Button
                            val db = FirebaseFirestore.getInstance()
                            val storage = FirebaseStorage.getInstance()

                            isSubmitting = true

                            fun saveRequest(fileUrl: String? = null) {
                                val request = hashMapOf(
                                    "userId" to user.uid,
                                    "studentId" to studentId,
                                    "studentEmail" to (user.email ?: ""),
                                    "firstName" to firstName,
                                    "lastName" to lastName,
                                    "class" to courseClass, // keep your teammate's naming
                                    "section" to section,
                                    "professorEmail" to professorEmail,
                                    "requestedDate" to requestedDate,
                                    "reason" to reason,
                                    "fileName" to uploadedFileName,
                                    "fileUrl" to fileUrl,
                                    "status" to "pending",
                                    "timestamp" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                                )

                                db.collection("deferralRequests")
                                    .add(request)
                                    .addOnSuccessListener {

// ✅ Student in-app notification (respect toggle)
                                        db.collection("users").document(user.uid).get()
                                            .addOnSuccessListener { doc ->
                                                val inAppOn = doc.getBoolean("inAppNotifications") == true
                                                if (inAppOn) {
                                                    NotificationRepository.createNotification(
                                                        user.uid,
                                                        "Deferral Request Submitted",
                                                        "Your request for $courseClass has been received."
                                                    )
                                                }
                                            }

// ✅ Notify faculty (respect THEIR toggles)
                                        db.collection("users")
                                            .whereEqualTo("email", professorEmail)
                                            .get()
                                            .addOnSuccessListener { result ->
                                                val facultyDoc = result.documents.firstOrNull() ?: return@addOnSuccessListener
                                                val facultyId = facultyDoc.id

                                                val inAppOn = facultyDoc.getBoolean("inAppNotifications") == true
                                                val pushOn = facultyDoc.getBoolean("pushNotifications") == true

                                                if (inAppOn) {
                                                    NotificationRepository.createNotification(
                                                        facultyId,
                                                        "New Deferral Request",
                                                        "A new request for $courseClass section $section has been submitted."
                                                    )
                                                }

                                                if (pushOn) {
                                                    NotificationHelper.sendNotification(
                                                        userId = facultyId,
                                                        title = "New Deferral Request",
                                                        message = "A new request for $courseClass section $section has been submitted.",
                                                        type = "DEFERRAL_SUBMITTED"
                                                    )
                                                }
                                            }

                                        isSubmitting = false
                                        submitted = true
                                    }
                                    .addOnFailureListener { e ->
                                        isSubmitting = false
                                        Toast.makeText(context, "Failed: ${e.message}", Toast.LENGTH_LONG).show()
                                    }
                            }

                             // 📂 Upload file if exists
                            if (selectedUri != null) {
                                val fileRef = storage.reference.child(
                                    "deferrals/${user.uid}/${UUID.randomUUID()}_$uploadedFileName"
                                )

                                fileRef.putFile(selectedUri!!)
                                    .addOnSuccessListener {
                                        fileRef.downloadUrl.addOnSuccessListener { uri ->
                                            saveRequest(uri.toString())
                                        }
                                    }
                                    .addOnFailureListener { e ->
                                        isSubmitting = false
                                        Toast.makeText(context, "Upload failed: ${e.message}", Toast.LENGTH_LONG).show()
                                    }
                            } else {
                                saveRequest()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = MaterialTheme.shapes.medium,
                        enabled = !isSubmitting && courseClass.isNotBlank() && studentId.isNotBlank() && reason.isNotBlank() && requestedDate.isNotBlank()
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Submit Deferral Request", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

        } else {
            // ================= SUCCESS SCREEN =================
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    modifier = Modifier.size(120.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(80.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    "Submission Successful!",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    "Your deferral request for $courseClass has been submitted. You can track its status in the 'My Requests' section.",
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(48.dp))

                Button(
                    onClick = onNavigateBack,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text("Return to Dashboard")
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(
                    onClick = {
                        // 🔁 Reset form
                        courseClass = ""
                        section = ""
                        firstName = ""
                        lastName = ""
                        studentId = ""
                        professorEmail = ""
                        requestedDate = ""
                        reason = ""
                        uploadedFileName = null
                        selectedUri = null
                        submitted = false
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Text("Submit Another Request")
                }
            }
        }
    }
}

@Composable
fun FormSection(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.1.sp
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            )
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
            ) {
                content()
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DeferralFormPreview() {
    AppTheme(dynamicColor = false) {
        Surface {
            DeferralForm(onNavigateBack = {})
        }
    }
}
