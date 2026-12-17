package com.hisabkitab.app

import com.hisabkitab.app.models.PocketMoneyActivityType
import com.hisabkitab.app.models.PocketMoneyAllocationMode
import com.hisabkitab.app.models.PocketMoneyCalculationMethod
import com.hisabkitab.app.models.PocketMoneySubWalletIcon
import com.hisabkitab.app.models.PocketMoneyTargetScope
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.ReportSection
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.CompositeIncomeAllocationCoordinator
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.PocketMoneyActionResult
import com.hisabkitab.app.repositories.PocketMoneyEndpoint
import com.hisabkitab.app.repositories.PocketMoneyIncomeOutcome
import com.hisabkitab.app.repositories.PocketMoneyRepository
import com.hisabkitab.app.repositories.PocketMoneyReturnTarget
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.SubWalletActionResult
import com.hisabkitab.app.repositories.SubWalletDeleteDisposition
import com.hisabkitab.app.repositories.SubWalletDeleteResult
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.repositories.TransactionSaveResult
import com.hisabkitab.app.repositories.WalletDeleteResult
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.utilities.BiometricCapabilityChecker
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.PocketMoneyStrings
import com.hisabkitab.app.utilities.ReportFilterState
import com.hisabkitab.app.utilities.ReportsAnalyticsCalculator
import com.hisabkitab.app.utilities.RoomPocketMoneyLedgerProvider
import com.hisabkitab.app.viewmodels.AddEditTransactionViewModel
import com.hisabkitab.app.viewmodels.PocketMoneyActionMode
import com.hisabkitab.app.viewmodels.PocketMoneyActionViewModel
import com.hisabkitab.app.viewmodels.PocketMoneyDashboardViewModel
import com.hisabkitab.app.viewmodels.PocketMoneyHistoryViewModel
import com.hisabkitab.app.viewmodels.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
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

@OptIn(ExperimentalCoroutinesApi::class)
class PocketMoneyRepositoryAndViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedNow = 1_710_000_000_000L

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeSettingsPrefs : SettingsPreferencesSource {
        private val flow = MutableStateFlow(UserPreferences(currencyCode = "PKR"))
        override val userPreferences: Flow<UserPreferences> = flow
        override suspend fun setOnboardingCompleted(completed: Boolean) {
            flow.value = flow.value.copy(hasCompletedOnboarding = completed)
        }
        override suspend fun setThemePreference(themePreference: ThemePreference) {
            flow.value = flow.value.copy(themePreference = themePreference)
        }
        override suspend fun setCurrencyCode(currencyCode: String) {
            flow.value = flow.value.copy(currencyCode = currencyCode)
        }
        override suspend fun setBiometricLockEnabled(enabled: Boolean) {
            flow.value = flow.value.copy(biometricLockEnabled = enabled)
        }
        override suspend fun setFinancialYearStartMonth(month: Int) {
            flow.value = flow.value.copy(financialYearStartMonth = month)
        }
    }

    private class FakeBiometricChecker : BiometricCapabilityChecker {
        override fun checkCapability(): BiometricCapabilityStatus = BiometricCapabilityStatus.AVAILABLE
    }

    private data class Harness(
        val walletDao: FakeWalletDao,
        val txDao: FakeTransactionDao,
        val categoryDao: FakeCategoryDao,
        val pmDao: FakePocketMoneyDao,
        val pmRepo: PocketMoneyRepository,
        val savingsRepo: SavingsRepository,
        val txRepo: TransactionRepository,
        val financeRepo: FinanceRepository,
        val settingsRepo: SettingsRepository
    )

    private fun createHarness(): Harness {
        val wallets = listOf(
            WalletEntity(1L, "Cash in Hand", WalletType.CASH_IN_HAND, 2_000_000L, 2_000_000L, WalletIcon.CASH, WalletColor.EMERALD),
            WalletEntity(2L, "Meezan Bank", WalletType.BANK_ACCOUNT, 5_000_000L, 5_000_000L, WalletIcon.BANK, WalletColor.TEAL),
            WalletEntity(3L, "Savings Wallet", WalletType.SAVINGS_WALLET, 1_000_000L, 1_000_000L, WalletIcon.SAVINGS, WalletColor.CHAMPAGNE_GOLD)
        )
        val walletDao = FakeWalletDao(wallets)
        val txDao = FakeTransactionDao()
        val categoryDao = FakeCategoryDao()
        val goalDao = FakeSavingsGoalDao()
        val savingsDao = FakeSavingsDao()
        val budgetDao = FakeBudgetDao()
        val pmDao = FakePocketMoneyDao()
        val runner = FakeTransactionRunner()

        val savingsRepo = SavingsRepository(
            savingsGoalDao = goalDao,
            savingsDao = savingsDao,
            walletDao = walletDao,
            transactionRunner = runner
        ).apply {
            attachTransactionLookup { id -> txDao.getTransactionById(id) }
        }

        val pmRepo = PocketMoneyRepository(
            pocketMoneyDao = pmDao,
            walletDao = walletDao,
            categoryDao = categoryDao,
            transactionRunner = runner,
            clock = { fixedNow }
        ).apply {
            attachTransactionLookup { id -> txDao.getTransactionById(id) }
        }

        val coordinator = CompositeIncomeAllocationCoordinator(listOf(savingsRepo, pmRepo))
        val txRepo = TransactionRepository(
            transactionDao = txDao,
            walletDao = walletDao,
            categoryDao = categoryDao,
            transactionRunner = runner,
            allocationCoordinator = coordinator
        )
        val financeRepo = FinanceRepository(
            transactionDao = txDao,
            walletDao = walletDao,
            budgetDao = budgetDao,
            savingsGoalDao = goalDao,
            savingsDao = savingsDao,
            pocketMoneyDao = pmDao
        )
        val settingsRepo = SettingsRepository(FakeSettingsPrefs())
        return Harness(walletDao, txDao, categoryDao, pmDao, pmRepo, savingsRepo, txRepo, financeRepo, settingsRepo)
    }

    @Test
    fun `manual allocation updates balances preserves total net balance and excludes from income`() = runTest {
        val h = createHarness()
        h.pmRepo.ensureInitialized()

        val beforeOverview = h.financeRepo.foundationOverview.first()
        assertEquals(80_000_00L, beforeOverview.totalNetBalanceMinor)

        val preview = h.pmRepo.buildAllocationPreview(
            sourceWalletId = 1L,
            amountRupees = 5_000L,
            targetScope = PocketMoneyTargetScope.MAIN,
            targetSubWalletId = null,
            dateMillis = fixedNow,
            description = "Weekly allowance"
        ).getOrThrow()
        assertEquals(20_000L, preview.fromBeforeRupees)
        assertEquals(15_000L, preview.fromAfterRupees)
        assertEquals(0L, preview.toBeforeRupees)
        assertEquals(5_000L, preview.toAfterRupees)

        val result = h.pmRepo.allocateFromAvailableWallet(
            sourceWalletId = 1L,
            amountRupees = 5_000L,
            targetScope = PocketMoneyTargetScope.MAIN,
            dateMillis = fixedNow,
            description = "Weekly allowance"
        )
        assertTrue(result is PocketMoneyActionResult.Success)

        val overview = h.financeRepo.foundationOverview.first()
        assertEquals(15_000_00L, h.walletDao.getWalletById(1L)!!.balanceMinor)
        assertEquals(5_000L, overview.pocketMoneyBalanceRupees)
        assertEquals(0L, overview.totalIncomeRupees)
        assertEquals(80_000_00L, overview.totalNetBalanceMinor)
    }

    @Test
    fun `income linked automatic and confirmation allocation and reversal on edit and delete`() = runTest {
        val h = createHarness()
        h.pmRepo.ensureInitialized()

        // 1. Automatic percentage allocation (10% of 10,000 = 1,000)
        h.pmRepo.updateAutoAllocationSettings(
            autoAllocationEnabled = true,
            allocationMode = PocketMoneyAllocationMode.AUTOMATIC,
            calculationMethod = PocketMoneyCalculationMethod.PERCENTAGE,
            fixedAmountRupees = 500L,
            percentage = 10,
            defaultTargetScope = PocketMoneyTargetScope.MAIN,
            defaultSubWalletId = null
        )

        val saveIncome = h.txRepo.addTransaction(
            type = TransactionType.INCOME,
            amountRupees = 10_000L,
            walletId = 1L,
            categoryId = 1L,
            transactionDateMillis = fixedNow,
            description = "Bonus"
        ) as TransactionSaveResult.Success

        val autoOutcome = h.pmRepo.evaluateIncomeAllocation(saveIncome.transactionId)
        assertTrue(autoOutcome is PocketMoneyIncomeOutcome.Allocated)
        assertEquals(1_000L, (autoOutcome as PocketMoneyIncomeOutcome.Allocated).amountRupees)
        assertEquals(1_000L, h.pmDao.getAccount()!!.mainBalanceRupees)
        assertEquals(29_000_00L, h.walletDao.getWalletById(1L)!!.balanceMinor)

        // Reducing income from 10,000 -> 4,000 should reverse excess (1,000 - 400 = 600)
        h.txRepo.editTransaction(
            transactionId = saveIncome.transactionId,
            updatedType = TransactionType.INCOME,
            updatedAmountRupees = 4_000L,
            updatedWalletId = 1L,
            updatedCategoryId = 1L,
            updatedDateMillis = fixedNow,
            updatedDescription = "Corrected Bonus"
        )
        assertEquals(400L, h.pmDao.getAccount()!!.mainBalanceRupees)

        // Soft-deleting income reverses remaining 400
        h.txRepo.softDeleteTransaction(saveIncome.transactionId)
        assertEquals(0L, h.pmDao.getAccount()!!.mainBalanceRupees)
        assertEquals(20_000_00L, h.walletDao.getWalletById(1L)!!.balanceMinor)

        // 2. Confirmation mode
        h.pmRepo.updateAutoAllocationSettings(
            autoAllocationEnabled = true,
            allocationMode = PocketMoneyAllocationMode.CONFIRMATION,
            calculationMethod = PocketMoneyCalculationMethod.FIXED_AMOUNT,
            fixedAmountRupees = 1_500L,
            percentage = 10,
            defaultTargetScope = PocketMoneyTargetScope.SUB_WALLET,
            defaultSubWalletId = 2L // Food
        )
        val saveIncome2 = h.txRepo.addTransaction(
            type = TransactionType.INCOME,
            amountRupees = 8_000L,
            walletId = 1L,
            categoryId = 1L,
            transactionDateMillis = fixedNow,
            description = "Freelance"
        ) as TransactionSaveResult.Success

        val confirmOutcome = h.pmRepo.evaluateIncomeAllocation(saveIncome2.transactionId)
        assertTrue(confirmOutcome is PocketMoneyIncomeOutcome.NeedsConfirmation)
        val suggestion = (confirmOutcome as PocketMoneyIncomeOutcome.NeedsConfirmation).suggestion
        assertEquals(1_500L, suggestion.suggestedAmountRupees)
        assertEquals(2L, suggestion.subWalletId)

        val confirmed = h.pmRepo.confirmIncomeAllocation(suggestion)
        assertTrue(confirmed is PocketMoneyIncomeOutcome.Allocated)
        assertEquals(1_500L, h.pmDao.getSubWalletById(2L)!!.balanceRupees)
    }

    @Test
    fun `default and custom subwallets support create edit deactivate and safe deletion`() = runTest {
        val h = createHarness()
        h.pmRepo.ensureInitialized()

        val defaults = h.pmDao.getAllSubWalletsOnce()
        assertEquals(5, defaults.size)
        assertEquals(listOf("Daily Spending", "Food", "Shopping", "Transport", "Personal Use"), defaults.map { it.name })

        // Reserved or duplicate name rejected
        assertTrue(h.pmRepo.createSubWallet("Main Pocket Money", PocketMoneySubWalletIcon.STAR, WalletColor.EMERALD) is SubWalletActionResult.ValidationError)
        assertTrue(h.pmRepo.createSubWallet("Food", PocketMoneySubWalletIcon.FOOD, WalletColor.TEAL) is SubWalletActionResult.ValidationError)

        // Create custom & edit
        val created = h.pmRepo.createSubWallet("Gadgets", PocketMoneySubWalletIcon.STAR, WalletColor.CRIMSON_ROSE) as SubWalletActionResult.Success
        val updated = h.pmRepo.updateSubWallet(created.subWalletId, "Tech Gear", PocketMoneySubWalletIcon.BOOK, WalletColor.SLATE_NAVY, true)
        assertTrue(updated is SubWalletActionResult.Success)
        assertEquals("Tech Gear", h.pmDao.getSubWalletById(created.subWalletId)!!.name)

        // Allocate Rs. 2,000 directly to custom sub-wallet
        h.pmRepo.allocateFromAvailableWallet(1L, 2_000L, PocketMoneyTargetScope.SUB_WALLET, created.subWalletId, fixedNow)

        // Deactivate prevents new transfers into it
        h.pmRepo.setSubWalletActive(created.subWalletId, false)
        assertFalse(h.pmDao.getSubWalletById(created.subWalletId)!!.isActive)

        // Safe delete blocked if non-zero with BlockIfNonZero
        val blocked = h.pmRepo.deleteSubWalletSafely(created.subWalletId, SubWalletDeleteDisposition.BlockIfNonZero)
        assertTrue(blocked is SubWalletDeleteResult.BlockedHasBalance)

        // Safe delete with TransferToMain succeeds & preserves historical activity row
        val deleted = h.pmRepo.deleteSubWalletSafely(created.subWalletId, SubWalletDeleteDisposition.TransferToMain)
        assertTrue(deleted is SubWalletDeleteResult.Deleted)
        assertNull(h.pmDao.getSubWalletById(created.subWalletId))
        assertEquals(2_000L, h.pmDao.getAccount()!!.mainBalanceRupees)
        val activities = h.pmDao.getAllActivitiesOnce()
        assertTrue(activities.any { it.targetSubWalletName == "Tech Gear" && it.activityType == PocketMoneyActivityType.ALLOCATION })
        assertTrue(activities.any { it.subWalletName == "Tech Gear" && it.activityType == PocketMoneyActivityType.RETURN_SUB_TO_MAIN })
    }

    @Test
    fun `internal transfers validate endpoints prevent overdraft and guard concurrent execution`() = runTest {
        val h = createHarness()
        h.pmRepo.ensureInitialized()
        h.pmRepo.allocateFromAvailableWallet(1L, 3_000L, PocketMoneyTargetScope.MAIN, dateMillis = fixedNow)

        // Same-wallet rejection
        assertTrue(
            h.pmRepo.transferBetweenPocketMoneyWallets(
                PocketMoneyEndpoint.Main,
                PocketMoneyEndpoint.Main,
                500L,
                fixedNow
            ) is PocketMoneyActionResult.ValidationError
        )

        // Overdraft rejection
        assertTrue(
            h.pmRepo.transferBetweenPocketMoneyWallets(
                PocketMoneyEndpoint.Main,
                PocketMoneyEndpoint.SubWallet(1L),
                5_000L,
                fixedNow
            ) is PocketMoneyActionResult.ValidationError
        )

        // Concurrent/duplicate submission guard: 3 simultaneous transfers of 1,500 from Main (only 3,000 available)
        val results = listOf(
            async { h.pmRepo.transferBetweenPocketMoneyWallets(PocketMoneyEndpoint.Main, PocketMoneyEndpoint.SubWallet(1L), 1_500L, fixedNow) },
            async { h.pmRepo.transferBetweenPocketMoneyWallets(PocketMoneyEndpoint.Main, PocketMoneyEndpoint.SubWallet(2L), 1_500L, fixedNow) },
            async { h.pmRepo.transferBetweenPocketMoneyWallets(PocketMoneyEndpoint.Main, PocketMoneyEndpoint.SubWallet(3L), 1_500L, fixedNow) }
        ).awaitAll()

        assertEquals(2, results.count { it is PocketMoneyActionResult.Success })
        assertEquals(1, results.count { it is PocketMoneyActionResult.ValidationError })
        assertEquals(0L, h.pmDao.getAccount()!!.mainBalanceRupees)

        // Sub -> Sub and Sub -> Main
        assertTrue(
            h.pmRepo.transferBetweenPocketMoneyWallets(
                PocketMoneyEndpoint.SubWallet(1L),
                PocketMoneyEndpoint.SubWallet(2L),
                500L,
                fixedNow
            ) is PocketMoneyActionResult.Success
        )
        assertTrue(
            h.pmRepo.transferBetweenPocketMoneyWallets(
                PocketMoneyEndpoint.SubWallet(2L),
                PocketMoneyEndpoint.Main,
                400L,
                fixedNow
            ) is PocketMoneyActionResult.Success
        )
        assertEquals(1_000L, h.pmDao.getSubWalletById(1L)!!.balanceRupees)
        assertEquals(1_600L, h.pmDao.getSubWalletById(2L)!!.balanceRupees)
        assertEquals(400L, h.pmDao.getAccount()!!.mainBalanceRupees)
    }

    @Test
    fun `spending prevents overdraft keeps bank wallets untouched and counts once in overview and reports`() = runTest {
        val h = createHarness()
        h.pmRepo.ensureInitialized()
        h.pmRepo.allocateFromAvailableWallet(1L, 4_000L, PocketMoneyTargetScope.MAIN, dateMillis = fixedNow)
        h.pmRepo.transferBetweenPocketMoneyWallets(PocketMoneyEndpoint.Main, PocketMoneyEndpoint.SubWallet(2L), 1_500L, fixedNow)

        val cashBeforeSpend = h.walletDao.getWalletById(1L)!!.balanceMinor
        assertEquals(16_000_00L, cashBeforeSpend)

        // Overdraft blocked
        assertTrue(
            h.pmRepo.recordSpending(PocketMoneyEndpoint.SubWallet(2L), 2_000L, 6L, fixedNow) is PocketMoneyActionResult.ValidationError
        )
        // Negative/zero amount rejected
        assertTrue(
            h.pmRepo.recordSpending(PocketMoneyEndpoint.SubWallet(2L), 0L, 6L, fixedNow) is PocketMoneyActionResult.ValidationError
        )

        // Spend Rs. 600 from Food (id=2) and Rs. 500 from Main
        assertTrue(h.pmRepo.recordSpending(PocketMoneyEndpoint.SubWallet(2L), 600L, 6L, fixedNow, "Lunch") is PocketMoneyActionResult.Success)
        assertTrue(h.pmRepo.recordSpending(PocketMoneyEndpoint.Main, 500L, 8L, fixedNow, "Bus") is PocketMoneyActionResult.Success)

        assertEquals(cashBeforeSpend, h.walletDao.getWalletById(1L)!!.balanceMinor)
        assertEquals(2_000L, h.pmDao.getAccount()!!.mainBalanceRupees)
        assertEquals(900L, h.pmDao.getSubWalletById(2L)!!.balanceRupees)

        val overview = h.financeRepo.foundationOverview.first()
        assertEquals(1_100L, overview.totalExpenseRupees)
        assertEquals(2_900L, overview.pocketMoneyBalanceRupees)
        assertEquals(78_900_00L, overview.totalNetBalanceMinor) // 80,000 - 1,100 spent

        // Module 5 Reports integration check (single expense count, no double-count on allocation)
        val provider = RoomPocketMoneyLedgerProvider(h.txDao, h.walletDao, h.pmDao)
        val snapshot = provider.getPocketMoneySnapshotOnce()
        assertTrue(snapshot.includeSpendingInGlobalExpenses)
        assertEquals(4_000L, snapshot.totalAllocatedRupees)
        assertEquals(1_100L, snapshot.totalSpentRupees)

        val bundle = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(periodType = ReportPeriodType.MONTHLY, referenceMillis = fixedNow),
            financialYearStartMonth = 7,
            transactions = h.txDao.getAllActiveTransactionsOnce(),
            wallets = h.walletDao.getAllWalletsOnce(),
            savingsGoals = emptyList(),
            savingsSettings = SavingsSettingsEntity(),
            savingsActivities = emptyList(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = snapshot
        )
        assertEquals(1_100L, bundle.overview.expenseComparison.currentRupees)
        assertEquals(0L, bundle.overview.incomeComparison.currentRupees)
        assertEquals(2_900L, bundle.pocketMoneyReport.remainingBalanceRupees)
        assertEquals(4_000L, bundle.pocketMoneyReport.periodAllocatedRupees)
        assertEquals(1_100L, bundle.pocketMoneyReport.periodSpentRupees)

        // Wallet deletion is blocked because Cash in Hand has Pocket Money activity history
        val delWallet = h.financeRepo.deleteWalletSafely(1L)
        assertTrue(delWallet is WalletDeleteResult.BlockedHasRecords)
    }

    @Test
    fun `return unused pocket money and safe edit delete activity preserve balance integrity`() = runTest {
        val h = createHarness()
        h.pmRepo.ensureInitialized()
        h.pmRepo.allocateFromAvailableWallet(2L, 5_000L, PocketMoneyTargetScope.MAIN, dateMillis = fixedNow)
        h.pmRepo.transferBetweenPocketMoneyWallets(PocketMoneyEndpoint.Main, PocketMoneyEndpoint.SubWallet(1L), 2_000L, fixedNow)

        val spendRes = h.pmRepo.recordSpending(PocketMoneyEndpoint.SubWallet(1L), 500L, 6L, fixedNow, "Snack") as PocketMoneyActionResult.Success
        val spendId = spendRes.activityId!!
        // Edit spending 500 -> 800
        assertTrue(h.pmRepo.editActivity(spendId, 800L, 6L, fixedNow, "Dinner") is PocketMoneyActionResult.Success)
        assertEquals(1_200L, h.pmDao.getSubWalletById(1L)!!.balanceRupees)

        // Editing spending to 2,500 would cause sub-wallet negative -> rejected atomically
        assertTrue(h.pmRepo.editActivity(spendId, 2_500L, 6L, fixedNow, "Too much") is PocketMoneyActionResult.ValidationError)
        assertEquals(1_200L, h.pmDao.getSubWalletById(1L)!!.balanceRupees)

        // Return 200 Sub -> Main, 1,000 Sub -> Available(2), 1,500 Main -> Available(2)
        assertTrue(h.pmRepo.returnUnusedPocketMoney(PocketMoneyEndpoint.SubWallet(1L), PocketMoneyReturnTarget.MainPocketMoney, 200L, fixedNow) is PocketMoneyActionResult.Success)
        assertTrue(h.pmRepo.returnUnusedPocketMoney(PocketMoneyEndpoint.SubWallet(1L), PocketMoneyReturnTarget.AvailableWallet(2L), 1_000L, fixedNow) is PocketMoneyActionResult.Success)
        assertTrue(h.pmRepo.returnUnusedPocketMoney(PocketMoneyEndpoint.Main, PocketMoneyReturnTarget.AvailableWallet(2L), 1_500L, fixedNow) is PocketMoneyActionResult.Success)

        assertEquals(0L, h.pmDao.getSubWalletById(1L)!!.balanceRupees)
        assertEquals(1_700L, h.pmDao.getAccount()!!.mainBalanceRupees)
        assertEquals(47_500_00L, h.walletDao.getWalletById(2L)!!.balanceMinor)

        // Safe delete of spending restores +800 back to SubWallet(1)
        assertTrue(h.pmRepo.deleteActivitySafely(spendId) is PocketMoneyActionResult.Success)
        assertEquals(800L, h.pmDao.getSubWalletById(1L)!!.balanceRupees)

        // Overview must still have 0 income & 0 expense
        val overview = h.financeRepo.foundationOverview.first()
        assertEquals(0L, overview.totalIncomeRupees)
        assertEquals(0L, overview.totalExpenseRupees)
        assertEquals(80_000_00L, overview.totalNetBalanceMinor)
    }

    @Test
    fun `viewmodels history filtering urdu rtl localization and settings integration work cleanly`() = runTest {
        val h = createHarness()
        val dashVm = PocketMoneyDashboardViewModel(h.pmRepo, h.settingsRepo)
        val dashJob = backgroundScope.launch { dashVm.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(ReportLanguage.ENGLISH, dashVm.uiState.value.language)
        dashVm.setLanguage(ReportLanguage.URDU)
        advanceUntilIdle()
        assertEquals(ReportLanguage.URDU, dashVm.uiState.value.language)
        assertEquals("پاکٹ منی", PocketMoneyStrings.forLanguage(dashVm.uiState.value.language).title)

        // Action ViewModel flow
        val allocVm = PocketMoneyActionViewModel(PocketMoneyActionMode.ALLOCATE, null, h.pmRepo, h.settingsRepo)
        val allocJob = backgroundScope.launch { allocVm.uiState.collect {} }
        advanceUntilIdle()
        allocVm.onAvailableWalletSelected(1L)
        allocVm.onAmountChanged("2000")
        allocVm.requestConfirmationPreview()
        advanceUntilIdle()
        assertNotNull(allocVm.uiState.value.preview)
        var done = false
        allocVm.confirmPreviewAction { done = true }
        advanceUntilIdle()
        assertTrue(done)

        // History ViewModel filtering
        val historyVm = PocketMoneyHistoryViewModel(h.pmRepo, h.settingsRepo)
        val historyJob = backgroundScope.launch { historyVm.uiState.collect {} }
        advanceUntilIdle()
        assertEquals(1, historyVm.uiState.value.activities.size)
        historyVm.onSearchQueryChanged("nonexistent")
        advanceUntilIdle()
        assertEquals(0, historyVm.uiState.value.activities.size)
        historyVm.clearAllFilters()
        advanceUntilIdle()
        assertEquals(1, historyVm.uiState.value.activities.size)

        // SettingsViewModel + AddEditTransactionViewModel income confirmation flow
        val settingsVm = SettingsViewModel(h.settingsRepo, FakeBiometricChecker(), h.savingsRepo, h.pmRepo)
        val settingsJob = backgroundScope.launch { settingsVm.uiState.collect {} }
        advanceUntilIdle()
        settingsVm.updatePocketMoneyAllocationSettings(
            autoAllocationEnabled = true,
            allocationMode = PocketMoneyAllocationMode.CONFIRMATION,
            calculationMethod = PocketMoneyCalculationMethod.FIXED_AMOUNT,
            fixedAmountRupees = 500L,
            percentage = 5,
            defaultTargetScope = PocketMoneyTargetScope.MAIN,
            defaultSubWalletId = null
        )
        advanceUntilIdle()
        assertTrue(settingsVm.uiState.value.pocketMoneySettings.autoAllocationEnabled)

        val txEditorVm = AddEditTransactionViewModel(
            editingTransactionId = null,
            initialType = TransactionType.INCOME,
            transactionRepository = h.txRepo,
            financeRepository = h.financeRepo,
            settingsRepository = h.settingsRepo,
            savingsRepository = h.savingsRepo,
            budgetRepository = null,
            pocketMoneyRepository = h.pmRepo
        )
        val txJob = backgroundScope.launch { txEditorVm.uiState.collect {} }
        advanceUntilIdle()
        txEditorVm.onWalletSelected(1L)
        txEditorVm.onCategorySelected(1L)
        txEditorVm.onAmountChanged("6000")
        txEditorVm.onSaveRequested {}
        advanceUntilIdle()
        assertNotNull(txEditorVm.uiState.value.pendingPocketMoneySuggestion)
        var completed = false
        txEditorVm.confirmPendingPocketMoneyAllocation { completed = true }
        advanceUntilIdle()
        assertTrue(completed)
        assertEquals(2_500L, h.pmDao.getAccount()!!.mainBalanceRupees)

        dashJob.cancel()
        allocJob.cancel()
        historyJob.cancel()
        settingsJob.cancel()
        txJob.cancel()
    }
}
