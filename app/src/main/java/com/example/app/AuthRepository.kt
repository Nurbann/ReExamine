package com.example.app


import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await


data class UserProfile(
    val uid: String = "",
    val email: String = "",
    val role: String = "student",
)

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    suspend fun signIn(email: String, password: String): UserProfile {
        val result = auth.signInWithEmailAndPassword(email, password).await()

        if (result.user?.isEmailVerified == false) {
            auth.signOut()
            error("Please verify your email before signing in.")
        }

        val uid = result.user?.uid ?: error("No user uid")

        ensureUserDoc(
            uid = uid,
            email = result.user?.email ?: email
        )

        return getUserProfile(uid)
    }

    suspend fun signUp(email: String, password: String, requestedRole: String): UserProfile {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val uid = result.user?.uid ?: error("No user uid")

        result.user?.sendEmailVerification()?.await()

        ensureUserDoc(
            uid = uid,
            email = result.user?.email ?: email,
            requestedRole = requestedRole
        )

        throw Exception("Verification email sent. Please check your email.")
    }

    suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    fun signOut() {
        auth.signOut()
    }

    private suspend fun ensureUserDoc(
        uid: String,
        email: String,
        requestedRole: String = "student"
    ) {
        val ref = db.collection("users").document(uid)
        val snap = ref.get().await()

        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "uid" to uid,
                    "email" to email,
                    "role" to requestedRole,
                    "requestedRole" to requestedRole,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend fun getUserProfile(uid: String): UserProfile {
        val doc = db.collection("users").document(uid).get().await()

        if (!doc.exists()) {
            val firebaseUser = auth.currentUser
            val fallbackEmail = firebaseUser?.email ?: ""

            ensureUserDoc(
                uid = uid,
                email = fallbackEmail,
                requestedRole = "student"
            )

            return UserProfile(
                uid = uid,
                email = fallbackEmail,
                role = "student"
            )
        }

        val email = doc.getString("email") ?: ""
        val role = doc.getString("role") ?: "student"

        return UserProfile(
            uid = uid,
            email = email,
            role = role
        )
    }
}