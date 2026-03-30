package com.example.app.models

data class AppNotification(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "",
    val read: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)


