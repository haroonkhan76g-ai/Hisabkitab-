package com.hisabkitab.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.BudgetOverlapMode
import com.hisabkitab.app.models.BudgetPeriodType
import com.hisabkitab.app.models.BudgetRolloverMode
import com.hisabkitab.app.viewmodels.BudgetSettingsUiState

private val MONTH_NAMES = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BudgetSettingsScreen(
    uiState: BudgetSettingsUiState,
    onBackClick: () -> Unit,
    onDefaultRolloverChanged: (BudgetRolloverMode) -> Unit,
    onDefaultOverlapChanged: (BudgetOverlapMode) -> Unit,
    onDefaultPeriodChanged: (BudgetPeriodType) -> Unit,
    onToggleExcludedWallet: (Long) -> Unit,
    onToggleAlertLevel: (Int) -> Unit,
    onRemoveAlertLevel: (Int) -> Unit,
    onNewThresholdInputChanged: (String) -> Unit,
    onAddAlertLevel: () -> Unit,
    onExceededAlertsToggled: (Boolean) -> Unit,
    onNotificationsToggled: (Boolean) -> Unit,
    onFinancialYearStartMonthChanged: (Int) -> Unit,
    onSaveSettings: () -> Unit,
    onClearFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onNotificationsToggled(granted)
    }

    LaunchedEffect(uiState.message, uiState.error) {
        val msg = uiState.error ?: uiState.message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearFeedback()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Budget Settings",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("budget_settings_back")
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
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Default Rollover & Period", style = MaterialTheme.typography.titleMedium)
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    SegmentedButton(
                                        selected = uiState.settings.defaultRolloverMode == BudgetRolloverMode.RESET,
                                        onClick = { onDefaultRolloverChanged(BudgetRolloverMode.RESET) },
                                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                                    ) { Text("Reset") }
                                    SegmentedButton(
                                        selected = uiState.settings.defaultRolloverMode == BudgetRolloverMode.CARRY_FORWARD,
                                        onClick = { onDefaultRolloverChanged(BudgetRolloverMode.CARRY_FORWARD) },
                                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                                    ) { Text("Carry Forward") }
                                }

                                Text("Default Recurring Period", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        BudgetPeriodType.DAILY,
                                        BudgetPeriodType.WEEKLY,
                                        BudgetPeriodType.MONTHLY,
                                        BudgetPeriodType.YEARLY
                                    ).forEach { period ->
                                        FilterChip(
                                            selected = uiState.settings.defaultPeriodType == period,
                                            onClick = { onDefaultPeriodChanged(period) },
                                            label = { Text(period.label) }
                                        )
                                    }
                                }

                                Text("Default Custom Budget Overlap", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BudgetOverlapMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = uiState.settings.defaultOverlapMode == mode,
                                            onClick = { onDefaultOverlapChanged(mode) },
                                            label = { Text(mode.label) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Financial Year Starting Month", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Yearly budgets with Financial Year alignment use this month as the 12-month start (e.g., July in Pakistan).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MONTH_NAMES.forEachIndexed { index, name ->
                                        val monthOneBased = index + 1
                                        FilterChip(
                                            selected = uiState.financialYearStartMonth == monthOneBased,
                                            onClick = { onFinancialYearStartMonthChanged(monthOneBased) },
                                            label = { Text(name) },
                                            modifier = Modifier.testTag("fy_month_$monthOneBased")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.availableWallets.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Default Excluded Wallets", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Pre-excluded when creating new budgets.",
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
                                                label = { Text(wallet.name) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Budget Alert Thresholds", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Each threshold triggers once per budget period and resets on the next period.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                uiState.alertLevels.forEach { level ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${level.percentage}% of limit",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Switch(
                                                checked = level.isEnabled,
                                                onCheckedChange = { onToggleAlertLevel(level.percentage) },
                                                modifier = Modifier.testTag("alert_toggle_${level.percentage}")
                                            )
                                            IconButton(
                                                onClick = { onRemoveAlertLevel(level.percentage) },
                                                modifier = Modifier.testTag("alert_remove_${level.percentage}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove ${level.percentage}% threshold"
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = uiState.newThresholdInput,
                                        onValueChange = onNewThresholdInputChanged,
                                        label = { Text("Add threshold (%)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("custom_threshold_input")
                                    )
                                    Button(
                                        onClick = onAddAlertLevel,
                                        modifier = Modifier.height(52.dp).testTag("add_threshold_button")
                                    ) {
                                        Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add Threshold")
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text("Exceeded Budget Warnings (> 100%)", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = "Warn immediately when spending crosses over the limit.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = uiState.settings.exceededAlertsEnabled,
                                        onCheckedChange = onExceededAlertsToggled
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text("Local Device Notifications", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = "Post local Android notifications alongside in-app alerts.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = uiState.settings.notificationsEnabled,
                                        onCheckedChange = { enabled ->
                                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                onNotificationsToggled(enabled)
                                            }
                                        },
                                        modifier = Modifier.testTag("budget_notifications_switch")
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = onSaveSettings,
                            enabled = !uiState.isSaving,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("save_budget_settings_button")
                        ) {
                            Text(
                                text = "Save Budget Settings",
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
