package com.example.app

import com.google.firebase.firestore.PropertyName

/**
 * Data model for a deferral request.
 * Matches the structure used in DeferralForm.kt.
 */
data class DeferralRequest(
    val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    @get:PropertyName("class") @set:PropertyName("class") var course: String = "",
    val section: String = "",
    val professorEmail: String = "",
    val requestedDate: String = "",
    val reason: String = "",
    val status: String = "pending", // Can be pending, accepted, denied, or scheduled
    val fileName: String? = null,
    val fileUrl: String? = null, // Added to store the link to the uploaded evidence
    val roomNumber: String = "",
    val scheduledDate: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val examFileName: String = "",
    val examFileUrl: String? = null // Added to store the link to the uploaded exam paper
)

/**
 * Simplified course information for student tracking.
 */
data class CourseInfo(
    val id: String = "",
    val courseName: String = "",
    val professorName: String = ""
)

/**
 * Data model for proctor's available time slots.
 */
data class ProctorAvailability(
    val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val date: String = "",
    val startTime: String = "",
    val endTime: String = ""
)

/**
 * Data model for exam rooms managed by admins.
 */
data class RoomInfo(
    val id: String = "",
    val roomNumber: String = "",
    val date: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val capacity: Int = 0,
    val assignedProctorIds: List<String> = emptyList(),
    val studentCount: Int = 0
)
