package com.example.app

data class ConversationPreview(
    val id: String = "",
    val sender: String = "",
    val snippet: String = "",
    val time: String = "",
    val isUnread: Boolean = false,
    val role: String = ""
)