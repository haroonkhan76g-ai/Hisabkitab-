package com.hisabkitab.app.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.RecurringCustomUnit
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.RecurringLocalizedLabels
import com.hisabkitab.app.utilities.RecurringStrings
import com.hisabkitab.app.viewmodels.AddEditRecurringUiState
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecurringFrequencySection(
    uiState: AddEditRecurringUiState,
    labels: RecurringLocalizedLabels,
    onFrequencySelected: (RecurringFrequency) -> Unit,
    onToggleWeekday: (Int) -> Unit,
    onDayOfMonthSelected: (Int) -> Unit,
    onMonthOfYearSelected: (Int) -> Unit,
    onCustomIntervalChanged: (String) -> Unit,
    onCustomUnitSelected: (RecurringCustomUnit) -> Unit,
    modifier: Modifier = Modifier
) {
    val weekdaysOrder = listOf(
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY,
        Calendar.SATURDAY,
        Calendar.SUNDAY
    )
    val monthShortNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(labels.frequencyLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecurringFrequency.entries.forEach { freq ->
                    FilterChip(
                        selected = uiState.frequency == freq,
                        onClick = { onFrequencySelected(freq) },
                        label = { Text(labels.frequencyLabel(freq)) },
                        modifier = Modifier.testTag("freq_chip_${freq.name.lowercase()}")
                    )
                }
            }

            when (uiState.frequency) {
                RecurringFrequency.DAILY -> Unit

                RecurringFrequency.WEEKLY -> {
                    Text(labels.selectWeekdaysLabel, style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        weekdaysOrder.forEach { dow ->
                            FilterChip(
                                selected = dow in uiState.selectedWeekdays,
                                onClick = { onToggleWeekday(dow) },
                                label = { Text(labels.weekdayShortLabel(dow)) },
                                modifier = Modifier.testTag("weekday_chip_$dow")
                            )
                        }
                    }
                }

                RecurringFrequency.MONTHLY -> {
                    Text(labels.dayOfMonthLabel, style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val quickDays = listOf(1, 5, 10, 15, 20, 25, 28, 30, 31)
                        quickDays.forEach { day ->
                            FilterChip(
                                selected = uiState.dayOfMonth == day,
                                onClick = { onDayOfMonthSelected(day) },
                                label = { Text(day.toString()) },
                                modifier = Modifier.testTag("month_day_chip_$day")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onDayOfMonthSelected((uiState.dayOfMonth - 1).coerceAtLeast(1)) },
                            modifier = Modifier.height(48.dp)
                        ) { Text("-") }
                        Text(
                            text = "Day ${uiState.dayOfMonth}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { onDayOfMonthSelected((uiState.dayOfMonth + 1).coerceAtMost(31)) },
                            modifier = Modifier.height(48.dp)
                        ) { Text("+") }
                    }
                }

                RecurringFrequency.YEARLY -> {
                    Text(labels.monthAndDayLabel, style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        monthShortNames.forEachIndexed { idx, label ->
                            val m = idx + 1
                            FilterChip(
                                selected = uiState.monthOfYear == m,
                                onClick = { onMonthOfYearSelected(m) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("yearly_month_chip_$m")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onDayOfMonthSelected((uiState.dayOfMonth - 1).coerceAtLeast(1)) },
                            modifier = Modifier.height(48.dp)
                        ) { Text("-") }
                        Text(
                            text = "${monthShortNames.getOrElse(uiState.monthOfYear - 1) { "Jan" }} ${uiState.dayOfMonth}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { onDayOfMonthSelected((uiState.dayOfMonth + 1).coerceAtMost(31)) },
                            modifier = Modifier.height(48.dp)
                        ) { Text("+") }
                    }
                }

                RecurringFrequency.CUSTOM -> {
                    OutlinedTextField(
                        value = uiState.customIntervalInput,
                        onValueChange = onCustomIntervalChanged,
                        label = { Text(labels.customIntervalLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_interval_input")
                    )
                    Text(labels.customUnitLabel, style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RecurringCustomUnit.entries.forEach { unit ->
                            FilterChip(
                                selected = uiState.customUnit == unit,
                                onClick = { onCustomUnitSelected(unit) },
                                label = { Text(labels.customUnitLabel(unit)) },
                                modifier = Modifier.testTag("custom_unit_chip_${unit.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecurringMethodAndReminderSection(
    uiState: AddEditRecurringUiState,
    labels: RecurringLocalizedLabels,
    onRecordingMethodSelected: (RecurringRecordingMethod) -> Unit,
    onOpenStartDatePicker: () -> Unit,
    onOpenEndDatePicker: () -> Unit,
    onClearEndDate: () -> Unit,
    onOpenNextDuePicker: () -> Unit,
    onClearNextDueOverride: () -> Unit,
    onReminderEnabledChanged: (Boolean) -> Unit,
    onOpenReminderTimePicker: () -> Unit,
    onSoundEnabledChanged: (Boolean) -> Unit,
    onPausedChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(labels.startDateLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedButton(
                    onClick = onOpenStartDatePicker,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("recurring_start_date_button")
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("${labels.startDateLabel}: ${DateTimeFormatter.formatDate(uiState.startDateMillis)}")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onOpenEndDatePicker,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("recurring_end_date_button")
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = uiState.endDateMillis?.let { "${labels.endDateOptionalLabel}: ${DateTimeFormatter.formatDate(it)}" }
                                ?: labels.noEndDateLabel
                        )
                    }
                    if (uiState.endDateMillis != null) {
                        IconButton(onClick = onClearEndDate, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = labels.clearEndDateLabel)
                        }
                    }
                }

                if (uiState.isEditMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onOpenNextDuePicker,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("recurring_next_due_button")
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            val shown = uiState.nextDueDateOverrideMillis ?: uiState.previewNextDueMillis
                            Text(
                                text = shown?.let { "${labels.nextDueDateLabel}: ${DateTimeFormatter.formatDate(it)}" }
                                    ?: labels.nextDueDateLabel
                            )
                        }
                        if (uiState.nextDueDateOverrideMillis != null) {
                            IconButton(onClick = onClearNextDueOverride, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = labels.clearEndDateLabel)
                            }
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(labels.recordingMethodLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                RecurringRecordingMethod.entries.forEach { method ->
                    val selected = uiState.recordingMethod == method
                    Surface(
                        onClick = { onRecordingMethodSelected(method) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recording_method_${method.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (method == RecurringRecordingMethod.AUTOMATIC) {
                                    Icons.Rounded.Autorenew
                                } else {
                                    Icons.Rounded.Alarm
                                },
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = labels.recordingMethodLabel(method),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (method == RecurringRecordingMethod.AUTOMATIC) {
                                        labels.automaticDesc
                                    } else {
                                        labels.reminderDesc
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(labels.reminderSettingsTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                SwitchRowItem(
                    label = labels.enableReminderLabel,
                    checked = uiState.reminderEnabled,
                    onCheckedChange = onReminderEnabledChanged,
                    testTag = "recurring_enable_reminder_switch"
                )

                if (uiState.reminderEnabled) {
                    OutlinedButton(
                        onClick = onOpenReminderTimePicker,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("recurring_reminder_time_button")
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("${labels.reminderTimeLabel}: ${RecurringStrings.formatTime(uiState.reminderHour, uiState.reminderMinute)}")
                    }

                    SwitchRowItem(
                        label = labels.soundEnabledLabel,
                        checked = uiState.soundEnabled,
                        onCheckedChange = onSoundEnabledChanged,
                        testTag = "recurring_sound_enabled_switch"
                    )
                }

                SwitchRowItem(
                    label = if (uiState.isEditMode) labels.pauseLabel else labels.pauseOnSaveLabel,
                    checked = uiState.isPaused,
                    onCheckedChange = onPausedChanged,
                    testTag = "recurring_paused_switch"
                )
            }
        }
    }
}

@Composable
private fun SwitchRowItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
