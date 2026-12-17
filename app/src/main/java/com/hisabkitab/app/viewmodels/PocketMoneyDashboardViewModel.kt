package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.PocketMoneyAccountEntity
import com.hisabkitab.app.models.PocketMoneyActivityEntity
import com.hisabkitab.app.models.PocketMoneySettingsEntity
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import com.hisabkitab.app.models.PocketMoneySubWalletIcon
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.repositories.PocketMoneyRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.SubWalletActionResult
import com.hisabkitab.app.repositories.SubWalletDeleteDisposition
import com.hisabkitab.app.repositories.SubWalletDeleteResult
import com.hisabkitab.app.utilities.PocketMoneyCalculator
import com.hisabkitab.app.utilities.PocketMoneyDashboardSummary
import com.hisabkitab.app.utilities.PocketMoneySubWalletSpendingSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SubWalletDeleteDialogState(
    val subWallet: PocketMoneySubWalletEntity,
    val availableWallets: List<WalletEntity>,
    val errorMessage: String? = null,
    val isDeleting: Boolean = false
)

data class PocketMoneyDashboardUiState(
    val currency: CurrencyOption = CurrencyOption.PKR,
    val language: ReportLanguage = ReportLanguage.ENGLISH,
    val account: PocketMoneyAccountEntity = PocketMoneyAccountEntity(),
    val summary: PocketMoneyDashboardSummary = PocketMoneyDashboardSummary(),
    val subWallets: List<PocketMoneySubWalletEntity> = emptyList(),
    val subWalletSummaries: List<PocketMoneySubWalletSpendingSummary> = emptyList(),
    val recentActivities: List<PocketMoneyActivityEntity> = emptyList(),
    val settings: PocketMoneySettingsEntity = PocketMoneySettingsEntity(),
    val availableWallets: List<WalletEntity> = emptyList(),
    val deleteDialogState: SubWalletDeleteDialogState? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
    val isLoaded: Boolean = false
)

class PocketMoneyDashboardViewModel(
    private val repository: PocketMoneyRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _deleteDialog = MutableStateFlow<SubWalletDeleteDialogState?>(null)

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    private val coreDataFlow = combine(
        repository.account,
        repository.subWallets,
        repository.allActivities,
        repository.settings,
        repository.availableWallets
    ) { account, subWallets, activities, settings, wallets ->
        CoreDashboardSlice(
            account = account,
            subWallets = subWallets,
            activities = activities,
            settings = settings,
            availableWallets = wallets
        )
    }

    val uiState: StateFlow<PocketMoneyDashboardUiState> = combine(
        coreDataFlow,
        settingsRepository.userPreferences,
        _deleteDialog,
        _feedbackMessage,
        _errorMessage
    ) { core, prefs, deleteDialog, feedback, error ->
        val summary = PocketMoneyCalculator.computeDashboardSummary(
            account = core.account,
            subWallets = core.subWallets,
            activities = core.activities
        )
        val subSummaries = PocketMoneyCalculator.computeSubWalletSummaries(
            account = core.account,
            subWallets = core.subWallets,
            activities = core.activities
        )
        PocketMoneyDashboardUiState(
            currency = CurrencyOption.fromCode(prefs.currencyCode),
            language = core.settings.preferredLanguage,
            account = core.account,
            summary = summary,
            subWallets = core.subWallets,
            subWalletSummaries = subSummaries,
            recentActivities = core.activities.take(8),
            settings = core.settings,
            availableWallets = core.availableWallets,
            deleteDialogState = deleteDialog?.copy(availableWallets = core.availableWallets),
            feedbackMessage = feedback,
            errorMessage = error,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PocketMoneyDashboardUiState()
    )

    fun setLanguage(language: ReportLanguage) {
        viewModelScope.launch {
            repository.setPreferredLanguage(language)
        }
    }

    fun createSubWallet(
        name: String,
        icon: PocketMoneySubWalletIcon,
        color: WalletColor,
        isActive: Boolean = true
    ) {
        viewModelScope.launch {
            _errorMessage.value = null
            when (val res = repository.createSubWallet(name, icon, color, isActive)) {
                is SubWalletActionResult.Success -> _feedbackMessage.value = res.message
                is SubWalletActionResult.ValidationError -> _errorMessage.value = res.message
                SubWalletActionResult.NotFound -> _errorMessage.value = "Sub-wallet not found."
            }
        }
    }

    fun updateSubWallet(
        subWalletId: Long,
        name: String,
        icon: PocketMoneySubWalletIcon,
        color: WalletColor,
        isActive: Boolean
    ) {
        viewModelScope.launch {
            _errorMessage.value = null
            when (val res = repository.updateSubWallet(subWalletId, name, icon, color, isActive)) {
                is SubWalletActionResult.Success -> _feedbackMessage.value = res.message
                is SubWalletActionResult.ValidationError -> _errorMessage.value = res.message
                SubWalletActionResult.NotFound -> _errorMessage.value = "Sub-wallet not found."
            }
        }
    }

    fun toggleSubWalletActive(subWallet: PocketMoneySubWalletEntity) {
        viewModelScope.launch {
            _errorMessage.value = null
            when (val res = repository.setSubWalletActive(subWallet.id, !subWallet.isActive)) {
                is SubWalletActionResult.Success -> _feedbackMessage.value = res.message
                is SubWalletActionResult.ValidationError -> _errorMessage.value = res.message
                SubWalletActionResult.NotFound -> _errorMessage.value = "Sub-wallet not found."
            }
        }
    }

    fun requestDeleteSubWallet(subWallet: PocketMoneySubWalletEntity) {
        _deleteDialog.value = SubWalletDeleteDialogState(
            subWallet = subWallet,
            availableWallets = uiState.value.availableWallets
        )
    }

    fun dismissDeleteSubWalletDialog() {
        _deleteDialog.value = null
    }

    fun confirmDeleteSubWallet(
        subWalletId: Long,
        disposition: SubWalletDeleteDisposition
    ) {
        viewModelScope.launch {
            _deleteDialog.update { it?.copy(isDeleting = true, errorMessage = null) }
            when (val res = repository.deleteSubWalletSafely(subWalletId, disposition)) {
                SubWalletDeleteResult.Deleted -> {
                    _deleteDialog.value = null
                    _feedbackMessage.value = "Sub-wallet deleted safely; activity history preserved."
                }
                is SubWalletDeleteResult.BlockedHasBalance -> {
                    _deleteDialog.update {
                        it?.copy(
                            isDeleting = false,
                            errorMessage = "Remaining balance Rs. ${res.balanceRupees} must be transferred to Main or returned before deletion."
                        )
                    }
                }
                is SubWalletDeleteResult.ValidationError -> {
                    _deleteDialog.update {
                        it?.copy(isDeleting = false, errorMessage = res.message)
                    }
                }
                SubWalletDeleteResult.NotFound -> {
                    _deleteDialog.value = null
                    _errorMessage.value = "Sub-wallet was not found."
                }
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
        _errorMessage.value = null
    }

    private data class CoreDashboardSlice(
        val account: PocketMoneyAccountEntity,
        val subWallets: List<PocketMoneySubWalletEntity>,
        val activities: List<PocketMoneyActivityEntity>,
        val settings: PocketMoneySettingsEntity,
        val availableWallets: List<WalletEntity>
    )
}
