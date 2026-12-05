package com.example.notify.ui

import android.content.Context
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Formats dates/times according to the device 12/24-hour preference.
 */
object DateTimeFormats {

    fun is24Hour(context: Context): Boolean = DateFormat.is24HourFormat(context)

    fun formatTime(hour: Int, minute: Int, is24Hour: Boolean): String {
        return if (is24Hour) {
            String.format("%02d:%02d", hour, minute)
        } else {
            val amPm = if (hour < 12) "AM" else "PM"
            val displayH = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            String.format("%d:%02d %s", displayH, minute, amPm)
        }
    }

    fun formatTime(context: Context, hour: Int, minute: Int): String =
        formatTime(hour, minute, is24Hour(context))

    fun formatTime(context: Context, millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return formatTime(context, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }

    /** e.g. "Sun, Nov 29 · 22:41" or "Sun, Nov 29 · 10:41 PM" */
    fun formatListDateTime(context: Context, millis: Long): String {
        val datePart = SimpleDateFormat("EEE, MMM dd", Locale.getDefault()).format(Date(millis))
        return "$datePart \u2022 ${formatTime(context, millis)}"
    }

    /** e.g. "Sun, Nov 29, 2026 · 22:41" */
    fun formatDetailDateTime(context: Context, millis: Long): String {
        val datePart = SimpleDateFormat("EEE, MMM dd, yyyy", Locale.getDefault()).format(Date(millis))
        return "$datePart \u00B7 ${formatTime(context, millis)}"
    }

    fun formatCreatedDateTime(context: Context, millis: Long): String =
        formatDetailDateTime(context, millis)
}
