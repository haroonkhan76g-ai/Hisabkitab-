package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.IncomeSourceEntity
import com.hisabkitab.app.models.RecurringCustomUnit
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.repositories.RecurringRepository
import com.hisabkitab.app.repositories.RecurringSaveResult
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.RecurringScheduleCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class AddEditRecurringUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isEditMode: Boolean = false,
    val editingRecurringId: Long? = null,
    val language: ReportLanguage = ReportLanguage.ENGLISH,
    val currency: CurrencyOption = CurrencyOption.PKR,
    val title: String = "",
    val type: TransactionType = TransactionType.EXPENSE,
    val amountInput: String = "",
    val selectedCategoryId: Long? = null,
    val selectedIncomeSourceId: Long? = null,
    val selectedWalletId: Long? = null,
    val description: String = "",
    val frequency: RecurringFrequency = RecurringFrequency.MONTHLY,
    val customIntervalInput: String = "1",
    val customUnit: RecurringCustomUnit = RecurringCustomUnit.MONTHS,
    val selectedWeekdays: Set<Int> = emptySet(),
    val dayOfMonth: Int = 1,
    val monthOfYear: Int = 1,
    val startDateMillis: Long = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis()),
    val endDateMillis: Long? = null,
    val nextDueDateOverrideMillis: Long? = null,
    val recordingMethod: RecurringRecordingMethod = RecurringRecordingMethod.AUTOMATIC,
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val soundEnabled: Boolean = true,
    val isPaused: Boolean = false,
    val activeWallets: List<WalletEntity> = emptyList(),
    val allCategories: List<CategoryEntity> = emptyList(),
    val availableCategories: List<CategoryEntity> = emptyList(),
    val allIncomeSources: List<IncomeSourceEntity> = emptyList(),
    val availableIncomeSources: List<IncomeSourceEntity> = emptyList(),
    val previewNextDueMillis: Long? = null,
    val validationError: String? = null
)

class AddEditRecurringViewModel(
    private val editingRecurringId: Long?,
    private val initialType: TransactionType = TransactionType.EXPENSE,
    private val recurringRepository: RecurringRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private var originalCategoryId: Long? = null
    private var originalIncomeSourceId: Long? = null

    private val _uiState = MutableStateFlow(
        AddEditRecurringUiState(
            isEditMode = editingRecurringId != null && editingRecurringId > 0L,
            editingRecurringId = editingRecurringId,
            type = initialType
        )
    )
    val uiState: StateFlow<AddEditRecurringUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    private fun filterCategories(cats: List<CategoryEntity>, type: TransactionType): List<CategoryEntity> {
        return cats.filter { cat ->
            cat.type == type && (cat.isActive || (editingRecurringId != null && cat.id == originalCategoryId))
        }
    }

    private fun filterIncomeSources(sources: List<IncomeSourceEntity>): List<IncomeSourceEntity> {
        return sources.filter { src ->
            src.isActive || (editingRecurringId != null && src.id == originalIncomeSourceId)
        }
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val prefs = settingsRepository.userPreferences.first()
            val recurringSettings = recurringRepository.getSettings()
            // Ensure defaults exist before collecting live streams.
            recurringRepository.getAllCategoriesOnce()
            recurringRepository.getAllIncomeSourcesOnce()

            val existing = editingRecurringId?.takeIf { it > 0L }?.let {
                recurringRepository.getScheduleById(it)
            }
            if (existing != null) {
                originalCategoryId = existing.categoryId
                originalIncomeSourceId = existing.incomeSourceId
            }

            var initialized = false
            combine(
                recurringRepository.wallets,
                recurringRepository.categories,
                recurringRepository.incomeSources
            ) { allWallets, categories, incomeSources ->
                Triple(allWallets.filter { it.isActive }, categories, incomeSources)
            }.collect { (wallets, categories, incomeSources) ->
                if (!initialized) {
                    initialized = true
                    if (existing != null) {
                        val filteredCats = filterCategories(categories, existing.type)
                        val filteredSources = filterIncomeSources(incomeSources)
                        val weekdays = RecurringScheduleCalculator.parseWeekdaysCsv(existing.weekdaysCsv)
                            .ifEmpty { setOf(dayOfWeekFor(existing.startDateMillis)) }
                        _uiState.value = AddEditRecurringUiState(
                            isLoading = false,
                            isEditMode = true,
                            editingRecurringId = existing.id,
                            language = recurringSettings.preferredLanguage,
                            currency = CurrencyOption.fromCode(prefs.currencyCode),
                            title = existing.title,
                            type = existing.type,
                            amountInput = existing.amountRupees.toString(),
                            selectedCategoryId = existing.categoryId?.takeIf { id -> filteredCats.any { it.id == id } }
                                ?: filteredCats.firstOrNull()?.id,
                            selectedIncomeSourceId = existing.incomeSourceId?.takeIf { id -> filteredSources.any { it.id == id } },
                            selectedWalletId = existing.walletId ?: wallets.firstOrNull()?.id,
                            description = existing.description.orEmpty(),
                            frequency = existing.frequency,
                            customIntervalInput = existing.customInterval.toString(),
                            customUnit = existing.customUnit,
                            selectedWeekdays = weekdays,
                            dayOfMonth = existing.dayOfMonth,
                            monthOfYear = existing.monthOfYear,
                            startDateMillis = existing.startDateMillis,
                            endDateMillis = existing.endDateMillis,
                            nextDueDateOverrideMillis = existing.nextDueDateMillis,
                            recordingMethod = existing.recordingMethod,
                            reminderEnabled = existing.reminderEnabled,
                            reminderHour = existing.reminderHour,
                            reminderMinute = existing.reminderMinute,
                            soundEnabled = existing.soundEnabled,
                            isPaused = existing.status == RecurringStatus.PAUSED,
                            activeWallets = wallets,
                            allCategories = categories,
                            availableCategories = filteredCats,
                            allIncomeSources = incomeSources,
                            availableIncomeSources = filteredSources,
                            previewNextDueMillis = existing.nextDueDateMillis
                        )
                    } else {
                        val now = recurringRepository.currentTimeMillis()
                        val today = DateTimeFormatter.startOfDayLocal(now)
                        val cal = Calendar.getInstance().apply { timeInMillis = today }
                        val filteredCats = filterCategories(categories, initialType)
                        val filteredSources = filterIncomeSources(incomeSources)
                        val defaultDraft = AddEditRecurringUiState(
                            isLoading = false,
                            isEditMode = false,
                            editingRecurringId = null,
                            language = recurringSettings.preferredLanguage,
                            currency = CurrencyOption.fromCode(prefs.currencyCode),
                            title = "",
                            type = initialType,
                            amountInput = "",
                            selectedCategoryId = filteredCats.firstOrNull()?.id,
                            selectedIncomeSourceId = null,
                            selectedWalletId = wallets.firstOrNull()?.id,
                            description = "",
                            frequency = RecurringFrequency.MONTHLY,
                            customIntervalInput = "1",
                            customUnit = RecurringCustomUnit.MONTHS,
                            selectedWeekdays = setOf(cal.get(Calendar.DAY_OF_WEEK)),
                            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                            monthOfYear = cal.get(Calendar.MONTH) + 1,
                            startDateMillis = today,
                            endDateMillis = null,
                            nextDueDateOverrideMillis = null,
                            recordingMethod = RecurringRecordingMethod.AUTOMATIC,
                            reminderEnabled = recurringSettings.notificationsEnabled,
                            reminderHour = recurringSettings.defaultReminderHour,
                            reminderMinute = recurringSettings.defaultReminderMinute,
                            soundEnabled = recurringSettings.soundEnabled,
                            isPaused = false,
                            activeWallets = wallets,
                            allCategories = categories,
                            availableCategories = filteredCats,
                            allIncomeSources = incomeSources,
                            availableIncomeSources = filteredSources
                        )
                        _uiState.value = defaultDraft.copy(
                            previewNextDueMillis = computePreviewNextDue(defaultDraft)
                        )
                    }
                } else {
                    _uiState.update { state ->
                        val filteredCats = filterCategories(categories, state.type)
                        val filteredSources = filterIncomeSources(incomeSources)
                        val nextCatId = state.selectedCategoryId?.takeIf { id -> filteredCats.any { it.id == id } }
                            ?: filteredCats.firstOrNull()?.id
                        val nextSrcId = state.selectedIncomeSourceId?.takeIf { id -> filteredSources.any { it.id == id } }
                        val nextWalletId = state.selectedWalletId?.takeIf { id -> wallets.any { it.id == id } }
                            ?: wallets.firstOrNull()?.id
                        state.copy(
                            activeWallets = wallets,
                            allCategories = categories,
                            availableCategories = filteredCats,
                            allIncomeSources = incomeSources,
                            availableIncomeSources = filteredSources,
                            selectedCategoryId = nextCatId,
                            selectedIncomeSourceId = nextSrcId,
                            selectedWalletId = nextWalletId
                        )
                    }
                }
            }
        }
    }

    fun onTitleChanged(value: String) {
        _uiState.update { it.copy(title = value.take(60), validationError = null) }
    }

    fun onTypeSelected(type: TransactionType) {
        _uiState.update { state ->
            val matchingCategories = filterCategories(state.allCategories, type)
            val nextCatId = if (matchingCategories.any { it.id == state.selectedCategoryId }) {
                state.selectedCategoryId
            } else {
                matchingCategories.firstOrNull()?.id
            }
            state.copy(
                type = type,
                availableCategories = matchingCategories,
                selectedCategoryId = nextCatId,
                selectedIncomeSourceId = if (type == TransactionType.INCOME) state.selectedIncomeSourceId else null,
                validationError = null
            )
        }
    }

    fun onAmountChanged(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }.take(12)
        _uiState.update { it.copy(amountInput = digitsOnly, validationError = null) }
    }

    fun onCategorySelected(categoryId: Long) {
        _uiState.update { it.copy(selectedCategoryId = categoryId, validationError = null) }
    }

    fun onIncomeSourceSelected(incomeSourceId: Long?) {
        _uiState.update { it.copy(selectedIncomeSourceId = incomeSourceId, validationError = null) }
    }

    fun onWalletSelected(walletId: Long) {
        _uiState.update { it.copy(selectedWalletId = walletId, validationError = null) }
    }

    fun onDescriptionChanged(value: String) {
        _uiState.update { it.copy(description = value.take(140), validationError = null) }
    }

    fun onFrequencySelected(frequency: RecurringFrequency) {
        _uiState.update { state ->
            val weekdays = if (frequency == RecurringFrequency.WEEKLY && state.selectedWeekdays.isEmpty()) {
                setOf(dayOfWeekFor(state.startDateMillis))
            } else {
                state.selectedWeekdays
            }
            val updated = state.copy(
                frequency = frequency,
                selectedWeekdays = weekdays,
                nextDueDateOverrideMillis = null,
                validationError = null
            )
            updated.copy(previewNextDueMillis = computePreviewNextDue(updated))
        }
    }

    fun onCustomIntervalChanged(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(4)
        _uiState.update { state ->
            val updated = state.copy(customIntervalInput = digits, validationError = null)
            updated.copy(previewNextDueMillis = computePreviewNextDue(updated))
        }
    }

    fun onCustomUnitSelected(unit: RecurringCustomUnit) {
        _uiState.update { state ->
            val updated = state.copy(customUnit = unit, validationError = null)
            updated.copy(previewNextDueMillis = computePreviewNextDue(updated))
        }
    }

    fun onToggleWeekday(dayOfWeek: Int) {
        _uiState.update { state ->
            val nextSet = if (dayOfWeek in state.selectedWeekdays) {
                state.selectedWeekdays - dayOfWeek
            } else {
                state.selectedWeekdays + dayOfWeek
            }
            val updated = state.copy(
                selectedWeekdays = nextSet,
                nextDueDateOverrideMillis = null,
                validationError = null
            )
            updated.copy(previewNextDueMillis = computePreviewNextDue(updated))
        }
    }

    fun onDayOfMonthSelected(day: Int) {
        _uiState.update { state ->
            val updated = state.copy(
                dayOfMonth = day.coerceIn(1, 31),
                nextDueDateOverrideMillis = null,
                validationError = null
            )
            updated.copy(previewNextDueMillis = computePreviewNextDue(updated))
        }
    }

    fun onMonthOfYearSelected(monthOneBased: Int) {
        _uiState.update { state ->
            val updated = state.copy(
                monthOfYear = monthOneBased.coerceIn(1, 12),
                nextDueDateOverrideMillis = null,
                validationError = null
            )
            updated.copy(previewNextDueMillis = computePreviewNextDue(updated))
        }
    }

    fun onStartDateSelected(millis: Long) {
        val normalized = DateTimeFormatter.startOfDayLocal(millis)
        val cal = Calendar.getInstance().apply { timeInMillis = normalized }
        _uiState.update { state ->
            val updated = state.copy(
                startDateMillis = normalized,
                dayOfMonth = if (!state.isEditMode) cal.get(Calendar.DAY_OF_MONTH) else state.dayOfMonth,
                monthOfYear = if (!state.isEditMode) (cal.get(Calendar.MONTH) + 1) else state.monthOfYear,
                nextDueDateOverrideMillis = null,
                validationError = null
            )
            updated.copy(previewNextDueMillis = computePreviewNextDue(updated))
        }
    }

    fun onEndDateSelected(millis: Long?) {
        val normalized = millis?.let { DateTimeFormatter.startOfDayLocal(it) }
        _uiState.update { state ->
            val updated = state.copy(endDateMillis = normalized, validationError = null)
            updated.copy(previewNextDueMillis = computePreviewNextDue(updated))
        }
    }

    fun onNextDueDateOverrideSelected(millis: Long?) {
        val normalized = millis?.let { DateTimeFormatter.startOfDayLocal(it) }
        _uiState.update { state ->
            val updated = state.copy(nextDueDateOverrideMillis = normalized, validationError = null)
            updated.copy(previewNextDueMillis = normalized ?: computePreviewNextDue(updated))
        }
    }

    fun onRecordingMethodSelected(method: RecurringRecordingMethod) {
        _uiState.update { it.copy(recordingMethod = method, validationError = null) }
    }

    fun onReminderEnabledChanged(enabled: Boolean) {
        _uiState.update { it.copy(reminderEnabled = enabled) }
    }

    fun onReminderTimeChanged(hour: Int, minute: Int) {
        _uiState.update {
            it.copy(
                reminderHour = hour.coerceIn(0, 23),
                reminderMinute = minute.coerceIn(0, 59)
            )
        }
    }

    fun onSoundEnabledChanged(enabled: Boolean) {
        _uiState.update { it.copy(soundEnabled = enabled) }
    }

    fun onPausedChanged(paused: Boolean) {
        _uiState.update { it.copy(isPaused = paused) }
    }

    fun saveSchedule(onSaved: () -> Unit) {
        val state = _uiState.value
        val amountRupees = state.amountInput.toLongOrNull() ?: 0L
        val customInterval = state.customIntervalInput.toIntOrNull() ?: 0
        val weekdaysCsv = RecurringScheduleCalculator.formatWeekdaysCsv(state.selectedWeekdays)

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, validationError = null) }
            val result = if (state.isEditMode && state.editingRecurringId != null) {
                recurringRepository.updateRecurringTransaction(
                    recurringId = state.editingRecurringId,
                    title = state.title,
                    type = state.type,
                    amountRupees = amountRupees,
                    walletId = state.selectedWalletId,
                    categoryId = state.selectedCategoryId,
                    description = state.description,
                    frequency = state.frequency,
                    customInterval = customInterval,
                    customUnit = state.customUnit,
                    weekdaysCsv = weekdaysCsv,
                    dayOfMonth = state.dayOfMonth,
                    monthOfYear = state.monthOfYear,
                    startDateMillis = state.startDateMillis,
                    endDateMillis = state.endDateMillis,
                    nextDueDateOverrideMillis = state.nextDueDateOverrideMillis,
                    recordingMethod = state.recordingMethod,
                    reminderEnabled = state.reminderEnabled,
                    reminderHour = state.reminderHour,
                    reminderMinute = state.reminderMinute,
                    soundEnabled = state.soundEnabled,
                    isPaused = state.isPaused,
                    incomeSourceId = if (state.type == TransactionType.INCOME) state.selectedIncomeSourceId else null
                )
            } else {
                recurringRepository.createRecurringTransaction(
                    title = state.title,
                    type = state.type,
                    amountRupees = amountRupees,
                    walletId = state.selectedWalletId,
                    categoryId = state.selectedCategoryId,
                    description = state.description,
                    frequency = state.frequency,
                    customInterval = customInterval,
                    customUnit = state.customUnit,
                    weekdaysCsv = weekdaysCsv,
                    dayOfMonth = state.dayOfMonth,
                    monthOfYear = state.monthOfYear,
                    startDateMillis = state.startDateMillis,
                    endDateMillis = state.endDateMillis,
                    recordingMethod = state.recordingMethod,
                    reminderEnabled = state.reminderEnabled,
                    reminderHour = state.reminderHour,
                    reminderMinute = state.reminderMinute,
                    soundEnabled = state.soundEnabled,
                    isPaused = state.isPaused,
                    incomeSourceId = if (state.type == TransactionType.INCOME) state.selectedIncomeSourceId else null
                )
            }

            when (result) {
                is RecurringSaveResult.Success -> {
                    if (!state.isPaused) {
                        recurringRepository.reconcileDueSchedules()
                    }
                    _uiState.update { it.copy(isSaving = false) }
                    onSaved()
                }
                is RecurringSaveResult.ValidationError -> {
                    _uiState.update { it.copy(isSaving = false, validationError = result.message) }
                }
                RecurringSaveResult.NotFound -> {
                    _uiState.update { it.copy(isSaving = false, validationError = "Recurring schedule no longer exists.") }
                }
            }
        }
    }

    private fun computePreviewNextDue(state: AddEditRecurringUiState): Long? {
        return state.nextDueDateOverrideMillis ?: RecurringScheduleCalculator.computeInitialDueDateMillis(
            frequency = state.frequency,
            startDateMillis = state.startDateMillis,
            endDateMillis = state.endDateMillis,
            weekdaysCsv = RecurringScheduleCalculator.formatWeekdaysCsv(state.selectedWeekdays),
            dayOfMonth = state.dayOfMonth,
            monthOfYear = state.monthOfYear
        )
    }

    private fun dayOfWeekFor(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.DAY_OF_WEEK)
}
