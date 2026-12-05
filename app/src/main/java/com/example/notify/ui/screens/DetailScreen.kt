package com.example.notify.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.notify.data.ReminderStorage
import com.example.notify.model.Reminder
import com.example.notify.scheduler.AlarmScheduler
import com.example.notify.ui.AppState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Read-only detail view for a reminder.
 * Shows full info with contextual Edit/Delete actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val refresh = AppState.forceRefresh
    val reminder = remember(refresh, AppState.viewingId) {
        AppState.viewingId?.let { id ->
            ReminderStorage.getAllReminders(context).find { it.id == id }
        }
    }

    val canEdit = reminder != null && !reminder.isCompleted
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Details", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (canEdit) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit")
                        }
                    }
                    if (reminder != null) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (reminder == null) {
            ReminderNotFound(Modifier.padding(padding))
        } else {
            ReminderDetailContent(
                reminder = reminder,
                modifier = Modifier.padding(padding),
                onActiveChange = { active ->
                    val updated = reminder.copy(isActive = active)
                    ReminderStorage.saveReminder(context, updated)
                    if (active) {
                        AlarmScheduler.schedule(context, updated)
                    } else {
                        AlarmScheduler.cancel(context, updated.id)
                    }
                    AppState.forceRefresh += 1
                }
            )
        }
    }

    // Delete confirmation
    if (showDeleteConfirm && reminder != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Reminder") },
            text = { Text("Are you sure you want to delete \"${reminder.title}\"?") },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDelete() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ReminderNotFound(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Reminder not found",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReminderDetailContent(
    reminder: Reminder,
    modifier: Modifier = Modifier,
    onActiveChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val is24Hour = remember(context) { com.example.notify.ui.DateTimeFormats.is24Hour(context) }
    val startedFormatter = remember {
        SimpleDateFormat("EEE, MMM dd, yyyy", Locale.getDefault())
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (reminder.isCompleted || reminder.isSnoozed) {
            StatusChip(reminder)
        }

        // Title
        Text(
            text = reminder.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Description
        if (reminder.desc.isNotEmpty()) {
            com.example.notify.ui.richtext.FormattedText(
                text = reminder.desc,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!reminder.isCompleted && !reminder.isSnoozed) {
            NotificationToggle(
                isActive = reminder.isActive,
                onActiveChange = onActiveChange
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Info card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                val schedules = reminder.effectiveSchedules()

                DetailInfoRow(
                    icon = Icons.Default.Notifications,
                    label = "Next Trigger",
                    value = com.example.notify.ui.DateTimeFormats.formatDetailDateTime(
                        context,
                        reminder.timeInMillis
                    )
                )

                if (schedules.size <= 1) {
                    val singleRule = schedules.firstOrNull()
                    if (singleRule != null && singleRule.times.size > 1) {
                        DetailInfoRow(
                            icon = Icons.Default.Notifications,
                            label = "Times",
                            value = com.example.notify.ui.FrequencyFormatter.formatRuleTimes(
                                singleRule.times,
                                is24Hour
                            )
                        )
                    } else if (reminder.extraTimes.isNotEmpty()) {
                        DetailInfoRow(
                            icon = Icons.Default.Notifications,
                            label = "Times",
                            value = com.example.notify.ui.FrequencyFormatter.formatAllTimes(
                                reminder.timeInMillis,
                                reminder.extraTimes,
                                is24Hour
                            )
                        )
                    }

                    DetailInfoRow(
                        icon = Icons.Default.Refresh,
                        label = "Repeat",
                        value = com.example.notify.ui.FrequencyFormatter.formatFrequency(reminder, is24Hour)
                    )

                    if (reminder.isRecurring() && (singleRule?.startMillis ?: reminder.startMillis) > 0L) {
                        val startedAt = singleRule?.startMillis?.takeIf { it > 0L } ?: reminder.startMillis
                        DetailInfoRow(
                            icon = Icons.Default.DateRange,
                            label = "Started",
                            value = startedFormatter.format(Date(startedAt))
                        )
                    }
                } else {
                    val breakdown = schedules.mapIndexed { idx, rule ->
                        val pattern = com.example.notify.ui.FrequencyFormatter.formatScheduleRule(rule)
                        val times = com.example.notify.ui.FrequencyFormatter.formatRuleTimes(rule.times, is24Hour)
                        val base = "${idx + 1}. $pattern"
                        if (times.isNotEmpty()) "$base · $times" else base
                    }.joinToString("\n")

                    DetailInfoRow(
                        icon = Icons.Default.Refresh,
                        label = "Schedules (${schedules.size})",
                        value = breakdown
                    )
                }

                if (reminder.createdAt > 0L) {
                    DetailInfoRow(
                        icon = Icons.Default.Info,
                        label = "Created",
                        value = com.example.notify.ui.DateTimeFormats.formatCreatedDateTime(
                            context,
                            reminder.createdAt
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationToggle(
    isActive: Boolean,
    onActiveChange: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = null,
                tint = if (isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isActive) "Notifications on" else "Notifications paused",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ToggleOption(
                label = "On",
                selected = isActive,
                modifier = Modifier.weight(1f),
                onClick = { if (!isActive) onActiveChange(true) }
            )
            ToggleOption(
                label = "Paused",
                selected = !isActive,
                modifier = Modifier.weight(1f),
                onClick = { if (isActive) onActiveChange(false) }
            )
        }
    }
}

@Composable
private fun ToggleOption(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val background = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0f)
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StatusChip(reminder: Reminder) {
    val (statusText, statusColor) = when {
        reminder.isCompleted -> "Completed" to MaterialTheme.colorScheme.outline
        reminder.isSnoozed -> "Snoozed" to MaterialTheme.colorScheme.tertiary
        else -> "Active" to MaterialTheme.colorScheme.primary
    }

    Surface(
        color = statusColor.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = statusText,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            color = statusColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DetailInfoRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

