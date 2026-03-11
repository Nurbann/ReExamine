package com.example.app

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue

object NotificationRepository {

    private val db = FirebaseFirestore.getInstance()

    fun createNotification(userId: String, title: String, message: String) {

        val notification = hashMapOf(
            "userId" to userId,
            "title" to title,
            "message" to message,
            "read" to false,
            "timestamp" to FieldValue.serverTimestamp()
        )

        db.collection("Notifications")
            .add(notification)
    }
}