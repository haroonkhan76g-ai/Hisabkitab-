package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.BackupCreateOutcome
import com.hisabkitab.app.models.BackupHistoryEntry
import com.hisabkitab.app.models.BackupInspectionResult
import com.hisabkitab.app.models.BackupManifest
import com.hisabkitab.app.models.BackupPayload
import com.hisabkitab.app.models.BackupRestoreOutcome
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.repositories.BackupRestoreRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PendingRestoreConfirmation(
    val uriString: String,
    val fileName: String,
    val manifest: BackupManifest,
    val payload: BackupPayload,
    val fileSizeBytes: Long,
    val warnings: List<String>
)

data class BackupRestoreUiState(
    val language: ReportLanguage = ReportLanguage.ENGLISH,
    val historyEntries: List<BackupHistoryEntry> = emptyList(),
    val isCreatingBackup: Boolean = false,
    val isInspectingBackup: Boolean = false,
    val isRestoringBackup: Boolean = false,
    val verifyingEntryId: String? = null,
    val pendingRestore: PendingRestoreConfirmation? = null,
    val selectedDetailsEntry: BackupHistoryEntry? = null,
    val pendingDeleteEntry: BackupHistoryEntry? = null,
    val lastCreatedEntry: BackupHistoryEntry? = null,
    val lastRestoreSummary: BackupRestoreOutcome.Success? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val pendingShareIntentUri: String? = null,
    val pendingShareMimeType: String = "application/zip"
) {
    val isBusy: Boolean
        get() = isCreatingBackup || isInspectingBackup || isRestoringBackup
}

class BackupRestoreViewModel(
    private val repository: BackupRestoreRepository
) : ViewModel() {

    private val _language = MutableStateFlow(ReportLanguage.ENGLISH)
    private val _isCreating = MutableStateFlow(false)
    private val _isInspecting = MutableStateFlow(false)
    private val _isRestoring = MutableStateFlow(false)
    private val _verifyingId = MutableStateFlow<String?>(null)
    private val _pendingRestore = MutableStateFlow<PendingRestoreConfirmation?>(null)
    private val _selectedDetails = MutableStateFlow<BackupHistoryEntry?>(null)
    private val _pendingDelete = MutableStateFlow<BackupHistoryEntry?>(null)
    private val _lastCreated = MutableStateFlow<BackupHistoryEntry?>(null)
    private val _lastRestored = MutableStateFlow<BackupRestoreOutcome.Success?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _pendingShareUri = MutableStateFlow<String?>(null)

    private val progressSlice = combine(
        _isCreating,
        _isInspecting,
        _isRestoring,
        _verifyingId
    ) { creating, inspecting, restoring, verifyingId ->
        ProgressState(creating, inspecting, restoring, verifyingId)
    }

    private val dialogSlice = combine(
        _pendingRestore,
        _selectedDetails,
        _pendingDelete,
        _lastCreated,
        _lastRestored
    ) { restore, details, deleteEntry, created, restored ->
        DialogState(restore, details, deleteEntry, created, restored)
    }

    private val feedbackSlice = combine(
        _language,
        _errorMessage,
        _statusMessage,
        _pendingShareUri
    ) { lang, err, status, shareUri ->
        FeedbackState(lang, err, status, shareUri)
    }

    val uiState: StateFlow<BackupRestoreUiState> = combine(
        repository.backupHistory,
        progressSlice,
        dialogSlice,
        feedbackSlice
    ) { history, progress, dialogs, feedback ->
        BackupRestoreUiState(
            language = feedback.language,
            historyEntries = history,
            isCreatingBackup = progress.isCreating,
            isInspectingBackup = progress.isInspecting,
            isRestoringBackup = progress.isRestoring,
            verifyingEntryId = progress.verifyingId,
            pendingRestore = dialogs.pendingRestore,
            selectedDetailsEntry = dialogs.selectedDetails,
            pendingDeleteEntry = dialogs.pendingDelete,
            lastCreatedEntry = dialogs.lastCreated,
            lastRestoreSummary = dialogs.lastRestored,
            errorMessage = feedback.errorMessage,
            statusMessage = feedback.statusMessage,
            pendingShareIntentUri = feedback.shareUri
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BackupRestoreUiState()
    )

    fun toggleLanguage() {
        _language.value = if (_language.value == ReportLanguage.ENGLISH) {
            ReportLanguage.URDU
        } else {
            ReportLanguage.ENGLISH
        }
    }

    fun setLanguage(language: ReportLanguage) {
        _language.value = language
    }

    fun createBackupToUri(uriString: String) {
        if (_isCreating.value || _isRestoring.value) return
        viewModelScope.launch {
            _errorMessage.value = null
            _statusMessage.value = null
            _lastCreated.value = null
            _lastRestored.value = null
            _isCreating.value = true
            try {
                when (val outcome = repository.createManualBackup(uriString)) {
                    is BackupCreateOutcome.Success -> {
                        _lastCreated.value = outcome.entry
                        _statusMessage.value = "Backup verified (${outcome.entry.totalRecordCount} records saved)."
                    }

                    is BackupCreateOutcome.Failure -> {
                        _errorMessage.value = outcome.userMessage
                    }
                }
            } finally {
                _isCreating.value = false
            }
        }
    }

    fun inspectBackupForRestore(uriString: String, displayNameHint: String? = null) {
        if (_isInspecting.value || _isRestoring.value) return
        viewModelScope.launch {
            _errorMessage.value = null
            _statusMessage.value = null
            _isInspecting.value = true
            try {
                when (val result = repository.inspectBackupUri(uriString)) {
                    is BackupInspectionResult.Valid -> {
                        _pendingRestore.value = PendingRestoreConfirmation(
                            uriString = uriString,
                            fileName = displayNameHint ?: uriString.substringAfterLast('/'),
                            manifest = result.manifest,
                            payload = result.payload,
                            fileSizeBytes = result.fileSizeBytes,
                            warnings = result.warnings
                        )
                    }

                    is BackupInspectionResult.Invalid -> {
                        _errorMessage.value = result.userMessage
                    }
                }
            } finally {
                _isInspecting.value = false
            }
        }
    }

    fun dismissRestoreConfirmation() {
        _pendingRestore.value = null
    }

    fun confirmRestore() {
        val pending = _pendingRestore.value ?: return
        if (_isRestoring.value) return
        viewModelScope.launch {
            _pendingRestore.value = null
            _errorMessage.value = null
            _statusMessage.value = null
            _lastRestored.value = null
            _isRestoring.value = true
            try {
                when (val outcome = repository.restoreFromUri(pending.uriString)) {
                    is BackupRestoreOutcome.Success -> {
                        _lastRestored.value = outcome
                        _statusMessage.value = "Restored ${outcome.restoredRecordsCount} records safely."
                    }

                    is BackupRestoreOutcome.Failure -> {
                        _errorMessage.value = outcome.userMessage
                    }
                }
            } finally {
                _isRestoring.value = false
            }
        }
    }

    fun verifyHistoryEntry(entryId: String) {
        if (_verifyingId.value != null) return
        viewModelScope.launch {
            _errorMessage.value = null
            _statusMessage.value = null
            _verifyingId.value = entryId
            try {
                val updated = repository.reverifyHistoryEntry(entryId)
                if (updated != null) {
                    if (_selectedDetails.value?.id == entryId) {
                        _selectedDetails.value = updated
                    }
                    _statusMessage.value = "${updated.fileName}: ${updated.verificationStatus.label}"
                }
            } finally {
                _verifyingId.value = null
            }
        }
    }

    fun openDetails(entry: BackupHistoryEntry) {
        _selectedDetails.value = entry
    }

    fun dismissDetails() {
        _selectedDetails.value = null
    }

    fun requestDeleteHistoryEntry(entry: BackupHistoryEntry) {
        _pendingDelete.value = entry
    }

    fun dismissDeleteHistoryDialog() {
        _pendingDelete.value = null
    }

    fun confirmDeleteHistoryEntry() {
        val target = _pendingDelete.value ?: return
        viewModelScope.launch {
            _pendingDelete.value = null
            if (_selectedDetails.value?.id == target.id) {
                _selectedDetails.value = null
            }
            repository.deleteHistoryEntry(target.id)
            _statusMessage.value = "Removed '${target.fileName}' from Backup History."
        }
    }

    fun prepareShare(entry: BackupHistoryEntry) {
        viewModelScope.launch {
            _errorMessage.value = null
            val result = repository.prepareShareableUri(entry)
            result.onSuccess { shareUri ->
                _pendingShareUri.value = shareUri
            }.onFailure { err ->
                _errorMessage.value = err.message ?: "Unable to share backup file."
            }
        }
    }

    fun consumePendingShare() {
        _pendingShareUri.value = null
    }

    fun clearFeedback() {
        _errorMessage.value = null
        _statusMessage.value = null
    }

    fun suggestBackupFileName(): String = BackupRestoreRepository.defaultBackupFileName()

    private data class ProgressState(
        val isCreating: Boolean,
        val isInspecting: Boolean,
        val isRestoring: Boolean,
        val verifyingId: String?
    )

    private data class DialogState(
        val pendingRestore: PendingRestoreConfirmation?,
        val selectedDetails: BackupHistoryEntry?,
        val pendingDelete: BackupHistoryEntry?,
        val lastCreated: BackupHistoryEntry?,
        val lastRestored: BackupRestoreOutcome.Success?
    )

    private data class FeedbackState(
        val language: ReportLanguage,
        val errorMessage: String?,
        val statusMessage: String?,
        val shareUri: String?
    )
}
