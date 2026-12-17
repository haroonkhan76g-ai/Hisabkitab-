package com.hisabkitab.app.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hisabkitab.app.components.RecurringReminderTimeDialog
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.utilities.NotificationStrings
import com.hisabkitab.app.utilities.RecurringStrings
import com.hisabkitab.app.viewmodels.NotificationSettingsUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotificationSettingsScreen(
    uiState: NotificationSettingsUiState,
    onBackClick: () -> Unit,
    onRefreshSystemStatus: () -> Unit,
    onAllNotificationsToggled: (Boolean) -> Unit,
    onBudgetAlertsToggled: (Boolean) -> Unit,
    onRecurringRemindersToggled: (Boolean) -> Unit,
    onFinancialRemindersToggled: (Boolean) -> Unit,
    onSecurityNotificationsToggled: (Boolean) -> Unit,
    onSoundToggled: (Boolean) -> Unit,
    onVibrationToggled: (Boolean) -> Unit,
    onHideSensitiveToggled: (Boolean) -> Unit,
    onCatchUpToggled: (Boolean) -> Unit,
    onDefaultSnoozeSelected: (Int) -> Unit,
    onDefaultTimeSelected: (Int, Int) -> Unit,
    onLanguageSelected: (ReportLanguage) -> Unit,
    onOpenBudgetRulesClick: () -> Unit,
    onOpenRecurringClick: () -> Unit,
    onOpenFinancialRemindersClick: () -> Unit,
    onClearHistory: () -> Unit,
    onClearFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = uiState.preferences
    val strings = NotificationStrings.forLanguage(prefs.preferredLanguage)
    val layoutDirection = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }
    var showTimeDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshSystemStatus()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshSystemStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearFeedback()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = strings.notifSettingsScreenTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("notif_settings_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.cancelButton
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                val next = if (prefs.preferredLanguage == ReportLanguage.ENGLISH) {
                                    ReportLanguage.URDU
                                } else {
                                    ReportLanguage.ENGLISH
                                }
                                onLanguageSelected(next)
                            },
                            modifier = Modifier.testTag("notif_settings_language_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = strings.languageLabel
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
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. OS Permission & Channel Health Card
                    item {
                        val status = uiState.systemStatus
                        val anyChannelBlocked = status?.channels?.any { !it.isEnabledInOs } == true
                        val hasIssue = status != null && (status.isGloballyBlockedInOs || anyChannelBlocked)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (hasIssue) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            border = BorderStroke(
                                1.dp,
                                if (hasIssue) {
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (hasIssue) {
                                            Icons.Rounded.WarningAmber
                                        } else {
                                            Icons.Rounded.CheckCircle
                                        },
                                        contentDescription = strings.osStatusTitle,
                                        tint = if (hasIssue) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                    Text(
                                        text = strings.osStatusTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                val warningText = when {
                                    status == null -> strings.osReadyStatusText
                                    !status.hasPostPermission -> strings.osPermissionMissingWarning
                                    !status.areAppNotificationsEnabledInOs -> strings.osAppBlockedWarning
                                    anyChannelBlocked -> strings.osChannelBlockedWarning
                                    else -> strings.osReadyStatusText
                                }
                                Text(
                                    text = warningText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (status?.hasPostPermission == false &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                    ) {
                                        Button(
                                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("notif_grant_permission_button")
                                        ) {
                                            Text(strings.grantPermissionButton)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                }
                                            } else {
                                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = android.net.Uri.fromParts("package", context.packageName, null)
                                                }
                                            }
                                            runCatching { context.startActivity(intent) }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("notif_open_system_settings_button")
                                    ) {
                                        Text(strings.openAndroidSettingsButton)
                                    }
                                }
                            }
                        }
                    }

                    // 2. Master Toggle & Category Controls
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                NotificationToggleRow(
                                    title = strings.masterToggleTitle,
                                    subtitle = strings.masterToggleSubtitle,
                                    checked = prefs.allNotificationsEnabled,
                                    onCheckedChange = { enabled ->
                                        onAllNotificationsToggled(enabled)
                                        if (enabled &&
                                            uiState.systemStatus?.hasPostPermission == false &&
                                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                        ) {
                                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    switchTestTag = "notif_master_switch"
                                )

                                Text(
                                    text = strings.categoriesSectionTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )

                                NotificationToggleRow(
                                    title = strings.budgetToggleTitle,
                                    subtitle = strings.budgetToggleSubtitle,
                                    checked = prefs.budgetAlertsEnabled,
                                    enabled = prefs.allNotificationsEnabled,
                                    onCheckedChange = onBudgetAlertsToggled,
                                    switchTestTag = "notif_budget_switch"
                                )
                                NotificationToggleRow(
                                    title = strings.recurringToggleTitle,
                                    subtitle = strings.recurringToggleSubtitle,
                                    checked = prefs.recurringRemindersEnabled,
                                    enabled = prefs.allNotificationsEnabled,
                                    onCheckedChange = onRecurringRemindersToggled,
                                    switchTestTag = "notif_recurring_switch"
                                )
                                NotificationToggleRow(
                                    title = strings.remindersToggleTitle,
                                    subtitle = strings.remindersToggleSubtitle,
                                    checked = prefs.financialRemindersEnabled,
                                    enabled = prefs.allNotificationsEnabled,
                                    onCheckedChange = onFinancialRemindersToggled,
                                    switchTestTag = "notif_financial_reminders_switch"
                                )
                                NotificationToggleRow(
                                    title = strings.securityToggleTitle,
                                    subtitle = strings.securityToggleSubtitle,
                                    checked = prefs.securityNotificationsEnabled,
                                    enabled = prefs.allNotificationsEnabled,
                                    onCheckedChange = onSecurityNotificationsToggled,
                                    switchTestTag = "notif_security_switch"
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(onClick = onOpenFinancialRemindersClick) {
                                        Text(strings.openRemindersAction)
                                    }
                                    OutlinedButton(onClick = onOpenBudgetRulesClick) {
                                        Text(strings.openBudgetRulesAction)
                                    }
                                    OutlinedButton(onClick = onOpenRecurringClick) {
                                        Text(strings.openRecurringAction)
                                    }
                                }
                            }
                        }
                    }

                    // 3. Sound, Vibration, Privacy & Behavior
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VisibilityOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = strings.behaviorSectionTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                NotificationToggleRow(
                                    title = strings.privacyTitle,
                                    subtitle = strings.privacySubtitle,
                                    checked = prefs.hideSensitiveContent,
                                    onCheckedChange = onHideSensitiveToggled,
                                    switchTestTag = "notif_privacy_switch"
                                )
                                NotificationToggleRow(
                                    title = strings.soundTitle,
                                    subtitle = strings.soundSubtitle,
                                    checked = prefs.soundEnabled,
                                    enabled = prefs.allNotificationsEnabled,
                                    onCheckedChange = onSoundToggled,
                                    switchTestTag = "notif_sound_switch"
                                )
                                NotificationToggleRow(
                                    title = strings.vibrationTitle,
                                    subtitle = strings.vibrationSubtitle,
                                    checked = prefs.vibrationEnabled,
                                    enabled = prefs.allNotificationsEnabled,
                                    onCheckedChange = onVibrationToggled,
                                    switchTestTag = "notif_vibration_switch"
                                )
                                NotificationToggleRow(
                                    title = strings.catchUpTitle,
                                    subtitle = strings.catchUpSubtitle,
                                    checked = prefs.catchUpMissedReminders,
                                    enabled = prefs.allNotificationsEnabled,
                                    onCheckedChange = onCatchUpToggled,
                                    switchTestTag = "notif_catchup_switch"
                                )

                                Text(
                                    text = strings.defaultSnoozeLabel,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(15, 30, 60, 1440).forEach { mins ->
                                        FilterChip(
                                            selected = prefs.defaultSnoozeMinutes == mins,
                                            onClick = { onDefaultSnoozeSelected(mins) },
                                            label = {
                                                Text(NotificationStrings.formatSnoozeOption(mins, prefs.preferredLanguage))
                                            },
                                            modifier = Modifier.testTag("notif_snooze_chip_$mins")
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = { showTimeDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("notif_default_time_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text("${strings.defaultTimeLabel}: ${RecurringStrings.formatTime(prefs.defaultReminderHour, prefs.defaultReminderMinute)}")
                                }

                                Text(
                                    text = strings.languageLabel,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    SegmentedButton(
                                        selected = prefs.preferredLanguage == ReportLanguage.ENGLISH,
                                        onClick = { onLanguageSelected(ReportLanguage.ENGLISH) },
                                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                                        modifier = Modifier.testTag("notif_lang_english")
                                    ) { Text("English") }
                                    SegmentedButton(
                                        selected = prefs.preferredLanguage == ReportLanguage.URDU,
                                        onClick = { onLanguageSelected(ReportLanguage.URDU) },
                                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                                        modifier = Modifier.testTag("notif_lang_urdu")
                                    ) { Text("اردو") }
                                }
                            }
                        }
                    }

                    // 4. Standardized 4 Channels Health Card
                    uiState.systemStatus?.let { status ->
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = strings.channelsHealthTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    status.channels.forEach { ch ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = ch.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = if (ch.isEnabledInOs) strings.channelEnabledLabel else strings.channelBlockedLabel,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (ch.isEnabledInOs) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.error
                                                    }
                                                )
                                            }
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                TextButton(
                                                    onClick = {
                                                        val chIntent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                            putExtra(Settings.EXTRA_CHANNEL_ID, ch.channelId)
                                                        }
                                                        runCatching { context.startActivity(chIntent) }
                                                    },
                                                    modifier = Modifier.testTag("notif_channel_settings_${ch.channelId}")
                                                ) {
                                                    Text(strings.channelSettingsButton)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. Recent Notification Delivery History
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.historySectionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (uiState.history.isNotEmpty()) {
                                TextButton(
                                    onClick = onClearHistory,
                                    modifier = Modifier.testTag("notif_clear_history_button")
                                ) {
                                    Text(strings.clearHistoryButton)
                                }
                            }
                        }
                    }

                    if (uiState.history.isEmpty()) {
                        item {
                            Text(
                                text = strings.historyEmptyText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(uiState.history.take(25), key = { it.id }) { entry ->
                            NotificationHistoryCard(entry = entry, strings = strings)
                        }
                    }
                }
            }
        }
    }

    if (showTimeDialog) {
        RecurringReminderTimeDialog(
            initialHour = prefs.defaultReminderHour,
            initialMinute = prefs.defaultReminderMinute,
            onConfirm = { h, m ->
                onDefaultTimeSelected(h, m)
                showTimeDialog = false
            },
            onDismiss = { showTimeDialog = false }
        )
    }
}

@Composable
private fun NotificationToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(switchTestTag)
        )
    }
}
