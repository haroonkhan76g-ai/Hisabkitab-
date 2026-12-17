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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.AutoAllocationResultDialog
import com.hisabkitab.app.components.EditTransactionPreviewDialog
import com.hisabkitab.app.components.IncomeAllocationSuggestionDialog
import com.hisabkitab.app.components.OverdraftWarningDialog
import com.hisabkitab.app.components.categoryIconFor
import com.hisabkitab.app.components.incomeSourceIconFor
import com.hisabkitab.app.components.toAccentColor
import com.hisabkitab.app.components.toImageVector
import androidx.compose.ui.graphics.Color
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.viewmodels.AddEditTransactionUiState
import com.hisabkitab.app.viewmodels.TransactionEntryMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionScreen(
    uiState: AddEditTransactionUiState,
    onBackClick: () -> Unit,
    onEntryModeChanged: (TransactionEntryMode) -> Unit,
    onTypeSelected: (TransactionType) -> Unit,
    onAmountChanged: (String) -> Unit,
    onCategorySelected: (Long) -> Unit,
    onIncomeSourceSelected: (Long?) -> Unit = {},
    onManageCatalogClick: (Int) -> Unit = {},
    onWalletSelected: (Long) -> Unit,
    onDateSelected: (Long) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onCreateWalletClick: () -> Unit,
    onSaveClick: () -> Unit,
    onConfirmEditPreview: () -> Unit,
    onDismissEditPreview: () -> Unit,
    onConfirmOverdraftProceed: () -> Unit,
    onDismissOverdraftWarning: () -> Unit,
    onConfirmPendingAllocation: () -> Unit = {},
    onSkipPendingAllocation: () -> Unit = {},
    onConfirmPendingPocketMoneyAllocation: () -> Unit = {},
    onSkipPendingPocketMoneyAllocation: () -> Unit = {},
    onDismissAutoAllocationNotice: () -> Unit = {},
    onDismissBudgetAlertNotice: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isEditing = uiState.editingTransactionId != null
    val screenTitle = if (isEditing) "Edit Transaction" else "Add Transaction"
    var showDatePicker by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = screenTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("tx_editor_back")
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
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (uiState.notFound) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 520.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Transaction not found", style = MaterialTheme.typography.headlineSmall)
                    Button(onClick = onBackClick) {
                        Text("Back")
                    }
                }
            } else {
                val themeColors = LocalHisabKitabColors.current
                val appearance = LocalHisabKitabAppearance.current
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(horizontal = appearance.screenPadding, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
                ) {
                    if (uiState.generalError != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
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
                                Text(
                                    text = "Entry Mode",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    SegmentedButton(
                                        selected = uiState.entryMode == TransactionEntryMode.QUICK,
                                        onClick = { onEntryModeChanged(TransactionEntryMode.QUICK) },
                                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Rounded.FlashOn,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        modifier = Modifier.testTag("entry_mode_quick")
                                    ) {
                                        Text("Quick Entry")
                                    }
                                    SegmentedButton(
                                        selected = uiState.entryMode == TransactionEntryMode.DETAILED,
                                        onClick = { onEntryModeChanged(TransactionEntryMode.DETAILED) },
                                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        modifier = Modifier.testTag("entry_mode_detailed")
                                    ) {
                                        Text("Detailed Entry")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Transaction Type",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val incomeSelected = uiState.type == TransactionType.INCOME
                                val expenseSelected = uiState.type == TransactionType.EXPENSE

                                Surface(
                                    onClick = { onTypeSelected(TransactionType.INCOME) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("tx_type_income"),
                                    shape = appearance.buttonShape,
                                    color = if (incomeSelected) {
                                        themeColors.income.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                                    border = BorderStroke(
                                        width = if (incomeSelected) 2.dp else 1.dp,
                                        color = if (incomeSelected) {
                                            themeColors.income
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    )
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                            contentDescription = null,
                                            tint = if (incomeSelected) themeColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text(
                                            text = "Income",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (incomeSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (incomeSelected) themeColors.income else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { onTypeSelected(TransactionType.EXPENSE) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("tx_type_expense"),
                                    shape = appearance.buttonShape,
                                    color = if (expenseSelected) {
                                        themeColors.expense.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                                    border = BorderStroke(
                                        width = if (expenseSelected) 2.dp else 1.dp,
                                        color = if (expenseSelected) {
                                            themeColors.expense
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    )
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ShoppingBag,
                                            contentDescription = null,
                                            tint = if (expenseSelected) themeColors.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text(
                                            text = "Expense",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (expenseSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (expenseSelected) themeColors.expense else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = uiState.amountText,
                            onValueChange = onAmountChanged,
                            label = { Text("Amount (${uiState.currency.code})") },
                            prefix = { Text("${uiState.currency.symbol} ") },
                            placeholder = { Text("0") },
                            singleLine = true,
                            isError = uiState.amountError != null,
                            supportingText = {
                                if (uiState.amountError != null) {
                                    Text(uiState.amountError)
                                } else {
                                    Text("Whole rupees only (no decimals or paisa)")
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tx_amount_input")
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Category",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                TextButton(
                                    onClick = {
                                        onManageCatalogClick(
                                            if (uiState.type == TransactionType.INCOME) 0 else 2
                                        )
                                    },
                                    modifier = Modifier.testTag("tx_manage_categories_button")
                                ) {
                                    Text("Manage")
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                uiState.availableCategories.forEach { category ->
                                    val isSelected = uiState.selectedCategoryId == category.id
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { onCategorySelected(category.id) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = categoryIconFor(category.iconKey, category.type),
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(category.name) },
                                        modifier = Modifier.testTag("tx_category_${category.id}")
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

                    if (uiState.type == TransactionType.INCOME) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Income Source (Optional)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    TextButton(
                                        onClick = { onManageCatalogClick(1) },
                                        modifier = Modifier.testTag("tx_manage_income_sources_button")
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
                                        modifier = Modifier.testTag("tx_income_source_none")
                                    )
                                    uiState.availableIncomeSources.forEach { source ->
                                        val isSelected = uiState.selectedIncomeSourceId == source.id
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { onIncomeSourceSelected(source.id) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = incomeSourceIconFor(source.iconKey),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text(source.name) },
                                            modifier = Modifier.testTag("tx_income_source_${source.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Wallet",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (uiState.availableWallets.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                            Text(
                                                text = "No active wallet available. Create or activate a wallet before recording a transaction.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = onCreateWalletClick,
                                            modifier = Modifier.testTag("tx_create_wallet_cta")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text("Create Wallet")
                                        }
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    uiState.availableWallets.forEach { wallet ->
                                        val isSelected = uiState.selectedWalletId == wallet.id
                                        val accent = wallet.color.toAccentColor()
                                        Surface(
                                            onClick = { onWalletSelected(wallet.id) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isSelected) {
                                                accent.copy(alpha = 0.14f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLowest
                                            },
                                            border = BorderStroke(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("tx_wallet_${wallet.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = wallet.icon.toImageVector(),
                                                        contentDescription = wallet.name,
                                                        tint = accent,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                    Column {
                                                        Text(
                                                            text = wallet.name,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                        Text(
                                                            text = wallet.walletType.displayName,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = CurrencyFormatter.formatMinorUnits(
                                                        wallet.balanceMinor,
                                                        uiState.currency
                                                    ),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (uiState.walletError != null) {
                                Text(
                                    text = uiState.walletError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    if (uiState.entryMode == TransactionEntryMode.DETAILED || isEditing) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Transaction Date",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    onClick = { showDatePicker = true },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tx_date_picker_button")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CalendarMonth,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = DateTimeFormatter.formatDate(uiState.transactionDateMillis),
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                        }
                                        Text(
                                            text = "Change",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = uiState.description,
                                onValueChange = onDescriptionChanged,
                                label = { Text("Description (Optional)") },
                                placeholder = { Text("e.g., Weekly groceries, electricity bill") },
                                maxLines = 3,
                                supportingText = { Text("Up to 200 characters") },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tx_description_input")
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onBackClick,
                                enabled = !uiState.isSaving,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("cancel_tx_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Cancel")
                            }

                            Button(
                                onClick = onSaveClick,
                                enabled = !uiState.isSaving && uiState.availableWallets.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (uiState.type == TransactionType.INCOME) {
                                        themeColors.income
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    contentColor = if (uiState.type == TransactionType.INCOME) {
                                        if (themeColors.isDark) Color(0xFF032319) else Color.White
                                    } else {
                                        MaterialTheme.colorScheme.onPrimary
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(54.dp)
                                    .testTag("save_tx_button"),
                                shape = appearance.buttonShape
                            ) {
                                if (uiState.isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text(
                                        text = if (isEditing) "Review & Save" else "Save Transaction",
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
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeFormatter.localStartOfDayToUtcPickerMillis(
                uiState.transactionDateMillis
            )
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            onDateSelected(DateTimeFormatter.utcPickerMillisToLocalStartOfDay(utcMillis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    uiState.editPreview?.let { preview ->
        EditTransactionPreviewDialog(
            preview = preview,
            currency = uiState.currency,
            onConfirm = onConfirmEditPreview,
            onDismiss = onDismissEditPreview
        )
    }

    uiState.overdraftWarning?.let { warning ->
        OverdraftWarningDialog(
            warning = warning,
            currency = uiState.currency,
            onConfirmProceed = onConfirmOverdraftProceed,
            onDismiss = onDismissOverdraftWarning
        )
    }

    uiState.pendingAllocationSuggestion?.let { suggestion ->
        IncomeAllocationSuggestionDialog(
            suggestion = suggestion,
            currency = uiState.currency,
            onConfirm = onConfirmPendingAllocation,
            onSkip = onSkipPendingAllocation
        )
    }

    if (uiState.pendingAllocationSuggestion == null) {
        uiState.pendingPocketMoneySuggestion?.let { pmSuggestion ->
            val targetLabel = pmSuggestion.subWalletName ?: "Main Pocket Money"
            androidx.compose.material3.AlertDialog(
                onDismissRequest = onSkipPendingPocketMoneyAllocation,
                title = { Text("Allocate Part to Pocket Money?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Based on your Pocket Money rule (${pmSuggestion.calculationSummary}), allocate ${
                                CurrencyFormatter.formatRupees(pmSuggestion.suggestedAmountRupees, uiState.currency)
                            } from ${pmSuggestion.sourceWalletName} to $targetLabel?",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Income: ${
                                CurrencyFormatter.formatRupees(pmSuggestion.incomeAmountRupees, uiState.currency)
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onConfirmPendingPocketMoneyAllocation,
                        modifier = Modifier.testTag("confirm_pm_income_allocation_button")
                    ) {
                        Text("Allocate")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = onSkipPendingPocketMoneyAllocation,
                        modifier = Modifier.testTag("skip_pm_income_allocation_button")
                    ) {
                        Text("Skip")
                    }
                }
            )
        }
    }

    uiState.autoAllocationNotice?.let { notice ->
        AutoAllocationResultDialog(
            message = notice,
            onDismiss = onDismissAutoAllocationNotice
        )
    }

    uiState.budgetAlertNotice?.let { notice ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = onDismissBudgetAlertNotice,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = LocalHisabKitabColors.current.expense
                )
            },
            title = {
                Text("Budget Alert")
            },
            text = {
                Text(notice)
            },
            confirmButton = {
                Button(onClick = onDismissBudgetAlertNotice) {
                    Text("Got it")
                }
            }
        )
    }
}
