package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.PocketMoneyActionConfirmationDialog
import com.hisabkitab.app.components.categoryIconFor
import com.hisabkitab.app.models.PocketMoneyTargetScope
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.repositories.PocketMoneyEndpoint
import com.hisabkitab.app.repositories.PocketMoneyReturnTarget
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.PocketMoneyStrings
import com.hisabkitab.app.viewmodels.PocketMoneyActionMode
import com.hisabkitab.app.viewmodels.PocketMoneyActionUiState
import com.hisabkitab.app.viewmodels.PocketMoneySpendEntryMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PocketMoneyActionScreen(
    uiState: PocketMoneyActionUiState,
    onBackClick: () -> Unit,
    onAmountChanged: (String) -> Unit,
    onAvailableWalletSelected: (Long) -> Unit,
    onAllocateTargetScopeSelected: (PocketMoneyTargetScope) -> Unit,
    onAllocateTargetSubWalletSelected: (Long) -> Unit,
    onFromEndpointSelected: (PocketMoneyEndpoint) -> Unit,
    onToEndpointSelected: (PocketMoneyEndpoint) -> Unit,
    onReturnTargetSelected: (PocketMoneyReturnTarget) -> Unit,
    onCategorySelected: (Long) -> Unit,
    onSpendEntryModeChanged: (PocketMoneySpendEntryMode) -> Unit,
    onDateSelected: (Long) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onReviewClick: () -> Unit,
    onConfirmPreview: () -> Unit,
    onDismissPreview: () -> Unit,
    onSubmitSpending: () -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = PocketMoneyStrings.forLanguage(uiState.language)
    val layoutDirection = if (uiState.language == ReportLanguage.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr
    var showDatePicker by remember { mutableStateOf(false) }

    val screenTitle = when (uiState.mode) {
        PocketMoneyActionMode.ALLOCATE -> labels.allocateAction
        PocketMoneyActionMode.TRANSFER -> labels.transferAction
        PocketMoneyActionMode.SPEND -> labels.spendAction
        PocketMoneyActionMode.RETURN -> labels.returnAction
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .imePadding(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(screenTitle, style = MaterialTheme.typography.titleLarge) },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("pm_action_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = labels.backContentDescription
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
                val themeColors = LocalHisabKitabColors.current
                val appearance = LocalHisabKitabAppearance.current
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(horizontal = appearance.screenPadding, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
                ) {
                    if (uiState.mode == PocketMoneyActionMode.SPEND) {
                        item {
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = uiState.spendEntryMode == PocketMoneySpendEntryMode.QUICK,
                                    onClick = { onSpendEntryModeChanged(PocketMoneySpendEntryMode.QUICK) },
                                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                    icon = { Icon(Icons.Rounded.FlashOn, contentDescription = null) },
                                    modifier = Modifier.testTag("pm_spend_quick_mode")
                                ) {
                                    Text(labels.quickEntryLabel)
                                }
                                SegmentedButton(
                                    selected = uiState.spendEntryMode == PocketMoneySpendEntryMode.DETAILED,
                                    onClick = { onSpendEntryModeChanged(PocketMoneySpendEntryMode.DETAILED) },
                                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                    icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                                    modifier = Modifier.testTag("pm_spend_detailed_mode")
                                ) {
                                    Text(labels.detailedEntryLabel)
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = uiState.amountText,
                            onValueChange = onAmountChanged,
                            label = { Text("${labels.amountLabel} (${uiState.currency.symbol})") },
                            supportingText = {
                                Text(uiState.amountError ?: labels.wholeUnitsHelper)
                            },
                            isError = uiState.amountError != null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pm_action_amount_input")
                        )
                    }

                    when (uiState.mode) {
                        PocketMoneyActionMode.ALLOCATE -> {
                            item {
                                AvailableWalletSelectorCard(
                                    title = labels.sourceLabel,
                                    uiState = uiState,
                                    labels = labels,
                                    onWalletSelected = onAvailableWalletSelected
                                )
                            }
                            item {
                                AllocateTargetCard(
                                    uiState = uiState,
                                    labels = labels,
                                    onScopeSelected = onAllocateTargetScopeSelected,
                                    onSubWalletSelected = onAllocateTargetSubWalletSelected
                                )
                            }
                        }

                        PocketMoneyActionMode.TRANSFER -> {
                            item {
                                PocketMoneyEndpointSelectorCard(
                                    title = labels.sourceLabel,
                                    selected = uiState.fromEndpoint,
                                    uiState = uiState,
                                    labels = labels,
                                    tagPrefix = "pm_transfer_from",
                                    onSelected = onFromEndpointSelected
                                )
                            }
                            item {
                                PocketMoneyEndpointSelectorCard(
                                    title = labels.destinationLabel,
                                    selected = uiState.toEndpoint,
                                    uiState = uiState,
                                    labels = labels,
                                    tagPrefix = "pm_transfer_to",
                                    onSelected = onToEndpointSelected
                                )
                            }
                        }

                        PocketMoneyActionMode.SPEND -> {
                            item {
                                PocketMoneyEndpointSelectorCard(
                                    title = labels.sourceLabel,
                                    selected = uiState.fromEndpoint,
                                    uiState = uiState,
                                    labels = labels,
                                    tagPrefix = "pm_spend_from",
                                    onSelected = onFromEndpointSelected
                                )
                            }
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = labels.categoryLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            uiState.expenseCategories.forEach { category ->
                                                FilterChip(
                                                    selected = uiState.selectedCategoryId == category.id,
                                                    onClick = { onCategorySelected(category.id) },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = categoryIconFor(
                                                                iconKey = category.iconKey,
                                                                type = TransactionType.EXPENSE
                                                            ),
                                                            contentDescription = category.name,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    },
                                                    label = { Text(category.name) },
                                                    modifier = Modifier.testTag("pm_category_chip_${category.id}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        PocketMoneyActionMode.RETURN -> {
                            item {
                                PocketMoneyEndpointSelectorCard(
                                    title = labels.sourceLabel,
                                    selected = uiState.fromEndpoint,
                                    uiState = uiState,
                                    labels = labels,
                                    tagPrefix = "pm_return_from",
                                    onSelected = onFromEndpointSelected
                                )
                            }
                            item {
                                ReturnDestinationCard(
                                    uiState = uiState,
                                    labels = labels,
                                    onReturnTargetSelected = onReturnTargetSelected,
                                    onWalletSelected = onAvailableWalletSelected
                                )
                            }
                        }
                    }

                    val showOptionalFields = uiState.mode != PocketMoneyActionMode.SPEND ||
                        uiState.spendEntryMode == PocketMoneySpendEntryMode.DETAILED
                    if (showOptionalFields) {
                        item {
                            OutlinedButton(
                                onClick = { showDatePicker = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pm_action_date_button")
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = labels.dateLabel)
                                Spacer(Modifier.size(8.dp))
                                Text("${labels.dateLabel}: ${DateTimeFormatter.formatDate(uiState.dateMillis)}")
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = uiState.description,
                                onValueChange = onDescriptionChanged,
                                label = { Text(labels.descriptionOptionalLabel) },
                                maxLines = 3,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pm_action_description_input")
                            )
                        }
                    }

                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Text(
                                text = if (uiState.mode == PocketMoneyActionMode.SPEND) {
                                    labels.spendingExpenseNote
                                } else {
                                    labels.internalMovementNote
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    uiState.generalError?.let { errorMsg ->
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = appearance.innerShape,
                                color = themeColors.expense.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, themeColors.expense.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = themeColors.expense
                                    )
                                    Text(
                                        text = errorMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = themeColors.expense
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                if (uiState.mode == PocketMoneyActionMode.SPEND) {
                                    onSubmitSpending()
                                } else {
                                    onReviewClick()
                                }
                            },
                            enabled = !uiState.isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pm_action_submit_button")
                        ) {
                            if (uiState.isSubmitting) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.size(8.dp))
                            }
                            Text(
                                if (uiState.mode == PocketMoneyActionMode.SPEND) {
                                    labels.recordSpendingLabel
                                } else {
                                    labels.reviewAndConfirmLabel
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showDatePicker) {
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = DateTimeFormatter.localStartOfDayToUtcPickerMillis(uiState.dateMillis)
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pickerState.selectedDateMillis?.let {
                                onDateSelected(DateTimeFormatter.utcPickerMillisToLocalStartOfDay(it))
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

        uiState.preview?.let { preview ->
            PocketMoneyActionConfirmationDialog(
                preview = preview,
                currency = uiState.currency,
                labels = labels,
                isSubmitting = uiState.isSubmitting,
                onConfirm = onConfirmPreview,
                onDismiss = onDismissPreview
            )
        }
    }
}
