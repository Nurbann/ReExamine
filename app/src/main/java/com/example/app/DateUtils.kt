package com.example.app

import java.text.SimpleDateFormat
import java.util.*

object DateUtils {
    fun formatDateShort(timestamp: Long): String {
        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatDateFull(timestamp: Long): String {
        val sdf = SimpleDateFormat("EEE, MMM dd, yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatDateForComparison(timestamp: Long): String {
        val sdf = SimpleDateFormat("MM/dd/yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun getCurrentTimeShort(): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date())
    }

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
}
