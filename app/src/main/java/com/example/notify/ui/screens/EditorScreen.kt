package com.example.notify.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.notify.data.ReminderStorage
import com.example.notify.model.Reminder
import com.example.notify.model.ScheduleRule
import com.example.notify.scheduler.AlarmScheduler
import com.example.notify.ui.AppState
import com.example.notify.ui.DateTimeFormats
import com.example.notify.ui.FrequencyFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val ALL_WEEKDAYS_SET = setOf(
    Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
    Calendar.THURSDAY, Calendar.FRIDAY
)
private val ALL_WEEKENDS_SET = setOf(Calendar.SATURDAY, Calendar.SUNDAY)
private val ALL_7_DAYS_SET = ALL_WEEKDAYS_SET + ALL_WEEKENDS_SET

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val use24Hour = remember(context) { DateTimeFormats.is24Hour(context) }
    val existing = AppState.editingId?.let { id ->
        ReminderStorage.getAllReminders(context).find { it.id == id }
    }

    var title by remember { mutableStateOf(existing?.title ?: "") }
    var desc by remember { mutableStateOf(existing?.desc ?: "") }

    var scheduleRules by remember {
        mutableStateOf(
            if (existing != null) {
                existing.effectiveSchedules().map { rule ->
                    normalizeRuleForEditor(rule, existing.timeInMillis)
                }
            } else {
                listOf(defaultScheduleRule())
            }
        )
    }

    // Active dialog targets:
    // datePickerTarget = (scheduleIndex, isPickingStartDate)
    var datePickerTarget by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
    // timePickerTarget = (scheduleIndex, editingTimeIndex; -1 = adding new time)
    var timePickerTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val dateFormatter = remember { SimpleDateFormat("EEEE, MMM dd, yyyy", Locale.getDefault()) }

    fun updateRule(index: Int, transform: (ScheduleRule) -> ScheduleRule) {
        scheduleRules = scheduleRules.toMutableList().apply {
            if (index in indices) {
                set(index, transform(get(index)))
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "New Reminder" else "Edit Reminder", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = {
                        saveReminder(
                            context = context,
                            existing = existing,
                            title = title,
                            desc = desc,
                            scheduleRules = scheduleRules,
                            onBack = onBack
                        )
                    }) {
                        Text("SAVE", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Subject") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            com.example.notify.ui.richtext.RichTextEditor(
                value = desc,
                onValueChange = { desc = it },
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            val canonicalKeys = scheduleRules.map { it.canonicalKey() }
            scheduleRules.forEachIndexed { index, rule ->
                val duplicateOfIndex = if (rule.times.isNotEmpty()) {
                    (0 until index).firstOrNull { prevIdx ->
                        scheduleRules[prevIdx].times.isNotEmpty() && canonicalKeys[prevIdx] == canonicalKeys[index]
                    }
                } else {
                    null
                }

                ScheduleRuleEditorBlock(
                    index = index,
                    totalCount = scheduleRules.size,
                    rule = rule,
                    duplicateOfIndex = duplicateOfIndex,
                    use24Hour = use24Hour,
                    dateFormatter = dateFormatter,
                    onRuleChange = { updated -> updateRule(index) { updated } },
                    onRemoveRule = {
                        if (scheduleRules.size > 1) {
                            scheduleRules = scheduleRules.toMutableList().apply { removeAt(index) }
                        }
                    },
                    onAddTime = { timePickerTarget = index to -1 },
                    onEditTime = { timeIdx -> timePickerTarget = index to timeIdx },
                    onRemoveTime = { timeIdx ->
                        updateRule(index) { current ->
                            current.copy(times = current.times.toMutableList().apply { removeAt(timeIdx) })
                        }
                    },
                    onPickDate = { isStartDate ->
                        datePickerTarget = index to isStartDate
                    }
                )
            }

            val canAddSchedule = scheduleRules.size > 1 ||
                uiFrequencyLabel(scheduleRules.firstOrNull()?.frequency ?: "One-Time") != "One-Time"
            if (canAddSchedule) {
                OutlinedButton(
                    onClick = {
                        val template = scheduleRules.lastOrNull()
                        val newRule = if (template != null) {
                            val fallbackFreq = if (uiFrequencyLabel(template.frequency) == "One-Time") {
                                "Daily / Weekly"
                            } else {
                                template.frequency
                            }
                            defaultScheduleRule().copy(
                                frequency = fallbackFreq,
                                monthlyType = template.monthlyType,
                                monthlyWeekOrdinals = template.monthlyWeekOrdinals,
                                intervalWeeks = template.intervalWeeks,
                                intervalMonths = template.intervalMonths
                            )
                        } else {
                            defaultScheduleRule()
                        }
                        scheduleRules = scheduleRules + newRule
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Another Schedule")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // ── Date picker dialog ─────────────────────────────────────────
    val activeDateTarget = datePickerTarget
    if (activeDateTarget != null) {
        val (ruleIdx, isPickingStartDate) = activeDateTarget
        val targetRule = scheduleRules.getOrNull(ruleIdx)
        if (targetRule != null) {
            val uiFreq = uiFrequencyLabel(targetRule.frequency)
            val initialPickerUtc = remember(ruleIdx, isPickingStartDate, activeDateTarget) {
                val now = System.currentTimeMillis()
                val base = if (isPickingStartDate) {
                    alignRuleStartDate(targetRule)
                } else {
                    if (targetRule.oneTimeDateMillis < now) now else targetRule.oneTimeDateMillis
                }
                toUtcMidnight(base)
            }

            val selectableDates = remember(ruleIdx, isPickingStartDate, targetRule) {
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                        val localNow = Calendar.getInstance()
                        val todayUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            clear()
                            set(localNow.get(Calendar.YEAR), localNow.get(Calendar.MONTH), localNow.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
                        }
                        if (utcTimeMillis < todayUtc.timeInMillis) return false

                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = utcTimeMillis
                        }

                        if (isPickingStartDate) {
                            when (uiFreq) {
                                "Daily / Weekly" -> {
                                    if (targetRule.customDays.isNotEmpty()) {
                                        return targetRule.customDays.contains(utcCal.get(Calendar.DAY_OF_WEEK))
                                    }
                                }
                                "Monthly" -> {
                                    if (targetRule.monthlyType == "day_of_month") {
                                        val maxDay = utcCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                                        val days = targetRule.monthlyDays.ifEmpty { listOf(1) }
                                        return days.any { d ->
                                            if (d >= Reminder.LAST_DAY_OF_MONTH) {
                                                utcCal.get(Calendar.DAY_OF_MONTH) == maxDay
                                            } else {
                                                utcCal.get(Calendar.DAY_OF_MONTH) == d
                                            }
                                        }
                                    } else {
                                        val days = targetRule.monthlyDaysOfWeek.ifEmpty { listOf(Calendar.TUESDAY) }
                                        if (!days.contains(utcCal.get(Calendar.DAY_OF_WEEK))) return false
                                        val dayOfMonth = utcCal.get(Calendar.DAY_OF_MONTH)
                                        val maxDay = utcCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                                        val isLast = (dayOfMonth + 7) > maxDay
                                        val ord = (dayOfMonth - 1) / 7 + 1
                                        val ordinals = targetRule.monthlyWeekOrdinals.ifEmpty { listOf(1) }
                                        return ordinals.any { o ->
                                            if (o == Reminder.LAST_WEEK_ORDINAL) isLast else ord == o
                                        }
                                    }
                                }
                            }
                        }
                        return true
                    }

                    override fun isSelectableYear(year: Int): Boolean {
                        return year >= Calendar.getInstance().get(Calendar.YEAR)
                    }
                }
            }

            key(ruleIdx, isPickingStartDate, initialPickerUtc) {
                val datePickerState = rememberDatePickerState(
                    initialSelectedDateMillis = initialPickerUtc,
                    selectableDates = selectableDates
                )

                DatePickerDialog(
                    onDismissRequest = { datePickerTarget = null },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                val pickedUtc = datePickerState.selectedDateMillis
                                if (pickedUtc != null) {
                                    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                        timeInMillis = pickedUtc
                                    }
                                    updateRule(ruleIdx) { current ->
                                        val base = if (isPickingStartDate) current.startMillis else current.oneTimeDateMillis
                                        val localCal = Calendar.getInstance().apply {
                                            timeInMillis = if (base > 0L) base else System.currentTimeMillis()
                                            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                                            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                                            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                                        }
                                        if (isPickingStartDate) {
                                            current.copy(startMillis = localCal.timeInMillis)
                                        } else {
                                            current.copy(oneTimeDateMillis = localCal.timeInMillis)
                                        }
                                    }
                                }
                                datePickerTarget = null
                            },
                            enabled = datePickerState.selectedDateMillis != null
                        ) { Text("OK") }
                    },
                    dismissButton = {
                        TextButton(onClick = { datePickerTarget = null }) { Text("Cancel") }
                    }
                ) {
                    DatePicker(state = datePickerState)
                }
            }
        }
    }

    // ── Time picker dialog ─────────────────────────────────────────
    val activeTimeTarget = timePickerTarget
    if (activeTimeTarget != null) {
        val (ruleIdx, editingTimeIdx) = activeTimeTarget
        val targetRule = scheduleRules.getOrNull(ruleIdx)
        if (targetRule != null) {
            val initialH: Int
            val initialM: Int
            if (editingTimeIdx in targetRule.times.indices) {
                val parts = targetRule.times[editingTimeIdx].split(":")
                initialH = parts.getOrNull(0)?.toIntOrNull() ?: 9
                initialM = parts.getOrNull(1)?.toIntOrNull() ?: 0
            } else {
                val nowCal = Calendar.getInstance()
                initialH = nowCal.get(Calendar.HOUR_OF_DAY)
                initialM = nowCal.get(Calendar.MINUTE)
            }
            val timePickerState = rememberTimePickerState(
                initialHour = initialH,
                initialMinute = initialM,
                is24Hour = use24Hour
            )

            AlertDialog(
                onDismissRequest = { timePickerTarget = null },
                confirmButton = {
                    TextButton(onClick = {
                        val h = timePickerState.hour
                        val m = timePickerState.minute
                        val formatted = String.format(Locale.US, "%02d:%02d", h, m)
                        updateRule(ruleIdx) { current ->
                            val updatedTimes = if (editingTimeIdx in current.times.indices) {
                                current.times.toMutableList().apply { set(editingTimeIdx, formatted) }
                            } else {
                                if (current.times.contains(formatted)) current.times else current.times + formatted
                            }
                            current.copy(times = updatedTimes)
                        }
                        timePickerTarget = null
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { timePickerTarget = null }) { Text("Cancel") }
                },
                text = { TimePicker(state = timePickerState) }
            )
        }
    }
}

// ════════════════════════════════════════════════════════════════════
// Per-Rule Schedule Editor Block
// ════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ScheduleRuleEditorBlock(
    index: Int,
    totalCount: Int,
    rule: ScheduleRule,
    duplicateOfIndex: Int?,
    use24Hour: Boolean,
    dateFormatter: SimpleDateFormat,
    onRuleChange: (ScheduleRule) -> Unit,
    onRemoveRule: () -> Unit,
    onAddTime: () -> Unit,
    onEditTime: (Int) -> Unit,
    onRemoveTime: (Int) -> Unit,
    onPickDate: (isStartDate: Boolean) -> Unit
) {
    val uiFreq = uiFrequencyLabel(rule.frequency)
    var expandedFreq by remember { mutableStateOf(false) }

    val primaryHour = rule.times.firstOrNull()?.split(":")?.getOrNull(0)?.toIntOrNull() ?: -1
    val primaryMinute = rule.times.firstOrNull()?.split(":")?.getOrNull(1)?.toIntOrNull() ?: -1
    val extraTimes = if (rule.times.size > 1) rule.times.drop(1) else emptyList()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (totalCount > 1) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Schedule ${index + 1}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRemoveRule, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Remove Schedule",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Notification Times Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Default.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (totalCount > 1) "Times (Schedule ${index + 1})" else "Notification Times",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rule.times.forEachIndexed { timeIdx, timeStr ->
                        InputChip(
                            selected = true,
                            onClick = { onEditTime(timeIdx) },
                            label = {
                                Text(
                                    formatTimeStr(timeStr, use24Hour),
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onRemoveTime(timeIdx) }
                                )
                            }
                        )
                    }

                    AssistChip(
                        onClick = onAddTime,
                        label = { Text("Add Time") },
                        leadingIcon = {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }
        }

        // Repeat Dropdown
        FrequencyDropdown(
            frequency = uiFreq,
            allowOneTime = totalCount <= 1,
            expanded = expandedFreq,
            onExpandedChange = { expandedFreq = it },
            onFrequencySelected = { selected ->
                expandedFreq = false
                val updated = rule.copy(frequency = selected)
                onRuleChange(updated.copy(startMillis = alignRuleStartDate(updated)))
            }
        )

        if (duplicateOfIndex != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Duplicate of Schedule ${duplicateOfIndex + 1}. Change the times or pattern, or remove it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Pattern Card
        when (uiFreq) {
            "One-Time" -> {
                DatePickerCard(
                    dateMillis = if (rule.oneTimeDateMillis > 0L) rule.oneTimeDateMillis else System.currentTimeMillis(),
                    formatter = dateFormatter,
                    onClick = { onPickDate(false) },
                    primaryHour = primaryHour,
                    primaryMinute = primaryMinute,
                    extraTimes = extraTimes
                )
            }

            "Daily / Weekly" -> {
                DaysScheduleCard(
                    selectedDays = rule.customDays.toSet(),
                    onDaysChange = { updatedDays ->
                        val nextRule = rule.copy(customDays = updatedDays.toList())
                        onRuleChange(nextRule.copy(startMillis = alignRuleStartDate(nextRule)))
                    },
                    intervalWeeks = rule.intervalWeeks,
                    onIntervalWeeksChange = { onRuleChange(rule.copy(intervalWeeks = it)) },
                    startDateMillis = rule.startMillis,
                    onPickCustomDate = {
                        onRuleChange(rule.copy(startMillis = alignRuleStartDate(rule)))
                        onPickDate(true)
                    },
                    primaryHour = primaryHour,
                    primaryMinute = primaryMinute,
                    extraTimes = extraTimes
                )
            }

            "Monthly" -> {
                MonthlyScheduleCard(
                    monthlyType = rule.monthlyType,
                    onMonthlyTypeChange = { type ->
                        val next = rule.copy(monthlyType = type)
                        onRuleChange(next.copy(startMillis = alignRuleStartDate(next)))
                    },
                    selectedDaysOfMonth = rule.monthlyDays.toSet(),
                    onSelectedDaysOfMonthChange = { days ->
                        val next = rule.copy(monthlyDays = days.toList().sorted())
                        onRuleChange(next.copy(startMillis = alignRuleStartDate(next)))
                    },
                    selectedOrdinals = rule.monthlyWeekOrdinals.toSet(),
                    onSelectedOrdinalsChange = { ords ->
                        val next = rule.copy(monthlyWeekOrdinals = ords.toList().sorted())
                        onRuleChange(next.copy(startMillis = alignRuleStartDate(next)))
                    },
                    selectedWeekdays = rule.monthlyDaysOfWeek.toSet(),
                    onSelectedWeekdaysChange = { wds ->
                        val next = rule.copy(monthlyDaysOfWeek = wds.toList())
                        onRuleChange(next.copy(startMillis = alignRuleStartDate(next)))
                    },
                    intervalMonths = rule.intervalMonths,
                    onIntervalMonthsChange = { onRuleChange(rule.copy(intervalMonths = it)) },
                    startDateMillis = rule.startMillis,
                    onPickCustomDate = {
                        onRuleChange(rule.copy(startMillis = alignRuleStartDate(rule)))
                        onPickDate(true)
                    },
                    primaryHour = primaryHour,
                    primaryMinute = primaryMinute,
                    extraTimes = extraTimes
                )
            }
        }

        if (totalCount > 1 && index < totalCount - 1) {
            HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
        }
    }
}

// ════════════════════════════════════════════════════════════════════
// Shared Weekday Selector & Frequency Dropdown
// ════════════════════════════════════════════════════════════════════

@Composable
private fun WeekdaySelector(
    selectedDays: Set<Int>,
    onDaysChange: (Set<Int>) -> Unit
) {
    val daysList = listOf(
        "M" to Calendar.MONDAY,
        "T" to Calendar.TUESDAY,
        "W" to Calendar.WEDNESDAY,
        "T" to Calendar.THURSDAY,
        "F" to Calendar.FRIDAY,
        "S" to Calendar.SATURDAY,
        "S" to Calendar.SUNDAY
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedDays.containsAll(ALL_7_DAYS_SET),
            onClick = { onDaysChange(ALL_7_DAYS_SET) },
            label = { Text("All Days") }
        )
        FilterChip(
            selected = selectedDays == ALL_WEEKDAYS_SET,
            onClick = { onDaysChange(ALL_WEEKDAYS_SET) },
            label = { Text("Weekdays") }
        )
        FilterChip(
            selected = selectedDays == ALL_WEEKENDS_SET,
            onClick = { onDaysChange(ALL_WEEKENDS_SET) },
            label = { Text("Weekends") }
        )
    }

    Text("Select Days:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        daysList.forEach { (label, value) ->
            val isSelected = selectedDays.contains(value)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable {
                        val updated = if (isSelected) selectedDays - value else selectedDays + value
                        onDaysChange(updated)
                    }
            ) {
                Text(
                    label,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FrequencyDropdown(
    frequency: String,
    allowOneTime: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onFrequencySelected: (String) -> Unit
) {
    val options = if (allowOneTime) {
        listOf("One-Time", "Daily / Weekly", "Monthly")
    } else {
        listOf("Daily / Weekly", "Monthly")
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { onExpandedChange(!expanded) }
    ) {
        OutlinedTextField(
            value = frequency,
            onValueChange = {},
            readOnly = true,
            label = { Text("Repeat Frequency") },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, fontWeight = if (option == frequency) FontWeight.Bold else FontWeight.Normal) },
                    onClick = { onFrequencySelected(option) }
                )
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════
// Days Schedule Card (For Daily / Weekly)
// ════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DaysScheduleCard(
    selectedDays: Set<Int>,
    onDaysChange: (Set<Int>) -> Unit,
    intervalWeeks: Int,
    onIntervalWeeksChange: (Int) -> Unit,
    startDateMillis: Long,
    onPickCustomDate: () -> Unit,
    primaryHour: Int,
    primaryMinute: Int,
    extraTimes: List<String>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            WeekdaySelector(
                selectedDays = selectedDays,
                onDaysChange = onDaysChange
            )

            HorizontalDivider()

            var expandedInterval by remember { mutableStateOf(false) }
            var showCustomWeeksDialog by remember { mutableStateOf(false) }
            val intervalOptions = listOf(
                1 to "Every week",
                2 to "Every other week",
                -1 to "Custom..."
            )

            ExposedDropdownMenuBox(
                expanded = expandedInterval,
                onExpandedChange = { expandedInterval = !expandedInterval }
            ) {
                OutlinedTextField(
                    value = FrequencyFormatter.formatWeekCycle(intervalWeeks),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Recurrence Cycle") },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedInterval) }
                )
                ExposedDropdownMenu(
                    expanded = expandedInterval,
                    onDismissRequest = { expandedInterval = false }
                ) {
                    intervalOptions.forEach { (weeks, text) ->
                        DropdownMenuItem(
                            text = { Text(text, fontWeight = if (weeks == intervalWeeks) FontWeight.Bold else FontWeight.Normal) },
                            onClick = {
                                expandedInterval = false
                                if (weeks == -1) {
                                    showCustomWeeksDialog = true
                                } else {
                                    onIntervalWeeksChange(weeks)
                                }
                            }
                        )
                    }
                }
            }

            if (showCustomWeeksDialog) {
                var tempWeeksInput by remember { mutableStateOf("$intervalWeeks") }
                AlertDialog(
                    onDismissRequest = { showCustomWeeksDialog = false },
                    title = { Text("Custom Week Interval") },
                    text = {
                        OutlinedTextField(
                            value = tempWeeksInput,
                            onValueChange = { if (it.all { c -> c.isDigit() }) tempWeeksInput = it },
                            label = { Text("Repeat every N weeks") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val n = tempWeeksInput.toIntOrNull()
                            if (n != null && n in 1..52) {
                                onIntervalWeeksChange(n)
                                showCustomWeeksDialog = false
                            }
                        }) { Text("OK") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showCustomWeeksDialog = false }) { Text("Cancel") }
                    }
                )
            }

            if (intervalWeeks > 1 && selectedDays.isNotEmpty()) {
                StartDatePickerRow(
                    startDateMillis = startDateMillis,
                    onPickCustomDate = onPickCustomDate
                )
            }

            SchedulePreviewBanner(
                text = FrequencyFormatter.getDaysScheduleExplanation(
                    selectedDays = selectedDays,
                    intervalWeeks = intervalWeeks,
                    primaryHour = primaryHour,
                    primaryMinute = primaryMinute,
                    extraTimes = extraTimes,
                    startDateMillis = startDateMillis,
                    is24Hour = DateTimeFormats.is24Hour(LocalContext.current)
                )
            )
        }
    }
}

// ════════════════════════════════════════════════════════════════════
// Monthly Schedule Card (Multi-Date & Multi-Ordinal/Weekday)
// ════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MonthlyScheduleCard(
    monthlyType: String,
    onMonthlyTypeChange: (String) -> Unit,
    selectedDaysOfMonth: Set<Int>,
    onSelectedDaysOfMonthChange: (Set<Int>) -> Unit,
    selectedOrdinals: Set<Int>,
    onSelectedOrdinalsChange: (Set<Int>) -> Unit,
    selectedWeekdays: Set<Int>,
    onSelectedWeekdaysChange: (Set<Int>) -> Unit,
    intervalMonths: Int,
    onIntervalMonthsChange: (Int) -> Unit,
    startDateMillis: Long,
    onPickCustomDate: () -> Unit,
    primaryHour: Int,
    primaryMinute: Int,
    extraTimes: List<String>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Monthly Rule:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = monthlyType == "day_of_month",
                    onClick = { onMonthlyTypeChange("day_of_month") },
                    label = { Text("By Date of Month") }
                )
                FilterChip(
                    selected = monthlyType == "day_of_week",
                    onClick = { onMonthlyTypeChange("day_of_week") },
                    label = { Text("By Day of Week") }
                )
            }

            if (monthlyType == "day_of_month") {
                MonthDateGridSelector(
                    selectedDays = selectedDaysOfMonth,
                    onDaysChange = onSelectedDaysOfMonthChange
                )
            } else {
                Text("Select Occurrence(s):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                val ordinals = listOf(
                    1 to "1st",
                    2 to "2nd",
                    3 to "3rd",
                    4 to "4th",
                    Reminder.LAST_WEEK_ORDINAL to "Last"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ordinals.forEach { (ordVal, label) ->
                        val isSelected = selectedOrdinals.contains(ordVal)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                val updated = if (isSelected) selectedOrdinals - ordVal else selectedOrdinals + ordVal
                                onSelectedOrdinalsChange(updated)
                            },
                            label = { Text(label) }
                        )
                    }
                }

                WeekdaySelector(
                    selectedDays = selectedWeekdays,
                    onDaysChange = onSelectedWeekdaysChange
                )
            }

            HorizontalDivider()

            var expandedMonthInterval by remember { mutableStateOf(false) }
            var showCustomMonthsDialog by remember { mutableStateOf(false) }
            val monthIntervalOptions = listOf(
                1 to "Every month",
                6 to "Every 6th month",
                12 to "Every year",
                -1 to "Custom..."
            )

            ExposedDropdownMenuBox(
                expanded = expandedMonthInterval,
                onExpandedChange = { expandedMonthInterval = !expandedMonthInterval }
            ) {
                OutlinedTextField(
                    value = FrequencyFormatter.formatMonthCycle(intervalMonths),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Recurrence Cycle") },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedMonthInterval) }
                )
                ExposedDropdownMenu(
                    expanded = expandedMonthInterval,
                    onDismissRequest = { expandedMonthInterval = false }
                ) {
                    monthIntervalOptions.forEach { (m, label) ->
                        DropdownMenuItem(
                            text = { Text(label, fontWeight = if (m == intervalMonths) FontWeight.Bold else FontWeight.Normal) },
                            onClick = {
                                expandedMonthInterval = false
                                if (m == -1) {
                                    showCustomMonthsDialog = true
                                } else {
                                    onIntervalMonthsChange(m)
                                }
                            }
                        )
                    }
                }
            }

            if (showCustomMonthsDialog) {
                var tempMonthsInput by remember { mutableStateOf("$intervalMonths") }
                AlertDialog(
                    onDismissRequest = { showCustomMonthsDialog = false },
                    title = { Text("Custom Month Interval") },
                    text = {
                        OutlinedTextField(
                            value = tempMonthsInput,
                            onValueChange = { if (it.all { c -> c.isDigit() }) tempMonthsInput = it },
                            label = { Text("Repeat every N months") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val n = tempMonthsInput.toIntOrNull()
                            if (n != null && n in 1..60) {
                                onIntervalMonthsChange(n)
                                showCustomMonthsDialog = false
                            }
                        }) { Text("OK") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showCustomMonthsDialog = false }) { Text("Cancel") }
                    }
                )
            }

            if (intervalMonths > 1) {
                StartDatePickerRow(
                    startDateMillis = startDateMillis,
                    onPickCustomDate = onPickCustomDate
                )
            }

            SchedulePreviewBanner(
                text = FrequencyFormatter.getMonthlyScheduleExplanation(
                    monthlyType = monthlyType,
                    monthlyDays = selectedDaysOfMonth,
                    weekOrdinals = selectedOrdinals,
                    daysOfWeek = selectedWeekdays,
                    intervalMonths = intervalMonths,
                    primaryHour = primaryHour,
                    primaryMinute = primaryMinute,
                    extraTimes = extraTimes,
                    startDateMillis = startDateMillis,
                    is24Hour = DateTimeFormats.is24Hour(LocalContext.current)
                )
            )
        }
    }
}

@Composable
private fun MonthDateGridSelector(
    selectedDays: Set<Int>,
    onDaysChange: (Set<Int>) -> Unit
) {
    Text("Select Date(s):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)

    val rows = (1..31).chunked(7)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { rowDays ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowDays.forEach { day ->
                    val isSelected = selectedDays.contains(day)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface
                            )
                            .clickable {
                                val updated = if (isSelected) selectedDays - day else selectedDays + day
                                onDaysChange(updated)
                            }
                    ) {
                        Text(
                            text = "$day",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                repeat(7 - rowDays.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    val lastSelected = selectedDays.contains(Reminder.LAST_DAY_OF_MONTH)
    FilterChip(
        selected = lastSelected,
        onClick = {
            val updated = if (lastSelected) selectedDays - Reminder.LAST_DAY_OF_MONTH
            else selectedDays + Reminder.LAST_DAY_OF_MONTH
            onDaysChange(updated)
        },
        label = { Text("Last Day of the Month") }
    )

    val shortMonthWarning = buildShortMonthDateWarning(selectedDays)
    if (shortMonthWarning != null) {
        val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val bgColor = if (isDarkTheme) Color(0xFF332800) else Color(0xFFFFF8E1)
        val borderColor = if (isDarkTheme) Color(0xFF665000) else Color(0xFFFFE082)
        val contentColor = if (isDarkTheme) Color(0xFFFFE082) else Color(0xFF6D4C00)
        val iconColor = if (isDarkTheme) Color(0xFFFFCA28) else Color(0xFFB26A00)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = shortMonthWarning,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

internal fun buildShortMonthDateWarning(selectedDays: Set<Int>): String? {
    val has29 = selectedDays.contains(29)
    val has30 = selectedDays.contains(30)
    val has31 = selectedDays.contains(31)
    if (!has29 && !has30 && !has31) return null

    return when {
        has31 && !has30 && !has29 ->
            "The 31st won't trigger in months without 31 days (Feb, Apr, Jun, Sep, Nov). Use \"Last Day of the Month\" if you want every month-end."
        has30 && !has31 && !has29 ->
            "The 30th won't trigger in February. Use \"Last Day of the Month\" if you want every month-end."
        has29 && !has30 && !has31 ->
            "The 29th won't trigger in February during non-leap years. Use \"Last Day of the Month\" if you want every month-end."
        has29 && has30 && !has31 ->
            "The 29th (non-leap years) and 30th won't trigger in February. Use \"Last Day of the Month\" to trigger every month-end."
        else -> {
            val febParts = buildList {
                if (has29) add("29th in non-leap years")
                if (has30) add("30th")
                if (has31) add("31st")
            }.joinToString(", ")
            "Some selected dates won't trigger in shorter months (Feb skips $febParts; Apr, Jun, Sep, Nov skip 31st)."
        }
    }
}

// ════════════════════════════════════════════════════════════════════
// Supporting Composables
// ════════════════════════════════════════════════════════════════════

@Composable
private fun StartDatePickerRow(
    startDateMillis: Long,
    onPickCustomDate: () -> Unit
) {
    HorizontalDivider()

    Text(
        "Start Recurrence From:",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold
    )

    Surface(
        onClick = onPickCustomDate,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.DateRange,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Start Date",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).format(Date(startDateMillis)),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                "Pick Date",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DatePickerCard(
    dateMillis: Long,
    formatter: SimpleDateFormat,
    onClick: () -> Unit,
    primaryHour: Int,
    primaryMinute: Int,
    extraTimes: List<String>
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DateRange, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text("Date", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        formatter.format(Date(dateMillis)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            SchedulePreviewBanner(
                text = FrequencyFormatter.getOneTimeExplanation(
                    dateMillis = dateMillis,
                    primaryHour = primaryHour,
                    primaryMinute = primaryMinute,
                    extraTimes = extraTimes,
                    is24Hour = DateTimeFormats.is24Hour(LocalContext.current)
                )
            )
        }
    }
}

@Composable
private fun SchedulePreviewBanner(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ════════════════════════════════════════════════════════════════════
// Helpers & Save Logic
// ════════════════════════════════════════════════════════════════════

private fun defaultScheduleRule(): ScheduleRule {
    val now = System.currentTimeMillis()
    val todayDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    return ScheduleRule(
        frequency = "One-Time",
        times = emptyList(),
        oneTimeDateMillis = now,
        customDays = listOf(todayDow),
        intervalDays = 1,
        intervalWeeks = 1,
        monthlyType = "day_of_month",
        monthlyDays = listOf(1),
        monthlyWeekOrdinals = listOf(1),
        monthlyDaysOfWeek = listOf(todayDow),
        intervalMonths = 1,
        startMillis = now
    )
}

private fun normalizeRuleForEditor(rule: ScheduleRule, fallbackMillis: Long): ScheduleRule {
    val uiFreq = uiFrequencyLabel(rule.frequency)
    val days = when {
        rule.customDays.isNotEmpty() -> rule.customDays
        rule.frequency == "Daily" -> ALL_7_DAYS_SET.toList()
        else -> listOf(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
    }
    val start = if (rule.startMillis > 0L) rule.startMillis else fallbackMillis
    val oneTimeDate = if (rule.oneTimeDateMillis > 0L) rule.oneTimeDateMillis else fallbackMillis
    return rule.copy(
        frequency = uiFreq,
        oneTimeDateMillis = oneTimeDate,
        customDays = days,
        monthlyDays = rule.monthlyDays.ifEmpty { listOf(1) },
        monthlyWeekOrdinals = rule.monthlyWeekOrdinals.ifEmpty { listOf(1) },
        monthlyDaysOfWeek = rule.monthlyDaysOfWeek.ifEmpty { listOf(Calendar.TUESDAY) },
        startMillis = start
    )
}

private fun uiFrequencyLabel(frequency: String): String = when (frequency) {
    "Weekly", "Daily", "Specific Days", "Days of the Week", "Daily / Weekly" -> "Daily / Weekly"
    else -> frequency
}

private fun alignRuleStartDate(rule: ScheduleRule): Long {
    val primaryH = rule.times.firstOrNull()?.split(":")?.getOrNull(0)?.toIntOrNull() ?: -1
    val primaryM = rule.times.firstOrNull()?.split(":")?.getOrNull(1)?.toIntOrNull() ?: -1
    val base = if (rule.startMillis > 0L) rule.startMillis else System.currentTimeMillis()
    return when (uiFrequencyLabel(rule.frequency)) {
        "Daily / Weekly" -> {
            val days = rule.customDays.toSet()
            if (days.isNotEmpty()) {
                val c = Calendar.getInstance().apply { timeInMillis = base }
                if (!days.contains(c.get(Calendar.DAY_OF_WEEK))) {
                    getFirstValidDateForDays(base, days, primaryH, primaryM)
                } else base
            } else base
        }
        "Monthly" -> getFirstValidMonthlyDate(
            baseMillis = base,
            monthlyType = rule.monthlyType,
            monthlyDays = rule.monthlyDays.toSet(),
            weekOrdinals = rule.monthlyWeekOrdinals.toSet(),
            daysOfWeek = rule.monthlyDaysOfWeek.toSet(),
            primaryH = primaryH,
            primaryM = primaryM
        )
        else -> base
    }
}

private fun getFirstValidDateForDays(baseMillis: Long, days: Set<Int>, primaryH: Int, primaryM: Int): Long {
    if (days.isEmpty()) return baseMillis
    val now = Calendar.getInstance()
    val todayMidnight = Calendar.getInstance().apply {
        set(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val c = Calendar.getInstance().apply {
        timeInMillis = if (baseMillis < todayMidnight.timeInMillis) todayMidnight.timeInMillis else baseMillis
        set(Calendar.HOUR_OF_DAY, if (primaryH >= 0) primaryH else 9)
        set(Calendar.MINUTE, if (primaryM >= 0) primaryM else 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    for (i in 0..14) {
        if (days.contains(c.get(Calendar.DAY_OF_WEEK))) {
            return c.timeInMillis
        }
        c.add(Calendar.DAY_OF_MONTH, 1)
    }
    return baseMillis
}

private fun getFirstValidMonthlyDate(
    baseMillis: Long,
    monthlyType: String,
    monthlyDays: Set<Int>,
    weekOrdinals: Set<Int>,
    daysOfWeek: Set<Int>,
    primaryH: Int,
    primaryM: Int
): Long {
    val h = if (primaryH >= 0) primaryH else 9
    val m = if (primaryM >= 0) primaryM else 0
    val now = Calendar.getInstance()
    val todayMidnight = Calendar.getInstance().apply {
        set(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val startCal = Calendar.getInstance().apply {
        timeInMillis = if (baseMillis < todayMidnight.timeInMillis) todayMidnight.timeInMillis else baseMillis
    }
    for (monthOffset in 0..12) {
        val testCal = (startCal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val candidates = if (monthlyType == "day_of_month") {
            val maxDay = testCal.getActualMaximum(Calendar.DAY_OF_MONTH)
            monthlyDays.mapNotNull { d ->
                val target = when {
                    d >= Reminder.LAST_DAY_OF_MONTH -> maxDay
                    d in 1..maxDay -> d
                    else -> null
                }
                target?.let { day ->
                    (testCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day) }.timeInMillis
                }
            }
        } else {
            weekOrdinals.flatMap { ord ->
                daysOfWeek.map { dow ->
                    AlarmScheduler.findNthWeekdayInMonth(testCal, ord, dow, h, m)
                }
            }
        }.sorted()

        val firstValid = candidates.firstOrNull { it >= todayMidnight.timeInMillis }
        if (firstValid != null) return firstValid
    }
    return baseMillis
}

private fun toUtcMidnight(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(localCal.get(Calendar.YEAR), localCal.get(Calendar.MONTH), localCal.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
    }
    return utcCal.timeInMillis
}

private fun formatTimeStr(timeStr: String, is24Hour: Boolean): String {
    val parts = timeStr.split(":")
    if (parts.size != 2) return timeStr
    val h = parts[0].toIntOrNull() ?: return timeStr
    val m = parts[1].toIntOrNull() ?: return timeStr
    return DateTimeFormats.formatTime(h, m, is24Hour)
}

private fun saveReminder(
    context: Context,
    existing: Reminder?,
    title: String,
    desc: String,
    scheduleRules: List<ScheduleRule>,
    onBack: () -> Unit
) {
    if (title.isBlank()) {
        Toast.makeText(context, "Title required", Toast.LENGTH_SHORT).show()
        return
    }

    val normalizedRules = mutableListOf<ScheduleRule>()
    for (rule in scheduleRules) {
        if (rule.times.isEmpty()) {
            Toast.makeText(context, "Please add at least one notification time", Toast.LENGTH_SHORT).show()
            return
        }
        val actualFreq = when (rule.frequency) {
            "Daily", "Specific Days", "Weekly", "Daily / Weekly", "Days of the Week" -> {
                if (rule.customDays.isEmpty()) {
                    Toast.makeText(context, "Select at least one day", Toast.LENGTH_SHORT).show()
                    return
                }
                if (rule.customDays.size == 7 && rule.intervalWeeks == 1) "Daily" else "Weekly"
            }
            "Monthly" -> {
                if (rule.monthlyType == "day_of_month" && rule.monthlyDays.isEmpty()) {
                    Toast.makeText(context, "Select at least one date of the month", Toast.LENGTH_SHORT).show()
                    return
                }
                if (rule.monthlyType == "day_of_week") {
                    if (rule.monthlyWeekOrdinals.isEmpty()) {
                        Toast.makeText(context, "Select at least one occurrence", Toast.LENGTH_SHORT).show()
                        return
                    }
                    if (rule.monthlyDaysOfWeek.isEmpty()) {
                        Toast.makeText(context, "Select at least one day", Toast.LENGTH_SHORT).show()
                        return
                    }
                }
                "Monthly"
            }
            else -> rule.frequency
        }
        normalizedRules.add(rule.copy(frequency = actualFreq))
    }

    if (normalizedRules.size > 1 && normalizedRules.any { it.frequency == "One-Time" }) {
        Toast.makeText(context, "One-Time reminders cannot have multiple schedules", Toast.LENGTH_SHORT).show()
        return
    }

    val seenKeys = mutableSetOf<String>()
    for (rule in normalizedRules) {
        if (!seenKeys.add(rule.canonicalKey())) {
            Toast.makeText(context, "Duplicate schedules are not allowed", Toast.LENGTH_SHORT).show()
            return
        }
    }

    val firstRule = normalizedRules.first()
    val tempReminder = Reminder(
        id = existing?.id ?: ReminderStorage.generateNextId(context),
        title = title,
        desc = desc,
        timeInMillis = 0L,
        frequency = firstRule.frequency,
        customDays = firstRule.customDays,
        extraTimes = if (firstRule.times.size > 1) firstRule.times.drop(1) else emptyList(),
        intervalDays = firstRule.intervalDays,
        intervalWeeks = firstRule.intervalWeeks,
        monthlyType = firstRule.monthlyType,
        monthlyDay = firstRule.monthlyDays.firstOrNull() ?: 1,
        monthlyWeekOrdinal = firstRule.monthlyWeekOrdinals.firstOrNull() ?: 1,
        monthlyDayOfWeek = firstRule.monthlyDaysOfWeek.firstOrNull() ?: Calendar.TUESDAY,
        intervalMonths = firstRule.intervalMonths,
        startMillis = firstRule.startMillis,
        createdAt = existing?.createdAt?.takeIf { it > 0L } ?: System.currentTimeMillis(),
        isActive = existing?.isActive ?: true,
        schedules = normalizedRules
    )

    val upcoming = AlarmScheduler.collectUpcomingTriggers(
        tempReminder,
        System.currentTimeMillis() - 60_000L
    )
    if (upcoming.isEmpty()) {
        Toast.makeText(context, "Time must be in the future", Toast.LENGTH_SHORT).show()
        return
    }

    val reminder = tempReminder.copy(timeInMillis = upcoming.first())

    if (existing != null) {
        AlarmScheduler.cancel(context, existing.id)
    }

    ReminderStorage.saveReminder(context, reminder)
    if (reminder.isActive) {
        AlarmScheduler.schedule(context, reminder)
    } else {
        AlarmScheduler.cancel(context, reminder.id)
    }
    AppState.forceRefresh += 1
    onBack()
}
