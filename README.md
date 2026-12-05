# Notify 🔔

> A weekend timepass, vibecoded side project built for **one purpose only**: send me an exact notification when I need it. Zero ads or zero calendar spam.

---

### Why build this?

Look, all I wanted was a lightweight app that pops a notification on my phone at an exact time. But modern apps have lost their minds:

1. **Google Tasks / Keep**: For reasons beyond human comprehension, they insist on dumping every trivial ping directly onto Google Calendar. Now my calendar is a chaotic mess where *"book cab"* and *"grocery run"* are mixed with important Events / Birthdays etc.
2. **Play Store Reminder Apps**: Download any generic reminder tool and you're immediately hit with:
   - Unskippable Ads for free tier
   - Mandatory account creation and *"Sign in with Google"*
   - A paid subscription just to unlock recurring reminders
   - Demands for precise location, and full internet access... *for a reminder app?*

**Notify has none of that nonsense:**
-  **Zero Ads**
-  **Zero Accounts / Logins**
-  **Zero Internet Permission**
-  **Zero Calendar Clutter** (keeps your calendar clean and sacred)
-  **100% Offline & Private**

---

### How this was built

So this entire app was **vibecoded over a weekend with the almighty Claude Opus** handling the Android heavy lifting. It's clean, lightweight, does exactly what it's supposed to do, and runs smoothly on device without drama.

---

### Features

- **Exact Alarm Scheduling**: Uses Android's `AlarmManager` (`RTC_WAKEUP`, `setExactAndAllowWhileIdle`) with automatic rescheduling after device reboots so alerts fire on time even in Doze mode.
- **Multiple Schedules per Reminder**: Combine multiple recurring schedules with independent times inside a single reminder (e.g., *Last Saturday at 10:00 PM* + *Last Sunday at 10:00 AM*, or *Weekdays at 9:00 AM* + *Weekends at 11:00 AM*), with real-time and save-time duplicate schedule prevention.
- **Multiple Times per Day**: Add multiple alert times (e.g., 9:00 AM, 2:00 PM, 8:00 PM) to any schedule without creating duplicate reminders.
- **Flexible Recurrence**:
  - **One-Time**: Pick a specific date (with optional multiple times on that date).
  - **Daily / Weekly**: Pick any days of the week or quick presets (*All Days*, *Weekdays*, *Weekends*), repeating every week, every other week, or any custom week interval (with an optional start date).
  - **Monthly (By Date)**: Multi-select any dates (`1–31`) and/or dynamic *Last Day of the Month* (auto-adjusting for 28, 29, 30, or 31 days).
  - **Monthly (By Day of Week)**: Multi-select any occurrences (*1st*, *2nd*, *3rd*, *4th*, *Last*) paired with any weekdays (e.g., *1st & Last Sunday*, or *Last Saturday & Sunday*).
  - **Monthly Cycles**: Repeat every month, every 6th month, every year, or any custom month interval (with an optional start date).
- **Plain-English Schedule Preview**: Live ℹ️ explanation banner translates every schedule into clear English and adapts to your device's 12/24-hour time format.
- **Rich Text Notes**: Built-in WYSIWYG editor supporting **Bold**, *Italic*, ~~Strikethrough~~, bulleted lists, and numbered lists—formatted cleanly in Details and expanded notifications.
- **Pause & Resume**: Pause any active reminder from its detail view without losing its schedule, and turn it back on anytime.
- **Smart Grouping, Search & Customizable Filters**:
  - Collapsible **Today** and **Later** sections on Active Reminders, plus **Snoozed** and **Completed** (History grouped by *Today*, *Yesterday*, *Earlier*) views.
  - Quick filter chips (*Today*, *Next hour*, *Repeating*, *Weekly*, *Monthly*) that you can toggle and reorder via drag-and-drop in Settings.
  - Real-time search across titles and descriptions.
- **Actionable Notifications & Configurable Snooze**: High-priority alerts with an inline **Snooze** action (configurable to 5, 10, 15, 30, or 60 minutes).
- **Auto-Clear History**: Automatically prunes completed reminders after a configurable number of hours (or set to `0` to disable history).
- **Offline Backup & Restore**: Export all reminders to a JSON file and restore anytime with **Merge** or **Replace All** options.
- **Theme & Demo Data**: Supports **System Default**, **Light**, and **Dark** themes, plus one-tap sample reminders in Settings for quick testing.

---

### Examples (Easy to Complex)

1. **Easy — Single-day reminder with multiple times**
   - *Goal*: "Take antibiotics on Dec 10 at 8:00 AM, 2:00 PM, and 9:00 PM."
   - *Setup*: Add times `8:00 AM`, `2:00 PM`, `9:00 PM` → Repeat: **One-Time** → pick `Dec 10`.

2. **Medium — Multiple occurrences or dates in a single Monthly rule**
   - *Goal*: "Remind me on the **1st and Last Sunday** of every month at 10:00 AM" *(or on the **1st and 15th** of every month at 9:00 AM)*.
   - *Setup*: Add time `10:00 AM` → Repeat: **Monthly** → **By Day of Week** → select occurrences `1st` and `Last` + weekday `Sunday` *(or **By Date of Month** → tap `1` and `15`)*.

3. **Complex — Multiple schedules with different times in one reminder**
   - *Goal*: "Haircut reminder on the **Last Saturday at 10:00 PM** and **Last Sunday at 10:00 AM** every month."
   - *Setup*:
     - **Schedule 1**: Time `10:00 PM` → Repeat: **Monthly** → **By Day of Week** → `Last` + `Saturday`
     - Tap **Add Another Schedule** → **Schedule 2**: Time `10:00 AM` → Repeat: **Monthly** → **By Day of Week** → `Last` + `Sunday`
   - *Result*: One reminder entry that automatically triggers Saturday night, shifts `Next Trigger` to Sunday morning, and then advances to next month.

---

### Building & Running the APK

1. Ensure you have **Java 17** installed.
2. Run:
   ```bash
   ./gradlew assembleDebug
   ```
3. Your APK will be waiting at:
   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```
4. Transfer it to your phone and install.
