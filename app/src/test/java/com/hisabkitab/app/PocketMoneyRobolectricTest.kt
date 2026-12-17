package com.hisabkitab.app

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.hisabkitab.app.data.DefaultCategories
import com.hisabkitab.app.database.HisabKitabDatabase
import com.hisabkitab.app.database.RoomTransactionRunner
import com.hisabkitab.app.models.PocketMoneyTargetScope
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.ReportSection
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.PocketMoneyEndpoint
import com.hisabkitab.app.repositories.PocketMoneyRepository
import com.hisabkitab.app.repositories.PocketMoneyReturnTarget
import com.hisabkitab.app.utilities.ReportFilterState
import com.hisabkitab.app.utilities.ReportsAnalyticsCalculator
import com.hisabkitab.app.utilities.RoomPocketMoneyLedgerProvider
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PocketMoneyRobolectricTest {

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

    @Test
    fun `fresh room repository end to end flow integrates with pocket money ledger provider and reports`() = runBlocking {
        val now = 1_715_000_000_000L
        db.categoryDao().insertCategories(DefaultCategories.predefined)
        val walletId = db.walletDao().insertWallet(
            WalletEntity(
                name = "Cash in Hand",
                walletType = WalletType.CASH_IN_HAND,
                openingBalanceMinor = 3_000_000L,
                balanceMinor = 3_000_000L,
                icon = WalletIcon.CASH,
                color = WalletColor.EMERALD,
                createdAtMillis = now
            )
        )

        val repo = PocketMoneyRepository(
            pocketMoneyDao = db.pocketMoneyDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            transactionRunner = RoomTransactionRunner(db),
            clock = { now }
        )
        repo.ensureInitialized()

        val subs = db.pocketMoneyDao().getAllSubWalletsOnce()
        assertEquals(5, subs.size)

        // Before any PM activity, provider returns empty snapshot so fresh reports don't fabricate PM usage
        val provider = RoomPocketMoneyLedgerProvider(db.transactionDao(), db.walletDao(), db.pocketMoneyDao())
        val emptySnapshot = provider.getPocketMoneySnapshotOnce()
        assertTrue(emptySnapshot.includeSpendingInGlobalExpenses)
        assertTrue(emptySnapshot.subWallets.isEmpty())

        // Allocate Rs. 5,000 -> Main, transfer Rs. 2,000 -> Food (id=2), spend Rs. 750, return Rs. 500
        repo.allocateFromAvailableWallet(walletId, 5_000L, PocketMoneyTargetScope.MAIN, dateMillis = now)
        repo.transferBetweenPocketMoneyWallets(PocketMoneyEndpoint.Main, PocketMoneyEndpoint.SubWallet(2L), 2_000L, now)
        repo.recordSpending(PocketMoneyEndpoint.SubWallet(2L), 750L, 6L, now, "Biryani")
        repo.returnUnusedPocketMoney(PocketMoneyEndpoint.Main, PocketMoneyReturnTarget.AvailableWallet(walletId), 500L, now)

        val totalPm = db.pocketMoneyDao().observeTotalPocketMoneyBalanceRupees().first()
        assertEquals(3_750L, totalPm)
        assertEquals(2_550_000L, db.walletDao().getWalletById(walletId)!!.balanceMinor)

        val liveSnapshot = provider.getPocketMoneySnapshotOnce()
        assertTrue(liveSnapshot.includeSpendingInGlobalExpenses)
        assertEquals(3_750L, liveSnapshot.remainingBalanceRupees)
        assertEquals(5_000L, liveSnapshot.totalAllocatedRupees)
        assertEquals(750L, liveSnapshot.totalSpentRupees)
        assertEquals(500L, liveSnapshot.totalReturnedRupees)

        val bundle = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(periodType = ReportPeriodType.MONTHLY, referenceMillis = now),
            financialYearStartMonth = 7,
            transactions = db.transactionDao().getAllActiveTransactionsOnce(),
            wallets = db.walletDao().getAllWalletsOnce(),
            savingsGoals = emptyList(),
            savingsSettings = SavingsSettingsEntity(),
            savingsActivities = emptyList(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = liveSnapshot
        )
        assertEquals(750L, bundle.overview.expenseComparison.currentRupees)
        assertEquals(3_750L, bundle.pocketMoneyReport.remainingBalanceRupees)
        assertTrue(bundle.pocketMoneyReport.snapshot.subWallets.any { it.name == "Food" && it.spentRupees == 750L })
    }

    @Test
    fun `room migration 6 to 7 preserves modules 1 to 5 data and seeds pocket money tables`() = runBlocking {
        val dbFile = File(tempFolder.root, "legacy_v6.db")
        val v6Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(
                    object : SupportSQLiteOpenHelper.Callback(6) {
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

                            db.execSQL(
                                "INSERT INTO wallets (id, name, walletType, openingBalanceMinor, balanceMinor, icon, color, createdAtMillis, isActive) " +
                                    "VALUES (1, 'HBL Checking', 'BANK_ACCOUNT', 2500000, 4500000, 'BANK', 'EMERALD', 1700000000000, 1)"
                            )
                            db.execSQL(
                                "INSERT INTO transactions (id, type, amountRupees, walletId, categoryId, categoryName, transactionDateMillis, description, createdAtMillis, updatedAtMillis, isDeleted, deletedAtMillis) " +
                                    "VALUES (5, 'INCOME', 20000, 1, 1, 'Salary', 1700000200000, 'Monthly Pay', 1700000200000, 1700000200000, 0, NULL)"
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    }
                )
                .build()
        )
        v6Helper.writableDatabase
        v6Helper.close()

        val migratedDb = Room.databaseBuilder(context, HisabKitabDatabase::class.java, dbFile.absolutePath)
            .addMigrations(
                HisabKitabDatabase.MIGRATION_6_7,
                HisabKitabDatabase.MIGRATION_7_8,
                HisabKitabDatabase.MIGRATION_8_9
            )
            .allowMainThreadQueries()
            .build()
        try {
            val wallets = migratedDb.walletDao().getAllWalletsOnce()
            assertEquals(1, wallets.size)
            assertEquals("HBL Checking", wallets.single().name)
            assertEquals(45_000_00L, wallets.single().balanceMinor)

            val tx = migratedDb.transactionDao().getAllActiveTransactionsOnce()
            assertEquals(1, tx.size)
            assertEquals(20_000L, tx.single().amountRupees)

            val pmAccount = migratedDb.pocketMoneyDao().getAccount()
            assertNotNull(pmAccount)
            assertEquals(0L, pmAccount!!.mainBalanceRupees)

            val pmSettings = migratedDb.pocketMoneyDao().getSettings()
            assertNotNull(pmSettings)
            assertEquals(ReportLanguage.ENGLISH, pmSettings!!.preferredLanguage)

            val subWallets = migratedDb.pocketMoneyDao().getAllSubWalletsOnce()
            assertEquals(5, subWallets.size)
            assertTrue(subWallets.any { it.name == "Daily Spending" && it.isDefault })
            assertTrue(subWallets.any { it.name == "Personal Use" && it.isDefault })
        } finally {
            migratedDb.close()
        }
    }
}
