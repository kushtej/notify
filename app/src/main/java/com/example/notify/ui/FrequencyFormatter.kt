package com.example.notify.ui

import com.example.notify.model.Reminder
import com.example.notify.model.ScheduleRule
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Utility to format reminder recurrence and multiple time settings
 * into natural, grammatically correct English for UI display and detailed info banners.
 */
object FrequencyFormatter {

    private val ALL_WEEKDAYS = setOf(
        Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
        Calendar.THURSDAY, Calendar.FRIDAY
    )
    private val ALL_WEEKENDS = setOf(Calendar.SATURDAY, Calendar.SUNDAY)
    private val ALL_7_DAYS = ALL_WEEKDAYS + ALL_WEEKENDS
    private val ORDERED_DAYS = listOf(
        Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
        Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
    )

    fun formatWeekCycle(intervalWeeks: Int): String {
        return when (intervalWeeks) {
            1 -> "Every week"
            2 -> "Every other week"
            3 -> "Every 3rd week"
            else -> "Every ${formatOrdinal(intervalWeeks)} week"
        }
    }

    fun formatWeekCycleSentence(intervalWeeks: Int): String {
        return when (intervalWeeks) {
            1 -> "every week"
            2 -> "every other week"
            3 -> "every 3rd week"
            else -> "every ${formatOrdinal(intervalWeeks)} week"
        }
    }

    fun formatMonthCycle(intervalMonths: Int): String {
        return when (intervalMonths) {
            1 -> "Every month"
            2 -> "Every 2nd month"
            3 -> "Every 3rd month"
            4 -> "Every 4th month"
            6 -> "Every 6th month"
            12 -> "Every year"
            else -> "Every ${formatOrdinal(intervalMonths)} month"
        }
    }

    fun formatMonthCycleSentence(intervalMonths: Int): String {
        return when (intervalMonths) {
            1 -> "every month"
            2 -> "every 2nd month"
            3 -> "every 3rd month"
            4 -> "every 4th month"
            6 -> "every 6th month"
            12 -> "once a year"
            else -> "every ${formatOrdinal(intervalMonths)} month"
        }
    }

    fun formatFrequency(reminder: Reminder, is24Hour: Boolean = false): String {
        val schedules = reminder.effectiveSchedules()
        if (schedules.size <= 1) {
            return schedules.firstOrNull()?.let { formatScheduleRule(it) } ?: reminder.frequency
        }
        return schedules.joinToString("  •  ") { rule ->
            val pattern = formatScheduleRule(rule)
            val times = formatRuleTimes(rule.times, is24Hour)
            if (times.isNotEmpty()) "$pattern ($times)" else pattern
        }
    }

    fun formatScheduleRule(rule: ScheduleRule): String {
        return when (rule.frequency) {
            "One-Time" -> {
                if (rule.oneTimeDateMillis > 0L) {
                    SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(rule.oneTimeDateMillis))
                } else {
                    "One-Time"
                }
            }

            "Daily", "Specific Days", "Weekly", "Daily / Weekly", "Days of the Week" -> {
                val daysSet = rule.customDays.toSet()
                val intervalWeeks = rule.intervalWeeks
                val weekCycle = formatWeekCycle(intervalWeeks)

                when {
                    daysSet.isEmpty() || daysSet.containsAll(ALL_7_DAYS) -> {
                        if (intervalWeeks <= 1) "Every day"
                        else "$weekCycle (All days)"
                    }
                    daysSet == ALL_WEEKDAYS -> {
                        if (intervalWeeks <= 1) "Every weekday (Monday to Friday)"
                        else "$weekCycle on weekdays (Monday to Friday)"
                    }
                    daysSet == ALL_WEEKENDS -> {
                        if (intervalWeeks <= 1) "Every weekend (Saturday, Sunday)"
                        else "$weekCycle on weekends (Saturday, Sunday)"
                    }
                    daysSet.size == 1 && intervalWeeks == 2 -> {
                        val dayName = getFullDayName(daysSet.first())
                        "Every other $dayName"
                    }
                    else -> {
                        val orderedDays = ORDERED_DAYS
                            .filter { daysSet.contains(it) }
                            .map { getShortDayName(it) }
                        "$weekCycle on ${orderedDays.joinToString(", ")}"
                    }
                }
            }

            "Monthly" -> {
                val pattern = if (rule.monthlyType == "day_of_month") {
                    formatMonthlyDaysPattern(rule.monthlyDays)
                } else {
                    formatMonthlyWeekdayPattern(rule.monthlyWeekOrdinals, rule.monthlyDaysOfWeek)
                }
                val monthCycle = formatMonthCycle(rule.intervalMonths)
                "$monthCycle on $pattern"
            }

            else -> rule.frequency
        }
    }

    private fun formatMonthlyDaysPattern(days: List<Int>): String {
        val sorted = days.ifEmpty { listOf(1) }.distinct().sorted()
        val labels = sorted.map { d ->
            if (d >= Reminder.LAST_DAY_OF_MONTH) "last day" else formatOrdinal(d)
        }
        return "the ${joinNaturalAnd(labels, useAmpersandForTwo = true)}"
    }

    private fun formatMonthlyWeekdayPattern(ordinals: List<Int>, daysOfWeek: List<Int>): String {
        val sortedOrds = ordinals.ifEmpty { listOf(1) }.distinct().sorted()
        val ordText = joinNaturalAnd(
            sortedOrds.map { ord ->
                when (ord) {
                    1 -> "1st"; 2 -> "2nd"; 3 -> "3rd"; 4 -> "4th"
                    Reminder.LAST_WEEK_ORDINAL -> "last"
                    else -> "${ord}th"
                }
            },
            useAmpersandForTwo = true
        )

        val daysSet = daysOfWeek.ifEmpty { listOf(Calendar.TUESDAY) }.toSet()
        val orderedFull = ORDERED_DAYS.filter { daysSet.contains(it) }.map { getFullDayName(it) }
        val daysText = when {
            daysSet.containsAll(ALL_7_DAYS) -> "day (Mon–Sun)"
            orderedFull.size == 1 -> orderedFull.first()
            orderedFull.size == 2 -> "${orderedFull[0]} & ${orderedFull[1]}"
            else -> ORDERED_DAYS.filter { daysSet.contains(it) }.joinToString(", ") { getShortDayName(it) }
        }
        return "the $ordText $daysText"
    }

    private fun joinNaturalAnd(items: List<String>, useAmpersandForTwo: Boolean = false): String = when (items.size) {
        0 -> ""
        1 -> items[0]
        2 -> if (useAmpersandForTwo) "${items[0]} & ${items[1]}" else "${items[0]} and ${items[1]}"
        else -> "${items.dropLast(1).joinToString(", ")}, and ${items.last()}"
    }

    fun formatRuleTimes(times: List<String>, is24Hour: Boolean = false): String {
        return times.mapNotNull { t ->
            val parts = t.split(":")
            if (parts.size != 2) return@mapNotNull null
            val h = parts[0].toIntOrNull() ?: return@mapNotNull null
            val m = parts[1].toIntOrNull() ?: return@mapNotNull null
            formatHourMinute(h, m, is24Hour)
        }.joinToString(", ")
    }

    fun formatAllTimes(
        primaryTimeMillis: Long,
        extraTimes: List<String>,
        is24Hour: Boolean = false
    ): String {
        val list = mutableListOf<String>()
        val cal = Calendar.getInstance().apply { timeInMillis = primaryTimeMillis }
        list.add(formatHourMinute(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), is24Hour))
        extraTimes.forEach { extra ->
            val parts = extra.split(":")
            if (parts.size == 2) {
                val h = parts[0].toIntOrNull() ?: 0
                val m = parts[1].toIntOrNull() ?: 0
                list.add(formatHourMinute(h, m, is24Hour))
            }
        }
        return list.joinToString(", ")
    }

    fun formatTimesDescription(
        primaryHour: Int,
        primaryMinute: Int,
        extraTimes: List<String>,
        is24Hour: Boolean = false
    ): String {
        val times = mutableListOf<String>()
        if (primaryHour in 0..23 && primaryMinute in 0..59) {
            times.add(formatHourMinute(primaryHour, primaryMinute, is24Hour))
        }
        extraTimes.forEach { extra ->
            val parts = extra.split(":")
            if (parts.size == 2) {
                val h = parts[0].toIntOrNull() ?: 0
                val m = parts[1].toIntOrNull() ?: 0
                times.add(formatHourMinute(h, m, is24Hour))
            }
        }
        return when (times.size) {
            0 -> ""
            1 -> "at ${times[0]}"
            2 -> "at ${times[0]} and ${times[1]}"
            else -> "at ${times.dropLast(1).joinToString(", ")}, and ${times.last()}"
        }
    }

    fun getDaysScheduleExplanation(
        selectedDays: Set<Int>,
        intervalWeeks: Int,
        primaryHour: Int,
        primaryMinute: Int,
        extraTimes: List<String>,
        startDateMillis: Long? = null,
        is24Hour: Boolean = false
    ): String {
        val timesDesc = formatTimesDescription(primaryHour, primaryMinute, extraTimes, is24Hour)

        if (timesDesc.isEmpty()) {
            return "Please add at least one notification time."
        }

        if (selectedDays.isEmpty()) {
            return "Please select at least one day for the notification to trigger."
        }

        val weekCycleSentence = formatWeekCycleSentence(intervalWeeks)

        val baseMsg = when {
            selectedDays.containsAll(ALL_7_DAYS) -> {
                if (intervalWeeks <= 1) "Notification will trigger every day $timesDesc."
                else "Notification will trigger $weekCycleSentence across all days $timesDesc."
            }
            selectedDays == ALL_WEEKDAYS -> {
                if (intervalWeeks <= 1) "Notification will trigger every weekday (Monday to Friday) $timesDesc."
                else "Notification will trigger $weekCycleSentence on weekdays (Monday to Friday) $timesDesc."
            }
            selectedDays == ALL_WEEKENDS -> {
                if (intervalWeeks <= 1) "Notification will trigger every weekend (Saturday, Sunday) $timesDesc."
                else "Notification will trigger $weekCycleSentence on weekends (Saturday, Sunday) $timesDesc."
            }
            selectedDays.size == 1 -> {
                val dayName = getFullDayName(selectedDays.first())
                "Notification will trigger $weekCycleSentence on $dayName $timesDesc."
            }
            else -> {
                val ordered = listOf(
                    Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                    Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
                ).filter { selectedDays.contains(it) }.map { getFullDayName(it) }

                val formattedDays = when (ordered.size) {
                    2 -> "${ordered[0]} and ${ordered[1]}"
                    else -> "${ordered.dropLast(1).joinToString(", ")}, and ${ordered.last()}"
                }

                "Notification will trigger $weekCycleSentence on $formattedDays $timesDesc."
            }
        }

        return if (startDateMillis != null && intervalWeeks > 1) {
            val startPrefix = formatStartWeekPrefix(startDateMillis)
            baseMsg.removeSuffix(".") + ", $startPrefix."
        } else {
            baseMsg
        }
    }

    fun getMonthlyScheduleExplanation(
        monthlyType: String,
        monthlyDay: Int,
        weekOrdinal: Int,
        dayOfWeek: Int,
        intervalMonths: Int,
        primaryHour: Int,
        primaryMinute: Int,
        extraTimes: List<String>,
        startDateMillis: Long? = null,
        is24Hour: Boolean = false
    ): String = getMonthlyScheduleExplanation(
        monthlyType = monthlyType,
        monthlyDays = setOf(monthlyDay),
        weekOrdinals = setOf(weekOrdinal),
        daysOfWeek = setOf(dayOfWeek),
        intervalMonths = intervalMonths,
        primaryHour = primaryHour,
        primaryMinute = primaryMinute,
        extraTimes = extraTimes,
        startDateMillis = startDateMillis,
        is24Hour = is24Hour
    )

    fun getMonthlyScheduleExplanation(
        monthlyType: String,
        monthlyDays: Set<Int>,
        weekOrdinals: Set<Int>,
        daysOfWeek: Set<Int>,
        intervalMonths: Int,
        primaryHour: Int,
        primaryMinute: Int,
        extraTimes: List<String>,
        startDateMillis: Long? = null,
        is24Hour: Boolean = false
    ): String {
        val timesDesc = formatTimesDescription(primaryHour, primaryMinute, extraTimes, is24Hour)
        if (timesDesc.isEmpty()) {
            return "Please add at least one notification time."
        }

        val cycle = formatMonthCycleSentence(intervalMonths)

        val baseMsg = if (monthlyType == "day_of_month") {
            if (monthlyDays.isEmpty()) {
                return "Please select at least one date of the month."
            }
            val sorted = monthlyDays.sorted()
            if (sorted.size == 1) {
                val single = sorted.first()
                when {
                    single == Reminder.LAST_DAY_OF_MONTH && intervalMonths == 12 ->
                        "Notification will trigger once a year on the last day of the month $timesDesc."
                    single == Reminder.LAST_DAY_OF_MONTH ->
                        "Notification will trigger on the last day of $cycle (automatically adjusting for 28, 29, 30, or 31 days) $timesDesc."
                    single == 31 && intervalMonths == 12 ->
                        "Notification will trigger once a year on the 31st (or the last day in shorter months) $timesDesc."
                    single == 31 ->
                        "Notification will trigger on the 31st of $cycle (or the last day in shorter months) $timesDesc."
                    intervalMonths == 12 ->
                        "Notification will trigger once a year on the ${formatOrdinal(single)} $timesDesc."
                    else ->
                        "Notification will trigger on the ${formatOrdinal(single)} of $cycle $timesDesc."
                }
            } else {
                val labels = sorted.map { d ->
                    if (d >= Reminder.LAST_DAY_OF_MONTH) "last day" else formatOrdinal(d)
                }
                val joined = joinNaturalAnd(labels, useAmpersandForTwo = false)
                if (intervalMonths == 12) {
                    "Notification will trigger once a year on the $joined $timesDesc."
                } else {
                    "Notification will trigger on the $joined of $cycle $timesDesc."
                }
            }
        } else {
            if (weekOrdinals.isEmpty()) {
                return "Please select at least one occurrence (e.g., 1st, Last)."
            }
            if (daysOfWeek.isEmpty()) {
                return "Please select at least one day for the notification to trigger."
            }
            val ordText = joinNaturalAnd(
                weekOrdinals.sorted().map { ord ->
                    when (ord) {
                        1 -> "first"
                        2 -> "second"
                        3 -> "third"
                        4 -> "fourth"
                        else -> "last"
                    }
                },
                useAmpersandForTwo = false
            )
            val orderedFull = ORDERED_DAYS.filter { daysOfWeek.contains(it) }.map { getFullDayName(it) }
            val dayText = if (daysOfWeek.containsAll(ALL_7_DAYS)) {
                "day (Monday to Sunday)"
            } else {
                joinNaturalAnd(orderedFull, useAmpersandForTwo = false)
            }
            if (intervalMonths == 12) {
                "Notification will trigger once a year on the $ordText $dayText $timesDesc."
            } else {
                "Notification will trigger on the $ordText $dayText of $cycle $timesDesc."
            }
        }

        return if (startDateMillis != null && intervalMonths > 1) {
            val startPrefix = formatStartMonthPrefix(startDateMillis)
            baseMsg.removeSuffix(".") + ", $startPrefix."
        } else {
            baseMsg
        }
    }

    fun getScheduleRuleExplanation(rule: ScheduleRule, is24Hour: Boolean = false): String {
        val primaryParts = rule.times.firstOrNull()?.split(":")
        val primaryH = primaryParts?.getOrNull(0)?.toIntOrNull() ?: -1
        val primaryM = primaryParts?.getOrNull(1)?.toIntOrNull() ?: -1
        val extraTimes = if (rule.times.size > 1) rule.times.drop(1) else emptyList()

        return when (rule.frequency) {
            "One-Time" -> getOneTimeExplanation(
                dateMillis = if (rule.oneTimeDateMillis > 0L) rule.oneTimeDateMillis else System.currentTimeMillis(),
                primaryHour = primaryH,
                primaryMinute = primaryM,
                extraTimes = extraTimes,
                is24Hour = is24Hour
            )
            "Daily", "Specific Days", "Weekly", "Daily / Weekly", "Days of the Week" -> getDaysScheduleExplanation(
                selectedDays = rule.customDays.toSet(),
                intervalWeeks = rule.intervalWeeks,
                primaryHour = primaryH,
                primaryMinute = primaryM,
                extraTimes = extraTimes,
                startDateMillis = rule.startMillis.takeIf { it > 0L },
                is24Hour = is24Hour
            )
            "Monthly" -> getMonthlyScheduleExplanation(
                monthlyType = rule.monthlyType,
                monthlyDays = rule.monthlyDays.toSet(),
                weekOrdinals = rule.monthlyWeekOrdinals.toSet(),
                daysOfWeek = rule.monthlyDaysOfWeek.toSet(),
                intervalMonths = rule.intervalMonths,
                primaryHour = primaryH,
                primaryMinute = primaryM,
                extraTimes = extraTimes,
                startDateMillis = rule.startMillis.takeIf { it > 0L },
                is24Hour = is24Hour
            )
            else -> ""
        }
    }

    private fun formatStartWeekPrefix(startDateMillis: Long): String {
        val startWeek = com.example.notify.scheduler.AlarmScheduler.getStartOfWeek(startDateMillis)
        val currentWeek = com.example.notify.scheduler.AlarmScheduler.getStartOfWeek(System.currentTimeMillis())
        val diffWeeks = ((startWeek.timeInMillis - currentWeek.timeInMillis) / (7L * 24 * 3600 * 1000)).toInt()
        val dateStr = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date(startDateMillis))
        return when {
            diffWeeks <= 0 -> "starting this week ($dateStr)"
            diffWeeks == 1 -> "starting next week ($dateStr)"
            diffWeeks == 2 -> "starting the week after next ($dateStr)"
            else -> "starting $dateStr"
        }
    }

    private fun formatStartMonthPrefix(startDateMillis: Long): String {
        val startCal = Calendar.getInstance().apply { timeInMillis = startDateMillis }
        val nowCal = Calendar.getInstance()
        val diffMonths = (startCal.get(Calendar.YEAR) - nowCal.get(Calendar.YEAR)) * 12 + (startCal.get(Calendar.MONTH) - nowCal.get(Calendar.MONTH))
        val monthStr = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(startDateMillis))
        val dateStr = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date(startDateMillis))
        return when {
            diffMonths <= 0 -> "starting this month in $monthStr ($dateStr)"
            diffMonths == 1 -> "starting next month in $monthStr ($dateStr)"
            diffMonths == 2 -> "starting in 2 months in $monthStr ($dateStr)"
            else -> "starting in $monthStr ($dateStr)"
        }
    }

    fun getOneTimeExplanation(
        dateMillis: Long,
        primaryHour: Int,
        primaryMinute: Int,
        extraTimes: List<String>,
        is24Hour: Boolean = false
    ): String {
        val timesDesc = formatTimesDescription(primaryHour, primaryMinute, extraTimes, is24Hour)
        if (timesDesc.isEmpty()) {
            return "Please add at least one notification time."
        }
        val dateStr = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date(dateMillis))
        return "Notification will trigger once on $dateStr $timesDesc."
    }

    private fun formatHourMinute(hour: Int, minute: Int, is24Hour: Boolean = false): String =
        DateTimeFormats.formatTime(hour, minute, is24Hour)

    fun formatOrdinal(n: Int): String {
        if (n in 11..13) return "${n}th"
        return when (n % 10) {
            1 -> "${n}st"
            2 -> "${n}nd"
            3 -> "${n}rd"
            else -> "${n}th"
        }
    }

    fun getShortDayName(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.MONDAY -> "Mon"
        Calendar.TUESDAY -> "Tue"
        Calendar.WEDNESDAY -> "Wed"
        Calendar.THURSDAY -> "Thu"
        Calendar.FRIDAY -> "Fri"
        Calendar.SATURDAY -> "Sat"
        Calendar.SUNDAY -> "Sun"
        else -> ""
    }

    fun getFullDayName(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.MONDAY -> "Monday"
        Calendar.TUESDAY -> "Tuesday"
        Calendar.WEDNESDAY -> "Wednesday"
        Calendar.THURSDAY -> "Thursday"
        Calendar.FRIDAY -> "Friday"
        Calendar.SATURDAY -> "Saturday"
        Calendar.SUNDAY -> "Sunday"
        else -> ""
    }
}
