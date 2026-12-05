package com.example.notify

import com.example.notify.data.ReminderStorage
import com.example.notify.model.Reminder
import com.example.notify.model.ScheduleRule
import com.example.notify.scheduler.AlarmScheduler
import com.example.notify.ui.FrequencyFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class FrequencyTest {

    @Test
    fun testDailyIntervalCalculation() {
        val next1 = AlarmScheduler.getNextDailyMillis(14, 0, 1)
        val cal1 = Calendar.getInstance().apply { timeInMillis = next1 }
        assertEquals(14, cal1.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal1.get(Calendar.MINUTE))
        assertTrue(next1 > System.currentTimeMillis())

        val next2 = AlarmScheduler.getNextDailyMillis(14, 0, 2)
        val cal2 = Calendar.getInstance().apply { timeInMillis = next2 }
        assertEquals(14, cal2.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal2.get(Calendar.MINUTE))
        assertTrue(next2 > System.currentTimeMillis())
    }

    @Test
    fun testWeeklyIntervalSingleDay() {
        // Schedule every other Tuesday (interval = 2)
        val next = AlarmScheduler.getNextWeeklyMillis(10, 0, setOf(Calendar.TUESDAY), intervalWeeks = 2)
        val cal = Calendar.getInstance().apply { timeInMillis = next }
        assertEquals(Calendar.TUESDAY, cal.get(Calendar.DAY_OF_WEEK))
        assertEquals(10, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
        assertTrue(next > System.currentTimeMillis())
    }

    @Test
    fun testWeeklyMultipleDays() {
        // Schedule Mon, Wed, Fri
        val days = setOf(Calendar.MONDAY, Calendar.WEDNESDAY, Calendar.FRIDAY)
        val next = AlarmScheduler.getNextWeeklyMillis(9, 30, days, intervalWeeks = 1)
        val cal = Calendar.getInstance().apply { timeInMillis = next }
        assertTrue(days.contains(cal.get(Calendar.DAY_OF_WEEK)))
        assertEquals(9, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, cal.get(Calendar.MINUTE))
        assertTrue(next > System.currentTimeMillis())
    }

    @Test
    fun testMonthlyDayOfMonth() {
        // 1st of month (e.g. rent)
        val reminderRent = Reminder(
            id = 1,
            title = "Pay Rent",
            desc = "",
            timeInMillis = 0,
            frequency = "Monthly",
            monthlyType = "day_of_month",
            monthlyDay = 1,
            intervalMonths = 1
        )
        val nextRent = AlarmScheduler.getNextMonthlyMillis(9, 0, reminderRent)
        val calRent = Calendar.getInstance().apply { timeInMillis = nextRent }
        assertEquals(1, calRent.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, calRent.get(Calendar.HOUR_OF_DAY))
        assertTrue(nextRent > System.currentTimeMillis())

        // 10th of month (e.g. Netflix)
        val reminderNetflix = Reminder(
            id = 2,
            title = "Netflix",
            desc = "",
            timeInMillis = 0,
            frequency = "Monthly",
            monthlyType = "day_of_month",
            monthlyDay = 10,
            intervalMonths = 1
        )
        val nextNetflix = AlarmScheduler.getNextMonthlyMillis(12, 0, reminderNetflix)
        val calNetflix = Calendar.getInstance().apply { timeInMillis = nextNetflix }
        assertEquals(10, calNetflix.get(Calendar.DAY_OF_MONTH))
        assertEquals(12, calNetflix.get(Calendar.HOUR_OF_DAY))
        assertTrue(nextNetflix > System.currentTimeMillis())
    }

    @Test
    fun testMonthlyLastDayOfMonth() {
        // Last day of month (sentinel = 32)
        val reminderLastDay = Reminder(
            id = 3,
            title = "Credit Card Settlement",
            desc = "",
            timeInMillis = 0,
            frequency = "Monthly",
            monthlyType = "day_of_month",
            monthlyDay = Reminder.LAST_DAY_OF_MONTH,
            intervalMonths = 1
        )
        val next = AlarmScheduler.getNextMonthlyMillis(18, 0, reminderLastDay)
        val cal = Calendar.getInstance().apply { timeInMillis = next }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        assertEquals(maxDay, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(18, cal.get(Calendar.HOUR_OF_DAY))
        assertTrue(next > System.currentTimeMillis())
    }

    @Test
    fun testMonthlyOrdinalWeekday() {
        // 2nd Tuesday of month (e.g. Sprint end)
        val reminderSprint = Reminder(
            id = 4,
            title = "Sprint End",
            desc = "",
            timeInMillis = 0,
            frequency = "Monthly",
            monthlyType = "day_of_week",
            monthlyWeekOrdinal = 2,
            monthlyDayOfWeek = Calendar.TUESDAY,
            intervalMonths = 1
        )
        val nextSprint = AlarmScheduler.getNextMonthlyMillis(17, 0, reminderSprint)
        val calSprint = Calendar.getInstance().apply { timeInMillis = nextSprint }
        assertEquals(Calendar.TUESDAY, calSprint.get(Calendar.DAY_OF_WEEK))
        assertEquals(2, calSprint.get(Calendar.DAY_OF_WEEK_IN_MONTH))
        assertEquals(17, calSprint.get(Calendar.HOUR_OF_DAY))
        assertTrue(nextSprint > System.currentTimeMillis())

        // Last Friday of month (e.g. Retro)
        val reminderRetro = Reminder(
            id = 5,
            title = "Team Retro",
            desc = "",
            timeInMillis = 0,
            frequency = "Monthly",
            monthlyType = "day_of_week",
            monthlyWeekOrdinal = Reminder.LAST_WEEK_ORDINAL,
            monthlyDayOfWeek = Calendar.FRIDAY,
            intervalMonths = 1
        )
        val nextRetro = AlarmScheduler.getNextMonthlyMillis(16, 0, reminderRetro)
        val calRetro = Calendar.getInstance().apply { timeInMillis = nextRetro }
        assertEquals(Calendar.FRIDAY, calRetro.get(Calendar.DAY_OF_WEEK))
        // Verify it is indeed the last Friday of that month
        val checkNextWeek = (calRetro.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 7) }
        assertTrue(checkNextWeek.get(Calendar.MONTH) != calRetro.get(Calendar.MONTH))
        assertTrue(nextRetro > System.currentTimeMillis())
    }

    @Test
    fun testFrequencyFormatterOutputs() {
        // Daily (all 7 days or default)
        val daily1 = Reminder(1, "Daily", "", 0, "Daily", customDays = listOf(
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
            Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
        ))
        assertEquals("Every day", FrequencyFormatter.formatFrequency(daily1))

        // Mon, Tue, Wed
        val monTueWed = Reminder(
            2, "Work Days", "", 0, "Specific Days",
            customDays = listOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY)
        )
        assertEquals("Every week on Mon, Tue, Wed", FrequencyFormatter.formatFrequency(monTueWed))

        // Weekdays with brackets
        val weekdays = Reminder(
            3, "Weekdays", "", 0, "Specific Days",
            customDays = listOf(
                Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                Calendar.THURSDAY, Calendar.FRIDAY
            )
        )
        assertEquals("Every weekday (Monday to Friday)", FrequencyFormatter.formatFrequency(weekdays))

        // Weekends with brackets
        val weekends = Reminder(
            4, "Weekends", "", 0, "Specific Days",
            customDays = listOf(Calendar.SATURDAY, Calendar.SUNDAY)
        )
        assertEquals("Every weekend (Saturday, Sunday)", FrequencyFormatter.formatFrequency(weekends))

        // Every other Tuesday
        val biweeklyTue = Reminder(
            5, "Sprint Planning", "", 0, "Specific Days",
            customDays = listOf(Calendar.TUESDAY),
            intervalWeeks = 2
        )
        assertEquals("Every other Tuesday", FrequencyFormatter.formatFrequency(biweeklyTue))

        // Every 3rd week on Mon
        val triweeklyMon = Reminder(
            6, "Client Sync", "", 0, "Specific Days",
            customDays = listOf(Calendar.MONDAY),
            intervalWeeks = 3
        )
        assertEquals("Every 3rd week on Mon", FrequencyFormatter.formatFrequency(triweeklyMon))

        // Monthly Day of Month: Rent on 1st
        val rent = Reminder(
            7, "Rent", "", 0, "Monthly",
            monthlyType = "day_of_month",
            monthlyDay = 1,
            intervalMonths = 1
        )
        assertEquals("Every month on the 1st", FrequencyFormatter.formatFrequency(rent))

        // Monthly Last Day
        val lastDay = Reminder(
            8, "Last Day", "", 0, "Monthly",
            monthlyType = "day_of_month",
            monthlyDay = Reminder.LAST_DAY_OF_MONTH,
            intervalMonths = 1
        )
        assertEquals("Every month on the last day", FrequencyFormatter.formatFrequency(lastDay))

        // Monthly Ordinal Weekday: 2nd Tuesday
        val sprint = Reminder(
            9, "Sprint", "", 0, "Monthly",
            monthlyType = "day_of_week",
            monthlyWeekOrdinal = 2,
            monthlyDayOfWeek = Calendar.TUESDAY,
            intervalMonths = 1
        )
        assertEquals("Every month on the 2nd Tuesday", FrequencyFormatter.formatFrequency(sprint))

        // Every 2nd month
        val biMonthly = Reminder(
            10, "Bimonthly Review", "", 0, "Monthly",
            monthlyType = "day_of_month",
            monthlyDay = 1,
            intervalMonths = 2
        )
        assertEquals("Every 2nd month on the 1st", FrequencyFormatter.formatFrequency(biMonthly))

        // Every 4th month
        val fourMonthly = Reminder(
            11, "Quad Monthly", "", 0, "Monthly",
            monthlyType = "day_of_month",
            monthlyDay = 10,
            intervalMonths = 4
        )
        assertEquals("Every 4th month on the 10th", FrequencyFormatter.formatFrequency(fourMonthly))

        // Every 6th month
        val semiAnnual = Reminder(
            12, "Semi Annual", "", 0, "Monthly",
            monthlyType = "day_of_month",
            monthlyDay = 15,
            intervalMonths = 6
        )
        assertEquals("Every 6th month on the 15th", FrequencyFormatter.formatFrequency(semiAnnual))

        // Every year
        val yearly = Reminder(
            13, "Annual Subscription", "", 0, "Monthly",
            monthlyType = "day_of_month",
            monthlyDay = 1,
            intervalMonths = 12
        )
        assertEquals("Every year on the 1st", FrequencyFormatter.formatFrequency(yearly))
    }

    @Test
    fun testDetailedExplanations() {
        val daysMonWed = setOf(Calendar.MONDAY, Calendar.WEDNESDAY)

        // Every other week on Monday and Wednesday at 9:00 AM
        val exp1 = FrequencyFormatter.getDaysScheduleExplanation(daysMonWed, 2, 9, 0, emptyList())
        assertEquals("Notification will trigger every other week on Monday and Wednesday at 9:00 AM.", exp1)

        // Every 3rd week on Monday and Wednesday at 9:00 AM
        val exp2 = FrequencyFormatter.getDaysScheduleExplanation(daysMonWed, 3, 9, 0, emptyList())
        assertEquals("Notification will trigger every 3rd week on Monday and Wednesday at 9:00 AM.", exp2)

        // Weekdays at 9:00 AM
        val weekdays = setOf(
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
            Calendar.THURSDAY, Calendar.FRIDAY
        )
        val expWeekdays = FrequencyFormatter.getDaysScheduleExplanation(weekdays, 1, 9, 0, emptyList())
        assertEquals("Notification will trigger every weekday (Monday to Friday) at 9:00 AM.", expWeekdays)

        // Weekends at 9:00 AM
        val weekends = setOf(Calendar.SATURDAY, Calendar.SUNDAY)
        val expWeekends = FrequencyFormatter.getDaysScheduleExplanation(weekends, 1, 9, 0, emptyList())
        assertEquals("Notification will trigger every weekend (Saturday, Sunday) at 9:00 AM.", expWeekends)

        // Every day at 9:00 AM
        val allDays = weekdays + weekends
        val expAll = FrequencyFormatter.getDaysScheduleExplanation(allDays, 1, 9, 0, emptyList())
        assertEquals("Notification will trigger every day at 9:00 AM.", expAll)

        // Monthly 2nd month
        val expMonth2 = FrequencyFormatter.getMonthlyScheduleExplanation("day_of_month", 1, 1, 2, 2, 9, 0, emptyList())
        assertEquals("Notification will trigger on the 1st of every 2nd month at 9:00 AM.", expMonth2)

        // Monthly 4th month
        val expMonth4 = FrequencyFormatter.getMonthlyScheduleExplanation("day_of_month", 1, 1, 2, 4, 9, 0, emptyList())
        assertEquals("Notification will trigger on the 1st of every 4th month at 9:00 AM.", expMonth4)

        // Monthly 6th month
        val expMonth6 = FrequencyFormatter.getMonthlyScheduleExplanation("day_of_month", 1, 1, 2, 6, 9, 0, emptyList())
        assertEquals("Notification will trigger on the 1st of every 6th month at 9:00 AM.", expMonth6)
    }

    @Test
    fun testFormatAllTimes() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
        }
        val extra = listOf("14:30", "20:15")
        val formatted = FrequencyFormatter.formatAllTimes(cal.timeInMillis, extra)
        assertEquals("9:00 AM, 2:30 PM, 8:15 PM", formatted)
    }

    @Test
    fun testCountRemindersInJson() {
        val rawArray = """[{"id":1,"title":"Test 1"},{"id":2,"title":"Test 2"}]"""
        assertEquals(2, com.example.notify.data.ReminderStorage.countRemindersInJson(rawArray))

        val wrappedObj = """{"app":"Notify","count":1,"reminders":[{"id":1,"title":"Wrapped"}]}"""
        assertEquals(1, com.example.notify.data.ReminderStorage.countRemindersInJson(wrappedObj))

        val emptyJson = "[]"
        assertEquals(0, com.example.notify.data.ReminderStorage.countRemindersInJson(emptyJson))

        val invalid = "not a json"
        assertEquals(0, com.example.notify.data.ReminderStorage.countRemindersInJson(invalid))
    }

    @Test
    fun testTriggersOnDate() {
        val testCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.OCTOBER)
            set(Calendar.DAY_OF_MONTH, 10)
        }

        // Daily reminder always triggers on any date
        val daily = Reminder(id = 1, title = "Daily", desc = "", timeInMillis = 0, frequency = "Daily")
        assertTrue(com.example.notify.ui.screens.triggersOnDate(daily, testCal))

        // Weekly reminder with Saturday triggers on Saturday Oct 10, 2026 (Oct 10, 2026 is a Saturday!)
        val weeklySat = Reminder(
            id = 2, title = "Weekly Sat", desc = "", timeInMillis = 0,
            frequency = "Weekly", customDays = listOf(Calendar.SATURDAY)
        )
        assertTrue(com.example.notify.ui.screens.triggersOnDate(weeklySat, testCal))

        // Weekly reminder with Monday does not trigger on Saturday
        val weeklyMon = Reminder(
            id = 3, title = "Weekly Mon", desc = "", timeInMillis = 0,
            frequency = "Weekly", customDays = listOf(Calendar.MONDAY)
        )
        org.junit.Assert.assertFalse(com.example.notify.ui.screens.triggersOnDate(weeklyMon, testCal))

        // One-time for today
        val oneTimeToday = Reminder(
            id = 4, title = "One Time Today", desc = "",
            timeInMillis = testCal.timeInMillis, frequency = "One-Time"
        )
        assertTrue(com.example.notify.ui.screens.triggersOnDate(oneTimeToday, testCal))

        // One-time for tomorrow
        val futureCal = (testCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 2) }
        val oneTimeFuture = Reminder(
            id = 5, title = "One Time Future", desc = "",
            timeInMillis = futureCal.timeInMillis, frequency = "One-Time"
        )
        org.junit.Assert.assertFalse(com.example.notify.ui.screens.triggersOnDate(oneTimeFuture, testCal))
        assertTrue(com.example.notify.ui.screens.isUpcomingOneTime(oneTimeFuture, testCal))
    }

    @Test
    fun testTriggersWithinOneHour() {
        val now = 1000000000000L

        // Triggering in 30 minutes (1800000 ms) -> within 1 hour
        val in30Mins = Reminder(
            id = 10, title = "Soon", desc = "",
            timeInMillis = now + 1800000L, frequency = "One-Time"
        )
        assertTrue(com.example.notify.ui.screens.triggersWithinOneHour(in30Mins, now))

        // Triggering in 2 hours (7200000 ms) -> NOT within 1 hour
        val in2Hours = Reminder(
            id = 11, title = "Later", desc = "",
            timeInMillis = now + 7200000L, frequency = "One-Time"
        )
        org.junit.Assert.assertFalse(com.example.notify.ui.screens.triggersWithinOneHour(in2Hours, now))

        // Triggering in the past -> NOT within 1 hour
        val inPast = Reminder(
            id = 12, title = "Past", desc = "",
            timeInMillis = now - 5000L, frequency = "One-Time"
        )
        org.junit.Assert.assertFalse(com.example.notify.ui.screens.triggersWithinOneHour(inPast, now))
    }

    @Test
    fun testNextTriggerBuckets() {
        val nowCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.NOVEMBER)
            set(Calendar.DAY_OF_MONTH, 29)
            set(Calendar.HOUR_OF_DAY, 22)
            set(Calendar.MINUTE, 41)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // Any time today (even already passed) → Today
        val pastToday = Reminder(
            id = 20, title = "Past Today", desc = "",
            timeInMillis = (nowCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 22)
                set(Calendar.MINUTE, 0)
            }.timeInMillis,
            frequency = "One-Time"
        )
        assertTrue(com.example.notify.ui.screens.isNextTriggerToday(pastToday, nowCal))
        org.junit.Assert.assertFalse(com.example.notify.ui.screens.isLater(pastToday, nowCal))

        // Later today → Today
        val laterToday = Reminder(
            id = 21, title = "Later Today", desc = "",
            timeInMillis = (nowCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 30)
            }.timeInMillis,
            frequency = "One-Time"
        )
        assertTrue(com.example.notify.ui.screens.isNextTriggerToday(laterToday, nowCal))
        org.junit.Assert.assertFalse(com.example.notify.ui.screens.isLater(laterToday, nowCal))

        // Tomorrow → Later
        val tomorrow = Reminder(
            id = 22, title = "Tomorrow", desc = "",
            timeInMillis = (nowCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 10)
            }.timeInMillis,
            frequency = "Daily"
        )
        org.junit.Assert.assertFalse(
            com.example.notify.ui.screens.isNextTriggerToday(tomorrow, nowCal)
        )
        assertTrue(com.example.notify.ui.screens.isLater(tomorrow, nowCal))

        // Far future (2029) → Later, not Today
        val farFuture = Reminder(
            id = 23, title = "2029", desc = "",
            timeInMillis = Calendar.getInstance().apply {
                set(Calendar.YEAR, 2029)
                set(Calendar.MONTH, Calendar.JUNE)
                set(Calendar.DAY_OF_MONTH, 15)
                set(Calendar.HOUR_OF_DAY, 10)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis,
            frequency = "One-Time"
        )
        org.junit.Assert.assertFalse(
            com.example.notify.ui.screens.isNextTriggerToday(farFuture, nowCal)
        )
        assertTrue(com.example.notify.ui.screens.isLater(farFuture, nowCal))
        assertTrue(com.example.notify.ui.screens.isUpcomingOneTime(farFuture, nowCal))
    }

    @Test
    fun testWeeklyIntervalStartingWeekAfterNext() {
        val now = System.currentTimeMillis()
        val currentMonday = AlarmScheduler.getStartOfWeek(now)

        // Target: Every other Tuesday (interval = 2)
        // Set start week to week after next (2 weeks ahead)
        val weekAfterNextMonday = (currentMonday.clone() as Calendar).apply {
            add(Calendar.WEEK_OF_YEAR, 2)
        }

        val firstTrigger = AlarmScheduler.getNextWeeklyMillis(
            hour = 10,
            minute = 0,
            allowedDays = setOf(Calendar.TUESDAY),
            intervalWeeks = 2,
            startMillis = weekAfterNextMonday.timeInMillis,
            fromMillis = now
        )

        val cal1 = Calendar.getInstance().apply { timeInMillis = firstTrigger }
        assertEquals(Calendar.TUESDAY, cal1.get(Calendar.DAY_OF_WEEK))
        assertEquals(10, cal1.get(Calendar.HOUR_OF_DAY))
        val diffWeeks1 = ((AlarmScheduler.getStartOfWeek(firstTrigger).timeInMillis - currentMonday.timeInMillis) / (7L * 24 * 3600 * 1000)).toInt()
        assertEquals(2, diffWeeks1)

        // Next occurrence after firstTrigger
        val secondTrigger = AlarmScheduler.getNextWeeklyMillis(
            hour = 10,
            minute = 0,
            allowedDays = setOf(Calendar.TUESDAY),
            intervalWeeks = 2,
            startMillis = weekAfterNextMonday.timeInMillis,
            fromMillis = firstTrigger
        )
        val diffWeeks2 = ((AlarmScheduler.getStartOfWeek(secondTrigger).timeInMillis - currentMonday.timeInMillis) / (7L * 24 * 3600 * 1000)).toInt()
        assertEquals(4, diffWeeks2) // Exactly 2 weeks after week 2 = week 4! Week 3 skipped!
    }

    @Test
    fun testWeeklyMultipleDaysAlternatingWeeks() {
        val now = System.currentTimeMillis()
        val currentMonday = AlarmScheduler.getStartOfWeek(now)

        // Repeat every other week on Tuesday & Thursday starting next week (week 1)
        val nextMonday = (currentMonday.clone() as Calendar).apply { add(Calendar.WEEK_OF_YEAR, 1) }

        val trigger1 = AlarmScheduler.getNextWeeklyMillis(
            hour = 9,
            minute = 0,
            allowedDays = setOf(Calendar.TUESDAY, Calendar.THURSDAY),
            intervalWeeks = 2,
            startMillis = nextMonday.timeInMillis,
            fromMillis = now
        )
        val cal1 = Calendar.getInstance().apply { timeInMillis = trigger1 }
        assertEquals(Calendar.TUESDAY, cal1.get(Calendar.DAY_OF_WEEK))
        val diffWeeks1 = ((AlarmScheduler.getStartOfWeek(trigger1).timeInMillis - currentMonday.timeInMillis) / (7L * 24 * 3600 * 1000)).toInt()
        assertEquals(1, diffWeeks1)

        // After Tuesday fires in week 1, Thursday should fire in the same week
        val trigger2 = AlarmScheduler.getNextWeeklyMillis(
            hour = 9,
            minute = 0,
            allowedDays = setOf(Calendar.TUESDAY, Calendar.THURSDAY),
            intervalWeeks = 2,
            startMillis = nextMonday.timeInMillis,
            fromMillis = trigger1
        )
        val cal2 = Calendar.getInstance().apply { timeInMillis = trigger2 }
        assertEquals(Calendar.THURSDAY, cal2.get(Calendar.DAY_OF_WEEK))
        val diffWeeks2 = ((AlarmScheduler.getStartOfWeek(trigger2).timeInMillis - currentMonday.timeInMillis) / (7L * 24 * 3600 * 1000)).toInt()
        assertEquals(1, diffWeeks2) // Same week!

        // After Thursday fires in week 1, week 2 is skipped and it fires Tuesday in week 3!
        val trigger3 = AlarmScheduler.getNextWeeklyMillis(
            hour = 9,
            minute = 0,
            allowedDays = setOf(Calendar.TUESDAY, Calendar.THURSDAY),
            intervalWeeks = 2,
            startMillis = nextMonday.timeInMillis,
            fromMillis = trigger2
        )
        val cal3 = Calendar.getInstance().apply { timeInMillis = trigger3 }
        assertEquals(Calendar.TUESDAY, cal3.get(Calendar.DAY_OF_WEEK))
        val diffWeeks3 = ((AlarmScheduler.getStartOfWeek(trigger3).timeInMillis - currentMonday.timeInMillis) / (7L * 24 * 3600 * 1000)).toInt()
        assertEquals(3, diffWeeks3) // Week 2 was skipped!
    }

    @Test
    fun testMonthlyIntervalStartingMonth() {
        val baseCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.OCTOBER)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // Suppose user wants every 2nd month on the 15th, starting in December 2026
        val startCal = (baseCal.clone() as Calendar).apply {
            set(Calendar.MONTH, Calendar.DECEMBER)
        }

        val reminder = Reminder(
            id = 100,
            title = "Bimonthly Starting Dec",
            desc = "",
            timeInMillis = 0,
            frequency = "Monthly",
            monthlyType = "day_of_month",
            monthlyDay = 15,
            intervalMonths = 2,
            startMillis = startCal.timeInMillis
        )

        // First occurrence
        val trigger1 = AlarmScheduler.getNextMonthlyMillis(
            hour = 10,
            minute = 0,
            reminder = reminder,
            fromMillis = baseCal.timeInMillis
        )
        val cal1 = Calendar.getInstance().apply { timeInMillis = trigger1 }
        assertEquals(2026, cal1.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, cal1.get(Calendar.MONTH))
        assertEquals(15, cal1.get(Calendar.DAY_OF_MONTH))

        // Second occurrence (after Dec 15 fires)
        val trigger2 = AlarmScheduler.getNextMonthlyMillis(
            hour = 10,
            minute = 0,
            reminder = reminder,
            fromMillis = trigger1
        )
        val cal2 = Calendar.getInstance().apply { timeInMillis = trigger2 }
        assertEquals(2027, cal2.get(Calendar.YEAR))
        assertEquals(Calendar.FEBRUARY, cal2.get(Calendar.MONTH)) // Dec + 2 = Feb! (Jan skipped!)
        assertEquals(15, cal2.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testSelectableDateWeekdays() {
        // Test that when Sunday is selected, only Sundays from today onwards are selectable
        val customDays = setOf(Calendar.SUNDAY)
        val now = Calendar.getInstance()
        val todayUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
        }

        fun isSelectable(utcMillis: Long): Boolean {
            if (utcMillis < todayUtc.timeInMillis) return false
            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
            return customDays.contains(utcCal.get(Calendar.DAY_OF_WEEK))
        }

        // Past date is disabled
        val yesterdayUtc = (todayUtc.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
        assertFalse(isSelectable(yesterdayUtc.timeInMillis))

        // Check the next 14 days
        for (i in 0..14) {
            val futureUtc = (todayUtc.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
            val dayOfWeek = futureUtc.get(Calendar.DAY_OF_WEEK)
            if (dayOfWeek == Calendar.SUNDAY) {
                assertTrue("Sunday should be selectable", isSelectable(futureUtc.timeInMillis))
            } else {
                assertFalse("Non-Sunday should be disabled", isSelectable(futureUtc.timeInMillis))
            }
        }
    }

    @Test
    fun testSelectableDateMonthly() {
        val now = Calendar.getInstance()
        val todayUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
        }

        // Test monthly day 20
        fun isSelectableDay20(utcMillis: Long): Boolean {
            if (utcMillis < todayUtc.timeInMillis) return false
            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
            val maxDay = utcCal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val target = 20.coerceAtMost(maxDay)
            return utcCal.get(Calendar.DAY_OF_MONTH) == target
        }

        for (i in 0..60) {
            val testUtc = (todayUtc.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
            if (testUtc.get(Calendar.DAY_OF_MONTH) == 20) {
                assertTrue(isSelectableDay20(testUtc.timeInMillis))
            } else {
                assertFalse(isSelectableDay20(testUtc.timeInMillis))
            }
        }
    }

    @Test
    fun testMonthlyFirstAndLastSunday() {
        val rule = ScheduleRule(
            frequency = "Monthly",
            times = listOf("10:00"),
            monthlyType = "day_of_week",
            monthlyWeekOrdinals = listOf(1, Reminder.LAST_WEEK_ORDINAL),
            monthlyDaysOfWeek = listOf(Calendar.SUNDAY),
            intervalMonths = 1
        )
        val reminder = Reminder(
            id = 200,
            title = "1st & Last Sunday",
            desc = "",
            timeInMillis = 0L,
            frequency = "Monthly",
            schedules = listOf(rule)
        )

        val start = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val t1 = AlarmScheduler.collectUpcomingTriggers(reminder, start).first()
        val c1 = Calendar.getInstance().apply { timeInMillis = t1 }
        assertEquals(Calendar.NOVEMBER, c1.get(Calendar.MONTH))
        assertEquals(1, c1.get(Calendar.DAY_OF_MONTH)) // Nov 1, 2026 = 1st Sunday

        val t2 = AlarmScheduler.collectUpcomingTriggers(reminder, t1).first()
        val c2 = Calendar.getInstance().apply { timeInMillis = t2 }
        assertEquals(Calendar.NOVEMBER, c2.get(Calendar.MONTH))
        assertEquals(29, c2.get(Calendar.DAY_OF_MONTH)) // Nov 29, 2026 = Last Sunday

        val t3 = AlarmScheduler.collectUpcomingTriggers(reminder, t2).first()
        val c3 = Calendar.getInstance().apply { timeInMillis = t3 }
        assertEquals(Calendar.DECEMBER, c3.get(Calendar.MONTH))
        assertEquals(6, c3.get(Calendar.DAY_OF_MONTH)) // Dec 6, 2026 = 1st Sunday

        val t4 = AlarmScheduler.collectUpcomingTriggers(reminder, t3).first()
        val c4 = Calendar.getInstance().apply { timeInMillis = t4 }
        assertEquals(Calendar.DECEMBER, c4.get(Calendar.MONTH))
        assertEquals(27, c4.get(Calendar.DAY_OF_MONTH)) // Dec 27, 2026 = Last Sunday
    }

    @Test
    fun testMultiScheduleLastSaturday10PmAndLastSunday10Am() {
        val satRule = ScheduleRule(
            frequency = "Monthly",
            times = listOf("22:00"),
            monthlyType = "day_of_week",
            monthlyWeekOrdinals = listOf(Reminder.LAST_WEEK_ORDINAL),
            monthlyDaysOfWeek = listOf(Calendar.SATURDAY),
            intervalMonths = 1
        )
        val sunRule = ScheduleRule(
            frequency = "Monthly",
            times = listOf("10:00"),
            monthlyType = "day_of_week",
            monthlyWeekOrdinals = listOf(Reminder.LAST_WEEK_ORDINAL),
            monthlyDaysOfWeek = listOf(Calendar.SUNDAY),
            intervalMonths = 1
        )
        val haircutReminder = Reminder(
            id = 201,
            title = "Haircut",
            desc = "",
            timeInMillis = 0L,
            frequency = "Monthly",
            schedules = listOf(satRule, sunRule)
        )

        // Start Oct 1, 2026: Oct 31 is Sat, so Last Sunday = Oct 25 10:00 AM comes before Last Saturday = Oct 31 10:00 PM
        val octStart = Calendar.getInstance().apply {
            set(2026, Calendar.OCTOBER, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val t1 = AlarmScheduler.collectUpcomingTriggers(haircutReminder, octStart).first()
        val c1 = Calendar.getInstance().apply { timeInMillis = t1 }
        assertEquals(Calendar.OCTOBER, c1.get(Calendar.MONTH))
        assertEquals(25, c1.get(Calendar.DAY_OF_MONTH))
        assertEquals(10, c1.get(Calendar.HOUR_OF_DAY))

        val t2 = AlarmScheduler.collectUpcomingTriggers(haircutReminder, t1).first()
        val c2 = Calendar.getInstance().apply { timeInMillis = t2 }
        assertEquals(Calendar.OCTOBER, c2.get(Calendar.MONTH))
        assertEquals(31, c2.get(Calendar.DAY_OF_MONTH))
        assertEquals(22, c2.get(Calendar.HOUR_OF_DAY))

        // Nov 2026: Last Sat = Nov 28 22:00 -> Last Sun = Nov 29 10:00
        val t3 = AlarmScheduler.collectUpcomingTriggers(haircutReminder, t2).first()
        val c3 = Calendar.getInstance().apply { timeInMillis = t3 }
        assertEquals(Calendar.NOVEMBER, c3.get(Calendar.MONTH))
        assertEquals(28, c3.get(Calendar.DAY_OF_MONTH))
        assertEquals(22, c3.get(Calendar.HOUR_OF_DAY))

        val t4 = AlarmScheduler.collectUpcomingTriggers(haircutReminder, t3).first()
        val c4 = Calendar.getInstance().apply { timeInMillis = t4 }
        assertEquals(Calendar.NOVEMBER, c4.get(Calendar.MONTH))
        assertEquals(29, c4.get(Calendar.DAY_OF_MONTH))
        assertEquals(10, c4.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun testMonthlyMultipleDatesAndJan31Rollover() {
        val multiDateRule = ScheduleRule(
            frequency = "Monthly",
            times = listOf("09:00"),
            monthlyType = "day_of_month",
            monthlyDays = listOf(1, 15, Reminder.LAST_DAY_OF_MONTH),
            intervalMonths = 1
        )
        val reminderDates = Reminder(
            id = 202,
            title = "1st, 15th & Last",
            desc = "",
            timeInMillis = 0L,
            frequency = "Monthly",
            schedules = listOf(multiDateRule)
        )

        val jan31Evening = Calendar.getInstance().apply {
            set(2027, Calendar.JANUARY, 31, 20, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val f1 = AlarmScheduler.collectUpcomingTriggers(reminderDates, jan31Evening).first()
        val fc1 = Calendar.getInstance().apply { timeInMillis = f1 }
        assertEquals(Calendar.FEBRUARY, fc1.get(Calendar.MONTH))
        assertEquals(1, fc1.get(Calendar.DAY_OF_MONTH))

        val f2 = AlarmScheduler.collectUpcomingTriggers(reminderDates, f1).first()
        val fc2 = Calendar.getInstance().apply { timeInMillis = f2 }
        assertEquals(Calendar.FEBRUARY, fc2.get(Calendar.MONTH))
        assertEquals(15, fc2.get(Calendar.DAY_OF_MONTH))

        val f3 = AlarmScheduler.collectUpcomingTriggers(reminderDates, f2).first()
        val fc3 = Calendar.getInstance().apply { timeInMillis = f3 }
        assertEquals(Calendar.FEBRUARY, fc3.get(Calendar.MONTH))
        assertEquals(28, fc3.get(Calendar.DAY_OF_MONTH))

        // Also test Jan 31 rollover for Last Saturday & Sunday into Feb 2027
        val weekendRule = ScheduleRule(
            frequency = "Monthly",
            times = listOf("10:00"),
            monthlyType = "day_of_week",
            monthlyWeekOrdinals = listOf(Reminder.LAST_WEEK_ORDINAL),
            monthlyDaysOfWeek = listOf(Calendar.SATURDAY, Calendar.SUNDAY),
            intervalMonths = 1
        )
        val febTrigger = AlarmScheduler.getNextMonthlyMillisForRule(10, 0, weekendRule, jan31Evening)
        val febCal = Calendar.getInstance().apply { timeInMillis = febTrigger }
        assertEquals(Calendar.FEBRUARY, febCal.get(Calendar.MONTH))
        assertEquals(27, febCal.get(Calendar.DAY_OF_MONTH)) // Feb 27, 2027 = Last Sat
    }

    @Test
    fun testMultiSelectFormattingAndWithinOneHour() {
        val firstAndLastSun = Reminder(
            id = 203,
            title = "Sun",
            desc = "",
            timeInMillis = 0L,
            frequency = "Monthly",
            schedules = listOf(
                ScheduleRule(
                    frequency = "Monthly",
                    times = listOf("10:00"),
                    monthlyType = "day_of_week",
                    monthlyWeekOrdinals = listOf(1, Reminder.LAST_WEEK_ORDINAL),
                    monthlyDaysOfWeek = listOf(Calendar.SUNDAY)
                )
            )
        )
        assertEquals("Every month on the 1st & last Sunday", FrequencyFormatter.formatFrequency(firstAndLastSun))

        val explanation = FrequencyFormatter.getMonthlyScheduleExplanation(
            monthlyType = "day_of_week",
            monthlyDays = emptySet(),
            weekOrdinals = setOf(1, Reminder.LAST_WEEK_ORDINAL),
            daysOfWeek = setOf(Calendar.SUNDAY),
            intervalMonths = 1,
            primaryHour = 10,
            primaryMinute = 0,
            extraTimes = emptyList()
        )
        assertEquals(
            "Notification will trigger on the first and last Sunday of every month at 10:00 AM.",
            explanation
        )

        // Haircut multi-rule: Last Sat 22:00 & Last Sun 10:00
        val haircut = Reminder(
            id = 204,
            title = "Haircut",
            desc = "",
            timeInMillis = 0L,
            frequency = "Monthly",
            schedules = listOf(
                ScheduleRule(
                    frequency = "Monthly",
                    times = listOf("22:00"),
                    monthlyType = "day_of_week",
                    monthlyWeekOrdinals = listOf(Reminder.LAST_WEEK_ORDINAL),
                    monthlyDaysOfWeek = listOf(Calendar.SATURDAY)
                ),
                ScheduleRule(
                    frequency = "Monthly",
                    times = listOf("10:00"),
                    monthlyType = "day_of_week",
                    monthlyWeekOrdinals = listOf(Reminder.LAST_WEEK_ORDINAL),
                    monthlyDaysOfWeek = listOf(Calendar.SUNDAY)
                )
            )
        )
        assertEquals(
            "Every month on the last Saturday (10:00 PM)  •  Every month on the last Sunday (10:00 AM)",
            FrequencyFormatter.formatFrequency(haircut)
        )

        // At Last Sunday Nov 29, 2026 09:30 AM -> within 1 hour of 10:00 AM Sunday rule!
        val sun0930 = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 29, 9, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertTrue(com.example.notify.ui.screens.triggersWithinOneHour(haircut, sun0930))

        // At Last Sunday Nov 29, 2026 21:30 PM -> NOT within 1 hour (22:00 is Saturday's rule, not Sunday's!)
        val sun2130 = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 29, 21, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertFalse(com.example.notify.ui.screens.triggersWithinOneHour(haircut, sun2130))
    }

    @Test
    fun testScheduleJsonRoundTripAndLegacyFallback() {
        val original = Reminder(
            id = 205,
            title = "Haircut",
            desc = "Trim",
            timeInMillis = 1795883400000L,
            frequency = "Monthly",
            schedules = listOf(
                ScheduleRule(
                    frequency = "Monthly",
                    times = listOf("22:00"),
                    monthlyType = "day_of_week",
                    monthlyWeekOrdinals = listOf(Reminder.LAST_WEEK_ORDINAL),
                    monthlyDaysOfWeek = listOf(Calendar.SATURDAY),
                    intervalMonths = 1
                ),
                ScheduleRule(
                    frequency = "Monthly",
                    times = listOf("10:00"),
                    monthlyType = "day_of_week",
                    monthlyWeekOrdinals = listOf(Reminder.LAST_WEEK_ORDINAL),
                    monthlyDaysOfWeek = listOf(Calendar.SUNDAY),
                    intervalMonths = 1
                )
            )
        )

        val json = ReminderStorage.reminderToJson(original)
        val restored = ReminderStorage.reminderFromJson(json)
        assertEquals(2, restored.schedules.size)
        assertEquals(listOf("22:00"), restored.schedules[0].times)
        assertEquals(listOf(Calendar.SATURDAY), restored.schedules[0].monthlyDaysOfWeek)
        assertEquals(listOf("10:00"), restored.schedules[1].times)
        assertEquals(listOf(Calendar.SUNDAY), restored.schedules[1].monthlyDaysOfWeek)

        // Legacy reminder JSON without "schedules" array still synthesizes effectiveSchedules()
        val legacyJson = org.json.JSONObject().apply {
            put("id", 99)
            put("title", "Legacy Retro")
            put("timeInMillis", 1795883400000L)
            put("frequency", "Monthly")
            put("monthlyType", "day_of_week")
            put("monthlyWeekOrdinal", Reminder.LAST_WEEK_ORDINAL)
            put("monthlyDayOfWeek", Calendar.FRIDAY)
            put("intervalMonths", 1)
        }
        val legacyRestored = ReminderStorage.reminderFromJson(legacyJson)
        assertTrue(legacyRestored.schedules.isEmpty())
        val effective = legacyRestored.effectiveSchedules()
        assertEquals(1, effective.size)
        assertEquals(listOf(Reminder.LAST_WEEK_ORDINAL), effective[0].monthlyWeekOrdinals)
        assertEquals(listOf(Calendar.FRIDAY), effective[0].monthlyDaysOfWeek)
    }

    @Test
    fun testScheduleCanonicalKeyDuplicateDetection() {
        // Reordered times, ordinals, and weekdays with different startMillis (interval=1) must match
        val m1 = ScheduleRule(
            frequency = "Monthly",
            times = listOf("10:00", "22:00"),
            monthlyType = "day_of_week",
            monthlyWeekOrdinals = listOf(1, Reminder.LAST_WEEK_ORDINAL),
            monthlyDaysOfWeek = listOf(Calendar.SATURDAY, Calendar.SUNDAY),
            intervalMonths = 1,
            startMillis = 1790000000000L
        )
        val m2 = ScheduleRule(
            frequency = "Monthly",
            times = listOf("22:00", "10:00"),
            monthlyType = "day_of_week",
            monthlyWeekOrdinals = listOf(Reminder.LAST_WEEK_ORDINAL, 1),
            monthlyDaysOfWeek = listOf(Calendar.SUNDAY, Calendar.SATURDAY),
            intervalMonths = 1,
            startMillis = 1795000000000L
        )
        assertEquals(m1.canonicalKey(), m2.canonicalKey())

        // Different times -> NOT duplicate
        val mDiffTime = m2.copy(times = listOf("10:00"))
        assertFalse(m1.canonicalKey() == mDiffTime.canonicalKey())

        // Different start month when intervalMonths > 1 -> NOT duplicate
        val octStart = Calendar.getInstance().apply { set(2026, Calendar.OCTOBER, 5, 0, 0, 0) }.timeInMillis
        val novStart = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 5, 0, 0, 0) }.timeInMillis
        val biOct = m1.copy(intervalMonths = 2, startMillis = octStart)
        val biNov = m1.copy(intervalMonths = 2, startMillis = novStart)
        assertFalse(biOct.canonicalKey() == biNov.canonicalKey())

        // Same start month with different days when intervalMonths > 1 -> IS duplicate
        val octStart2 = Calendar.getInstance().apply { set(2026, Calendar.OCTOBER, 25, 0, 0, 0) }.timeInMillis
        assertEquals(biOct.canonicalKey(), m1.copy(intervalMonths = 2, startMillis = octStart2).canonicalKey())

        // Daily vs Weekly (all 7 days, intervalWeeks = 1) -> IS duplicate
        val daily = ScheduleRule(
            frequency = "Daily",
            times = listOf("9:00"),
            customDays = emptyList(),
            intervalDays = 1
        )
        val weeklyAll = ScheduleRule(
            frequency = "Weekly",
            times = listOf("09:00"),
            customDays = listOf(
                Calendar.SUNDAY, Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY
            ),
            intervalWeeks = 1
        )
        assertEquals(daily.canonicalKey(), weeklyAll.canonicalKey())

        // Reordered Monthly day_of_month dates -> IS duplicate
        val dom1 = ScheduleRule(
            frequency = "Monthly",
            times = listOf("09:00"),
            monthlyType = "day_of_month",
            monthlyDays = listOf(1, 15)
        )
        val dom2 = ScheduleRule(
            frequency = "Monthly",
            times = listOf("09:00"),
            monthlyType = "day_of_month",
            monthlyDays = listOf(15, 1)
        )
        assertEquals(dom1.canonicalKey(), dom2.canonicalKey())
    }

    @Test
    fun testMonthlyDates29To31SkipShorterMonthsAndWarn() {
        // 31st skips Feb, Apr, Jun, Sep, Nov
        val rule31 = ScheduleRule(
            frequency = "Monthly",
            times = listOf("09:00"),
            monthlyType = "day_of_month",
            monthlyDays = listOf(31)
        )
        val feb1_2027 = Calendar.getInstance().apply { set(2027, Calendar.FEBRUARY, 1, 0, 0, 0) }.timeInMillis
        val next31AfterFeb1 = AlarmScheduler.getNextMonthlyMillisForRule(9, 0, rule31, feb1_2027)
        val c31_1 = Calendar.getInstance().apply { timeInMillis = next31AfterFeb1 }
        assertEquals(Calendar.MARCH, c31_1.get(Calendar.MONTH))
        assertEquals(31, c31_1.get(Calendar.DAY_OF_MONTH))

        val next31AfterMar31 = AlarmScheduler.getNextMonthlyMillisForRule(9, 0, rule31, next31AfterFeb1)
        val c31_2 = Calendar.getInstance().apply { timeInMillis = next31AfterMar31 }
        assertEquals(Calendar.MAY, c31_2.get(Calendar.MONTH)) // Skipped April!
        assertEquals(31, c31_2.get(Calendar.DAY_OF_MONTH))

        // 30th skips Feb, fires in Mar and Apr
        val rule30 = rule31.copy(monthlyDays = listOf(30))
        val next30AfterFeb1 = AlarmScheduler.getNextMonthlyMillisForRule(9, 0, rule30, feb1_2027)
        val c30 = Calendar.getInstance().apply { timeInMillis = next30AfterFeb1 }
        assertEquals(Calendar.MARCH, c30.get(Calendar.MONTH))
        assertEquals(30, c30.get(Calendar.DAY_OF_MONTH))

        // 29th skips non-leap Feb 2027, fires Feb 29 in leap year 2028
        val rule29 = rule31.copy(monthlyDays = listOf(29))
        val next29AfterFeb1_2027 = AlarmScheduler.getNextMonthlyMillisForRule(9, 0, rule29, feb1_2027)
        val c29_2027 = Calendar.getInstance().apply { timeInMillis = next29AfterFeb1_2027 }
        assertEquals(Calendar.MARCH, c29_2027.get(Calendar.MONTH))
        assertEquals(29, c29_2027.get(Calendar.DAY_OF_MONTH))

        val feb1_2028 = Calendar.getInstance().apply { set(2028, Calendar.FEBRUARY, 1, 0, 0, 0) }.timeInMillis
        val next29AfterFeb1_2028 = AlarmScheduler.getNextMonthlyMillisForRule(9, 0, rule29, feb1_2028)
        val c29_2028 = Calendar.getInstance().apply { timeInMillis = next29AfterFeb1_2028 }
        assertEquals(Calendar.FEBRUARY, c29_2028.get(Calendar.MONTH))
        assertEquals(29, c29_2028.get(Calendar.DAY_OF_MONTH))

        // ruleTriggersOnDate on Apr 30 is false for 31st and true for LAST_DAY_OF_MONTH
        val apr30 = Calendar.getInstance().apply { set(2027, Calendar.APRIL, 30, 9, 0, 0) }
        assertFalse(com.example.notify.ui.screens.ruleTriggersOnDate(rule31, apr30))
        assertTrue(com.example.notify.ui.screens.ruleTriggersOnDate(rule31.copy(monthlyDays = listOf(Reminder.LAST_DAY_OF_MONTH)), apr30))

        // Warning helper assertions
        assertEquals(null, com.example.notify.ui.screens.buildShortMonthDateWarning(setOf(1, 28, Reminder.LAST_DAY_OF_MONTH)))
        assertTrue(com.example.notify.ui.screens.buildShortMonthDateWarning(setOf(31))!!.contains("Feb, Apr, Jun, Sep, Nov"))
        assertTrue(com.example.notify.ui.screens.buildShortMonthDateWarning(setOf(30))!!.contains("February"))
        assertTrue(com.example.notify.ui.screens.buildShortMonthDateWarning(setOf(29))!!.contains("non-leap"))
    }
}
