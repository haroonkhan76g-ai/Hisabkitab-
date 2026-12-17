package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.toAccentColor
import com.hisabkitab.app.components.toImageVector
import com.hisabkitab.app.models.BudgetIcon
import com.hisabkitab.app.models.BudgetOverlapMode
import com.hisabkitab.app.models.BudgetPeriodType
import com.hisabkitab.app.models.BudgetRolloverMode
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.viewmodels.AddEditBudgetUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditBudgetScreen(
    uiState: AddEditBudgetUiState,
    onBackClick: () -> Unit,
    onBudgetTypeSelected: (BudgetType) -> Unit,
    onNameChanged: (String) -> Unit,
    onAmountChanged: (String) -> Unit,
    onPeriodTypeSelected: (BudgetPeriodType) -> Unit,
    onStartDateSelected: (Long) -> Unit,
    onEndDateSelected: (Long) -> Unit,
    onToggleCategory: (Long) -> Unit,
    onToggleExcludedWallet: (Long) -> Unit,
    onRolloverModeSelected: (BudgetRolloverMode) -> Unit,
    onOverlapModeSelected: (BudgetOverlapMode) -> Unit,
    onUseFinancialYearChanged: (Boolean) -> Unit,
    onIconSelected: (BudgetIcon) -> Unit,
    onColorSelected: (WalletColor) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onManageCategoriesClick: () -> Unit = {},
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEditing = uiState.editingBudgetId != null
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "Edit Budget" else "Create Budget",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("budget_editor_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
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
            if (!uiState.isLoaded) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (uiState.notFound) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Budget not found", style = MaterialTheme.typography.headlineSmall)
                    Button(onClick = onBackClick) { Text("Back") }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    if (uiState.generalError != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = uiState.generalError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }

                    if (!isEditing) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Budget Type", style = MaterialTheme.typography.titleSmall)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BudgetType.entries.forEach { type ->
                                        FilterChip(
                                            selected = uiState.budgetType == type,
                                            onClick = { onBudgetTypeSelected(type) },
                                            label = { Text(type.label) },
                                            modifier = Modifier.testTag("budget_type_chip_${type.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = uiState.name,
                                onValueChange = onNameChanged,
                                label = { Text("Budget Name") },
                                singleLine = true,
                                isError = uiState.nameError != null,
                                supportingText = uiState.nameError?.let { msg -> { Text(msg) } },
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("budget_name_input")
                            )

                            OutlinedTextField(
                                value = uiState.amountText,
                                onValueChange = onAmountChanged,
                                label = { Text("Spending Limit (${uiState.currency.code})") },
                                prefix = { Text("${uiState.currency.symbol} ") },
                                singleLine = true,
                                isError = uiState.amountError != null,
                                supportingText = uiState.amountError?.let { msg -> { Text(msg) } }
                                    ?: { Text("Whole rupees only (${uiState.currency.symbol})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("budget_amount_input")
                            )
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Budget Period", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BudgetPeriodType.entries.forEach { period ->
                                    FilterChip(
                                        selected = uiState.periodType == period,
                                        onClick = { onPeriodTypeSelected(period) },
                                        label = { Text(period.label) },
                                        modifier = Modifier.testTag("budget_period_${period.name.lowercase()}")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showStartPicker = true },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("budget_start_date_button")
                                ) {
                                    Icon(imageVector = Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = " Start: ${DateTimeFormatter.formatDate(uiState.startDateMillis)}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }

                                if (uiState.periodType == BudgetPeriodType.CUSTOM_RANGE) {
                                    val endDisplay = uiState.endDateMillis?.let { DateTimeFormatter.formatDate(it) } ?: "Select"
                                    OutlinedButton(
                                        onClick = { showEndPicker = true },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("budget_end_date_button")
                                    ) {
                                        Icon(imageVector = Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = " End: $endDisplay",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }

                            if (uiState.dateError != null) {
                                Text(
                                    text = uiState.dateError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            if (uiState.periodType == BudgetPeriodType.YEARLY) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text("Align with Financial Year", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = "Starts month ${uiState.financialYearStartMonth} (configured in Settings)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = uiState.useFinancialYearForYearly,
                                        onCheckedChange = onUseFinancialYearChanged
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.budgetType != BudgetType.OVERALL) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (uiState.budgetType == BudgetType.CATEGORY) {
                                            "Expense Category"
                                        } else {
                                            "Included Expense Categories"
                                        },
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    TextButton(
                                        onClick = onManageCategoriesClick,
                                        modifier = Modifier.testTag("budget_manage_categories_button")
                                    ) {
                                        Text("Manage")
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    uiState.availableCategories.forEach { cat ->
                                        FilterChip(
                                            selected = cat.id in uiState.selectedCategoryIds,
                                            onClick = { onToggleCategory(cat.id) },
                                            label = { Text(cat.name) },
                                            modifier = Modifier.testTag("budget_category_chip_${cat.id}")
                                        )
                                    }
                                }
                                if (uiState.categoryError != null) {
                                    Text(
                                        text = uiState.categoryError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.periodType != BudgetPeriodType.CUSTOM_RANGE) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Budget Rollover", style = MaterialTheme.typography.titleSmall)
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    SegmentedButton(
                                        selected = uiState.rolloverMode == BudgetRolloverMode.RESET,
                                        onClick = { onRolloverModeSelected(BudgetRolloverMode.RESET) },
                                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                                        modifier = Modifier.testTag("rollover_reset")
                                    ) {
                                        Text("Reset")
                                    }
                                    SegmentedButton(
                                        selected = uiState.rolloverMode == BudgetRolloverMode.CARRY_FORWARD,
                                        onClick = { onRolloverModeSelected(BudgetRolloverMode.CARRY_FORWARD) },
                                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                                        modifier = Modifier.testTag("rollover_carry_forward")
                                    ) {
                                        Text("Carry Forward")
                                    }
                                }
                                Text(
                                    text = if (uiState.rolloverMode == BudgetRolloverMode.CARRY_FORWARD) {
                                        "Unused balance increases next period's limit; overspending reduces next period's limit."
                                    } else {
                                        "Each new period starts cleanly with the base spending limit."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (uiState.budgetType == BudgetType.CUSTOM) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Overlapping Expense Handling", style = MaterialTheme.typography.titleSmall)
                                BudgetOverlapMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = uiState.overlapMode == mode,
                                        onClick = { onOverlapModeSelected(mode) },
                                        label = { Text(mode.label) },
                                        modifier = Modifier.testTag("overlap_${mode.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.availableWallets.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Exclude Wallets (Optional)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Expenses from excluded wallets won't count toward this budget.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    uiState.availableWallets.forEach { wallet ->
                                        FilterChip(
                                            selected = wallet.id in uiState.excludedWalletIds,
                                            onClick = { onToggleExcludedWallet(wallet.id) },
                                            label = { Text(wallet.name) },
                                            modifier = Modifier.testTag("exclude_wallet_${wallet.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Icon & Color", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BudgetIcon.entries.forEach { icon ->
                                    val selected = uiState.icon == icon
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onIconSelected(icon) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = icon.toImageVector(),
                                                contentDescription = icon.label,
                                                tint = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WalletColor.entries.forEach { color ->
                                    val selected = uiState.color == color
                                    val accent = color.toAccentColor()
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { onColorSelected(color) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(accent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "${color.label} selected",
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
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
                            label = { Text("Description (Optional)") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("budget_description_input")
                        )
                    }

                    item {
                        Button(
                            onClick = onSaveClick,
                            enabled = !uiState.isSaving,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("save_budget_button")
                        ) {
                            if (uiState.isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text(
                                    text = if (isEditing) "Save Changes" else "Create Budget",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStartPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeFormatter.localStartOfDayToUtcPickerMillis(uiState.startDateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            onStartDateSelected(DateTimeFormatter.utcPickerMillisToLocalStartOfDay(it))
                        }
                        showStartPicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showStartPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showEndPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeFormatter.localStartOfDayToUtcPickerMillis(
                uiState.endDateMillis ?: uiState.startDateMillis
            )
        )
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            onEndDateSelected(DateTimeFormatter.utcPickerMillisToLocalStartOfDay(it))
                        }
                        showEndPicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showEndPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
