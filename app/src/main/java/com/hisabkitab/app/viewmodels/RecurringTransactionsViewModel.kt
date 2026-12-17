package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.RecurringDashboardStats
import com.hisabkitab.app.models.RecurringExecutionEntity
import com.hisabkitab.app.models.RecurringExecutionStatus
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.RecurringScheduleOverview
import com.hisabkitab.app.models.RecurringSettingsEntity
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.UpcomingRecurringItem
import com.hisabkitab.app.repositories.RecurringActionResult
import com.hisabkitab.app.repositories.RecurringRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.utilities.RecurringScheduleCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RecurringSectionTab {
    SCHEDULES,
    UPCOMING,
    REMINDERS,
    HISTORY
}

enum class RecurringStatusFilter {
    ALL,
    ACTIVE,
    PAUSED,
    COMPLETED
}

data class RecurringTransactionsUiState(
    val isLoading: Boolean = true,
    val currency: CurrencyOption = CurrencyOption.PKR,
    val settings: RecurringSettingsEntity = RecurringSettingsEntity(),
    val selectedTab: RecurringSectionTab = RecurringSectionTab.SCHEDULES,
    val statusFilter: RecurringStatusFilter = RecurringStatusFilter.ALL,
    val stats: RecurringDashboardStats = RecurringDashboardStats(),
    val allSchedules: List<RecurringScheduleOverview> = emptyList(),
    val filteredSchedules: List<RecurringScheduleOverview> = emptyList(),
    val upcomingItems: List<UpcomingRecurringItem> = emptyList(),
    val overdueReminders: List<RecurringExecutionEntity> = emptyList(),
    val pendingReminders: List<RecurringExecutionEntity> = emptyList(),
    val snoozedReminders: List<RecurringExecutionEntity> = emptyList(),
    val executionHistory: List<RecurringExecutionEntity> = emptyList(),
    val highlightedExecution: RecurringExecutionEntity? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class RecurringTransactionsViewModel(
    private val recurringRepository: RecurringRepository,
    private val settingsRepository: SettingsRepository,
    initialExecutionId: Long? = null
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(
        if (initialExecutionId != null && initialExecutionId > 0L) {
            RecurringSectionTab.REMINDERS
        } else {
            RecurringSectionTab.SCHEDULES
        }
    )
    private val _statusFilter = MutableStateFlow(RecurringStatusFilter.ALL)
    private val _highlightedExecutionId = MutableStateFlow(initialExecutionId?.takeIf { it > 0L })
    private val _feedbackMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            recurringRepository.reconcileDueSchedules()
        }
    }

    val uiState: StateFlow<RecurringTransactionsUiState> = combine(
        combine(
            recurringRepository.scheduleOverviews,
            recurringRepository.recentExecutions,
            recurringRepository.settings,
            settingsRepository.userPreferences
        ) { overviews, executions, recurringSettings, userPrefs ->
            DataInputs(overviews, executions, recurringSettings, userPrefs.currencyCode)
        },
        _selectedTab,
        _statusFilter,
        _highlightedExecutionId,
        combine(_feedbackMessage, _errorMessage) { ok, err -> ok to err }
    ) { data, tab, statusFilter, highlightedExecId, msgPair ->
        val overviews = data.overviews
        val executions = data.executions
        val nowMillis = recurringRepository.currentTimeMillis()

        val activeList = overviews.filter { it.schedule.status == RecurringStatus.ACTIVE }
        val pausedList = overviews.filter { it.schedule.status == RecurringStatus.PAUSED }
        val completedList = overviews.filter { it.schedule.status == RecurringStatus.COMPLETED }

        val overdue = executions.filter { it.status == RecurringExecutionStatus.OVERDUE }
            .sortedBy { it.scheduledDateMillis }
        val pending = executions.filter { it.status == RecurringExecutionStatus.PENDING_CONFIRMATION }
            .sortedBy { it.scheduledDateMillis }
        val snoozed = executions.filter { it.status == RecurringExecutionStatus.SNOOZED }
            .sortedBy { it.snoozedUntilMillis ?: it.scheduledDateMillis }

        var monthlyIn = 0L
        var monthlyOut = 0L
        activeList.forEach { overview ->
            val count = RecurringScheduleCalculator.countOccurrencesInMonth(overview.schedule, nowMillis)
            val total = overview.schedule.amountRupees * count
            if (overview.schedule.type == TransactionType.INCOME) {
                monthlyIn += total
            } else {
                monthlyOut += total
            }
        }

        val upcomingFromPending = (overdue + pending + snoozed).mapNotNull { exec ->
            val recId = exec.recurringId ?: return@mapNotNull null
            UpcomingRecurringItem(
                recurringId = recId,
                title = exec.titleSnapshot,
                type = exec.typeSnapshot,
                amountRupees = exec.amountRupeesSnapshot,
                walletName = exec.walletNameSnapshot,
                categoryName = exec.categoryNameSnapshot,
                dueDateMillis = exec.scheduledDateMillis,
                recordingMethod = exec.recordingMethodSnapshot,
                isPendingAction = true,
                executionId = exec.id
            )
        }
        val upcomingFromSchedules = activeList.flatMap { overview ->
            overview.upcomingDatesMillis.map { dueDate ->
                UpcomingRecurringItem(
                    recurringId = overview.schedule.id,
                    title = overview.schedule.title,
                    type = overview.schedule.type,
                    amountRupees = overview.schedule.amountRupees,
                    walletName = overview.walletName,
                    categoryName = overview.categoryName,
                    dueDateMillis = dueDate,
                    recordingMethod = overview.schedule.recordingMethod,
                    isPendingAction = false,
                    executionId = null
                )
            }
        }
        val combinedUpcoming = (upcomingFromPending + upcomingFromSchedules)
            .sortedWith(compareBy<UpcomingRecurringItem> { it.dueDateMillis }.thenByDescending { it.isPendingAction })
            .take(40)

        val filtered = when (statusFilter) {
            RecurringStatusFilter.ALL -> overviews
            RecurringStatusFilter.ACTIVE -> activeList
            RecurringStatusFilter.PAUSED -> pausedList
            RecurringStatusFilter.COMPLETED -> completedList
        }

        val highlighted = highlightedExecId?.let { targetId ->
            executions.firstOrNull { it.id == targetId }
        }

        RecurringTransactionsUiState(
            isLoading = false,
            currency = CurrencyOption.fromCode(data.currencyCode),
            settings = data.settings,
            selectedTab = tab,
            statusFilter = statusFilter,
            stats = RecurringDashboardStats(
                activeCount = activeList.size,
                pausedCount = pausedList.size,
                completedCount = completedList.size,
                pendingRemindersCount = pending.size + snoozed.size,
                overdueRemindersCount = overdue.size,
                monthlyProjectedIncomeRupees = monthlyIn,
                monthlyProjectedExpenseRupees = monthlyOut
            ),
            allSchedules = overviews,
            filteredSchedules = filtered,
            upcomingItems = combinedUpcoming,
            overdueReminders = overdue,
            pendingReminders = pending,
            snoozedReminders = snoozed,
            executionHistory = executions,
            highlightedExecution = highlighted,
            feedbackMessage = msgPair.first,
            errorMessage = msgPair.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecurringTransactionsUiState()
    )

    fun selectTab(tab: RecurringSectionTab) {
        _selectedTab.value = tab
    }

    fun selectStatusFilter(filter: RecurringStatusFilter) {
        _statusFilter.value = filter
    }

    fun setLanguage(language: ReportLanguage) {
        viewModelScope.launch {
            recurringRepository.setPreferredLanguage(language)
        }
    }

    fun focusExecution(executionId: Long?) {
        _highlightedExecutionId.value = executionId
        if (executionId != null && executionId > 0L) {
            _selectedTab.value = RecurringSectionTab.REMINDERS
        }
    }

    fun reconcileNow() {
        viewModelScope.launch {
            clearMessages()
            val summary = recurringRepository.reconcileDueSchedules()
            _feedbackMessage.value =
                "Checked due schedules: ${summary.autoRecordedCount} auto-recorded, ${summary.remindersQueuedCount} reminder(s) queued."
        }
    }

    fun pauseSchedule(recurringId: Long) {
        viewModelScope.launch {
            clearMessages()
            applyActionResult(recurringRepository.pauseSchedule(recurringId))
        }
    }

    fun resumeSchedule(recurringId: Long) {
        viewModelScope.launch {
            clearMessages()
            applyActionResult(recurringRepository.resumeSchedule(recurringId))
        }
    }

    fun switchRecordingMethod(recurringId: Long, method: RecurringRecordingMethod) {
        viewModelScope.launch {
            clearMessages()
            applyActionResult(recurringRepository.updateRecordingMethod(recurringId, method))
        }
    }

    fun updateNextDueDate(recurringId: Long, newNextDueDateMillis: Long) {
        viewModelScope.launch {
            clearMessages()
            applyActionResult(recurringRepository.updateNextDueDate(recurringId, newNextDueDateMillis))
        }
    }

    fun deleteSchedule(recurringId: Long) {
        viewModelScope.launch {
            clearMessages()
            applyActionResult(recurringRepository.deleteSchedulePreservingTransactions(recurringId))
        }
    }

    fun confirmReminder(executionId: Long, customDateMillis: Long? = null) {
        viewModelScope.launch {
            clearMessages()
            val res = recurringRepository.confirmExecution(executionId, customDateMillis)
            if (res is RecurringActionResult.Success && _highlightedExecutionId.value == executionId) {
                _highlightedExecutionId.value = null
            }
            applyActionResult(res)
        }
    }

    fun skipReminder(executionId: Long) {
        viewModelScope.launch {
            clearMessages()
            val res = recurringRepository.skipExecution(executionId)
            if (res is RecurringActionResult.Success && _highlightedExecutionId.value == executionId) {
                _highlightedExecutionId.value = null
            }
            applyActionResult(res)
        }
    }

    fun snoozeReminder(executionId: Long, snoozeMinutes: Long) {
        viewModelScope.launch {
            clearMessages()
            val res = recurringRepository.snoozeExecution(executionId, snoozeMinutes)
            if (res is RecurringActionResult.Success && _highlightedExecutionId.value == executionId) {
                _highlightedExecutionId.value = null
            }
            applyActionResult(res)
        }
    }

    fun retryFailedExecution(executionId: Long) {
        viewModelScope.launch {
            clearMessages()
            applyActionResult(recurringRepository.retryFailedExecution(executionId))
        }
    }

    fun clearMessages() {
        _feedbackMessage.value = null
        _errorMessage.value = null
    }

    private fun applyActionResult(result: RecurringActionResult) {
        when (result) {
            is RecurringActionResult.Success -> _feedbackMessage.value = result.message
            is RecurringActionResult.ValidationError -> _errorMessage.value = result.message
            RecurringActionResult.NotFound -> _errorMessage.value = "Schedule or reminder could not be found."
        }
    }

    private data class DataInputs(
        val overviews: List<RecurringScheduleOverview>,
        val executions: List<RecurringExecutionEntity>,
        val settings: RecurringSettingsEntity,
        val currencyCode: String
    )
}
