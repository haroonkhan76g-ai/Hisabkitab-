package com.hisabkitab.app

import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.TransactionDeleteResult
import com.hisabkitab.app.repositories.TransactionFilterCriteria
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.repositories.TransactionSaveResult
import com.hisabkitab.app.repositories.TransactionUndoResult
import com.hisabkitab.app.repositories.WalletSaveResult
import com.hisabkitab.app.utilities.DateTimeFormatter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TransactionRepositoryTest {

    private data class TestHarness(
        val walletDao: FakeWalletDao,
        val txDao: FakeTransactionDao,
        val categoryDao: FakeCategoryDao,
        val financeRepository: FinanceRepository,
        val transactionRepository: TransactionRepository
    )

    private fun createHarness(): TestHarness {
        val walletDao = FakeWalletDao()
        val txDao = FakeTransactionDao()
        val categoryDao = FakeCategoryDao()
        val runner = FakeTransactionRunner()
        val financeRepository = FinanceRepository(
            transactionDao = txDao,
            walletDao = walletDao,
            budgetDao = FakeBudgetDao(),
            savingsGoalDao = FakeSavingsGoalDao()
        )
        val transactionRepository = TransactionRepository(
            transactionDao = txDao,
            walletDao = walletDao,
            categoryDao = categoryDao,
            transactionRunner = runner
        )
        return TestHarness(walletDao, txDao, categoryDao, financeRepository, transactionRepository)
    }

    @Test
    fun `saving income increases wallet balance and total income while opening balance is excluded`() = runTest {
        val h = createHarness()
        val cashWallet = (h.financeRepository.createWallet(
            name = "Cash in Hand",
            walletType = WalletType.CASH_IN_HAND,
            openingBalanceMinor = 5000_00L, // Rs. 5,000 opening balance
            icon = WalletIcon.CASH,
            color = WalletColor.EMERALD
        ) as WalletSaveResult.Success).walletId

        // Before any transaction: total income is 0 despite Rs. 5,000 opening balance
        assertEquals(0L, h.financeRepository.foundationOverview.first().totalIncomeRupees)
        assertEquals(5000_00L, h.walletDao.getWalletById(cashWallet)?.balanceMinor)

        val saveResult = h.transactionRepository.addTransaction(
            type = TransactionType.INCOME,
            amountRupees = 12000L,
            walletId = cashWallet,
            categoryId = 1L, // Salary
            transactionDateMillis = System.currentTimeMillis(),
            description = "Monthly salary advance"
        )
        assertTrue(saveResult is TransactionSaveResult.Success)

        // Balance = 5,000 + 12,000 = 17,000 (1,700,000 minor)
        assertEquals(17000_00L, h.walletDao.getWalletById(cashWallet)?.balanceMinor)
        assertEquals(12000L, h.financeRepository.foundationOverview.first().totalIncomeRupees)
        assertEquals(0L, h.financeRepository.foundationOverview.first().totalExpenseRupees)
    }

    @Test
    fun `saving expense decreases wallet balance and warns before negative balance`() = runTest {
        val h = createHarness()
        val walletId = (h.financeRepository.createWallet(
            name = "JazzCash",
            walletType = WalletType.JAZZCASH,
            openingBalanceMinor = 1000_00L,
            icon = WalletIcon.MOBILE_WALLET,
            color = WalletColor.CRIMSON_ROSE
        ) as WalletSaveResult.Success).walletId

        val normalExpense = h.transactionRepository.addTransaction(
            type = TransactionType.EXPENSE,
            amountRupees = 400L,
            walletId = walletId,
            categoryId = 6L, // Food & Groceries
            transactionDateMillis = System.currentTimeMillis(),
            description = "Groceries"
        )
        assertTrue(normalExpense is TransactionSaveResult.Success)
        assertEquals(600_00L, h.walletDao.getWalletById(walletId)?.balanceMinor)

        // Overdraft blocked without explicit confirmation
        val warningResult = h.transactionRepository.addTransaction(
            type = TransactionType.EXPENSE,
            amountRupees = 900L,
            walletId = walletId,
            categoryId = 7L,
            transactionDateMillis = System.currentTimeMillis(),
            description = "Electricity bill",
            allowNegativeBalance = false
        )
        assertTrue(warningResult is TransactionSaveResult.NegativeBalanceWarning)
        val warning = warningResult as TransactionSaveResult.NegativeBalanceWarning
        assertEquals(600L, warning.currentBalanceRupees)
        assertEquals(-300L, warning.projectedBalanceRupees)
        assertEquals(600_00L, h.walletDao.getWalletById(walletId)?.balanceMinor)

        // Allowed when confirmed
        val confirmedResult = h.transactionRepository.addTransaction(
            type = TransactionType.EXPENSE,
            amountRupees = 900L,
            walletId = walletId,
            categoryId = 7L,
            transactionDateMillis = System.currentTimeMillis(),
            description = "Electricity bill",
            allowNegativeBalance = true
        )
        assertTrue(confirmedResult is TransactionSaveResult.Success)
        assertEquals(-300_00L, h.walletDao.getWalletById(walletId)?.balanceMinor)
    }

    @Test
    fun `editing amount wallet and type updates all affected wallets atomically`() = runTest {
        val h = createHarness()
        val cashId = (h.financeRepository.createWallet(
            name = "Cash",
            walletType = WalletType.CASH_IN_HAND,
            openingBalanceMinor = 10000_00L,
            icon = WalletIcon.CASH,
            color = WalletColor.EMERALD
        ) as WalletSaveResult.Success).walletId
        val bankId = (h.financeRepository.createWallet(
            name = "Bank",
            walletType = WalletType.BANK_ACCOUNT,
            openingBalanceMinor = 20000_00L,
            icon = WalletIcon.BANK,
            color = WalletColor.TEAL
        ) as WalletSaveResult.Success).walletId

        val txId = (h.transactionRepository.addTransaction(
            type = TransactionType.EXPENSE,
            amountRupees = 1000L,
            walletId = cashId,
            categoryId = 6L,
            transactionDateMillis = System.currentTimeMillis(),
            description = "Dinner"
        ) as TransactionSaveResult.Success).transactionId
        assertEquals(9000_00L, h.walletDao.getWalletById(cashId)?.balanceMinor)

        // 1. Edit amount on same wallet: 1000 -> 2500 expense => Cash becomes 7500
        val editAmount = h.transactionRepository.editTransaction(
            transactionId = txId,
            updatedType = TransactionType.EXPENSE,
            updatedAmountRupees = 2500L,
            updatedWalletId = cashId,
            updatedCategoryId = 6L,
            updatedDateMillis = System.currentTimeMillis(),
            updatedDescription = "Dinner updated"
        )
        assertTrue(editAmount is TransactionSaveResult.Success)
        assertEquals(7500_00L, h.walletDao.getWalletById(cashId)?.balanceMinor)

        // 2. Change wallet from Cash -> Bank AND switch EXPENSE (2500) -> INCOME (3000)
        // Cash reverses -2500 => back to 10,000; Bank receives +3000 => 23,000
        val editWalletAndType = h.transactionRepository.editTransaction(
            transactionId = txId,
            updatedType = TransactionType.INCOME,
            updatedAmountRupees = 3000L,
            updatedWalletId = bankId,
            updatedCategoryId = 2L, // Business & Freelance
            updatedDateMillis = System.currentTimeMillis(),
            updatedDescription = "Client refund"
        )
        assertTrue(editWalletAndType is TransactionSaveResult.Success)
        assertEquals(10000_00L, h.walletDao.getWalletById(cashId)?.balanceMinor)
        assertEquals(23000_00L, h.walletDao.getWalletById(bankId)?.balanceMinor)
    }

    @Test
    fun `deleting reverses balance once and undo restores transaction and balance once`() = runTest {
        val h = createHarness()
        val walletId = (h.financeRepository.createWallet(
            name = "Easypaisa",
            walletType = WalletType.EASYPAISA,
            openingBalanceMinor = 5000_00L,
            icon = WalletIcon.MOBILE_WALLET,
            color = WalletColor.MINT_JADE
        ) as WalletSaveResult.Success).walletId

        val txId = (h.transactionRepository.addTransaction(
            type = TransactionType.EXPENSE,
            amountRupees = 1500L,
            walletId = walletId,
            categoryId = 8L,
            transactionDateMillis = System.currentTimeMillis(),
            description = "Fuel"
        ) as TransactionSaveResult.Success).transactionId
        assertEquals(3500_00L, h.walletDao.getWalletById(walletId)?.balanceMinor)

        // Soft delete reverses +1500 -> 5000
        val deleteResult = h.transactionRepository.softDeleteTransaction(txId)
        assertTrue(deleteResult is TransactionDeleteResult.SoftDeleted)
        assertEquals(5000_00L, h.walletDao.getWalletById(walletId)?.balanceMinor)
        assertEquals(0, h.transactionRepository.activeTransactions.first().size)

        // Second delete attempt is idempotent no-op
        assertEquals(
            TransactionDeleteResult.NotFoundOrAlreadyDeleted,
            h.transactionRepository.softDeleteTransaction(txId)
        )
        assertEquals(5000_00L, h.walletDao.getWalletById(walletId)?.balanceMinor)

        // Undo restores transaction and re-applies -1500 -> 3500
        val undoResult = h.transactionRepository.undoDeleteTransaction(txId)
        assertTrue(undoResult is TransactionUndoResult.Restored)
        assertEquals(3500_00L, h.walletDao.getWalletById(walletId)?.balanceMinor)
        assertEquals(1, h.transactionRepository.activeTransactions.first().size)

        // Second undo attempt is no-op
        assertEquals(
            TransactionUndoResult.ExpiredOrNotFound,
            h.transactionRepository.undoDeleteTransaction(txId)
        )
        assertEquals(3500_00L, h.walletDao.getWalletById(walletId)?.balanceMinor)

        // Soft delete again and finalize permanently
        assertTrue(h.transactionRepository.softDeleteTransaction(txId) is TransactionDeleteResult.SoftDeleted)
        assertTrue(h.transactionRepository.finalizeDeleteTransaction(txId))
        assertEquals(5000_00L, h.walletDao.getWalletById(walletId)?.balanceMinor)
        assertEquals(TransactionUndoResult.ExpiredOrNotFound, h.transactionRepository.undoDeleteTransaction(txId))
    }

    @Test
    fun `rejects zero negative inactive wallet and mismatched category`() = runTest {
        val h = createHarness()
        val inactiveWalletId = (h.financeRepository.createWallet(
            name = "Old Bank",
            walletType = WalletType.BANK_ACCOUNT,
            openingBalanceMinor = 5000_00L,
            icon = WalletIcon.BANK,
            color = WalletColor.TEAL,
            isActive = false
        ) as WalletSaveResult.Success).walletId

        val activeWalletId = (h.financeRepository.createWallet(
            name = "Active Cash",
            walletType = WalletType.CASH_IN_HAND,
            openingBalanceMinor = 5000_00L,
            icon = WalletIcon.CASH,
            color = WalletColor.EMERALD,
            isActive = true
        ) as WalletSaveResult.Success).walletId

        assertTrue(
            h.transactionRepository.addTransaction(
                type = TransactionType.EXPENSE,
                amountRupees = 0L,
                walletId = activeWalletId,
                categoryId = 6L,
                transactionDateMillis = System.currentTimeMillis(),
                description = null
            ) is TransactionSaveResult.ValidationError
        )
        assertTrue(
            h.transactionRepository.addTransaction(
                type = TransactionType.EXPENSE,
                amountRupees = -50L,
                walletId = activeWalletId,
                categoryId = 6L,
                transactionDateMillis = System.currentTimeMillis(),
                description = null
            ) is TransactionSaveResult.ValidationError
        )
        assertTrue(
            h.transactionRepository.addTransaction(
                type = TransactionType.EXPENSE,
                amountRupees = 100L,
                walletId = null,
                categoryId = 6L,
                transactionDateMillis = System.currentTimeMillis(),
                description = null
            ) is TransactionSaveResult.ValidationError
        )
        assertTrue(
            h.transactionRepository.addTransaction(
                type = TransactionType.EXPENSE,
                amountRupees = 100L,
                walletId = inactiveWalletId,
                categoryId = 6L,
                transactionDateMillis = System.currentTimeMillis(),
                description = null
            ) is TransactionSaveResult.ValidationError
        )
        assertTrue(
            h.transactionRepository.addTransaction(
                type = TransactionType.EXPENSE,
                amountRupees = 100L,
                walletId = activeWalletId,
                categoryId = 1L, // Income category ("Salary") with EXPENSE type!
                transactionDateMillis = System.currentTimeMillis(),
                description = null
            ) is TransactionSaveResult.ValidationError
        )
    }

    @Test
    fun `database filtering supports search type wallet category and date range accurately`() = runTest {
        val h = createHarness()
        val cashId = (h.financeRepository.createWallet(
            name = "Cash",
            walletType = WalletType.CASH_IN_HAND,
            openingBalanceMinor = 50000_00L,
            icon = WalletIcon.CASH,
            color = WalletColor.EMERALD
        ) as WalletSaveResult.Success).walletId
        val bankId = (h.financeRepository.createWallet(
            name = "Bank",
            walletType = WalletType.BANK_ACCOUNT,
            openingBalanceMinor = 50000_00L,
            icon = WalletIcon.BANK,
            color = WalletColor.TEAL
        ) as WalletSaveResult.Success).walletId

        val day1 = Calendar.getInstance().apply { set(2026, Calendar.MARCH, 5, 10, 0) }.timeInMillis
        val day2 = Calendar.getInstance().apply { set(2026, Calendar.MARCH, 12, 14, 0) }.timeInMillis

        h.transactionRepository.addTransaction(TransactionType.INCOME, 80000L, bankId, 1L, day1, "March salary")
        h.transactionRepository.addTransaction(TransactionType.EXPENSE, 3500L, cashId, 6L, day1, "Vegetables and milk")
        h.transactionRepository.addTransaction(TransactionType.EXPENSE, 5000L, bankId, 7L, day2, "K-Electric power bill")

        // Search description
        val billResults = h.transactionRepository.observeFilteredTransactionsWithWallets(
            TransactionFilterCriteria(searchQuery = "electric")
        ).first()
        assertEquals(1, billResults.size)
        assertEquals(5000L, billResults.single().transaction.amountRupees)

        // Filter by wallet + type
        val bankExpenses = h.transactionRepository.observeFilteredTransactionsWithWallets(
            TransactionFilterCriteria(type = TransactionType.EXPENSE, walletId = bankId)
        ).first()
        assertEquals(1, bankExpenses.size)
        assertEquals(7L, bankExpenses.single().transaction.categoryId)

        // Filter by date range (day1 only)
        val day1Start = DateTimeFormatter.startOfDayLocal(day1)
        val day1End = DateTimeFormatter.endOfDayLocal(day1)
        val day1Items = h.transactionRepository.observeFilteredTransactionsWithWallets(
            TransactionFilterCriteria(startDateMillis = day1Start, endDateMillis = day1End)
        ).first()
        assertEquals(2, day1Items.size)
    }
}
