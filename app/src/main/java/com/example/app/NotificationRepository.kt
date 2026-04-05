package com.example.app

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

object NotificationRepository {

    private val db = FirebaseFirestore.getInstance()
    private val repositoryScope = CoroutineScope(Dispatchers.IO)
    private val client = OkHttpClient()

    // ⚠️ IMPORTANT: Replace with your actual FCM Server Key or use a secure backend proxy
    // In a real production app, NEVER hardcode your server key in the client.
    // This should be handled by a Cloud Function or a secure server.
    private const val FCM_SERVER_KEY = "YOUR_FCM_SERVER_KEY" 
    private const val FCM_URL = "https://fcm.googleapis.com/fcm/send"

    /**
     * Sends a notification to a specific user, respecting their notification settings.
     */
    fun sendNotification(
        userId: String,
        title: String,
        message: String,
        type: String = "general"
    ) {
        repositoryScope.launch {
            sendNotificationSuspend(userId, title, message, type)
        }
    }

    /**
     * Suspend version of sendNotification for use within coroutines.
     */
    suspend fun sendNotificationSuspend(
        userId: String,
        title: String,
        message: String,
        type: String = "general"
    ) {
        try {
            val userDoc = db.collection("users").document(userId).get().await()
            if (!userDoc.exists()) {
                Log.e("NotificationRepository", "User $userId not found, skipping notification")
                return
            }

            // 1. Handle In-App Notifications
            val inAppEnabled = userDoc.getBoolean("inAppNotifications") ?: true
            if (inAppEnabled) {
                val notification = hashMapOf(
                    "userId" to userId,
                    "title" to title,
                    "message" to message,
                    "type" to type,
                    "read" to false,
                    "timestamp" to FieldValue.serverTimestamp()
                )

                db.collection("Notifications")
                    .add(notification)
                    .await()
                Log.d("NotificationRepository", "In-app notification saved for $userId")
            }

            // 2. Handle Push Notifications (FCM Implementation)
            val pushEnabled = userDoc.getBoolean("pushNotifications") ?: true
            val fcmToken = userDoc.getString("fcmToken")

            if (pushEnabled && !fcmToken.isNullOrEmpty()) {
                sendFcmPush(fcmToken, title, message)
            } else {
                Log.d("NotificationRepository", "Push skipped for $userId: Enabled=$pushEnabled, TokenPresent=${!fcmToken.isNullOrEmpty()}")
            }

            // 3. Handle Email Notifications (Simulated)
            val emailEnabled = userDoc.getBoolean("emailNotifications") ?: false
            if (emailEnabled) {
                val email = userDoc.getString("email")
                Log.d("NotificationRepository", "EMAIL SENT to $email: [$title] $message")
            }

        } catch (e: Exception) {
            Log.e("NotificationRepository", "Error sending notification: ${e.message}")
        }
    }

    /**
     * Sends a push notification via FCM HTTP v1
     */
    private fun sendFcmPush(token: String, title: String, body: String) {
        if (FCM_SERVER_KEY == "YOUR_FCM_SERVER_KEY") {
            Log.w("NotificationRepository", "FCM Server Key not set. Push will not be sent.")
            return
        }

        repositoryScope.launch {
            try {
                val json = JSONObject()
                val notification = JSONObject()
                notification.put("title", title)
                notification.put("body", body)
                
                val data = JSONObject()
                data.put("click_action", "FLUTTER_NOTIFICATION_CLICK") // For background handling
                
                json.put("to", token)
                json.put("notification", notification)
                json.put("data", data)
                json.put("priority", "high")

                val mediaType = "application/json; charset=utf-8".toMediaType()
                val requestBody = json.toString().toRequestBody(mediaType)

                val request = Request.Builder()
                    .url(FCM_URL)
                    .post(requestBody)
                    .addHeader("Authorization", "key=$FCM_SERVER_KEY")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.e("NotificationRepository", "Failed to send FCM: ${response.code} ${response.message}")
                    } else {
                        Log.d("NotificationRepository", "FCM Push sent successfully to token")
                    }
                }
            } catch (e: Exception) {
                Log.e("NotificationRepository", "Error in sendFcmPush: ${e.message}")
            }
        }
    }

    /**
     * Deprecated: Use sendNotification instead. 
     */
    fun createNotification(userId: String, title: String, message: String) {
        sendNotification(userId, title, message)
    }
}