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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.FinancialReminderEditorDialog
import com.hisabkitab.app.models.FinancialReminderRecord
import com.hisabkitab.app.models.FinancialReminderRepeat
import com.hisabkitab.app.models.FinancialReminderStatus
import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.models.NotificationHistoryEntry
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.NotificationLocalizedStrings
import com.hisabkitab.app.utilities.NotificationStrings
import com.hisabkitab.app.viewmodels.FinancialReminderTab
import com.hisabkitab.app.viewmodels.FinancialRemindersUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FinancialRemindersScreen(
    uiState: FinancialRemindersUiState,
    onBackClick: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSelectTab: (FinancialReminderTab) -> Unit,
    onOpenNewEditor: () -> Unit,
    onOpenEditEditor: (FinancialReminderRecord) -> Unit,
    onDismissEditor: () -> Unit,
    onDraftTitleChanged: (String) -> Unit,
    onDraftDescriptionChanged: (String) -> Unit,
    onDraftDateSelected: (Long) -> Unit,
    onDraftTimeSelected: (Int, Int) -> Unit,
    onDraftRepeatSelected: (FinancialReminderRepeat) -> Unit,
    onDraftSoundChanged: (Boolean) -> Unit,
    onSaveDraft: () -> Unit,
    onPauseReminder: (Long) -> Unit,
    onResumeReminder: (Long) -> Unit,
    onCompleteReminder: (Long) -> Unit,
    onReopenReminder: (Long) -> Unit,
    onSnoozeReminder: (Long, Long) -> Unit,
    onRequestDeleteReminder: (FinancialReminderRecord) -> Unit,
    onConfirmDeleteReminder: () -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onCheckDueNow: () -> Unit,
    onClearHistory: () -> Unit,
    onClearFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = NotificationStrings.forLanguage(uiState.language)
    val layoutDirection = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.feedbackMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.feedbackMessage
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
                            text = strings.remindersScreenTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("reminders_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.cancelButton
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onCheckDueNow,
                            modifier = Modifier.testTag("reminders_check_due_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.checkDueNowAction
                            )
                        }
                        IconButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("reminders_language_toggle")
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
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = onOpenNewEditor,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("reminders_add_fab")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = strings.addReminderButton
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.remindersBannerNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryCountChip(
                            label = strings.pendingTab,
                            count = uiState.pendingCount,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryCountChip(
                            label = strings.pausedTab,
                            count = uiState.pausedCount,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryCountChip(
                            label = strings.completedTab,
                            count = uiState.completedCount,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val tabs = listOf(
                        FinancialReminderTab.PENDING to strings.pendingTab,
                        FinancialReminderTab.PAUSED to strings.pausedTab,
                        FinancialReminderTab.COMPLETED to strings.completedTab,
                        FinancialReminderTab.HISTORY to strings.historyTab
                    )
                    TabRow(
                        selectedTabIndex = tabs.indexOfFirst { it.first == uiState.selectedTab }.coerceAtLeast(0),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        tabs.forEach { (tab, label) ->
                            Tab(
                                selected = uiState.selectedTab == tab,
                                onClick = { onSelectTab(tab) },
                                text = { Text(label) },
                                modifier = Modifier.testTag("reminders_tab_${tab.name.lowercase()}")
                            )
                        }
                    }

                    when (uiState.selectedTab) {
                        FinancialReminderTab.HISTORY -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (uiState.history.isNotEmpty()) {
                                    item {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            TextButton(
                                                onClick = onClearHistory,
                                                modifier = Modifier.testTag("reminders_clear_history_button")
                                            ) {
                                                Text(strings.clearHistoryButton)
                                            }
                                        }
                                    }
                                    items(uiState.history, key = { it.id }) { entry ->
                                        NotificationHistoryCard(entry = entry, strings = strings)
                                    }
                                } else {
                                    item {
                                        EmptyRemindersState(
                                            text = strings.historyEmptyText,
                                            showAdd = false,
                                            addLabel = strings.addReminderButton,
                                            onAddClick = onOpenNewEditor
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            val filtered = when (uiState.selectedTab) {
                                FinancialReminderTab.PENDING -> uiState.allReminders.filter {
                                    it.status == FinancialReminderStatus.PENDING ||
                                        it.status == FinancialReminderStatus.SNOOZED
                                }
                                FinancialReminderTab.PAUSED -> uiState.allReminders.filter {
                                    it.status == FinancialReminderStatus.PAUSED
                                }
                                FinancialReminderTab.COMPLETED -> uiState.allReminders.filter {
                                    it.status == FinancialReminderStatus.COMPLETED
                                }
                                FinancialReminderTab.HISTORY -> emptyList()
                            }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = 14.dp,
                                    bottom = 88.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (filtered.isEmpty()) {
                                    val emptyText = when (uiState.selectedTab) {
                                        FinancialReminderTab.PENDING -> strings.emptyPendingText
                                        FinancialReminderTab.PAUSED -> strings.emptyPausedText
                                        FinancialReminderTab.COMPLETED -> strings.emptyCompletedText
                                        FinancialReminderTab.HISTORY -> strings.historyEmptyText
                                    }
                                    item {
                                        EmptyRemindersState(
                                            text = emptyText,
                                            showAdd = uiState.selectedTab == FinancialReminderTab.PENDING,
                                            addLabel = strings.addReminderButton,
                                            onAddClick = onOpenNewEditor
                                        )
                                    }
                                } else {
                                    items(filtered, key = { it.id }) { item ->
                                        FinancialReminderCard(
                                            record = item,
                                            isHighlighted = uiState.highlightedReminderId == item.id,
                                            strings = strings,
                                            language = uiState.language,
                                            onEdit = { onOpenEditEditor(item) },
                                            onPause = { onPauseReminder(item.id) },
                                            onResume = { onResumeReminder(item.id) },
                                            onComplete = { onCompleteReminder(item.id) },
                                            onReopen = { onReopenReminder(item.id) },
                                            onSnooze = { mins -> onSnoozeReminder(item.id, mins) },
                                            onDelete = { onRequestDeleteReminder(item) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.editorOpen) {
        FinancialReminderEditorDialog(
            isEditing = uiState.editingReminderId != null,
            title = uiState.draftTitle,
            description = uiState.draftDescription,
            dateMillis = uiState.draftDateMillis,
            hour = uiState.draftHour,
            minute = uiState.draftMinute,
            repeatFrequency = uiState.draftRepeat,
            soundEnabled = uiState.draftSoundEnabled,
            errorText = uiState.editorError,
            strings = strings,
            onTitleChanged = onDraftTitleChanged,
            onDescriptionChanged = onDraftDescriptionChanged,
            onDateSelected = onDraftDateSelected,
            onTimeSelected = onDraftTimeSelected,
            onRepeatSelected = onDraftRepeatSelected,
            onSoundChanged = onDraftSoundChanged,
            onSave = onSaveDraft,
            onDismiss = onDismissEditor
        )
    }

    uiState.pendingDeleteReminder?.let { pending ->
        AlertDialog(
            onDismissRequest = onDismissDeleteDialog,
            title = { Text(strings.confirmDeleteTitle) },
            text = { Text(strings.confirmDeleteBody(pending.title)) },
            confirmButton = {
                Button(
                    onClick = onConfirmDeleteReminder,
                    modifier = Modifier.testTag("reminder_confirm_delete_button")
                ) {
                    Text(strings.deleteAction)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteDialog) {
                    Text(strings.cancelButton)
                }
            }
        )
    }
}

@Composable
private fun SummaryCountChip(
    label: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FinancialReminderCard(
    record: FinancialReminderRecord,
    isHighlighted: Boolean,
    strings: NotificationLocalizedStrings,
    language: com.hisabkitab.app.models.ReportLanguage,
    onEdit: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onComplete: () -> Unit,
    onReopen: () -> Unit,
    onSnooze: (Long) -> Unit,
    onDelete: () -> Unit
) {
    var snoozeMenuOpen by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (isHighlighted) 2.dp else 1.dp,
            color = if (isHighlighted) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reminder_card_${record.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = record.title,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = record.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val effectiveTime = record.snoozedUntilMillis ?: record.scheduledAtMillis
                        Text(
                            text = DateTimeFormatter.formatDateTime(effectiveTime),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("reminder_edit_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = strings.editAction,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("reminder_delete_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.deleteAction,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (!record.description.isNullOrBlank()) {
                Text(
                    text = record.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = false,
                    onClick = {},
                    label = { Text(strings.repeatOptionLabel(record.repeatFrequency)) }
                )
                FilterChip(
                    selected = true,
                    onClick = {},
                    label = { Text(strings.reminderStatusLabel(record.status)) }
                )
                if (record.lastDeliveryStatus != NotificationDeliveryStatus.NOT_APPLICABLE) {
                    FilterChip(
                        selected = record.lastDeliveryStatus == NotificationDeliveryStatus.POSTED,
                        onClick = {},
                        label = { Text(strings.deliveryStatusLabel(record.lastDeliveryStatus)) }
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (record.status == FinancialReminderStatus.PENDING ||
                    record.status == FinancialReminderStatus.SNOOZED
                ) {
                    Box {
                        OutlinedButton(
                            onClick = { snoozeMenuOpen = true },
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("reminder_snooze_${record.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Snooze,
                                contentDescription = strings.snoozeAction,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(strings.snoozeAction)
                        }
                        DropdownMenu(
                            expanded = snoozeMenuOpen,
                            onDismissRequest = { snoozeMenuOpen = false }
                        ) {
                            listOf(15, 30, 60, 1440).forEach { mins ->
                                DropdownMenuItem(
                                    text = { Text(NotificationStrings.formatSnoozeOption(mins, language)) },
                                    onClick = {
                                        snoozeMenuOpen = false
                                        onSnooze(mins.toLong())
                                    }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onComplete,
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("reminder_complete_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = strings.completeAction,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(strings.completeAction)
                    }

                    OutlinedButton(
                        onClick = onPause,
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("reminder_pause_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = strings.pauseAction,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(strings.pauseAction)
                    }
                } else if (record.status == FinancialReminderStatus.PAUSED) {
                    Button(
                        onClick = onResume,
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("reminder_resume_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = strings.resumeAction,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(strings.resumeAction)
                    }
                } else if (record.status == FinancialReminderStatus.COMPLETED) {
                    OutlinedButton(
                        onClick = onReopen,
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("reminder_reopen_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = strings.reopenAction,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(strings.reopenAction)
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationHistoryCard(
    entry: NotificationHistoryEntry,
    strings: NotificationLocalizedStrings
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notif_history_entry_${entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = strings.categoryLabel(entry.category),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = entry.summaryText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = DateTimeFormatter.formatDateTime(entry.timestampMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = strings.deliveryStatusLabel(entry.deliveryStatus),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (entry.deliveryStatus == NotificationDeliveryStatus.POSTED) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
            }
        }
    }
}

@Composable
private fun EmptyRemindersState(
    text: String,
    showAdd: Boolean,
    addLabel: String,
    onAddClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Alarm,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (showAdd) {
                Button(onClick = onAddClick) {
                    Text(addLabel)
                }
            }
        }
    }
}
