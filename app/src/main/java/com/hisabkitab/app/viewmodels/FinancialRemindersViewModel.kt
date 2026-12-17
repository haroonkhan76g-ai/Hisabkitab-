package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.FinancialReminderActionResult
import com.hisabkitab.app.models.FinancialReminderRecord
import com.hisabkitab.app.models.FinancialReminderRepeat
import com.hisabkitab.app.models.FinancialReminderStatus
import com.hisabkitab.app.models.NotificationHistoryEntry
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.repositories.FinancialReminderRepository
import com.hisabkitab.app.settings.NotificationPreferencesSource
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.FinancialReminderCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FinancialReminderTab {
    PENDING,
    PAUSED,
    COMPLETED,
    HISTORY
}

data class FinancialRemindersUiState(
    val allReminders: List<FinancialReminderRecord> = emptyList(),
    val history: List<NotificationHistoryEntry> = emptyList(),
    val selectedTab: FinancialReminderTab = FinancialReminderTab.PENDING,
    val highlightedReminderId: Long? = null,
    val language: ReportLanguage = ReportLanguage.ENGLISH,
    val defaultSnoozeMinutes: Int = 15,
    val defaultReminderHour: Int = 9,
    val defaultReminderMinute: Int = 0,
    val editorOpen: Boolean = false,
    val editingReminderId: Long? = null,
    val draftTitle: String = "",
    val draftDescription: String = "",
    val draftDateMillis: Long = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis()),
    val draftHour: Int = 9,
    val draftMinute: Int = 0,
    val draftRepeat: FinancialReminderRepeat = FinancialReminderRepeat.ONE_TIME,
    val draftSoundEnabled: Boolean = true,
    val editorError: String? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
    val pendingDeleteReminder: FinancialReminderRecord? = null
) {
    val pendingCount: Int
        get() = allReminders.count {
            it.status == FinancialReminderStatus.PENDING || it.status == FinancialReminderStatus.SNOOZED
        }

    val pausedCount: Int
        get() = allReminders.count { it.status == FinancialReminderStatus.PAUSED }

    val completedCount: Int
        get() = allReminders.count { it.status == FinancialReminderStatus.COMPLETED }
}

class FinancialRemindersViewModel(
    private val repository: FinancialReminderRepository,
    private val preferencesSource: NotificationPreferencesSource,
    initialReminderId: Long? = null
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(FinancialReminderTab.PENDING)
    private val _highlightedId = MutableStateFlow(initialReminderId)
    private val _editorState = MutableStateFlow(EditorDraftState())
    private val _feedback = MutableStateFlow<String?>(null)
    private val _error = MutableStateFlow<String?>(null)
    private val _pendingDelete = MutableStateFlow<FinancialReminderRecord?>(null)

    private data class EditorDraftState(
        val open: Boolean = false,
        val editingId: Long? = null,
        val title: String = "",
        val description: String = "",
        val dateMillis: Long = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis()),
        val hour: Int = 9,
        val minute: Int = 0,
        val repeat: FinancialReminderRepeat = FinancialReminderRepeat.ONE_TIME,
        val soundEnabled: Boolean = true,
        val error: String? = null
    )

    val uiState: StateFlow<FinancialRemindersUiState> = combine(
        repository.reminders,
        repository.notificationHistory,
        preferencesSource.preferences,
        _selectedTab,
        _highlightedId,
        _editorState,
        _feedback,
        _error,
        _pendingDelete
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val reminders = values[0] as List<FinancialReminderRecord>
        @Suppress("UNCHECKED_CAST")
        val history = values[1] as List<NotificationHistoryEntry>
        val prefs = values[2] as com.hisabkitab.app.models.NotificationPreferences
        val tab = values[3] as FinancialReminderTab
        val highlighted = values[4] as Long?
        val editor = values[5] as EditorDraftState
        val feedback = values[6] as String?
        val error = values[7] as String?
        val pendingDelete = values[8] as FinancialReminderRecord?

        FinancialRemindersUiState(
            allReminders = reminders,
            history = history,
            selectedTab = tab,
            highlightedReminderId = highlighted,
            language = prefs.preferredLanguage,
            defaultSnoozeMinutes = prefs.defaultSnoozeMinutes,
            defaultReminderHour = prefs.defaultReminderHour,
            defaultReminderMinute = prefs.defaultReminderMinute,
            editorOpen = editor.open,
            editingReminderId = editor.editingId,
            draftTitle = editor.title,
            draftDescription = editor.description,
            draftDateMillis = editor.dateMillis,
            draftHour = editor.hour,
            draftMinute = editor.minute,
            draftRepeat = editor.repeat,
            draftSoundEnabled = editor.soundEnabled,
            editorError = editor.error,
            feedbackMessage = feedback,
            errorMessage = error,
            pendingDeleteReminder = pendingDelete
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FinancialRemindersUiState(
            highlightedReminderId = initialReminderId,
            language = preferencesSource.currentSnapshot().preferredLanguage
        )
    )

    fun selectTab(tab: FinancialReminderTab) {
        _selectedTab.value = tab
    }

    fun toggleLanguage() = viewModelScope.launch {
        preferencesSource.update { cur ->
            val next = if (cur.preferredLanguage == ReportLanguage.ENGLISH) {
                ReportLanguage.URDU
            } else {
                ReportLanguage.ENGLISH
            }
            cur.copy(preferredLanguage = next)
        }
    }

    fun openNewReminderEditor() {
        val prefs = preferencesSource.currentSnapshot()
        _editorState.value = EditorDraftState(
            open = true,
            editingId = null,
            title = "",
            description = "",
            dateMillis = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis()),
            hour = prefs.defaultReminderHour,
            minute = prefs.defaultReminderMinute,
            repeat = FinancialReminderRepeat.ONE_TIME,
            soundEnabled = prefs.soundEnabled,
            error = null
        )
    }

    fun openEditReminderEditor(record: FinancialReminderRecord) {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = record.scheduledAtMillis }
        _editorState.value = EditorDraftState(
            open = true,
            editingId = record.id,
            title = record.title,
            description = record.description.orEmpty(),
            dateMillis = DateTimeFormatter.startOfDayLocal(record.scheduledAtMillis),
            hour = cal.get(java.util.Calendar.HOUR_OF_DAY),
            minute = cal.get(java.util.Calendar.MINUTE),
            repeat = record.repeatFrequency,
            soundEnabled = record.soundEnabled,
            error = null
        )
    }

    fun dismissEditor() {
        _editorState.value = _editorState.value.copy(open = false, error = null)
    }

    fun onDraftTitleChanged(value: String) {
        _editorState.value = _editorState.value.copy(title = value.take(60), error = null)
    }

    fun onDraftDescriptionChanged(value: String) {
        _editorState.value = _editorState.value.copy(description = value.take(240), error = null)
    }

    fun onDraftDateSelected(dayStartMillis: Long) {
        _editorState.value = _editorState.value.copy(
            dateMillis = DateTimeFormatter.startOfDayLocal(dayStartMillis),
            error = null
        )
    }

    fun onDraftTimeSelected(hour: Int, minute: Int) {
        _editorState.value = _editorState.value.copy(
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            error = null
        )
    }

    fun onDraftRepeatSelected(repeat: FinancialReminderRepeat) {
        _editorState.value = _editorState.value.copy(repeat = repeat, error = null)
    }

    fun onDraftSoundChanged(enabled: Boolean) {
        _editorState.value = _editorState.value.copy(soundEnabled = enabled)
    }

    fun saveDraftReminder() = viewModelScope.launch {
        val draft = _editorState.value
        val scheduledAt = FinancialReminderCalculator.combineDateAndTimeMillis(
            dateStartMillis = draft.dateMillis,
            hour = draft.hour,
            minute = draft.minute
        )
        val result = if (draft.editingId == null) {
            repository.createReminder(
                title = draft.title,
                description = draft.description,
                scheduledAtMillis = scheduledAt,
                repeatFrequency = draft.repeat,
                soundEnabled = draft.soundEnabled
            )
        } else {
            repository.updateReminder(
                id = draft.editingId,
                title = draft.title,
                description = draft.description,
                scheduledAtMillis = scheduledAt,
                repeatFrequency = draft.repeat,
                soundEnabled = draft.soundEnabled
            )
        }
        when (result) {
            is FinancialReminderActionResult.Success -> {
                _editorState.value = draft.copy(open = false, error = null)
                _feedback.value = result.message
            }
            is FinancialReminderActionResult.ValidationError -> {
                _editorState.value = draft.copy(error = result.message)
            }
            FinancialReminderActionResult.NotFound -> {
                _editorState.value = draft.copy(open = false, error = null)
                _error.value = "Reminder not found."
            }
        }
    }

    fun pauseReminder(id: Long) = performAction { repository.pauseReminder(id) }
    fun resumeReminder(id: Long) = performAction { repository.resumeReminder(id) }
    fun completeReminder(id: Long) = performAction { repository.markCompleted(id) }
    fun reopenReminder(id: Long) = performAction { repository.reopenAsPending(id) }
    fun snoozeReminder(id: Long, minutes: Long) = performAction { repository.snoozeReminder(id, minutes) }

    fun requestDeleteReminder(record: FinancialReminderRecord) {
        _pendingDelete.value = record
    }

    fun dismissDeleteDialog() {
        _pendingDelete.value = null
    }

    fun confirmDeleteReminder() = viewModelScope.launch {
        val target = _pendingDelete.value ?: return@launch
        _pendingDelete.value = null
        when (val res = repository.deleteReminder(target.id)) {
            is FinancialReminderActionResult.Success -> _feedback.value = res.message
            is FinancialReminderActionResult.ValidationError -> _error.value = res.message
            FinancialReminderActionResult.NotFound -> _error.value = "Reminder not found."
        }
    }

    fun checkDueNow() = viewModelScope.launch {
        val summary = repository.reconcileDueReminders()
        _feedback.value = if (summary.dueProcessedCount == 0) {
            "No financial reminders due right now."
        } else {
            "Processed ${summary.dueProcessedCount} due reminder(s); ${summary.notificationsPostedCount} notification(s) posted."
        }
    }

    fun clearHistory() = viewModelScope.launch {
        repository.clearNotificationHistory()
        _feedback.value = "Notification history cleared."
    }

    fun clearFeedback() {
        _feedback.value = null
        _error.value = null
    }

    private fun performAction(block: suspend () -> FinancialReminderActionResult) {
        viewModelScope.launch {
            when (val res = block()) {
                is FinancialReminderActionResult.Success -> _feedback.value = res.message
                is FinancialReminderActionResult.ValidationError -> _error.value = res.message
                FinancialReminderActionResult.NotFound -> _error.value = "Reminder not found."
            }
        }
    }
}
