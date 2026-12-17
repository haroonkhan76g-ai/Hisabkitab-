package com.hisabkitab.app

import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.utilities.TransactionBalanceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionBalanceCalculatorTest {

    private fun wallet(id: Long, name: String, balanceRupees: Long) = WalletEntity(
        id = id,
        name = name,
        openingBalanceMinor = balanceRupees * 100L,
        balanceMinor = balanceRupees * 100L
    )

    @Test
    fun `signed and reversal effects match income and expense semantics`() {
        assertEquals(2500L, TransactionBalanceCalculator.signedEffectRupees(TransactionType.INCOME, 2500L))
        assertEquals(-2500L, TransactionBalanceCalculator.signedEffectRupees(TransactionType.EXPENSE, 2500L))
        assertEquals(-2500L, TransactionBalanceCalculator.reversalEffectRupees(TransactionType.INCOME, 2500L))
        assertEquals(2500L, TransactionBalanceCalculator.reversalEffectRupees(TransactionType.EXPENSE, 2500L))
    }

    @Test
    fun `edit preview on same wallet calculates net delta and negative projection`() {
        // Wallet currently has Rs. 1,000 after a Rs. 500 expense (originally 1,500)
        val cash = wallet(1L, "Cash in Hand", 1000L)
        val original = TransactionEntity(
            id = 10L,
            type = TransactionType.EXPENSE,
            amountRupees = 500L,
            walletId = 1L,
            categoryId = 6L,
            categoryName = "Food & Groceries",
            transactionDateMillis = 1_700_000_000_000L
        )

        val preview = TransactionBalanceCalculator.computeEditPreview(
            original = original,
            originalWallet = cash,
            updatedType = TransactionType.EXPENSE,
            updatedAmountRupees = 2000L,
            updatedWallet = cash
        )

        assertFalse(preview.walletChanged)
        assertEquals(1, preview.impacts.size)
        val impact = preview.impacts.single()
        assertEquals(-1500L, impact.deltaRupees)
        assertEquals(-500L, impact.projectedBalanceRupees)
        assertTrue(preview.hasNegativeProjection)
    }

    @Test
    fun `edit preview across different wallets updates both source and target wallets`() {
        val cash = wallet(1L, "Cash", 4000L)
        val bank = wallet(2L, "Bank", 10000L)
        val original = TransactionEntity(
            id = 11L,
            type = TransactionType.INCOME,
            amountRupees = 1500L,
            walletId = 1L,
            categoryId = 1L,
            categoryName = "Salary",
            transactionDateMillis = 1_700_000_000_000L
        )

        val preview = TransactionBalanceCalculator.computeEditPreview(
            original = original,
            originalWallet = cash,
            updatedType = TransactionType.EXPENSE,
            updatedAmountRupees = 2000L,
            updatedWallet = bank
        )

        assertTrue(preview.walletChanged)
        assertEquals(2, preview.impacts.size)
        assertEquals(2500L, preview.impacts[0].projectedBalanceRupees)
        assertEquals(8000L, preview.impacts[1].projectedBalanceRupees)
        assertFalse(preview.hasNegativeProjection)
    }
}
