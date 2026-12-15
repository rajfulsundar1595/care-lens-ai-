package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val dateKeyFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val shortLabelFormatter = SimpleDateFormat("MMM d", Locale.US)
    private val dayOfWeekFormatter = SimpleDateFormat("EEE", Locale.US)
    private val dateTimeFormatter = SimpleDateFormat("MMM d, h:mm a", Locale.US)

    fun todayKey(): String = dateKeyFormatter.format(Date())

    fun dateKeyDaysAgo(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return dateKeyFormatter.format(cal.time)
    }

    fun shortDayLabel(dateKey: String): String {
        return try {
            val date = dateKeyFormatter.parse(dateKey) ?: return dateKey
            dayOfWeekFormatter.format(date)
        } catch (_: Exception) {
            dateKey.takeLast(5)
        }
    }

    fun shortDateLabel(dateKey: String): String {
        return try {
            val date = dateKeyFormatter.parse(dateKey) ?: return dateKey
            shortLabelFormatter.format(date)
        } catch (_: Exception) {
            dateKey
        }
    }

    fun formatTimestamp(epochMillis: Long): String {
        return dateTimeFormatter.format(Date(epochMillis))
    }
}
