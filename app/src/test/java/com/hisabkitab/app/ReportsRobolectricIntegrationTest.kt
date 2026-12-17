package com.hisabkitab.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.hisabkitab.app.data.AppContainer
import com.hisabkitab.app.database.HisabKitabDatabase
import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.ReportExportFormat
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.ReportScheduleFrequency
import com.hisabkitab.app.models.ReportSection
import com.hisabkitab.app.models.SavedReportConfigurationEntity
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.utilities.PdfDocumentTarget
import com.hisabkitab.app.utilities.PdfPageHandle
import com.hisabkitab.app.utilities.PocketMoneyLedgerSnapshot
import com.hisabkitab.app.utilities.ReportExportOptions
import com.hisabkitab.app.utilities.ReportFilterState
import com.hisabkitab.app.utilities.ReportPdfExporter
import com.hisabkitab.app.utilities.ReportsAnalyticsCalculator
import com.hisabkitab.app.workers.ScheduledReportWorker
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
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.io.OutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReportsRobolectricIntegrationTest {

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

    private class RecordingBitmapPdfDocumentTarget : PdfDocumentTarget {
        val finishedPages = mutableListOf<Bitmap>()
        private var currentPage: PageImpl? = null
        private var closed = false

        private class PageImpl(
            val pageNumber: Int,
            val bitmap: Bitmap,
            override val canvas: Canvas
        ) : PdfPageHandle

        override fun startPage(width: Int, height: Int, pageNumber: Int): PdfPageHandle {
            check(!closed) { "document is closed!" }
            check(currentPage == null) { "previous page not finished!" }
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            return PageImpl(pageNumber, bitmap, Canvas(bitmap)).also { currentPage = it }
        }

        override fun finishPage(page: PdfPageHandle) {
            check(!closed) { "document is closed!" }
            val impl = page as PageImpl
            check(currentPage === impl) { "mismatched page!" }
            finishedPages.add(impl.bitmap)
            currentPage = null
        }

        override fun writeTo(outputStream: OutputStream) {
            check(!closed) { "document is closed!" }
            check(currentPage == null) { "active page not finished before writeTo!" }
            outputStream.write(
                "%PDF-1.4\n% Recorded ${finishedPages.size} pages\n%%EOF\n".toByteArray(Charsets.US_ASCII)
            )
        }

        override fun close() {
            closed = true
        }
    }

    @Test
    fun `pdf exporter renders english and urdu rtl pages without lifecycle errors`() {
        val now = System.currentTimeMillis()
        val bundle = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(periodType = ReportPeriodType.MONTHLY, referenceMillis = now),
            financialYearStartMonth = 7,
            transactions = listOf(
                TransactionEntity(1L, TransactionType.INCOME, 75_000L, 1L, 1L, "Salary", now),
                TransactionEntity(2L, TransactionType.EXPENSE, 18_000L, 1L, 6L, "Groceries", now)
            ),
            wallets = listOf(
                WalletEntity(1L, "Meezan Bank", WalletType.BANK_ACCOUNT, balanceMinor = 57_000_00L)
            ),
            savingsGoals = emptyList(),
            savingsSettings = com.hisabkitab.app.models.SavingsSettingsEntity(),
            savingsActivities = emptyList(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = PocketMoneyLedgerSnapshot()
        )

        val enRecorder = RecordingBitmapPdfDocumentTarget()
        val enPdf = File(tempFolder.root, "statement_en.pdf")
        ReportPdfExporter.exportToFile(
            outputFile = enPdf,
            bundle = bundle,
            options = ReportExportOptions(
                title = "HisabKitab Statement",
                personalName = "Zainab",
                showPersonalDetails = true,
                customLogoFilePath = null,
                sections = ReportSection.entries.toSet(),
                language = ReportLanguage.ENGLISH,
                currency = CurrencyOption.PKR
            ),
            targetFactory = { enRecorder }
        )
        assertTrue(enPdf.exists() && enPdf.length() > 10L)
        assertTrue(enRecorder.finishedPages.size >= 2)
        assertEquals(595, enRecorder.finishedPages.first().width)
        assertEquals(842, enRecorder.finishedPages.first().height)
        assertTrue(String(enPdf.readBytes().copyOfRange(0, 5), Charsets.US_ASCII) == "%PDF-")

        val urRecorder = RecordingBitmapPdfDocumentTarget()
        val urPdf = File(tempFolder.root, "statement_ur.pdf")
        ReportPdfExporter.exportToFile(
            outputFile = urPdf,
            bundle = bundle,
            options = ReportExportOptions(
                title = "حساب کتاب مالی بیان",
                personalName = "زینب",
                showPersonalDetails = true,
                customLogoFilePath = null,
                sections = ReportSection.entries.toSet(),
                language = ReportLanguage.URDU,
                currency = CurrencyOption.PKR
            ),
            targetFactory = { urRecorder }
        )
        assertTrue(urPdf.exists() && urPdf.length() > 10L)
        assertTrue(urRecorder.finishedPages.size >= 2)
        assertTrue(String(urPdf.readBytes().copyOfRange(0, 5), Charsets.US_ASCII) == "%PDF-")
    }

    @Test
    fun `scheduled report worker runs cleanly and deduplicates repeated executions`() = runBlocking {
        val container = AppContainer.getInstance(context)
        container.reportRepository.updateReportPreferences {
            it.copy(
                dailySummaryEnabled = true,
                dailyHour = 0,
                dailyMinute = 0,
                autoExportFormat = ReportExportFormat.EXCEL
            )
        }

        val worker1 = TestListenableWorkerBuilder<ScheduledReportWorker>(context)
            .setInputData(
                workDataOf(
                    ScheduledReportWorker.KEY_FREQUENCY to ReportScheduleFrequency.DAILY.name,
                    ScheduledReportWorker.KEY_FORCE_GENERATE to true
                )
            )
            .build()
        val result1 = worker1.doWork()
        assertEquals(ListenableWorker.Result.success(), result1)

        val historyAfterFirst = container.reportRepository.reportHistory.first()
        val autoDailyCount1 = historyAfterFirst.count {
            it.isAutoGenerated && it.scheduleFrequency == ReportScheduleFrequency.DAILY
        }
        assertEquals(1, autoDailyCount1)
        val generatedFile = historyAfterFirst.first { it.isAutoGenerated }.filePath
        assertNotNull(generatedFile)
        assertTrue(File(generatedFile!!).exists())

        // Second execution for same day must not create duplicate history rows
        val worker2 = TestListenableWorkerBuilder<ScheduledReportWorker>(context)
            .setInputData(
                workDataOf(
                    ScheduledReportWorker.KEY_FREQUENCY to ReportScheduleFrequency.DAILY.name,
                    ScheduledReportWorker.KEY_FORCE_GENERATE to true
                )
            )
            .build()
        val result2 = worker2.doWork()
        assertEquals(ListenableWorker.Result.success(), result2)

        val autoDailyCount2 = container.reportRepository.reportHistory.first().count {
            it.isAutoGenerated && it.scheduleFrequency == ReportScheduleFrequency.DAILY
        }
        assertEquals(1, autoDailyCount2)
    }

    @Test
    fun `pdf exporter deletes partial output file when writeTo throws`() {
        val now = System.currentTimeMillis()
        val bundle = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(periodType = ReportPeriodType.MONTHLY, referenceMillis = now),
            financialYearStartMonth = 7,
            transactions = listOf(
                TransactionEntity(1L, TransactionType.INCOME, 25_000L, 1L, 1L, "Salary", now)
            ),
            wallets = listOf(WalletEntity(1L, "Cash", WalletType.CASH_IN_HAND, balanceMinor = 25_000_00L)),
            savingsGoals = emptyList(),
            savingsSettings = com.hisabkitab.app.models.SavingsSettingsEntity(),
            savingsActivities = emptyList(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = PocketMoneyLedgerSnapshot()
        )
        val partialFile = File(tempFolder.root, "partial_fail.pdf")
        var caught = false
        try {
            ReportPdfExporter.exportToFile(
                outputFile = partialFile,
                bundle = bundle,
                options = ReportExportOptions(
                    title = "Failure Test",
                    personalName = "",
                    showPersonalDetails = false,
                    customLogoFilePath = null,
                    sections = setOf(ReportSection.OVERVIEW),
                    language = ReportLanguage.ENGLISH,
                    currency = CurrencyOption.PKR
                ),
                targetFactory = {
                    val delegate = RecordingBitmapPdfDocumentTarget()
                    object : PdfDocumentTarget {
                        override fun startPage(width: Int, height: Int, pageNumber: Int): PdfPageHandle =
                            delegate.startPage(width, height, pageNumber)

                        override fun finishPage(page: PdfPageHandle) = delegate.finishPage(page)

                        override fun writeTo(outputStream: OutputStream) {
                            outputStream.write("%PDF-1.4\n".toByteArray(Charsets.US_ASCII))
                            throw IOException("Simulated write failure")
                        }

                        override fun close() = delegate.close()
                    }
                }
            )
        } catch (_: IOException) {
            caught = true
        }
        assertTrue(caught)
        assertFalse(partialFile.exists())
    }

    @Test
    fun `room migration 5 to 6 preserves all existing module data and creates report tables`() = runBlocking {
        val dbFile = File(tempFolder.root, "legacy_v5.db")
        val v5Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(
                    object : SupportSQLiteOpenHelper.Callback(5) {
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

                            // Seed v5 user records across Modules 1-4
                            db.execSQL(
                                "INSERT INTO wallets (id, name, walletType, openingBalanceMinor, balanceMinor, icon, color, createdAtMillis, isActive) " +
                                    "VALUES (1, 'Meezan Bank', 'BANK_ACCOUNT', 5000000, 9000000, 'BANK', 'TEAL', 1700000000000, 1)"
                            )
                            db.execSQL(
                                "INSERT INTO transactions (id, type, amountRupees, walletId, categoryId, categoryName, transactionDateMillis, description, createdAtMillis, updatedAtMillis, isDeleted, deletedAtMillis) " +
                                    "VALUES (10, 'INCOME', 40000, 1, 1, 'Salary', 1700000100000, 'November payroll', 1700000100000, 1700000100000, 0, NULL)"
                            )
                            db.execSQL(
                                "INSERT INTO savings_goals (id, name, targetAmountRupees, savedAmountRupees, deadlineMillis, icon, color, createdAtMillis, updatedAtMillis, status, description) " +
                                    "VALUES (1, 'Emergency Fund', 100000, 35000, NULL, 'SAVINGS', 'EMERALD', 1700000000000, 1700000000000, 'ACTIVE', NULL)"
                            )
                            db.execSQL(
                                "INSERT INTO budgets (id, name, budgetType, amountRupees, periodType, startDateMillis, endDateMillis, categoryIdsCsv, excludedWalletIdsCsv, rolloverMode, overlapMode, useFinancialYearForYearly, priorityOrder, icon, color, description, status, createdAtMillis, updatedAtMillis) " +
                                    "VALUES (1, 'Household', 'OVERALL', 45000, 'MONTHLY', 1700000000000, NULL, '', '', 'RESET', 'COUNT_EVERY_MATCHING', 1, 0, 'PIE_CHART', 'EMERALD', NULL, 'ACTIVE', 1700000000000, 1700000000000)"
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    }
                )
                .build()
        )
        v5Helper.writableDatabase
        v5Helper.close()

        val migratedDb = Room.databaseBuilder(context, HisabKitabDatabase::class.java, dbFile.absolutePath)
            .addMigrations(
                HisabKitabDatabase.MIGRATION_5_6,
                HisabKitabDatabase.MIGRATION_6_7,
                HisabKitabDatabase.MIGRATION_7_8,
                HisabKitabDatabase.MIGRATION_8_9
            )
            .allowMainThreadQueries()
            .build()
        try {
            val wallets = migratedDb.walletDao().getAllWalletsOnce()
            assertEquals(1, wallets.size)
            assertEquals("Meezan Bank", wallets.single().name)
            assertEquals(90_000_00L, wallets.single().balanceMinor)

            val transactions = migratedDb.transactionDao().getAllActiveTransactionsOnce()
            assertEquals(1, transactions.size)
            assertEquals(40_000L, transactions.single().amountRupees)

            val goals: List<SavingsGoalEntity> = migratedDb.savingsGoalDao().getAllGoalsOnce()
            assertEquals(1, goals.size)
            assertEquals("Emergency Fund", goals.single().name)

            val budgets: List<BudgetEntity> = migratedDb.budgetDao().getAllBudgetsOnce()
            assertEquals(1, budgets.size)
            assertEquals(BudgetType.OVERALL, budgets.single().budgetType)

            val prefs = migratedDb.reportDao().getReportPreferences()
            assertNotNull(prefs)
            assertEquals(ReportLanguage.ENGLISH, prefs!!.defaultLanguage)

            val insertedConfigId = migratedDb.reportDao().insertConfiguration(
                SavedReportConfigurationEntity(name = "Post-Migration Template")
            )
            assertTrue(insertedConfigId > 0L)
        } finally {
            migratedDb.close()
        }
    }
}
