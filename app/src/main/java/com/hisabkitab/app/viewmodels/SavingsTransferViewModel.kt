package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsGoalStatus
import com.hisabkitab.app.models.SavingsTargetScope
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.SavingsActionResult
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.RupeeParseResult
import com.hisabkitab.app.utilities.SavingsOverviewSummary
import com.hisabkitab.app.utilities.TransactionBalanceCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SavingsTransferMode {
    CONTRIBUTION,
    WITHDRAWAL
}

enum class WithdrawalMethod {
    QUICK_AVAILABLE,
    SELECT_WALLET
}

data class SavingsTransferSummary(
    val amountRupees: Long,
    val fromLabel: String,
    val toLabel: String,
    val fromCurrentBalanceRupees: Long,
    val fromProjectedBalanceRupees: Long,
    val toCurrentBalanceRupees: Long,
    val toProjectedBalanceRupees: Long,
    val dateMillis: Long,
    val description: String?
)

data class SavingsTransferUiState(
    val mode: SavingsTransferMode = SavingsTransferMode.CONTRIBUTION,
    val withdrawalMethod: WithdrawalMethod = WithdrawalMethod.QUICK_AVAILABLE,
    val useGeneralSavingsAsContributionSource: Boolean = false,
    val selectedWalletId: Long? = null,
    val targetOrSourceScope: SavingsTargetScope = SavingsTargetScope.GENERAL,
    val selectedGoalId: Long? = null,
    val amountText: String = "",
    val dateMillis: Long = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis()),
    val description: String = "",
    val spendingWallets: List<WalletEntity> = emptyList(),
    val quickDestinationWallet: WalletEntity? = null,
    val selectableGoals: List<SavingsGoalEntity> = emptyList(),
    val summary: SavingsOverviewSummary = SavingsOverviewSummary(),
    val currency: CurrencyOption = CurrencyOption.PKR,
    val amountError: String? = null,
    val walletError: String? = null,
    val goalError: String? = null,
    val generalError: String? = null,
    val confirmationSummary: SavingsTransferSummary? = null,
    val isSubmitting: Boolean = false,
    val isLoaded: Boolean = false
)

class SavingsTransferViewModel(
    private val mode: SavingsTransferMode,
    private val initialGoalId: Long?,
    private val savingsRepository: SavingsRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SavingsTransferUiState(
            mode = mode,
            targetOrSourceScope = if (initialGoalId != null) SavingsTargetScope.GOAL else SavingsTargetScope.GENERAL,
            selectedGoalId = initialGoalId
        )
    )
    val uiState: StateFlow<SavingsTransferUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                savingsRepository.allWallets,
                savingsRepository.goals,
                savingsRepository.overviewSummary,
                settingsRepository.userPreferences
            ) { wallets, goals, overview, prefs ->
                Quad(wallets, goals, overview, prefs)
            }.collect { (wallets, goals, overview, prefs) ->
                val activeSpending = wallets.filter {
                    it.isActive && it.walletType != WalletType.SAVINGS_WALLET
                }
                val quickTarget = activeSpending.firstOrNull { it.walletType == WalletType.CASH_IN_HAND }
                    ?: activeSpending.firstOrNull()
                val relevantGoals = if (mode == SavingsTransferMode.CONTRIBUTION) {
                    goals.filter { it.status == SavingsGoalStatus.ACTIVE }
                } else {
                    goals.filter { it.savedAmountRupees > 0L }
                }

                _uiState.update { current ->
                    val resolvedWalletId = current.selectedWalletId?.takeIf { id ->
                        activeSpending.any { it.id == id }
                    } ?: activeSpending.firstOrNull()?.id

                    val resolvedGoalId = current.selectedGoalId?.takeIf { id ->
                        relevantGoals.any { it.id == id }
                    } ?: relevantGoals.firstOrNull()?.id

                    val resolvedScope = if (
                        current.targetOrSourceScope == SavingsTargetScope.GOAL && relevantGoals.isEmpty()
                    ) {
                        SavingsTargetScope.GENERAL
                    } else {
                        current.targetOrSourceScope
                    }

                    current.copy(
                        spendingWallets = activeSpending,
                        quickDestinationWallet = quickTarget,
                        selectableGoals = relevantGoals,
                        selectedWalletId = resolvedWalletId,
                        selectedGoalId = resolvedGoalId,
                        targetOrSourceScope = resolvedScope,
                        summary = overview,
                        currency = CurrencyOption.fromCode(prefs.currencyCode),
                        isLoaded = true
                    )
                }
            }
        }
    }

    fun onWithdrawalMethodChanged(method: WithdrawalMethod) {
        _uiState.update { it.copy(withdrawalMethod = method, walletError = null, generalError = null) }
    }

    fun onUseGeneralSavingsSourceChanged(useGeneral: Boolean) {
        _uiState.update {
            it.copy(
                useGeneralSavingsAsContributionSource = useGeneral,
                targetOrSourceScope = if (useGeneral) SavingsTargetScope.GOAL else it.targetOrSourceScope,
                walletError = null,
                generalError = null
            )
        }
    }

    fun onWalletSelected(walletId: Long) {
        _uiState.update {
            it.copy(
                useGeneralSavingsAsContributionSource = false,
                selectedWalletId = walletId,
                walletError = null,
                generalError = null
            )
        }
    }

    fun onScopeSelected(scope: SavingsTargetScope) {
        _uiState.update {
            val useGeneral = if (scope == SavingsTargetScope.GENERAL) false else it.useGeneralSavingsAsContributionSource
            it.copy(
                targetOrSourceScope = scope,
                useGeneralSavingsAsContributionSource = useGeneral,
                goalError = null,
                generalError = null
            )
        }
    }

    fun onGoalSelected(goalId: Long) {
        _uiState.update { it.copy(selectedGoalId = goalId, goalError = null, generalError = null) }
    }

    fun onAmountChanged(value: String) {
        _uiState.update { it.copy(amountText = value, amountError = null, generalError = null) }
    }

    fun onDateSelected(localDayMillis: Long) {
        _uiState.update { it.copy(dateMillis = DateTimeFormatter.startOfDayLocal(localDayMillis)) }
    }

    fun onDescriptionChanged(value: String) {
        _uiState.update { it.copy(description = value) }
    }

    fun requestConfirmation() {
        val current = _uiState.value
        if (current.isSubmitting) return

        val parsed = CurrencyFormatter.parseWholeRupees(current.amountText, requirePositive = true)
        if (parsed is RupeeParseResult.Invalid) {
            _uiState.update { it.copy(amountError = parsed.message) }
            return
        }
        val amount = (parsed as RupeeParseResult.Valid).rupees

        if (current.targetOrSourceScope == SavingsTargetScope.GOAL && current.selectedGoalId == null) {
            _uiState.update { it.copy(goalError = "Please select a savings goal.") }
            return
        }

        val summary = if (current.mode == SavingsTransferMode.CONTRIBUTION) {
            buildContributionPreview(current, amount)
        } else {
            buildWithdrawalPreview(current, amount)
        } ?: return

        _uiState.update { it.copy(confirmationSummary = summary, generalError = null) }
    }

    private fun buildContributionPreview(
        current: SavingsTransferUiState,
        amount: Long
    ): SavingsTransferSummary? {
        val goal = if (current.targetOrSourceScope == SavingsTargetScope.GOAL) {
            current.selectableGoals.firstOrNull { it.id == current.selectedGoalId }
        } else {
            null
        }
        if (current.targetOrSourceScope == SavingsTargetScope.GOAL && goal == null) {
            _uiState.update { it.copy(goalError = "Select an active savings goal.") }
            return null
        }

        if (current.useGeneralSavingsAsContributionSource) {
            val generalAvail = current.summary.generalSavingsRupees
            if (amount > generalAvail) {
                _uiState.update {
                    it.copy(
                        amountError = "Exceeds available General Savings (${
                            CurrencyFormatter.formatRupees(generalAvail, current.currency)
                        })."
                    )
                }
                return null
            }
            return SavingsTransferSummary(
                amountRupees = amount,
                fromLabel = "General Savings",
                toLabel = goal!!.name,
                fromCurrentBalanceRupees = generalAvail,
                fromProjectedBalanceRupees = generalAvail - amount,
                toCurrentBalanceRupees = goal.savedAmountRupees,
                toProjectedBalanceRupees = goal.savedAmountRupees + amount,
                dateMillis = current.dateMillis,
                description = current.description.trim().takeIf { it.isNotEmpty() }
            )
        }

        val wallet = current.spendingWallets.firstOrNull { it.id == current.selectedWalletId }
        if (wallet == null) {
            _uiState.update { it.copy(walletError = "Please select an active source wallet.") }
            return null
        }
        val walletBalance = TransactionBalanceCalculator.minorToRupees(wallet.balanceMinor)
        if (amount > walletBalance) {
            _uiState.update {
                it.copy(
                    amountError = "Insufficient balance in ${wallet.name} (${
                        CurrencyFormatter.formatRupees(walletBalance, current.currency)
                    })."
                )
            }
            return null
        }

        val targetCurrent = goal?.savedAmountRupees ?: current.summary.generalSavingsRupees
        return SavingsTransferSummary(
            amountRupees = amount,
            fromLabel = wallet.name,
            toLabel = goal?.name ?: "General Savings",
            fromCurrentBalanceRupees = walletBalance,
            fromProjectedBalanceRupees = walletBalance - amount,
            toCurrentBalanceRupees = targetCurrent,
            toProjectedBalanceRupees = targetCurrent + amount,
            dateMillis = current.dateMillis,
            description = current.description.trim().takeIf { it.isNotEmpty() }
        )
    }

    private fun buildWithdrawalPreview(
        current: SavingsTransferUiState,
        amount: Long
    ): SavingsTransferSummary? {
        val destWallet = if (current.withdrawalMethod == WithdrawalMethod.QUICK_AVAILABLE) {
            current.quickDestinationWallet
        } else {
            current.spendingWallets.firstOrNull { it.id == current.selectedWalletId }
        }
        if (destWallet == null) {
            _uiState.update { it.copy(walletError = "No active destination wallet available.") }
            return null
        }

        val totalSavings = current.summary.totalSavingsRupees
        if (amount > totalSavings) {
            _uiState.update {
                it.copy(
                    amountError = "Exceeds total Savings Wallet balance (${
                        CurrencyFormatter.formatRupees(totalSavings, current.currency)
                    })."
                )
            }
            return null
        }

        val sourceGoal = if (current.targetOrSourceScope == SavingsTargetScope.GOAL) {
            current.selectableGoals.firstOrNull { it.id == current.selectedGoalId }
        } else {
            null
        }
        if (current.targetOrSourceScope == SavingsTargetScope.GOAL && sourceGoal == null) {
            _uiState.update { it.copy(goalError = "Select a goal with saved funds.") }
            return null
        }

        val sourceCurrent = sourceGoal?.savedAmountRupees ?: current.summary.generalSavingsRupees
        if (amount > sourceCurrent) {
            val poolName = sourceGoal?.name ?: "General Savings"
            _uiState.update {
                it.copy(
                    amountError = "Exceeds $poolName balance (${
                        CurrencyFormatter.formatRupees(sourceCurrent, current.currency)
                    })."
                )
            }
            return null
        }

        val destBalance = TransactionBalanceCalculator.minorToRupees(destWallet.balanceMinor)
        return SavingsTransferSummary(
            amountRupees = amount,
            fromLabel = sourceGoal?.name ?: "General Savings",
            toLabel = destWallet.name,
            fromCurrentBalanceRupees = sourceCurrent,
            fromProjectedBalanceRupees = sourceCurrent - amount,
            toCurrentBalanceRupees = destBalance,
            toProjectedBalanceRupees = destBalance + amount,
            dateMillis = current.dateMillis,
            description = current.description.trim().takeIf { it.isNotEmpty() }
        )
    }

    fun dismissConfirmation() {
        _uiState.update { it.copy(confirmationSummary = null) }
    }

    fun confirmTransfer(onCompleted: () -> Unit) {
        val current = _uiState.value
        val summary = current.confirmationSummary ?: return
        if (current.isSubmitting) return

        _uiState.update { it.copy(isSubmitting = true, confirmationSummary = null, generalError = null) }

        viewModelScope.launch {
            val result = if (current.mode == SavingsTransferMode.CONTRIBUTION) {
                savingsRepository.contributeToSavings(
                    sourceWalletId = if (current.useGeneralSavingsAsContributionSource) null else current.selectedWalletId,
                    amountRupees = summary.amountRupees,
                    targetScope = current.targetOrSourceScope,
                    goalId = if (current.targetOrSourceScope == SavingsTargetScope.GOAL) current.selectedGoalId else null,
                    dateMillis = current.dateMillis,
                    description = current.description
                )
            } else {
                savingsRepository.withdrawFromSavings(
                    destinationWalletId = if (current.withdrawalMethod == WithdrawalMethod.QUICK_AVAILABLE) {
                        null
                    } else {
                        current.selectedWalletId
                    },
                    amountRupees = summary.amountRupees,
                    sourceScope = current.targetOrSourceScope,
                    goalId = if (current.targetOrSourceScope == SavingsTargetScope.GOAL) current.selectedGoalId else null,
                    dateMillis = current.dateMillis,
                    description = current.description
                )
            }

            when (result) {
                is SavingsActionResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    onCompleted()
                }
                is SavingsActionResult.ValidationError -> {
                    _uiState.update { it.copy(isSubmitting = false, generalError = result.message) }
                }
                SavingsActionResult.NotFound -> {
                    _uiState.update { it.copy(isSubmitting = false, generalError = "Record not found.") }
                }
            }
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
