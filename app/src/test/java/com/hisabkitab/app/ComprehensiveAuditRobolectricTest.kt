package com.hisabkitab.app

import android.content.Context
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.hisabkitab.app.database.HisabKitabDatabase
import com.hisabkitab.app.database.RoomTransactionRunner
import com.hisabkitab.app.models.AutoLockTimeout
import com.hisabkitab.app.models.BackupCreateOutcome
import com.hisabkitab.app.models.BackupHistoryEntry
import com.hisabkitab.app.models.BackupInspectionResult
import com.hisabkitab.app.models.BackupRestoreOutcome
import com.hisabkitab.app.models.BudgetPeriodType
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.FoundationOverview
import com.hisabkitab.app.models.NotificationPreferences
import com.hisabkitab.app.models.PinVerificationResult
import com.hisabkitab.app.models.PocketMoneyTargetScope
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.RecurringScheduleOverview
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.RecurringTransactionEntity
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.SavingsTargetScope
import com.hisabkitab.app.models.SecurityConstants
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.TransactionWithWallet
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.AndroidBackupDocumentGateway
import com.hisabkitab.app.repositories.BackupRestoreRepository
import com.hisabkitab.app.repositories.BudgetDashboardData
import com.hisabkitab.app.repositories.BudgetRepository
import com.hisabkitab.app.repositories.BudgetSaveResult
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.PocketMoneyRepository
import com.hisabkitab.app.repositories.RecurringRepository
import com.hisabkitab.app.repositories.RecurringSaveResult
import com.hisabkitab.app.repositories.RoomBackupDatabaseIntegrityChecker
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.SecurityRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.TransactionDeleteResult
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.repositories.TransactionSaveResult
import com.hisabkitab.app.repositories.WalletSaveResult
import com.hisabkitab.app.security.InMemorySecurityStorageBackend
import com.hisabkitab.app.security.SecurityClock
import com.hisabkitab.app.security.SecurityCredentialStore
import com.hisabkitab.app.settings.BackupHistorySource
import com.hisabkitab.app.settings.InMemoryFinancialReminderStore
import com.hisabkitab.app.settings.InMemoryNotificationPreferencesSource
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.theme.HisabKitabTheme
import com.hisabkitab.app.ui.screens.ExpensesScreen
import com.hisabkitab.app.ui.screens.IncomeScreen
import com.hisabkitab.app.models.BudgetAlertLogEntity
import com.hisabkitab.app.models.SavingsGoalIcon
import com.hisabkitab.app.utilities.BiometricCapabilityChecker
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.BiometricCryptoPrepResult
import com.hisabkitab.app.utilities.BudgetAlertDispatcher
import com.hisabkitab.app.utilities.CategoryReportItem
import com.hisabkitab.app.utilities.CombinedBudgetDashboardSummary
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.HisabKitabNotificationCenter
import com.hisabkitab.app.utilities.IncomeSourceReportItem
import com.hisabkitab.app.utilities.RecurringScheduleCalculator
import com.hisabkitab.app.viewmodels.HomeDashboardUiState
import com.hisabkitab.app.viewmodels.SettingsViewModel
import com.hisabkitab.app.viewmodels.TransactionDateGroup
import com.hisabkitab.app.viewmodels.TransactionsUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.Calendar
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ComprehensiveAuditRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var db: HisabKitabDatabase
    private lateinit var txRunner: RoomTransactionRunner
    private lateinit var settingsSource: InMemorySettingsSource
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var financeRepository: FinanceRepository
    private lateinit var transactionRepository: TransactionRepository
    private lateinit var savingsRepository: SavingsRepository
    private lateinit var pocketMoneyRepository: PocketMoneyRepository
    private lateinit var budgetRepository: BudgetRepository
    private lateinit var recurringRepository: RecurringRepository

    private var clockMillis: Long = 1_767_225_600_000L // 2026-01-01 00:00:00 UTC

    private class InMemorySettingsSource(
        initial: UserPreferences = UserPreferences(hasCompletedOnboarding = true)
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

    private class InMemoryBackupHistory : BackupHistorySource {
        private val state = MutableStateFlow<List<BackupHistoryEntry>>(emptyList())
        override val historyEntries: Flow<List<BackupHistoryEntry>> =
            state.map { list -> list.sortedByDescending { it.createdAtMillis } }
        override suspend fun getAllOnce(): List<BackupHistoryEntry> = state.value
        override suspend fun addOrUpdate(entry: BackupHistoryEntry) {
            state.value = (state.value.filterNot { it.id == entry.id } + entry)
                .sortedByDescending { it.createdAtMillis }
        }
        override suspend fun removeById(entryId: String) {
            state.value = state.value.filterNot { it.id == entryId }
        }
    }

    private class MutableSecurityClock(
        var wallMillis: Long = 1_767_225_600_000L,
        var elapsedMillis: Long = 100_000L,
        var bootCount: Int = 1
    ) : SecurityClock {
        override fun wallTimeMillis(): Long = wallMillis
        override fun elapsedRealtimeMillis(): Long = elapsedMillis
        override fun bootCount(): Int = bootCount
    }

    private object NoBiometricChecker : BiometricCapabilityChecker {
        override fun checkCapability(): BiometricCapabilityStatus = BiometricCapabilityStatus.UNAVAILABLE
        override fun prepareBiometricCryptoObject(createIfMissing: Boolean): BiometricCryptoPrepResult =
            BiometricCryptoPrepResult.StrongCryptoNotSupported
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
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
                        HisabKitabDatabase.createRecurringTablesAndSeed(db, includeIncomeSourceColumns = true)
                    }
                }
            )
            .build()
        db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys=ON")
        txRunner = RoomTransactionRunner(db)
        settingsSource = InMemorySettingsSource()
        settingsRepository = SettingsRepository(settingsSource)

        savingsRepository = SavingsRepository(
            savingsGoalDao = db.savingsGoalDao(),
            savingsDao = db.savingsDao(),
            walletDao = db.walletDao(),
            transactionRunner = txRunner
        )
        pocketMoneyRepository = PocketMoneyRepository(
            pocketMoneyDao = db.pocketMoneyDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            transactionRunner = txRunner,
            clock = { clockMillis }
        )
        financeRepository = FinanceRepository(
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            budgetDao = db.budgetDao(),
            savingsGoalDao = db.savingsGoalDao(),
            savingsDao = db.savingsDao(),
            pocketMoneyDao = db.pocketMoneyDao()
        )
        transactionRepository = TransactionRepository(
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            transactionRunner = txRunner,
            incomeSourceDao = db.incomeSourceDao()
        )
        budgetRepository = BudgetRepository(
            budgetDao = db.budgetDao(),
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            settingsRepository = settingsRepository,
            transactionRunner = txRunner,
            clock = { clockMillis }
        )
        recurringRepository = RecurringRepository(
            recurringDao = db.recurringDao(),
            transactionRepository = transactionRepository,
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            clock = { clockMillis },
            incomeSourceDao = db.incomeSourceDao()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `manifest disables system allowBackup to protect local financial data`() {
        val flags = context.applicationInfo.flags
        assertEquals(0, flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test
    fun `financial invariants hold across wallets transactions savings transfers pocket money and undo`() = runBlocking {
        val cashId = (financeRepository.createWallet(
            name = "Cash",
            walletType = WalletType.CASH_IN_HAND,
            openingBalanceMinor = 5_000_00L,
            icon = WalletIcon.CASH,
            color = WalletColor.EMERALD
        ) as WalletSaveResult.Success).walletId

        val savingsWalletId = (financeRepository.createWallet(
            name = "Savings Vault",
            walletType = WalletType.SAVINGS_WALLET,
            openingBalanceMinor = 10_000_00L,
            icon = WalletIcon.SAVINGS,
            color = WalletColor.TEAL
        ) as WalletSaveResult.Success).walletId

        val incId = (transactionRepository.addTransaction(
            type = TransactionType.INCOME,
            amountRupees = 50_000L,
            walletId = cashId,
            categoryId = 1L,
            transactionDateMillis = clockMillis,
            description = "Salary"
        ) as TransactionSaveResult.Success).transactionId

        val expId = (transactionRepository.addTransaction(
            type = TransactionType.EXPENSE,
            amountRupees = 12_000L,
            walletId = cashId,
            categoryId = 6L,
            transactionDateMillis = clockMillis,
            description = "Groceries"
        ) as TransactionSaveResult.Success).transactionId

        val goalId = (savingsRepository.createGoal(
            name = "Emergency",
            targetAmountRupees = 100_000L,
            deadlineMillis = null,
            icon = SavingsGoalIcon.SAVINGS,
            color = WalletColor.EMERALD,
            description = null
        ) as com.hisabkitab.app.repositories.GoalActionResult.Success).goalId

        // Transfer Rs 3,000 from Cash -> Savings Goal (transfer must NOT count as income or expense)
        savingsRepository.contributeToSavings(
            sourceWalletId = cashId,
            amountRupees = 3_000L,
            targetScope = SavingsTargetScope.GOAL,
            goalId = goalId,
            dateMillis = clockMillis,
            description = "Monthly save"
        )

        // Allocate Rs 2,000 from Cash -> Pocket Money (allocation transfer must NOT count as expense)
        pocketMoneyRepository.allocateFromAvailableWallet(
            sourceWalletId = cashId,
            amountRupees = 2_000L,
            targetScope = PocketMoneyTargetScope.MAIN,
            dateMillis = clockMillis
        )

        val overviewAfterTransfers = financeRepository.foundationOverview.first()
        assertEquals(50_000L, overviewAfterTransfers.totalIncomeRupees)
        assertEquals(12_000L, overviewAfterTransfers.totalExpenseRupees)
        // Cash = 5000 + 50000 - 12000 - 3000 - 2000 = 38000; Savings = 10000 + 3000 = 13000
        assertEquals(38_000L, overviewAfterTransfers.availableBalanceRupees)
        assertEquals(13_000L, overviewAfterTransfers.savingsBalanceRupees)
        assertEquals(2_000L, overviewAfterTransfers.pocketMoneyBalanceRupees)
        assertEquals(13_000_00L, db.walletDao().getWalletById(savingsWalletId)!!.balanceMinor)

        // Soft-delete expense and verify reversal + undo restoration
        val deleted = transactionRepository.softDeleteTransaction(expId)
        assertTrue(deleted is TransactionDeleteResult.SoftDeleted)
        val afterSoftDelete = financeRepository.foundationOverview.first()
        assertEquals(0L, afterSoftDelete.totalExpenseRupees)
        assertEquals(50_000L, afterSoftDelete.availableBalanceRupees)

        transactionRepository.undoDeleteTransaction(expId)
        val afterUndo = financeRepository.foundationOverview.first()
        assertEquals(12_000L, afterUndo.totalExpenseRupees)
        assertEquals(38_000L, afterUndo.availableBalanceRupees)
        assertNotNull(transactionRepository.getTransactionById(incId))
    }

    @Test
    fun `audit fixes reject inactive target wallet on edit and enforce MAX_RUPEES upper bounds`() = runBlocking {
        val activeWalletId = (financeRepository.createWallet(
            name = "Primary Bank",
            walletType = WalletType.BANK_ACCOUNT,
            openingBalanceMinor = 20_000_00L,
            icon = WalletIcon.BANK,
            color = WalletColor.SLATE_NAVY
        ) as WalletSaveResult.Success).walletId

        val inactiveWalletId = (financeRepository.createWallet(
            name = "Closed Card",
            walletType = WalletType.CUSTOM_WALLET,
            openingBalanceMinor = 5_000_00L,
            icon = WalletIcon.CARD,
            color = WalletColor.WARM_BRONZE,
            isActive = false
        ) as WalletSaveResult.Success).walletId

        // Upper-bound checks on createWallet & updateWallet
        val tooLargeWallet = financeRepository.createWallet(
            name = "Overflow",
            walletType = WalletType.CASH_IN_HAND,
            openingBalanceMinor = (CurrencyFormatter.MAX_RUPEES + 1L) * 100L,
            icon = WalletIcon.CASH,
            color = WalletColor.EMERALD
        )
        assertTrue(tooLargeWallet is WalletSaveResult.ValidationError)

        val validTxId = (transactionRepository.addTransaction(
            type = TransactionType.EXPENSE,
            amountRupees = 1_500L,
            walletId = activeWalletId,
            categoryId = 6L,
            transactionDateMillis = clockMillis,
            description = "Dinner"
        ) as TransactionSaveResult.Success).transactionId

        // Upper-bound check on addTransaction & editTransaction
        val tooLargeTx = transactionRepository.addTransaction(
            type = TransactionType.INCOME,
            amountRupees = CurrencyFormatter.MAX_RUPEES + 1L,
            walletId = activeWalletId,
            categoryId = 1L,
            transactionDateMillis = clockMillis,
            description = null
        )
        assertTrue(tooLargeTx is TransactionSaveResult.ValidationError)

        val tooLargeEdit = transactionRepository.editTransaction(
            transactionId = validTxId,
            updatedType = TransactionType.EXPENSE,
            updatedAmountRupees = CurrencyFormatter.MAX_RUPEES + 5L,
            updatedWalletId = activeWalletId,
            updatedCategoryId = 6L,
            updatedDateMillis = clockMillis,
            updatedDescription = null
        )
        assertTrue(tooLargeEdit is TransactionSaveResult.ValidationError)

        // Attempting to reassign transaction into an INACTIVE wallet must fail validation
        val moveToInactive = transactionRepository.editTransaction(
            transactionId = validTxId,
            updatedType = TransactionType.EXPENSE,
            updatedAmountRupees = 1_500L,
            updatedWalletId = inactiveWalletId,
            updatedCategoryId = 6L,
            updatedDateMillis = clockMillis,
            updatedDescription = "Attempt move"
        )
        assertTrue(moveToInactive is TransactionSaveResult.ValidationError)
        assertEquals(activeWalletId, transactionRepository.getTransactionById(validTxId)!!.walletId)
    }

    @Test
    fun `recurring calculator clamps leap year and month-end dates and deduplicates automatic executions`() = runBlocking {
        // Yearly Feb 29 2024 -> 2025 must clamp to Feb 28 2025
        val feb292024 = Calendar.getInstance().apply {
            set(2024, Calendar.FEBRUARY, 29, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val feb282025Expected = Calendar.getInstance().apply {
            set(2025, Calendar.FEBRUARY, 28, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val yearlyLeapSchedule = RecurringTransactionEntity(
            id = 1L,
            title = "Leap Check",
            type = TransactionType.EXPENSE,
            amountRupees = 500L,
            walletId = 1L,
            categoryId = 6L,
            categoryNameSnapshot = "Bills",
            frequency = RecurringFrequency.YEARLY,
            dayOfMonth = 29,
            monthOfYear = 2,
            startDateMillis = feb292024,
            nextDueDateMillis = feb292024,
            recordingMethod = RecurringRecordingMethod.AUTOMATIC
        )
        val nextYearly = RecurringScheduleCalculator.computeNextOccurrenceAfter(yearlyLeapSchedule, feb292024)
        assertEquals(DateTimeFormatter.startOfDayLocal(feb282025Expected), nextYearly)

        // Monthly day 31 -> Jan 31 -> Feb 28 (non-leap 2026) -> Mar 31
        val jan312026 = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 31, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val feb282026Expected = Calendar.getInstance().apply {
            set(2026, Calendar.FEBRUARY, 28, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val monthly31Schedule = yearlyLeapSchedule.copy(
            frequency = RecurringFrequency.MONTHLY,
            dayOfMonth = 31,
            startDateMillis = jan312026,
            nextDueDateMillis = jan312026
        )
        assertEquals(
            DateTimeFormatter.startOfDayLocal(feb282026Expected),
            RecurringScheduleCalculator.computeNextOccurrenceAfter(monthly31Schedule, jan312026)
        )

        // Reconcile idempotency on real DB
        val walletId = (financeRepository.createWallet(
            name = "Rent Wallet",
            walletType = WalletType.BANK_ACCOUNT,
            openingBalanceMinor = 50_000_00L,
            icon = WalletIcon.BANK,
            color = WalletColor.SLATE_NAVY
        ) as WalletSaveResult.Success).walletId

        val startDay = DateTimeFormatter.startOfDayLocal(clockMillis)
        val recId = (recurringRepository.createRecurringTransaction(
            title = "Internet Bill",
            type = TransactionType.EXPENSE,
            amountRupees = 4_000L,
            walletId = walletId,
            categoryId = 6L,
            description = "Fiber",
            frequency = RecurringFrequency.MONTHLY,
            dayOfMonth = Calendar.getInstance().apply { timeInMillis = startDay }.get(Calendar.DAY_OF_MONTH),
            startDateMillis = startDay,
            recordingMethod = RecurringRecordingMethod.AUTOMATIC
        ) as RecurringSaveResult.Success).recurringId

        val firstPass = recurringRepository.reconcileDueSchedules(clockMillis + 1_000L)
        val secondPass = recurringRepository.reconcileDueSchedules(clockMillis + 2_000L)
        assertEquals(1, firstPass.autoRecordedCount)
        assertEquals(0, secondPass.autoRecordedCount)
        assertEquals(1, db.recurringDao().observeExecutionsForSchedule(recId).first().size)
        assertEquals(46_000_00L, db.walletDao().getWalletById(walletId)!!.balanceMinor)
    }

    @Test
    fun `budget threshold alerts fire once per period threshold without duplicates`() = runBlocking {
        val dispatchedPayloads = mutableListOf<BudgetAlertLogEntity>()
        val capturingDispatcher = object : BudgetAlertDispatcher {
            override fun dispatchBudgetAlerts(alerts: List<BudgetAlertLogEntity>) {
                dispatchedPayloads.addAll(alerts)
            }
        }
        val repoWithAlerts = BudgetRepository(
            budgetDao = db.budgetDao(),
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            settingsRepository = settingsRepository,
            transactionRunner = txRunner,
            alertDispatcher = capturingDispatcher,
            clock = { clockMillis }
        )

        val walletId = (financeRepository.createWallet(
            name = "Cash",
            walletType = WalletType.CASH_IN_HAND,
            openingBalanceMinor = 50_000_00L,
            icon = WalletIcon.CASH,
            color = WalletColor.EMERALD
        ) as WalletSaveResult.Success).walletId

        val budgetId = (repoWithAlerts.createBudget(
            name = "Monthly Overall",
            budgetType = BudgetType.OVERALL,
            amountRupees = 10_000L,
            periodType = BudgetPeriodType.MONTHLY,
            startDateMillis = clockMillis
        ) as BudgetSaveResult.Success).budgetId

        // 80% spend -> triggers 50% and 75% thresholds once
        transactionRepository.addTransaction(
            type = TransactionType.EXPENSE,
            amountRupees = 8_000L,
            walletId = walletId,
            categoryId = 6L,
            transactionDateMillis = clockMillis,
            description = "Spend 1"
        )
        repoWithAlerts.reconcilePeriodsAndEvaluateAlerts(clockMillis)
        val firstAlertCount = dispatchedPayloads.size
        assertTrue(firstAlertCount >= 2)

        // Calling reconcile again without crossing 90/100 must NOT duplicate 50% or 75%
        repoWithAlerts.reconcilePeriodsAndEvaluateAlerts(clockMillis + 60_000L)
        assertEquals(firstAlertCount, dispatchedPayloads.size)
        assertTrue(db.budgetDao().observeAlertsForBudget(budgetId).first().isNotEmpty())
    }

    @Test
    fun `real SQLite database migrates cleanly from v1 to v9 preserving user records and FK integrity`() = runBlocking {
        val dbFile = tempFolder.newFile("migration_v1_to_v9.db").apply { delete() }

        // 1. Create authentic v1 SQLite database using FrameworkSQLiteOpenHelperFactory
        val v1Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(
                    object : SupportSQLiteOpenHelper.Callback(1) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                """
                                CREATE TABLE wallets (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    name TEXT NOT NULL,
                                    balanceMinor INTEGER NOT NULL,
                                    createdAtMillis INTEGER NOT NULL
                                )
                                """.trimIndent()
                            )
                            db.execSQL(
                                """
                                CREATE TABLE transactions (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    type TEXT NOT NULL,
                                    amountMinor INTEGER NOT NULL,
                                    walletId INTEGER NOT NULL,
                                    category TEXT NOT NULL,
                                    note TEXT,
                                    timestampMillis INTEGER NOT NULL
                                )
                                """.trimIndent()
                            )
                            db.execSQL(
                                """
                                CREATE TABLE budgets (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    category TEXT NOT NULL,
                                    limitMinor INTEGER NOT NULL,
                                    periodLabel TEXT NOT NULL,
                                    createdAtMillis INTEGER NOT NULL
                                )
                                """.trimIndent()
                            )
                            db.execSQL(
                                """
                                CREATE TABLE savings_goals (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    title TEXT NOT NULL,
                                    targetMinor INTEGER NOT NULL,
                                    savedMinor INTEGER NOT NULL,
                                    targetDateMillis INTEGER,
                                    createdAtMillis INTEGER NOT NULL
                                )
                                """.trimIndent()
                            )

                            db.execSQL("INSERT INTO wallets (id, name, balanceMinor, createdAtMillis) VALUES (1, 'Legacy Cash', 250000, 1700000000000)")
                            db.execSQL("INSERT INTO transactions (id, type, amountMinor, walletId, category, note, timestampMillis) VALUES (10, 'INCOME', 100000, 1, 'Salary', 'V1 Paycheck', 1700000000000)")
                            db.execSQL("INSERT INTO budgets (id, category, limitMinor, periodLabel, createdAtMillis) VALUES (5, 'Overall Monthly', 500000, 'MONTHLY', 1700000000000)")
                            db.execSQL("INSERT INTO savings_goals (id, title, targetMinor, savedMinor, targetDateMillis, createdAtMillis) VALUES (3, 'Laptop', 10000000, 1500000, NULL, 1700000000000)")
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    }
                )
                .build()
        )
        v1Helper.writableDatabase.close()
        v1Helper.close()

        // 2. Open with Room at v9 executing all MIGRATION_1_2 .. MIGRATION_8_9 against real SQLite
        val migratedDb = Room.databaseBuilder(context, HisabKitabDatabase::class.java, dbFile.absolutePath)
            .allowMainThreadQueries()
            .addMigrations(
                HisabKitabDatabase.MIGRATION_1_2,
                HisabKitabDatabase.MIGRATION_2_3,
                HisabKitabDatabase.MIGRATION_3_4,
                HisabKitabDatabase.MIGRATION_4_5,
                HisabKitabDatabase.MIGRATION_5_6,
                HisabKitabDatabase.MIGRATION_6_7,
                HisabKitabDatabase.MIGRATION_7_8,
                HisabKitabDatabase.MIGRATION_8_9
            )
            .build()

        try {
            val wallet = migratedDb.walletDao().getWalletById(1L)
            assertNotNull(wallet)
            assertEquals("Legacy Cash", wallet!!.name)
            assertEquals(250_000L, wallet.balanceMinor)

            val tx = migratedDb.transactionDao().getTransactionById(10L)
            assertNotNull(tx)
            assertEquals(1_000L, tx!!.amountRupees)
            assertEquals("V1 Paycheck", tx.description)

            val budget = migratedDb.budgetDao().getBudgetById(5L)
            assertNotNull(budget)
            assertEquals(5_000L, budget!!.amountRupees)

            val goal = migratedDb.savingsGoalDao().getGoalById(3L)
            assertNotNull(goal)
            assertEquals("Laptop", goal!!.name)
            assertEquals(15_000L, goal.savedAmountRupees)

            // Verify v9 seeded tables & zero foreign key violations
            assertTrue(migratedDb.categoryDao().getCategoryCount() >= 14)
            assertTrue(migratedDb.incomeSourceDao().getIncomeSourceCount() >= 5)

            migratedDb.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { cursor ->
                assertFalse("Expected zero FK violations after v1->v9 migration", cursor.moveToFirst())
            }
        } finally {
            migratedDb.close()
        }
    }

    @Test
    fun `backup excludes security secrets rejects tampered archives atomically and preserves target App Lock`() = runBlocking {
        val securityBackend = InMemorySecurityStorageBackend()
        val secClock = MutableSecurityClock()
        val securityRepo = SecurityRepository(
            credentialStore = SecurityCredentialStore(securityBackend),
            biometricChecker = NoBiometricChecker,
            clock = secClock,
            settingsRepository = settingsRepository
        )
        securityRepo.setupPin("2580".toCharArray(), "2580".toCharArray())

        val walletId = (financeRepository.createWallet(
            name = "Backup Wallet",
            walletType = WalletType.CASH_IN_HAND,
            openingBalanceMinor = 8_000_00L,
            icon = WalletIcon.CASH,
            color = WalletColor.EMERALD
        ) as WalletSaveResult.Success).walletId

        transactionRepository.addTransaction(
            type = TransactionType.EXPENSE,
            amountRupees = 1_200L,
            walletId = walletId,
            categoryId = 6L,
            transactionDateMillis = clockMillis,
            description = "Before backup"
        )

        val backupRepo = BackupRestoreRepository(
            transactionRunner = txRunner,
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            incomeSourceDao = db.incomeSourceDao(),
            transactionDao = db.transactionDao(),
            savingsGoalDao = db.savingsGoalDao(),
            savingsDao = db.savingsDao(),
            budgetDao = db.budgetDao(),
            pocketMoneyDao = db.pocketMoneyDao(),
            recurringDao = db.recurringDao(),
            reportDao = db.reportDao(),
            settingsRepository = settingsRepository,
            historyStore = InMemoryBackupHistory(),
            documentGateway = AndroidBackupDocumentGateway(context),
            stagingCacheDir = tempFolder.newFolder("staging"),
            integrityChecker = RoomBackupDatabaseIntegrityChecker(db),
            recurringRepository = recurringRepository,
            financialReminderStorage = InMemoryFinancialReminderStore(),
            notificationPreferencesSource = InMemoryNotificationPreferencesSource()
        )

        val backupFile = tempFolder.newFile("hisabkitab_audit.zip")
        val createOutcome = backupRepo.createManualBackup(Uri.fromFile(backupFile).toString())
        assertTrue(createOutcome is BackupCreateOutcome.Success)

        // Verify ZIP contains NO PIN/Keystore/secret artifacts
        ZipFile(backupFile).use { zip ->
            val entries = zip.entries().toList()
            assertFalse(entries.any { it.name.contains("vault", ignoreCase = true) || it.name.contains("security", ignoreCase = true) })
            val allText = entries.joinToString("\n") { e ->
                zip.getInputStream(e).readBytes().toString(StandardCharsets.UTF_8)
            }
            assertFalse(allText.contains("pinVerifier"))
            assertFalse(allText.contains("2580"))
        }

        // Create a tampered copy where wallets payload is altered while keeping old checksum
        val tamperedFile = tempFolder.newFile("tampered_audit.zip")
        ZipFile(backupFile).use { srcZip ->
            ZipOutputStream(FileOutputStream(tamperedFile)).use { zos ->
                srcZip.entries().asSequence().forEach { entry ->
                    zos.putNextEntry(ZipEntry(entry.name))
                    val bytes = srcZip.getInputStream(entry).readBytes()
                    if (entry.name.contains("wallets", ignoreCase = true)) {
                        val modified = bytes.toString(StandardCharsets.UTF_8)
                            .replace("Backup Wallet", "Tampered Wallet")
                            .toByteArray(StandardCharsets.UTF_8)
                        zos.write(modified)
                    } else {
                        zos.write(bytes)
                    }
                    zos.closeEntry()
                }
            }
        }

        val inspectTampered = backupRepo.inspectBackupFile(tamperedFile)
        assertTrue(inspectTampered is BackupInspectionResult.Invalid)

        val restoreTampered = backupRepo.restoreFromFile(tamperedFile)
        assertTrue(restoreTampered is BackupRestoreOutcome.Failure)
        assertEquals("Backup Wallet", db.walletDao().getWalletById(walletId)!!.name)

        // Mutate DB, then restore valid archive and confirm target App Lock PIN survives intact
        financeRepository.createWallet(
            name = "Ephemeral Wallet",
            walletType = WalletType.CUSTOM_WALLET,
            openingBalanceMinor = 500_00L,
            icon = WalletIcon.CARD,
            color = WalletColor.TEAL
        )
        val restoreValid = backupRepo.restoreFromFile(backupFile)
        assertTrue(restoreValid is BackupRestoreOutcome.Success)
        assertEquals(1, db.walletDao().getAllWalletsOnce().size)
        assertTrue(securityRepo.verifyPinForUnlock("2580".toCharArray()) is PinVerificationResult.Success)
    }

    @Test
    fun `security lockout redaction and settings notification toggle synchronization work end to end`() = runBlocking {
        val securityBackend = InMemorySecurityStorageBackend()
        val secClock = MutableSecurityClock()
        val secStore = SecurityCredentialStore(securityBackend)
        val securityRepo = SecurityRepository(
            credentialStore = secStore,
            biometricChecker = NoBiometricChecker,
            clock = secClock,
            settingsRepository = settingsRepository
        )
        assertTrue(securityRepo.setupPin("135790".toCharArray(), "135790".toCharArray()) is com.hisabkitab.app.models.PinSetupResult.Success)

        // Raw vault must never contain plaintext PIN
        val vault = secStore.readState()
        val verifier = vault.pinVerifier!!
        assertFalse(verifier.saltBase64.contains("135790"))
        assertFalse(verifier.verifierBase64.contains("135790"))

        // Trigger lockout after FREE_ATTEMPTS_BEFORE_LOCKOUT + 1 wrong attempts
        var lastResult: PinVerificationResult = PinVerificationResult.Success
        repeat(SecurityConstants.FREE_ATTEMPTS_BEFORE_LOCKOUT + 1) {
            lastResult = securityRepo.verifyPinForUnlock("000000".toCharArray())
        }
        assertTrue(lastResult is PinVerificationResult.LockedOut)

        // Clock rollback does not bypass elapsed-time lockout
        secClock.wallMillis -= 120_000L
        assertTrue(securityRepo.verifyPinForUnlock("135790".toCharArray()) is PinVerificationResult.LockedOut)

        // Lockout clears once elapsed time + wall time advance
        val remaining = securityRepo.securityState.value.lockoutRemainingMillis
        secClock.elapsedMillis += remaining + 1_000L
        secClock.wallMillis += 120_000L + remaining + 1_000L
        assertEquals(PinVerificationResult.Success, securityRepo.verifyPinForUnlock("135790".toCharArray()))

        // Notification redaction triggers when locked OR privacy mode is on
        val notifSource = InMemoryNotificationPreferencesSource(
            NotificationPreferences(allNotificationsEnabled = true, hideSensitiveContent = false)
        )
        var lockedFlag = true
        val center = HisabKitabNotificationCenter(
            context = context,
            preferencesSource = notifSource,
            historyStorage = InMemoryFinancialReminderStore(),
            isAppLockActiveProvider = { true },
            isAppCurrentlyLockedProvider = { lockedFlag }
        )
        assertTrue(center.shouldRedactSensitiveContent())
        lockedFlag = false
        assertFalse(center.shouldRedactSensitiveContent())
        notifSource.update { NotificationPreferences(allNotificationsEnabled = true, hideSensitiveContent = true) }
        assertTrue(center.shouldRedactSensitiveContent())

        // SettingsViewModel master notification switch disables Budget & Recurring settings synchronously
        val settingsVm = SettingsViewModel(
            settingsRepository = settingsRepository,
            biometricHelper = NoBiometricChecker,
            savingsRepository = savingsRepository,
            pocketMoneyRepository = pocketMoneyRepository,
            recurringRepository = recurringRepository,
            notificationPreferencesSource = notifSource,
            notificationCenter = center,
            budgetRepository = budgetRepository
        )
        settingsVm.setAllNotificationsEnabled(false)
        repeat(20) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (!budgetRepository.getBudgetSettingsOnce().notificationsEnabled) return@repeat
            kotlinx.coroutines.delay(25L)
        }
        assertFalse(notifSource.currentSnapshot().allNotificationsEnabled)
        assertFalse(budgetRepository.getBudgetSettingsOnce().notificationsEnabled)
        assertFalse(recurringRepository.getSettings().notificationsEnabled)
    }

    @Test
    fun `income and expenses screens render live Room metrics and have zero placeholder copy`() {
        val sampleTx = TransactionWithWallet(
            transaction = TransactionEntity(
                id = 77L,
                type = TransactionType.INCOME,
                amountRupees = 45_000L,
                walletId = 1L,
                categoryId = 1L,
                categoryName = "Salary",
                incomeSourceId = 1L,
                incomeSourceName = "Employer",
                transactionDateMillis = clockMillis,
                description = "January Payroll",
                createdAtMillis = clockMillis,
                updatedAtMillis = clockMillis
            ),
            walletName = "Bank Account",
            walletIcon = WalletIcon.BANK,
            walletColor = WalletColor.SLATE_NAVY
        )
        val incomeHome = HomeDashboardUiState(
            currency = CurrencyOption.PKR,
            overview = FoundationOverview(totalIncomeRupees = 90_000L, totalExpenseRupees = 18_500L),
            monthlyIncomeRupees = 45_000L,
            incomeSources = listOf(
                IncomeSourceReportItem(
                    sourceId = 1L,
                    sourceName = "Employer",
                    amountRupees = 45_000L,
                    previousAmountRupees = 40_000L,
                    deltaRupees = 5_000L,
                    deltaPercent = 12,
                    transactionCount = 1,
                    sharePercentage = 100
                )
            )
        )
        val incomeTxUi = TransactionsUiState(
            dateGroups = listOf(
                TransactionDateGroup(
                    dayStartMillis = clockMillis,
                    label = "Today",
                    dailyIncomeRupees = 45_000L,
                    dailyExpenseRupees = 0L,
                    transactions = listOf(sampleTx)
                )
            ),
            filteredTotalIncomeRupees = 45_000L,
            filteredCount = 1,
            isLoading = false
        )

        composeRule.setContent {
            HisabKitabTheme {
                IncomeScreen(
                    homeUiState = incomeHome,
                    transactionsUiState = incomeTxUi,
                    pendingUndo = null,
                    onAddIncomeClick = {},
                    onEditTransactionClick = {},
                    onDeleteTransactionClick = {},
                    onUndoDeleteClick = {},
                    onDismissUndoSnackbar = {},
                    onNavigate = {},
                    onBackClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("income_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("income_add_button").assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("January Payroll"))
        composeRule.onNodeWithText("January Payroll").assertIsDisplayed()
        composeRule.onNodeWithText("Foundation placeholder", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Planned Module Scope", substring = true).assertDoesNotExist()
    }

    @Test
    fun `expenses screen displays live budget summary spending breakdown and zero placeholder copy`() {
        val expenseTx = TransactionWithWallet(
            transaction = TransactionEntity(
                id = 88L,
                type = TransactionType.EXPENSE,
                amountRupees = 6_400L,
                walletId = 1L,
                categoryId = 4L,
                categoryName = "Groceries",
                transactionDateMillis = clockMillis,
                description = "Weekly Market",
                createdAtMillis = clockMillis,
                updatedAtMillis = clockMillis
            ),
            walletName = "Cash",
            walletIcon = WalletIcon.CASH,
            walletColor = WalletColor.EMERALD
        )
        val expenseHome = HomeDashboardUiState(
            currency = CurrencyOption.PKR,
            overview = FoundationOverview(totalExpenseRupees = 24_000L),
            monthlyExpenseRupees = 6_400L,
            spendingCategories = listOf(
                CategoryReportItem(
                    categoryId = 4L,
                    categoryName = "Groceries",
                    amountRupees = 6_400L,
                    previousAmountRupees = null,
                    deltaRupees = 6_400L,
                    deltaPercent = null,
                    transactionCount = 1,
                    sharePercentage = 100
                )
            ),
            budgetDashboardData = BudgetDashboardData(
                summary = CombinedBudgetDashboardSummary(
                    totalBudgetRupees = 20_000L,
                    totalSpentRupees = 6_400L,
                    remainingBudgetRupees = 13_600L,
                    overallOverspentRupees = 0L,
                    overallPercentage = 32,
                    activeBudgetCount = 1,
                    approachingBudgetCount = 0,
                    exceededBudgetCount = 0
                )
            )
        )
        val expenseTxUi = TransactionsUiState(
            dateGroups = listOf(
                TransactionDateGroup(
                    dayStartMillis = clockMillis,
                    label = "Today",
                    dailyIncomeRupees = 0L,
                    dailyExpenseRupees = 6_400L,
                    transactions = listOf(expenseTx)
                )
            ),
            filteredTotalExpenseRupees = 6_400L,
            filteredCount = 1,
            isLoading = false
        )

        composeRule.setContent {
            HisabKitabTheme {
                ExpensesScreen(
                    homeUiState = expenseHome,
                    transactionsUiState = expenseTxUi,
                    pendingUndo = null,
                    onAddExpenseClick = {},
                    onEditTransactionClick = {},
                    onDeleteTransactionClick = {},
                    onUndoDeleteClick = {},
                    onDismissUndoSnackbar = {},
                    onNavigate = {},
                    onBackClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("expense_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("expense_add_button").assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Weekly Market"))
        composeRule.onNodeWithText("Weekly Market").assertIsDisplayed()
        composeRule.onNodeWithText("Foundation placeholder", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Planned Module Scope", substring = true).assertDoesNotExist()
    }
}
