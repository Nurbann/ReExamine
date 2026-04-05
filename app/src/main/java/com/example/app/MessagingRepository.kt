package com.example.app

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class MessagingRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    suspend fun findUserByEmail(email: String): UserProfile? {
        val result = db.collection("users")
            .whereEqualTo("email", email.trim())
            .get()
            .await()

        val doc = result.documents.firstOrNull() ?: return null

        return UserProfile(
            uid = doc.getString("uid") ?: "",
            email = doc.getString("email") ?: "",
            role = doc.getString("role") ?: "student",
            firstName = doc.getString("firstName") ?: "",
            lastName = doc.getString("lastName") ?: ""
        )
    }

    suspend fun sendMessage(
        conversationId: String,
        text: String,
        participants: List<String>
    ) {
        val currentUser = auth.currentUser ?: error("User not signed in")
        val trimmedText = text.trim()

        if (trimmedText.isBlank()) error("Message cannot be empty")

        val conversationRef = db.collection("conversations").document(conversationId)
        val messageRef = conversationRef.collection("messages").document()

        val participantDisplayNames = mutableMapOf<String, String>()

        participants.forEach { uid ->
            val userSnap = db.collection("users").document(uid).get().await()

            val firstName = userSnap.getString("firstName") ?: ""
            val lastName = userSnap.getString("lastName") ?: ""
            val email = userSnap.getString("email") ?: ""

            participantDisplayNames[uid] = buildDisplayName(firstName, lastName, email)
        }

        val senderName = participantDisplayNames[currentUser.uid] ?: (currentUser.email ?: "User")

        val messageData = mapOf(
            "senderId" to currentUser.uid,
            "senderName" to senderName,
            "text" to trimmedText,
            "timestamp" to FieldValue.serverTimestamp()
        )

        val conversationData = mapOf(
            "participants" to participants,
            "participantDisplayNames" to participantDisplayNames,
            "lastMessage" to trimmedText,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        db.runBatch { batch ->
            batch.set(messageRef, messageData)
            batch.set(conversationRef, conversationData, SetOptions.merge())
        }.await()

        val recipientId = getRecipientId(currentUser.uid, participants)
        if (recipientId != null) {
            // ✅ Integrated Notification (respects settings)
            NotificationRepository.sendNotification(
                userId = recipientId,
                title = "New message",
                message = "$senderName: $trimmedText",
                type = "CHAT_MESSAGE"
            )
        }
    }
    fun listenForMessages(
        conversationId: String,
        onMessagesChanged: (List<Message>) -> Unit,
        onError: (String) -> Unit
    ): ListenerRegistration {
        return db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onError(error.message ?: "Failed to load messages")
                    return@addSnapshotListener
                }

                val messages = snapshot?.documents?.map { doc ->
                    Message(
                        id = doc.id,
                        senderId = doc.getString("senderId") ?: "",
                        senderName = doc.getString("senderName") ?: "",
                        text = doc.getString("text") ?: "",
                        timestamp = doc.getTimestamp("timestamp")
                    )
                } ?: emptyList()

                onMessagesChanged(messages)
            }
    }

    fun listenForConversations(
        onConversationsChanged: (List<ConversationPreview>) -> Unit,
        onError: (String) -> Unit
    ): ListenerRegistration {

        val currentUser = auth.currentUser ?: run {
            onError("User not signed in")
            return object : ListenerRegistration {
                override fun remove() {}
            }
        }

        return db.collection("conversations")
            .whereArrayContains("participants", currentUser.uid)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onError(error.message ?: "Failed to load conversations")
                    return@addSnapshotListener
                }

                if (snapshot == null) {
                    onConversationsChanged(emptyList())
                    return@addSnapshotListener
                }

                val conversations = snapshot.documents.mapNotNull { doc ->
                    val participants = doc.get("participants") as? List<*> ?: return@mapNotNull null
                    val otherUserId = participants.firstOrNull { it != currentUser.uid } as? String
                        ?: return@mapNotNull null

                    val displayMap =
                        doc.get("participantDisplayNames") as? Map<*, *> ?: emptyMap<String, String>()

                    val otherUserDisplayName = displayMap[otherUserId] as? String ?: "User"

                    ConversationPreview(
                        id = doc.id,
                        name = otherUserDisplayName,
                        snippet = doc.getString("lastMessage") ?: "",
                        time = "",
                        isUnread = false,
                        role = ""
                    )
                }

                onConversationsChanged(conversations)
            }
    }

    private fun allowedRecipientRoles(role: String): List<String> {
        return when (role.lowercase()) {
            "student" -> listOf("faculty")
            "faculty" -> listOf("proctor", "student")
            "admin" -> listOf("faculty", "proctor")
            "proctor" -> listOf("faculty", "proctor")
            else -> emptyList()
        }
    }

    suspend fun getAvailableRecipients(currentUser: UserProfile): List<UserProfile> {
        val allowedRoles = allowedRecipientRoles(currentUser.role)

        if (allowedRoles.isEmpty()) return emptyList()

        val snapshot = if (allowedRoles.size == 1) {
            db.collection("users")
                .whereEqualTo("role", allowedRoles.first())
                .get()
                .await()
        } else {
            db.collection("users")
                .whereIn("role", allowedRoles)
                .get()
                .await()
        }

        return snapshot.documents.mapNotNull { doc ->
            val uid = doc.getString("uid") ?: return@mapNotNull null
            if (uid == currentUser.uid) return@mapNotNull null

            UserProfile(
                uid = uid,
                email = doc.getString("email") ?: "",
                role = doc.getString("role") ?: "student",
                firstName = doc.getString("firstName") ?: "",
                lastName = doc.getString("lastName") ?: ""
            )
        }.sortedWith(compareBy<UserProfile> { it.role }.thenBy { it.email })


    }

    private fun buildDisplayName(
        firstName: String,
        lastName: String,
        email: String
    ): String {
        val fullName = listOf(firstName, lastName)
            .filter { it.isNotBlank() }
            .joinToString(" ")

        if (fullName.isNotBlank()) return fullName

        val trimmedEmail = email.substringBefore("@").trim()
        if (trimmedEmail.isNotBlank()) return trimmedEmail

        return "User"
    }

    private fun getRecipientId(
        currentUserId: String,
        participants: List<String>
    ): String? {
        return participants.firstOrNull { it != currentUserId }
    }
    suspend fun ensureConversationExists(
        conversationId: String,
        participants: List<String>
    ) {
        val conversationRef = db.collection("conversations").document(conversationId)
        val snapshot = conversationRef.get().await()

        if (!snapshot.exists()) {
            conversationRef.set(
                mapOf(
                    "participants" to participants,
                    "lastMessage" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        }
    }
}
