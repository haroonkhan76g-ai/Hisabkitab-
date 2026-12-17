package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.LiveLayoutPreviewCard
import com.hisabkitab.app.models.SavingsAllocationMode
import com.hisabkitab.app.models.SavingsCalculationMethod
import com.hisabkitab.app.models.SecurityConstants
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DashboardStrings
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.OnboardingLocalizedStrings
import com.hisabkitab.app.viewmodels.OnboardingUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingSavingsStep(
    uiState: OnboardingUiState,
    strings: OnboardingLocalizedStrings,
    onGoalNameChanged: (String) -> Unit,
    onGoalTargetChanged: (String) -> Unit,
    onDeadlineSelected: (Long?) -> Unit,
    onAutoAllocationChanged: (Boolean) -> Unit,
    onModeSelected: (SavingsAllocationMode) -> Unit,
    onMethodSelected: (SavingsCalculationMethod) -> Unit,
    onPercentageChanged: (String) -> Unit,
    onFixedRupeesChanged: (String) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OnboardingStepHeader(
            title = strings.savingsTitle,
            subtitle = strings.savingsSubtitle
        )

        OutlinedTextField(
            value = uiState.draft.savingsGoalName,
            onValueChange = onGoalNameChanged,
            label = { Text(strings.savingsGoalNameLabel) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_savings_goal_name_input")
        )

        OutlinedTextField(
            value = uiState.draft.savingsGoalTargetRupees,
            onValueChange = onGoalTargetChanged,
            label = { Text(strings.savingsGoalTargetLabel) },
            prefix = { Text("${uiState.currency.symbol} ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_savings_goal_target_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("onboarding_savings_deadline_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = strings.savingsGoalDeadlineLabel,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = uiState.draft.savingsGoalDeadlineMillis?.let {
                        "  ${DateTimeFormatter.formatDate(it, uiState.dateFormatPreference.pattern)}"
                    } ?: "  ${strings.savingsGoalNoDeadline}",
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
            if (uiState.draft.savingsGoalDeadlineMillis != null) {
                TextButton(
                    onClick = { onDeadlineSelected(null) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(strings.savingsClearDateLabel)
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = strings.savingsAutoRuleToggle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = strings.savingsAutoRuleSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.draft.savingsAutoAllocationEnabled,
                        onCheckedChange = onAutoAllocationChanged,
                        modifier = Modifier.testTag("onboarding_savings_auto_switch")
                    )
                }

                if (uiState.draft.savingsAutoAllocationEnabled) {
                    Text(
                        text = strings.savingsModeLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = uiState.draft.savingsAllocationMode == SavingsAllocationMode.AUTOMATIC,
                            onClick = { onModeSelected(SavingsAllocationMode.AUTOMATIC) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("onboarding_savings_mode_auto")
                        ) { Text(strings.savingsModeAutomatic) }
                        SegmentedButton(
                            selected = uiState.draft.savingsAllocationMode == SavingsAllocationMode.CONFIRMATION,
                            onClick = { onModeSelected(SavingsAllocationMode.CONFIRMATION) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("onboarding_savings_mode_confirm")
                        ) { Text(strings.savingsModeConfirmation) }
                    }

                    Text(
                        text = strings.savingsMethodLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = uiState.draft.savingsCalculationMethod == SavingsCalculationMethod.PERCENTAGE,
                            onClick = { onMethodSelected(SavingsCalculationMethod.PERCENTAGE) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("onboarding_savings_method_pct")
                        ) { Text(strings.savingsMethodPercentage) }
                        SegmentedButton(
                            selected = uiState.draft.savingsCalculationMethod == SavingsCalculationMethod.FIXED_AMOUNT,
                            onClick = { onMethodSelected(SavingsCalculationMethod.FIXED_AMOUNT) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("onboarding_savings_method_fixed")
                        ) { Text(strings.savingsMethodFixed) }
                    }

                    if (uiState.draft.savingsCalculationMethod == SavingsCalculationMethod.PERCENTAGE) {
                        OutlinedTextField(
                            value = uiState.draft.savingsPercentage,
                            onValueChange = onPercentageChanged,
                            label = { Text(strings.savingsPercentageLabel) },
                            suffix = { Text("%") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_savings_percentage_input")
                        )
                    } else {
                        OutlinedTextField(
                            value = uiState.draft.savingsFixedRupees,
                            onValueChange = onFixedRupeesChanged,
                            label = { Text(strings.savingsFixedLabel) },
                            prefix = { Text("${uiState.currency.symbol} ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_savings_fixed_input")
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = strings.savingsNotContributionNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showDatePicker) {
        val initialUtc = uiState.draft.savingsGoalDeadlineMillis?.let {
            DateTimeFormatter.localStartOfDayToUtcPickerMillis(it)
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtc)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utc ->
                            onDeadlineSelected(DateTimeFormatter.utcPickerMillisToLocalStartOfDay(utc))
                        }
                        showDatePicker = false
                    }
                ) { Text(strings.continueLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.backLabel) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingBudgetStep(
    uiState: OnboardingUiState,
    strings: OnboardingLocalizedStrings,
    onMonthlyBudgetChanged: (String) -> Unit,
    onEnableCategoryBudgetChanged: (Boolean) -> Unit,
    onCategoryBudgetNameChanged: (String) -> Unit,
    onCategoryBudgetAmountChanged: (String) -> Unit,
    onToggleBudgetCategory: (Long) -> Unit,
    onToggleAlertThreshold: (Int) -> Unit,
    onExceededAlertsChanged: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OnboardingStepHeader(
            title = strings.budgetTitle,
            subtitle = strings.budgetSubtitle
        )

        OutlinedTextField(
            value = uiState.draft.monthlyBudgetAmountRupees,
            onValueChange = onMonthlyBudgetChanged,
            label = { Text(strings.budgetMonthlyAmountLabel) },
            placeholder = { Text(strings.budgetMonthlyHint) },
            prefix = { Text("${uiState.currency.symbol} ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_monthly_budget_input")
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.budgetCategoryToggle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = uiState.draft.enableCategoryBudget,
                        onCheckedChange = onEnableCategoryBudgetChanged,
                        modifier = Modifier.testTag("onboarding_category_budget_switch")
                    )
                }

                if (uiState.draft.enableCategoryBudget) {
                    OutlinedTextField(
                        value = uiState.draft.categoryBudgetName,
                        onValueChange = onCategoryBudgetNameChanged,
                        label = { Text(strings.budgetCategoryNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_category_budget_name_input")
                    )
                    OutlinedTextField(
                        value = uiState.draft.categoryBudgetAmountRupees,
                        onValueChange = onCategoryBudgetAmountChanged,
                        label = { Text(strings.budgetCategoryAmountLabel) },
                        prefix = { Text("${uiState.currency.symbol} ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_category_budget_amount_input")
                    )

                    Text(
                        text = strings.budgetCategoryPickerLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.expenseCategories.forEach { category ->
                            val selected = category.id in uiState.draft.selectedBudgetCategoryIds
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleBudgetCategory(category.id) },
                                label = { Text(category.name) },
                                modifier = Modifier.testTag("onboarding_budget_cat_${category.id}")
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.budgetAlertsLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(50, 75, 80, 90, 100).forEach { threshold ->
                        val active = threshold in uiState.draft.budgetAlertThresholds
                        FilterChip(
                            selected = active,
                            onClick = { onToggleAlertThreshold(threshold) },
                            label = { Text("$threshold%") },
                            modifier = Modifier.testTag("onboarding_budget_alert_$threshold")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.budgetExceededAlertsToggle,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = uiState.draft.budgetExceededAlertsEnabled,
                        onCheckedChange = onExceededAlertsChanged,
                        modifier = Modifier.testTag("onboarding_budget_exceeded_switch")
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = strings.budgetNotExpenseNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingSecurityStep(
    uiState: OnboardingUiState,
    strings: OnboardingLocalizedStrings,
    onPinLengthSelected: (Int) -> Unit,
    onPinDigitsChanged: (String) -> Unit,
    onConfirmPinDigitsChanged: (String) -> Unit,
    onToggleShowPin: () -> Unit,
    onEnableFingerprintToggled: (Boolean) -> Unit
) {
    val bioAvailable = uiState.biometricCapability == BiometricCapabilityStatus.AVAILABLE

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OnboardingStepHeader(
            title = strings.securityTitle,
            subtitle = strings.securitySubtitle
        )

        if (uiState.securityState.isPinConfigured) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_security_already_configured")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = strings.securityAlreadyConfiguredTitle,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.securityAlreadyConfiguredTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.securityAlreadyConfiguredBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.securityPinLengthLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SecurityConstants.SUPPORTED_PIN_LENGTHS.forEach { len ->
                        FilterChip(
                            selected = uiState.pinForm.selectedLength == len,
                            onClick = { onPinLengthSelected(len) },
                            label = { Text(strings.securityPinDigitsLabel(len)) },
                            modifier = Modifier.testTag("onboarding_pin_length_$len")
                        )
                    }
                }
            }

            val transformation = if (uiState.pinForm.showPin) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            }

            OutlinedTextField(
                value = uiState.pinForm.pinDigits,
                onValueChange = onPinDigitsChanged,
                label = { Text("${strings.securityPinLabel} (${uiState.pinForm.selectedLength})") },
                visualTransformation = transformation,
                trailingIcon = {
                    IconButton(
                        onClick = onToggleShowPin,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("onboarding_toggle_show_pin")
                    ) {
                        Icon(
                            imageVector = if (uiState.pinForm.showPin) {
                                Icons.Rounded.VisibilityOff
                            } else {
                                Icons.Rounded.Visibility
                            },
                            contentDescription = if (uiState.pinForm.showPin) {
                                strings.securityHidePin
                            } else {
                                strings.securityShowPin
                            }
                        )
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_pin_input")
            )

            OutlinedTextField(
                value = uiState.pinForm.confirmPinDigits,
                onValueChange = onConfirmPinDigitsChanged,
                label = { Text(strings.securityConfirmPinLabel) },
                visualTransformation = transformation,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_confirm_pin_input")
            )
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = strings.securityFingerprintToggle,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = strings.securityFingerprintToggle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (bioAvailable) {
                                    strings.securityFingerprintHardwareAvailable
                                } else {
                                    strings.securityFingerprintUnavailable
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = if (uiState.securityState.isPinConfigured) {
                            uiState.securityState.fingerprintEnabled
                        } else {
                            uiState.pinForm.enableFingerprint
                        },
                        enabled = bioAvailable,
                        onCheckedChange = onEnableFingerprintToggled,
                        modifier = Modifier.testTag("onboarding_fingerprint_switch")
                    )
                }

                HorizontalDivider()

                Text(
                    text = strings.securityPinFallbackExplanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("onboarding_pin_fallback_notice")
                )
            }
        }
    }
}

@Composable
fun OnboardingDashboardStep(
    uiState: OnboardingUiState,
    strings: OnboardingLocalizedStrings,
    onLayoutSelected: (String) -> Unit
) {
    val dashLabels = remember(uiState.language) { DashboardStrings.forLanguage(uiState.language) }
    val selectedLayout = uiState.selectedLayout

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OnboardingStepHeader(
            title = strings.dashboardTitle,
            subtitle = strings.dashboardSubtitle
        )

        Text(
            text = strings.dashboardLayoutsLabel,
            style = MaterialTheme.typography.labelLarge
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            uiState.dashboardLayouts.forEach { layout ->
                val isSelected = layout.id == uiState.selectedLayoutId
                Surface(
                    onClick = { onLayoutSelected(layout.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_layout_${layout.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = layout.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (layout.isDefault) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = strings.dashboardDefaultBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        RadioButton(selected = isSelected, onClick = null)
                    }
                }
            }
        }

        val previewTotalMinor = uiState.existingWallets.sumOf { it.balanceMinor }
        LiveLayoutPreviewCard(
            layoutName = selectedLayout.name,
            visibleCards = selectedLayout.visibleCardsInOrder,
            visibleQuickActions = selectedLayout.visibleQuickActionsInOrder,
            totalNetBalanceMinor = previewTotalMinor,
            currency = uiState.currency,
            themePreference = uiState.themePreference,
            language = uiState.language,
            labels = dashLabels
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = strings.dashboardCustomizeLaterNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun OnboardingCompletionStep(
    uiState: OnboardingUiState,
    strings: OnboardingLocalizedStrings
) {
    val summary = remember(uiState) { uiState.buildSummary() }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = strings.completionTitle,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.completionTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.completionSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_completion_summary")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.completionSummaryHeading,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                SummaryRow(
                    label = strings.summaryLanguageLabel,
                    value = summary.language.nativeLabel
                )
                SummaryRow(
                    label = strings.summaryThemeLabel,
                    value = strings.themeName(summary.themePreference)
                )
                SummaryRow(
                    label = strings.summaryCurrencyDateLabel,
                    value = "${summary.currency.code} (${summary.currency.symbol}) • ${summary.dateFormatPreference.label}"
                )
                SummaryRow(
                    label = strings.summaryWalletLabel,
                    value = if (summary.configuredWalletName != null) {
                        val opening = summary.configuredWalletOpeningBalanceRupees ?: 0L
                        "${summary.configuredWalletName} (${CurrencyFormatter.formatRupees(opening, summary.currency)})"
                    } else {
                        strings.summarySkippedValue
                    }
                )
                SummaryRow(
                    label = strings.summarySavingsLabel,
                    value = buildList {
                        if (summary.configuredGoalName != null && summary.configuredGoalTargetRupees != null) {
                            add(
                                "${summary.configuredGoalName} (${
                                    CurrencyFormatter.formatRupees(
                                        summary.configuredGoalTargetRupees,
                                        summary.currency
                                    )
                                })"
                            )
                        }
                        if (summary.savingsAutoAllocationSummary != null) {
                            add(summary.savingsAutoAllocationSummary)
                        }
                    }.joinToString(" • ").ifEmpty { strings.summarySkippedValue }
                )
                SummaryRow(
                    label = strings.summaryBudgetLabel,
                    value = buildList {
                        if (summary.configuredOverallBudgetRupees != null) {
                            add(
                                CurrencyFormatter.formatRupees(
                                    summary.configuredOverallBudgetRupees,
                                    summary.currency
                                )
                            )
                        }
                        if (summary.configuredCategoryBudgetName != null && summary.configuredCategoryBudgetRupees != null) {
                            add(
                                "${summary.configuredCategoryBudgetName}: ${
                                    CurrencyFormatter.formatRupees(
                                        summary.configuredCategoryBudgetRupees,
                                        summary.currency
                                    )
                                }"
                            )
                        }
                    }.joinToString(" • ").ifEmpty { strings.summarySkippedValue }
                )
                SummaryRow(
                    label = strings.summarySecurityLabel,
                    value = when {
                        summary.appLockConfigured && summary.fingerprintEnabled ->
                            strings.summaryPinAndBiometricValue
                        summary.appLockConfigured && uiState.draft.securityConfiguredInOnboarding ->
                            strings.summaryPinOnlyValue
                        summary.appLockConfigured ->
                            strings.summaryExistingLockKept
                        else -> strings.summarySkippedValue
                    }
                )
                SummaryRow(
                    label = strings.summaryDashboardLabel,
                    value = summary.selectedLayoutName,
                    showDivider = false
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    showDivider: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(0.4f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(0.6f)
            )
        }
        if (showDivider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
    }
}
