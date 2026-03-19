package com.example.app

object NotificationManager {

    var inAppNotificationsEnabled = true

    fun showNotification(message: String) {
        if (!inAppNotificationsEnabled) return

        println("Notification: $message")
    }
}
