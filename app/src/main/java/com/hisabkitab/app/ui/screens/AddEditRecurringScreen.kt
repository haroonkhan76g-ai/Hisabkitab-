package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.RecurringFrequencySection
import com.hisabkitab.app.components.RecurringMethodAndReminderSection
import com.hisabkitab.app.components.RecurringReminderTimeDialog
import com.hisabkitab.app.components.categoryIconFor
import com.hisabkitab.app.components.incomeSourceIconFor
import com.hisabkitab.app.models.RecurringCustomUnit
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.RecurringStrings
import com.hisabkitab.app.viewmodels.AddEditRecurringUiState

private enum class RecurringDatePickerTarget {
    START_DATE,
    END_DATE,
    NEXT_DUE_DATE
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditRecurringScreen(
    uiState: AddEditRecurringUiState,
    onBackClick: () -> Unit,
    onTitleChanged: (String) -> Unit,
    onTypeSelected: (TransactionType) -> Unit,
    onAmountChanged: (String) -> Unit,
    onCategorySelected: (Long) -> Unit,
    onIncomeSourceSelected: (Long?) -> Unit = {},
    onManageCatalogClick: (Int) -> Unit = {},
    onWalletSelected: (Long) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onFrequencySelected: (RecurringFrequency) -> Unit,
    onCustomIntervalChanged: (String) -> Unit,
    onCustomUnitSelected: (RecurringCustomUnit) -> Unit,
    onToggleWeekday: (Int) -> Unit,
    onDayOfMonthSelected: (Int) -> Unit,
    onMonthOfYearSelected: (Int) -> Unit,
    onStartDateSelected: (Long) -> Unit,
    onEndDateSelected: (Long?) -> Unit,
    onNextDueDateOverrideSelected: (Long?) -> Unit,
    onRecordingMethodSelected: (RecurringRecordingMethod) -> Unit,
    onReminderEnabledChanged: (Boolean) -> Unit,
    onReminderTimeChanged: (Int, Int) -> Unit,
    onSoundEnabledChanged: (Boolean) -> Unit,
    onPausedChanged: (Boolean) -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = remember(uiState.language) { RecurringStrings.forLanguage(uiState.language) }
    val layoutDirection = if (uiState.language == ReportLanguage.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr
    var activeDatePicker by remember { mutableStateOf<RecurringDatePickerTarget?>(null) }
    var showTimePicker by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("add_edit_recurring_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = labels.backLabel
                            )
                        }
                    },
                    title = {
                        Text(
                            text = if (uiState.isEditMode) labels.editRecurringLabel else labels.addRecurringLabel,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 700.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Text(labels.typeLabel, style = MaterialTheme.typography.labelLarge)
                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            ) {
                                SegmentedButton(
                                    selected = uiState.type == TransactionType.INCOME,
                                    onClick = { onTypeSelected(TransactionType.INCOME) },
                                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                                    modifier = Modifier.testTag("recurring_type_income")
                                ) {
                                    Text(labels.incomeLabel)
                                }
                                SegmentedButton(
                                    selected = uiState.type == TransactionType.EXPENSE,
                                    onClick = { onTypeSelected(TransactionType.EXPENSE) },
                                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                                    modifier = Modifier.testTag("recurring_type_expense")
                                ) {
                                    Text(labels.expenseLabel)
                                }
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = uiState.title,
                                onValueChange = onTitleChanged,
                                label = { Text(labels.titleFieldLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recurring_title_input")
                            )
                        }

                        item {
                            OutlinedTextField(
                                value = uiState.amountInput,
                                onValueChange = onAmountChanged,
                                label = { Text("${labels.amountFieldLabel} (${uiState.currency.code})") },
                                prefix = { Text("${uiState.currency.symbol} ") },
                                supportingText = { Text(labels.wholeRupeesHelper) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recurring_amount_input")
                            )
                        }

                        item {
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(labels.categoryLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        TextButton(
                                            onClick = {
                                                onManageCatalogClick(
                                                    if (uiState.type == TransactionType.INCOME) 0 else 2
                                                )
                                            },
                                            modifier = Modifier.testTag("recurring_manage_categories_button")
                                        ) {
                                            Text("Manage")
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        uiState.availableCategories.forEach { cat ->
                                            FilterChip(
                                                selected = uiState.selectedCategoryId == cat.id,
                                                onClick = { onCategorySelected(cat.id) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = categoryIconFor(cat.iconKey, cat.type),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                label = { Text(cat.name) },
                                                modifier = Modifier.testTag("recurring_cat_${cat.id}")
                                            )
                                        }
                                    }

                                    if (uiState.type == TransactionType.INCOME) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Income Source (Optional)",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            TextButton(
                                                onClick = { onManageCatalogClick(1) },
                                                modifier = Modifier.testTag("recurring_manage_income_sources_button")
                                            ) {
                                                Text("Manage")
                                            }
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            FilterChip(
                                                selected = uiState.selectedIncomeSourceId == null,
                                                onClick = { onIncomeSourceSelected(null) },
                                                label = { Text("None") },
                                                modifier = Modifier.testTag("recurring_income_source_none")
                                            )
                                            uiState.availableIncomeSources.forEach { source ->
                                                FilterChip(
                                                    selected = uiState.selectedIncomeSourceId == source.id,
                                                    onClick = { onIncomeSourceSelected(source.id) },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = incomeSourceIconFor(source.iconKey),
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    },
                                                    label = { Text(source.name) },
                                                    modifier = Modifier.testTag("recurring_income_source_${source.id}")
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        labels.walletLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                    if (uiState.activeWallets.isEmpty()) {
                                        Text(
                                            text = "No active wallets available. Create a wallet first.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    } else {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            uiState.activeWallets.forEach { wallet ->
                                                FilterChip(
                                                    selected = uiState.selectedWalletId == wallet.id,
                                                    onClick = { onWalletSelected(wallet.id) },
                                                    label = { Text(wallet.name) },
                                                    modifier = Modifier.testTag("recurring_wallet_${wallet.id}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = uiState.description,
                                onValueChange = onDescriptionChanged,
                                label = { Text(labels.descriptionOptionalLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recurring_description_input")
                            )
                        }

                        item {
                            RecurringFrequencySection(
                                uiState = uiState,
                                labels = labels,
                                onFrequencySelected = onFrequencySelected,
                                onToggleWeekday = onToggleWeekday,
                                onDayOfMonthSelected = onDayOfMonthSelected,
                                onMonthOfYearSelected = onMonthOfYearSelected,
                                onCustomIntervalChanged = onCustomIntervalChanged,
                                onCustomUnitSelected = onCustomUnitSelected
                            )
                        }

                        item {
                            RecurringMethodAndReminderSection(
                                uiState = uiState,
                                labels = labels,
                                onRecordingMethodSelected = onRecordingMethodSelected,
                                onOpenStartDatePicker = { activeDatePicker = RecurringDatePickerTarget.START_DATE },
                                onOpenEndDatePicker = { activeDatePicker = RecurringDatePickerTarget.END_DATE },
                                onClearEndDate = { onEndDateSelected(null) },
                                onOpenNextDuePicker = { activeDatePicker = RecurringDatePickerTarget.NEXT_DUE_DATE },
                                onClearNextDueOverride = { onNextDueDateOverrideSelected(null) },
                                onReminderEnabledChanged = onReminderEnabledChanged,
                                onOpenReminderTimePicker = { showTimePicker = true },
                                onSoundEnabledChanged = onSoundEnabledChanged,
                                onPausedChanged = onPausedChanged
                            )
                        }

                        uiState.previewNextDueMillis?.let { nextDue ->
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = labels.nextDueDateLabel,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Text(
                                            text = DateTimeFormatter.formatDate(nextDue),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        uiState.validationError?.let { errorMsg ->
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Text(
                                        text = errorMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp)
                                            .testTag("recurring_validation_error")
                                    )
                                }
                            }
                        }

                        item {
                            Button(
                                onClick = onSaveClick,
                                enabled = !uiState.isSaving,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("save_recurring_button")
                            ) {
                                Text(labels.saveLabel, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    activeDatePicker?.let { target ->
        val seedLocalMillis = when (target) {
            RecurringDatePickerTarget.START_DATE -> uiState.startDateMillis
            RecurringDatePickerTarget.END_DATE -> uiState.endDateMillis ?: uiState.startDateMillis
            RecurringDatePickerTarget.NEXT_DUE_DATE -> uiState.nextDueDateOverrideMillis ?: uiState.previewNextDueMillis ?: uiState.startDateMillis
        }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeFormatter.localStartOfDayToUtcPickerMillis(seedLocalMillis)
        )
        DatePickerDialog(
            onDismissRequest = { activeDatePicker = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utc ->
                            val local = DateTimeFormatter.utcPickerMillisToLocalStartOfDay(utc)
                            when (target) {
                                RecurringDatePickerTarget.START_DATE -> onStartDateSelected(local)
                                RecurringDatePickerTarget.END_DATE -> onEndDateSelected(local)
                                RecurringDatePickerTarget.NEXT_DUE_DATE -> onNextDueDateOverrideSelected(local)
                            }
                        }
                        activeDatePicker = null
                    }
                ) { Text(labels.confirmLabel) }
            },
            dismissButton = {
                TextButton(onClick = { activeDatePicker = null }) { Text(labels.cancelLabel) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTimePicker) {
        RecurringReminderTimeDialog(
            initialHour = uiState.reminderHour,
            initialMinute = uiState.reminderMinute,
            onConfirm = { h, m ->
                onReminderTimeChanged(h, m)
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }
}
