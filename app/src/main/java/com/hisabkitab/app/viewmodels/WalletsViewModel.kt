package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class WalletsUiState(
    val wallets: List<WalletEntity> = emptyList(),
    val totalBalanceMinor: Long = 0L,
    val activeWalletCount: Int = 0,
    val currency: CurrencyOption = CurrencyOption.PKR,
    val isLoading: Boolean = true
)

class WalletsViewModel(
    financeRepository: FinanceRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<WalletsUiState> = combine(
        financeRepository.wallets,
        financeRepository.totalWalletBalanceMinor,
        settingsRepository.userPreferences
    ) { wallets, totalMinor, prefs ->
        WalletsUiState(
            wallets = wallets,
            totalBalanceMinor = totalMinor,
            activeWalletCount = wallets.count { it.isActive },
            currency = CurrencyOption.fromCode(prefs.currencyCode),
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WalletsUiState(isLoading = true)
    )
}
