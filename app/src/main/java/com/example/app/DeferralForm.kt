package com.example.app

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.app.ui.theme.AppTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@Composable
fun DeferralForm(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var courseClass by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("") }
    var professorEmail by remember { mutableStateOf("") }
    var requestedDate by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var uploadedFileName by remember { mutableStateOf<String?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    // File picker launcher
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedUri = uri
        uri?.let {
            // Attempt to get the file name from the URI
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

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .statusBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onNavigateBack) { //back button
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Exam Deferral Request",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            Text(
                "Please fill out the form below to request an exam deferral.",
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    OutlinedTextField( //text field for class
                        value = courseClass,
                        onValueChange = { courseClass = it },
                        label = { Text("Class") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isSubmitting
                    )
                    Text(
                        text = "e.g., CHEM 101",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    OutlinedTextField( //text field for section
                        value = section,
                        onValueChange = { section = it },
                        label = { Text("Section") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isSubmitting
                    )
                    Text(
                        text = "e.g., AS04",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                    )
                }
            }

            OutlinedTextField( //text field for professor
                value = professorEmail,
                onValueChange = { professorEmail = it },
                label = { Text("Professor's Email") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                enabled = !isSubmitting
            )

            Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                OutlinedTextField( //text field for requested date
                    value = requestedDate,
                    onValueChange = { requestedDate = it },
                    label = { Text("Requested Exam Deferral Date") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSubmitting
                )
                Text(
                    text = "e.g., mm/dd/yyyy",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                )
            }

            OutlinedTextField( //text field for reason
                value = reason,
                onValueChange = { reason = it },
                label = { Text("Reason for Deferral") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                minLines = 3,
                enabled = !isSubmitting
            )

            // Upload Supporting Documentation Button
            OutlinedButton(
                onClick = {
                    launcher.launch("*/*") // Opens file picker for all file types
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                enabled = !isSubmitting
            ) {
                Icon(imageVector = Icons.Default.FileUpload, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (uploadedFileName == null) "Upload Supporting Documentation" else "File: $uploadedFileName")
            }

            Button(
                onClick = {
                    val user = FirebaseAuth.getInstance().currentUser ?: return@Button
                    val db = FirebaseFirestore.getInstance()

                    isSubmitting = true

                    val request = hashMapOf(
                        "userId" to user.uid,
                        "class" to courseClass,
                        "section" to section,
                        "professorEmail" to professorEmail,
                        "requestedDate" to requestedDate,
                        "reason" to reason,
                        "fileName" to uploadedFileName,
                        "status" to "pending",
                        "timestamp" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                    )

                    db.collection("deferralRequests")
                        .add(request)
                        .addOnSuccessListener {
                            NotificationRepository.createNotification(
                                user.uid,
                                "Deferral Request Submitted",
                                "Your deferral request for $courseClass has been submitted successfully."
                            )

                            // Email notification stored in Firestore
                            val email = hashMapOf(
                                "to" to user.email,
                                "subject" to "Deferral Request Submitted",
                                "message" to "Your deferral request for $courseClass section $section has been submitted successfully.",
                                "timestamp" to com.google.firebase.Timestamp.now()
                            )

                            FirebaseFirestore.getInstance()
                                .collection("mail")
                                .add(email)

                            courseClass = ""
                            section = ""
                            professorEmail = ""
                            requestedDate = ""
                            reason = ""   // clears the textbox
                            uploadedFileName = null // resets the upload
                            selectedUri = null
                            isSubmitting = false

                            scope.launch {
                                snackbarHostState.showSnackbar("Request submitted successfully!")
                            }
                        }
                        .addOnFailureListener { e ->
                            isSubmitting = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Error: ${e.message}")
                            }
                        }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                enabled = !isSubmitting
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Submit Request")
                }
            }
        } // closes Column

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    } // closes Box
} // closes DeferralForm


@Preview(showBackground = true)
@Composable
fun DeferralFormPreview() {
    AppTheme(dynamicColor = false) {
        Surface {
            DeferralForm(onNavigateBack = {})
        }
    }
}
