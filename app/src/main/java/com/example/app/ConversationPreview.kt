package com.example.app

data class ConversationPreview(
    val id: String = "",
    val name: String = "",
    val snippet: String = "",
    val time: String = "",
    val isUnread: Boolean = false,
    val role: String = ""
)