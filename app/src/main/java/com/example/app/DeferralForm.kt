package com.example.app

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.app.ui.theme.AppTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun DeferralForm(onNavigateBack: () -> Unit) {
    val snackbarHostState = remember { SnackbarHostState() }
    var reason by remember { mutableStateOf("") }
    var uploadedFileName by remember { mutableStateOf<String?>(null) }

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

        Text(
            "Please fill out the form below to request an exam deferral.",
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text("Reason for Deferral") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            minLines = 3
        )

        // Upload Supporting Documentation Button
        OutlinedButton(
            onClick = { 
                // Placeholder for file picker logic
                uploadedFileName = "medical_certificate.pdf" 
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            Icon(imageVector = Icons.Default.FileUpload, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (uploadedFileName == null) "Upload Supporting Documentation" else "File: $uploadedFileName")
        }

        Button(
            onClick = {
                val user = FirebaseAuth.getInstance().currentUser ?: return@Button
                val db = FirebaseFirestore.getInstance()

                val request = hashMapOf(
                    "userId" to user.uid,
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
                            "Your deferral request has been submitted successfully."
                        )

                        // Email notification stored in Firestore
                        val email = hashMapOf(
                            "to" to user.email,
                            "subject" to "Deferral Request Submitted",
                            "message" to "Your deferral request has been submitted successfully.",
                            "timestamp" to com.google.firebase.Timestamp.now()
                        )

                        FirebaseFirestore.getInstance()
                            .collection("mail")
                            .add(email)

                        reason = ""   // clears the textbox
                        uploadedFileName = null // resets the upload
                    }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Text("Submit Request")
        }
        SnackbarHost(hostState = snackbarHostState)
    } // closes Column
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
