package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletEntity

data class WalletBalanceImpact(
    val walletId: Long,
    val walletName: String,
    val currentBalanceRupees: Long,
    val deltaRupees: Long,
    val projectedBalanceRupees: Long,
    val description: String
)

data class EditTransactionPreview(
    val originalType: TransactionType,
    val originalAmountRupees: Long,
    val originalWalletName: String,
    val updatedType: TransactionType,
    val updatedAmountRupees: Long,
    val updatedWalletName: String,
    val walletChanged: Boolean,
    val impacts: List<WalletBalanceImpact>
) {
    val hasNegativeProjection: Boolean
        get() = impacts.any { it.projectedBalanceRupees < 0L }
}

object TransactionBalanceCalculator {

    fun signedEffectRupees(type: TransactionType, amountRupees: Long): Long {
        require(amountRupees > 0L) { "Transaction amount must be positive." }
        return when (type) {
            TransactionType.INCOME -> amountRupees
            TransactionType.EXPENSE -> -amountRupees
            else -> throw IllegalArgumentException("Unsupported transaction type for Module 2: $type")
        }
    }

    fun reversalEffectRupees(type: TransactionType, amountRupees: Long): Long =
        -signedEffectRupees(type, amountRupees)

    fun rupeesToMinorDelta(deltaRupees: Long): Long = deltaRupees * 100L

    fun minorToRupees(balanceMinor: Long): Long = balanceMinor / 100L

    fun computeNewTransactionProjectedBalanceRupees(
        wallet: WalletEntity,
        type: TransactionType,
        amountRupees: Long
    ): Long {
        val currentRupees = minorToRupees(wallet.balanceMinor)
        return currentRupees + signedEffectRupees(type, amountRupees)
    }

    fun computeEditPreview(
        original: TransactionEntity,
        originalWallet: WalletEntity,
        updatedType: TransactionType,
        updatedAmountRupees: Long,
        updatedWallet: WalletEntity
    ): EditTransactionPreview {
        val reversal = reversalEffectRupees(original.type, original.amountRupees)
        val newEffect = signedEffectRupees(updatedType, updatedAmountRupees)

        val impacts = if (originalWallet.id == updatedWallet.id) {
            val netDelta = reversal + newEffect
            val currentRupees = minorToRupees(originalWallet.balanceMinor)
            val projected = currentRupees + netDelta
            val desc = when {
                netDelta < 0L -> "Additional deduction: Rs. ${formatNumber(kotlin.math.abs(netDelta))}"
                netDelta > 0L -> "Net balance increase: Rs. ${formatNumber(netDelta)}"
                else -> "No balance change"
            }
            listOf(
                WalletBalanceImpact(
                    walletId = originalWallet.id,
                    walletName = originalWallet.name,
                    currentBalanceRupees = currentRupees,
                    deltaRupees = netDelta,
                    projectedBalanceRupees = projected,
                    description = desc
                )
            )
        } else {
            val oldCurrent = minorToRupees(originalWallet.balanceMinor)
            val oldProjected = oldCurrent + reversal
            val oldDesc = if (reversal >= 0L) {
                "Reversed deduction: +Rs. ${formatNumber(reversal)}"
            } else {
                "Reversed income: -Rs. ${formatNumber(kotlin.math.abs(reversal))}"
            }

            val newCurrent = minorToRupees(updatedWallet.balanceMinor)
            val newProjected = newCurrent + newEffect
            val newDesc = if (newEffect >= 0L) {
                "Applied income: +Rs. ${formatNumber(newEffect)}"
            } else {
                "Applied deduction: -Rs. ${formatNumber(kotlin.math.abs(newEffect))}"
            }

            listOf(
                WalletBalanceImpact(
                    walletId = originalWallet.id,
                    walletName = originalWallet.name,
                    currentBalanceRupees = oldCurrent,
                    deltaRupees = reversal,
                    projectedBalanceRupees = oldProjected,
                    description = oldDesc
                ),
                WalletBalanceImpact(
                    walletId = updatedWallet.id,
                    walletName = updatedWallet.name,
                    currentBalanceRupees = newCurrent,
                    deltaRupees = newEffect,
                    projectedBalanceRupees = newProjected,
                    description = newDesc
                )
            )
        }

        return EditTransactionPreview(
            originalType = original.type,
            originalAmountRupees = original.amountRupees,
            originalWalletName = originalWallet.name,
            updatedType = updatedType,
            updatedAmountRupees = updatedAmountRupees,
            updatedWalletName = updatedWallet.name,
            walletChanged = originalWallet.id != updatedWallet.id,
            impacts = impacts
        )
    }

    private fun formatNumber(value: Long): String =
        java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(value)
}
