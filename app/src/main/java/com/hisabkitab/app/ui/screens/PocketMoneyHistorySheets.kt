package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.PocketMoneyActivityType
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.PocketMoneyLocalizedLabels
import com.hisabkitab.app.viewmodels.PocketMoneyEditActivityDialogState
import com.hisabkitab.app.viewmodels.PocketMoneyHistoryUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PocketMoneyHistoryFilterSheet(
    uiState: PocketMoneyHistoryUiState,
    labels: PocketMoneyLocalizedLabels,
    onDismiss: () -> Unit,
    onActivityTypeChanged: (PocketMoneyActivityType?) -> Unit,
    onWalletFilterChanged: (Long?, Boolean) -> Unit,
    onDateRangeChanged: (Long?, Long?) -> Unit,
    onResetFilters: () -> Unit
) {
    var showDateRangePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(labels.filterTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.criteria.activityType == null,
                    onClick = { onActivityTypeChanged(null) },
                    label = { Text(labels.allTypesLabel) }
                )
                PocketMoneyActivityType.entries.forEach { type ->
                    FilterChip(
                        selected = uiState.criteria.activityType == type,
                        onClick = { onActivityTypeChanged(type) },
                        label = { Text(labels.activityTypeLabel(type)) }
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.criteria.subWalletId == null && !uiState.criteria.mainOnly,
                    onClick = { onWalletFilterChanged(null, false) },
                    label = { Text(labels.allSubWalletsLabel) }
                )
                FilterChip(
                    selected = uiState.criteria.mainOnly,
                    onClick = { onWalletFilterChanged(null, true) },
                    label = { Text(labels.mainPocketMoney) }
                )
                uiState.subWallets.forEach { sub ->
                    FilterChip(
                        selected = uiState.criteria.subWalletId == sub.id,
                        onClick = { onWalletFilterChanged(sub.id, false) },
                        label = { Text(labels.subWalletDisplayName(sub.name, sub.defaultKey)) }
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val now = System.currentTimeMillis()
                FilterChip(
                    selected = uiState.criteria.startDateMillis == null && uiState.criteria.endDateMillis == null,
                    onClick = { onDateRangeChanged(null, null) },
                    label = { Text(labels.allDatesLabel) }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        onDateRangeChanged(
                            DateTimeFormatter.startOfDayLocal(now),
                            DateTimeFormatter.endOfDayLocal(now)
                        )
                    },
                    label = { Text(labels.todayLabel) }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        onDateRangeChanged(
                            DateTimeFormatter.startOfThisWeekLocal(now),
                            DateTimeFormatter.endOfDayLocal(now)
                        )
                    },
                    label = { Text(labels.thisWeekLabel) }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        onDateRangeChanged(
                            DateTimeFormatter.startOfThisMonthLocal(now),
                            DateTimeFormatter.endOfDayLocal(now)
                        )
                    },
                    label = { Text(labels.thisMonthLabel) }
                )
                OutlinedButton(onClick = { showDateRangePicker = true }) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = labels.customRangeLabel, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(labels.customRangeLabel)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = onResetFilters, modifier = Modifier.weight(1f)) {
                    Text(labels.resetFiltersLabel)
                }
                Button(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(labels.applyFiltersLabel)
                }
            }
        }
    }

    if (showDateRangePicker) {
        val rangeState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = rangeState.selectedStartDateMillis?.let {
                            DateTimeFormatter.utcPickerMillisToLocalStartOfDay(it)
                        }
                        val e = rangeState.selectedEndDateMillis?.let {
                            DateTimeFormatter.endOfDayLocal(DateTimeFormatter.utcPickerMillisToLocalStartOfDay(it))
                        }
                        onDateRangeChanged(s, e)
                        showDateRangePicker = false
                    }
                ) {
                    Text(labels.confirmButtonLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangePicker = false }) {
                    Text(labels.cancelButtonLabel)
                }
            }
        ) {
            DateRangePicker(state = rangeState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun EditPocketMoneyActivityDialog(
    state: PocketMoneyEditActivityDialogState,
    uiState: PocketMoneyHistoryUiState,
    labels: PocketMoneyLocalizedLabels,
    onAmountChanged: (String) -> Unit,
    onCategoryChanged: (Long) -> Unit,
    onDateChanged: (Long) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${labels.editButtonLabel}: ${labels.activityTypeLabel(state.activity.activityType)}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.amountText,
                    onValueChange = onAmountChanged,
                    label = { Text(labels.amountLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pm_edit_activity_amount")
                )

                if (state.activity.activityType == PocketMoneyActivityType.SPENDING) {
                    Text(labels.categoryLabel, style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        uiState.expenseCategories.forEach { cat ->
                            FilterChip(
                                selected = state.categoryId == cat.id,
                                onClick = { onCategoryChanged(cat.id) },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = labels.dateLabel)
                    Spacer(Modifier.size(6.dp))
                    Text(DateTimeFormatter.formatDate(state.dateMillis))
                }

                OutlinedTextField(
                    value = state.description,
                    onValueChange = onDescriptionChanged,
                    label = { Text(labels.descriptionOptionalLabel) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )

                state.errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalHisabKitabColors.current.expense
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                enabled = !state.isSaving,
                modifier = Modifier.testTag("pm_edit_activity_save")
            ) {
                Text(labels.saveButtonLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isSaving) {
                Text(labels.cancelButtonLabel)
            }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeFormatter.localStartOfDayToUtcPickerMillis(state.dateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            onDateChanged(DateTimeFormatter.utcPickerMillisToLocalStartOfDay(it))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(labels.confirmButtonLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(labels.cancelButtonLabel)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
