package com.example.notify.model

import java.util.Calendar
import java.util.Locale

/**
 * A single recurrence + time-of-day rule belonging to a [Reminder].
 *
 * A reminder may contain one or more [ScheduleRule]s (for example, Last Saturday
 * at 10:00 PM and Last Sunday at 10:00 AM) so complex schedules live in one record.
 */
data class ScheduleRule(
    val frequency: String = "One-Time",                    // "One-Time" | "Daily" | "Weekly" | "Monthly"
    val times: List<String> = emptyList(),                 // "HH:mm" strings
    val oneTimeDateMillis: Long = 0L,                      // Date anchor for One-Time rules
    val customDays: List<Int> = emptyList(),               // Calendar.SUNDAY..SATURDAY
    val intervalDays: Int = 1,
    val intervalWeeks: Int = 1,
    val monthlyType: String = "day_of_month",              // "day_of_month" | "day_of_week"
    val monthlyDays: List<Int> = listOf(1),                // 1-31, or 32 = LAST_DAY_OF_MONTH
    val monthlyWeekOrdinals: List<Int> = listOf(1),        // 1-4, or 5 = LAST_WEEK_ORDINAL
    val monthlyDaysOfWeek: List<Int> = listOf(Calendar.TUESDAY),
    val intervalMonths: Int = 1,
    val startMillis: Long = 0L
) {
    /**
     * Returns a deterministic, order-independent key representing the effective
     * schedule so exact duplicate rules can be detected reliably.
     */
    fun canonicalKey(): String {
        val sortedTimes = times.map { t ->
            val parts = t.split(":")
            if (parts.size == 2) {
                val h = parts[0].toIntOrNull()
                val m = parts[1].toIntOrNull()
                if (h != null && m != null) String.format(Locale.US, "%02d:%02d", h, m) else t
            } else t
        }.distinct().sorted().joinToString(",")

        val normalizedFreq = when (frequency) {
            "Daily", "Specific Days", "Days of the Week", "Daily / Weekly" -> "Weekly"
            else -> frequency
        }

        return when (normalizedFreq) {
            "One-Time" -> {
                val cal = Calendar.getInstance().apply { timeInMillis = oneTimeDateMillis }
                "One-Time|${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}|$sortedTimes"
            }
            "Weekly" -> {
                val days = if (frequency == "Daily" && customDays.isEmpty()) {
                    listOf(
                        Calendar.SUNDAY, Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                        Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY
                    )
                } else {
                    customDays.distinct().sorted()
                }
                val effectiveInterval = if (frequency == "Daily" && customDays.isEmpty() && intervalDays > 1) {
                    "d:$intervalDays"
                } else {
                    val weekAnchor = if (intervalWeeks > 1 && startMillis > 0L) {
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = startMillis
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        val dow = cal.get(Calendar.DAY_OF_WEEK)
                        val sinceMon = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
                        cal.add(Calendar.DAY_OF_MONTH, -sinceMon)
                        cal.timeInMillis
                    } else 0L
                    "w:$intervalWeeks:$weekAnchor"
                }
                "Weekly|${days.joinToString(",")}|$effectiveInterval|$sortedTimes"
            }
            "Monthly" -> {
                val monthAnchor = if (intervalMonths > 1 && startMillis > 0L) {
                    val cal = Calendar.getInstance().apply { timeInMillis = startMillis }
                    cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
                } else 0
                val pattern = if (monthlyType == "day_of_month") {
                    val days = monthlyDays
                        .map { if (it >= Reminder.LAST_DAY_OF_MONTH) Reminder.LAST_DAY_OF_MONTH else it }
                        .distinct()
                        .sorted()
                        .joinToString(",")
                    "dom:$days"
                } else {
                    val ords = monthlyWeekOrdinals.distinct().sorted().joinToString(",")
                    val wds = monthlyDaysOfWeek.distinct().sorted().joinToString(",")
                    "dow:$ords:$wds"
                }
                "Monthly|$pattern|$intervalMonths|$monthAnchor|$sortedTimes"
            }
            else -> "$normalizedFreq|$sortedTimes"
        }
    }
}

/**
 * Represents a reminder with scheduling and state information.
 *
 * Frequency types:
 * - "One-Time"  : Fires once on the date encoded in [timeInMillis] (or per-rule date).
 * - "Daily"     : Fires every [intervalDays] days.
 * - "Weekly"    : Fires on selected [customDays] every [intervalWeeks] weeks.
 * - "Monthly"   : Fires monthly based on [monthlyType]:
 *       "day_of_month" → on selected dates (1-31, or 32 = last day).
 *       "day_of_week"  → on selected ordinal occurrences (5 = last) of
 *                         selected weekdays.
 *                Repeats every [intervalMonths] months.
 *
 * Multiple schedules & times:
 * - [timeInMillis] always holds the earliest next trigger time across all rules/times.
 * - [schedules] holds 1..N composable [ScheduleRule]s; if empty (legacy reminders),
 *   [effectiveSchedules] synthesizes a rule from the top-level legacy fields.
 */
data class Reminder(
    val id: Int,
    val title: String,
    val desc: String,
    val timeInMillis: Long,
    val frequency: String,
    val customDays: List<Int> = emptyList(),
    val isCompleted: Boolean = false,
    val isSnoozed: Boolean = false,
    /** When false, alarms are cancelled and the reminder will not fire. */
    val isActive: Boolean = true,

    // Daily: repeat every N days (1 = every day, 2 = every other day, …)
    val intervalDays: Int = 1,

    // Weekly: repeat every N weeks
    val intervalWeeks: Int = 1,

    // Monthly: which kind of monthly pattern (legacy single-value fields)
    val monthlyType: String = "day_of_month",  // "day_of_month" | "day_of_week"
    val monthlyDay: Int = 1,                   // 1-31, or 32 = "Last Day"
    val monthlyWeekOrdinal: Int = 1,           // 1-4 = 1st-4th, 5 = Last
    val monthlyDayOfWeek: Int = 2,             // Calendar.MONDAY (2) default
    val intervalMonths: Int = 1,               // repeat every N months

    // Multiple times per day: additional "HH:mm" strings (legacy)
    val extraTimes: List<String> = emptyList(),

    // Start anchor timestamp for multi-week and multi-month recurrence cycles
    val startMillis: Long = 0L,

    // When the reminder was first created (0 = unknown / legacy)
    val createdAt: Long = 0L,

    // Composable schedule rules (each with its own times + recurrence pattern)
    val schedules: List<ScheduleRule> = emptyList()
) {
    /**
     * Returns [schedules] if populated, or synthesizes a single [ScheduleRule]
     * from the legacy top-level fields for backward compatibility.
     */
    fun effectiveSchedules(): List<ScheduleRule> {
        if (schedules.isNotEmpty()) return schedules

        val normalizedFreq = when (frequency) {
            "Specific Days", "Days of the Week", "Daily / Weekly" -> "Weekly"
            else -> frequency
        }
        val reminderTime = this@Reminder.timeInMillis
        val ruleTimes = if (reminderTime > 0L) {
            val cal = Calendar.getInstance().apply { timeInMillis = reminderTime }
            val primary = String.format(
                Locale.US,
                "%02d:%02d",
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE)
            )
            listOf(primary) + extraTimes
        } else {
            extraTimes
        }
        return listOf(
            ScheduleRule(
                frequency = normalizedFreq,
                times = ruleTimes,
                oneTimeDateMillis = timeInMillis,
                customDays = customDays,
                intervalDays = intervalDays,
                intervalWeeks = intervalWeeks,
                monthlyType = monthlyType,
                monthlyDays = listOf(monthlyDay),
                monthlyWeekOrdinals = listOf(monthlyWeekOrdinal),
                monthlyDaysOfWeek = listOf(monthlyDayOfWeek),
                intervalMonths = intervalMonths,
                startMillis = startMillis
            )
        )
    }

    /** Returns true if at least one schedule rule is recurring (not "One-Time"). */
    fun isRecurring(): Boolean = effectiveSchedules().any { it.frequency != "One-Time" }

    companion object {
        /** Sentinel value for [monthlyDay] meaning "last day of the month". */
        const val LAST_DAY_OF_MONTH = 32

        /** Sentinel value for [monthlyWeekOrdinal] meaning "last occurrence". */
        const val LAST_WEEK_ORDINAL = 5
    }
}
