package com.example.app.utils

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp

object NotificationHelper {

    private val db = FirebaseFirestore.getInstance()

    fun sendNotification(
        userId: String,
        title: String,
        message: String,
        type: String = "general"
    ) {
        val notification = hashMapOf(
            "userId" to userId,
            "title" to title,
            "message" to message,
            "type" to type,
            "read" to false,
            "timestamp" to Timestamp.now() // ✅ CRITICAL FIX (prevents crash)
        )

        db.collection("Notifications")
            .add(notification)
    }
}

