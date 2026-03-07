package com.example.app

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.app.ui.theme.AppTheme

@Composable
fun DeferralForm(onNavigateBack: () -> Unit) {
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
        
        var reason by remember { mutableStateOf("") }
        OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text("Reason for Deferral") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            minLines = 3
        )
        
        Button(
            onClick = { /* Submit logic */ },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text("Submit Request")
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
