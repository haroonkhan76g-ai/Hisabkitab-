package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.WalletSaveResult
import com.hisabkitab.app.utilities.AmountParseResult
import com.hisabkitab.app.utilities.CurrencyFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WalletEditorUiState(
    val editingWalletId: Long? = null,
    val name: String = "",
    val walletType: WalletType = WalletType.CASH_IN_HAND,
    val openingBalanceText: String = "0",
    val icon: WalletIcon = WalletType.CASH_IN_HAND.defaultIcon,
    val color: WalletColor = WalletType.CASH_IN_HAND.defaultColor,
    val isActive: Boolean = true,
    val currency: CurrencyOption = CurrencyOption.PKR,
    val nameError: String? = null,
    val openingBalanceError: String? = null,
    val generalError: String? = null,
    val isSaving: Boolean = false,
    val isLoaded: Boolean = false,
    val notFound: Boolean = false
)

class WalletEditorViewModel(
    private val editingWalletId: Long?,
    private val financeRepository: FinanceRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        WalletEditorUiState(editingWalletId = editingWalletId)
    )
    val uiState: StateFlow<WalletEditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = settingsRepository.userPreferences.first()
            val currency = CurrencyOption.fromCode(prefs.currencyCode)
            if (editingWalletId != null) {
                val existing = financeRepository.observeWalletById(editingWalletId).first()
                if (existing == null) {
                    _uiState.update {
                        it.copy(
                            currency = currency,
                            isLoaded = true,
                            notFound = true
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            editingWalletId = existing.id,
                            name = existing.name,
                            walletType = existing.walletType,
                            openingBalanceText = CurrencyFormatter.formatMinorUnitsForInput(
                                existing.openingBalanceMinor
                            ),
                            icon = existing.icon,
                            color = existing.color,
                            isActive = existing.isActive,
                            currency = currency,
                            isLoaded = true
                        )
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        currency = currency,
                        isLoaded = true
                    )
                }
            }
        }
    }

    fun onNameChanged(value: String) {
        _uiState.update {
            it.copy(
                name = value,
                nameError = null,
                generalError = null
            )
        }
    }

    fun onWalletTypeSelected(type: WalletType) {
        _uiState.update { current ->
            val shouldSuggestName = current.editingWalletId == null &&
                (current.name.isBlank() || WalletType.entries.any { it.displayName == current.name })
            val updatedName = if (shouldSuggestName && type != WalletType.CUSTOM_WALLET) {
                type.displayName
            } else if (shouldSuggestName && type == WalletType.CUSTOM_WALLET) {
                ""
            } else {
                current.name
            }
            current.copy(
                walletType = type,
                name = updatedName,
                icon = type.defaultIcon,
                color = type.defaultColor,
                nameError = null,
                generalError = null
            )
        }
    }

    fun onOpeningBalanceChanged(value: String) {
        _uiState.update {
            it.copy(
                openingBalanceText = value,
                openingBalanceError = null,
                generalError = null
            )
        }
    }

    fun onIconSelected(icon: WalletIcon) {
        _uiState.update { it.copy(icon = icon) }
    }

    fun onColorSelected(color: WalletColor) {
        _uiState.update { it.copy(color = color) }
    }

    fun onActiveChanged(isActive: Boolean) {
        _uiState.update { it.copy(isActive = isActive) }
    }

    fun saveWallet(onSuccess: (Long) -> Unit) {
        val current = _uiState.value
        if (current.isSaving) return

        val trimmedName = current.name.trim()
        val nameError = when {
            trimmedName.isEmpty() -> "Please enter a wallet name."
            trimmedName.length > 40 -> "Wallet name must be 40 characters or fewer."
            else -> null
        }

        val amountResult = CurrencyFormatter.parseMajorToMinorUnits(current.openingBalanceText)
        val amountError = (amountResult as? AmountParseResult.Invalid)?.message

        if (nameError != null || amountError != null) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    openingBalanceError = amountError
                )
            }
            return
        }

        val openingMinor = (amountResult as AmountParseResult.Valid).minorUnits

        _uiState.update { it.copy(isSaving = true, generalError = null) }

        viewModelScope.launch {
            val result = if (current.editingWalletId == null) {
                financeRepository.createWallet(
                    name = trimmedName,
                    walletType = current.walletType,
                    openingBalanceMinor = openingMinor,
                    icon = current.icon,
                    color = current.color,
                    isActive = current.isActive
                )
            } else {
                financeRepository.updateWallet(
                    walletId = current.editingWalletId,
                    name = trimmedName,
                    walletType = current.walletType,
                    openingBalanceMinor = openingMinor,
                    icon = current.icon,
                    color = current.color,
                    isActive = current.isActive
                )
            }

            when (result) {
                is WalletSaveResult.Success -> {
                    _uiState.update { it.copy(isSaving = false) }
                    onSuccess(result.walletId)
                }
                is WalletSaveResult.ValidationError -> {
                    _uiState.update {
                        it.copy(isSaving = false, generalError = result.message)
                    }
                }
                is WalletSaveResult.DuplicateIdError -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            generalError = "A wallet with ID #${result.walletId} already exists."
                        )
                    }
                }
                WalletSaveResult.NotFound -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            generalError = "Wallet could not be found."
                        )
                    }
                }
            }
        }
    }
}
