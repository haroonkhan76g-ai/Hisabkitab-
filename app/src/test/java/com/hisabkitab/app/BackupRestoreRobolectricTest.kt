package com.hisabkitab.app

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.hisabkitab.app.data.DefaultCategories
import com.hisabkitab.app.data.DefaultIncomeSources
import com.hisabkitab.app.database.HisabKitabDatabase
import com.hisabkitab.app.database.RoomTransactionRunner
import com.hisabkitab.app.models.AutoLockTimeout
import com.hisabkitab.app.models.BackupConstants
import com.hisabkitab.app.models.BackupCreateOutcome
import com.hisabkitab.app.models.BackupErrorReason
import com.hisabkitab.app.models.BackupHistoryEntry
import com.hisabkitab.app.models.BackupInspectionResult
import com.hisabkitab.app.models.BackupRestoreOutcome
import com.hisabkitab.app.models.BackupVerificationStatus
import com.hisabkitab.app.models.BudgetAlertLogEntity
import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.BudgetExpenseAssignmentEntity
import com.hisabkitab.app.models.BudgetIcon
import com.hisabkitab.app.models.BudgetOverlapMode
import com.hisabkitab.app.models.BudgetPeriodEntity
import com.hisabkitab.app.models.BudgetPeriodType
import com.hisabkitab.app.models.BudgetRolloverMode
import com.hisabkitab.app.models.BudgetSettingsEntity
import com.hisabkitab.app.models.BudgetStatus
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.DefaultPocketMoneySubWallets
import com.hisabkitab.app.models.FinancialReminderRecord
import com.hisabkitab.app.models.FinancialReminderRepeat
import com.hisabkitab.app.models.FinancialReminderStatus
import com.hisabkitab.app.models.FinancialReminderVaultSnapshot
import com.hisabkitab.app.models.GeneratedReportHistoryEntity
import com.hisabkitab.app.models.IncomeSourceEntity
import com.hisabkitab.app.models.NotificationCategory
import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.models.NotificationHistoryEntry
import com.hisabkitab.app.models.NotificationPreferences
import com.hisabkitab.app.models.PinVerificationResult
import com.hisabkitab.app.models.PocketMoneyAccountEntity
import com.hisabkitab.app.models.PocketMoneyActivityEntity
import com.hisabkitab.app.models.PocketMoneyActivityType
import com.hisabkitab.app.models.PocketMoneyAllocationMode
import com.hisabkitab.app.models.PocketMoneyCalculationMethod
import com.hisabkitab.app.models.PocketMoneySettingsEntity
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import com.hisabkitab.app.models.PocketMoneySubWalletIcon
import com.hisabkitab.app.models.PocketMoneyTargetScope
import com.hisabkitab.app.models.RecurringExecutionEntity
import com.hisabkitab.app.models.RecurringExecutionStatus
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.RecurringSettingsEntity
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.RecurringTransactionEntity
import com.hisabkitab.app.models.ReportComparisonMode
import com.hisabkitab.app.models.ReportExportFormat
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.ReportRetentionPolicy
import com.hisabkitab.app.models.ReportScheduleFrequency
import com.hisabkitab.app.models.SavedReportConfigurationEntity
import com.hisabkitab.app.models.SavingsActivityEntity
import com.hisabkitab.app.models.SavingsActivityType
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsGoalStatus
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.AndroidBackupDocumentGateway
import com.hisabkitab.app.repositories.BackupRestoreRepository
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.FinancialReminderRepository
import com.hisabkitab.app.repositories.PocketMoneyRepository
import com.hisabkitab.app.repositories.RecurringRepository
import com.hisabkitab.app.repositories.RoomBackupDatabaseIntegrityChecker
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.SecurityRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.security.InMemorySecurityStorageBackend
import com.hisabkitab.app.security.SecurityClock
import com.hisabkitab.app.security.SecurityCredentialStore
import com.hisabkitab.app.settings.BackupHistorySource
import com.hisabkitab.app.settings.FinancialReminderStorage
import com.hisabkitab.app.settings.InMemoryFinancialReminderStore
import com.hisabkitab.app.settings.InMemoryNotificationPreferencesSource
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.utilities.BackupArchiveEngine
import com.hisabkitab.app.utilities.BackupSerializer
import com.hisabkitab.app.utilities.BackupStrings
import com.hisabkitab.app.utilities.BiometricCapabilityChecker
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.BiometricCryptoPrepResult
import com.hisabkitab.app.utilities.HisabKitabNotificationCenter
import com.hisabkitab.app.viewmodels.BackupRestoreViewModel
import com.hisabkitab.app.workers.FinancialReminderWorkScheduler
import com.hisabkitab.app.workers.RecurringWorkScheduler
import com.hisabkitab.app.workers.ReportScheduleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupRestoreRobolectricTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var db: HisabKitabDatabase
    private lateinit var settingsSource: InMemorySettingsPreferencesSource
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var historyStore: InMemoryBackupHistorySource
    private lateinit var repository: BackupRestoreRepository
    private lateinit var recurringRepository: RecurringRepository
    private lateinit var financeRepository: FinanceRepository

    private class InMemorySettingsPreferencesSource(
        initial: UserPreferences = UserPreferences(
            hasCompletedOnboarding = true,
            themePreference = ThemePreference.DARK,
            currencyCode = "PKR",
            biometricLockEnabled = true,
            financialYearStartMonth = 7
        )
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
            state.value = state.value.copy(financialYearStartMonth = month.coerceIn(1, 12))
        }
    }

    private class InMemoryBackupHistorySource : BackupHistorySource {
        private val store = MutableStateFlow<List<BackupHistoryEntry>>(emptyList())
        override val historyEntries: Flow<List<BackupHistoryEntry>> =
            store.map { list -> list.sortedByDescending { it.createdAtMillis } }
        override suspend fun getAllOnce(): List<BackupHistoryEntry> = store.value
        override suspend fun addOrUpdate(entry: BackupHistoryEntry) {
            store.value = (store.value.filterNot { it.id == entry.id } + entry)
                .sortedByDescending { it.createdAtMillis }
        }
        override suspend fun removeById(entryId: String) {
            store.value = store.value.filterNot { it.id == entryId }
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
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
                        HisabKitabDatabase.createRecurringTablesAndSeed(
                            db,
                            includeIncomeSourceColumns = true
                        )
                    }
                }
            )
            .build()

        // Ensure SQLite foreign keys are enforced in tests just like production Room
        db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys=ON")

        settingsSource = InMemorySettingsPreferencesSource()
        settingsRepository = SettingsRepository(settingsSource)
        historyStore = InMemoryBackupHistorySource()

        val txRunner = RoomTransactionRunner(db)
        val savingsRepo = SavingsRepository(
            savingsGoalDao = db.savingsGoalDao(),
            savingsDao = db.savingsDao(),
            walletDao = db.walletDao(),
            transactionRunner = txRunner
        )
        val pmRepo = PocketMoneyRepository(
            pocketMoneyDao = db.pocketMoneyDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            transactionRunner = txRunner
        )
        val txRepo = TransactionRepository(
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            transactionRunner = txRunner,
            incomeSourceDao = db.incomeSourceDao()
        )
        recurringRepository = RecurringRepository(
            recurringDao = db.recurringDao(),
            transactionRepository = txRepo,
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            incomeSourceDao = db.incomeSourceDao()
        )
        financeRepository = FinanceRepository(
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            budgetDao = db.budgetDao(),
            savingsGoalDao = db.savingsGoalDao(),
            savingsDao = db.savingsDao(),
            pocketMoneyDao = db.pocketMoneyDao()
        )

        repository = BackupRestoreRepository(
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
            historyStore = historyStore,
            documentGateway = AndroidBackupDocumentGateway(context),
            stagingCacheDir = tempFolder.newFolder("staging"),
            integrityChecker = RoomBackupDatabaseIntegrityChecker(db),
            recurringRepository = recurringRepository,
            appVersionName = "1.9.0",
            appVersionCode = 9
        )
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    // =====================================================================
    // Helper: Seed rich multi-module dataset across Modules 1–8
    // =====================================================================
    private suspend fun seedRichMultiModuleData(now: Long = 1_765_000_000_000L) {
        // Wallets (Spending + Savings)
        db.walletDao().insertWalletsReplace(
            listOf(
                WalletEntity(
                    id = 10L,
                    name = "Meezan Bank",
                    walletType = WalletType.BANK_ACCOUNT,
                    openingBalanceMinor = 50_000_00L, // Rs. 50,000 opening
                    balanceMinor = 72_500_00L,        // Rs. 72,500 current
                    icon = WalletIcon.BANK,
                    color = WalletColor.TEAL,
                    createdAtMillis = now - 500_000L,
                    isActive = true
                ),
                WalletEntity(
                    id = 11L,
                    name = "Savings Vault",
                    walletType = WalletType.SAVINGS_WALLET,
                    openingBalanceMinor = 10_000_00L, // Rs. 10,000 opening
                    balanceMinor = 25_000_00L,        // Rs. 25,000 current
                    icon = WalletIcon.SAVINGS,
                    color = WalletColor.CHAMPAGNE_GOLD,
                    createdAtMillis = now - 400_000L,
                    isActive = true
                )
            )
        )

        // Custom Category & Income Source alongside predefined ones
        val customExpCatId = 501L
        val customIncCatId = 502L
        val customSourceId = 601L
        db.categoryDao().insertCategoriesReplace(
            listOf(
                CategoryEntity(
                    id = customExpCatId,
                    name = "Solar Maintenance",
                    type = TransactionType.EXPENSE,
                    iconKey = "home",
                    color = WalletColor.WARM_BRONZE,
                    isDefault = false,
                    isPredefined = false,
                    isActive = true,
                    createdAtMillis = now,
                    updatedAtMillis = now
                ),
                CategoryEntity(
                    id = customIncCatId,
                    name = "Advisory Retainer",
                    type = TransactionType.INCOME,
                    iconKey = "work",
                    color = WalletColor.EMERALD,
                    isDefault = false,
                    isPredefined = false,
                    isActive = true,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
        )
        db.incomeSourceDao().insertIncomeSourcesReplace(
            listOf(
                IncomeSourceEntity(
                    id = customSourceId,
                    name = "Karachi Fintech Consulting",
                    iconKey = "briefcase",
                    color = WalletColor.TEAL,
                    description = "Quarterly architecture consulting",
                    isDefault = false,
                    isPredefined = false,
                    isActive = true,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
        )

        // Transactions (Active Income, Active Expense, Soft-deleted Expense with snapshots)
        db.transactionDao().insertTransactionsReplace(
            listOf(
                TransactionEntity(
                    id = 100L,
                    type = TransactionType.INCOME,
                    amountRupees = 40_000L,
                    walletId = 10L,
                    categoryId = customIncCatId,
                    categoryName = "Advisory Retainer",
                    transactionDateMillis = now - 100_000L,
                    description = "October invoice",
                    createdAtMillis = now - 100_000L,
                    updatedAtMillis = now - 100_000L,
                    isDeleted = false,
                    incomeSourceId = customSourceId,
                    incomeSourceName = "Karachi Fintech Consulting"
                ),
                TransactionEntity(
                    id = 101L,
                    type = TransactionType.EXPENSE,
                    amountRupees = 2_500L,
                    walletId = 10L,
                    categoryId = customExpCatId,
                    categoryName = "Solar Maintenance",
                    transactionDateMillis = now - 50_000L,
                    description = "Inverter servicing",
                    createdAtMillis = now - 50_000L,
                    updatedAtMillis = now - 50_000L,
                    isDeleted = false
                ),
                TransactionEntity(
                    id = 102L,
                    type = TransactionType.EXPENSE,
                    amountRupees = 900L,
                    walletId = 10L,
                    categoryId = DefaultCategories.predefined.first { it.type == TransactionType.EXPENSE }.id,
                    categoryName = "Groceries",
                    transactionDateMillis = now - 30_000L,
                    description = "Removed entry",
                    createdAtMillis = now - 30_000L,
                    updatedAtMillis = now - 25_000L,
                    isDeleted = true,
                    deletedAtMillis = now - 20_000L
                )
            )
        )

        // Savings Goals, Settings, Activities
        db.savingsGoalDao().insertGoalsReplace(
            listOf(
                SavingsGoalEntity(
                    id = 200L,
                    name = "Emergency Fund",
                    targetAmountRupees = 100_000L,
                    savedAmountRupees = 15_000L,
                    deadlineMillis = now + 86_400_000L * 90,
                    status = SavingsGoalStatus.ACTIVE,
                    description = "6 months cushion"
                )
            )
        )
        db.savingsDao().upsertSavingsSettings(
            SavingsSettingsEntity(
                overallTargetRupees = 200_000L,
                autoAllocationEnabled = true,
                fixedAmountRupees = 5_000L,
                percentage = 15,
                defaultGoalId = 200L,
                updatedAtMillis = now
            )
        )
        db.savingsDao().insertActivitiesReplace(
            listOf(
                SavingsActivityEntity(
                    id = 300L,
                    activityType = SavingsActivityType.MANUAL_CONTRIBUTION,
                    amountRupees = 15_000L,
                    sourceWalletId = 10L,
                    destinationWalletId = 11L,
                    sourceWalletName = "Meezan Bank",
                    destinationWalletName = "Savings Vault",
                    goalId = 200L,
                    goalName = "Emergency Fund",
                    sourceTransactionId = 100L,
                    activityDateMillis = now - 90_000L,
                    description = "Initial transfer"
                )
            )
        )

        // Budgets, Periods, Settings, Alerts, Assignments
        db.budgetDao().insertBudgetsReplace(
            listOf(
                BudgetEntity(
                    id = 400L,
                    name = "Monthly Operations",
                    budgetType = BudgetType.CUSTOM,
                    amountRupees = 30_000L,
                    periodType = BudgetPeriodType.MONTHLY,
                    startDateMillis = now - 86_400_000L * 10,
                    categoryIdsCsv = "$customExpCatId",
                    rolloverMode = BudgetRolloverMode.CARRY_FORWARD,
                    overlapMode = BudgetOverlapMode.COUNT_SINGLE_SELECTED,
                    icon = BudgetIcon.HOME,
                    status = BudgetStatus.ACTIVE
                )
            )
        )
        db.budgetDao().insertPeriodsReplace(
            listOf(
                BudgetPeriodEntity(
                    id = 401L,
                    budgetId = 400L,
                    periodKey = "2026-12",
                    periodLabel = "Dec 2026",
                    periodStartMillis = now - 86_400_000L * 10,
                    periodEndMillis = now + 86_400_000L * 20,
                    baseBudgetRupees = 30_000L,
                    carriedForwardRupees = 2_000L,
                    effectiveBudgetRupees = 32_000L
                )
            )
        )
        db.budgetDao().upsertBudgetSettings(
            BudgetSettingsEntity(
                defaultRolloverMode = BudgetRolloverMode.CARRY_FORWARD,
                exceededAlertsEnabled = false,
                notificationsEnabled = true,
                updatedAtMillis = now
            )
        )
        db.budgetDao().insertAlertLogsReplace(
            listOf(
                BudgetAlertLogEntity(
                    id = 402L,
                    budgetId = 400L,
                    budgetName = "Monthly Operations",
                    periodKey = "2026-12",
                    thresholdPercent = 75,
                    spentRupees = 24_000L,
                    effectiveLimitRupees = 32_000L,
                    actualPercent = 75,
                    message = "Reached 75%"
                )
            )
        )
        db.budgetDao().insertExpenseAssignmentsReplace(
            listOf(
                BudgetExpenseAssignmentEntity(
                    transactionId = 101L,
                    budgetId = 400L,
                    assignedAtMillis = now
                )
            )
        )

        // Pocket Money
        db.pocketMoneyDao().upsertAccount(
            PocketMoneyAccountEntity(mainBalanceRupees = 4_500L, updatedAtMillis = now)
        )
        val customPmSubId = 701L
        db.pocketMoneyDao().insertSubWalletsReplace(
            listOf(
                PocketMoneySubWalletEntity(
                    id = customPmSubId,
                    name = "Weekend Chai",
                    isDefault = false,
                    balanceRupees = 1_500L,
                    icon = PocketMoneySubWalletIcon.COFFEE,
                    color = WalletColor.WARM_BRONZE,
                    sortOrder = 10
                )
            )
        )
        db.pocketMoneyDao().upsertSettings(
            PocketMoneySettingsEntity(
                autoAllocationEnabled = true,
                allocationMode = PocketMoneyAllocationMode.AUTOMATIC,
                calculationMethod = PocketMoneyCalculationMethod.FIXED_AMOUNT,
                fixedAmountRupees = 2_000L,
                defaultTargetScope = PocketMoneyTargetScope.SUB_WALLET,
                defaultSubWalletId = customPmSubId,
                preferredLanguage = ReportLanguage.URDU,
                updatedAtMillis = now
            )
        )
        db.pocketMoneyDao().insertActivitiesReplace(
            listOf(
                PocketMoneyActivityEntity(
                    id = 702L,
                    activityType = PocketMoneyActivityType.ALLOCATION,
                    amountRupees = 6_000L,
                    sourceWalletId = 10L,
                    sourceWalletName = "Meezan Bank",
                    subWalletId = customPmSubId,
                    subWalletName = "Weekend Chai",
                    sourceTransactionId = 100L,
                    activityDateMillis = now - 40_000L,
                    description = "Monthly stipend"
                )
            )
        )

        // Recurring Schedules, Executions & Settings
        val scheduleId = 800L
        val occurrenceDueMillis = now - 86_400_000L
        db.recurringDao().insertSchedulesReplace(
            listOf(
                RecurringTransactionEntity(
                    id = scheduleId,
                    title = "Retainer Fee",
                    type = TransactionType.INCOME,
                    amountRupees = 40_000L,
                    walletId = 10L,
                    categoryId = customIncCatId,
                    categoryNameSnapshot = "Advisory Retainer",
                    incomeSourceId = customSourceId,
                    incomeSourceNameSnapshot = "Karachi Fintech Consulting",
                    frequency = RecurringFrequency.MONTHLY,
                    startDateMillis = now - 86_400_000L * 40,
                    nextDueDateMillis = now + 86_400_000L * 20, // future occurrence
                    recordingMethod = RecurringRecordingMethod.AUTOMATIC,
                    status = RecurringStatus.ACTIVE,
                    lastProcessedDueMillis = occurrenceDueMillis
                )
            )
        )
        db.recurringDao().insertExecutionsReplace(
            listOf(
                RecurringExecutionEntity(
                    id = 801L,
                    recurringId = scheduleId,
                    scheduledDateMillis = occurrenceDueMillis,
                    status = RecurringExecutionStatus.AUTO_RECORDED,
                    recordingMethodSnapshot = RecurringRecordingMethod.AUTOMATIC,
                    transactionId = 100L,
                    amountRupeesSnapshot = 40_000L,
                    typeSnapshot = TransactionType.INCOME,
                    titleSnapshot = "Retainer Fee",
                    walletNameSnapshot = "Meezan Bank",
                    categoryNameSnapshot = "Advisory Retainer"
                )
            )
        )
        db.recurringDao().upsertSettings(
            RecurringSettingsEntity(
                notificationsEnabled = true,
                defaultReminderHour = 10,
                defaultReminderMinute = 30,
                soundEnabled = false,
                preferredLanguage = ReportLanguage.URDU,
                catchUpAllMissed = false,
                updatedAtMillis = now
            )
        )

        // Reports Configs, History & Preferences
        db.reportDao().insertConfigurationsReplace(
            listOf(
                SavedReportConfigurationEntity(
                    id = 900L,
                    name = "Board Pack",
                    incomeSourceIdsCsv = "$customSourceId",
                    walletIdsCsv = "10,11",
                    periodType = ReportPeriodType.YEARLY,
                    comparisonMode = ReportComparisonMode.PREVIOUS_PERIOD,
                    exportFormat = ReportExportFormat.EXCEL,
                    reportLanguage = ReportLanguage.URDU,
                    statementTitle = "Annual Statement"
                )
            )
        )
        db.reportDao().insertReportHistoryReplace(
            listOf(
                GeneratedReportHistoryEntity(
                    id = 901L,
                    configurationId = 900L,
                    title = "Annual Statement Dec 2026",
                    reportLanguage = ReportLanguage.URDU,
                    exportFormat = ReportExportFormat.PDF,
                    periodLabel = "2026",
                    periodKey = "2026",
                    periodStartMillis = now - 86_400_000L * 365,
                    periodEndMillis = now,
                    scheduleFrequency = ReportScheduleFrequency.MONTHLY,
                    isAutoGenerated = true,
                    filePath = "/nonexistent/device/path/report_2026.pdf",
                    fileSizeBytes = 12_345L,
                    totalIncomeRupees = 40_000L,
                    totalExpenseRupees = 2_500L,
                    netSavingsRupees = 37_500L,
                    healthScore = 88
                )
            )
        )
        db.reportDao().upsertReportPreferences(
            com.hisabkitab.app.models.ReportPreferencesEntity(
                defaultLanguage = ReportLanguage.URDU,
                personalName = "Tariq Mehmood",
                defaultStatementTitle = "Tariq Ledger Statement",
                customLogoUri = "/nonexistent/device/logo.png",
                retentionPolicy = ReportRetentionPolicy.KEEP_FOREVER,
                monthlySummaryEnabled = true,
                monthlyHour = 8,
                monthlyMinute = 15
            )
        )
    }

    private fun newBackupTargetUri(name: String): String =
        Uri.fromFile(File(tempFolder.root, name)).toString()

    // Test 1: Manual backup creation
    @Test
    fun `test 01 manual backup creation writes verified zip archive and records history`() = runTest {
        seedRichMultiModuleData()
        val uri = newBackupTargetUri("manual_backup.zip")

        val outcome = repository.createManualBackup(uri)
        assertTrue(outcome is BackupCreateOutcome.Success)
        val success = outcome as BackupCreateOutcome.Success
        assertTrue(success.entry.fileSizeBytes > 0L)
        assertEquals(BackupVerificationStatus.VERIFIED, success.entry.verificationStatus)
        assertEquals(1, historyStore.getAllOnce().size)
    }

    // Test 2: Manifest generation
    @Test
    fun `test 02 manifest includes version metadata timestamp encryption status and all 23 sections`() = runTest {
        seedRichMultiModuleData()
        val uri = newBackupTargetUri("manifest_check.zip")
        val success = repository.createManualBackup(uri) as BackupCreateOutcome.Success

        val manifest = success.manifest
        assertEquals(BackupConstants.APP_ID, manifest.appId)
        assertEquals(BackupConstants.FORMAT_IDENTIFIER, manifest.format)
        assertEquals(BackupConstants.CURRENT_FORMAT_VERSION, manifest.backupFormatVersion)
        assertEquals(BackupConstants.CURRENT_DATABASE_VERSION, manifest.sourceDatabaseVersion)
        assertEquals("1.9.0", manifest.appVersionName)
        assertEquals(9, manifest.appVersionCode)
        assertFalse(manifest.encrypted)
        assertEquals(BackupConstants.REQUIRED_SECTIONS.size, manifest.sections.size)
        assertTrue(manifest.createdAtMillis > 0L)
    }

    // Test 3: SHA-256 integrity verification
    @Test
    fun `test 03 sha256 checksum verifies all payload sections and aggregate hash`() = runTest {
        seedRichMultiModuleData()
        val file = File(tempFolder.root, "sha_verify.zip")
        repository.createManualBackup(Uri.fromFile(file).toString()) as BackupCreateOutcome.Success

        val inspection = BackupArchiveEngine.inspectAndVerifyArchive(file)
        assertTrue(inspection is BackupInspectionResult.Valid)
        val valid = inspection as BackupInspectionResult.Valid
        assertEquals(
            BackupArchiveEngine.computeAggregateChecksum(valid.manifest.sections),
            valid.manifest.payloadAggregateSha256
        )
    }

    // Test 4: Corrupted backup detection
    @Test
    fun `test 04 modified payload byte triggers sha256 corruption detection`() = runTest {
        seedRichMultiModuleData()
        val original = File(tempFolder.root, "original_for_tamper.zip")
        val tampered = File(tempFolder.root, "tampered.zip")
        repository.createManualBackup(Uri.fromFile(original).toString())

        rewriteZipReplacing(original, tampered) { name, bytes ->
            if (name == BackupConstants.SECTION_WALLETS) {
                val json = bytes.toString(StandardCharsets.UTF_8).replace("Meezan Bank", "Tampered Bank")
                json.toByteArray(StandardCharsets.UTF_8)
            } else {
                bytes
            }
        }

        val inspection = BackupArchiveEngine.inspectAndVerifyArchive(tampered)
        assertTrue(inspection is BackupInspectionResult.Invalid)
        val invalid = inspection as BackupInspectionResult.Invalid
        assertEquals(BackupErrorReason.CORRUPTED_CHECKSUM, invalid.reason)
        assertEquals(BackupVerificationStatus.CORRUPTED, invalid.verificationStatus)
    }

    // Test 5: Incomplete backup detection
    @Test
    fun `test 05 missing section or truncated zip detects incomplete backup`() = runTest {
        seedRichMultiModuleData()
        val original = File(tempFolder.root, "original_for_incomplete.zip")
        val incomplete = File(tempFolder.root, "incomplete.zip")
        repository.createManualBackup(Uri.fromFile(original).toString())

        rewriteZipFiltering(original, incomplete) { name ->
            name != BackupConstants.SECTION_TRANSACTIONS
        }

        val inspection = BackupArchiveEngine.inspectAndVerifyArchive(incomplete)
        assertTrue(inspection is BackupInspectionResult.Invalid)
        assertEquals(BackupErrorReason.INCOMPLETE_BACKUP, (inspection as BackupInspectionResult.Invalid).reason)

        // Truncated / non-zip bytes
        val garbage = File(tempFolder.root, "not_a_zip.zip").apply {
            writeBytes("not-a-valid-zip-stream".toByteArray())
        }
        val garbageResult = BackupArchiveEngine.inspectAndVerifyArchive(garbage)
        assertTrue(garbageResult is BackupInspectionResult.Invalid)
    }

    // Test 6: Unsupported backup version handling
    @Test
    fun `test 06 unsupported future format version and schema version are rejected clearly`() = runTest {
        seedRichMultiModuleData()
        val original = File(tempFolder.root, "original_for_version.zip")
        val futureFormatZip = File(tempFolder.root, "future_format.zip")
        val futureDbZip = File(tempFolder.root, "future_db.zip")
        repository.createManualBackup(Uri.fromFile(original).toString())

        rewriteZipReplacing(original, futureFormatZip) { name, bytes ->
            if (name == BackupConstants.MANIFEST_ENTRY_NAME) {
                val obj = JSONObject(bytes.toString(StandardCharsets.UTF_8))
                obj.put("backupFormatVersion", 99)
                obj.toString().toByteArray(StandardCharsets.UTF_8)
            } else bytes
        }
        val formatRes = BackupArchiveEngine.inspectAndVerifyArchive(futureFormatZip)
        assertTrue(formatRes is BackupInspectionResult.Invalid)
        assertEquals(BackupErrorReason.UNSUPPORTED_VERSION, (formatRes as BackupInspectionResult.Invalid).reason)

        rewriteZipReplacing(original, futureDbZip) { name, bytes ->
            if (name == BackupConstants.MANIFEST_ENTRY_NAME) {
                val obj = JSONObject(bytes.toString(StandardCharsets.UTF_8))
                obj.put("sourceDatabaseVersion", 42)
                obj.toString().toByteArray(StandardCharsets.UTF_8)
            } else bytes
        }
        val dbRes = BackupArchiveEngine.inspectAndVerifyArchive(futureDbZip)
        assertTrue(dbRes is BackupInspectionResult.Invalid)
        assertEquals(BackupErrorReason.UNSUPPORTED_VERSION, (dbRes as BackupInspectionResult.Invalid).reason)
    }

    // Test 7: Missing required data / broken FK reference detection
    @Test
    fun `test 07 broken foreign key reference inside signed payload is rejected before restore`() = runTest {
        seedRichMultiModuleData()
        val original = File(tempFolder.root, "original_for_fk.zip")
        val brokenFkZip = File(tempFolder.root, "broken_fk.zip")
        repository.createManualBackup(Uri.fromFile(original).toString())

        // Recompute valid SHA-256 on broken FK payload so structural & checksum checks pass, isolating FK validator
        var newTxSha = ""
        val txCount = db.transactionDao().getAllTransactionsIncludingDeletedOnce().size
        rewriteZipReplacing(original, brokenFkZip) { name, bytes ->
            when (name) {
                BackupConstants.SECTION_TRANSACTIONS -> {
                    val arr = JSONArray(bytes.toString(StandardCharsets.UTF_8))
                    arr.getJSONObject(0).put("walletId", 99999L)
                    val updated = arr.toString().toByteArray(StandardCharsets.UTF_8)
                    newTxSha = BackupArchiveEngine.sha256Hex(updated)
                    updated
                }
                else -> bytes
            }
        }
        val finalBrokenFkZip = File(tempFolder.root, "broken_fk_signed.zip")
        rewriteZipReplacing(brokenFkZip, finalBrokenFkZip) { name, bytes ->
            if (name == BackupConstants.MANIFEST_ENTRY_NAME) {
                val manifest = BackupSerializer.decodeManifest(bytes.toString(StandardCharsets.UTF_8))
                val updatedSections = manifest.sections.map {
                    if (it.path == BackupConstants.SECTION_TRANSACTIONS) {
                        it.copy(sha256 = newTxSha, recordCount = txCount)
                    } else it
                }
                val updatedManifest = manifest.copy(
                    sections = updatedSections,
                    payloadAggregateSha256 = BackupArchiveEngine.computeAggregateChecksum(updatedSections)
                )
                BackupSerializer.encodeManifest(updatedManifest).toByteArray(StandardCharsets.UTF_8)
            } else bytes
        }

        val res = BackupArchiveEngine.inspectAndVerifyArchive(finalBrokenFkZip)
        assertTrue(res is BackupInspectionResult.Invalid)
        assertEquals(
            BackupErrorReason.INVALID_DATA_OR_FOREIGN_KEY,
            (res as BackupInspectionResult.Invalid).reason
        )
    }

    // Test 8: Restoring valid backup (replaces DB atomically while preserving backup history)
    @Test
    fun `test 08 valid backup restores ledger cleanly and preserves backup history store`() = runTest {
        seedRichMultiModuleData()
        val backupUri = newBackupTargetUri("valid_restore_base.zip")
        val created = repository.createManualBackup(backupUri) as BackupCreateOutcome.Success
        assertEquals(1, historyStore.getAllOnce().size)

        // Mutate and wipe DB with temporary data
        db.clearAllTables()
        db.walletDao().insertWallet(WalletEntity(id = 1L, name = "Temp", balanceMinor = 100L))

        val outcome = repository.restoreFromUri(backupUri)
        assertTrue(outcome is BackupRestoreOutcome.Success)
        assertEquals(created.manifest.totalRecordCount, (outcome as BackupRestoreOutcome.Success).restoredRecordsCount)
        assertEquals("Meezan Bank", db.walletDao().getWalletById(10L)?.name)
        assertNull(db.walletDao().getWalletById(1L))
        // Separate BackupHistoryStore must remain intact across full database restore
        assertEquals(1, historyStore.getAllOnce().size)
    }

    // Test 9: Restoring ALL financial records across Modules 1–8
    @Test
    fun `test 09 full backup and restore recovers all 22 tables cleanly after total data wipe`() = runTest {
        seedRichMultiModuleData()
        val backupUri = newBackupTargetUri("full_module1_to_8.zip")
        assertTrue(repository.createManualBackup(backupUri) is BackupCreateOutcome.Success)

        db.clearAllTables()
        val outcome = repository.restoreFromUri(backupUri)
        assertTrue(outcome is BackupRestoreOutcome.Success)

        assertEquals(2, db.walletDao().getAllWalletsOnce().size)
        assertEquals(3, db.transactionDao().getAllTransactionsIncludingDeletedOnce().size)
        assertEquals(2, db.transactionDao().getAllActiveTransactionsOnce().size)
        assertEquals(1, db.savingsGoalDao().getAllGoalsOnce().size)
        assertEquals(1, db.savingsDao().getAllSavingsActivitiesOnce().size)
        assertNotNull(db.savingsDao().getSavingsSettings())
        assertEquals(1, db.budgetDao().getAllBudgetsOnce().size)
        assertEquals(1, db.budgetDao().getAllPeriodsOnce().size)
        assertNotNull(db.budgetDao().getBudgetSettings())
        assertEquals(1, db.budgetDao().getAllAlertsOnce().size)
        assertEquals(1, db.budgetDao().getExpenseAssignmentsOnce().size)
        assertEquals(4_500L, db.pocketMoneyDao().getAccount()?.mainBalanceRupees)
        assertEquals(6, db.pocketMoneyDao().getAllSubWalletsOnce().size) // 5 default + 1 custom
        assertNotNull(db.pocketMoneyDao().getSettings())
        assertEquals(1, db.pocketMoneyDao().getAllActivitiesOnce().size)
        assertEquals(1, db.recurringDao().getAllSchedulesOnce().size)
        assertEquals(1, db.recurringDao().getAllExecutionsOnce().size)
        assertNotNull(db.recurringDao().getSettings())
        assertEquals(1, db.reportDao().getAllConfigurationsOnce().size)
        assertEquals(1, db.reportDao().getAllReportHistoryOnce().size)
        assertNotNull(db.reportDao().getReportPreferences())
    }

    // Test 10: Restoring user settings (excluding biometric/auth secrets)
    @Test
    fun `test 10 user preferences restore faithfully while biometric preference is never overwritten with secrets`() = runTest {
        seedRichMultiModuleData()
        val backupUri = newBackupTargetUri("settings_restore.zip")
        repository.createManualBackup(backupUri)

        // Simulate fresh install state on new device
        settingsSource.state.value = UserPreferences(
            hasCompletedOnboarding = false,
            themePreference = ThemePreference.LIGHT,
            currencyCode = "USD",
            biometricLockEnabled = false,
            financialYearStartMonth = 1
        )
        db.clearAllTables()

        val outcome = repository.restoreFromUri(backupUri) as BackupRestoreOutcome.Success
        val restoredPrefs = settingsRepository.userPreferences.first()
        assertTrue(restoredPrefs.hasCompletedOnboarding)
        assertEquals(ThemePreference.DARK, restoredPrefs.themePreference)
        assertEquals("PKR", restoredPrefs.currencyCode)
        assertEquals(7, restoredPrefs.financialYearStartMonth)
        // Security preference stays false until user configures device biometric lock, and notice flag is set
        assertFalse(restoredPrefs.biometricLockEnabled)
        assertTrue(outcome.securityReconfigurationNotice)
    }

    // Test 11: Preserving exact wallet & opening balances without double-counting
    @Test
    fun `test 11 wallet balances opening balances and net worth calculations match exactly after restore`() = runTest {
        seedRichMultiModuleData()
        val beforeOverview = financeRepository.foundationOverview.first()
        val uri = newBackupTargetUri("balances.zip")
        repository.createManualBackup(uri)
        db.clearAllTables()

        assertTrue(repository.restoreFromUri(uri) is BackupRestoreOutcome.Success)
        val afterOverview = financeRepository.foundationOverview.first()

        val meezan = db.walletDao().getWalletById(10L)!!
        val vault = db.walletDao().getWalletById(11L)!!
        assertEquals(50_000_00L, meezan.openingBalanceMinor)
        assertEquals(72_500_00L, meezan.balanceMinor)
        assertEquals(10_000_00L, vault.openingBalanceMinor)
        assertEquals(25_000_00L, vault.balanceMinor)
        assertEquals(beforeOverview.availableBalanceRupees, afterOverview.availableBalanceRupees)
        assertEquals(beforeOverview.savingsBalanceRupees, afterOverview.savingsBalanceRupees)
        assertEquals(beforeOverview.pocketMoneyBalanceRupees, afterOverview.pocketMoneyBalanceRupees)
        assertEquals(beforeOverview.totalWalletBalanceMinor, afterOverview.totalWalletBalanceMinor)
    }

    // Test 12: Preserving savings & Pocket Money accounts/sub-wallets/activities
    @Test
    fun `test 12 savings goals activities and pocket money account subwallets activities restore intact`() = runTest {
        seedRichMultiModuleData()
        val uri = newBackupTargetUri("savings_pm.zip")
        repository.createManualBackup(uri)
        db.clearAllTables()

        repository.restoreFromUri(uri)

        val goal = db.savingsGoalDao().getGoalById(200L)!!
        assertEquals("Emergency Fund", goal.name)
        assertEquals(15_000L, goal.savedAmountRupees)
        assertEquals(200L, db.savingsDao().getSavingsSettings()?.defaultGoalId)
        assertEquals(15_000L, db.savingsDao().getAllSavingsActivitiesOnce().first().amountRupees)

        assertEquals(4_500L, db.pocketMoneyDao().getAccount()?.mainBalanceRupees)
        val customSub = db.pocketMoneyDao().getSubWalletById(701L)!!
        assertEquals("Weekend Chai", customSub.name)
        assertEquals(1_500L, customSub.balanceRupees)
        assertEquals(701L, db.pocketMoneyDao().getSettings()?.defaultSubWalletId)
        assertEquals(ReportLanguage.URDU, db.pocketMoneyDao().getSettings()?.preferredLanguage)
    }

    // Test 13: Preserving categories & income sources + historical snapshots
    @Test
    fun `test 13 predefined and custom categories income sources and transaction snapshots survive restore`() = runTest {
        seedRichMultiModuleData()
        val uri = newBackupTargetUri("catalog_snapshots.zip")
        repository.createManualBackup(uri)
        db.clearAllTables()

        repository.restoreFromUri(uri)

        val expCat = db.categoryDao().getCategoryById(501L)!!
        val incCat = db.categoryDao().getCategoryById(502L)!!
        val incSrc = db.incomeSourceDao().getIncomeSourceById(601L)!!
        assertEquals("Solar Maintenance", expCat.name)
        assertEquals("Advisory Retainer", incCat.name)
        assertEquals("Karachi Fintech Consulting", incSrc.name)

        val tx100 = db.transactionDao().getTransactionById(100L)!!
        assertEquals("Advisory Retainer", tx100.categoryName)
        assertEquals("Karachi Fintech Consulting", tx100.incomeSourceName)
        assertEquals(601L, tx100.incomeSourceId)
    }

    // Test 14: Preserving recurring schedules & execution history
    @Test
    fun `test 14 recurring schedules execution history and settings preserve exact dates and snapshots`() = runTest {
        seedRichMultiModuleData()
        val uri = newBackupTargetUri("recurring_preserve.zip")
        repository.createManualBackup(uri)
        db.clearAllTables()

        repository.restoreFromUri(uri)

        val schedule = db.recurringDao().getScheduleById(800L)!!
        assertEquals("Retainer Fee", schedule.title)
        assertEquals(601L, schedule.incomeSourceId)
        assertEquals("Karachi Fintech Consulting", schedule.incomeSourceNameSnapshot)
        val exec = db.recurringDao().getExecutionById(801L)!!
        assertEquals(RecurringExecutionStatus.AUTO_RECORDED, exec.status)
        assertEquals(100L, exec.transactionId)
        val recSettings = db.recurringDao().getSettings()!!
        assertEquals(10, recSettings.defaultReminderHour)
        assertEquals(30, recSettings.defaultReminderMinute)
        assertFalse(recSettings.catchUpAllMissed)
    }

    // Test 15: Preventing duplicate recurring executions after restoration
    @Test
    fun `test 15 recurring reconciliation after restore produces zero duplicate executions or transactions`() = runTest {
        val now = System.currentTimeMillis()
        seedRichMultiModuleData(now = now)
        val uri = newBackupTargetUri("recurring_dedup.zip")
        repository.createManualBackup(uri)
        db.clearAllTables()

        repository.restoreFromUri(uri)
        val txCountBefore = db.transactionDao().getAllTransactionsIncludingDeletedOnce().size
        val execCountBefore = db.recurringDao().getAllExecutionsOnce().size

        val summary = recurringRepository.reconcileDueSchedules(nowMillis = now)
        assertEquals(0, summary.autoRecordedCount)
        assertEquals(0, summary.remindersQueuedCount)
        assertEquals(txCountBefore, db.transactionDao().getAllTransactionsIncludingDeletedOnce().size)
        assertEquals(execCountBefore, db.recurringDao().getAllExecutionsOnce().size)
    }

    // Test 16: Preserving saved report configs, preferences, & history metadata
    @Test
    fun `test 16 saved report configs preferences and history metadata restore and missing local paths clear safely`() = runTest {
        seedRichMultiModuleData()
        val uri = newBackupTargetUri("reports_preserve.zip")
        repository.createManualBackup(uri)
        db.clearAllTables()

        val outcome = repository.restoreFromUri(uri) as BackupRestoreOutcome.Success
        val cfg = db.reportDao().getConfigurationById(900L)!!
        assertEquals("Board Pack", cfg.name)
        assertEquals("601", cfg.incomeSourceIdsCsv)
        val hist = db.reportDao().getReportHistoryById(901L)!!
        assertEquals(40_000L, hist.totalIncomeRupees)
        assertEquals(88, hist.healthScore)
        assertNull(hist.filePath) // Missing local file path safely cleared instead of dangling
        val prefs = db.reportDao().getReportPreferences()!!
        assertEquals("Tariq Mehmood", prefs.personalName)
        assertNull(prefs.customLogoUri)
        assertTrue(outcome.warnings.isNotEmpty())
    }

    // Test 17: Failed restoration preserves original data atomically
    @Test
    fun `test 17 failed restoration leaves existing database and user preferences completely untouched`() = runTest {
        // Put distinct existing data in DB
        db.walletDao().insertWallet(WalletEntity(id = 77L, name = "Existing Wallet", balanceMinor = 99_000_00L))
        settingsSource.state.value = UserPreferences(
            hasCompletedOnboarding = true,
            themePreference = ThemePreference.LIGHT,
            currencyCode = "PKR",
            biometricLockEnabled = false,
            financialYearStartMonth = 3
        )

        // Create a broken zip whose transaction fails inside DB insert or validation
        val broken = File(tempFolder.root, "corrupt_restore.zip").apply {
            writeBytes("corrupted-bytes".toByteArray())
        }
        val outcome = repository.restoreFromFile(broken)
        assertTrue(outcome is BackupRestoreOutcome.Failure)

        val wallet = db.walletDao().getWalletById(77L)
        assertNotNull(wallet)
        assertEquals("Existing Wallet", wallet?.name)
        assertEquals(99_000_00L, wallet?.balanceMinor)
        assertEquals(3, settingsRepository.userPreferences.first().financialYearStartMonth)

        // Also verify mid-transaction SQLite failure rolls back cleanly
        val validSource = File(tempFolder.root, "valid_tmp.zip")
        val validUri = Uri.fromFile(validSource).toString()
        repository.createManualBackup(validUri)

        // Construct a repo with an integrity checker that throws inside the DB transaction
        val failingRepo = BackupRestoreRepository(
            transactionRunner = RoomTransactionRunner(db),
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
            historyStore = historyStore,
            documentGateway = AndroidBackupDocumentGateway(context),
            stagingCacheDir = tempFolder.newFolder("staging2"),
            integrityChecker = object : com.hisabkitab.app.repositories.BackupDatabaseIntegrityChecker {
                override fun verifyDatabaseReadable() = Unit
                override fun verifyNoForeignKeyViolations() {
                    throw IllegalStateException("Simulated SQLite constraint abort")
                }
            }
        )
        // Mutate wallet first so backup differs from current DB
        db.walletDao().updateWallet(wallet!!.copy(name = "Live Pre-Restore Wallet"))

        val midTxOutcome = failingRepo.restoreFromFile(validSource)
        assertTrue(midTxOutcome is BackupRestoreOutcome.Failure)
        assertEquals("Live Pre-Restore Wallet", db.walletDao().getWalletById(77L)?.name)
    }

    // Test 18: Foreign-key & database integrity + ZIP-slip defense
    @Test
    fun `test 18 restored database passes sqlite pragma foreign key check and rejects zip slip paths`() = runTest {
        seedRichMultiModuleData()
        val validUri = newBackupTargetUri("fk_pragma_check.zip")
        repository.createManualBackup(validUri)
        db.clearAllTables()

        val outcome = repository.restoreFromUri(validUri)
        assertTrue(outcome is BackupRestoreOutcome.Success)
        db.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { cursor ->
            assertFalse("Expected zero FK violations after restore", cursor.moveToFirst())
        }

        // Verify ZIP-slip entry is rejected strictly
        val zipSlipFile = File(tempFolder.root, "zip_slip.zip")
        ZipOutputStream(FileOutputStream(zipSlipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("../evil.json"))
            zos.write("{}".toByteArray())
            zos.closeEntry()
        }
        val slipResult = BackupArchiveEngine.inspectAndVerifyArchive(zipSlipFile)
        assertTrue(slipResult is BackupInspectionResult.Invalid)
        assertEquals(BackupErrorReason.INVALID_ARCHIVE, (slipResult as BackupInspectionResult.Invalid).reason)
    }

    // Test 19: Large backup handling
    @Test
    fun `test 19 large ledger with 1500 transactions backs up verifies and restores accurately`() = runTest {
        seedRichMultiModuleData()
        val expCatId = DefaultCategories.predefined.first { it.type == TransactionType.EXPENSE }.id
        val bulk = (1..1500).map { i ->
            TransactionEntity(
                id = 2000L + i,
                type = TransactionType.EXPENSE,
                amountRupees = 100L + (i % 500),
                walletId = 10L,
                categoryId = expCatId,
                categoryName = "Groceries",
                transactionDateMillis = 1_760_000_000_000L + i * 60_000L,
                description = "Bulk item #$i"
            )
        }
        db.transactionDao().insertTransactionsReplace(bulk)

        val uri = newBackupTargetUri("large_1500_tx.zip")
        val createRes = repository.createManualBackup(uri) as BackupCreateOutcome.Success
        assertEquals(1502, createRes.entry.transactionCount) // 2 active seeded + 1500 bulk

        db.clearAllTables()
        val restoreRes = repository.restoreFromUri(uri) as BackupRestoreOutcome.Success
        assertEquals(createRes.manifest.totalRecordCount, restoreRes.restoredRecordsCount)
        assertEquals(1503, db.transactionDao().getAllTransactionsIncludingDeletedOnce().size)
    }

    // Test 20: Backup history management (persist, re-verify, unavailable, share, safe delete)
    @Test
    fun `test 20 backup history verifies available vs missing files shares via fileprovider and deletes history safely`() = runTest {
        seedRichMultiModuleData()
        val backupFile = File(tempFolder.root, "history_target.zip")
        val uri = Uri.fromFile(backupFile).toString()
        val created = repository.createManualBackup(uri) as BackupCreateOutcome.Success
        val entryId = created.entry.id

        // Re-verify intact
        val reverified = repository.reverifyHistoryEntry(entryId)!!
        assertEquals(BackupVerificationStatus.VERIFIED, reverified.verificationStatus)

        // Prepare shareable FileProvider URI while available (test copies cleanly to share cache)
        val shareOutcome = repository.prepareShareableUri(reverified)
        // Robolectric FileProvider works with res/xml/filepaths.xml!
        assertTrue(shareOutcome.isSuccess)

        // Delete backing file externally -> reverify detects UNAVAILABLE
        assertTrue(backupFile.delete())
        val missingVerify = repository.reverifyHistoryEntry(entryId)!!
        assertEquals(BackupVerificationStatus.UNAVAILABLE, missingVerify.verificationStatus)

        // Delete history entry safely
        repository.deleteHistoryEntry(entryId)
        assertTrue(historyStore.getAllOnce().isEmpty())

        // Bonus: Verify Urdu RTL localization & BackupRestoreViewModel confirmation gating
        val urduLabels = BackupStrings.forLanguage(ReportLanguage.URDU)
        assertTrue(urduLabels.screenTitle.isNotBlank())
        assertTrue(urduLabels.restoreDialogRecommendation.isNotBlank())

        val vmFile = File(tempFolder.root, "vm_backup.zip")
        val vmUri = Uri.fromFile(vmFile).toString()
        val vm = BackupRestoreViewModel(repository)
        val collectJob = launch { vm.uiState.collect {} }
        vm.createBackupToUri(vmUri)
        val afterCreateState = vm.uiState.first { !it.isCreatingBackup && it.lastCreatedEntry != null }
        assertNotNull(afterCreateState.lastCreatedEntry)

        // Inspecting for restore opens confirmation dialog WITHOUT immediately mutating DB
        db.walletDao().updateWallet(db.walletDao().getWalletById(10L)!!.copy(name = "Pre-Confirm Wallet"))
        vm.inspectBackupForRestore(vmUri, "vm_backup.zip")
        val afterInspectState = vm.uiState.first { !it.isInspectingBackup && it.pendingRestore != null }
        assertNotNull(afterInspectState.pendingRestore)
        assertEquals("Pre-Confirm Wallet", db.walletDao().getWalletById(10L)?.name)

        // Explicit confirm executes restore
        vm.confirmRestore()
        val afterRestoreState = vm.uiState.first { !it.isRestoringBackup && it.lastRestoreSummary != null }
        assertNull(afterRestoreState.pendingRestore)
        assertEquals("Meezan Bank", db.walletDao().getWalletById(10L)?.name)
        collectJob.cancel()
    }

    // =====================================================================
    // Module 11 Integration Tests: Backup, Restore, Compat, Scheduler, Security & Rollback
    // =====================================================================

    private fun buildModule11BackupRepo(
        reminderStorage: FinancialReminderStorage,
        reminderRepo: FinancialReminderRepository,
        notifPrefsSource: InMemoryNotificationPreferencesSource,
        notifCenter: HisabKitabNotificationCenter,
        reminderScheduler: FinancialReminderWorkScheduler? = null,
        recScheduler: RecurringWorkScheduler? = null,
        repScheduleMgr: ReportScheduleManager? = null,
        integrityChecker: com.hisabkitab.app.repositories.BackupDatabaseIntegrityChecker =
            RoomBackupDatabaseIntegrityChecker(db)
    ): BackupRestoreRepository = BackupRestoreRepository(
        transactionRunner = RoomTransactionRunner(db),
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
        historyStore = historyStore,
        documentGateway = AndroidBackupDocumentGateway(context),
        stagingCacheDir = tempFolder.newFolder("staging_${System.nanoTime()}"),
        integrityChecker = integrityChecker,
        recurringRepository = recurringRepository,
        recurringWorkScheduler = recScheduler,
        reportScheduleManager = repScheduleMgr,
        financialReminderStorage = reminderStorage,
        financialReminderRepository = reminderRepo,
        financialReminderWorkScheduler = reminderScheduler,
        notificationPreferencesSource = notifPrefsSource,
        notificationCenter = notifCenter,
        appVersionName = "1.11.0",
        appVersionCode = 11
    )

    private fun createStubBiometricChecker() = object : BiometricCapabilityChecker {
        override fun checkCapability(): BiometricCapabilityStatus = BiometricCapabilityStatus.AVAILABLE
        override fun supportsStrongBiometric(): Boolean = true
        override fun prepareBiometricCryptoObject(createIfMissing: Boolean): BiometricCryptoPrepResult =
            BiometricCryptoPrepResult.StrongCryptoNotSupported
        override fun clearBiometricKey() = Unit
    }

    private fun initTestWorkManager(): WorkManager {
        val noOpWorkerFactory = object : androidx.work.WorkerFactory() {
            override fun createWorker(
                appContext: Context,
                workerClassName: String,
                workerParameters: androidx.work.WorkerParameters
            ): androidx.work.ListenableWorker =
                object : androidx.work.Worker(appContext, workerParameters) {
                    override fun doWork(): Result = Result.success()
                }
        }
        val wmConfig = Configuration.Builder()
            .setMinimumLoggingLevel(Log.DEBUG)
            .setExecutor(SynchronousExecutor())
            .setWorkerFactory(noOpWorkerFactory)
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, wmConfig)
        return WorkManager.getInstance(context)
    }

    private fun createStubSecurityClock(nowMillis: Long = 1_765_000_000_000L) = object : SecurityClock {
        override fun wallTimeMillis(): Long = nowMillis
        override fun elapsedRealtimeMillis(): Long = 50_000L
        override fun bootCount(): Int = 1
    }

    // Test 21: Module 11 data exported cleanly; delivery history and security secrets excluded
    @Test
    fun `test 21 module 11 backup exports financial reminders and notification preferences while excluding delivery history and security secrets`() = runTest {
        val now = System.currentTimeMillis()
        seedRichMultiModuleData(now = now)

        val secRepo = SecurityRepository(
            credentialStore = SecurityCredentialStore(InMemorySecurityStorageBackend()),
            biometricChecker = createStubBiometricChecker(),
            clock = createStubSecurityClock(now),
            settingsRepository = settingsRepository
        )
        secRepo.setupPin("97531864".toCharArray(), "97531864".toCharArray())
        secRepo.setFingerprintEnabled(true)

        val notifPrefs = InMemoryNotificationPreferencesSource(
            NotificationPreferences(
                allNotificationsEnabled = true,
                budgetAlertsEnabled = false,
                recurringRemindersEnabled = true,
                financialRemindersEnabled = true,
                securityNotificationsEnabled = true,
                soundEnabled = false,
                vibrationEnabled = true,
                hideSensitiveContent = true,
                catchUpMissedReminders = false,
                defaultSnoozeMinutes = 30,
                defaultReminderHour = 8,
                defaultReminderMinute = 45,
                preferredLanguage = ReportLanguage.URDU
            )
        )
        val reminderStore = InMemoryFinancialReminderStore(
            FinancialReminderVaultSnapshot(
                nextReminderId = 15L,
                nextHistoryId = 8L,
                reminders = listOf(
                    FinancialReminderRecord(
                        id = 5L,
                        title = "Pay LESCO Bill",
                        description = "Meter #4421",
                        scheduledAtMillis = now + 3_600_000L,
                        repeatFrequency = FinancialReminderRepeat.MONTHLY,
                        status = FinancialReminderStatus.PENDING,
                        soundEnabled = true,
                        createdAtMillis = now - 10_000L,
                        updatedAtMillis = now - 5_000L
                    ),
                    FinancialReminderRecord(
                        id = 14L,
                        title = "Car Insurance Renewal",
                        description = "Annual policy",
                        scheduledAtMillis = now + 86_400_000L,
                        repeatFrequency = FinancialReminderRepeat.YEARLY,
                        status = FinancialReminderStatus.PAUSED,
                        soundEnabled = false,
                        lastTriggeredForMillis = now - 86_400_000L,
                        lastDeliveryStatus = NotificationDeliveryStatus.POSTED,
                        createdAtMillis = now - 20_000L,
                        updatedAtMillis = now - 1_000L
                    )
                ),
                history = listOf(
                    NotificationHistoryEntry(
                        id = 7L,
                        category = NotificationCategory.FINANCIAL_REMINDERS,
                        sourceId = 5L,
                        title = "Sensitive Delivery Log Should Stay Local",
                        summaryText = "Local device notification tray audit",
                        isRedactedForPrivacy = false,
                        deliveryStatus = NotificationDeliveryStatus.POSTED,
                        channelId = HisabKitabNotificationCenter.CHANNEL_FINANCIAL_REMINDERS,
                        timestampMillis = now - 1_000L
                    )
                )
            )
        )
        val center = HisabKitabNotificationCenter(context, notifPrefs, reminderStore)
        val reminderRepo = FinancialReminderRepository(reminderStore, notifPrefs)
        val m11Repo = buildModule11BackupRepo(reminderStore, reminderRepo, notifPrefs, center)

        val backupFile = File(tempFolder.root, "module11_export.zip")
        val outcome = m11Repo.createManualBackup(Uri.fromFile(backupFile).toString()) as BackupCreateOutcome.Success

        assertEquals(25, outcome.manifest.sections.size)
        assertEquals(2, outcome.entry.financialReminderCount)
        assertTrue(outcome.manifest.sections.any { it.path == BackupConstants.SECTION_FINANCIAL_REMINDERS && it.recordCount == 2 })
        assertTrue(outcome.manifest.sections.any { it.path == BackupConstants.SECTION_NOTIFICATION_PREFERENCES && it.recordCount == 1 })

        // Verify ZIP entries contain NO PINs, Keystore/biometric secrets, or notification delivery history
        val allTextBuilder = StringBuilder()
        ZipFile(backupFile).use { zf ->
            val entries = zf.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                val text = zf.getInputStream(entry).use { it.readBytes().toString(StandardCharsets.UTF_8) }
                allTextBuilder.append(entry.name).append('\n').append(text).append('\n')
            }
        }
        val archiveText = allTextBuilder.toString()
        assertTrue(archiveText.contains("Pay LESCO Bill"))
        assertTrue(archiveText.contains("\"defaultSnoozeMinutes\":30"))
        assertFalse(archiveText.contains("97531864"))
        assertFalse(archiveText.contains("pinVerifier"))
        assertFalse(archiveText.contains("saltBase64"))
        assertFalse(archiveText.contains("verifierBase64"))
        assertFalse(archiveText.contains("Sensitive Delivery Log Should Stay Local"))
    }

    // Test 22: Restore recovers reminders & notification prefs, preserves target App Lock, and resyncs schedulers
    @Test
    fun `test 22 module 11 restore recovers financial reminders notification preferences preserves device app lock and resyncs schedulers`() = runTest {
        val wm = initTestWorkManager()

        val now = System.currentTimeMillis()
        seedRichMultiModuleData(now = now)

        // Source device state
        val sourceNotifPrefs = InMemoryNotificationPreferencesSource(
            NotificationPreferences(
                allNotificationsEnabled = true,
                budgetAlertsEnabled = false,
                recurringRemindersEnabled = true,
                financialRemindersEnabled = true,
                securityNotificationsEnabled = false,
                soundEnabled = false,
                vibrationEnabled = false,
                hideSensitiveContent = true,
                catchUpMissedReminders = false,
                defaultSnoozeMinutes = 45,
                defaultReminderHour = 11,
                defaultReminderMinute = 20,
                preferredLanguage = ReportLanguage.URDU
            )
        )
        val sourceReminderStore = InMemoryFinancialReminderStore(
            FinancialReminderVaultSnapshot(
                nextReminderId = 10L,
                reminders = listOf(
                    FinancialReminderRecord(
                        id = 9L,
                        title = "Zakat Calculation",
                        description = "Annual review",
                        scheduledAtMillis = now + 7_200_000L,
                        repeatFrequency = FinancialReminderRepeat.YEARLY,
                        status = FinancialReminderStatus.PENDING,
                        soundEnabled = true,
                        createdAtMillis = now - 5_000L,
                        updatedAtMillis = now - 2_000L
                    )
                )
            )
        )
        val sourceCenter = HisabKitabNotificationCenter(context, sourceNotifPrefs, sourceReminderStore)
        val sourceReminderRepo = FinancialReminderRepository(sourceReminderStore, sourceNotifPrefs)
        val sourceBackupRepo = buildModule11BackupRepo(sourceReminderStore, sourceReminderRepo, sourceNotifPrefs, sourceCenter)

        val backupFile = File(tempFolder.root, "source_m11.zip")
        assertTrue(sourceBackupRepo.createManualBackup(Uri.fromFile(backupFile).toString()) is BackupCreateOutcome.Success)

        // Target device: different App Lock PIN ("9999"), biometric enabled, different local reminders & delivery history
        db.clearAllTables()
        val targetSecBackend = InMemorySecurityStorageBackend()
        val targetSecRepo = SecurityRepository(
            credentialStore = SecurityCredentialStore(targetSecBackend),
            biometricChecker = createStubBiometricChecker(),
            clock = createStubSecurityClock(now),
            settingsRepository = settingsRepository
        )
        targetSecRepo.setupPin("9999".toCharArray(), "9999".toCharArray())
        targetSecRepo.setFingerprintEnabled(true)
        targetSecRepo.setAutoLockTimeout(AutoLockTimeout.FIVE_MINUTES)

        val targetNotifPrefs = InMemoryNotificationPreferencesSource(NotificationPreferences())
        val targetReminderStore = InMemoryFinancialReminderStore(
            FinancialReminderVaultSnapshot(
                nextReminderId = 4L,
                nextHistoryId = 5L,
                reminders = listOf(
                    FinancialReminderRecord(
                        id = 3L,
                        title = "Old Target Reminder",
                        scheduledAtMillis = now + 10_000L,
                        createdAtMillis = now - 1_000L,
                        updatedAtMillis = now - 1_000L
                    )
                ),
                history = listOf(
                    NotificationHistoryEntry(
                        id = 4L,
                        category = NotificationCategory.SECURITY_NOTIFICATIONS,
                        sourceId = 1L,
                        title = "Target Device Security Audit Entry",
                        summaryText = "Must remain on target device",
                        deliveryStatus = NotificationDeliveryStatus.POSTED,
                        channelId = HisabKitabNotificationCenter.CHANNEL_SECURITY_ALERTS,
                        timestampMillis = now - 500L
                    )
                )
            )
        )
        val targetCenter = HisabKitabNotificationCenter(
            context = context,
            preferencesSource = targetNotifPrefs,
            historyStorage = targetReminderStore,
            isAppLockActiveProvider = { targetSecRepo.securityState.value.appLockEnabled },
            isAppCurrentlyLockedProvider = { targetSecRepo.securityState.value.isLocked }
        )
        val targetReminderRepo = FinancialReminderRepository(targetReminderStore, targetNotifPrefs)
        val targetBackupRepo = buildModule11BackupRepo(
            reminderStorage = targetReminderStore,
            reminderRepo = targetReminderRepo,
            notifPrefsSource = targetNotifPrefs,
            notifCenter = targetCenter,
            reminderScheduler = FinancialReminderWorkScheduler(context),
            recScheduler = RecurringWorkScheduler(context),
            repScheduleMgr = ReportScheduleManager(context)
        )

        val restoreOutcome = targetBackupRepo.restoreFromFile(backupFile) as BackupRestoreOutcome.Success
        assertEquals(1, targetReminderStore.readSnapshot().reminders.size)
        val restoredRem = targetReminderRepo.getReminderById(9L)!!
        assertEquals("Zakat Calculation", restoredRem.title)
        assertEquals(FinancialReminderRepeat.YEARLY, restoredRem.repeatFrequency)
        assertNull(targetReminderRepo.getReminderById(3L))
        // nextReminderId advanced beyond 9L so subsequent creation gets id >= 10L without collision
        assertTrue(targetReminderStore.readSnapshot().nextReminderId >= 10L)

        // Notification preferences restored accurately
        val restoredNotifPrefs = targetNotifPrefs.currentSnapshot()
        assertFalse(restoredNotifPrefs.budgetAlertsEnabled)
        assertFalse(restoredNotifPrefs.securityNotificationsEnabled)
        assertTrue(restoredNotifPrefs.hideSensitiveContent)
        assertEquals(45, restoredNotifPrefs.defaultSnoozeMinutes)
        assertEquals(ReportLanguage.URDU, restoredNotifPrefs.preferredLanguage)

        // Target-device App Lock credentials, biometric lock, and local security history are untouched!
        targetSecRepo.lockNow()
        assertTrue(targetSecRepo.verifyPinForUnlock("9999".toCharArray()) is PinVerificationResult.Success)
        assertTrue(targetSecRepo.securityState.value.appLockEnabled)
        assertTrue(targetSecRepo.securityState.value.fingerprintEnabled)
        assertEquals(AutoLockTimeout.FIVE_MINUTES, targetSecRepo.securityState.value.autoLockTimeout)
        assertTrue(settingsRepository.userPreferences.first().biometricLockEnabled)
        assertEquals("Target Device Security Audit Entry", targetReminderStore.readSnapshot().history.single().title)
        // Because source and target both had biometric enabled, no missing-biometric reconfiguration notice is needed
        assertFalse(restoreOutcome.securityReconfigurationNotice)

        // Schedulers for Financial Reminders, Recurring Transactions, and Reports are all scheduled
        assertTrue(
            wm.getWorkInfosForUniqueWork(FinancialReminderWorkScheduler.UNIQUE_PERIODIC_WORK_NAME)
                .get().any { it.state != WorkInfo.State.CANCELLED }
        )
        assertTrue(
            wm.getWorkInfosForUniqueWork(FinancialReminderWorkScheduler.UNIQUE_NEXT_TRIGGER_WORK_NAME)
                .get().any { it.state != WorkInfo.State.CANCELLED }
        )
        assertTrue(
            wm.getWorkInfosForUniqueWork(RecurringWorkScheduler.UNIQUE_PERIODIC_WORK_NAME)
                .get().any { it.state != WorkInfo.State.CANCELLED }
        )
        val recNextInfos = wm.getWorkInfosForUniqueWork(RecurringWorkScheduler.UNIQUE_NEXT_CHECK_WORK_NAME).get()
        assertTrue(
            "Expected active recurring next-check work, got=$recNextInfos, schedules=${db.recurringDao().getAllSchedulesOnce()}, delay=${recurringRepository.computeNextWakeupDelayMillis()}",
            recNextInfos.any { it.state != WorkInfo.State.CANCELLED }
        )
        assertTrue(
            wm.getWorkInfosForUniqueWork("hisabkitab_report_schedule_monthly")
                .get().any { it.state != WorkInfo.State.CANCELLED }
        )
    }

    // Test 23: Restoring older 23-section backup (without Module 11 data) is handled safely
    @Test
    fun `test 23 restoring older 23-section backup without module 11 data succeeds safely and keeps existing reminders and app lock`() = runTest {
        val wm = initTestWorkManager()

        val now = System.currentTimeMillis()
        seedRichMultiModuleData(now = now)

        // Base `repository` (from setUp) writes pre-Module-11 23-section ZIP
        val legacyFile = File(tempFolder.root, "legacy_23_sections.zip")
        val legacyCreated = repository.createManualBackup(Uri.fromFile(legacyFile).toString()) as BackupCreateOutcome.Success
        assertEquals(23, legacyCreated.manifest.sections.size)

        db.clearAllTables()

        // Target device has App Lock + existing Financial Reminders + NotificationPreferences
        val targetSecRepo = SecurityRepository(
            credentialStore = SecurityCredentialStore(InMemorySecurityStorageBackend()),
            biometricChecker = createStubBiometricChecker(),
            clock = createStubSecurityClock(now),
            settingsRepository = settingsRepository
        )
        targetSecRepo.setupPin("4321".toCharArray(), "4321".toCharArray())

        val targetNotifPrefs = InMemoryNotificationPreferencesSource(
            NotificationPreferences(defaultSnoozeMinutes = 25, hideSensitiveContent = true)
        )
        val targetReminderStore = InMemoryFinancialReminderStore(
            FinancialReminderVaultSnapshot(
                nextReminderId = 2L,
                reminders = listOf(
                    FinancialReminderRecord(
                        id = 1L,
                        title = "Existing Device Reminder",
                        scheduledAtMillis = now + 5_400_000L,
                        createdAtMillis = now - 1_000L,
                        updatedAtMillis = now - 1_000L
                    )
                )
            )
        )
        val targetCenter = HisabKitabNotificationCenter(context, targetNotifPrefs, targetReminderStore)
        val targetReminderRepo = FinancialReminderRepository(targetReminderStore, targetNotifPrefs)
        val targetBackupRepo = buildModule11BackupRepo(
            reminderStorage = targetReminderStore,
            reminderRepo = targetReminderRepo,
            notifPrefsSource = targetNotifPrefs,
            notifCenter = targetCenter,
            reminderScheduler = FinancialReminderWorkScheduler(context),
            recScheduler = RecurringWorkScheduler(context),
            repScheduleMgr = ReportScheduleManager(context)
        )

        val outcome = targetBackupRepo.restoreFromFile(legacyFile) as BackupRestoreOutcome.Success
        assertTrue(outcome.warnings.any { it.contains("Financial Reminders") })

        // Room tables restored cleanly AND existing device reminders, notification prefs, and App Lock stayed intact
        assertEquals("Meezan Bank", db.walletDao().getWalletById(10L)?.name)
        assertEquals("Existing Device Reminder", targetReminderRepo.getReminderById(1L)?.title)
        assertEquals(25, targetNotifPrefs.currentSnapshot().defaultSnoozeMinutes)
        assertTrue(targetNotifPrefs.currentSnapshot().hideSensitiveContent)
        targetSecRepo.lockNow()
        assertTrue(targetSecRepo.verifyPinForUnlock("4321".toCharArray()) is PinVerificationResult.Success)
        assertTrue(
            wm.getWorkInfosForUniqueWork(FinancialReminderWorkScheduler.UNIQUE_NEXT_TRIGGER_WORK_NAME)
                .get().any { it.state != WorkInfo.State.CANCELLED }
        )
    }

    // Test 24: Invalid Module 11 payload validation + rollback on failure
    @Test
    fun `test 24 invalid module 11 backup data is rejected before mutation and mid-restore failure rolls back atomically`() = runTest {
        val now = System.currentTimeMillis()
        seedRichMultiModuleData(now = now)

        val notifPrefs = InMemoryNotificationPreferencesSource(
            NotificationPreferences(defaultSnoozeMinutes = 15, hideSensitiveContent = false)
        )
        val reminderStore = InMemoryFinancialReminderStore(
            FinancialReminderVaultSnapshot(
                nextReminderId = 2L,
                reminders = listOf(
                    FinancialReminderRecord(
                        id = 1L,
                        title = "Valid Reminder",
                        scheduledAtMillis = now + 3_600_000L,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
            )
        )
        val center = HisabKitabNotificationCenter(context, notifPrefs, reminderStore)
        val reminderRepo = FinancialReminderRepository(reminderStore, notifPrefs)
        val m11Repo = buildModule11BackupRepo(reminderStore, reminderRepo, notifPrefs, center)

        val validZip = File(tempFolder.root, "valid_m11_for_validation.zip")
        m11Repo.createManualBackup(Uri.fromFile(validZip).toString())

        // 1. Corrupt financial_reminders.json with blank title + valid manifest checksum -> rejected before mutation
        val invalidReminderZip = File(tempFolder.root, "invalid_reminder_signed.zip")
        var newRemSha = ""
        rewriteZipReplacing(validZip, invalidReminderZip) { name, bytes ->
            if (name == BackupConstants.SECTION_FINANCIAL_REMINDERS) {
                val arr = JSONArray(bytes.toString(StandardCharsets.UTF_8))
                arr.getJSONObject(0).put("title", "   ")
                val updated = arr.toString().toByteArray(StandardCharsets.UTF_8)
                newRemSha = BackupArchiveEngine.sha256Hex(updated)
                updated
            } else bytes
        }
        val finalInvalidRemZip = File(tempFolder.root, "invalid_reminder_final.zip")
        rewriteZipReplacing(invalidReminderZip, finalInvalidRemZip) { name, bytes ->
            if (name == BackupConstants.MANIFEST_ENTRY_NAME) {
                val manifest = BackupSerializer.decodeManifest(bytes.toString(StandardCharsets.UTF_8))
                val secs = manifest.sections.map {
                    if (it.path == BackupConstants.SECTION_FINANCIAL_REMINDERS) it.copy(sha256 = newRemSha) else it
                }
                BackupSerializer.encodeManifest(
                    manifest.copy(sections = secs, payloadAggregateSha256 = BackupArchiveEngine.computeAggregateChecksum(secs))
                ).toByteArray(StandardCharsets.UTF_8)
            } else bytes
        }
        val inspectBadRem = BackupArchiveEngine.inspectAndVerifyArchive(finalInvalidRemZip)
        assertTrue(inspectBadRem is BackupInspectionResult.Invalid)
        assertEquals(BackupErrorReason.INVALID_DATA_OR_FOREIGN_KEY, (inspectBadRem as BackupInspectionResult.Invalid).reason)

        // 2. Corrupt notification_preferences.json with invalid snoozeMinutes = 0 -> rejected before mutation
        val invalidPrefsZip = File(tempFolder.root, "invalid_prefs_signed.zip")
        var newPrefsSha = ""
        rewriteZipReplacing(validZip, invalidPrefsZip) { name, bytes ->
            if (name == BackupConstants.SECTION_NOTIFICATION_PREFERENCES) {
                val arr = JSONArray(bytes.toString(StandardCharsets.UTF_8))
                arr.getJSONObject(0).put("defaultSnoozeMinutes", 0)
                val updated = arr.toString().toByteArray(StandardCharsets.UTF_8)
                newPrefsSha = BackupArchiveEngine.sha256Hex(updated)
                updated
            } else bytes
        }
        val finalInvalidPrefsZip = File(tempFolder.root, "invalid_prefs_final.zip")
        rewriteZipReplacing(invalidPrefsZip, finalInvalidPrefsZip) { name, bytes ->
            if (name == BackupConstants.MANIFEST_ENTRY_NAME) {
                val manifest = BackupSerializer.decodeManifest(bytes.toString(StandardCharsets.UTF_8))
                val secs = manifest.sections.map {
                    if (it.path == BackupConstants.SECTION_NOTIFICATION_PREFERENCES) it.copy(sha256 = newPrefsSha) else it
                }
                BackupSerializer.encodeManifest(
                    manifest.copy(sections = secs, payloadAggregateSha256 = BackupArchiveEngine.computeAggregateChecksum(secs))
                ).toByteArray(StandardCharsets.UTF_8)
            } else bytes
        }
        val inspectBadPrefs = BackupArchiveEngine.inspectAndVerifyArchive(finalInvalidPrefsZip)
        assertTrue(inspectBadPrefs is BackupInspectionResult.Invalid)
        assertEquals(BackupErrorReason.INVALID_DATA_OR_FOREIGN_KEY, (inspectBadPrefs as BackupInspectionResult.Invalid).reason)

        // 3. Simulated DB failure mid-transaction leaves Room, FinancialReminderStore, and NotificationPreferences untouched
        db.walletDao().updateWallet(db.walletDao().getWalletById(10L)!!.copy(name = "Live Pre-Fail Bank"))
        reminderRepo.createReminder("Local New Reminder", null, now + 9_000_000L, FinancialReminderRepeat.ONE_TIME)
        notifPrefs.update { it.copy(defaultSnoozeMinutes = 60, hideSensitiveContent = true) }

        val dbFailingRepo = buildModule11BackupRepo(
            reminderStorage = reminderStore,
            reminderRepo = reminderRepo,
            notifPrefsSource = notifPrefs,
            notifCenter = center,
            integrityChecker = object : com.hisabkitab.app.repositories.BackupDatabaseIntegrityChecker {
                override fun verifyDatabaseReadable() = Unit
                override fun verifyNoForeignKeyViolations() {
                    throw IllegalStateException("Simulated SQLite rollback")
                }
            }
        )
        val dbFailRes = dbFailingRepo.restoreFromFile(validZip)
        assertTrue(dbFailRes is BackupRestoreOutcome.Failure)
        assertEquals("Live Pre-Fail Bank", db.walletDao().getWalletById(10L)?.name)
        assertEquals(2, reminderStore.readSnapshot().reminders.size)
        assertEquals(60, notifPrefs.currentSnapshot().defaultSnoozeMinutes)
        assertTrue(notifPrefs.currentSnapshot().hideSensitiveContent)

        // 4. Simulated FinancialReminderStorage write failure after DB commit rolls back DataStores cleanly
        val failingStorage = object : FinancialReminderStorage by reminderStore {
            override suspend fun mutateSnapshot(
                transform: (FinancialReminderVaultSnapshot) -> FinancialReminderVaultSnapshot
            ): FinancialReminderVaultSnapshot {
                throw java.io.IOException("Simulated disk write failure")
            }
        }
        val storeFailingRepo = buildModule11BackupRepo(
            reminderStorage = failingStorage,
            reminderRepo = reminderRepo,
            notifPrefsSource = notifPrefs,
            notifCenter = center
        )
        val storeFailRes = storeFailingRepo.restoreFromFile(validZip)
        assertTrue(storeFailRes is BackupRestoreOutcome.Failure)
        assertEquals(BackupErrorReason.WRITE_FAILED, (storeFailRes as BackupRestoreOutcome.Failure).reason)
        // Room DB, NotificationPreferences & UserPreferences all rolled back cleanly to pre-restore state
        assertEquals("Live Pre-Fail Bank", db.walletDao().getWalletById(10L)?.name)
        assertEquals(60, notifPrefs.currentSnapshot().defaultSnoozeMinutes)
        assertTrue(notifPrefs.currentSnapshot().hideSensitiveContent)
    }

    private fun rewriteZipReplacing(
        source: File,
        destination: File,
        transform: (String, ByteArray) -> ByteArray
    ) {
        ZipFile(source).use { zf ->
            ZipOutputStream(FileOutputStream(destination)).use { zos ->
                val entries = zf.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val raw = zf.getInputStream(entry).use { it.readBytes() }
                    val nextBytes = transform(entry.name, raw)
                    zos.putNextEntry(ZipEntry(entry.name))
                    zos.write(nextBytes)
                    zos.closeEntry()
                }
            }
        }
    }

    private fun rewriteZipFiltering(
        source: File,
        destination: File,
        predicate: (String) -> Boolean
    ) {
        ZipFile(source).use { zf ->
            ZipOutputStream(FileOutputStream(destination)).use { zos ->
                val entries = zf.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (!predicate(entry.name)) continue
                    val raw = zf.getInputStream(entry).use { it.readBytes() }
                    zos.putNextEntry(ZipEntry(entry.name))
                    zos.write(raw)
                    zos.closeEntry()
                }
            }
        }
    }
}
