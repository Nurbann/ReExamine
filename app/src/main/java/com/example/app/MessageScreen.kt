package com.example.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageScreen(
    currentUser: UserProfile,
    onOpenChat: (String, List<String>) -> Unit,
    messagingViewModel: MessagingViewModel = viewModel()
) {
    val state by messagingViewModel.state.collectAsState()

    var showDialog by remember { mutableStateOf(false) }
    var recipientMenuExpanded by remember { mutableStateOf(false) }
    var selectedRecipient by remember { mutableStateOf<UserProfile?>(null) }

    LaunchedEffect(Unit) {
        messagingViewModel.loadConversations()
        messagingViewModel.loadAvailableRecipients(currentUser)
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New Message"
                    )
                },
                text = {
                    Text("New Chat")
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Text(
                text = "Messages",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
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
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                            .padding(bottom = 80.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No previous conversations. Tap the plus button to start a chat.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    LazyColumn {
                        items(state.conversations) { convo ->
                            MessageItem(
                                sender = convo.name,
                                snippet = convo.snippet,
                                role = convo.role,
                                onClick = {
                                    onOpenChat(
                                        convo.id,
                                        emptyList()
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
            onDismissRequest = {
                showDialog = false
                selectedRecipient = null
                recipientMenuExpanded = false
            },
            title = { Text("Start Conversation") },
            text = {
                Column {
                    if (state.recipients.isEmpty()) {
                        Text("No available recipients for your role.")
                    } else {
                        ExposedDropdownMenuBox(
                            expanded = recipientMenuExpanded,
                            onExpandedChange = { recipientMenuExpanded = !recipientMenuExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedRecipient?.let {
                                    buildRecipientDisplayName(it)
                                } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Select recipient") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                        expanded = recipientMenuExpanded
                                    )
                                },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )

                            ExposedDropdownMenu(
                                expanded = recipientMenuExpanded,
                                onDismissRequest = { recipientMenuExpanded = false }
                            ) {
                                state.recipients.forEach { user ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(buildRecipientDisplayName(user))
                                                Text(
                                                    text = user.role,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        },
                                        onClick = {
                                            selectedRecipient = user
                                            recipientMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selectedRecipient != null,
                    onClick = {
                        val recipient = selectedRecipient ?: return@TextButton

                        messagingViewModel.startConversationWithUser(
                            currentUser = currentUser,
                            selectedUser = recipient,
                            onSuccess = { conversationId, participants ->
                                messagingViewModel.ensureConversation(
                                    conversationId = conversationId,
                                    participants = participants,
                                    onDone = {
                                        showDialog = false
                                        selectedRecipient = null
                                        recipientMenuExpanded = false
                                        onOpenChat(conversationId, participants)
                                    }
                                )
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
                    onClick = {
                        showDialog = false
                        selectedRecipient = null
                        recipientMenuExpanded = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun buildRecipientDisplayName(user: UserProfile): String {
    val fullName = listOf(user.firstName, user.lastName)
        .filter { it.isNotBlank() }
        .joinToString(" ")

    return if (fullName.isNotBlank()) fullName else user.email
}

@Composable
fun MessageItem(
    sender: String,
    snippet: String,
    role: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = sender,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (role.isNotBlank()) {
                Text(
                    text = role,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = snippet,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MessageScreenPreview() {
    AppTheme(dynamicColor = false) {
        MessageScreen(
            currentUser = UserProfile(
                uid = "test",
                email = "student@test.com",
                role = "student"
            ),
            onOpenChat = { _, _ -> }
        )
    }
}