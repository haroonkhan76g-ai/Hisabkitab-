package com.hisabkitab.app

import com.hisabkitab.app.models.BudgetAlertLogEntity
import com.hisabkitab.app.models.BudgetAlertThreshold
import com.hisabkitab.app.models.BudgetIcon
import com.hisabkitab.app.models.BudgetOverlapMode
import com.hisabkitab.app.models.BudgetPeriodType
import com.hisabkitab.app.models.BudgetRolloverMode
import com.hisabkitab.app.models.BudgetStatus
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.SavingsTargetScope
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.BudgetActionResult
import com.hisabkitab.app.repositories.BudgetRepository
import com.hisabkitab.app.repositories.BudgetSaveResult
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.utilities.BudgetAlertDispatcher
import com.hisabkitab.app.utilities.BudgetCalculator
import com.hisabkitab.app.viewmodels.AddEditBudgetViewModel
import com.hisabkitab.app.viewmodels.AddEditTransactionViewModel
import com.hisabkitab.app.viewmodels.BudgetDetailsViewModel
import com.hisabkitab.app.viewmodels.BudgetListViewModel
import com.hisabkitab.app.viewmodels.BudgetSettingsViewModel
import com.hisabkitab.app.viewmodels.BudgetStatusFilter
import com.hisabkitab.app.viewmodels.BudgetTypeFilter
import com.hisabkitab.app.viewmodels.BudgetsDashboardViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetRepositoryAndViewModelTest {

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
        initial: UserPreferences = UserPreferences(currencyCode = "PKR", financialYearStartMonth = 1)
    ) : SettingsPreferencesSource {
        private val flow = MutableStateFlow(initial)
        override val userPreferences: Flow<UserPreferences> = flow
        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit
        override suspend fun setThemePreference(themePreference: ThemePreference) = Unit
        override suspend fun setCurrencyCode(currencyCode: String) {
            flow.value = flow.value.copy(currencyCode = currencyCode)
        }
        override suspend fun setBiometricLockEnabled(enabled: Boolean) = Unit
        override suspend fun setFinancialYearStartMonth(month: Int) {
            flow.value = flow.value.copy(financialYearStartMonth = month.coerceIn(1, 12))
        }
    }

    private class RecordingAlertDispatcher : BudgetAlertDispatcher {
        val dispatched = mutableListOf<BudgetAlertLogEntity>()
        override fun dispatchBudgetAlerts(alerts: List<BudgetAlertLogEntity>) {
            dispatched.addAll(alerts)
        }
    }

    private data class Harness(
        val walletDao: FakeWalletDao,
        val txDao: FakeTransactionDao,
        val categoryDao: FakeCategoryDao,
        val budgetDao: FakeBudgetDao,
        val savingsGoalDao: FakeSavingsGoalDao,
        val savingsDao: FakeSavingsDao,
        val settingsPrefs: FakeSettingsPrefs,
        val settingsRepo: SettingsRepository,
        val financeRepo: FinanceRepository,
        val savingsRepo: SavingsRepository,
        val budgetRepo: BudgetRepository,
        val txRepo: TransactionRepository,
        val dispatcher: RecordingAlertDispatcher,
        val setClock: (Long) -> Unit
    )

    private fun createHarness(initialMillis: Long): Harness {
        var nowMillis = initialMillis
        val cashWallet = WalletEntity(
            id = 1L,
            name = "Cash",
            walletType = WalletType.CASH_IN_HAND,
            openingBalanceMinor = 50_000_00L,
            balanceMinor = 50_000_00L,
            icon = WalletIcon.CASH,
            color = WalletColor.EMERALD
        )
        val bankWallet = WalletEntity(
            id = 2L,
            name = "Meezan Bank",
            walletType = WalletType.BANK_ACCOUNT,
            openingBalanceMinor = 100_000_00L,
            balanceMinor = 100_000_00L,
            icon = WalletIcon.BANK,
            color = WalletColor.TEAL
        )
        val savingsWallet = WalletEntity(
            id = 3L,
            name = "Savings",
            walletType = WalletType.SAVINGS_WALLET,
            openingBalanceMinor = 25_000_00L,
            balanceMinor = 25_000_00L,
            icon = WalletIcon.SAVINGS,
            color = WalletColor.CHAMPAGNE_GOLD
        )

        val walletDao = FakeWalletDao(listOf(cashWallet, bankWallet, savingsWallet))
        val txDao = FakeTransactionDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val savingsGoalDao = FakeSavingsGoalDao()
        val savingsDao = FakeSavingsDao()
        val runner = FakeTransactionRunner()
        val settingsPrefs = FakeSettingsPrefs()
        val settingsRepo = SettingsRepository(settingsPrefs)
        val dispatcher = RecordingAlertDispatcher()

        val savingsRepo = SavingsRepository(savingsGoalDao, savingsDao, walletDao, runner)
        val financeRepo = FinanceRepository(txDao, walletDao, budgetDao, savingsGoalDao, savingsDao)
        val budgetRepo = BudgetRepository(
            budgetDao = budgetDao,
            transactionDao = txDao,
            walletDao = walletDao,
            categoryDao = categoryDao,
            settingsRepository = settingsRepo,
            transactionRunner = runner,
            alertDispatcher = dispatcher,
            clock = { nowMillis }
        )
        val txRepo = TransactionRepository(
            transactionDao = txDao,
            walletDao = walletDao,
            categoryDao = categoryDao,
            transactionRunner = runner,
            allocationCoordinator = savingsRepo,
            budgetAlertCoordinator = budgetRepo
        )

        return Harness(
            walletDao, txDao, categoryDao, budgetDao, savingsGoalDao, savingsDao,
            settingsPrefs, settingsRepo, financeRepo, savingsRepo, budgetRepo, txRepo, dispatcher,
            setClock = { nowMillis = it }
        )
    }

    private fun localMillis(year: Int, monthOneBased: Int, day: Int, hour: Int = 12): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, monthOneBased - 1, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `overall budget creation allows one active overall budget and rejects duplicate`() = runTest {
        val h = createHarness(localMillis(2026, 3, 10))
        val first = h.budgetRepo.createBudget(
            name = "Monthly Overall",
            budgetType = BudgetType.OVERALL,
            amountRupees = 30_000L,
            periodType = BudgetPeriodType.MONTHLY,
            startDateMillis = localMillis(2026, 3, 1)
        )
        assertTrue(first is BudgetSaveResult.Success)

        val duplicate = h.budgetRepo.createBudget(
            name = "Second Overall",
            budgetType = BudgetType.OVERALL,
            amountRupees = 15_000L,
            periodType = BudgetPeriodType.MONTHLY,
            startDateMillis = localMillis(2026, 3, 1)
        )
        assertTrue(duplicate is BudgetSaveResult.ValidationError)
    }

    @Test
    fun `category and custom budgets validate required categories`() = runTest {
        val h = createHarness(localMillis(2026, 3, 10))
        val invalid = h.budgetRepo.createBudget(
            name = "Empty Category Budget",
            budgetType = BudgetType.CATEGORY,
            amountRupees = 5_000L,
            periodType = BudgetPeriodType.MONTHLY,
            startDateMillis = localMillis(2026, 3, 1),
            categoryIds = emptySet()
        )
        assertTrue(invalid is BudgetSaveResult.ValidationError)

        val validCustom = h.budgetRepo.createBudget(
            name = "Eid Shopping & Dining",
            budgetType = BudgetType.CUSTOM,
            amountRupees = 12_000L,
            periodType = BudgetPeriodType.MONTHLY,
            startDateMillis = localMillis(2026, 3, 1),
            categoryIds = setOf(11L, 13L),
            icon = BudgetIcon.SHOPPING,
            color = WalletColor.CHAMPAGNE_GOLD,
            description = "Seasonal budget"
        )
        assertTrue(validCustom is BudgetSaveResult.Success)
    }

    @Test
    fun `daily weekly monthly yearly FY and custom date range periods isolate spending cleanly`() = runTest {
        val march5 = localMillis(2026, 3, 5)
        val march6 = localMillis(2026, 3, 6)
        val march15 = localMillis(2026, 3, 15)
        val aug10 = localMillis(2025, 8, 10)
        val h = createHarness(march5)
        h.settingsRepo.setFinancialYearStartMonth(7) // July-June Financial Year

        val dailyId = (h.budgetRepo.createBudget(
            name = "Daily Food",
            budgetType = BudgetType.CATEGORY,
            amountRupees = 1_000L,
            periodType = BudgetPeriodType.DAILY,
            startDateMillis = march5,
            categoryIds = setOf(6L)
        ) as BudgetSaveResult.Success).budgetId

        val weeklyId = (h.budgetRepo.createBudget(
            name = "Weekly Transport",
            budgetType = BudgetType.CATEGORY,
            amountRupees = 3_000L,
            periodType = BudgetPeriodType.WEEKLY,
            startDateMillis = march5,
            categoryIds = setOf(8L)
        ) as BudgetSaveResult.Success).budgetId

        val yearlyFyId = (h.budgetRepo.createBudget(
            name = "FY Bills",
            budgetType = BudgetType.CATEGORY,
            amountRupees = 100_000L,
            periodType = BudgetPeriodType.YEARLY,
            startDateMillis = aug10,
            categoryIds = setOf(7L),
            useFinancialYearForYearly = true
        ) as BudgetSaveResult.Success).budgetId

        val customRangeId = (h.budgetRepo.createBudget(
            name = "Trip March 1-10",
            budgetType = BudgetType.CUSTOM,
            amountRupees = 20_000L,
            periodType = BudgetPeriodType.CUSTOM_RANGE,
            startDateMillis = localMillis(2026, 3, 1),
            endDateMillis = localMillis(2026, 3, 10),
            categoryIds = setOf(13L)
        ) as BudgetSaveResult.Success).budgetId

        h.txRepo.addTransaction(TransactionType.EXPENSE, 400L, 1L, 6L, march5, "Lunch")
        h.txRepo.addTransaction(TransactionType.EXPENSE, 600L, 1L, 6L, march6, "Next day food")
        h.txRepo.addTransaction(TransactionType.EXPENSE, 1_200L, 1L, 8L, march6, "Fuel")
        h.txRepo.addTransaction(TransactionType.EXPENSE, 15_000L, 2L, 7L, aug10, "Aug 2025 Utility (same FY Jul25-Jun26)")
        h.txRepo.addTransaction(TransactionType.EXPENSE, 5_000L, 1L, 13L, march6, "Trip dinner")
        h.txRepo.addTransaction(TransactionType.EXPENSE, 4_000L, 1L, 13L, march15, "After trip")

        val dash = h.budgetRepo.dashboardData.first()
        val dailySnap = dash.allSnapshots.first { it.budget.id == dailyId }
        val weeklySnap = dash.allSnapshots.first { it.budget.id == weeklyId }
        val fySnap = dash.allSnapshots.first { it.budget.id == yearlyFyId }
        val customSnap = dash.allSnapshots.first { it.budget.id == customRangeId }

        assertEquals(400L, dailySnap.spentRupees)
        assertEquals(1_200L, weeklySnap.spentRupees)
        assertEquals(15_000L, fySnap.spentRupees)
        assertEquals(5_000L, customSnap.spentRupees)

        // Advance past custom range end -> custom range auto-completes on reconcile
        h.setClock(march15)
        h.budgetRepo.reconcilePeriodsAndEvaluateAlerts(march15)
        val completedBudget = h.budgetRepo.getBudgetById(customRangeId)!!
        assertEquals(BudgetStatus.COMPLETED, completedBudget.status)
    }

    @Test
    fun `rollover unused carry forward overspending carry forward and reset work accurately without altering wallet balances`() = runTest {
        val jan10 = localMillis(2026, 1, 10)
        val feb10 = localMillis(2026, 2, 10)
        val h = createHarness(jan10)
        val initialWalletTotal = h.walletDao.snapshot().sumOf { it.balanceMinor }

        // 1. Unused carry-forward: 10,000 - 7,000 = +3,000 -> Feb limit 13,000
        val carryUnusedId = (h.budgetRepo.createBudget(
            name = "Food Carry",
            budgetType = BudgetType.CATEGORY,
            amountRupees = 10_000L,
            periodType = BudgetPeriodType.MONTHLY,
            startDateMillis = localMillis(2026, 1, 1),
            categoryIds = setOf(6L),
            rolloverMode = BudgetRolloverMode.CARRY_FORWARD
        ) as BudgetSaveResult.Success).budgetId

        // 2. Overspent carry-forward: 10,000 - 12,000 = -2,000 -> Feb limit 8,000
        val carryOverspentId = (h.budgetRepo.createBudget(
            name = "Shopping Carry",
            budgetType = BudgetType.CATEGORY,
            amountRupees = 10_000L,
            periodType = BudgetPeriodType.MONTHLY,
            startDateMillis = localMillis(2026, 1, 1),
            categoryIds = setOf(11L),
            rolloverMode = BudgetRolloverMode.CARRY_FORWARD
        ) as BudgetSaveResult.Success).budgetId

        // 3. Reset mode: 10,000 - 4,000 -> Feb limit stays 10,000
        val resetId = (h.budgetRepo.createBudget(
            name = "Transport Reset",
            budgetType = BudgetType.CATEGORY,
            amountRupees = 10_000L,
            periodType = BudgetPeriodType.MONTHLY,
            startDateMillis = localMillis(2026, 1, 1),
            categoryIds = setOf(8L),
            rolloverMode = BudgetRolloverMode.RESET
        ) as BudgetSaveResult.Success).budgetId

        h.txRepo.addTransaction(TransactionType.EXPENSE, 7_000L, 1L, 6L, jan10, "Jan Groceries")
        h.txRepo.addTransaction(TransactionType.EXPENSE, 12_000L, 2L, 11L, jan10, "Jan Clothes")
        h.txRepo.addTransaction(TransactionType.EXPENSE, 4_000L, 1L, 8L, jan10, "Jan Fuel")

        // Move clock to Feb 10 and reconcile
        h.setClock(feb10)
        h.budgetRepo.reconcilePeriodsAndEvaluateAlerts(feb10)

        val dash = h.budgetRepo.dashboardData.first()
        val foodFeb = dash.allSnapshots.first { it.budget.id == carryUnusedId }
        val shopFeb = dash.allSnapshots.first { it.budget.id == carryOverspentId }
        val transFeb = dash.allSnapshots.first { it.budget.id == resetId }

        assertEquals(3_000L, foodFeb.carriedForwardRupees)
        assertEquals(13_000L, foodFeb.effectiveLimitRupees)
        assertEquals(0L, foodFeb.spentRupees)

        assertEquals(-2_000L, shopFeb.carriedForwardRupees)
        assertEquals(8_000L, shopFeb.effectiveLimitRupees)

        assertEquals(0L, transFeb.carriedForwardRupees)
        assertEquals(10_000L, transFeb.effectiveLimitRupees)

        // Check no income transactions created and wallet balances only reflect the 3 real expenses
        val incomeCount = h.txDao.snapshot().count { it.type == TransactionType.INCOME }
        assertEquals(0, incomeCount)
        val expectedWalletTotal = initialWalletTotal - (7_000L + 12_000L + 4_000L) * 100L
        assertEquals(expectedWalletTotal, h.walletDao.snapshot().sumOf { it.balanceMinor })

        // Edit Food limit in Feb to 15,000 -> Jan closed period remains 10,000 effective & 7,000 spent!
        h.budgetRepo.updateBudget(
            budgetId = carryUnusedId,
            name = "Food Carry",
            budgetType = BudgetType.CATEGORY,
            amountRupees = 15_000L,
            periodType = BudgetPeriodType.MONTHLY,
            startDateMillis = localMillis(2026, 1, 1),
            categoryIds = setOf(6L),
            rolloverMode = BudgetRolloverMode.CARRY_FORWARD
        )
        val janPeriod = h.budgetDao.getPeriodsForBudgetOnce(carryUnusedId)
            .first { it.periodKey == "MONTHLY:2026-01" }
        assertTrue(janPeriod.isClosed)
        assertEquals(10_000L, janPeriod.baseBudgetRupees)
        assertEquals(7_000L, janPeriod.closedSpentRupees)
    }

    @Test
    fun `excluded wallets income savings activities and deleted expenses are omitted and edits update reactively`() = runTest {
        val now = localMillis(2026, 4, 10)
        val h = createHarness(now)

        val budgetId = (h.budgetRepo.createBudget(
            name = "Cash Only Living",
            budgetType = BudgetType.OVERALL,
            amountRupees = 20_000L,
            periodType = BudgetPeriodType.MONTHLY,
            startDateMillis = localMillis(2026, 4, 1),
            excludedWalletIds = setOf(2L, 3L) // Exclude Bank and Savings wallets
        ) as BudgetSaveResult.Success).budgetId

        // Included expense on Cash wallet (wallet 1)
        val tx1 = (h.txRepo.addTransaction(TransactionType.EXPENSE, 5_000L, 1L, 6L, now, "Cash groceries") as com.hisabkitab.app.repositories.TransactionSaveResult.Success).transactionId
        // Excluded expense on Bank wallet (wallet 2)
        h.txRepo.addTransaction(TransactionType.EXPENSE, 8_000L, 2L, 7L, now, "Bank bill")
        // Income on Cash wallet (never counts as expense)
        h.txRepo.addTransaction(TransactionType.INCOME, 15_000L, 1L, 1L, now, "Bonus")
        // Savings contribution (never counts as expense)
        h.savingsRepo.contributeToSavings(
            sourceWalletId = 1L,
            amountRupees = 3_000L,
            targetScope = SavingsTargetScope.GENERAL,
            goalId = null,
            dateMillis = now,
            description = "Monthly savings"
        )

        var snap = h.budgetRepo.dashboardData.first().allSnapshots.first { it.budget.id == budgetId }
        assertEquals(5_000L, snap.spentRupees)

        // Edit Cash expense to 7,500
        h.txRepo.editTransaction(tx1, TransactionType.EXPENSE, 7_500L, 1L, 6L, now, "Cash groceries updated")
        snap = h.budgetRepo.dashboardData.first().allSnapshots.first { it.budget.id == budgetId }
        assertEquals(7_500L, snap.spentRupees)

        // Soft-delete -> drops to 0, Undo -> returns to 7,500
        h.txRepo.softDeleteTransaction(tx1)
        snap = h.budgetRepo.dashboardData.first().allSnapshots.first { it.budget.id == budgetId }
        assertEquals(0L, snap.spentRupees)

        h.txRepo.undoDeleteTransaction(tx1)
        snap = h.budgetRepo.dashboardData.first().allSnapshots.first { it.budget.id == budgetId }
        assertEquals(7_500L, snap.spentRupees)
    }

    @Test
    fun `custom budget overlap modes and single-selected reassignment prevent double counting in totals`() = runTest {
        val now = localMillis(2026, 5, 12)
        val h = createHarness(now)

        // Custom A & B both cover Dining (category 13)
        val customAId = (h.budgetRepo.createBudget(
            name = "Weekend Outings",
            budgetType = BudgetType.CUSTOM,
            amountRupees = 10_000L,
            periodType = BudgetPeriodType.MONTHLY,
            startDateMillis = localMillis(2026, 5, 1),
            categoryIds = setOf(13L),
            overlapMode = BudgetOverlapMode.COUNT_EVERY_MATCHING
        ) as BudgetSaveResult.Success).budgetId

        val customBId = (h.budgetRepo.createBudget(
            name = "Family Dining",
            budgetType = BudgetType.CUSTOM,
            amountRupees = 8_000L,
            periodType = BudgetPeriodType.MONTHLY,
            startDateMillis = localMillis(2026, 5, 1),
            categoryIds = setOf(13L, 6L),
            overlapMode = BudgetOverlapMode.COUNT_EVERY_MATCHING
        ) as BudgetSaveResult.Success).budgetId

        val diningTxId = (h.txRepo.addTransaction(TransactionType.EXPENSE, 2_500L, 1L, 13L, now, "Dinner") as com.hisabkitab.app.repositories.TransactionSaveResult.Success).transactionId

        // Mode 1: COUNT_EVERY_MATCHING -> counts in BOTH custom budgets, yet dashboard totalSpent deduplicates to 2,500!
        var dash = h.budgetRepo.dashboardData.first()
        assertEquals(2_500L, dash.allSnapshots.first { it.budget.id == customAId }.spentRupees)
        assertEquals(2_500L, dash.allSnapshots.first { it.budget.id == customBId }.spentRupees)
        assertEquals(2_500L, dash.summary.totalSpentRupees)

        // Mode 2: Switch both to COUNT_SINGLE_SELECTED -> counts in priority A only, then reassign to B!
        h.budgetRepo.updateBudget(
            customAId, "Weekend Outings", BudgetType.CUSTOM, 10_000L,
            BudgetPeriodType.MONTHLY, localMillis(2026, 5, 1), categoryIds = setOf(13L),
            overlapMode = BudgetOverlapMode.COUNT_SINGLE_SELECTED
        )
        h.budgetRepo.updateBudget(
            customBId, "Family Dining", BudgetType.CUSTOM, 8_000L,
            BudgetPeriodType.MONTHLY, localMillis(2026, 5, 1), categoryIds = setOf(13L, 6L),
            overlapMode = BudgetOverlapMode.COUNT_SINGLE_SELECTED
        )

        dash = h.budgetRepo.dashboardData.first()
        assertEquals(2_500L, dash.allSnapshots.first { it.budget.id == customAId }.spentRupees)
        assertEquals(0L, dash.allSnapshots.first { it.budget.id == customBId }.spentRupees)

        val reassignRes = h.budgetRepo.assignExpenseToCustomBudget(diningTxId, customBId)
        assertTrue(reassignRes is BudgetActionResult.Success)

        dash = h.budgetRepo.dashboardData.first()
        assertEquals(0L, dash.allSnapshots.first { it.budget.id == customAId }.spentRupees)
        assertEquals(2_500L, dash.allSnapshots.first { it.budget.id == customBId }.spentRupees)
        assertEquals(2_500L, dash.summary.totalSpentRupees)
    }

    @Test
    fun `budget alert thresholds trigger once per period dispatch notifications and reset in new period`() = runTest {
        val june5 = localMillis(2026, 6, 5)
        val july5 = localMillis(2026, 7, 5)
        val h = createHarness(june5)

        val budgetId = (h.budgetRepo.createBudget(
            name = "Food Budget",
            budgetType = BudgetType.CATEGORY,
            amountRupees = 10_000L,
            periodType = BudgetPeriodType.MONTHLY,
            startDateMillis = localMillis(2026, 6, 1),
            categoryIds = setOf(6L)
        ) as BudgetSaveResult.Success).budgetId

        // 50% crossed (5,000) -> 50% alert fires once
        h.txRepo.addTransaction(TransactionType.EXPENSE, 5_000L, 1L, 6L, june5, "Shop 1")
        var alerts = h.budgetDao.snapshotAlerts().filter { it.budgetId == budgetId }
        assertEquals(listOf(50), alerts.map { it.thresholdPercent }.sorted())
        assertEquals(1, h.dispatcher.dispatched.size)

        // Add another 1,000 (60%) -> 50% must NOT repeat
        h.txRepo.addTransaction(TransactionType.EXPENSE, 1_000L, 1L, 6L, june5, "Shop 2")
        alerts = h.budgetDao.snapshotAlerts().filter { it.budgetId == budgetId }
        assertEquals(listOf(50), alerts.map { it.thresholdPercent }.sorted())
        assertEquals(1, h.dispatcher.dispatched.size)

        // Jump to 11,500 (115%) -> 75, 90, 100, and 101 (exceeded) fire once each
        h.txRepo.addTransaction(TransactionType.EXPENSE, 5_500L, 1L, 6L, june5, "Shop 3")
        alerts = h.budgetDao.snapshotAlerts().filter { it.budgetId == budgetId }
        assertEquals(listOf(50, 75, 90, 100, BudgetCalculator.EXCEEDED_THRESHOLD_PERCENT), alerts.map { it.thresholdPercent }.sorted())

        // Roll into July -> alerts reset for new period key MONTHLY:2026-07!
        h.setClock(july5)
        h.budgetRepo.reconcilePeriodsAndEvaluateAlerts(july5)
        h.txRepo.addTransaction(TransactionType.EXPENSE, 5_200L, 1L, 6L, july5, "July Shop")
        val julyAlerts = h.budgetDao.snapshotAlerts().filter {
            it.budgetId == budgetId && it.periodKey == "MONTHLY:2026-07"
        }
        assertEquals(listOf(50), julyAlerts.map { it.thresholdPercent })
    }

    @Test
    fun `viewmodels support filtering pause resume safe delete settings customization and non-blocking tx alerts`() = runTest {
        val now = System.currentTimeMillis()
        val h = createHarness(now)

        // Customize alert thresholds to 80% + turn off notifications
        val settingsVm = BudgetSettingsViewModel(h.budgetRepo, h.settingsRepo)
        advanceUntilIdle()
        settingsVm.onNewThresholdInputChanged("80")
        settingsVm.onAddAlertLevel()
        settingsVm.onRemoveAlertLevel(50)
        settingsVm.onNotificationsToggled(false)
        settingsVm.onFinancialYearStartMonthChanged(7)
        settingsVm.saveSettings()
        advanceUntilIdle()

        val savedSettings = h.budgetRepo.getBudgetSettingsOnce()
        val parsedLevels = BudgetAlertThreshold.parseCsv(savedSettings.alertLevelsCsv).map { it.percentage }
        assertTrue(80 in parsedLevels)
        assertFalse(50 in parsedLevels)
        assertFalse(savedSettings.notificationsEnabled)
        assertEquals(7, h.settingsRepo.userPreferences.first().financialYearStartMonth)

        // Create budget via AddEditBudgetViewModel
        val editorVm = AddEditBudgetViewModel(null, BudgetType.CATEGORY, h.budgetRepo, h.settingsRepo)
        advanceUntilIdle()
        editorVm.onNameChanged("Groceries Cap")
        editorVm.onAmountChanged("5000")
        editorVm.onToggleCategory(6L)
        var createdId = -1L
        editorVm.saveBudget { createdId = it }
        advanceUntilIdle()
        assertTrue(createdId > 0L)

        // Add expense of 4,500 (90%) via AddEditTransactionViewModel -> saves & surfaces budgetAlertNotice without blocking!
        val txVm = AddEditTransactionViewModel(
            editingTransactionId = null,
            initialType = TransactionType.EXPENSE,
            transactionRepository = h.txRepo,
            financeRepository = h.financeRepo,
            settingsRepository = h.settingsRepo,
            savingsRepository = h.savingsRepo,
            budgetRepository = h.budgetRepo
        )
        advanceUntilIdle()
        txVm.onWalletSelected(1L)
        txVm.onCategorySelected(6L)
        txVm.onAmountChanged("4500")
        var immediateSaved = false
        txVm.onSaveRequested { immediateSaved = true }
        advanceUntilIdle()
        assertFalse(immediateSaved) // Notice shown first, dismissed cleanly
        assertNotNull(txVm.uiState.value.budgetAlertNotice)
        txVm.dismissBudgetAlertNotice { immediateSaved = true }
        assertTrue(immediateSaved)
        assertNull(txVm.uiState.value.budgetAlertNotice)
        // Notifications were disabled in settings -> dispatcher count stays 0
        assertEquals(0, h.dispatcher.dispatched.size)

        // Dashboard, List, and Details ViewModels
        val dashVm = BudgetsDashboardViewModel(h.budgetRepo, h.settingsRepo)
        val listVm = BudgetListViewModel(h.budgetRepo, h.settingsRepo)
        val detailsVm = BudgetDetailsViewModel(createdId, h.budgetRepo, h.settingsRepo)
        val jobs = listOf(
            backgroundScope.launch { dashVm.uiState.collect {} },
            backgroundScope.launch { listVm.uiState.collect {} },
            backgroundScope.launch { detailsVm.uiState.collect {} }
        )
        advanceUntilIdle()

        assertEquals(1, dashVm.uiState.value.dashboard.activeSnapshots.size)
        assertEquals(1, dashVm.uiState.value.dashboard.approachingSnapshots.size)
        assertEquals(1, detailsVm.uiState.value.details?.includedTransactions?.size)

        // Pause -> filter PAUSED shows it -> Delete safely removes budget while preserving transaction!
        detailsVm.setStatus(BudgetStatus.PAUSED)
        advanceUntilIdle()
        listVm.onStatusFilterSelected(BudgetStatusFilter.PAUSED)
        listVm.onTypeFilterSelected(BudgetTypeFilter.CATEGORY)
        advanceUntilIdle()
        assertEquals(1, listVm.uiState.value.filteredSnapshots.size)

        var deletedNavigated = false
        detailsVm.deleteBudget { deletedNavigated = true }
        advanceUntilIdle()
        assertTrue(deletedNavigated)
        assertNull(h.budgetRepo.getBudgetById(createdId))
        // Transaction still exists safely in Module 2 ledger!
        assertEquals(1, h.txDao.snapshot().count { !it.isDeleted })

        jobs.forEach { it.cancel() }
    }
}
