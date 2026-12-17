package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.DashboardCardType
import com.hisabkitab.app.models.DashboardCustomizationSnapshot
import com.hisabkitab.app.models.DashboardLayoutConfig
import com.hisabkitab.app.models.DashboardLayoutDefaults
import com.hisabkitab.app.models.DashboardLayoutResult
import com.hisabkitab.app.models.DashboardQuickActionType
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.repositories.DashboardCustomizationRepository
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.settings.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardCustomizationUiState(
    val snapshot: DashboardCustomizationSnapshot = DashboardLayoutDefaults.createDefaultSnapshot(),
    val selectedLayout: DashboardLayoutConfig = DashboardLayoutDefaults.createDefaultLayout(),
    val currency: CurrencyOption = CurrencyOption.PKR,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val language: ReportLanguage = ReportLanguage.ENGLISH,
    val totalNetBalanceMinor: Long = 0L,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
) {
    val layouts: List<DashboardLayoutConfig>
        get() = snapshot.layouts

    val canCreateMoreLayouts: Boolean
        get() = layouts.size < DashboardLayoutDefaults.MAX_SAVED_LAYOUTS

    val canDeleteSelectedLayout: Boolean
        get() = layouts.size > 1
}

class DashboardCustomizationViewModel(
    private val repository: DashboardCustomizationRepository,
    settingsRepository: SettingsRepository,
    financeRepository: FinanceRepository
) : ViewModel() {

    private val _selectedEditingLayoutId = MutableStateFlow<String?>(null)
    private val _feedbackMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DashboardCustomizationUiState> = combine(
        repository.snapshot,
        settingsRepository.userPreferences,
        financeRepository.foundationOverview,
        _selectedEditingLayoutId,
        combine(_feedbackMessage, _errorMessage) { fb, err -> fb to err }
    ) { snapshot, prefs, overview, editingId, messages ->
        val resolvedLayout = editingId?.let { id -> snapshot.layouts.firstOrNull { it.id == id } }
            ?: snapshot.activeLayout

        DashboardCustomizationUiState(
            snapshot = snapshot,
            selectedLayout = resolvedLayout,
            currency = CurrencyOption.fromCode(prefs.currencyCode),
            themePreference = prefs.themePreference,
            language = snapshot.preferredLanguage,
            totalNetBalanceMinor = overview.totalNetBalanceMinor,
            feedbackMessage = messages.first,
            errorMessage = messages.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardCustomizationUiState()
    )

    fun selectLayoutForEditing(layoutId: String, alsoActivateOnHome: Boolean = true) {
        _selectedEditingLayoutId.value = layoutId
        if (alsoActivateOnHome) {
            viewModelScope.launch {
                repository.switchActiveLayout(layoutId)
            }
        }
    }

    fun createLayout(name: String, copyFromLayoutId: String? = null) {
        viewModelScope.launch {
            when (val res = repository.createLayout(name = name, sourceLayoutId = copyFromLayoutId, activateAfterCreate = true)) {
                is DashboardLayoutResult.Success -> {
                    _selectedEditingLayoutId.value = res.layout.id
                    _errorMessage.value = null
                    _feedbackMessage.value = res.message
                }
                is DashboardLayoutResult.ValidationError -> _errorMessage.value = res.message
                DashboardLayoutResult.NotFound -> _errorMessage.value = "Source layout not found."
            }
        }
    }

    fun duplicateLayout(layoutId: String, customName: String? = null) {
        viewModelScope.launch {
            when (val res = repository.duplicateLayout(layoutId = layoutId, customName = customName, activateDuplicate = true)) {
                is DashboardLayoutResult.Success -> {
                    _selectedEditingLayoutId.value = res.layout.id
                    _errorMessage.value = null
                    _feedbackMessage.value = res.message
                }
                is DashboardLayoutResult.ValidationError -> _errorMessage.value = res.message
                DashboardLayoutResult.NotFound -> _errorMessage.value = "Layout not found."
            }
        }
    }

    fun renameLayout(layoutId: String, newName: String) {
        viewModelScope.launch {
            when (val res = repository.renameLayout(layoutId = layoutId, newName = newName)) {
                is DashboardLayoutResult.Success -> {
                    _errorMessage.value = null
                    _feedbackMessage.value = res.message
                }
                is DashboardLayoutResult.ValidationError -> _errorMessage.value = res.message
                DashboardLayoutResult.NotFound -> _errorMessage.value = "Layout not found."
            }
        }
    }

    fun deleteLayout(layoutId: String) {
        viewModelScope.launch {
            when (val res = repository.deleteLayout(layoutId)) {
                is DashboardLayoutResult.Success -> {
                    if (_selectedEditingLayoutId.value == layoutId) {
                        _selectedEditingLayoutId.value = null
                    }
                    _errorMessage.value = null
                    _feedbackMessage.value = res.message
                }
                is DashboardLayoutResult.ValidationError -> _errorMessage.value = res.message
                DashboardLayoutResult.NotFound -> _errorMessage.value = "Layout not found."
            }
        }
    }

    fun setDefaultLayout(layoutId: String) {
        viewModelScope.launch {
            when (val res = repository.setDefaultLayout(layoutId)) {
                is DashboardLayoutResult.Success -> {
                    _errorMessage.value = null
                    _feedbackMessage.value = res.message
                }
                is DashboardLayoutResult.ValidationError -> _errorMessage.value = res.message
                DashboardLayoutResult.NotFound -> _errorMessage.value = "Layout not found."
            }
        }
    }

    fun resetLayout(layoutId: String) {
        viewModelScope.launch {
            when (val res = repository.resetLayout(layoutId)) {
                is DashboardLayoutResult.Success -> {
                    _errorMessage.value = null
                    _feedbackMessage.value = res.message
                }
                is DashboardLayoutResult.ValidationError -> _errorMessage.value = res.message
                DashboardLayoutResult.NotFound -> _errorMessage.value = "Layout not found."
            }
        }
    }

    fun setCardVisibility(card: DashboardCardType, visible: Boolean) {
        val targetId = uiState.value.selectedLayout.id
        viewModelScope.launch {
            when (val res = repository.setCardVisibility(targetId, card, visible)) {
                is DashboardLayoutResult.Success -> _errorMessage.value = null
                is DashboardLayoutResult.ValidationError -> _errorMessage.value = res.message
                DashboardLayoutResult.NotFound -> Unit
            }
        }
    }

    fun updateCardOrder(orderedCards: List<DashboardCardType>) {
        val targetId = uiState.value.selectedLayout.id
        viewModelScope.launch {
            repository.updateCardOrder(targetId, orderedCards)
        }
    }

    fun moveCardByOffset(card: DashboardCardType, delta: Int) {
        val currentOrder = uiState.value.selectedLayout.cardOrder.toMutableList()
        val idx = currentOrder.indexOf(card)
        if (idx < 0) return
        val nextIdx = (idx + delta).coerceIn(0, currentOrder.lastIndex)
        if (nextIdx == idx) return
        val moved = currentOrder.removeAt(idx)
        currentOrder.add(nextIdx, moved)
        updateCardOrder(currentOrder)
    }

    fun setQuickActionVisibility(action: DashboardQuickActionType, visible: Boolean) {
        val targetId = uiState.value.selectedLayout.id
        viewModelScope.launch {
            when (val res = repository.setQuickActionVisibility(targetId, action, visible)) {
                is DashboardLayoutResult.Success -> _errorMessage.value = null
                is DashboardLayoutResult.ValidationError -> _errorMessage.value = res.message
                DashboardLayoutResult.NotFound -> Unit
            }
        }
    }

    fun updateQuickActionOrder(orderedActions: List<DashboardQuickActionType>) {
        val targetId = uiState.value.selectedLayout.id
        viewModelScope.launch {
            repository.updateQuickActionOrder(targetId, orderedActions)
        }
    }

    fun moveQuickActionByOffset(action: DashboardQuickActionType, delta: Int) {
        val currentOrder = uiState.value.selectedLayout.quickActionOrder.toMutableList()
        val idx = currentOrder.indexOf(action)
        if (idx < 0) return
        val nextIdx = (idx + delta).coerceIn(0, currentOrder.lastIndex)
        if (nextIdx == idx) return
        val moved = currentOrder.removeAt(idx)
        currentOrder.add(nextIdx, moved)
        updateQuickActionOrder(currentOrder)
    }

    fun setLanguage(language: ReportLanguage) {
        viewModelScope.launch {
            repository.setLanguage(language)
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            repository.toggleLanguage()
        }
    }

    fun clearMessages() {
        _feedbackMessage.value = null
        _errorMessage.value = null
    }
}
