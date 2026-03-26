package com.example.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.app.ui.theme.AppTheme

@Composable
fun MessageScreen(
    currentUser: UserProfile,
    onOpenChat: (String, List<String>) -> Unit,
    messagingViewModel: MessagingViewModel = viewModel()
) {
    val state by messagingViewModel.state.collectAsState()

    var showDialog by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        messagingViewModel.loadConversations()
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Message")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Text(
                text = "Messages",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(24.dp)
            )

            when {
                state.loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                state.conversations.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No conversations yet")
                    }
                }

                else -> {
                    LazyColumn {
                        items(state.conversations) { convo ->
                            MessageItem(
                                sender = convo.sender,
                                snippet = convo.snippet,
                                onClick = {
                                    onOpenChat(
                                        convo.id,
                                        listOf(currentUser.uid)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            state.error?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Start Conversation") },
            text = {
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("User Email") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        messagingViewModel.startConversationByEmail(
                            email = emailInput,
                            currentUserUid = currentUser.uid,
                            onSuccess = { conversationId, participants ->
                                showDialog = false
                                emailInput = ""
                                onOpenChat(conversationId, participants)
                            },
                            onError = { }
                        )
                    }
                ) {
                    Text("Start")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun MessageItem(
    sender: String,
    snippet: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = sender,
                fontWeight = FontWeight.Bold
            )
            Text(text = snippet)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MessageScreenPreview() {
    AppTheme(dynamicColor = false) {
        MessageScreen(
            currentUser = UserProfile(uid = "test", email = "test@test.com", role = "student"),
            onOpenChat = { _, _ -> }
        )
    }
}