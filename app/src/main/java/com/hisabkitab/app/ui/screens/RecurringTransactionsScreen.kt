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
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.RecurringDeleteConfirmDialog
import com.hisabkitab.app.components.RecurringExecutionHistoryCard
import com.hisabkitab.app.components.RecurringReminderCard
import com.hisabkitab.app.components.RecurringScheduleCard
import com.hisabkitab.app.components.RecurringScheduleDetailDialog
import com.hisabkitab.app.components.RecurringSnoozeDialog
import com.hisabkitab.app.components.RecurringSummaryHeroCard
import com.hisabkitab.app.components.UpcomingRecurringRow
import com.hisabkitab.app.models.RecurringExecutionEntity
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.RecurringScheduleOverview
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.RecurringStrings
import com.hisabkitab.app.viewmodels.RecurringSectionTab
import com.hisabkitab.app.viewmodels.RecurringStatusFilter
import com.hisabkitab.app.viewmodels.RecurringTransactionsUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecurringTransactionsScreen(
    uiState: RecurringTransactionsUiState,
    onBackClick: () -> Unit,
    onAddRecurringClick: () -> Unit,
    onEditRecurringClick: (Long) -> Unit,
    onSelectTab: (RecurringSectionTab) -> Unit,
    onSelectStatusFilter: (RecurringStatusFilter) -> Unit,
    onLanguageSelected: (ReportLanguage) -> Unit,
    onCheckDueNowClick: () -> Unit,
    onPauseSchedule: (Long) -> Unit,
    onResumeSchedule: (Long) -> Unit,
    onSwitchRecordingMethod: (Long, RecurringRecordingMethod) -> Unit,
    onUpdateNextDueDate: (Long, Long) -> Unit,
    onDeleteSchedule: (Long) -> Unit,
    onConfirmReminder: (Long) -> Unit,
    onSkipReminder: (Long) -> Unit,
    onSnoozeReminder: (Long, Long) -> Unit,
    onRetryFailedExecution: (Long) -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = uiState.settings.preferredLanguage
    val labels = remember(language) { RecurringStrings.forLanguage(language) }
    val layoutDirection = if (language == ReportLanguage.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }

    var scheduleToDelete by remember { mutableStateOf<RecurringScheduleOverview?>(null) }
    var scheduleDetailOverview by remember { mutableStateOf<RecurringScheduleOverview?>(null) }
    var scheduleForNextDuePicker by remember { mutableStateOf<RecurringScheduleOverview?>(null) }
    var executionToSnooze by remember { mutableStateOf<RecurringExecutionEntity?>(null) }

    LaunchedEffect(uiState.feedbackMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearMessages()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("recurring_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = labels.backLabel
                            )
                        }
                    },
                    title = {
                        Text(
                            text = labels.title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = onCheckDueNowClick,
                            modifier = Modifier.testTag("recurring_sync_now_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = labels.syncNowLabel
                            )
                        }
                        IconButton(
                            onClick = {
                                val next = if (language == ReportLanguage.ENGLISH) {
                                    ReportLanguage.URDU
                                } else {
                                    ReportLanguage.ENGLISH
                                }
                                onLanguageSelected(next)
                            },
                            modifier = Modifier.testTag("recurring_language_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = "Toggle English / Urdu"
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
                    onClick = onAddRecurringClick,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_recurring")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = labels.addRecurringLabel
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
                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            RecurringSummaryHeroCard(
                                stats = uiState.stats,
                                currency = uiState.currency,
                                labels = labels
                            )
                        }

                        item {
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                val tabs = listOf(
                                    RecurringSectionTab.SCHEDULES to labels.allTabLabel,
                                    RecurringSectionTab.UPCOMING to labels.upcomingTabLabel,
                                    RecurringSectionTab.REMINDERS to labels.remindersTabLabel,
                                    RecurringSectionTab.HISTORY to labels.historyTabLabel
                                )
                                tabs.forEachIndexed { index, (tab, title) ->
                                    SegmentedButton(
                                        selected = uiState.selectedTab == tab,
                                        onClick = { onSelectTab(tab) },
                                        shape = SegmentedButtonDefaults.itemShape(index, tabs.size),
                                        modifier = Modifier.testTag("recurring_tab_${tab.name.lowercase()}")
                                    ) {
                                        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }

                        when (uiState.selectedTab) {
                            RecurringSectionTab.SCHEDULES -> {
                                item {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val filters = listOf(
                                            RecurringStatusFilter.ALL to "All (${uiState.allSchedules.size})",
                                            RecurringStatusFilter.ACTIVE to "${labels.activeLabel} (${uiState.stats.activeCount})",
                                            RecurringStatusFilter.PAUSED to "${labels.pausedLabel} (${uiState.stats.pausedCount})",
                                            RecurringStatusFilter.COMPLETED to "${labels.completedLabel} (${uiState.stats.completedCount})"
                                        )
                                        filters.forEach { (filter, text) ->
                                            FilterChip(
                                                selected = uiState.statusFilter == filter,
                                                onClick = { onSelectStatusFilter(filter) },
                                                label = { Text(text) },
                                                modifier = Modifier.testTag("recurring_filter_${filter.name.lowercase()}")
                                            )
                                        }
                                    }
                                }

                                if (uiState.filteredSchedules.isEmpty()) {
                                    item {
                                        EmptyRecurringBanner(
                                            title = labels.emptySchedulesTitle,
                                            body = labels.emptySchedulesBody
                                        )
                                    }
                                } else {
                                    items(
                                        items = uiState.filteredSchedules,
                                        key = { "sched_${it.schedule.id}" }
                                    ) { overview ->
                                        RecurringScheduleCard(
                                            overview = overview,
                                            currency = uiState.currency,
                                            labels = labels,
                                            onEditClick = { onEditRecurringClick(overview.schedule.id) },
                                            onTogglePauseResume = {
                                                if (overview.schedule.status == com.hisabkitab.app.models.RecurringStatus.ACTIVE) {
                                                    onPauseSchedule(overview.schedule.id)
                                                } else {
                                                    onResumeSchedule(overview.schedule.id)
                                                }
                                            },
                                            onSwitchRecordingMethod = {
                                                val nextMethod = if (overview.schedule.recordingMethod == RecurringRecordingMethod.AUTOMATIC) {
                                                    RecurringRecordingMethod.REMINDER_CONFIRMATION
                                                } else {
                                                    RecurringRecordingMethod.AUTOMATIC
                                                }
                                                onSwitchRecordingMethod(overview.schedule.id, nextMethod)
                                            },
                                            onChangeNextDueClick = { scheduleForNextDuePicker = overview },
                                            onViewDetailsClick = { scheduleDetailOverview = overview },
                                            onDeleteClick = { scheduleToDelete = overview }
                                        )
                                    }
                                }
                            }

                            RecurringSectionTab.UPCOMING -> {
                                item {
                                    Text(
                                        text = labels.upcomingOccurrencesTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (uiState.upcomingItems.isEmpty()) {
                                    item {
                                        EmptyRecurringBanner(
                                            title = labels.emptySchedulesTitle,
                                            body = labels.emptySchedulesBody
                                        )
                                    }
                                } else {
                                    items(
                                        items = uiState.upcomingItems,
                                        key = { "upcoming_${it.recurringId}_${it.dueDateMillis}_${it.executionId ?: 0L}" }
                                    ) { item ->
                                        UpcomingRecurringRow(
                                            item = item,
                                            currency = uiState.currency,
                                            labels = labels
                                        )
                                    }
                                }
                            }

                            RecurringSectionTab.REMINDERS -> {
                                if (uiState.overdueReminders.isEmpty() &&
                                    uiState.pendingReminders.isEmpty() &&
                                    uiState.snoozedReminders.isEmpty()
                                ) {
                                    item {
                                        EmptyRecurringBanner(
                                            title = labels.dueRemindersTitle,
                                            body = "No pending or overdue reminders require your confirmation right now."
                                        )
                                    }
                                } else {
                                    if (uiState.overdueReminders.isNotEmpty()) {
                                        item {
                                            Text(
                                                text = labels.overdueRemindersTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                        items(
                                            items = uiState.overdueReminders,
                                            key = { "overdue_${it.id}" }
                                        ) { exec ->
                                            RecurringReminderCard(
                                                execution = exec,
                                                currency = uiState.currency,
                                                labels = labels,
                                                isHighlighted = uiState.highlightedExecution?.id == exec.id,
                                                onConfirmClick = { onConfirmReminder(exec.id) },
                                                onSkipClick = { onSkipReminder(exec.id) },
                                                onSnoozeClick = { executionToSnooze = exec }
                                            )
                                        }
                                    }

                                    val awaiting = uiState.pendingReminders + uiState.snoozedReminders
                                    if (awaiting.isNotEmpty()) {
                                        item {
                                            Text(
                                                text = labels.dueRemindersTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        items(
                                            items = awaiting,
                                            key = { "awaiting_${it.id}" }
                                        ) { exec ->
                                            RecurringReminderCard(
                                                execution = exec,
                                                currency = uiState.currency,
                                                labels = labels,
                                                isHighlighted = uiState.highlightedExecution?.id == exec.id,
                                                onConfirmClick = { onConfirmReminder(exec.id) },
                                                onSkipClick = { onSkipReminder(exec.id) },
                                                onSnoozeClick = { executionToSnooze = exec }
                                            )
                                        }
                                    }
                                }
                            }

                            RecurringSectionTab.HISTORY -> {
                                item {
                                    Text(
                                        text = labels.executionHistoryTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (uiState.executionHistory.isEmpty()) {
                                    item {
                                        EmptyRecurringBanner(
                                            title = labels.emptyHistoryTitle,
                                            body = labels.emptyHistoryBody
                                        )
                                    }
                                } else {
                                    items(
                                        items = uiState.executionHistory,
                                        key = { "hist_${it.id}" }
                                    ) { exec ->
                                        RecurringExecutionHistoryCard(
                                            execution = exec,
                                            currency = uiState.currency,
                                            labels = labels,
                                            onRetryClick = { onRetryFailedExecution(exec.id) }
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

    scheduleToDelete?.let { target ->
        RecurringDeleteConfirmDialog(
            scheduleTitle = target.schedule.title,
            labels = labels,
            onConfirmDelete = {
                onDeleteSchedule(target.schedule.id)
                scheduleToDelete = null
            },
            onDismiss = { scheduleToDelete = null }
        )
    }

    scheduleDetailOverview?.let { detail ->
        RecurringScheduleDetailDialog(
            overview = detail,
            currency = uiState.currency,
            labels = labels,
            onEditClick = {
                scheduleDetailOverview = null
                onEditRecurringClick(detail.schedule.id)
            },
            onDismiss = { scheduleDetailOverview = null }
        )
    }

    executionToSnooze?.let { targetExec ->
        RecurringSnoozeDialog(
            labels = labels,
            onSnoozeSelected = { minutes ->
                onSnoozeReminder(targetExec.id, minutes)
                executionToSnooze = null
            },
            onDismiss = { executionToSnooze = null }
        )
    }

    scheduleForNextDuePicker?.let { target ->
        val initialUtc = DateTimeFormatter.localStartOfDayToUtcPickerMillis(
            target.schedule.nextDueDateMillis ?: target.schedule.startDateMillis
        )
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtc)
        DatePickerDialog(
            onDismissRequest = { scheduleForNextDuePicker = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utc ->
                            val local = DateTimeFormatter.utcPickerMillisToLocalStartOfDay(utc)
                            onUpdateNextDueDate(target.schedule.id, local)
                        }
                        scheduleForNextDuePicker = null
                    }
                ) {
                    Text(labels.confirmLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { scheduleForNextDuePicker = null }) {
                    Text(labels.cancelLabel)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun EmptyRecurringBanner(
    title: String,
    body: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.EventRepeat,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
