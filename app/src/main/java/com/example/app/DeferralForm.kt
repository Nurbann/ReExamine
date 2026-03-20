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

    // 🔥 STATE
    var courseClass by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("") }
    var professorEmail by remember { mutableStateOf("") }
    var requestedDate by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var uploadedFileName by remember { mutableStateOf<String?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }

    var submitted by remember { mutableStateOf(false) } // ✅ NEW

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

    // 🔥 SWITCH BETWEEN FORM AND SUCCESS SCREEN
    if (!submitted) {

        // ================= FORM =================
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
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Exam Deferral Request",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            Text("Please fill out the form below.")

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = courseClass,
                    onValueChange = { courseClass = it },
                    label = { Text("Class") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = section,
                    onValueChange = { section = it },
                    label = { Text("Section") },
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = professorEmail,
                onValueChange = { professorEmail = it },
                label = { Text("Professor Email") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = requestedDate,
                onValueChange = { requestedDate = it },
                label = { Text("Requested Date") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text("Reason") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            // 📂 Upload button
            OutlinedButton(
                onClick = { launcher.launch("*/*") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.FileUpload, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(uploadedFileName ?: "Upload Supporting Document")
            }

            // 🚀 SUBMIT BUTTON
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

                            // ✅ in-app notification
                            NotificationRepository.createNotification(
                                user.uid,
                                "Deferral Request Submitted",
                                "Your request for $courseClass was submitted."
                            )

                            // 🔥 SWITCH SCREEN
                            submitted = true
                        }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Submit Request")
            }
        }

    } else {

        // ================= SUCCESS SCREEN =================
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                "Request Submitted!",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("Your deferral request has been sent successfully.")

            Spacer(modifier = Modifier.height(32.dp))

            Button(onClick = onNavigateBack) {
                Text("Back to Dashboard")
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = {
                    // 🔁 Reset form
                    courseClass = ""
                    section = ""
                    professorEmail = ""
                    requestedDate = ""
                    reason = ""
                    uploadedFileName = null
                    selectedUri = null
                    submitted = false
                }
            ) {
                Text("Submit Another Request")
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