package com.hisabkitab.app

import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.repositories.WalletSaveResult
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.utilities.BiometricCapabilityChecker
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.viewmodels.AddEditTransactionViewModel
import com.hisabkitab.app.viewmodels.HomeViewModel
import com.hisabkitab.app.viewmodels.TransactionEntryMode
import com.hisabkitab.app.viewmodels.TransactionHistoryViewMode
import com.hisabkitab.app.viewmodels.TransactionsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeSettingsPrefs(
        initial: UserPreferences = UserPreferences()
    ) : SettingsPreferencesSource {
        val flow = MutableStateFlow(initial)
        override val userPreferences: Flow<UserPreferences> = flow
        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit
        override suspend fun setThemePreference(themePreference: ThemePreference) = Unit
        override suspend fun setCurrencyCode(currencyCode: String) = Unit
        override suspend fun setBiometricLockEnabled(enabled: Boolean) = Unit
        override suspend fun setFinancialYearStartMonth(month: Int) = Unit
    }

    private fun fakeBiometricChecker(): BiometricCapabilityChecker =
        object : BiometricCapabilityChecker {
            override fun checkCapability(): BiometricCapabilityStatus =
                BiometricCapabilityStatus.AVAILABLE
        }

    @Test
    fun `add edit transaction viewmodel preselects defaults validates and previews edits`() = runTest {
        val walletDao = FakeWalletDao()
        val txDao = FakeTransactionDao()
        val categoryDao = FakeCategoryDao()
        val financeRepo = FinanceRepository(txDao, walletDao, FakeBudgetDao(), FakeSavingsGoalDao())
        val txRepo = TransactionRepository(txDao, walletDao, categoryDao, FakeTransactionRunner())
        val settingsRepo = SettingsRepository(FakeSettingsPrefs())

        val walletId = (financeRepo.createWallet(
            name = "Cash",
            walletType = WalletType.CASH_IN_HAND,
            openingBalanceMinor = 5000_00L,
            icon = WalletIcon.CASH,
            color = WalletColor.EMERALD
        ) as WalletSaveResult.Success).walletId

        val addVm = AddEditTransactionViewModel(
            editingTransactionId = null,
            initialType = TransactionType.EXPENSE,
            transactionRepository = txRepo,
            financeRepository = financeRepo,
            settingsRepository = settingsRepo
        )
        advanceUntilIdle()

        // Quick Entry preselects default category & wallet
        assertTrue(addVm.uiState.value.isLoaded)
        assertEquals(TransactionEntryMode.QUICK, addVm.uiState.value.entryMode)
        assertEquals(walletId, addVm.uiState.value.selectedWalletId)
        assertEquals(6L, addVm.uiState.value.selectedCategoryId) // Food & Groceries default

        // Switching to Income switches category options and default
        addVm.onTypeSelected(TransactionType.INCOME)
        assertEquals(1L, addVm.uiState.value.selectedCategoryId) // Salary default

        // Decimal/zero rejected
        addVm.onAmountChanged("100.50")
        var saved = false
        addVm.onSaveRequested { saved = true }
        assertFalse(saved)
        assertNotNull(addVm.uiState.value.amountError)

        // Valid whole-rupee Income save
        addVm.onAmountChanged("2000")
        addVm.onSaveRequested { saved = true }
        advanceUntilIdle()
        assertTrue(saved)
        assertEquals(7000_00L, walletDao.getWalletById(walletId)?.balanceMinor)

        // Edit existing transaction triggers preview dialog before committing
        val createdTxId = txDao.snapshot().single().id
        val editVm = AddEditTransactionViewModel(
            editingTransactionId = createdTxId,
            initialType = TransactionType.EXPENSE,
            transactionRepository = txRepo,
            financeRepository = financeRepo,
            settingsRepository = settingsRepo
        )
        advanceUntilIdle()

        assertEquals("2000", editVm.uiState.value.amountText)
        editVm.onAmountChanged("3500")
        var editSaved = false
        editVm.onSaveRequested { editSaved = true }
        advanceUntilIdle()

        assertFalse(editSaved)
        assertNotNull(editVm.uiState.value.editPreview)
        assertEquals(8500L, editVm.uiState.value.editPreview!!.impacts.single().projectedBalanceRupees)

        editVm.confirmEditPreview { editSaved = true }
        advanceUntilIdle()
        assertTrue(editSaved)
        assertNull(editVm.uiState.value.editPreview)
        assertEquals(8500_00L, walletDao.getWalletById(walletId)?.balanceMinor)
    }

    @Test
    fun `transactions viewmodel groups daily totals handles calendar selection and undo timer`() = runTest {
        val walletDao = FakeWalletDao()
        val txDao = FakeTransactionDao()
        val categoryDao = FakeCategoryDao()
        val financeRepo = FinanceRepository(txDao, walletDao, FakeBudgetDao(), FakeSavingsGoalDao())
        val txRepo = TransactionRepository(txDao, walletDao, categoryDao, FakeTransactionRunner())
        val settingsRepo = SettingsRepository(FakeSettingsPrefs())

        val walletId = (financeRepo.createWallet(
            name = "Bank",
            walletType = WalletType.BANK_ACCOUNT,
            openingBalanceMinor = 10000_00L,
            icon = WalletIcon.BANK,
            color = WalletColor.TEAL
        ) as WalletSaveResult.Success).walletId

        val day1 = DateTimeFormatter.startOfDayLocal(
            Calendar.getInstance().apply { set(2026, Calendar.APRIL, 10) }.timeInMillis
        )
        val day2 = DateTimeFormatter.startOfDayLocal(
            Calendar.getInstance().apply { set(2026, Calendar.APRIL, 11) }.timeInMillis
        )
        txRepo.addTransaction(TransactionType.INCOME, 5000L, walletId, 1L, day1, "Bonus")
        txRepo.addTransaction(TransactionType.EXPENSE, 1200L, walletId, 6L, day1, "Lunch")
        txRepo.addTransaction(TransactionType.EXPENSE, 800L, walletId, 8L, day2, "Taxi")

        val vm = TransactionsViewModel(
            transactionRepository = txRepo,
            financeRepository = financeRepo,
            settingsRepository = settingsRepo,
            undoWindowMillis = 8_000L
        )
        val collector = backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.dateGroups.size)
        // Newest date first (day2, then day1)
        val day1Group = vm.uiState.value.dateGroups.first { it.dayStartMillis == day1 }
        assertEquals(5000L, day1Group.dailyIncomeRupees)
        assertEquals(1200L, day1Group.dailyExpenseRupees)

        // Calendar selection
        vm.setViewMode(TransactionHistoryViewMode.CALENDAR)
        vm.selectCalendarDate(day1)
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.selectedDayTransactions.size)
        assertEquals(5000L, vm.uiState.value.selectedDayIncomeRupees)
        assertEquals(1200L, vm.uiState.value.selectedDayExpenseRupees)

        // Delete & Undo before 8s window expires
        val taxiId = vm.uiState.value.dateGroups.first { it.dayStartMillis == day2 }.transactions.single().transaction.id
        vm.deleteTransactionWithUndo(taxiId)
        runCurrent()
        assertNotNull(vm.pendingUndo.value)
        assertEquals(13800_00L, walletDao.getWalletById(walletId)?.balanceMinor)

        vm.undoPendingDelete()
        runCurrent()
        assertNull(vm.pendingUndo.value)
        assertEquals(13000_00L, walletDao.getWalletById(walletId)?.balanceMinor)

        // Delete & let 8s timer expire -> permanently deleted
        vm.deleteTransactionWithUndo(taxiId)
        runCurrent()
        assertNotNull(vm.pendingUndo.value)
        advanceTimeBy(8_100L)
        runCurrent()
        assertNull(vm.pendingUndo.value)
        assertNull(txDao.getTransactionById(taxiId))
        assertEquals(13800_00L, walletDao.getWalletById(walletId)?.balanceMinor)

        collector.cancel()
    }

    @Test
    fun `home viewmodel reflects live total income expenses wallets and recent transactions`() = runTest {
        val walletDao = FakeWalletDao()
        val txDao = FakeTransactionDao()
        val categoryDao = FakeCategoryDao()
        val financeRepo = FinanceRepository(txDao, walletDao, FakeBudgetDao(), FakeSavingsGoalDao())
        val txRepo = TransactionRepository(txDao, walletDao, categoryDao, FakeTransactionRunner())
        val settingsRepo = SettingsRepository(FakeSettingsPrefs())

        val walletId = (financeRepo.createWallet(
            name = "Cash",
            walletType = WalletType.CASH_IN_HAND,
            openingBalanceMinor = 3000_00L,
            icon = WalletIcon.CASH,
            color = WalletColor.EMERALD
        ) as WalletSaveResult.Success).walletId

        txRepo.addTransaction(TransactionType.INCOME, 7000L, walletId, 1L, System.currentTimeMillis(), "Salary")
        txRepo.addTransaction(TransactionType.EXPENSE, 1500L, walletId, 6L, System.currentTimeMillis(), "Groceries")

        val homeVm = HomeViewModel(financeRepo, txRepo, settingsRepo, fakeBiometricChecker())
        val collector = backgroundScope.launch { homeVm.uiState.collect {} }
        advanceUntilIdle()

        val state = homeVm.uiState.value
        assertEquals(8500_00L, state.overview.totalWalletBalanceMinor)
        assertEquals(7000L, state.overview.totalIncomeRupees)
        assertEquals(1500L, state.overview.totalExpenseRupees)
        assertEquals(1, state.wallets.size)
        assertEquals(2, state.recentTransactions.size)

        collector.cancel()
    }
}
