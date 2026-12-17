package com.hisabkitab.app

import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.navigation.HisabKitabDestination
import com.hisabkitab.app.navigation.topLevelNavItems
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.repositories.WalletSaveResult
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.viewmodels.MainUiState
import com.hisabkitab.app.viewmodels.MainViewModel
import com.hisabkitab.app.viewmodels.WalletDeleteDialogState
import com.hisabkitab.app.viewmodels.WalletDetailsUiState
import com.hisabkitab.app.viewmodels.WalletDetailsViewModel
import com.hisabkitab.app.viewmodels.WalletEditorViewModel
import com.hisabkitab.app.viewmodels.WalletsViewModel
import com.hisabkitab.app.viewmodels.WelcomeViewModel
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
class WalletViewModelsAndNavigationTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeSettingsPreferencesSource(
        initial: UserPreferences = UserPreferences()
    ) : SettingsPreferencesSource {
        val state = MutableStateFlow(initial)
        override val userPreferences: Flow<UserPreferences> = state

        override suspend fun setOnboardingCompleted(completed: Boolean) {
            state.value = state.value.copy(hasCompletedOnboarding = completed)
        }

        override suspend fun setThemePreference(themePreference: ThemePreference) {
            state.value = state.value.copy(themePreference = themePreference)
        }

        override suspend fun setCurrencyCode(currencyCode: String) {
            state.value = state.value.copy(currencyCode = currencyCode)
        }

        override suspend fun setBiometricLockEnabled(enabled: Boolean) {
            state.value = state.value.copy(biometricLockEnabled = enabled)
        }

        override suspend fun setFinancialYearStartMonth(month: Int) {
            state.value = state.value.copy(financialYearStartMonth = month)
        }
    }

    @Test
    fun `wallet editor validates blank names and invalid amounts before saving`() = runTest {
        val financeRepo = FinanceRepository(
            FakeTransactionDao(),
            FakeWalletDao(),
            FakeBudgetDao(),
            FakeSavingsGoalDao()
        )
        val settingsRepo = SettingsRepository(FakeSettingsPreferencesSource())
        val editorViewModel = WalletEditorViewModel(null, financeRepo, settingsRepo)
        advanceUntilIdle()

        var savedId: Long? = null
        editorViewModel.onNameChanged("   ")
        editorViewModel.onOpeningBalanceChanged("-50")
        editorViewModel.saveWallet { savedId = it }
        advanceUntilIdle()

        assertNull(savedId)
        assertNotNull(editorViewModel.uiState.value.nameError)
        assertNotNull(editorViewModel.uiState.value.openingBalanceError)
        assertEquals(0, financeRepo.wallets.first().size)

        // Fix inputs and save whole-rupee opening balance
        editorViewModel.onWalletTypeSelected(WalletType.BANK_ACCOUNT)
        editorViewModel.onNameChanged("HBL Savings")
        editorViewModel.onOpeningBalanceChanged("2500")
        editorViewModel.saveWallet { savedId = it }
        advanceUntilIdle()

        assertNotNull(savedId)
        val savedWallet = financeRepo.wallets.first().single()
        assertEquals("HBL Savings", savedWallet.name)
        assertEquals(250000L, savedWallet.openingBalanceMinor)
        assertEquals(250000L, savedWallet.balanceMinor)
    }

    @Test
    fun `wallets viewmodel calculates live total balance across wallets`() = runTest {
        val financeRepo = FinanceRepository(
            FakeTransactionDao(),
            FakeWalletDao(),
            FakeBudgetDao(),
            FakeSavingsGoalDao()
        )
        val settingsRepo = SettingsRepository(
            FakeSettingsPreferencesSource(UserPreferences(currencyCode = "USD"))
        )
        val walletsViewModel = WalletsViewModel(financeRepo, settingsRepo)
        val collector = backgroundScope.launch { walletsViewModel.uiState.collect {} }

        financeRepo.createWallet(
            name = "Pocket Cash",
            walletType = WalletType.CASH_IN_HAND,
            openingBalanceMinor = 10000L,
            icon = WalletType.CASH_IN_HAND.defaultIcon,
            color = WalletType.CASH_IN_HAND.defaultColor
        )
        financeRepo.createWallet(
            name = "Reserve",
            walletType = WalletType.SAVINGS_WALLET,
            openingBalanceMinor = 40000L,
            icon = WalletType.SAVINGS_WALLET.defaultIcon,
            color = WalletType.SAVINGS_WALLET.defaultColor
        )
        advanceUntilIdle()

        val state = walletsViewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(2, state.wallets.size)
        assertEquals(50000L, state.totalBalanceMinor)
        assertEquals(CurrencyOption.USD, state.currency)
        collector.cancel()
    }

    @Test
    fun `wallet details viewmodel blocks deletion when transactions exist`() = runTest {
        val txDao = FakeTransactionDao()
        val financeRepo = FinanceRepository(
            txDao,
            FakeWalletDao(),
            FakeBudgetDao(),
            FakeSavingsGoalDao()
        )
        val settingsRepo = SettingsRepository(FakeSettingsPreferencesSource())

        val created = financeRepo.createWallet(
            name = "JazzCash",
            walletType = WalletType.JAZZCASH,
            openingBalanceMinor = 15000L,
            icon = WalletType.JAZZCASH.defaultIcon,
            color = WalletType.JAZZCASH.defaultColor
        ) as WalletSaveResult.Success

        txDao.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountRupees = 500L,
                walletId = created.walletId,
                categoryId = 7L,
                categoryName = "Utilities & Bills",
                transactionDateMillis = 1_700_000_000_000L,
                description = "Mobile Topup"
            )
        )

        val detailsVm = WalletDetailsViewModel(created.walletId, financeRepo, settingsRepo)
        val collector = backgroundScope.launch { detailsVm.uiState.collect {} }
        advanceUntilIdle()

        val readyState = detailsVm.uiState.value as WalletDetailsUiState.Ready
        assertEquals(1, readyState.linkedTransactionCount)

        var deletedCallbackInvoked = false
        detailsVm.requestDelete("JazzCash")
        assertTrue(detailsVm.deleteDialogState.value is WalletDeleteDialogState.Confirm)

        detailsVm.confirmDelete("JazzCash") { deletedCallbackInvoked = true }
        advanceUntilIdle()

        assertFalse(deletedCallbackInvoked)
        assertEquals(
            WalletDeleteDialogState.Blocked("JazzCash", 1),
            detailsVm.deleteDialogState.value
        )
        collector.cancel()
    }

    @Test
    fun `onboarding completion updates main startup state and persists across restart`() = runTest {
        val persistentPrefs = FakeSettingsPreferencesSource(
            UserPreferences(hasCompletedOnboarding = false)
        )
        val settingsRepo = SettingsRepository(persistentPrefs)
        val txDao = FakeTransactionDao()
        val txRepo = TransactionRepository(
            txDao,
            FakeWalletDao(),
            FakeCategoryDao(),
            FakeTransactionRunner()
        )
        val mainViewModel = MainViewModel(settingsRepo, txRepo)
        val welcomeViewModel = WelcomeViewModel(settingsRepo)
        val collector = backgroundScope.launch { mainViewModel.uiState.collect {} }
        advanceUntilIdle()

        val initial = mainViewModel.uiState.value as MainUiState.Ready
        assertFalse(initial.preferences.hasCompletedOnboarding)

        var navigated = false
        welcomeViewModel.completeOnboarding { navigated = true }
        advanceUntilIdle()

        assertTrue(navigated)
        val updated = mainViewModel.uiState.value as MainUiState.Ready
        assertTrue(updated.preferences.hasCompletedOnboarding)
        collector.cancel()

        // Simulate app restart reading the persisted preference state
        val restartedMainVm = MainViewModel(SettingsRepository(persistentPrefs), txRepo)
        val restartCollector = backgroundScope.launch { restartedMainVm.uiState.collect {} }
        advanceUntilIdle()
        val restartedState = restartedMainVm.uiState.value as MainUiState.Ready
        assertTrue(restartedState.preferences.hasCompletedOnboarding)
        restartCollector.cancel()
    }

    @Test
    fun `navigation destinations have unique routes and valid argument builders`() {
        val allRoutes = listOf(
            HisabKitabDestination.Welcome.route,
            HisabKitabDestination.HomeDashboard.route,
            HisabKitabDestination.Transactions.route,
            HisabKitabDestination.TransactionEditor.route,
            HisabKitabDestination.Income.route,
            HisabKitabDestination.Expenses.route,
            HisabKitabDestination.Savings.route,
            HisabKitabDestination.SavingsGoalDetails.route,
            HisabKitabDestination.SavingsGoalEditor.route,
            HisabKitabDestination.SavingsContribution.route,
            HisabKitabDestination.SavingsWithdrawal.route,
            HisabKitabDestination.SavingsHistory.route,
            HisabKitabDestination.PocketMoney.route,
            HisabKitabDestination.Budgets.route,
            HisabKitabDestination.BudgetList.route,
            HisabKitabDestination.BudgetDetails.route,
            HisabKitabDestination.BudgetEditor.route,
            HisabKitabDestination.BudgetSettings.route,
            HisabKitabDestination.Wallets.route,
            HisabKitabDestination.WalletDetails.route,
            HisabKitabDestination.WalletEditor.route,
            HisabKitabDestination.Reports.route,
            HisabKitabDestination.ReportSectionDetail.route,
            HisabKitabDestination.CustomReportBuilder.route,
            HisabKitabDestination.ReportHistory.route,
            HisabKitabDestination.Settings.route
        )

        assertEquals(26, allRoutes.toSet().size)
        assertEquals(5, topLevelNavItems.size)
        assertEquals("wallet_details/42", HisabKitabDestination.WalletDetails.createRoute(42L))
        assertEquals("wallet_editor?walletId=-1", HisabKitabDestination.WalletEditor.createAddRoute())
        assertEquals("wallet_editor?walletId=7", HisabKitabDestination.WalletEditor.createEditRoute(7L))
        assertEquals(
            "transaction_editor?transactionId=-1&type=INCOME",
            HisabKitabDestination.TransactionEditor.createAddRoute(TransactionType.INCOME)
        )
        assertEquals(
            "transaction_editor?transactionId=9&type=EXPENSE",
            HisabKitabDestination.TransactionEditor.createEditRoute(9L)
        )
        assertEquals("savings_goal_details/15", HisabKitabDestination.SavingsGoalDetails.createRoute(15L))
        assertEquals("savings_goal_editor?goalId=-1", HisabKitabDestination.SavingsGoalEditor.createAddRoute())
        assertEquals("savings_goal_editor?goalId=5", HisabKitabDestination.SavingsGoalEditor.createEditRoute(5L))
        assertEquals("savings_contribution?goalId=-1", HisabKitabDestination.SavingsContribution.createRoute(null))
        assertEquals("savings_contribution?goalId=3", HisabKitabDestination.SavingsContribution.createRoute(3L))
        assertEquals("budget_details/22", HisabKitabDestination.BudgetDetails.createRoute(22L))
        assertEquals("budget_editor?budgetId=-1&type=OVERALL", HisabKitabDestination.BudgetEditor.createAddRoute(com.hisabkitab.app.models.BudgetType.OVERALL))
        assertEquals("budget_editor?budgetId=8&type=CATEGORY", HisabKitabDestination.BudgetEditor.createEditRoute(8L))
        assertEquals("savings_withdrawal?goalId=3", HisabKitabDestination.SavingsWithdrawal.createRoute(3L))
        assertEquals("report_detail/FINANCIAL_HEALTH", HisabKitabDestination.ReportSectionDetail.createRoute(com.hisabkitab.app.models.ReportSection.FINANCIAL_HEALTH))
        assertEquals("report_builder?configId=-1", HisabKitabDestination.CustomReportBuilder.createNewRoute())
        assertEquals("report_builder?configId=11", HisabKitabDestination.CustomReportBuilder.createEditRoute(11L))
    }
}
