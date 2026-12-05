package com.example.notify.data

import android.content.Context
import com.example.notify.model.Reminder
import com.example.notify.scheduler.AlarmScheduler
import java.util.Calendar

/**
 * Inserts a diverse set of sample reminders for dashboard testing.
 * Does not delete existing reminders.
 */
object DemoData {

    /**
     * @return number of sample reminders added
     */
    fun seedSampleReminders(context: Context): Int {
        val now = System.currentTimeMillis()
        val samples = buildSamples(now)
        var nextId = (ReminderStorage.getAllReminders(context).maxOfOrNull { it.id } ?: 0) + 1

        samples.forEach { template ->
            val reminder = template.copy(id = nextId++)
            ReminderStorage.saveReminder(context, reminder)
            if (!reminder.isSnoozed && !reminder.isCompleted && reminder.isActive) {
                AlarmScheduler.schedule(context, reminder)
            }
        }
        return samples.size
    }

    private fun buildSamples(now: Long): List<Reminder> {
        val createdAt = now

        fun at(block: Calendar.() -> Unit): Long =
            Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                block()
            }.timeInMillis

        val dayStart = startOfDay(now)

        fun laterTodayOrTomorrow(hour: Int, minute: Int): Long {
            val candidate = at {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
            }
            return if (candidate > now) candidate else at {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
            }
        }

        fun minutesFromNowIfToday(minutes: Int, fallbackHour: Int, fallbackMinute: Int): Long {
            val candidate = now + minutes * 60 * 1000L
            val endOfToday = at {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
            }
            return if (candidate <= endOfToday) candidate else laterTodayOrTomorrow(fallbackHour, fallbackMinute)
        }

        return listOf(
            Reminder(
                id = 0,
                title = "[Sample] Call mom",
                desc = "One-time, within the next hour",
                timeInMillis = minutesFromNowIfToday(30, 23, 30),
                frequency = "One-Time",
                createdAt = createdAt
            ),
            Reminder(
                id = 0,
                title = "[Sample] Take evening meds",
                desc = "One-time later today",
                timeInMillis = minutesFromNowIfToday(120, 23, 15),
                frequency = "One-Time",
                createdAt = createdAt
            ),
            Reminder(
                id = 0,
                title = "[Sample] Dentist appointment",
                desc = "One-time tomorrow",
                timeInMillis = at {
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, 10)
                    set(Calendar.MINUTE, 0)
                },
                frequency = "One-Time",
                createdAt = createdAt
            ),
            Reminder(
                id = 0,
                title = "[Sample] Submit tax docs",
                desc = "One-time next week",
                timeInMillis = at {
                    add(Calendar.DAY_OF_YEAR, 7)
                    set(Calendar.HOUR_OF_DAY, 9)
                    set(Calendar.MINUTE, 30)
                },
                frequency = "One-Time",
                createdAt = createdAt
            ),
            Reminder(
                id = 0,
                title = "[Sample] Renew passport",
                desc = "One-time far future (2029)",
                timeInMillis = Calendar.getInstance().apply {
                    set(Calendar.YEAR, 2029)
                    set(Calendar.MONTH, Calendar.JUNE)
                    set(Calendar.DAY_OF_MONTH, 15)
                    set(Calendar.HOUR_OF_DAY, 11)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis,
                frequency = "One-Time",
                createdAt = createdAt
            ),
            Reminder(
                id = 0,
                title = "[Sample] Morning standup",
                desc = "Daily every day",
                timeInMillis = minutesFromNowIfToday(90, 9, 0),
                frequency = "Daily",
                customDays = (Calendar.SUNDAY..Calendar.SATURDAY).toList(),
                intervalDays = 1,
                startMillis = dayStart,
                createdAt = createdAt
            ),
            Reminder(
                id = 0,
                title = "[Sample] Drink water",
                desc = "Daily with multiple times",
                timeInMillis = laterTodayOrTomorrow(8, 0),
                frequency = "Daily",
                customDays = (Calendar.SUNDAY..Calendar.SATURDAY).toList(),
                extraTimes = listOf("12:00", "16:00", "20:00"),
                intervalDays = 1,
                startMillis = dayStart,
                createdAt = createdAt
            ),
            Reminder(
                id = 0,
                title = "[Sample] Gym",
                desc = "Weekly on Tue and Thu",
                timeInMillis = AlarmScheduler.getNextWeeklyMillis(
                    hour = 18,
                    minute = 0,
                    allowedDays = setOf(Calendar.TUESDAY, Calendar.THURSDAY),
                    intervalWeeks = 1,
                    startMillis = dayStart,
                    fromMillis = now
                ),
                frequency = "Weekly",
                customDays = listOf(Calendar.TUESDAY, Calendar.THURSDAY),
                intervalWeeks = 1,
                startMillis = dayStart,
                createdAt = createdAt
            ),
            Reminder(
                id = 0,
                title = "[Sample] Meal prep",
                desc = "Weekly on Sat and Sun",
                timeInMillis = AlarmScheduler.getNextWeeklyMillis(
                    hour = 11,
                    minute = 0,
                    allowedDays = setOf(Calendar.SATURDAY, Calendar.SUNDAY),
                    intervalWeeks = 1,
                    startMillis = dayStart,
                    fromMillis = now
                ),
                frequency = "Weekly",
                customDays = listOf(Calendar.SATURDAY, Calendar.SUNDAY),
                intervalWeeks = 1,
                startMillis = dayStart,
                createdAt = createdAt
            ),
            Reminder(
                id = 0,
                title = "[Sample] Pay rent",
                desc = "Monthly on the 1st",
                timeInMillis = AlarmScheduler.getNextMonthlyMillis(
                    hour = 10,
                    minute = 0,
                    reminder = Reminder(
                        id = 0, title = "", desc = "", timeInMillis = 0,
                        frequency = "Monthly",
                        monthlyType = "day_of_month",
                        monthlyDay = 1,
                        intervalMonths = 1,
                        startMillis = dayStart
                    ),
                    fromMillis = now
                ),
                frequency = "Monthly",
                monthlyType = "day_of_month",
                monthlyDay = 1,
                intervalMonths = 1,
                startMillis = dayStart,
                createdAt = createdAt
            ),
            Reminder(
                id = 0,
                title = "[Sample] Haircut",
                desc = "Monthly on the last Sunday",
                timeInMillis = AlarmScheduler.getNextMonthlyMillis(
                    hour = 10,
                    minute = 0,
                    reminder = Reminder(
                        id = 0, title = "", desc = "", timeInMillis = 0,
                        frequency = "Monthly",
                        monthlyType = "day_of_week",
                        monthlyWeekOrdinal = Reminder.LAST_WEEK_ORDINAL,
                        monthlyDayOfWeek = Calendar.SUNDAY,
                        intervalMonths = 1,
                        startMillis = dayStart
                    ),
                    fromMillis = now
                ),
                frequency = "Monthly",
                monthlyType = "day_of_week",
                monthlyWeekOrdinal = Reminder.LAST_WEEK_ORDINAL,
                monthlyDayOfWeek = Calendar.SUNDAY,
                intervalMonths = 1,
                startMillis = dayStart,
                createdAt = createdAt
            ),
            Reminder(
                id = 0,
                title = "[Sample] Reply to email",
                desc = "Snoozed sample — check Snoozed drawer",
                timeInMillis = now + 15 * 60 * 1000L,
                frequency = "One-Time",
                isSnoozed = true,
                createdAt = createdAt
            )
        )
    }

    private fun startOfDay(now: Long): Long =
        Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
}
