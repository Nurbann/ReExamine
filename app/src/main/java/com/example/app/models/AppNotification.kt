package com.example.app.models

import com.google.firebase.Timestamp

data class AppNotification(
    val id: String= "",
    val title: String = "",
    val message: String = "",
    val type: String = "",
    val userid: String = "",
    val read: Boolean = false,
    val timestamp: Timestamp? = null
)