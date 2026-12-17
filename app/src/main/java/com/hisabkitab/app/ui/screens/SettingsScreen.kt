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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.BuildConfig
import com.hisabkitab.app.components.AboutHisabKitabDialog
import com.hisabkitab.app.components.AppearanceCustomizationPanel
import com.hisabkitab.app.components.HisabKitabBrandHeader
import com.hisabkitab.app.components.RecurringReminderTimeDialog
import com.hisabkitab.app.models.AutoLockTimeout
import com.hisabkitab.app.models.BiometricAuthOutcome
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.PocketMoneyAllocationMode
import com.hisabkitab.app.models.PocketMoneyCalculationMethod
import com.hisabkitab.app.models.PocketMoneyTargetScope
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.SavingsAllocationMode
import com.hisabkitab.app.models.SavingsCalculationMethod
import com.hisabkitab.app.models.SavingsTargetScope
import com.hisabkitab.app.repositories.SecurityState
import com.hisabkitab.app.settings.AppearanceMode
import com.hisabkitab.app.settings.DateFormatPreference
import com.hisabkitab.app.settings.InterfaceDensityPreference
import com.hisabkitab.app.settings.TextSizePreference
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.BiometricCryptoPrepResult
import com.hisabkitab.app.utilities.BiometricHelper
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.RecurringStrings
import com.hisabkitab.app.utilities.SecurityStrings
import com.hisabkitab.app.viewmodels.SettingsUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onThemeSelected: (ThemePreference) -> Unit,
    onAppearanceModeSelected: (AppearanceMode) -> Unit = {},
    onTextSizeSelected: (TextSizePreference) -> Unit = {},
    onInterfaceDensitySelected: (InterfaceDensityPreference) -> Unit = {},
    onReducedAnimationsToggled: (Boolean) -> Unit = {},
    onCurrencySelected: (CurrencyOption) -> Unit,
    onDateFormatSelected: (DateFormatPreference) -> Unit = {},
    onBiometricPreferenceChanged: (Boolean) -> Unit,
    onSaveSavingsAllocationSettings: (
        autoAllocationEnabled: Boolean,
        allocationMode: SavingsAllocationMode,
        calculationMethod: SavingsCalculationMethod,
        fixedAmountRupees: Long,
        percentage: Int,
        defaultTargetType: SavingsTargetScope,
        defaultGoalId: Long?
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onClearSavingsFeedback: () -> Unit = {},
    onSavePocketMoneyAllocationSettings: (
        autoAllocationEnabled: Boolean,
        allocationMode: PocketMoneyAllocationMode,
        calculationMethod: PocketMoneyCalculationMethod,
        fixedAmountRupees: Long,
        percentage: Int,
        defaultTargetScope: PocketMoneyTargetScope,
        defaultSubWalletId: Long?
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onClearPocketMoneyFeedback: () -> Unit = {},
    onSaveRecurringSettings: (
        notificationsEnabled: Boolean,
        defaultReminderHour: Int,
        defaultReminderMinute: Int,
        soundEnabled: Boolean,
        preferredLanguage: ReportLanguage,
        catchUpAllMissed: Boolean
    ) -> Unit = { _, _, _, _, _, _ -> },
    onClearRecurringFeedback: () -> Unit = {},
    onOpenRecurringTransactionsClick: () -> Unit = {},
    onFinancialYearStartMonthChanged: (Int) -> Unit = {},
    onOpenBudgetSettingsClick: () -> Unit = {},
    onOpenCategoriesAndSourcesClick: () -> Unit = {},
    onOpenDashboardCustomizationClick: () -> Unit = {},
    onOpenBackupRestoreClick: () -> Unit = {},
    securityState: SecurityState = SecurityState(),
    onOpenSecuritySettingsClick: () -> Unit = {},
    onSetupPinClick: () -> Unit = {},
    onChangePinClick: () -> Unit = {},
    onDisableAppLockClick: () -> Unit = {},
    onFingerprintToggle: (Boolean) -> Unit = { onBiometricPreferenceChanged(it) },
    onAutoLockTimeoutSelected: (AutoLockTimeout) -> Unit = {},
    onLockNowClick: () -> Unit = {},
    onAllNotificationsToggled: (Boolean) -> Unit = {},
    onNotificationPrivacyToggled: (Boolean) -> Unit = {},
    onOpenNotificationSettingsClick: () -> Unit = {},
    onOpenFinancialRemindersClick: () -> Unit = {},
    onRefreshNotificationStatus: () -> Unit = {},
    onOpenWelcome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshNotificationStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val fragmentActivity = context as? FragmentActivity
    val securityLabels = SecurityStrings.forLanguage(ReportLanguage.ENGLISH)
    val effectiveCapability = if (securityState.isPinConfigured || securityState.biometricCapability != BiometricCapabilityStatus.UNAVAILABLE) {
        securityState.biometricCapability
    } else {
        uiState.biometricCapability
    }
    val biometricDescription = when {
        !securityState.appLockEnabled -> securityLabels.fingerprintRequiresPinSummary
        securityState.fingerprintEnabled -> securityLabels.fingerprintEnabledSummary
        effectiveCapability == BiometricCapabilityStatus.AVAILABLE -> securityLabels.fingerprintAvailableSummary
        effectiveCapability == BiometricCapabilityStatus.NOT_ENROLLED -> securityLabels.fingerprintNotEnrolledSummary
        effectiveCapability == BiometricCapabilityStatus.NO_HARDWARE -> securityLabels.fingerprintNoHardwareSummary
        else -> securityLabels.fingerprintUnavailableSummary
    }

    var showAboutDialog by remember { mutableStateOf(false) }

    if (showAboutDialog) {
        AboutHisabKitabDialog(
            onDismiss = { showAboutDialog = false },
            onRunSetupWizard = onOpenWelcome
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Settings",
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
            val appearance = LocalHisabKitabAppearance.current
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .testTag("settings_list"),
                contentPadding = PaddingValues(horizontal = appearance.screenPadding, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
            ) {
                item {
                    val themeOptions = buildList {
                        add(ThemePreference.SYSTEM)
                        add(ThemePreference.EMERALD_FINANCE)
                        add(ThemePreference.ROYAL_BANKING)
                        add(ThemePreference.BLACK_LUXE)
                        add(ThemePreference.MODERN_MINIMAL)
                        add(ThemePreference.DIGITAL_WEALTH)
                        if (uiState.preferences.themePreference == ThemePreference.LIGHT ||
                            uiState.preferences.themePreference == ThemePreference.DARK
                        ) {
                            add(uiState.preferences.themePreference)
                        }
                    }
                    SettingsSectionCard(
                        icon = Icons.Rounded.Palette,
                        title = "Theme & Appearance",
                        subtitle = "${securityLabels.themeNameLabel(uiState.preferences.themePreference)} • ${uiState.preferences.appearanceMode.label} • ${uiState.preferences.textSizePreference.label} • ${uiState.preferences.interfaceDensity.label}"
                    ) {
                        AppearanceCustomizationPanel(
                            preferences = uiState.preferences,
                            selectedCurrency = uiState.selectedCurrency,
                            themeOptions = themeOptions,
                            securityLabels = securityLabels,
                            onThemeSelected = onThemeSelected,
                            onAppearanceModeSelected = onAppearanceModeSelected,
                            onTextSizeSelected = onTextSizeSelected,
                            onInterfaceDensitySelected = onInterfaceDensitySelected,
                            onReducedAnimationsToggled = onReducedAnimationsToggled
                        )
                    }
                }

                item {
                    SettingsSectionCard(
                        icon = Icons.Rounded.DashboardCustomize,
                        title = "Dashboard Customization",
                        subtitle = "Manage saved layouts, visible cards, drag order, and quick actions"
                    ) {
                        OutlinedButton(
                            onClick = onOpenDashboardCustomizationClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_dashboard_customization_from_settings")
                        ) {
                            Text("Customize Dashboard Layouts")
                        }
                    }
                }

                item {
                    SettingsSectionCard(
                        icon = Icons.Rounded.CurrencyExchange,
                        title = "Currency & Date Format",
                        subtitle = "${uiState.selectedCurrency.displayName} (${uiState.selectedCurrency.code}) • ${uiState.preferences.dateFormatPreference.label}"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CurrencyOption.entries.forEach { currency ->
                                    FilterChip(
                                        selected = uiState.selectedCurrency == currency,
                                        onClick = { onCurrencySelected(currency) },
                                        label = { Text("${currency.code} (${currency.symbol})") },
                                        modifier = Modifier.testTag("currency_chip_${currency.code.lowercase()}")
                                    )
                                }
                            }
                            Text(
                                text = "Date Format",
                                style = MaterialTheme.typography.labelLarge
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val sampleMillis = remember { System.currentTimeMillis() }
                                DateFormatPreference.entries.forEach { formatOption ->
                                    FilterChip(
                                        selected = uiState.preferences.dateFormatPreference == formatOption,
                                        onClick = { onDateFormatSelected(formatOption) },
                                        label = {
                                            Text("${formatOption.label} (${DateTimeFormatter.formatDate(sampleMillis, formatOption.pattern)})")
                                        },
                                        modifier = Modifier.testTag("date_format_chip_${formatOption.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                    SettingsSectionCard(
                        icon = Icons.Rounded.PieChart,
                        title = "Budgets & Financial Year",
                        subtitle = "FY starts ${months.getOrElse(uiState.preferences.financialYearStartMonth - 1) { "Jan" }}"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                months.forEachIndexed { idx, label ->
                                    val monthNumber = idx + 1
                                    FilterChip(
                                        selected = uiState.preferences.financialYearStartMonth == monthNumber,
                                        onClick = { onFinancialYearStartMonthChanged(monthNumber) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("settings_fy_month_$monthNumber")
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenBudgetSettingsClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_budget_settings_from_settings")
                            ) {
                                Text("Configure Budget Rules & Alerts")
                            }
                        }
                    }
                }

                item {
                    SettingsSectionCard(
                        icon = Icons.Rounded.Category,
                        title = "Categories & Income Sources",
                        subtitle = "Manage income categories, income sources, and expense categories"
                    ) {
                    OutlinedButton(
                        onClick = onOpenCategoriesAndSourcesClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_categories_from_settings")
                    ) {
                        Text("Manage Categories & Sources")
                    }
                }
            }

            item {
                val notifStatus = uiState.notificationSystemStatus
                val hasOsBlocker = notifStatus != null &&
                    (notifStatus.isGloballyBlockedInOs || notifStatus.channels.any { !it.isEnabledInOs })
                val notifSubtitle = when {
                    hasOsBlocker -> "Action needed: Android notification permission or channel is off"
                    !uiState.notificationPreferences.allNotificationsEnabled -> "All app notifications are currently paused"
                    uiState.notificationPreferences.hideSensitiveContent -> "Active • Privacy redaction ON"
                    else -> "4 channels active • Budget, Recurring, Reminders & Security"
                }
                SettingsSectionCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Notifications & Reminders",
                    subtitle = notifSubtitle
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "All Notifications",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Master switch for Budget, Recurring, Financial Reminders, and Security alerts.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.notificationPreferences.allNotificationsEnabled,
                                onCheckedChange = onAllNotificationsToggled,
                                modifier = Modifier.testTag("settings_all_notifications_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Notification Privacy",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Hide amounts, wallet names, and notes on lock screen & alerts.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.notificationPreferences.hideSensitiveContent,
                                onCheckedChange = onNotificationPrivacyToggled,
                                modifier = Modifier.testTag("settings_notif_privacy_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenNotificationSettingsClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("open_notification_settings_from_settings")
                            ) {
                                Text("Channels & Preferences")
                            }
                            OutlinedButton(
                                onClick = onOpenFinancialRemindersClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("open_financial_reminders_from_settings")
                            ) {
                                Text("Financial Reminders")
                            }
                        }
                    }
                }
            }

                item {
                    SettingsSectionCard(
                        icon = Icons.Rounded.Backup,
                        title = "Backup & Restore",
                        subtitle = "Manual verified offline archives & restore"
                    ) {
                        OutlinedButton(
                            onClick = onOpenBackupRestoreClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_backup_restore_from_settings")
                        ) {
                            Text("Open Backup & Restore")
                        }
                    }
                }

                item {
                    val savedCfg = uiState.savingsSettings
                    var autoEnabled by remember(savedCfg) { mutableStateOf(savedCfg.autoAllocationEnabled) }
                    var mode by remember(savedCfg) { mutableStateOf(savedCfg.allocationMode) }
                    var method by remember(savedCfg) { mutableStateOf(savedCfg.calculationMethod) }
                    var fixedText by remember(savedCfg) { mutableStateOf(savedCfg.fixedAmountRupees.toString()) }
                    var pctText by remember(savedCfg) { mutableStateOf(savedCfg.percentage.toString()) }
                    var targetScope by remember(savedCfg) { mutableStateOf(savedCfg.defaultTargetType) }
                    var defaultGoalId by remember(savedCfg) { mutableStateOf(savedCfg.defaultGoalId) }

                    LaunchedEffect(uiState.activeGoals) {
                        if (targetScope == SavingsTargetScope.GOAL &&
                            uiState.activeGoals.none { it.id == defaultGoalId }
                        ) {
                            defaultGoalId = uiState.activeGoals.firstOrNull()?.id
                            if (defaultGoalId == null) {
                                targetScope = SavingsTargetScope.GENERAL
                            }
                        }
                    }

                    SettingsSectionCard(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Automatic Savings Allocation",
                        subtitle = "Set aside a portion of new income into Savings"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Enable Auto-Allocation on Income",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Applies only to newly recorded income in spending wallets.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = autoEnabled,
                                    onCheckedChange = {
                                        autoEnabled = it
                                        onClearSavingsFeedback()
                                    },
                                    modifier = Modifier.testTag("savings_auto_enable_switch")
                                )
                            }

                            Text(
                                text = "Allocation Mode",
                                style = MaterialTheme.typography.labelLarge
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = mode == SavingsAllocationMode.AUTOMATIC,
                                    onClick = {
                                        mode = SavingsAllocationMode.AUTOMATIC
                                        onClearSavingsFeedback()
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                                    modifier = Modifier.testTag("savings_mode_automatic")
                                ) {
                                    Text("Automatic")
                                }
                                SegmentedButton(
                                    selected = mode == SavingsAllocationMode.CONFIRMATION,
                                    onClick = {
                                        mode = SavingsAllocationMode.CONFIRMATION
                                        onClearSavingsFeedback()
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                                    modifier = Modifier.testTag("savings_mode_confirmation")
                                ) {
                                    Text("Confirmation")
                                }
                            }

                            Text(
                                text = "Calculation Method",
                                style = MaterialTheme.typography.labelLarge
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = method == SavingsCalculationMethod.PERCENTAGE,
                                    onClick = {
                                        method = SavingsCalculationMethod.PERCENTAGE
                                        onClearSavingsFeedback()
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                                    modifier = Modifier.testTag("savings_method_percentage")
                                ) {
                                    Text("Percentage (%)")
                                }
                                SegmentedButton(
                                    selected = method == SavingsCalculationMethod.FIXED_AMOUNT,
                                    onClick = {
                                        method = SavingsCalculationMethod.FIXED_AMOUNT
                                        onClearSavingsFeedback()
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                                    modifier = Modifier.testTag("savings_method_fixed")
                                ) {
                                    Text("Fixed (${uiState.selectedCurrency.symbol})")
                                }
                            }

                            if (method == SavingsCalculationMethod.PERCENTAGE) {
                                OutlinedTextField(
                                    value = pctText,
                                    onValueChange = {
                                        pctText = it.filter { ch -> ch.isDigit() }
                                        onClearSavingsFeedback()
                                    },
                                    label = { Text("Percentage of Income (1 - 100%)") },
                                    suffix = { Text("%") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("savings_percentage_input")
                                )
                            } else {
                                OutlinedTextField(
                                    value = fixedText,
                                    onValueChange = {
                                        fixedText = it.filter { ch -> ch.isDigit() }
                                        onClearSavingsFeedback()
                                    },
                                    label = { Text("Fixed Amount (${uiState.selectedCurrency.code})") },
                                    prefix = { Text("${uiState.selectedCurrency.symbol} ") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("savings_fixed_amount_input")
                                )
                            }

                            Text(
                                text = "Default Savings Target",
                                style = MaterialTheme.typography.labelLarge
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = targetScope == SavingsTargetScope.GENERAL,
                                    onClick = {
                                        targetScope = SavingsTargetScope.GENERAL
                                        defaultGoalId = null
                                        onClearSavingsFeedback()
                                    },
                                    label = { Text("General Savings") },
                                    modifier = Modifier.testTag("savings_default_general_chip")
                                )
                                uiState.activeGoals.forEach { goal ->
                                    FilterChip(
                                        selected = targetScope == SavingsTargetScope.GOAL && defaultGoalId == goal.id,
                                        onClick = {
                                            targetScope = SavingsTargetScope.GOAL
                                            defaultGoalId = goal.id
                                            onClearSavingsFeedback()
                                        },
                                        label = { Text(goal.name) },
                                        modifier = Modifier.testTag("savings_default_goal_${goal.id}")
                                    )
                                }
                            }

                            if (uiState.savingsAllocationError != null) {
                                Text(
                                    text = uiState.savingsAllocationError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else if (uiState.savingsAllocationSavedMessage != null) {
                                Text(
                                    text = uiState.savingsAllocationSavedMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LocalHisabKitabColors.current.income
                                )
                            }

                            Button(
                                onClick = {
                                    onSaveSavingsAllocationSettings(
                                        autoEnabled,
                                        mode,
                                        method,
                                        fixedText.toLongOrNull() ?: 0L,
                                        pctText.toIntOrNull() ?: 0,
                                        targetScope,
                                        defaultGoalId
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_savings_allocation_settings_button")
                            ) {
                                Text("Save Savings Rules")
                            }
                        }
                    }
                }

                item {
                    val savedPm = uiState.pocketMoneySettings
                    var pmEnabled by remember(savedPm) { mutableStateOf(savedPm.autoAllocationEnabled) }
                    var pmMode by remember(savedPm) { mutableStateOf(savedPm.allocationMode) }
                    var pmMethod by remember(savedPm) { mutableStateOf(savedPm.calculationMethod) }
                    var pmFixedText by remember(savedPm) { mutableStateOf(savedPm.fixedAmountRupees.toString()) }
                    var pmPctText by remember(savedPm) { mutableStateOf(savedPm.percentage.toString()) }
                    var pmScope by remember(savedPm) { mutableStateOf(savedPm.defaultTargetScope) }
                    var pmSubId by remember(savedPm) { mutableStateOf(savedPm.defaultSubWalletId) }

                    LaunchedEffect(uiState.activePocketMoneySubWallets) {
                        if (pmScope == PocketMoneyTargetScope.SUB_WALLET &&
                            uiState.activePocketMoneySubWallets.none { it.id == pmSubId }
                        ) {
                            pmSubId = uiState.activePocketMoneySubWallets.firstOrNull()?.id
                            if (pmSubId == null) {
                                pmScope = PocketMoneyTargetScope.MAIN
                            }
                        }
                    }

                    SettingsSectionCard(
                        icon = Icons.Rounded.Payments,
                        title = "Automatic Pocket Money Allocation",
                        subtitle = "Set aside a portion of new income for Pocket Money"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Enable Auto-Allocation on Income",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Transfers selected amount or % from new income wallet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = pmEnabled,
                                    onCheckedChange = {
                                        pmEnabled = it
                                        onClearPocketMoneyFeedback()
                                    },
                                    modifier = Modifier.testTag("pm_auto_enable_switch")
                                )
                            }

                            Text(text = "Allocation Mode", style = MaterialTheme.typography.labelLarge)
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = pmMode == PocketMoneyAllocationMode.AUTOMATIC,
                                    onClick = {
                                        pmMode = PocketMoneyAllocationMode.AUTOMATIC
                                        onClearPocketMoneyFeedback()
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                                    modifier = Modifier.testTag("pm_mode_automatic")
                                ) { Text("Automatic") }
                                SegmentedButton(
                                    selected = pmMode == PocketMoneyAllocationMode.CONFIRMATION,
                                    onClick = {
                                        pmMode = PocketMoneyAllocationMode.CONFIRMATION
                                        onClearPocketMoneyFeedback()
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                                    modifier = Modifier.testTag("pm_mode_confirmation")
                                ) { Text("Confirmation") }
                            }

                            Text(text = "Calculation Method", style = MaterialTheme.typography.labelLarge)
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = pmMethod == PocketMoneyCalculationMethod.PERCENTAGE,
                                    onClick = {
                                        pmMethod = PocketMoneyCalculationMethod.PERCENTAGE
                                        onClearPocketMoneyFeedback()
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                                    modifier = Modifier.testTag("pm_method_percentage")
                                ) { Text("Percentage (%)") }
                                SegmentedButton(
                                    selected = pmMethod == PocketMoneyCalculationMethod.FIXED_AMOUNT,
                                    onClick = {
                                        pmMethod = PocketMoneyCalculationMethod.FIXED_AMOUNT
                                        onClearPocketMoneyFeedback()
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                                    modifier = Modifier.testTag("pm_method_fixed")
                                ) { Text("Fixed (${uiState.selectedCurrency.symbol})") }
                            }

                            if (pmMethod == PocketMoneyCalculationMethod.PERCENTAGE) {
                                OutlinedTextField(
                                    value = pmPctText,
                                    onValueChange = {
                                        pmPctText = it.filter { ch -> ch.isDigit() }
                                        onClearPocketMoneyFeedback()
                                    },
                                    label = { Text("Percentage of Income (1 - 100%)") },
                                    suffix = { Text("%") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pm_percentage_input")
                                )
                            } else {
                                OutlinedTextField(
                                    value = pmFixedText,
                                    onValueChange = {
                                        pmFixedText = it.filter { ch -> ch.isDigit() }
                                        onClearPocketMoneyFeedback()
                                    },
                                    label = { Text("Fixed Amount (${uiState.selectedCurrency.code})") },
                                    prefix = { Text("${uiState.selectedCurrency.symbol} ") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pm_fixed_amount_input")
                                )
                            }

                            Text(text = "Default Pocket Money Target", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = pmScope == PocketMoneyTargetScope.MAIN,
                                    onClick = {
                                        pmScope = PocketMoneyTargetScope.MAIN
                                        pmSubId = null
                                        onClearPocketMoneyFeedback()
                                    },
                                    label = { Text("Main Pocket Money") },
                                    modifier = Modifier.testTag("pm_default_main_chip")
                                )
                                uiState.activePocketMoneySubWallets.forEach { sub ->
                                    FilterChip(
                                        selected = pmScope == PocketMoneyTargetScope.SUB_WALLET && pmSubId == sub.id,
                                        onClick = {
                                            pmScope = PocketMoneyTargetScope.SUB_WALLET
                                            pmSubId = sub.id
                                            onClearPocketMoneyFeedback()
                                        },
                                        label = { Text(sub.name) },
                                        modifier = Modifier.testTag("pm_default_sub_${sub.id}")
                                    )
                                }
                            }

                            if (uiState.pocketMoneyAllocationError != null) {
                                Text(
                                    text = uiState.pocketMoneyAllocationError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else if (uiState.pocketMoneyAllocationSavedMessage != null) {
                                Text(
                                    text = uiState.pocketMoneyAllocationSavedMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LocalHisabKitabColors.current.income
                                )
                            }

                            Button(
                                onClick = {
                                    onSavePocketMoneyAllocationSettings(
                                        pmEnabled,
                                        pmMode,
                                        pmMethod,
                                        pmFixedText.toLongOrNull() ?: 0L,
                                        pmPctText.toIntOrNull() ?: 0,
                                        pmScope,
                                        pmSubId
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_pm_allocation_settings_button")
                            ) {
                                Text("Save Pocket Money Rules")
                            }
                        }
                    }
                }

                item {
                    val context = LocalContext.current
                    val savedRec = uiState.recurringSettings
                    var recNotifEnabled by remember(savedRec) { mutableStateOf(savedRec.notificationsEnabled) }
                    var recSoundEnabled by remember(savedRec) { mutableStateOf(savedRec.soundEnabled) }
                    var recCatchUpAll by remember(savedRec) { mutableStateOf(savedRec.catchUpAllMissed) }
                    var recHour by remember(savedRec) { mutableStateOf(savedRec.defaultReminderHour) }
                    var recMinute by remember(savedRec) { mutableStateOf(savedRec.defaultReminderMinute) }
                    var recLang by remember(savedRec) { mutableStateOf(savedRec.preferredLanguage) }
                    var showTimeDialog by remember { mutableStateOf(false) }

                    var hasNotificationPermission by remember {
                        mutableStateOf(
                            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                        )
                    }
                    val notifPermissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) { granted ->
                        hasNotificationPermission = granted
                        if (granted) {
                            recNotifEnabled = true
                        }
                    }

                    SettingsSectionCard(
                        icon = Icons.Rounded.EventRepeat,
                        title = "Recurring Reminders & Sound",
                        subtitle = "Offline reminders, default alert time & catch-up behavior"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Enable Reminder Notifications",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (hasNotificationPermission) {
                                            "Dispatch local notifications for reminder-mode schedules."
                                        } else {
                                            "Android notification permission required on Android 13+."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (hasNotificationPermission) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        }
                                    )
                                }
                                Switch(
                                    checked = recNotifEnabled,
                                    onCheckedChange = { checked ->
                                        recNotifEnabled = checked
                                        onClearRecurringFeedback()
                                        if (checked && !hasNotificationPermission &&
                                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                        ) {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    modifier = Modifier.testTag("recurring_notif_enable_switch")
                                )
                            }

                            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                OutlinedButton(
                                    onClick = {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("grant_notification_permission_button")
                                ) {
                                    Text("Grant Notification Permission")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Notification Sound",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Use sound channel instead of silent reminders by default.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = recSoundEnabled,
                                    onCheckedChange = {
                                        recSoundEnabled = it
                                        onClearRecurringFeedback()
                                    },
                                    modifier = Modifier.testTag("recurring_sound_switch")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Catch Up All Missed Occurrences",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Record/remind all missed dates when reopening after offline gaps.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = recCatchUpAll,
                                    onCheckedChange = {
                                        recCatchUpAll = it
                                        onClearRecurringFeedback()
                                    },
                                    modifier = Modifier.testTag("recurring_catchup_switch")
                                )
                            }

                            OutlinedButton(
                                onClick = { showTimeDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("recurring_default_time_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Default Reminder Time: ${RecurringStrings.formatTime(recHour, recMinute)}")
                            }

                            Text(text = "Recurring UI Language", style = MaterialTheme.typography.labelLarge)
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = recLang == ReportLanguage.ENGLISH,
                                    onClick = {
                                        recLang = ReportLanguage.ENGLISH
                                        onClearRecurringFeedback()
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                                    modifier = Modifier.testTag("recurring_lang_english")
                                ) { Text("English") }
                                SegmentedButton(
                                    selected = recLang == ReportLanguage.URDU,
                                    onClick = {
                                        recLang = ReportLanguage.URDU
                                        onClearRecurringFeedback()
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                                    modifier = Modifier.testTag("recurring_lang_urdu")
                                ) { Text("اردو") }
                            }

                            if (uiState.recurringSavedMessage != null) {
                                Text(
                                    text = uiState.recurringSavedMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LocalHisabKitabColors.current.income
                                )
                            }

                            Button(
                                onClick = {
                                    onSaveRecurringSettings(
                                        recNotifEnabled,
                                        recHour,
                                        recMinute,
                                        recSoundEnabled,
                                        recLang,
                                        recCatchUpAll
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_recurring_settings_button")
                            ) {
                                Text("Save Recurring Preferences")
                            }

                            OutlinedButton(
                                onClick = onOpenRecurringTransactionsClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_recurring_from_settings")
                            ) {
                                Text("Manage Recurring Schedules")
                            }
                        }
                    }

                    if (showTimeDialog) {
                        RecurringReminderTimeDialog(
                            initialHour = recHour,
                            initialMinute = recMinute,
                            onConfirm = { h, m ->
                                recHour = h
                                recMinute = m
                                onClearRecurringFeedback()
                                showTimeDialog = false
                            },
                            onDismiss = { showTimeDialog = false }
                        )
                    }
                }

                item {
                    SettingsSectionCard(
                        icon = Icons.Rounded.Fingerprint,
                        title = "Security & App Lock",
                        subtitle = if (securityState.appLockEnabled) {
                            "${securityState.pinLength}-digit PIN • Auto-lock: ${securityLabels.autoLockTimeoutLabel(securityState.autoLockTimeout)}"
                        } else {
                            "Offline PIN, fingerprint & screen privacy"
                        }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (securityState.appLockEnabled) "App Lock Enabled" else "Enable App Lock",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Protect your ledger with a 4–8 digit PBKDF2 PIN in Android Keystore.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = securityState.appLockEnabled,
                                    onCheckedChange = { enable ->
                                        if (enable) onSetupPinClick() else onDisableAppLockClick()
                                    },
                                    modifier = Modifier.testTag("settings_app_lock_switch")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Unlock with Fingerprint",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = biometricDescription,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = securityState.fingerprintEnabled,
                                    enabled = securityState.appLockEnabled &&
                                        effectiveCapability == BiometricCapabilityStatus.AVAILABLE,
                                    onCheckedChange = { enable ->
                                        if (!enable) {
                                            onFingerprintToggle(false)
                                        } else if (fragmentActivity == null) {
                                            onFingerprintToggle(true)
                                        } else {
                                            val helper = BiometricHelper(fragmentActivity)
                                            val prep = helper.prepareBiometricCryptoObject(createIfMissing = true)
                                            val prompt = helper.createBiometricPrompt(fragmentActivity) { outcome ->
                                                if (outcome == BiometricAuthOutcome.Success) {
                                                    onFingerprintToggle(true)
                                                }
                                            }
                                            if (prep is BiometricCryptoPrepResult.Ready) {
                                                prompt.authenticate(
                                                    helper.buildPromptInfo(
                                                        title = securityLabels.biometricSetupPromptTitle,
                                                        subtitle = securityLabels.biometricSetupPromptSubtitle,
                                                        negativeButtonText = securityLabels.cancelAction,
                                                        useStrongOnly = true
                                                    ),
                                                    prep.cryptoObject
                                                )
                                            } else {
                                                prompt.authenticate(
                                                    helper.buildPromptInfo(
                                                        title = securityLabels.biometricSetupPromptTitle,
                                                        subtitle = securityLabels.biometricSetupPromptSubtitle,
                                                        negativeButtonText = securityLabels.cancelAction,
                                                        useStrongOnly = false
                                                    )
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("biometric_preference_switch")
                                )
                            }

                            if (securityState.appLockEnabled) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AutoLockTimeout.entries.forEach { timeout ->
                                        FilterChip(
                                            selected = securityState.autoLockTimeout == timeout,
                                            onClick = { onAutoLockTimeoutSelected(timeout) },
                                            label = { Text(securityLabels.autoLockTimeoutLabel(timeout)) },
                                            modifier = Modifier.testTag("settings_autolock_${timeout.key}")
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onChangePinClick,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("settings_change_pin_button")
                                    ) {
                                        Text("Change PIN")
                                    }
                                    Button(
                                        onClick = onLockNowClick,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("settings_lock_now_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp).padding(end = 6.dp)
                                        )
                                        Text("Lock Now")
                                    }
                                }
                            } else {
                                Button(
                                    onClick = onSetupPinClick,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_setup_pin_button")
                                ) {
                                    Text("Set Up Security PIN")
                                }
                            }

                            OutlinedButton(
                                onClick = onOpenSecuritySettingsClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_security_settings_from_settings")
                            ) {
                                Text("Open Security & App Lock")
                            }
                        }
                    }
                }

                item {
                    SettingsSectionCard(
                        icon = Icons.Rounded.Info,
                        title = "About HisabKitab",
                        subtitle = "Version ${BuildConfig.VERSION_NAME} • Offline-first personal ledger",
                        modifier = Modifier.testTag("settings_about_hisabkitab_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            HisabKitabBrandHeader(
                                title = "HisabKitab",
                                subtitle = "Private Offline Ledger • ${BuildConfig.APPLICATION_ID}",
                                badgeSize = 44.dp
                            )
                            Text(
                                text = "HisabKitab stores all financial data in a local Room SQLite database (v9) and settings in Jetpack DataStore. No accounts, Firebase, or cloud sync are used.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedButton(
                                onClick = { showAboutDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("about_hisabkitab_details_button")
                            ) {
                                Text("About HisabKitab & Brand Info")
                            }

                            OutlinedButton(
                                onClick = onOpenWelcome,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("view_welcome_button")
                            ) {
                                Text("Run Guided Setup Wizard")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        modifier = modifier,
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(appearance.elementSpacing)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}
