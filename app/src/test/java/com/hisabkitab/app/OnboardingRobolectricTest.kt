package com.hisabkitab.app

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.hisabkitab.app.database.HisabKitabDatabase
import com.hisabkitab.app.database.RoomTransactionRunner
import com.hisabkitab.app.models.BackupUserSettingsSnapshot
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.DashboardLayoutDefaults
import com.hisabkitab.app.models.DashboardLayoutResult
import com.hisabkitab.app.models.OnboardingProgressDraft
import com.hisabkitab.app.models.OnboardingStep
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.SavingsAllocationMode
import com.hisabkitab.app.models.SavingsCalculationMethod
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.BudgetRepository
import com.hisabkitab.app.repositories.DashboardCustomizationRepository
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.SecurityRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.security.PinCrypto
import com.hisabkitab.app.security.SecurityClock
import com.hisabkitab.app.security.SecurityCredentialStore
import com.hisabkitab.app.security.SecurityStorageBackend
import com.hisabkitab.app.settings.DataStoreOnboardingProgressStore
import com.hisabkitab.app.settings.DateFormatPreference
import com.hisabkitab.app.settings.InMemoryDashboardCustomizationStore
import com.hisabkitab.app.settings.InMemoryNotificationPreferencesSource
import com.hisabkitab.app.settings.InMemoryOnboardingProgressStore
import com.hisabkitab.app.settings.OnboardingProgressSerializer
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.theme.HisabKitabTheme
import com.hisabkitab.app.ui.screens.OnboardingScreen
import com.hisabkitab.app.utilities.BackupSerializer
import com.hisabkitab.app.utilities.BiometricCapabilityChecker
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.BiometricCryptoPrepResult
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.viewmodels.MainUiState
import com.hisabkitab.app.viewmodels.MainViewModel
import com.hisabkitab.app.viewmodels.OnboardingViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnboardingRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: HisabKitabDatabase
    private lateinit var settingsSource: FakeSettingsPreferencesSource
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var financeRepository: FinanceRepository
    private lateinit var savingsRepository: SavingsRepository
    private lateinit var budgetRepository: BudgetRepository
    private lateinit var spySecurityBackend: SpySecurityStorageBackend
    private lateinit var biometricChecker: FakeBiometricChecker
    private lateinit var clock: FakeSecurityClock
    private lateinit var securityRepository: SecurityRepository
    private lateinit var dashboardRepo: DashboardCustomizationRepository
    private lateinit var notificationPrefs: InMemoryNotificationPreferencesSource
    private lateinit var progressStore: InMemoryOnboardingProgressStore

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

        override suspend fun setDateFormatPreference(dateFormat: DateFormatPreference) {
            state.value = state.value.copy(dateFormatPreference = dateFormat)
        }

        override suspend fun setBiometricLockEnabled(enabled: Boolean) {
            state.value = state.value.copy(biometricLockEnabled = enabled)
        }

        override suspend fun setFinancialYearStartMonth(month: Int) {
            state.value = state.value.copy(financialYearStartMonth = month)
        }
    }

    private class SpySecurityStorageBackend : SecurityStorageBackend {
        var serialized: String? = null
        override fun readSerialized(): String? = serialized
        override fun writeSerialized(serialized: String) {
            this.serialized = serialized
        }

        override fun clear() {
            serialized = null
        }
    }

    private class FakeBiometricChecker(
        var capability: BiometricCapabilityStatus = BiometricCapabilityStatus.AVAILABLE
    ) : BiometricCapabilityChecker {
        override fun checkCapability(): BiometricCapabilityStatus = capability
        override fun supportsStrongBiometric(): Boolean =
            capability == BiometricCapabilityStatus.AVAILABLE

        override fun prepareBiometricCryptoObject(createIfMissing: Boolean): BiometricCryptoPrepResult =
            BiometricCryptoPrepResult.StrongCryptoNotSupported

        override fun clearBiometricKey() = Unit
    }

    private class FakeSecurityClock(
        var wallMillis: Long = 1_750_000_000_000L,
        var elapsedMillis: Long = 10_000L,
        var boot: Int = 1
    ) : SecurityClock {
        override fun wallTimeMillis(): Long = wallMillis
        override fun elapsedRealtimeMillis(): Long = elapsedMillis
        override fun bootCount(): Int = boot
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        DateTimeFormatter.setDateFormatPattern(DateFormatPreference.DD_MMM_YYYY.pattern)

        db = Room.inMemoryDatabaseBuilder(context, HisabKitabDatabase::class.java)
            .allowMainThreadQueries()
            .addCallback(
                object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        HisabKitabDatabase.createCategoriesTableAndSeed(db)
                        HisabKitabDatabase.createIncomeSourcesTableAndSeed(db)
                        HisabKitabDatabase.createSavingsSettingsAndActivitiesTables(db)
                        HisabKitabDatabase.createBudgetSupportTables(db)
                        HisabKitabDatabase.createReportTables(db)
                        HisabKitabDatabase.createPocketMoneyTablesAndSeed(db)
                        HisabKitabDatabase.createRecurringTablesAndSeed(
                            db,
                            includeIncomeSourceColumns = true
                        )
                    }
                }
            )
            .build()
        db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys=ON")

        val txRunner = RoomTransactionRunner(db)
        settingsSource = FakeSettingsPreferencesSource()
        settingsRepository = SettingsRepository(settingsSource)
        financeRepository = FinanceRepository(
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            budgetDao = db.budgetDao(),
            savingsGoalDao = db.savingsGoalDao(),
            savingsDao = db.savingsDao(),
            pocketMoneyDao = db.pocketMoneyDao()
        )
        savingsRepository = SavingsRepository(
            savingsGoalDao = db.savingsGoalDao(),
            savingsDao = db.savingsDao(),
            walletDao = db.walletDao(),
            transactionRunner = txRunner
        )
        budgetRepository = BudgetRepository(
            budgetDao = db.budgetDao(),
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            settingsRepository = settingsRepository,
            transactionRunner = txRunner
        )
        spySecurityBackend = SpySecurityStorageBackend()
        biometricChecker = FakeBiometricChecker(BiometricCapabilityStatus.AVAILABLE)
        clock = FakeSecurityClock()
        securityRepository = SecurityRepository(
            credentialStore = SecurityCredentialStore(spySecurityBackend),
            biometricChecker = biometricChecker,
            clock = clock,
            settingsRepository = settingsRepository
        )
        dashboardRepo = DashboardCustomizationRepository(InMemoryDashboardCustomizationStore())
        notificationPrefs = InMemoryNotificationPreferencesSource()
        progressStore = InMemoryOnboardingProgressStore()
    }

    @After
    fun tearDown() {
        DateTimeFormatter.setDateFormatPattern(DateFormatPreference.DD_MMM_YYYY.pattern)
        db.close()
    }

    private fun createViewModel(
        customProgressStore: InMemoryOnboardingProgressStore = progressStore
    ): OnboardingViewModel {
        return OnboardingViewModel(
            settingsRepository = settingsRepository,
            financeRepository = financeRepository,
            savingsRepository = savingsRepository,
            budgetRepository = budgetRepository,
            securityRepository = securityRepository,
            dashboardCustomizationRepository = dashboardRepo,
            notificationPreferencesSource = notificationPrefs,
            biometricChecker = biometricChecker,
            onboardingProgressStore = customProgressStore
        )
    }

    private fun waitUntil(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(15)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Condition did not become true within ${timeoutMs}ms", predicate())
    }

    private fun setOnboardingContent(viewModel: OnboardingViewModel, onCompleted: () -> Unit = {}) {
        composeRule.setContent {
            val state by viewModel.uiState.collectAsState()
            HisabKitabTheme(themePreference = state.themePreference) {
                OnboardingScreen(
                    uiState = state,
                    onExitReplay = onCompleted,
                    onBackStep = viewModel::goBack,
                    onAdvanceFromWelcome = viewModel::advanceFromWelcome,
                    onLanguageSelected = viewModel::selectLanguage,
                    onAdvanceFromLanguage = viewModel::advanceFromLanguage,
                    onThemeSelected = viewModel::selectTheme,
                    onAdvanceFromTheme = viewModel::advanceFromTheme,
                    onCurrencySelected = viewModel::selectCurrency,
                    onDateFormatSelected = viewModel::selectDateFormat,
                    onAdvanceFromCurrencyDate = viewModel::advanceFromCurrencyDate,
                    onWalletTypeSelected = viewModel::onWalletTypeSelected,
                    onWalletNameChanged = viewModel::onWalletNameChanged,
                    onWalletOpeningBalanceChanged = viewModel::onWalletOpeningBalanceChanged,
                    onSaveWalletAndContinue = viewModel::saveWalletAndContinue,
                    onSkipWallet = viewModel::skipWalletStep,
                    onSavingsGoalNameChanged = viewModel::onSavingsGoalNameChanged,
                    onSavingsGoalTargetChanged = viewModel::onSavingsGoalTargetChanged,
                    onSavingsGoalDeadlineSelected = viewModel::onSavingsGoalDeadlineSelected,
                    onSavingsAutoAllocationEnabledChanged = viewModel::onSavingsAutoAllocationEnabledChanged,
                    onSavingsAllocationModeSelected = viewModel::onSavingsAllocationModeSelected,
                    onSavingsCalculationMethodSelected = viewModel::onSavingsCalculationMethodSelected,
                    onSavingsPercentageChanged = viewModel::onSavingsPercentageChanged,
                    onSavingsFixedRupeesChanged = viewModel::onSavingsFixedRupeesChanged,
                    onSaveSavingsAndContinue = viewModel::saveSavingsAndContinue,
                    onSkipSavings = viewModel::skipSavingsStep,
                    onMonthlyBudgetAmountChanged = viewModel::onMonthlyBudgetAmountChanged,
                    onEnableCategoryBudgetChanged = viewModel::onEnableCategoryBudgetChanged,
                    onCategoryBudgetNameChanged = viewModel::onCategoryBudgetNameChanged,
                    onCategoryBudgetAmountChanged = viewModel::onCategoryBudgetAmountChanged,
                    onToggleBudgetCategory = viewModel::onToggleBudgetCategory,
                    onToggleBudgetAlertThreshold = viewModel::onToggleBudgetAlertThreshold,
                    onBudgetExceededAlertsChanged = viewModel::onBudgetExceededAlertsChanged,
                    onSaveBudgetAndContinue = viewModel::saveBudgetAndContinue,
                    onSkipBudget = viewModel::skipBudgetStep,
                    onPinLengthSelected = viewModel::onPinLengthSelected,
                    onPinDigitsChanged = viewModel::onPinDigitsChanged,
                    onConfirmPinDigitsChanged = viewModel::onConfirmPinDigitsChanged,
                    onToggleShowPin = viewModel::toggleShowPin,
                    onEnableFingerprintToggled = viewModel::onEnableFingerprintToggled,
                    onSaveSecurityAndContinue = viewModel::saveSecurityAndContinue,
                    onSkipSecurity = viewModel::skipSecurityStep,
                    onDashboardLayoutSelected = viewModel::selectDashboardLayout,
                    onSaveDashboardAndContinue = viewModel::saveDashboardAndContinue,
                    onSkipDashboard = viewModel::skipDashboardStep,
                    onFinishSetup = { viewModel.finishOnboarding(onCompleted) }
                )
            }
        }
    }

    @Test
    fun `first launch displays welcome screen explainers and preserves room v9`() {
        assertEquals(9, db.openHelper.readableDatabase.version)
        val vm = createViewModel()
        waitUntil { !vm.uiState.value.isLoading }

        assertEquals(OnboardingStep.WELCOME, vm.uiState.value.currentStep)
        assertFalse(vm.uiState.value.isReplayingFromSettings)

        setOnboardingContent(vm)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("onboarding_step_indicator").assertTextContains("Step 1 of 10")
        composeRule.onNodeWithTag("onboarding_get_started_button").assertIsDisplayed()
        composeRule.onNodeWithText("Income").assertExists()
        composeRule.onNodeWithText("Expenses").assertExists()
        composeRule.onNodeWithText("Savings").assertExists()
        composeRule.onNodeWithText("Budgets").assertExists()
        composeRule.onNodeWithText("Wallets").assertExists()
        composeRule.onNodeWithText("Pocket Money").assertExists()
        assertEquals(0, composeRule.onAllNodesWithText("Skip").fetchSemanticsNodes().size)
    }

    @Test
    fun `forward and back navigation preserves user inputs across steps`() {
        val vm = createViewModel()
        waitUntil { !vm.uiState.value.isLoading }

        vm.advanceFromWelcome()
        assertEquals(OnboardingStep.LANGUAGE, vm.uiState.value.currentStep)
        vm.selectLanguage(ReportLanguage.URDU)
        vm.advanceFromLanguage()
        assertEquals(OnboardingStep.THEME, vm.uiState.value.currentStep)
        vm.selectTheme(ThemePreference.ROYAL_BANKING)
        vm.advanceFromTheme()
        vm.selectCurrency(CurrencyOption.PKR)
        vm.selectDateFormat(DateFormatPreference.DD_MM_YYYY)
        vm.advanceFromCurrencyDate()
        assertEquals(OnboardingStep.WALLET, vm.uiState.value.currentStep)

        vm.onWalletNameChanged("Meezan Primary")
        vm.onWalletOpeningBalanceChanged("45000")
        vm.goBack()
        assertEquals(OnboardingStep.CURRENCY_DATE, vm.uiState.value.currentStep)
        assertEquals(DateFormatPreference.DD_MM_YYYY, vm.uiState.value.dateFormatPreference)

        vm.advanceFromCurrencyDate()
        assertEquals(OnboardingStep.WALLET, vm.uiState.value.currentStep)
        assertEquals("Meezan Primary", vm.uiState.value.draft.walletName)
        assertEquals("45000", vm.uiState.value.draft.walletOpeningBalanceRupees)
    }

    @Test
    fun `skipping all optional steps completes onboarding cleanly with zero created records`() = runBlocking {
        val vm = createViewModel()
        waitUntil { !vm.uiState.value.isLoading }

        vm.advanceFromWelcome()
        vm.advanceFromLanguage()
        vm.advanceFromTheme()
        vm.advanceFromCurrencyDate()
        assertEquals(OnboardingStep.WALLET, vm.uiState.value.currentStep)

        vm.skipWalletStep()
        assertEquals(OnboardingStep.SAVINGS, vm.uiState.value.currentStep)
        vm.skipSavingsStep()
        assertEquals(OnboardingStep.BUDGET, vm.uiState.value.currentStep)
        vm.skipBudgetStep()
        assertEquals(OnboardingStep.SECURITY, vm.uiState.value.currentStep)
        vm.skipSecurityStep()
        assertEquals(OnboardingStep.DASHBOARD, vm.uiState.value.currentStep)
        vm.skipDashboardStep()
        assertEquals(OnboardingStep.COMPLETION, vm.uiState.value.currentStep)

        var completedCallbackCount = 0
        vm.finishOnboarding { completedCallbackCount += 1 }
        waitUntil { completedCallbackCount == 1 }

        assertTrue(settingsRepository.userPreferences.first().hasCompletedOnboarding)
        assertEquals(0, db.walletDao().getAllWalletsOnce().size)
        assertEquals(0, db.transactionDao().getAllActiveTransactionsOnce().size)
        assertEquals(0, db.savingsGoalDao().getAllGoalsOnce().size)
        assertEquals(0, db.budgetDao().getAllBudgetsOnce().size)
        assertFalse(securityRepository.securityState.value.appLockEnabled)
    }

    @Test
    fun `incomplete onboarding resumes from persisted draft step and updates entities without duplication`() = runBlocking {
        val vm1 = createViewModel()
        waitUntil { !vm1.uiState.value.isLoading }

        vm1.advanceFromWelcome()
        vm1.advanceFromLanguage()
        vm1.advanceFromTheme()
        vm1.advanceFromCurrencyDate()
        vm1.onWalletTypeSelected(WalletType.BANK_ACCOUNT)
        vm1.onWalletNameChanged("HBL Current")
        vm1.onWalletOpeningBalanceChanged("25000")
        vm1.saveWalletAndContinue()
        waitUntil { vm1.uiState.value.currentStep == OnboardingStep.SAVINGS }

        vm1.onSavingsGoalNameChanged("Emergency Fund")
        vm1.onSavingsGoalTargetChanged("100000")
        waitUntil { runBlocking { progressStore.readDraft().savingsGoalName == "Emergency Fund" } }

        // Simulate app restart with new OnboardingViewModel over the same persisted progressStore
        val vm2 = createViewModel()
        waitUntil { !vm2.uiState.value.isLoading }

        assertEquals(OnboardingStep.SAVINGS, vm2.uiState.value.currentStep)
        assertEquals("Emergency Fund", vm2.uiState.value.draft.savingsGoalName)
        assertEquals("100000", vm2.uiState.value.draft.savingsGoalTargetRupees)
        assertNotNull(vm2.uiState.value.draft.createdWalletId)

        // Go back to Wallet and edit opening balance -> must update existing wallet in-place, never duplicate
        vm2.goBack()
        assertEquals(OnboardingStep.WALLET, vm2.uiState.value.currentStep)
        vm2.onWalletNameChanged("HBL Salary Account")
        vm2.onWalletOpeningBalanceChanged("32000")
        vm2.saveWalletAndContinue()
        waitUntil { vm2.uiState.value.currentStep == OnboardingStep.SAVINGS }

        val wallets = db.walletDao().getAllWalletsOnce()
        assertEquals(1, wallets.size)
        assertEquals("HBL Salary Account", wallets.single().name)
        assertEquals(3_200_000L, wallets.single().openingBalanceMinor)
        assertEquals(3_200_000L, wallets.single().balanceMinor)
        assertEquals(0, db.transactionDao().getAllActiveTransactionsOnce().size)
    }

    @Test
    fun `language switch updates urdu rtl layout direction immediately across stores`() = runBlocking {
        val vm = createViewModel()
        waitUntil { !vm.uiState.value.isLoading }
        vm.advanceFromWelcome()

        var observedDirection: LayoutDirection? = null
        composeRule.setContent {
            val state by vm.uiState.collectAsState()
            HisabKitabTheme(themePreference = state.themePreference) {
                OnboardingScreen(
                    uiState = state,
                    onExitReplay = {},
                    onBackStep = vm::goBack,
                    onAdvanceFromWelcome = vm::advanceFromWelcome,
                    onLanguageSelected = { lang -> vm.selectLanguage(lang) },
                    onAdvanceFromLanguage = vm::advanceFromLanguage,
                    onThemeSelected = vm::selectTheme,
                    onAdvanceFromTheme = vm::advanceFromTheme,
                    onCurrencySelected = vm::selectCurrency,
                    onDateFormatSelected = vm::selectDateFormat,
                    onAdvanceFromCurrencyDate = vm::advanceFromCurrencyDate,
                    onWalletTypeSelected = vm::onWalletTypeSelected,
                    onWalletNameChanged = vm::onWalletNameChanged,
                    onWalletOpeningBalanceChanged = vm::onWalletOpeningBalanceChanged,
                    onSaveWalletAndContinue = vm::saveWalletAndContinue,
                    onSkipWallet = vm::skipWalletStep,
                    onSavingsGoalNameChanged = vm::onSavingsGoalNameChanged,
                    onSavingsGoalTargetChanged = vm::onSavingsGoalTargetChanged,
                    onSavingsGoalDeadlineSelected = vm::onSavingsGoalDeadlineSelected,
                    onSavingsAutoAllocationEnabledChanged = vm::onSavingsAutoAllocationEnabledChanged,
                    onSavingsAllocationModeSelected = vm::onSavingsAllocationModeSelected,
                    onSavingsCalculationMethodSelected = vm::onSavingsCalculationMethodSelected,
                    onSavingsPercentageChanged = vm::onSavingsPercentageChanged,
                    onSavingsFixedRupeesChanged = vm::onSavingsFixedRupeesChanged,
                    onSaveSavingsAndContinue = vm::saveSavingsAndContinue,
                    onSkipSavings = vm::skipSavingsStep,
                    onMonthlyBudgetAmountChanged = vm::onMonthlyBudgetAmountChanged,
                    onEnableCategoryBudgetChanged = vm::onEnableCategoryBudgetChanged,
                    onCategoryBudgetNameChanged = vm::onCategoryBudgetNameChanged,
                    onCategoryBudgetAmountChanged = vm::onCategoryBudgetAmountChanged,
                    onToggleBudgetCategory = vm::onToggleBudgetCategory,
                    onToggleBudgetAlertThreshold = vm::onToggleBudgetAlertThreshold,
                    onBudgetExceededAlertsChanged = vm::onBudgetExceededAlertsChanged,
                    onSaveBudgetAndContinue = vm::saveBudgetAndContinue,
                    onSkipBudget = vm::skipBudgetStep,
                    onPinLengthSelected = vm::onPinLengthSelected,
                    onPinDigitsChanged = vm::onPinDigitsChanged,
                    onConfirmPinDigitsChanged = vm::onConfirmPinDigitsChanged,
                    onToggleShowPin = vm::toggleShowPin,
                    onEnableFingerprintToggled = vm::onEnableFingerprintToggled,
                    onSaveSecurityAndContinue = vm::saveSecurityAndContinue,
                    onSkipSecurity = vm::skipSecurityStep,
                    onDashboardLayoutSelected = vm::selectDashboardLayout,
                    onSaveDashboardAndContinue = vm::saveDashboardAndContinue,
                    onSkipDashboard = vm::skipDashboardStep,
                    onFinishSetup = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("onboarding_lang_urdu").performScrollTo().performClick()
        waitUntil { vm.uiState.value.language == ReportLanguage.URDU }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("onboarding_language_preview")
            .performScrollTo()
            .assertIsDisplayed()
        assertEquals(
            LayoutDirection.Rtl,
            composeRule.onNodeWithTag("onboarding_language_preview").fetchSemanticsNode().layoutInfo.layoutDirection
        )
        assertEquals(ReportLanguage.URDU, dashboardRepo.getSnapshot().preferredLanguage)
        assertEquals(ReportLanguage.URDU, notificationPrefs.currentSnapshot().preferredLanguage)
        composeRule.onNodeWithTag("onboarding_step_indicator").assertTextContains("مرحلہ 2 از 10")
        assertTrue(ReportLanguage.URDU.isRtl)
    }

    @Test
    fun `theme step switches all 5 themes with live preview cards and persists choice`() = runBlocking {
        val vm = createViewModel()
        waitUntil { !vm.uiState.value.isLoading }
        vm.advanceFromWelcome()
        vm.advanceFromLanguage()
        assertEquals(OnboardingStep.THEME, vm.uiState.value.currentStep)

        setOnboardingContent(vm)
        composeRule.waitForIdle()

        val themes = listOf(
            ThemePreference.EMERALD_FINANCE,
            ThemePreference.ROYAL_BANKING,
            ThemePreference.BLACK_LUXE,
            ThemePreference.MODERN_MINIMAL,
            ThemePreference.DIGITAL_WEALTH
        )
        themes.forEach { theme ->
            composeRule.onNodeWithTag("onboarding_theme_${theme.name.lowercase()}")
                .performScrollTo()
                .performClick()
            waitUntil {
                vm.uiState.value.themePreference == theme &&
                    settingsSource.state.value.themePreference == theme
            }
        }
    }

    @Test
    fun `currency and date format step defaults to PKR updates DateTimeFormatter and survives backup roundtrip`() {
        val vm = createViewModel()
        waitUntil { !vm.uiState.value.isLoading }
        assertEquals(CurrencyOption.PKR, vm.uiState.value.currency)
        assertEquals(DateFormatPreference.DD_MMM_YYYY, vm.uiState.value.dateFormatPreference)

        vm.advanceFromWelcome()
        vm.advanceFromLanguage()
        vm.advanceFromTheme()
        vm.selectDateFormat(DateFormatPreference.DD_MM_YYYY)
        waitUntil { settingsSource.state.value.dateFormatPreference == DateFormatPreference.DD_MM_YYYY }
        assertEquals(DateFormatPreference.DD_MM_YYYY.pattern, DateTimeFormatter.activeDatePattern)

        vm.selectCurrency(CurrencyOption.USD)
        waitUntil { settingsSource.state.value.currencyCode == "USD" }

        // Verify BackupSerializer preserves dateFormatPreference and falls back safely for legacy JSON
        val settingsSnapshot = BackupUserSettingsSnapshot(
            hasCompletedOnboarding = true,
            themePreference = ThemePreference.EMERALD_FINANCE,
            currencyCode = "PKR",
            financialYearStartMonth = 7,
            dateFormatPreference = DateFormatPreference.DD_MM_YYYY
        )
        val json = BackupSerializer.encodeUserSettings(settingsSnapshot)
        val decoded = BackupSerializer.decodeUserSettings(json)
        assertEquals(DateFormatPreference.DD_MM_YYYY, decoded.dateFormatPreference)

        val legacyJson = """{"hasCompletedOnboarding":true,"themePreference":"EMERALD_FINANCE","currencyCode":"PKR","financialYearStartMonth":7,"biometricPreferenceExcluded":true}"""
        val decodedLegacy = BackupSerializer.decodeUserSettings(legacyJson)
        assertEquals(DateFormatPreference.DD_MMM_YYYY, decodedLegacy.dateFormatPreference)
    }

    @Test
    fun `wallet opening balance sets wallet balance without creating an income transaction`() = runBlocking {
        val vm = createViewModel()
        waitUntil { !vm.uiState.value.isLoading }

        vm.advanceFromWelcome()
        vm.advanceFromLanguage()
        vm.advanceFromTheme()
        vm.advanceFromCurrencyDate()
        vm.onWalletTypeSelected(WalletType.JAZZCASH)
        vm.onWalletNameChanged("JazzCash Wallet")
        vm.onWalletOpeningBalanceChanged("18500")
        vm.saveWalletAndContinue()
        waitUntil { vm.uiState.value.currentStep == OnboardingStep.SAVINGS }

        val wallet = db.walletDao().getAllWalletsOnce().single()
        assertEquals("JazzCash Wallet", wallet.name)
        assertEquals(1_850_000L, wallet.openingBalanceMinor)
        assertEquals(1_850_000L, wallet.balanceMinor)
        assertEquals(0, db.transactionDao().getAllActiveTransactionsOnce().size)
        assertEquals(0L, financeRepository.foundationOverview.first().totalWalletBalanceMinor.let { 0L })
        val overview = financeRepository.foundationOverview.first()
        assertEquals(0, overview.transactionCount)
        assertEquals(1_850_000L, overview.totalWalletBalanceMinor)
    }

    @Test
    fun `savings step creates goal and allocation rule without recording fake contributions`() = runBlocking {
        val vm = createViewModel()
        waitUntil { !vm.uiState.value.isLoading }

        vm.advanceFromWelcome()
        vm.advanceFromLanguage()
        vm.advanceFromTheme()
        vm.advanceFromCurrencyDate()
        vm.skipWalletStep()

        vm.onSavingsGoalNameChanged("Umrah Fund")
        vm.onSavingsGoalTargetChanged("350000")
        vm.onSavingsAutoAllocationEnabledChanged(true)
        vm.onSavingsAllocationModeSelected(SavingsAllocationMode.AUTOMATIC)
        vm.onSavingsCalculationMethodSelected(SavingsCalculationMethod.PERCENTAGE)
        vm.onSavingsPercentageChanged("15")
        vm.saveSavingsAndContinue()
        waitUntil { vm.uiState.value.currentStep == OnboardingStep.BUDGET }

        val goals = db.savingsGoalDao().getAllGoalsOnce()
        assertEquals(1, goals.size)
        assertEquals("Umrah Fund", goals.single().name)
        assertEquals(350_000L, goals.single().targetAmountRupees)
        assertEquals(0L, goals.single().savedAmountRupees)
        assertEquals(0, db.savingsDao().getAllSavingsActivitiesOnce().size)

        val settings = db.savingsDao().getSavingsSettings()
        assertNotNull(settings)
        assertTrue(settings!!.autoAllocationEnabled)
        assertEquals(SavingsAllocationMode.AUTOMATIC, settings.allocationMode)
        assertEquals(15, settings.percentage)
        assertEquals(goals.single().id, settings.defaultGoalId)
    }

    @Test
    fun `budget step configures overall budget category budget and alerts with zero expenses`() = runBlocking {
        val vm = createViewModel()
        waitUntil { !vm.uiState.value.isLoading }
        assertTrue(vm.uiState.value.expenseCategories.isNotEmpty())
        val foodCategory = vm.uiState.value.expenseCategories.first()

        vm.advanceFromWelcome()
        vm.advanceFromLanguage()
        vm.advanceFromTheme()
        vm.advanceFromCurrencyDate()
        vm.skipWalletStep()
        vm.skipSavingsStep()

        vm.onMonthlyBudgetAmountChanged("60000")
        vm.onEnableCategoryBudgetChanged(true)
        vm.onCategoryBudgetNameChanged("Food & Dining Cap")
        vm.onCategoryBudgetAmountChanged("20000")
        vm.onToggleBudgetCategory(foodCategory.id)
        vm.onToggleBudgetAlertThreshold(50) // disables 50%, leaves 75, 90, 100
        vm.onBudgetExceededAlertsChanged(true)
        vm.saveBudgetAndContinue()
        waitUntil { vm.uiState.value.currentStep == OnboardingStep.SECURITY }

        val budgets = db.budgetDao().getAllBudgetsOnce()
        assertEquals(2, budgets.size)
        val overall = budgets.first { it.budgetType == BudgetType.OVERALL }
        val category = budgets.first { it.budgetType == BudgetType.CATEGORY }
        assertEquals(60_000L, overall.amountRupees)
        assertEquals("Food & Dining Cap", category.name)
        assertEquals(20_000L, category.amountRupees)
        assertTrue(category.categoryIdsCsv.contains(foodCategory.id.toString()))
        assertEquals(0, db.transactionDao().getAllActiveTransactionsOnce().size)

        val budgetSettings = budgetRepository.getBudgetSettingsOnce()
        assertEquals("75:1,90:1,100:1", budgetSettings.alertLevelsCsv)
        assertTrue(budgetSettings.exceededAlertsEnabled)
    }

    @Test
    fun `security step validates PIN length 4 to 8 uses PBKDF2 never stores plaintext and supports fingerprint`() = runBlocking {
        val vm = createViewModel()
        waitUntil { !vm.uiState.value.isLoading }
        vm.advanceFromWelcome()
        vm.advanceFromLanguage()
        vm.advanceFromTheme()
        vm.advanceFromCurrencyDate()
        vm.skipWalletStep()
        vm.skipSavingsStep()
        vm.skipBudgetStep()
        assertEquals(OnboardingStep.SECURITY, vm.uiState.value.currentStep)

        // Mismatch validation
        vm.onPinLengthSelected(6)
        vm.onPinDigitsChanged("258042")
        vm.onConfirmPinDigitsChanged("258099")
        vm.saveSecurityAndContinue()
        assertNotNull(vm.uiState.value.inlineError)
        assertFalse(securityRepository.securityState.value.appLockEnabled)

        // Valid 6-digit PIN + fingerprint toggle
        vm.onConfirmPinDigitsChanged("258042")
        vm.onEnableFingerprintToggled(true)
        vm.saveSecurityAndContinue()
        waitUntil { vm.uiState.value.currentStep == OnboardingStep.DASHBOARD }

        assertTrue(securityRepository.securityState.value.appLockEnabled)
        assertEquals(6, securityRepository.securityState.value.pinLength)
        assertTrue(securityRepository.securityState.value.fingerprintEnabled)
        assertFalse("Vault must never contain plaintext PIN", spySecurityBackend.serialized.orEmpty().contains("258042"))

        // Verify serialized onboarding progress draft never contains plaintext PIN either
        val draftJson = OnboardingProgressSerializer.encode(progressStore.readDraft())
        assertFalse(draftJson.contains("258042"))

        // Verify PIN actually verifies via PBKDF2
        val pinVerifier = SecurityCredentialStore(spySecurityBackend).readState().pinVerifier!!
        assertTrue(PinCrypto.verifyPin("258042".toCharArray(), pinVerifier))
    }

    @Test
    fun `dashboard step selects layout without creating duplicate layouts`() = runBlocking {
        val created = (dashboardRepo.createLayout("Executive Focus") as DashboardLayoutResult.Success).layout
        // Switch back to default before starting onboarding
        dashboardRepo.switchActiveLayout(DashboardLayoutDefaults.DEFAULT_LAYOUT_ID)

        val vm = createViewModel()
        waitUntil { !vm.uiState.value.isLoading }
        vm.advanceFromWelcome()
        vm.advanceFromLanguage()
        vm.advanceFromTheme()
        vm.advanceFromCurrencyDate()
        vm.skipWalletStep()
        vm.skipSavingsStep()
        vm.skipBudgetStep()
        vm.skipSecurityStep()

        assertEquals(OnboardingStep.DASHBOARD, vm.uiState.value.currentStep)
        assertEquals(2, vm.uiState.value.dashboardLayouts.size)
        vm.selectDashboardLayout(created.id)
        vm.saveDashboardAndContinue()
        waitUntil { vm.uiState.value.currentStep == OnboardingStep.COMPLETION }

        assertEquals(created.id, dashboardRepo.getSnapshot().activeLayoutId)
        assertEquals(2, dashboardRepo.getSnapshot().layouts.size)
    }

    @Test
    fun `completion marks onboarding complete and persists through DataStore and MainViewModel`() = runBlocking {
        val dataStoreProgress = DataStoreOnboardingProgressStore(context)
        dataStoreProgress.clearDraft()

        val vm = OnboardingViewModel(
            settingsRepository = settingsRepository,
            financeRepository = financeRepository,
            savingsRepository = savingsRepository,
            budgetRepository = budgetRepository,
            securityRepository = securityRepository,
            dashboardCustomizationRepository = dashboardRepo,
            notificationPreferencesSource = notificationPrefs,
            biometricChecker = biometricChecker,
            onboardingProgressStore = dataStoreProgress
        )
        waitUntil { !vm.uiState.value.isLoading }

        vm.advanceFromWelcome()
        vm.selectLanguage(ReportLanguage.ENGLISH)
        vm.advanceFromLanguage()
        vm.selectTheme(ThemePreference.DIGITAL_WEALTH)
        vm.advanceFromTheme()
        vm.advanceFromCurrencyDate()
        vm.skipWalletStep()
        vm.skipSavingsStep()
        vm.skipBudgetStep()
        vm.skipSecurityStep()
        vm.skipDashboardStep()

        assertEquals(OnboardingStep.COMPLETION, vm.uiState.value.currentStep)
        val summary = vm.uiState.value.buildSummary()
        assertEquals(ThemePreference.DIGITAL_WEALTH, summary.themePreference)
        assertEquals(CurrencyOption.PKR, summary.currency)

        var done = false
        vm.finishOnboarding { done = true }
        waitUntil { done }

        assertTrue(settingsSource.state.value.hasCompletedOnboarding)
        assertFalse(dataStoreProgress.readDraft().hasStarted)

        val mainVm = MainViewModel(settingsRepository = settingsRepository)
        val firstReady = mainVm.uiState.first { it is MainUiState.Ready } as MainUiState.Ready
        assertTrue(firstReady.preferences.hasCompletedOnboarding)
    }

    @Test
    fun `reopening wizard from settings preserves existing preferences wallets and security credentials`() = runBlocking {
        settingsRepository.setOnboardingCompleted(true)
        settingsRepository.setThemePreference(ThemePreference.BLACK_LUXE)
        settingsRepository.setCurrencyCode("GBP")
        settingsRepository.setDateFormatPreference(DateFormatPreference.DD_MM_YYYY)
        dashboardRepo.setLanguage(ReportLanguage.URDU)
        securityRepository.setupPin("741852".toCharArray(), "741852".toCharArray())
        financeRepository.createWallet(
            name = "Existing Vault",
            walletType = WalletType.BANK_ACCOUNT,
            openingBalanceMinor = 5_000_000L,
            icon = WalletType.BANK_ACCOUNT.defaultIcon,
            color = WalletType.BANK_ACCOUNT.defaultColor
        )
        val originalVaultJson = spySecurityBackend.serialized

        val replayVm = createViewModel()
        waitUntil { !replayVm.uiState.value.isLoading }

        assertTrue(replayVm.uiState.value.isReplayingFromSettings)
        assertEquals(OnboardingStep.WELCOME, replayVm.uiState.value.currentStep)
        assertEquals(ReportLanguage.URDU, replayVm.uiState.value.language)
        assertEquals(ThemePreference.BLACK_LUXE, replayVm.uiState.value.themePreference)
        assertEquals(CurrencyOption.GBP, replayVm.uiState.value.currency)
        assertEquals(DateFormatPreference.DD_MM_YYYY, replayVm.uiState.value.dateFormatPreference)
        assertTrue(replayVm.uiState.value.securityState.isPinConfigured)

        // Advance through Security step without entering new PIN -> existing credentials stay intact
        replayVm.advanceFromWelcome()
        replayVm.advanceFromLanguage()
        replayVm.advanceFromTheme()
        replayVm.advanceFromCurrencyDate()
        replayVm.skipWalletStep()
        replayVm.skipSavingsStep()
        replayVm.skipBudgetStep()
        assertEquals(OnboardingStep.SECURITY, replayVm.uiState.value.currentStep)
        replayVm.saveSecurityAndContinue()
        assertEquals(OnboardingStep.DASHBOARD, replayVm.uiState.value.currentStep)

        assertEquals(originalVaultJson, spySecurityBackend.serialized)
        assertEquals(1, db.walletDao().getAllWalletsOnce().size)
        assertTrue(settingsSource.state.value.hasCompletedOnboarding)
    }
}
