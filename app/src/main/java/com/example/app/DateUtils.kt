package com.example.app

import java.text.SimpleDateFormat
import java.util.*

/**
 * A utility object that provides helper functions for date and time formatting
 * and manipulation.
 */
object DateUtils {

    /**
     * Formats a given timestamp into a short date string format: "MMM dd, yyyy".
     * Example: "Oct 27, 2023"
     *
     * @param timestamp The time in milliseconds to format.
     * @return A formatted date string.
     */
    fun formatDateShort(timestamp: Long): String {
        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    /**
     * Formats a given timestamp into a full date string format: "EEE, MMM dd, yyyy".
     * Example: "Friday, Oct 27, 2023"
     *
     * @param timestamp The time in milliseconds to format.
     * @return A formatted full date string.
     */
    fun formatDateFull(timestamp: Long): String {
        val sdf = SimpleDateFormat("EEE, MMM dd, yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    /**
     * Formats a given timestamp into a numeric date string format: "MM/dd/yyyy".
     * Often used for internal comparison or storage.
     *
     * @param timestamp The time in milliseconds to format.
     * @return A formatted numeric date string.
     */
    fun formatDateForComparison(timestamp: Long): String {
        val sdf = SimpleDateFormat("MM/dd/yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    /**
     * Returns the current system time formatted as a short string: "HH:mm".
     * Example: "14:30"
     *
     * @return Current time in 24-hour format.
     */
    fun getCurrentTimeShort(): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date())
    }

    /**
     * Calculates and returns a list of formatted date strings ("MM/dd/yyyy") 
     * between two timestamps, inclusive.
     *
     * @param startDate The starting timestamp in milliseconds.
     * @param endDate The ending timestamp in milliseconds.
     * @return A list of strings representing each day in the range.
     */
    fun getDatesBetween(startDate: Long, endDate: Long): List<String> {
        val dates = mutableListOf<String>()
        val calendar = Calendar.getInstance() // Use local timezone
        calendar.timeInMillis = startDate
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val endCalendar = Calendar.getInstance()
        endCalendar.timeInMillis = endDate
        endCalendar.set(Calendar.HOUR_OF_DAY, 0)
        endCalendar.set(Calendar.MINUTE, 0)
        endCalendar.set(Calendar.SECOND, 0)
        endCalendar.set(Calendar.MILLISECOND, 0)

        while (!calendar.after(endCalendar)) {
            dates.add(formatDateForComparison(calendar.timeInMillis))
            calendar.add(Calendar.DATE, 1)
        }
        return dates
    }

    /**
     * Checks if a proctor's availability overlaps with a room's session time.
     * Assumes times are in "HH:mm" 24-hour format.
     */
    fun isOverlapping(proctorStart: String, proctorEnd: String, roomStart: String, roomEnd: String): Boolean {
        return try {
            val pStart = timeToMinutes(proctorStart)
            val pEnd = timeToMinutes(proctorEnd)
            val rStart = timeToMinutes(roomStart)
            val rEnd = timeToMinutes(roomEnd)

            // Proctor is available if their shift completely covers the room session
            // (proctor start <= room start AND proctor end >= room end).
            pStart <= rStart && pEnd >= rEnd
        } catch (e: Exception) {
            false
        }
    }

    private fun timeToMinutes(time: String): Int {
        val parts = time.split(":")
        if (parts.size != 2) return 0
        return parts[0].toInt() * 60 + parts[1].toInt()
    }
}
