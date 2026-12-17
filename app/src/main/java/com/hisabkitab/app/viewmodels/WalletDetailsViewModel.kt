package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.WalletDeleteResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface WalletDetailsUiState {
    data object Loading : WalletDetailsUiState
    data object NotFound : WalletDetailsUiState
    data class Ready(
        val wallet: WalletEntity,
        val currency: CurrencyOption,
        val linkedTransactionCount: Int
    ) : WalletDetailsUiState
}

sealed interface WalletDeleteDialogState {
    data object Hidden : WalletDeleteDialogState
    data class Confirm(val walletName: String) : WalletDeleteDialogState
    data class Blocked(val walletName: String, val transactionCount: Int) : WalletDeleteDialogState
}

class WalletDetailsViewModel(
    private val walletId: Long,
    private val financeRepository: FinanceRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<WalletDetailsUiState> = combine(
        financeRepository.observeWalletById(walletId),
        financeRepository.observeTransactionCountForWallet(walletId),
        settingsRepository.userPreferences
    ) { wallet, txCount, prefs ->
        if (wallet == null) {
            WalletDetailsUiState.NotFound
        } else {
            WalletDetailsUiState.Ready(
                wallet = wallet,
                currency = CurrencyOption.fromCode(prefs.currencyCode),
                linkedTransactionCount = txCount
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WalletDetailsUiState.Loading
    )

    private val _deleteDialogState = MutableStateFlow<WalletDeleteDialogState>(WalletDeleteDialogState.Hidden)
    val deleteDialogState: StateFlow<WalletDeleteDialogState> = _deleteDialogState.asStateFlow()

    fun toggleActiveStatus(isActive: Boolean) {
        viewModelScope.launch {
            financeRepository.setWalletActive(walletId, isActive)
        }
    }

    fun requestDelete(walletName: String) {
        _deleteDialogState.value = WalletDeleteDialogState.Confirm(walletName)
    }

    fun dismissDeleteDialog() {
        _deleteDialogState.value = WalletDeleteDialogState.Hidden
    }

    fun confirmDelete(walletName: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            when (val result = financeRepository.deleteWalletSafely(walletId)) {
                WalletDeleteResult.Success -> {
                    _deleteDialogState.value = WalletDeleteDialogState.Hidden
                    onDeleted()
                }
                is WalletDeleteResult.BlockedHasRecords -> {
                    _deleteDialogState.value = WalletDeleteDialogState.Blocked(
                        walletName = walletName,
                        transactionCount = result.transactionCount
                    )
                }
                WalletDeleteResult.NotFound -> {
                    _deleteDialogState.value = WalletDeleteDialogState.Hidden
                    onDeleted()
                }
            }
        }
    }
}
