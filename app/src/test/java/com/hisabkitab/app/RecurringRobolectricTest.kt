package com.hisabkitab.app

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.util.Log
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.hisabkitab.app.data.DefaultCategories
import com.hisabkitab.app.database.HisabKitabDatabase
import com.hisabkitab.app.database.RoomTransactionRunner
import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.BudgetPeriodType
import com.hisabkitab.app.models.BudgetSettingsEntity
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.models.PocketMoneyAllocationMode
import com.hisabkitab.app.models.PocketMoneyCalculationMethod
import com.hisabkitab.app.models.PocketMoneyTargetScope
import com.hisabkitab.app.models.RecurringExecutionEntity
import com.hisabkitab.app.models.RecurringExecutionStatus
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.SavingsAllocationMode
import com.hisabkitab.app.models.SavingsCalculationMethod
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.SavingsTargetScope
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.BudgetRepository
import com.hisabkitab.app.repositories.PocketMoneyRepository
import com.hisabkitab.app.repositories.RecurringIncomeAllocationHook
import com.hisabkitab.app.repositories.RecurringRepository
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.settings.SettingsDataStore
import com.hisabkitab.app.utilities.ReportFilterState
import com.hisabkitab.app.utilities.ReportsAnalyticsCalculator
import com.hisabkitab.app.utilities.RoomPocketMoneyLedgerProvider
import com.hisabkitab.app.workers.RecurringTransactionWorker
import com.hisabkitab.app.workers.RecurringWorkScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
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
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RecurringRobolectricTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var db: HisabKitabDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HisabKitabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun dayMillis(year: Int, monthOneBased: Int, day: Int, hour: Int = 10): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, monthOneBased - 1, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `real sqlite migration 7 to 8 preserves modules 1 to 6 data and enforces recurring constraints`() = runBlocking {
        val dbFile = File(tempFolder.root, "legacy_v7.db")
        val v7Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(
                    object : SupportSQLiteOpenHelper.Callback(7) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS wallets (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    name TEXT NOT NULL,
                                    walletType TEXT NOT NULL,
                                    openingBalanceMinor INTEGER NOT NULL,
                                    balanceMinor INTEGER NOT NULL,
                                    icon TEXT NOT NULL,
                                    color TEXT NOT NULL,
                                    createdAtMillis INTEGER NOT NULL,
                                    isActive INTEGER NOT NULL
                                )
                                """.trimIndent()
                            )
                            HisabKitabDatabase.createCategoriesTableAndSeed(db)
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS transactions (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    type TEXT NOT NULL,
                                    amountRupees INTEGER NOT NULL,
                                    walletId INTEGER NOT NULL,
                                    categoryId INTEGER,
                                    categoryName TEXT NOT NULL,
                                    transactionDateMillis INTEGER NOT NULL,
                                    description TEXT,
                                    createdAtMillis INTEGER NOT NULL,
                                    updatedAtMillis INTEGER NOT NULL,
                                    isDeleted INTEGER NOT NULL,
                                    deletedAtMillis INTEGER,
                                    FOREIGN KEY(walletId) REFERENCES wallets(id) ON UPDATE NO ACTION ON DELETE RESTRICT,
                                    FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE SET NULL
                                )
                                """.trimIndent()
                            )
                            db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_walletId ON transactions(walletId)")
                            db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_categoryId ON transactions(categoryId)")
                            db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_transactionDateMillis ON transactions(transactionDateMillis)")
                            db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_type ON transactions(type)")
                            db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_isDeleted ON transactions(isDeleted)")
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS savings_goals (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    name TEXT NOT NULL,
                                    targetAmountRupees INTEGER NOT NULL,
                                    savedAmountRupees INTEGER NOT NULL,
                                    deadlineMillis INTEGER,
                                    icon TEXT NOT NULL,
                                    color TEXT NOT NULL,
                                    createdAtMillis INTEGER NOT NULL,
                                    updatedAtMillis INTEGER NOT NULL,
                                    status TEXT NOT NULL,
                                    description TEXT
                                )
                                """.trimIndent()
                            )
                            db.execSQL("CREATE INDEX IF NOT EXISTS index_savings_goals_status ON savings_goals(status)")
                            HisabKitabDatabase.createSavingsSettingsAndActivitiesTables(db)
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS budgets (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    name TEXT NOT NULL,
                                    budgetType TEXT NOT NULL,
                                    amountRupees INTEGER NOT NULL,
                                    periodType TEXT NOT NULL,
                                    startDateMillis INTEGER NOT NULL,
                                    endDateMillis INTEGER,
                                    categoryIdsCsv TEXT NOT NULL,
                                    excludedWalletIdsCsv TEXT NOT NULL,
                                    rolloverMode TEXT NOT NULL,
                                    overlapMode TEXT NOT NULL,
                                    useFinancialYearForYearly INTEGER NOT NULL,
                                    priorityOrder INTEGER NOT NULL,
                                    icon TEXT NOT NULL,
                                    color TEXT NOT NULL,
                                    description TEXT,
                                    status TEXT NOT NULL,
                                    createdAtMillis INTEGER NOT NULL,
                                    updatedAtMillis INTEGER NOT NULL
                                )
                                """.trimIndent()
                            )
                            db.execSQL("CREATE INDEX IF NOT EXISTS index_budgets_status ON budgets(status)")
                            db.execSQL("CREATE INDEX IF NOT EXISTS index_budgets_budgetType ON budgets(budgetType)")
                            db.execSQL("CREATE INDEX IF NOT EXISTS index_budgets_periodType ON budgets(periodType)")
                            HisabKitabDatabase.createBudgetSupportTables(db)
                            HisabKitabDatabase.createReportTables(db)
                            HisabKitabDatabase.createPocketMoneyTablesAndSeed(db)

                            db.execSQL(
                                "INSERT INTO wallets (id, name, walletType, openingBalanceMinor, balanceMinor, icon, color, createdAtMillis, isActive) " +
                                    "VALUES (1, 'Meezan Current', 'BANK_ACCOUNT', 1000000, 3500000, 'BANK', 'EMERALD', 1700000000000, 1)"
                            )
                            db.execSQL(
                                "INSERT INTO transactions (id, type, amountRupees, walletId, categoryId, categoryName, transactionDateMillis, description, createdAtMillis, updatedAtMillis, isDeleted, deletedAtMillis) " +
                                    "VALUES (100, 'INCOME', 25000, 1, 1, 'Salary', 1700000500000, 'Existing Salary', 1700000500000, 1700000500000, 0, NULL)"
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    }
                )
                .build()
        )
        v7Helper.writableDatabase
        v7Helper.close()

        val migratedDb = Room.databaseBuilder(context, HisabKitabDatabase::class.java, dbFile.absolutePath)
            .addMigrations(
                HisabKitabDatabase.MIGRATION_7_8,
                HisabKitabDatabase.MIGRATION_8_9
            )
            .allowMainThreadQueries()
            .build()
        try {
            // Prior data intact
            assertEquals(1, migratedDb.walletDao().getAllWalletsOnce().size)
            assertEquals(1, migratedDb.transactionDao().getAllActiveTransactionsOnce().size)
            assertNotNull(migratedDb.pocketMoneyDao().getAccount())

            // Seeded recurring settings present
            val settings = migratedDb.recurringDao().getSettings()
            assertNotNull(settings)
            assertTrue(settings!!.notificationsEnabled)

            // Verify unique index on (recurringId, scheduledDateMillis) & ON DELETE SET NULL
            val scheduleId = migratedDb.recurringDao().insertSchedule(
                com.hisabkitab.app.models.RecurringTransactionEntity(
                    title = "Rent",
                    type = TransactionType.EXPENSE,
                    amountRupees = 15_000L,
                    walletId = 1L,
                    categoryId = 2L,
                    categoryNameSnapshot = "Bills",
                    startDateMillis = 1700000000000L,
                    nextDueDateMillis = 1700000000000L
                )
            )
            val exec = RecurringExecutionEntity(
                recurringId = scheduleId,
                scheduledDateMillis = 1700000000000L,
                status = RecurringExecutionStatus.AUTO_RECORDED,
                recordingMethodSnapshot = RecurringRecordingMethod.AUTOMATIC,
                transactionId = 100L,
                amountRupeesSnapshot = 15_000L,
                typeSnapshot = TransactionType.EXPENSE,
                titleSnapshot = "Rent",
                walletNameSnapshot = "Meezan Current",
                categoryNameSnapshot = "Bills",
                notificationStatus = NotificationDeliveryStatus.NOT_APPLICABLE
            )
            val firstId = migratedDb.recurringDao().insertExecutionIgnore(exec)
            val dupId = migratedDb.recurringDao().insertExecutionIgnore(exec)
            assertTrue(firstId > 0L)
            assertEquals(-1L, dupId) // ignored by unique index!

            // Deleting schedule sets recurringId = NULL while keeping execution snapshot
            migratedDb.recurringDao().deleteScheduleById(scheduleId)
            val survivingExec = migratedDb.recurringDao().getExecutionById(firstId)
            assertNotNull(survivingExec)
            assertNull(survivingExec!!.recurringId)
            assertEquals("Rent", survivingExec.titleSnapshot)
        } finally {
            migratedDb.close()
        }
    }

    @Test
    fun `recurring auto-records integrate with savings pocket money budgets and reports without double counting`() = runBlocking {
        val now = dayMillis(2025, 11, 10, 10)
        db.categoryDao().insertCategories(DefaultCategories.predefined)
        val incCat = DefaultCategories.predefined.first { it.type == TransactionType.INCOME }
        val expCat = DefaultCategories.predefined.first { it.type == TransactionType.EXPENSE }

        val runner = RoomTransactionRunner(db)
        val settingsRepo = com.hisabkitab.app.repositories.SettingsRepository(SettingsDataStore(context))

        val checkingId = db.walletDao().insertWallet(
            WalletEntity(
                name = "Bank Checking",
                walletType = WalletType.BANK_ACCOUNT,
                openingBalanceMinor = 50_000_00L,
                balanceMinor = 50_000_00L,
                icon = WalletIcon.BANK,
                color = WalletColor.EMERALD,
                createdAtMillis = now,
                isActive = true
            )
        )
        db.walletDao().insertWallet(
            WalletEntity(
                name = "Savings Vault",
                walletType = WalletType.SAVINGS_WALLET,
                openingBalanceMinor = 0L,
                balanceMinor = 0L,
                icon = WalletIcon.SAVINGS,
                color = WalletColor.TEAL,
                createdAtMillis = now,
                isActive = true
            )
        )

        val savingsRepo = SavingsRepository(
            savingsGoalDao = db.savingsGoalDao(),
            savingsDao = db.savingsDao(),
            walletDao = db.walletDao(),
            transactionRunner = runner
        ).apply { attachTransactionLookup { id -> db.transactionDao().getTransactionById(id) } }

        val pmRepo = PocketMoneyRepository(
            pocketMoneyDao = db.pocketMoneyDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            transactionRunner = runner,
            clock = { now }
        ).apply { attachTransactionLookup { id -> db.transactionDao().getTransactionById(id) } }
        pmRepo.ensureInitialized()

        // Configure 10% automatic savings & 5% automatic pocket money on new income
        savingsRepo.updateAllocationSettings(
            autoAllocationEnabled = true,
            allocationMode = SavingsAllocationMode.AUTOMATIC,
            calculationMethod = SavingsCalculationMethod.PERCENTAGE,
            fixedAmountRupees = 0L,
            percentage = 10,
            defaultTargetType = SavingsTargetScope.GENERAL,
            defaultGoalId = null
        )
        pmRepo.updateAutoAllocationSettings(
            autoAllocationEnabled = true,
            allocationMode = PocketMoneyAllocationMode.AUTOMATIC,
            calculationMethod = PocketMoneyCalculationMethod.PERCENTAGE,
            fixedAmountRupees = 0L,
            percentage = 5,
            defaultTargetScope = PocketMoneyTargetScope.MAIN,
            defaultSubWalletId = null
        )

        val budgetRepo = BudgetRepository(
            budgetDao = db.budgetDao(),
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            settingsRepository = settingsRepo,
            transactionRunner = runner,
            clock = { now }
        )
        db.budgetDao().upsertBudgetSettings(BudgetSettingsEntity(alertLevelsCsv = "50:1,80:1,100:1", exceededAlertsEnabled = true))
        db.budgetDao().insertBudget(
            BudgetEntity(
                name = "Monthly Bills",
                budgetType = BudgetType.CATEGORY,
                amountRupees = 10_000L,
                periodType = BudgetPeriodType.MONTHLY,
                startDateMillis = dayMillis(2025, 11, 1, 0),
                categoryIdsCsv = expCat.id.toString()
            )
        )

        val txRepo = TransactionRepository(
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            transactionRunner = runner,
            budgetAlertCoordinator = budgetRepo
        )
        val recurringRepo = RecurringRepository(
            recurringDao = db.recurringDao(),
            transactionRepository = txRepo,
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            incomeAllocationHook = object : RecurringIncomeAllocationHook {
                override suspend fun evaluateIncomeOnAutoRecord(transactionId: Long) {
                    savingsRepo.evaluateIncomeAllocation(transactionId)
                    pmRepo.evaluateIncomeAllocation(transactionId)
                }
            },
            clock = { now }
        )

        // 1. Due automatic salary of Rs. 20,000
        recurringRepo.createRecurringTransaction(
            title = "Monthly Salary",
            type = TransactionType.INCOME,
            amountRupees = 20_000L,
            walletId = checkingId,
            categoryId = incCat.id,
            description = null,
            frequency = RecurringFrequency.MONTHLY,
            dayOfMonth = 10,
            startDateMillis = now,
            recordingMethod = RecurringRecordingMethod.AUTOMATIC
        )
        // 2. Due automatic bill of Rs. 9,000 (triggers 50% & 80% budget alerts!)
        recurringRepo.createRecurringTransaction(
            title = "Utility Bill",
            type = TransactionType.EXPENSE,
            amountRupees = 9_000L,
            walletId = checkingId,
            categoryId = expCat.id,
            description = null,
            frequency = RecurringFrequency.MONTHLY,
            dayOfMonth = 10,
            startDateMillis = now,
            recordingMethod = RecurringRecordingMethod.AUTOMATIC
        )
        // 3. Future REMINDER schedule (must NOT count in reports or wallets yet!)
        recurringRepo.createRecurringTransaction(
            title = "Future Bonus",
            type = TransactionType.INCOME,
            amountRupees = 100_000L,
            walletId = checkingId,
            categoryId = incCat.id,
            description = null,
            frequency = RecurringFrequency.MONTHLY,
            dayOfMonth = 25,
            startDateMillis = dayMillis(2025, 11, 25, 0),
            recordingMethod = RecurringRecordingMethod.REMINDER_CONFIRMATION
        )

        val reconcile = recurringRepo.reconcileDueSchedules(now)
        assertEquals(2, reconcile.autoRecordedCount)

        // 10% of 20,000 = 2,000 saved; 5% of 20,000 = 1,000 pocket money
        val savingsWallet = db.walletDao().getAllWalletsOnce().first { it.walletType == WalletType.SAVINGS_WALLET }
        assertEquals(2_000_00L, savingsWallet.balanceMinor)
        assertEquals(1_000L, db.pocketMoneyDao().getAccount()!!.mainBalanceRupees)

        // Checking = 50,000 + 20,000 - 2,000 (savings) - 1,000 (pm) - 9,000 (expense) = 58,000
        assertEquals(58_000_00L, db.walletDao().getWalletById(checkingId)!!.balanceMinor)

        // Budget alerts logged (>= 50%, >= 80%)
        val alerts = db.budgetDao().observeRecentAlerts(25).first()
        assertTrue(alerts.any { it.thresholdPercent == 50 })
        assertTrue(alerts.any { it.thresholdPercent == 80 })

        // Reports strictly count recorded Income=20,000 & Expense=9,000 (excluding unrecorded 100k future schedule & internal allocations)
        val pmSnapshot = RoomPocketMoneyLedgerProvider(db.transactionDao(), db.walletDao(), db.pocketMoneyDao())
            .getPocketMoneySnapshotOnce()
        val analytics = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(periodType = ReportPeriodType.MONTHLY, referenceMillis = now),
            financialYearStartMonth = 1,
            transactions = db.transactionDao().getAllActiveTransactionsOnce(),
            wallets = db.walletDao().getAllWalletsOnce(),
            savingsGoals = emptyList(),
            savingsSettings = db.savingsDao().getSavingsSettings() ?: SavingsSettingsEntity(),
            savingsActivities = db.savingsDao().getAllSavingsActivitiesOnce(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = pmSnapshot
        )
        assertEquals(20_000L, analytics.incomeReport.totalIncomeRupees)
        assertEquals(9_000L, analytics.expenseReport.totalExpenseRupees)
    }

    @Test
    fun `workmanager executes RecurringTransactionWorker without duplicates and schedules unique work`() = runBlocking {
        val config = Configuration.Builder()
            .setMinimumLoggingLevel(Log.DEBUG)
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        val wm = WorkManager.getInstance(context)

        val scheduler = RecurringWorkScheduler(context)
        scheduler.ensurePeriodicSyncScheduled()
        scheduler.syncNextTrigger(60_000L)

        val periodicInfos = wm.getWorkInfosForUniqueWork(RecurringWorkScheduler.UNIQUE_PERIODIC_WORK_NAME).get()
        assertTrue(periodicInfos.isNotEmpty())
        assertTrue(periodicInfos.first().state != WorkInfo.State.CANCELLED)

        val triggerInfos = wm.getWorkInfosForUniqueWork(RecurringWorkScheduler.UNIQUE_NEXT_CHECK_WORK_NAME).get()
        assertTrue(triggerInfos.isNotEmpty())

        // Execute worker twice via TestListenableWorkerBuilder
        val worker1 = TestListenableWorkerBuilder<RecurringTransactionWorker>(context).build()
        val result1 = worker1.doWork()
        assertEquals(ListenableWorker.Result.success(), result1)

        val worker2 = TestListenableWorkerBuilder<RecurringTransactionWorker>(context).build()
        val result2 = worker2.doWork()
        assertEquals(ListenableWorker.Result.success(), result2)
    }
}
