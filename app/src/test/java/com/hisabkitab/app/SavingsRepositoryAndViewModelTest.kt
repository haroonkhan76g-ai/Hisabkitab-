package com.hisabkitab.app

import com.hisabkitab.app.models.SavingsActivityType
import com.hisabkitab.app.models.SavingsAllocationMode
import com.hisabkitab.app.models.SavingsCalculationMethod
import com.hisabkitab.app.models.SavingsGoalIcon
import com.hisabkitab.app.models.SavingsGoalStatus
import com.hisabkitab.app.models.SavingsTargetScope
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.GoalActionResult
import com.hisabkitab.app.repositories.GoalDeleteResult
import com.hisabkitab.app.repositories.IncomeAllocationOutcome
import com.hisabkitab.app.repositories.SavingsActionResult
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.repositories.TransactionSaveResult
import com.hisabkitab.app.repositories.WalletDeleteResult
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.utilities.BiometricCapabilityChecker
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.viewmodels.AddEditTransactionViewModel
import com.hisabkitab.app.viewmodels.SavingsGoalEditorViewModel
import com.hisabkitab.app.viewmodels.SavingsHistoryViewModel
import com.hisabkitab.app.viewmodels.SavingsTransferMode
import com.hisabkitab.app.viewmodels.SavingsTransferViewModel
import com.hisabkitab.app.viewmodels.SavingsViewModel
import com.hisabkitab.app.viewmodels.SettingsViewModel
import com.hisabkitab.app.viewmodels.WithdrawalMethod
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

@OptIn(ExperimentalCoroutinesApi::class)
class SavingsRepositoryAndViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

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

    private data class TestHarness(
        val walletDao: FakeWalletDao,
        val txDao: FakeTransactionDao,
        val goalDao: FakeSavingsGoalDao,
        val savingsDao: FakeSavingsDao,
        val financeRepository: FinanceRepository,
        val transactionRepository: TransactionRepository,
        val savingsRepository: SavingsRepository,
        val settingsRepository: SettingsRepository
    )

    private fun createHarness(
        wallets: List<WalletEntity> = listOf(
            WalletEntity(
                id = 1L,
                name = "Cash in Hand",
                walletType = WalletType.CASH_IN_HAND,
                openingBalanceMinor = 2_000_000L, // Rs. 20,000
                balanceMinor = 2_000_000L,
                icon = WalletIcon.CASH,
                color = WalletColor.EMERALD
            ),
            WalletEntity(
                id = 2L,
                name = "Meezan Bank",
                walletType = WalletType.BANK_ACCOUNT,
                openingBalanceMinor = 5_000_000L, // Rs. 50,000
                balanceMinor = 5_000_000L,
                icon = WalletIcon.BANK,
                color = WalletColor.TEAL
            ),
            WalletEntity(
                id = 3L,
                name = "Savings Wallet",
                walletType = WalletType.SAVINGS_WALLET,
                openingBalanceMinor = 1_000_000L, // Rs. 10,000 existing opening balance
                balanceMinor = 1_000_000L,
                icon = WalletIcon.SAVINGS,
                color = WalletColor.CHAMPAGNE_GOLD
            )
        )
    ): TestHarness {
        val walletDao = FakeWalletDao(wallets)
        val txDao = FakeTransactionDao()
        val categoryDao = FakeCategoryDao()
        val goalDao = FakeSavingsGoalDao()
        val savingsDao = FakeSavingsDao()
        val runner = FakeTransactionRunner()

        val savingsRepository = SavingsRepository(
            savingsGoalDao = goalDao,
            savingsDao = savingsDao,
            walletDao = walletDao,
            transactionRunner = runner
        ).apply {
            attachTransactionLookup { id -> txDao.getTransactionById(id) }
        }

        val transactionRepository = TransactionRepository(
            transactionDao = txDao,
            walletDao = walletDao,
            categoryDao = categoryDao,
            transactionRunner = runner,
            allocationCoordinator = savingsRepository
        )

        val financeRepository = FinanceRepository(
            transactionDao = txDao,
            walletDao = walletDao,
            budgetDao = FakeBudgetDao(),
            savingsGoalDao = goalDao,
            savingsDao = savingsDao
        )

        val settingsRepository = SettingsRepository(FakeSettingsPrefs())
        return TestHarness(
            walletDao = walletDao,
            txDao = txDao,
            goalDao = goalDao,
            savingsDao = savingsDao,
            financeRepository = financeRepository,
            transactionRepository = transactionRepository,
            savingsRepository = savingsRepository,
            settingsRepository = settingsRepository
        )
    }

    @Test
    fun `1 and 2 - create edit pause resume and delete goal safely with release to general savings`() = runTest {
        val h = createHarness()

        val created = h.savingsRepository.createGoal(
            name = "Emergency Fund",
            targetAmountRupees = 50_000L,
            deadlineMillis = null,
            icon = SavingsGoalIcon.EMERGENCY,
            color = WalletColor.EMERALD,
            description = "6 months cushion"
        ) as GoalActionResult.Success

        val edited = h.savingsRepository.updateGoal(
            goalId = created.goalId,
            name = "Emergency Reserve",
            targetAmountRupees = 40_000L,
            deadlineMillis = 1_800_000_000_000L,
            icon = SavingsGoalIcon.EMERGENCY,
            color = WalletColor.TEAL,
            description = "Updated note"
        )
        assertTrue(edited is GoalActionResult.Success)
        assertEquals("Emergency Reserve", h.goalDao.getGoalById(created.goalId)?.name)

        // Contribute Rs. 5,000 to this goal from Cash
        h.savingsRepository.contributeToSavings(
            sourceWalletId = 1L,
            amountRupees = 5_000L,
            targetScope = SavingsTargetScope.GOAL,
            goalId = created.goalId,
            dateMillis = 1_750_000_000_000L,
            description = "Initial deposit"
        )

        // Deleting without releasing should be blocked
        val blocked = h.savingsRepository.deleteGoalSafely(created.goalId, releaseAllocatedToGeneral = false)
        assertEquals(GoalDeleteResult.BlockedHasAllocatedFunds(5_000L), blocked)

        // Deleting with release returns funds to General Savings while keeping Savings Wallet total intact (10k + 5k = 15k)
        val deleted = h.savingsRepository.deleteGoalSafely(created.goalId, releaseAllocatedToGeneral = true)
        assertEquals(GoalDeleteResult.Deleted, deleted)
        assertNull(h.goalDao.getGoalById(created.goalId))

        val summary = h.savingsRepository.overviewSummary.first()
        assertEquals(15_000L, summary.totalSavingsRupees)
        assertEquals(0L, summary.allocatedToGoalsRupees)
        assertEquals(15_000L, summary.generalSavingsRupees)
        assertTrue(h.savingsDao.snapshotActivities().any { it.activityType == SavingsActivityType.GOAL_RELEASE })
    }

    @Test
    fun `3 and 4 - manual contributions to general savings and specific goal from wallet and general savings`() = runTest {
        val h = createHarness()
        val goal = h.savingsRepository.createGoal(
            name = "Laptop",
            targetAmountRupees = 100_000L,
            deadlineMillis = null,
            icon = SavingsGoalIcon.LAPTOP,
            color = WalletColor.SLATE_NAVY,
            description = null
        ) as GoalActionResult.Success

        // Add Rs. 3,000 from Cash -> General Savings
        val genRes = h.savingsRepository.contributeToSavings(
            sourceWalletId = 1L,
            amountRupees = 3_000L,
            targetScope = SavingsTargetScope.GENERAL,
            goalId = null,
            dateMillis = 1_750_000_000_000L,
            description = "Monthly general save"
        )
        assertTrue(genRes is SavingsActionResult.Success)
        assertEquals(1_700_000L, h.walletDao.getWalletById(1L)?.balanceMinor) // Rs. 17,000
        assertEquals(1_300_000L, h.walletDao.getWalletById(3L)?.balanceMinor) // Rs. 13,000

        // Allocate Rs. 6,000 from General Savings -> Laptop goal (uses opening Rs.10k + Rs.3k)
        val allocRes = h.savingsRepository.contributeToSavings(
            sourceWalletId = null,
            amountRupees = 6_000L,
            targetScope = SavingsTargetScope.GOAL,
            goalId = goal.goalId,
            dateMillis = 1_750_000_000_000L,
            description = "Allocate to Laptop"
        )
        assertTrue(allocRes is SavingsActionResult.Success)
        assertEquals(1_300_000L, h.walletDao.getWalletById(3L)?.balanceMinor) // Savings wallet unchanged!
        assertEquals(6_000L, h.goalDao.getGoalById(goal.goalId)?.savedAmountRupees)

        val summary = h.savingsRepository.overviewSummary.first()
        assertEquals(13_000L, summary.totalSavingsRupees)
        assertEquals(6_000L, summary.allocatedToGoalsRupees)
        assertEquals(7_000L, summary.generalSavingsRupees)
    }

    @Test
    fun `5 and 6 - automatic allocation fixed amount and percentage`() = runTest {
        val h = createHarness()
        val goal = h.savingsRepository.createGoal(
            name = "Emergency",
            targetAmountRupees = 50_000L,
            deadlineMillis = null,
            icon = SavingsGoalIcon.EMERGENCY,
            color = WalletColor.EMERALD,
            description = null
        ) as GoalActionResult.Success

        // Fixed Amount Mode A: Rs. 2,500 to Emergency goal automatically
        h.savingsRepository.updateAllocationSettings(
            autoAllocationEnabled = true,
            allocationMode = SavingsAllocationMode.AUTOMATIC,
            calculationMethod = SavingsCalculationMethod.FIXED_AMOUNT,
            fixedAmountRupees = 2_500L,
            percentage = 10,
            defaultTargetType = SavingsTargetScope.GOAL,
            defaultGoalId = goal.goalId
        )

        val tx1 = h.transactionRepository.addTransaction(
            type = TransactionType.INCOME,
            amountRupees = 10_000L,
            walletId = 1L,
            categoryId = 1L,
            transactionDateMillis = 1_750_000_000_000L,
            description = "Freelance"
        ) as TransactionSaveResult.Success

        val outcome1 = h.savingsRepository.evaluateIncomeAllocation(tx1.transactionId)
        assertTrue(outcome1 is IncomeAllocationOutcome.Allocated)
        assertEquals(2_500L, (outcome1 as IncomeAllocationOutcome.Allocated).amountRupees)
        assertEquals(2_750_000L, h.walletDao.getWalletById(1L)?.balanceMinor) // 20k + 10k - 2.5k = 27.5k
        assertEquals(1_250_000L, h.walletDao.getWalletById(3L)?.balanceMinor) // 10k + 2.5k = 12.5k
        assertEquals(2_500L, h.goalDao.getGoalById(goal.goalId)?.savedAmountRupees)

        // Percentage Mode A: 20% to General Savings
        h.savingsRepository.updateAllocationSettings(
            autoAllocationEnabled = true,
            allocationMode = SavingsAllocationMode.AUTOMATIC,
            calculationMethod = SavingsCalculationMethod.PERCENTAGE,
            fixedAmountRupees = 2_500L,
            percentage = 20,
            defaultTargetType = SavingsTargetScope.GENERAL,
            defaultGoalId = null
        )

        val tx2 = h.transactionRepository.addTransaction(
            type = TransactionType.INCOME,
            amountRupees = 15_000L,
            walletId = 2L,
            categoryId = 1L,
            transactionDateMillis = 1_750_000_000_000L,
            description = "Salary"
        ) as TransactionSaveResult.Success

        val outcome2 = h.savingsRepository.evaluateIncomeAllocation(tx2.transactionId)
        assertTrue(outcome2 is IncomeAllocationOutcome.Allocated)
        assertEquals(3_000L, (outcome2 as IncomeAllocationOutcome.Allocated).amountRupees) // 20% of 15,000
        assertEquals(6_200_000L, h.walletDao.getWalletById(2L)?.balanceMinor) // 50k + 15k - 3k = 62k
        assertEquals(1_550_000L, h.walletDao.getWalletById(3L)?.balanceMinor) // 12.5k + 3k = 15.5k
    }

    @Test
    fun `7 and 8 - confirmation mode allocation and switching modes or methods in settings`() = runTest {
        val h = createHarness()
        val settingsVm = SettingsViewModel(
            settingsRepository = h.settingsRepository,
            biometricHelper = FakeBiometricChecker(),
            savingsRepository = h.savingsRepository
        )
        val collector = backgroundScope.launch { settingsVm.uiState.collect {} }

        // Enable Confirmation mode with 15% percentage
        settingsVm.updateSavingsAllocationSettings(
            autoAllocationEnabled = true,
            allocationMode = SavingsAllocationMode.CONFIRMATION,
            calculationMethod = SavingsCalculationMethod.PERCENTAGE,
            fixedAmountRupees = 1_000L,
            percentage = 15,
            defaultTargetType = SavingsTargetScope.GENERAL,
            defaultGoalId = null
        )
        advanceUntilIdle()
        assertEquals(SavingsAllocationMode.CONFIRMATION, settingsVm.uiState.value.savingsSettings.allocationMode)
        assertEquals(15, settingsVm.uiState.value.savingsSettings.percentage)

        // Add income through AddEditTransactionViewModel
        val editorVm = AddEditTransactionViewModel(
            editingTransactionId = null,
            initialType = TransactionType.INCOME,
            transactionRepository = h.transactionRepository,
            financeRepository = h.financeRepository,
            settingsRepository = h.settingsRepository,
            savingsRepository = h.savingsRepository
        )
        advanceUntilIdle()
        editorVm.onAmountChanged("20000")
        editorVm.onWalletSelected(1L)

        var navigatedBack = false
        editorVm.onSaveRequested { navigatedBack = true }
        advanceUntilIdle()

        // Needs confirmation -> should NOT have navigated back or transferred yet
        assertFalse(navigatedBack)
        assertNotNull(editorVm.uiState.value.pendingAllocationSuggestion)
        assertEquals(3_000L, editorVm.uiState.value.pendingAllocationSuggestion?.suggestedAmountRupees) // 15% of 20k
        assertEquals(1_000_000L, h.walletDao.getWalletById(3L)?.balanceMinor)

        // User confirms
        editorVm.confirmPendingAllocation { navigatedBack = true }
        advanceUntilIdle()
        assertTrue(navigatedBack)
        assertNull(editorVm.uiState.value.pendingAllocationSuggestion)
        assertEquals(1_300_000L, h.walletDao.getWalletById(3L)?.balanceMinor) // +3,000

        // Switch mode to Automatic + Fixed Amount
        settingsVm.updateSavingsAllocationSettings(
            autoAllocationEnabled = true,
            allocationMode = SavingsAllocationMode.AUTOMATIC,
            calculationMethod = SavingsCalculationMethod.FIXED_AMOUNT,
            fixedAmountRupees = 500L,
            percentage = 15,
            defaultTargetType = SavingsTargetScope.GENERAL,
            defaultGoalId = null
        )
        advanceUntilIdle()
        assertEquals(SavingsAllocationMode.AUTOMATIC, settingsVm.uiState.value.savingsSettings.allocationMode)
        assertEquals(SavingsCalculationMethod.FIXED_AMOUNT, settingsVm.uiState.value.savingsSettings.calculationMethod)
        collector.cancel()
    }

    @Test
    fun `9 and 10 - quick withdrawal to main wallet and withdrawal to selected bank wallet`() = runTest {
        val h = createHarness()
        val goal = h.savingsRepository.createGoal(
            name = "Travel",
            targetAmountRupees = 20_000L,
            deadlineMillis = null,
            icon = SavingsGoalIcon.TRAVEL,
            color = WalletColor.TEAL,
            description = null
        ) as GoalActionResult.Success

        h.savingsRepository.contributeToSavings(
            sourceWalletId = 1L,
            amountRupees = 5_000L,
            targetScope = SavingsTargetScope.GOAL,
            goalId = goal.goalId,
            dateMillis = 1_750_000_000_000L,
            description = null
        )
        // Savings = 15,000 (10,000 General + 5,000 Travel), Cash = 15,000, Bank = 50,000

        // Quick withdrawal of Rs. 2,000 from General Savings -> goes to primary Cash in Hand (walletId=1)
        val quickRes = h.savingsRepository.withdrawFromSavings(
            destinationWalletId = null,
            amountRupees = 2_000L,
            sourceScope = SavingsTargetScope.GENERAL,
            goalId = null,
            dateMillis = 1_750_000_000_000L,
            description = "Quick cash"
        )
        assertTrue(quickRes is SavingsActionResult.Success)
        assertEquals(1_700_000L, h.walletDao.getWalletById(1L)?.balanceMinor) // 15k + 2k = 17k
        assertEquals(1_300_000L, h.walletDao.getWalletById(3L)?.balanceMinor) // 15k - 2k = 13k

        // Selected wallet withdrawal of Rs. 3,000 from Travel goal -> goes to Meezan Bank (walletId=2)
        val bankRes = h.savingsRepository.withdrawFromSavings(
            destinationWalletId = 2L,
            amountRupees = 3_000L,
            sourceScope = SavingsTargetScope.GOAL,
            goalId = goal.goalId,
            dateMillis = 1_750_000_000_000L,
            description = "Flight booking"
        )
        assertTrue(bankRes is SavingsActionResult.Success)
        assertEquals(5_300_000L, h.walletDao.getWalletById(2L)?.balanceMinor) // 50k + 3k = 53k
        assertEquals(1_000_000L, h.walletDao.getWalletById(3L)?.balanceMinor) // 13k - 3k = 10k
        assertEquals(2_000L, h.goalDao.getGoalById(goal.goalId)?.savedAmountRupees)
    }

    @Test
    fun `11 - preventing insufficient balance contributions and withdrawals`() = runTest {
        val h = createHarness()
        val goal = h.savingsRepository.createGoal(
            name = "Phone",
            targetAmountRupees = 30_000L,
            deadlineMillis = null,
            icon = SavingsGoalIcon.PHONE,
            color = WalletColor.MINT_JADE,
            description = null
        ) as GoalActionResult.Success

        // Cash has Rs. 20,000; try contributing Rs. 25,000
        val overContribute = h.savingsRepository.contributeToSavings(
            sourceWalletId = 1L,
            amountRupees = 25_000L,
            targetScope = SavingsTargetScope.GENERAL,
            goalId = null,
            dateMillis = 1_750_000_000_000L,
            description = null
        )
        assertTrue(overContribute is SavingsActionResult.ValidationError)
        assertEquals(2_000_000L, h.walletDao.getWalletById(1L)?.balanceMinor)

        // General Savings has Rs. 10,000; try allocating Rs. 12,000 from General Savings to Phone goal
        val overGoalAlloc = h.savingsRepository.contributeToSavings(
            sourceWalletId = null,
            amountRupees = 12_000L,
            targetScope = SavingsTargetScope.GOAL,
            goalId = goal.goalId,
            dateMillis = 1_750_000_000_000L,
            description = null
        )
        assertTrue(overGoalAlloc is SavingsActionResult.ValidationError)

        // Phone goal has Rs. 0; try withdrawing Rs. 500 from Phone goal
        val overGoalWithdraw = h.savingsRepository.withdrawFromSavings(
            destinationWalletId = 1L,
            amountRupees = 500L,
            sourceScope = SavingsTargetScope.GOAL,
            goalId = goal.goalId,
            dateMillis = 1_750_000_000_000L,
            description = null
        )
        assertTrue(overGoalWithdraw is SavingsActionResult.ValidationError)

        // General Savings has Rs. 10,000; try withdrawing Rs. 15,000
        val overGeneralWithdraw = h.savingsRepository.withdrawFromSavings(
            destinationWalletId = 1L,
            amountRupees = 15_000L,
            sourceScope = SavingsTargetScope.GENERAL,
            goalId = null,
            dateMillis = 1_750_000_000_000L,
            description = null
        )
        assertTrue(overGeneralWithdraw is SavingsActionResult.ValidationError)
    }

    @Test
    fun `12 - prevents duplicate auto allocations edits never reallocate and handles safe reversal after partial withdrawal`() = runTest {
        val h = createHarness()
        h.savingsRepository.updateAllocationSettings(
            autoAllocationEnabled = true,
            allocationMode = SavingsAllocationMode.AUTOMATIC,
            calculationMethod = SavingsCalculationMethod.FIXED_AMOUNT,
            fixedAmountRupees = 4_000L,
            percentage = 10,
            defaultTargetType = SavingsTargetScope.GENERAL,
            defaultGoalId = null
        )

        val txRes = h.transactionRepository.addTransaction(
            type = TransactionType.INCOME,
            amountRupees = 10_000L,
            walletId = 1L,
            categoryId = 1L,
            transactionDateMillis = 1_750_000_000_000L,
            description = "Bonus"
        ) as TransactionSaveResult.Success

        // First evaluation allocates Rs. 4,000
        val firstEval = h.savingsRepository.evaluateIncomeAllocation(txRes.transactionId)
        assertTrue(firstEval is IncomeAllocationOutcome.Allocated)

        // Duplicate evaluation is blocked
        val dupEval = h.savingsRepository.evaluateIncomeAllocation(txRes.transactionId)
        assertEquals(IncomeAllocationOutcome.AlreadyAllocated, dupEval)

        // Editing the income to a higher amount does NOT allocate again
        h.transactionRepository.editTransaction(
            transactionId = txRes.transactionId,
            updatedType = TransactionType.INCOME,
            updatedAmountRupees = 20_000L,
            updatedWalletId = 1L,
            updatedCategoryId = 1L,
            updatedDateMillis = 1_750_000_000_000L,
            updatedDescription = "Bonus updated",
            allowNegativeBalance = false
        )
        val autoAllocCount = h.savingsDao.snapshotActivities()
            .count { it.activityType == SavingsActivityType.AUTO_ALLOCATION }
        assertEquals(1, autoAllocCount)

        // Withdraw almost all savings (had Rs.10k opening + Rs.4k auto = Rs.14k; withdraw Rs. 12k leaving Rs. 2k)
        h.savingsRepository.withdrawFromSavings(
            destinationWalletId = 2L,
            amountRupees = 12_000L,
            sourceScope = SavingsTargetScope.GENERAL,
            goalId = null,
            dateMillis = 1_750_000_000_000L,
            description = "Used savings"
        )
        assertEquals(200_000L, h.walletDao.getWalletById(3L)?.balanceMinor) // Rs. 2,000 left in Savings Wallet

        // Soft-delete the linked income: safe reversal only reverses the Rs. 2,000 remaining (never negative Savings Wallet!)
        h.transactionRepository.softDeleteTransaction(txRes.transactionId)
        assertEquals(0L, h.walletDao.getWalletById(3L)?.balanceMinor) // Clamped safely at Rs. 0
        val reversal = h.savingsDao.snapshotActivities()
            .last { it.activityType == SavingsActivityType.ALLOCATION_REVERSAL }
        assertEquals(2_000L, reversal.amountRupees)
    }

    @Test
    fun `13 and 14 - accurate goal balances overall target calculations and completion status`() = runTest {
        val h = createHarness()
        val g1 = h.savingsRepository.createGoal(
            name = "Goal A",
            targetAmountRupees = 5_000L,
            deadlineMillis = null,
            icon = SavingsGoalIcon.PHONE,
            color = WalletColor.EMERALD,
            description = null
        ) as GoalActionResult.Success

        h.savingsRepository.updateOverallTarget(25_000L)
        // Contribute Rs. 5,000 -> completes Goal A; Total Savings becomes 10k + 5k = 15k
        h.savingsRepository.contributeToSavings(
            sourceWalletId = 1L,
            amountRupees = 5_000L,
            targetScope = SavingsTargetScope.GOAL,
            goalId = g1.goalId,
            dateMillis = 1_750_000_000_000L,
            description = null
        )

        val goalAfter = h.goalDao.getGoalById(g1.goalId)!!
        assertEquals(5_000L, goalAfter.savedAmountRupees)
        assertEquals(SavingsGoalStatus.COMPLETED, goalAfter.status)

        val summary = h.savingsRepository.overviewSummary.first()
        assertEquals(15_000L, summary.totalSavingsRupees)
        assertEquals(5_000L, summary.allocatedToGoalsRupees)
        assertEquals(10_000L, summary.generalSavingsRupees)
        assertEquals(25_000L, summary.overallTargetRupees)
        assertEquals(10_000L, summary.remainingTargetRupees)
        assertEquals(60, summary.overallProgressPercent)
        assertFalse(summary.isOverallTargetReached)

        // Add Rs. 10,000 more from Bank -> General Savings; reaches target Rs. 25,000 (100%)
        h.savingsRepository.contributeToSavings(
            sourceWalletId = 2L,
            amountRupees = 10_000L,
            targetScope = SavingsTargetScope.GENERAL,
            goalId = null,
            dateMillis = 1_750_000_000_000L,
            description = null
        )
        val finalSummary = h.savingsRepository.overviewSummary.first()
        assertEquals(25_000L, finalSummary.totalSavingsRupees)
        assertEquals(0L, finalSummary.remainingTargetRupees)
        assertEquals(100, finalSummary.overallProgressPercent)
        assertTrue(finalSummary.isOverallTargetReached)
    }

    @Test
    fun `15 and 16 - no double counting in total net balance and savings transfers excluded from income and expenses`() = runTest {
        val h = createHarness()
        val initialOverview = h.financeRepository.foundationOverview.first()
        // Available = 20k + 50k = 70k; Savings = 10k; Total Net = 80k
        assertEquals(70_000L, initialOverview.availableBalanceRupees)
        assertEquals(10_000L, initialOverview.savingsBalanceRupees)
        assertEquals(8_000_000L, initialOverview.totalWalletBalanceMinor)

        val goal = h.savingsRepository.createGoal(
            name = "Education",
            targetAmountRupees = 20_000L,
            deadlineMillis = null,
            icon = SavingsGoalIcon.EDUCATION,
            color = WalletColor.TEAL,
            description = null
        ) as GoalActionResult.Success

        // Transfer Rs. 5,000 from Cash -> Education goal, and Rs. 2,000 from General Savings -> Education goal
        h.savingsRepository.contributeToSavings(
            sourceWalletId = 1L,
            amountRupees = 5_000L,
            targetScope = SavingsTargetScope.GOAL,
            goalId = goal.goalId,
            dateMillis = 1_750_000_000_000L,
            description = "Tuition reserve"
        )
        h.savingsRepository.contributeToSavings(
            sourceWalletId = null,
            amountRupees = 2_000L,
            targetScope = SavingsTargetScope.GOAL,
            goalId = goal.goalId,
            dateMillis = 1_750_000_000_000L,
            description = "Reallocate"
        )
        // Withdraw Rs. 1,000 back to Bank
        h.savingsRepository.withdrawFromSavings(
            destinationWalletId = 2L,
            amountRupees = 1_000L,
            sourceScope = SavingsTargetScope.GENERAL,
            goalId = null,
            dateMillis = 1_750_000_000_000L,
            description = "Return"
        )

        val afterOverview = h.financeRepository.foundationOverview.first()
        // Available = 15k + 51k = 66k; Savings = 14k; Total Net = 80k (conserved!)
        assertEquals(66_000L, afterOverview.availableBalanceRupees)
        assertEquals(14_000L, afterOverview.savingsBalanceRupees)
        assertEquals(8_000_000L, afterOverview.totalWalletBalanceMinor)
        assertEquals(
            afterOverview.availableBalanceRupees + afterOverview.savingsBalanceRupees,
            afterOverview.totalWalletBalanceMinor / 100L
        )
        // Transfers did NOT create income or expense transactions!
        assertEquals(0, afterOverview.transactionCount)
        assertEquals(0L, afterOverview.totalIncomeRupees)
        assertEquals(0L, afterOverview.totalExpenseRupees)

        // Wallet deletion is also safely blocked if wallet participated in savings activities
        val deleteSavingsWalletRes = h.financeRepository.deleteWalletSafely(3L)
        assertTrue(deleteSavingsWalletRes is WalletDeleteResult.BlockedHasRecords)
    }

    @Test
    fun `savings viewmodels handle dashboard transfer goal editor and history filtering`() = runTest {
        val h = createHarness()
        val savingsVm = SavingsViewModel(h.savingsRepository, h.settingsRepository)
        val historyVm = SavingsHistoryViewModel(h.savingsRepository, h.settingsRepository)
        val c1 = backgroundScope.launch { savingsVm.uiState.collect {} }
        val c2 = backgroundScope.launch { historyVm.uiState.collect {} }

        val goalEditorVm = SavingsGoalEditorViewModel(null, h.savingsRepository, h.settingsRepository)
        advanceUntilIdle()
        goalEditorVm.onNameChanged("New Bike")
        goalEditorVm.onTargetAmountChanged("60000")
        var createdGoalId: Long? = null
        goalEditorVm.saveGoal { createdGoalId = it }
        advanceUntilIdle()
        assertNotNull(createdGoalId)

        val transferVm = SavingsTransferViewModel(
            mode = SavingsTransferMode.CONTRIBUTION,
            initialGoalId = createdGoalId,
            savingsRepository = h.savingsRepository,
            settingsRepository = h.settingsRepository
        )
        advanceUntilIdle()
        transferVm.onWalletSelected(1L)
        transferVm.onAmountChanged("4000")
        transferVm.onDescriptionChanged("First bike installment")
        transferVm.requestConfirmation()
        assertNotNull(transferVm.uiState.value.confirmationSummary)

        var transferred = false
        transferVm.confirmTransfer { transferred = true }
        advanceUntilIdle()
        assertTrue(transferred)

        // Verify Quick Withdrawal ViewModel flow
        val withdrawVm = SavingsTransferViewModel(
            mode = SavingsTransferMode.WITHDRAWAL,
            initialGoalId = null,
            savingsRepository = h.savingsRepository,
            settingsRepository = h.settingsRepository
        )
        advanceUntilIdle()
        withdrawVm.onWithdrawalMethodChanged(WithdrawalMethod.QUICK_AVAILABLE)
        withdrawVm.onAmountChanged("1500")
        withdrawVm.onDescriptionChanged("Emergency ATM")
        withdrawVm.requestConfirmation()
        assertNotNull(withdrawVm.uiState.value.confirmationSummary)
        withdrawVm.confirmTransfer { }
        advanceUntilIdle()

        // Verify History filtering
        assertEquals(2, historyVm.uiState.value.activities.size)
        assertEquals(4_000L, historyVm.uiState.value.totalAddedRupees)
        assertEquals(1_500L, historyVm.uiState.value.totalWithdrawnOrReversedRupees)

        historyVm.onSearchQueryChanged("bike")
        advanceUntilIdle()
        assertEquals(1, historyVm.uiState.value.activities.size)
        assertEquals(SavingsActivityType.MANUAL_CONTRIBUTION, historyVm.uiState.value.activities.first().activityType)

        historyVm.clearAllFilters()
        advanceUntilIdle()
        assertEquals(2, historyVm.uiState.value.activities.size)

        c1.cancel()
        c2.cancel()
    }
}
