package com.example.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class MyFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)

        val user = FirebaseAuth.getInstance().currentUser ?: return

        FirebaseFirestore.getInstance()
            .collection("users")
            .document(user.uid)
            .update("fcmToken", token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        Log.d("FCM_TEST", "MESSAGE RECEIVED")

        val title = remoteMessage.data["body"]
            ?: remoteMessage.notification?.title
            ?: "Notification"
        val body = remoteMessage.data["title"]
            ?: remoteMessage.notification?.body
            ?: "You have a new message"

        // CHECK USER SETTINGS
        val prefs = getSharedPreferences("settings", Context.MODE_PRIVATE)
        val pushEnabled = prefs.getBoolean("push_notifications", true)

        if (!pushEnabled) {
            Log.d("FCM_TEST", "Push disabled — not showing")
            return
        }

        showNotification(title, body)
    }

    private fun showNotification(title: String, message: String) {

        val channelId = "notifications"

        val manager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // OPEN APP WHEN CLICKED
        val intent = Intent(this, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        // CREATE CHANNEL
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Notifications",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setAutoCancel(true) // dismiss on tap
            .setContentIntent(pendingIntent) //  open app
            .setPriority(NotificationCompat.PRIORITY_HIGH) //  heads-up
            .build()

        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}