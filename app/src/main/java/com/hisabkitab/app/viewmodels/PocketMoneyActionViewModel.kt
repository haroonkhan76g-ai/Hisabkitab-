package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.PocketMoneyAccountEntity
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import com.hisabkitab.app.models.PocketMoneyTargetScope
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.repositories.PocketMoneyActionPreview
import com.hisabkitab.app.repositories.PocketMoneyActionResult
import com.hisabkitab.app.repositories.PocketMoneyEndpoint
import com.hisabkitab.app.repositories.PocketMoneyRepository
import com.hisabkitab.app.repositories.PocketMoneyReturnTarget
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.RupeeParseResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PocketMoneyActionMode {
    ALLOCATE,
    TRANSFER,
    SPEND,
    RETURN
}

enum class PocketMoneySpendEntryMode {
    QUICK,
    DETAILED
}

private data class PocketMoneyActionDraft(
    val amountText: String = "",
    val selectedAvailableWalletId: Long? = null,
    val allocateTargetScope: PocketMoneyTargetScope = PocketMoneyTargetScope.MAIN,
    val allocateTargetSubWalletId: Long? = null,
    val fromEndpoint: PocketMoneyEndpoint = PocketMoneyEndpoint.Main,
    val toEndpoint: PocketMoneyEndpoint = PocketMoneyEndpoint.Main,
    val returnTarget: PocketMoneyReturnTarget = PocketMoneyReturnTarget.MainPocketMoney,
    val selectedCategoryId: Long? = null,
    val spendEntryMode: PocketMoneySpendEntryMode = PocketMoneySpendEntryMode.QUICK,
    val dateMillis: Long = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis()),
    val description: String = "",
    val amountError: String? = null,
    val generalError: String? = null,
    val preview: PocketMoneyActionPreview? = null,
    val isSubmitting: Boolean = false
)

data class PocketMoneyActionUiState(
    val mode: PocketMoneyActionMode = PocketMoneyActionMode.ALLOCATE,
    val currency: CurrencyOption = CurrencyOption.PKR,
    val language: ReportLanguage = ReportLanguage.ENGLISH,
    val mainBalanceRupees: Long = 0L,
    val availableWallets: List<WalletEntity> = emptyList(),
    val activeSubWallets: List<PocketMoneySubWalletEntity> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList(),
    val amountText: String = "",
    val selectedAvailableWalletId: Long? = null,
    val allocateTargetScope: PocketMoneyTargetScope = PocketMoneyTargetScope.MAIN,
    val allocateTargetSubWalletId: Long? = null,
    val fromEndpoint: PocketMoneyEndpoint = PocketMoneyEndpoint.Main,
    val toEndpoint: PocketMoneyEndpoint = PocketMoneyEndpoint.Main,
    val returnTarget: PocketMoneyReturnTarget = PocketMoneyReturnTarget.MainPocketMoney,
    val selectedCategoryId: Long? = null,
    val spendEntryMode: PocketMoneySpendEntryMode = PocketMoneySpendEntryMode.QUICK,
    val dateMillis: Long = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis()),
    val description: String = "",
    val amountError: String? = null,
    val generalError: String? = null,
    val preview: PocketMoneyActionPreview? = null,
    val isSubmitting: Boolean = false,
    val isLoaded: Boolean = false
)

class PocketMoneyActionViewModel(
    private val mode: PocketMoneyActionMode,
    private val initialSubWalletId: Long? = null,
    private val repository: PocketMoneyRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val _draft = MutableStateFlow(
        PocketMoneyActionDraft(
            allocateTargetScope = if (mode == PocketMoneyActionMode.ALLOCATE && initialSubWalletId != null) {
                PocketMoneyTargetScope.SUB_WALLET
            } else {
                PocketMoneyTargetScope.MAIN
            },
            allocateTargetSubWalletId = if (mode == PocketMoneyActionMode.ALLOCATE) initialSubWalletId else null,
            fromEndpoint = if (
                (mode == PocketMoneyActionMode.SPEND || mode == PocketMoneyActionMode.RETURN) &&
                initialSubWalletId != null
            ) {
                PocketMoneyEndpoint.SubWallet(initialSubWalletId)
            } else {
                PocketMoneyEndpoint.Main
            },
            toEndpoint = if (mode == PocketMoneyActionMode.TRANSFER && initialSubWalletId != null) {
                PocketMoneyEndpoint.SubWallet(initialSubWalletId)
            } else {
                PocketMoneyEndpoint.Main
            }
        )
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    private val dataSliceFlow = combine(
        repository.account,
        repository.activeSubWallets,
        repository.availableWallets,
        repository.expenseCategories,
        repository.settings
    ) { account, activeSubs, wallets, categories, settings ->
        ActionDataSlice(
            account = account,
            activeSubWallets = activeSubs,
            availableWallets = wallets,
            expenseCategories = categories,
            language = settings.preferredLanguage
        )
    }

    val uiState: StateFlow<PocketMoneyActionUiState> = combine(
        dataSliceFlow,
        settingsRepository.userPreferences,
        _draft
    ) { data, prefs, draft ->
        val resolvedWalletId = draft.selectedAvailableWalletId?.takeIf { id ->
            data.availableWallets.any { it.id == id }
        } ?: data.availableWallets.firstOrNull()?.id

        val resolvedCategoryId = draft.selectedCategoryId?.takeIf { id ->
            data.expenseCategories.any { it.id == id }
        } ?: data.expenseCategories.firstOrNull()?.id

        val resolvedAllocateSubId = draft.allocateTargetSubWalletId?.takeIf { id ->
            data.activeSubWallets.any { it.id == id }
        } ?: data.activeSubWallets.firstOrNull()?.id

        val resolvedToEndpoint = if (mode == PocketMoneyActionMode.TRANSFER && draft.toEndpoint == draft.fromEndpoint) {
            if (draft.fromEndpoint == PocketMoneyEndpoint.Main) {
                data.activeSubWallets.firstOrNull()?.let { PocketMoneyEndpoint.SubWallet(it.id) }
                    ?: PocketMoneyEndpoint.Main
            } else {
                PocketMoneyEndpoint.Main
            }
        } else {
            draft.toEndpoint
        }

        val resolvedReturnTarget = if (mode == PocketMoneyActionMode.RETURN) {
            when (val target = draft.returnTarget) {
                PocketMoneyReturnTarget.MainPocketMoney -> {
                    if (draft.fromEndpoint == PocketMoneyEndpoint.Main) {
                        resolvedWalletId?.let { PocketMoneyReturnTarget.AvailableWallet(it) }
                            ?: PocketMoneyReturnTarget.MainPocketMoney
                    } else {
                        PocketMoneyReturnTarget.MainPocketMoney
                    }
                }
                is PocketMoneyReturnTarget.AvailableWallet -> {
                    if (data.availableWallets.any { it.id == target.walletId }) {
                        target
                    } else {
                        resolvedWalletId?.let { PocketMoneyReturnTarget.AvailableWallet(it) }
                            ?: PocketMoneyReturnTarget.MainPocketMoney
                    }
                }
            }
        } else {
            draft.returnTarget
        }

        PocketMoneyActionUiState(
            mode = mode,
            currency = CurrencyOption.fromCode(prefs.currencyCode),
            language = data.language,
            mainBalanceRupees = data.account.mainBalanceRupees.coerceAtLeast(0L),
            availableWallets = data.availableWallets,
            activeSubWallets = data.activeSubWallets,
            expenseCategories = data.expenseCategories,
            amountText = draft.amountText,
            selectedAvailableWalletId = resolvedWalletId,
            allocateTargetScope = draft.allocateTargetScope,
            allocateTargetSubWalletId = resolvedAllocateSubId,
            fromEndpoint = draft.fromEndpoint,
            toEndpoint = resolvedToEndpoint,
            returnTarget = resolvedReturnTarget,
            selectedCategoryId = resolvedCategoryId,
            spendEntryMode = draft.spendEntryMode,
            dateMillis = draft.dateMillis,
            description = draft.description,
            amountError = draft.amountError,
            generalError = draft.generalError,
            preview = draft.preview,
            isSubmitting = draft.isSubmitting,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PocketMoneyActionUiState(mode = mode)
    )

    fun setLanguage(language: ReportLanguage) {
        viewModelScope.launch { repository.setPreferredLanguage(language) }
    }

    fun onAmountChanged(value: String) {
        val cleaned = value.filter { it.isDigit() }
        _draft.update { it.copy(amountText = cleaned, amountError = null, generalError = null) }
    }

    fun onAvailableWalletSelected(walletId: Long) {
        _draft.update {
            it.copy(
                selectedAvailableWalletId = walletId,
                returnTarget = if (mode == PocketMoneyActionMode.RETURN && it.returnTarget is PocketMoneyReturnTarget.AvailableWallet) {
                    PocketMoneyReturnTarget.AvailableWallet(walletId)
                } else {
                    it.returnTarget
                },
                generalError = null
            )
        }
    }

    fun onAllocateTargetScopeSelected(scope: PocketMoneyTargetScope) {
        _draft.update { it.copy(allocateTargetScope = scope, generalError = null) }
    }

    fun onAllocateTargetSubWalletSelected(subWalletId: Long) {
        _draft.update {
            it.copy(
                allocateTargetScope = PocketMoneyTargetScope.SUB_WALLET,
                allocateTargetSubWalletId = subWalletId,
                generalError = null
            )
        }
    }

    fun onFromEndpointSelected(endpoint: PocketMoneyEndpoint) {
        _draft.update { current ->
            val adjustedTo = if (mode == PocketMoneyActionMode.TRANSFER && current.toEndpoint == endpoint) {
                if (endpoint == PocketMoneyEndpoint.Main) {
                    uiState.value.activeSubWallets.firstOrNull()?.let { PocketMoneyEndpoint.SubWallet(it.id) }
                        ?: PocketMoneyEndpoint.Main
                } else {
                    PocketMoneyEndpoint.Main
                }
            } else {
                current.toEndpoint
            }
            val adjustedReturn = if (mode == PocketMoneyActionMode.RETURN && endpoint == PocketMoneyEndpoint.Main) {
                uiState.value.selectedAvailableWalletId?.let { PocketMoneyReturnTarget.AvailableWallet(it) }
                    ?: current.returnTarget
            } else {
                current.returnTarget
            }
            current.copy(
                fromEndpoint = endpoint,
                toEndpoint = adjustedTo,
                returnTarget = adjustedReturn,
                generalError = null
            )
        }
    }

    fun onToEndpointSelected(endpoint: PocketMoneyEndpoint) {
        _draft.update { it.copy(toEndpoint = endpoint, generalError = null) }
    }

    fun onReturnTargetSelected(target: PocketMoneyReturnTarget) {
        _draft.update { it.copy(returnTarget = target, generalError = null) }
    }

    fun onCategorySelected(categoryId: Long) {
        _draft.update { it.copy(selectedCategoryId = categoryId, generalError = null) }
    }

    fun onSpendEntryModeChanged(entryMode: PocketMoneySpendEntryMode) {
        _draft.update { it.copy(spendEntryMode = entryMode) }
    }

    fun onDateSelected(dateMillis: Long) {
        _draft.update { it.copy(dateMillis = DateTimeFormatter.startOfDayLocal(dateMillis)) }
    }

    fun onDescriptionChanged(text: String) {
        _draft.update { it.copy(description = text.take(160)) }
    }

    fun requestConfirmationPreview() {
        val current = uiState.value
        if (current.isSubmitting) return
        val amount = parseAmountOrSetError() ?: return

        viewModelScope.launch {
            _draft.update { it.copy(generalError = null) }
            val result = when (mode) {
                PocketMoneyActionMode.ALLOCATE -> repository.buildAllocationPreview(
                    sourceWalletId = current.selectedAvailableWalletId,
                    amountRupees = amount,
                    targetScope = current.allocateTargetScope,
                    targetSubWalletId = current.allocateTargetSubWalletId,
                    dateMillis = current.dateMillis,
                    description = current.description
                )
                PocketMoneyActionMode.TRANSFER -> repository.buildTransferPreview(
                    fromEndpoint = current.fromEndpoint,
                    toEndpoint = current.toEndpoint,
                    amountRupees = amount,
                    dateMillis = current.dateMillis,
                    description = current.description
                )
                PocketMoneyActionMode.RETURN -> repository.buildReturnPreview(
                    fromEndpoint = current.fromEndpoint,
                    target = current.returnTarget,
                    amountRupees = amount,
                    dateMillis = current.dateMillis,
                    description = current.description
                )
                PocketMoneyActionMode.SPEND -> return@launch
            }
            result.fold(
                onSuccess = { preview ->
                    _draft.update { it.copy(preview = preview, generalError = null) }
                },
                onFailure = { error ->
                    _draft.update {
                        it.copy(generalError = error.message ?: "Unable to prepare Pocket Money action.")
                    }
                }
            )
        }
    }

    fun dismissPreview() {
        _draft.update { it.copy(preview = null) }
    }

    fun confirmPreviewAction(onSuccess: () -> Unit) {
        val current = uiState.value
        if (current.isSubmitting || current.preview == null) return
        val amount = parseAmountOrSetError() ?: return

        viewModelScope.launch {
            _draft.update { it.copy(isSubmitting = true, generalError = null) }
            val res = when (mode) {
                PocketMoneyActionMode.ALLOCATE -> repository.allocateFromAvailableWallet(
                    sourceWalletId = current.selectedAvailableWalletId,
                    amountRupees = amount,
                    targetScope = current.allocateTargetScope,
                    targetSubWalletId = current.allocateTargetSubWalletId,
                    dateMillis = current.dateMillis,
                    description = current.description
                )
                PocketMoneyActionMode.TRANSFER -> repository.transferBetweenPocketMoneyWallets(
                    fromEndpoint = current.fromEndpoint,
                    toEndpoint = current.toEndpoint,
                    amountRupees = amount,
                    dateMillis = current.dateMillis,
                    description = current.description
                )
                PocketMoneyActionMode.RETURN -> repository.returnUnusedPocketMoney(
                    fromEndpoint = current.fromEndpoint,
                    target = current.returnTarget,
                    amountRupees = amount,
                    dateMillis = current.dateMillis,
                    description = current.description
                )
                PocketMoneyActionMode.SPEND -> PocketMoneyActionResult.ValidationError("Invalid mode.")
            }
            handleActionResult(res, onSuccess)
        }
    }

    fun submitSpending(onSuccess: () -> Unit) {
        val current = uiState.value
        if (current.isSubmitting) return
        val amount = parseAmountOrSetError() ?: return

        viewModelScope.launch {
            _draft.update { it.copy(isSubmitting = true, generalError = null) }
            val res = repository.recordSpending(
                sourceEndpoint = current.fromEndpoint,
                amountRupees = amount,
                categoryId = current.selectedCategoryId,
                dateMillis = current.dateMillis,
                description = if (current.spendEntryMode == PocketMoneySpendEntryMode.QUICK) {
                    current.description.takeIf { it.isNotBlank() }
                } else {
                    current.description
                }
            )
            handleActionResult(res, onSuccess)
        }
    }

    private fun handleActionResult(res: PocketMoneyActionResult, onSuccess: () -> Unit) {
        when (res) {
            is PocketMoneyActionResult.Success -> {
                _draft.update { it.copy(isSubmitting = false, preview = null, generalError = null) }
                onSuccess()
            }
            is PocketMoneyActionResult.ValidationError -> {
                _draft.update { it.copy(isSubmitting = false, preview = null, generalError = res.message) }
            }
            PocketMoneyActionResult.NotFound -> {
                _draft.update { it.copy(isSubmitting = false, preview = null, generalError = "Record was not found.") }
            }
        }
    }

    private fun parseAmountOrSetError(): Long? {
        return when (val parsed = CurrencyFormatter.parseWholeRupees(_draft.value.amountText, requirePositive = true)) {
            is RupeeParseResult.Valid -> parsed.rupees
            is RupeeParseResult.Invalid -> {
                _draft.update { it.copy(amountError = parsed.message) }
                null
            }
        }
    }

    private data class ActionDataSlice(
        val account: PocketMoneyAccountEntity,
        val activeSubWallets: List<PocketMoneySubWalletEntity>,
        val availableWallets: List<WalletEntity>,
        val expenseCategories: List<CategoryEntity>,
        val language: ReportLanguage
    )
}
