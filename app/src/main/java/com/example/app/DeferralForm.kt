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

@Composable
fun DeferralForm(onNavigateBack: () -> Unit) {

    val context = LocalContext.current

    var courseClass by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("") }
    var professorEmail by remember { mutableStateOf("") }
    var requestedDate by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var uploadedFileName by remember { mutableStateOf<String?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }

    var submitted by remember { mutableStateOf(false) }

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
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {

        if (!submitted) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .statusBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Exam Deferral Request",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Text(
                    "Please fill out the form below.",
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {

                    StyledTextField(
                        value = courseClass,
                        onValueChange = { courseClass = it },
                        label = "Class",
                        modifier = Modifier.weight(1f)
                    )

                    StyledTextField(
                        value = section,
                        onValueChange = { section = it },
                        label = "Section",
                        modifier = Modifier.weight(1f)
                    )
                }

                StyledTextField(
                    value = professorEmail,
                    onValueChange = { professorEmail = it },
                    label = "Professor Email"
                )

                StyledTextField(
                    value = requestedDate,
                    onValueChange = { requestedDate = it },
                    label = "Requested Date"
                )

                StyledTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = "Reason",
                    minLines = 3
                )

                OutlinedButton(
                    onClick = { launcher.launch("*/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(uploadedFileName ?: "Upload Supporting Document")
                }

                Button(
                    onClick = {
                        val user = FirebaseAuth.getInstance().currentUser ?: return@Button
                        val db = FirebaseFirestore.getInstance()

                        val request = hashMapOf(
                            "userId" to user.uid,
                            "class" to courseClass,
                            "section" to section,
                            "professorEmail" to professorEmail,
                            "requestedDate" to requestedDate,
                            "reason" to reason,
                            "fileName" to uploadedFileName,
                            "status" to "pending"
                        )

                        db.collection("deferralRequests")
                            .add(request)
                            .addOnSuccessListener {
                                NotificationRepository.createNotification(
                                    user.uid,
                                    "Deferral Request Submitted",
                                    "Your request for $courseClass was submitted."
                                )
                                submitted = true
                            }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Submit Request")
                }
            }

        } else {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    "Request Submitted!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(Modifier.height(16.dp))

                Text(
                    "Your deferral request has been sent successfully.",
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(Modifier.height(32.dp))

                Button(onClick = onNavigateBack) {
                    Text("Back to Dashboard")
                }

                Spacer(Modifier.height(12.dp))

                OutlinedButton(onClick = {
                    courseClass = ""
                    section = ""
                    professorEmail = ""
                    requestedDate = ""
                    reason = ""
                    uploadedFileName = null
                    selectedUri = null
                    submitted = false
                }) {
                    Text("Submit Another Request")
                }
            }
        }
    }
}

@Composable
fun StyledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        minLines = minLines,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            cursorColor = MaterialTheme.colorScheme.primary
        )
    )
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