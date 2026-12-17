package com.hisabkitab.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.hisabkitab.app.data.DefaultCategories
import com.hisabkitab.app.data.DefaultIncomeSources
import com.hisabkitab.app.database.HisabKitabDatabase
import com.hisabkitab.app.database.RoomTransactionRunner
import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.BudgetIcon
import com.hisabkitab.app.models.BudgetPeriodType
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.PocketMoneyAccountEntity
import com.hisabkitab.app.models.PocketMoneyActivityEntity
import com.hisabkitab.app.models.PocketMoneyActivityType
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.RecurringTransactionEntity
import com.hisabkitab.app.models.ReportExportFormat
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.ReportSection
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.BudgetRepository
import com.hisabkitab.app.repositories.CatalogSaveResult
import com.hisabkitab.app.repositories.CatalogSectionKind
import com.hisabkitab.app.repositories.CategoryAndSourceRepository
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.PocketMoneyRepository
import com.hisabkitab.app.repositories.RecurringRepository
import com.hisabkitab.app.repositories.SafeDeleteDisposition
import com.hisabkitab.app.repositories.SafeDeleteResult
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.TransactionDeleteResult
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.repositories.TransactionSaveResult
import com.hisabkitab.app.repositories.TransactionUndoResult
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.utilities.CategoriesStrings
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.PdfDocumentTarget
import com.hisabkitab.app.utilities.PdfPageHandle
import com.hisabkitab.app.utilities.PocketMoneyLedgerSnapshot
import com.hisabkitab.app.utilities.ReportExcelExporter
import com.hisabkitab.app.utilities.ReportExportOptions
import com.hisabkitab.app.utilities.ReportFilterState
import com.hisabkitab.app.utilities.ReportPdfExporter
import com.hisabkitab.app.utilities.ReportStrings
import com.hisabkitab.app.utilities.ReportsAnalyticsCalculator
import com.hisabkitab.app.viewmodels.AddEditBudgetViewModel
import com.hisabkitab.app.viewmodels.AddEditRecurringViewModel
import com.hisabkitab.app.viewmodels.AddEditTransactionViewModel
import com.hisabkitab.app.viewmodels.CatalogStatusFilter
import com.hisabkitab.app.viewmodels.CategoriesViewModel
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
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipFile

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CategoriesAndSourcesRobolectricTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var db: HisabKitabDatabase
    private lateinit var settingsRepo: SettingsRepository

    private class FakeSettingsPrefs : SettingsPreferencesSource {
        private val flow = MutableStateFlow(UserPreferences())
        override val userPreferences: Flow<UserPreferences> = flow
        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit
        override suspend fun setThemePreference(themePreference: ThemePreference) = Unit
        override suspend fun setCurrencyCode(currencyCode: String) = Unit
        override suspend fun setBiometricLockEnabled(enabled: Boolean) = Unit
        override suspend fun setFinancialYearStartMonth(month: Int) = Unit
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HisabKitabDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        settingsRepo = SettingsRepository(FakeSettingsPrefs())
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun buildRepos(): TestBundle {
        val runner = RoomTransactionRunner(db)
        val catRepo = CategoryAndSourceRepository(
            categoryDao = db.categoryDao(),
            incomeSourceDao = db.incomeSourceDao(),
            transactionDao = db.transactionDao(),
            recurringDao = db.recurringDao(),
            budgetDao = db.budgetDao(),
            pocketMoneyDao = db.pocketMoneyDao(),
            transactionRunner = runner
        )
        val txRepo = TransactionRepository(
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            transactionRunner = runner,
            incomeSourceDao = db.incomeSourceDao()
        )
        val financeRepo = FinanceRepository(
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            budgetDao = db.budgetDao(),
            savingsGoalDao = db.savingsGoalDao(),
            savingsDao = db.savingsDao(),
            pocketMoneyDao = db.pocketMoneyDao()
        )
        val recurringRepo = RecurringRepository(
            recurringDao = db.recurringDao(),
            transactionRepository = txRepo,
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            incomeSourceDao = db.incomeSourceDao()
        )
        val budgetRepo = BudgetRepository(
            budgetDao = db.budgetDao(),
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            settingsRepository = settingsRepo,
            transactionRunner = runner
        )
        val pmRepo = PocketMoneyRepository(
            pocketMoneyDao = db.pocketMoneyDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            transactionRunner = runner
        )
        return TestBundle(catRepo, txRepo, financeRepo, recurringRepo, budgetRepo, pmRepo)
    }

    private data class TestBundle(
        val catRepo: CategoryAndSourceRepository,
        val txRepo: TransactionRepository,
        val financeRepo: FinanceRepository,
        val recurringRepo: RecurringRepository,
        val budgetRepo: BudgetRepository,
        val pmRepo: PocketMoneyRepository
    )

    @Test
    fun `predefined seeding is complete and idempotent across all 3 sections`() = runTest {
        val bundle = buildRepos()
        bundle.catRepo.ensureDefaultsSeeded()
        bundle.catRepo.ensureDefaultsSeeded()

        val categories = db.categoryDao().getAllCategoriesOnce()
        val sources = db.incomeSourceDao().getAllIncomeSourcesOnce()

        assertEquals(DefaultCategories.predefined.size, categories.size)
        assertTrue(categories.any { it.id == 15L && it.name == "Investments" && it.type == TransactionType.INCOME })
        assertTrue(categories.any { it.id == 16L && it.name == "Gifts" && it.type == TransactionType.INCOME })
        assertTrue(categories.any { it.id == 17L && it.name == "Entertainment" && it.type == TransactionType.EXPENSE })
        assertTrue(categories.any { it.id == 18L && it.name == "Personal Care" && it.type == TransactionType.EXPENSE })

        assertEquals(DefaultIncomeSources.predefined.size, sources.size)
        assertTrue(sources.any { it.id == 1L && it.name == "Monthly Salary" && it.isDefault })
    }

    @Test
    fun `crud operations and case insensitive duplicate validation work across all three sections`() = runTest {
        val bundle = buildRepos()
        bundle.catRepo.ensureDefaultsSeeded()

        // Duplicate rejection (case + whitespace insensitive)
        val dupIncCat = bundle.catRepo.createCategory("  salary  ", TransactionType.INCOME, "work", WalletColor.EMERALD)
        assertTrue(dupIncCat is CatalogSaveResult.ValidationError)

        val dupSource = bundle.catRepo.createIncomeSource("MONTHLY SALARY", "work", WalletColor.TEAL)
        assertTrue(dupSource is CatalogSaveResult.ValidationError)

        val dupExpCat = bundle.catRepo.createCategory("  food & groceries ", TransactionType.EXPENSE, "groceries", WalletColor.EMERALD)
        assertTrue(dupExpCat is CatalogSaveResult.ValidationError)

        // Same name allowed across distinct sections
        val crossSection = bundle.catRepo.createIncomeSource("Salary", "work", WalletColor.TEAL, "Employer")
        assertTrue(crossSection is CatalogSaveResult.Success)

        // Custom CRUD across all 3 sections
        val incCreate = bundle.catRepo.createCategory("Dividends", TransactionType.INCOME, "trending_up", WalletColor.CHAMPAGNE_GOLD)
        assertTrue(incCreate is CatalogSaveResult.Success)
        val incId = (incCreate as CatalogSaveResult.Success).id

        val srcCreate = bundle.catRepo.createIncomeSource("Upwork", "briefcase", WalletColor.TEAL, "Remote freelance client")
        assertTrue(srcCreate is CatalogSaveResult.Success)
        val srcId = (srcCreate as CatalogSaveResult.Success).id

        val expCreate = bundle.catRepo.createCategory("Subscriptions", TransactionType.EXPENSE, "entertainment", WalletColor.CRIMSON_ROSE)
        assertTrue(expCreate is CatalogSaveResult.Success)
        val expId = (expCreate as CatalogSaveResult.Success).id

        // Update custom items
        assertTrue(bundle.catRepo.updateCategory(incId, "Equity Dividends", "savings", WalletColor.MINT_JADE, true) is CatalogSaveResult.Success)
        assertTrue(bundle.catRepo.updateIncomeSource(srcId, "Upwork Global", "work", WalletColor.SLATE_NAVY, "Updated desc", true) is CatalogSaveResult.Success)
        assertTrue(bundle.catRepo.updateCategory(expId, "Digital Subscriptions", "bills", WalletColor.WARM_BRONZE, true) is CatalogSaveResult.Success)

        assertEquals("Equity Dividends", db.categoryDao().getCategoryById(incId)?.name)
        assertEquals("Upwork Global", db.incomeSourceDao().getIncomeSourceById(srcId)?.name)
        assertEquals("Updated desc", db.incomeSourceDao().getIncomeSourceById(srcId)?.description)
        assertEquals("Digital Subscriptions", db.categoryDao().getCategoryById(expId)?.name)
    }

    @Test
    fun `deactivated items are hidden from new forms but preserved in edit forms and historical reports`() = runTest {
        val bundle = buildRepos()
        bundle.catRepo.ensureDefaultsSeeded()
        val now = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis())

        val walletId = db.walletDao().insertWallet(
            WalletEntity(name = "Meezan", walletType = WalletType.BANK_ACCOUNT, openingBalanceMinor = 0L, balanceMinor = 0L)
        )
        val customIncId = (bundle.catRepo.createCategory("Royalties", TransactionType.INCOME, "trending_up", WalletColor.EMERALD) as CatalogSaveResult.Success).id
        val customSourceId = (bundle.catRepo.createIncomeSource("YouTube", "briefcase", WalletColor.TEAL) as CatalogSaveResult.Success).id
        val customExpId = (bundle.catRepo.createCategory("Hobbies", TransactionType.EXPENSE, "entertainment", WalletColor.WARM_BRONZE) as CatalogSaveResult.Success).id

        val incTxRes = bundle.txRepo.addTransaction(
            type = TransactionType.INCOME,
            amountRupees = 25_000L,
            walletId = walletId,
            categoryId = customIncId,
            incomeSourceId = customSourceId,
            transactionDateMillis = now,
            description = "Royalties payout"
        ) as TransactionSaveResult.Success

        // Deactivate all three custom entries
        assertTrue(bundle.catRepo.setCategoryActive(customIncId, false) is CatalogSaveResult.Success)
        assertTrue(bundle.catRepo.setIncomeSourceActive(customSourceId, false) is CatalogSaveResult.Success)
        assertTrue(bundle.catRepo.setCategoryActive(customExpId, false) is CatalogSaveResult.Success)

        // New Transaction Form hides deactivated items
        val newTxVm = AddEditTransactionViewModel(
            editingTransactionId = null,
            initialType = TransactionType.INCOME,
            transactionRepository = bundle.txRepo,
            financeRepository = bundle.financeRepo,
            settingsRepository = settingsRepo
        )
        advanceUntilIdle()
        assertFalse(newTxVm.uiState.value.availableCategories.any { it.id == customIncId })
        assertFalse(newTxVm.uiState.value.availableIncomeSources.any { it.id == customSourceId })

        // Edit Transaction Form retains currently assigned deactivated category and source
        val editTxVm = AddEditTransactionViewModel(
            editingTransactionId = incTxRes.transactionId,
            transactionRepository = bundle.txRepo,
            financeRepository = bundle.financeRepo,
            settingsRepository = settingsRepo
        )
        advanceUntilIdle()
        assertEquals(customIncId, editTxVm.uiState.value.selectedCategoryId)
        assertEquals(customSourceId, editTxVm.uiState.value.selectedIncomeSourceId)
        assertTrue(editTxVm.uiState.value.availableCategories.any { it.id == customIncId })
        assertTrue(editTxVm.uiState.value.availableIncomeSources.any { it.id == customSourceId })

        // New Recurring Form hides deactivated items
        val newRecVm = AddEditRecurringViewModel(
            editingRecurringId = null,
            initialType = TransactionType.INCOME,
            recurringRepository = bundle.recurringRepo,
            settingsRepository = settingsRepo
        )
        advanceUntilIdle()
        assertFalse(newRecVm.uiState.value.availableCategories.any { it.id == customIncId })
        assertFalse(newRecVm.uiState.value.availableIncomeSources.any { it.id == customSourceId })

        // New Budget Form hides deactivated expense category, but editing existing budget keeps it
        val budgetId = db.budgetDao().insertBudget(
            BudgetEntity(
                name = "Hobby Cap",
                budgetType = BudgetType.CATEGORY,
                amountRupees = 5_000L,
                periodType = BudgetPeriodType.MONTHLY,
                startDateMillis = now,
                categoryIdsCsv = customExpId.toString()
            )
        )
        val newBudgetVm = AddEditBudgetViewModel(null, BudgetType.CATEGORY, bundle.budgetRepo, settingsRepo)
        val editBudgetVm = AddEditBudgetViewModel(budgetId, BudgetType.CATEGORY, bundle.budgetRepo, settingsRepo)
        advanceUntilIdle()
        assertFalse(newBudgetVm.uiState.value.availableCategories.any { it.id == customExpId })
        assertTrue(editBudgetVm.uiState.value.availableCategories.any { it.id == customExpId })

        // Historical reports preserve deactivated items
        val reportBundle = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(periodType = ReportPeriodType.MONTHLY, referenceMillis = now),
            financialYearStartMonth = 1,
            transactions = db.transactionDao().getAllActiveTransactionsOnce(),
            wallets = db.walletDao().getAllWalletsOnce(),
            savingsGoals = emptyList(),
            savingsSettings = SavingsSettingsEntity(),
            savingsActivities = emptyList(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = PocketMoneyLedgerSnapshot(),
            categories = db.categoryDao().getAllCategoriesOnce(),
            incomeSources = db.incomeSourceDao().getAllIncomeSourcesOnce()
        )
        assertEquals(25_000L, reportBundle.incomeReport.byCategory.single().amountRupees)
        assertEquals("Royalties", reportBundle.incomeReport.byCategory.single().categoryName)
        assertEquals("YouTube", reportBundle.incomeReport.byIncomeSource.single().sourceName)
    }

    @Test
    fun `safe deletion reassigns across transactions recurring budgets and pocket money without mutating balances`() = runTest {
        val bundle = buildRepos()
        bundle.catRepo.ensureDefaultsSeeded()
        val now = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis())

        val walletId = db.walletDao().insertWallet(
            WalletEntity(name = "Main Bank", walletType = WalletType.BANK_ACCOUNT, openingBalanceMinor = 50_000_00L, balanceMinor = 50_000_00L)
        )
        val oldExpCatId = (bundle.catRepo.createCategory("Cafe Coffee", TransactionType.EXPENSE, "dining", WalletColor.WARM_BRONZE) as CatalogSaveResult.Success).id
        val replacementExpCatId = 13L // Dining & Tea

        // Linked transaction
        val txId = (bundle.txRepo.addTransaction(
            type = TransactionType.EXPENSE,
            amountRupees = 1_500L,
            walletId = walletId,
            categoryId = oldExpCatId,
            transactionDateMillis = now,
            description = "Latte"
        ) as TransactionSaveResult.Success).transactionId

        // Linked recurring schedule
        val recId = db.recurringDao().insertSchedule(
            RecurringTransactionEntity(
                title = "Weekly Coffee",
                type = TransactionType.EXPENSE,
                amountRupees = 1_000L,
                walletId = walletId,
                categoryId = oldExpCatId,
                categoryNameSnapshot = "Cafe Coffee",
                startDateMillis = now,
                nextDueDateMillis = now
            )
        )

        // Linked budget
        val budgetId = db.budgetDao().insertBudget(
            BudgetEntity(
                name = "Coffee Budget",
                budgetType = BudgetType.CATEGORY,
                amountRupees = 8_000L,
                periodType = BudgetPeriodType.MONTHLY,
                startDateMillis = now,
                categoryIdsCsv = oldExpCatId.toString()
            )
        )

        // Linked pocket money activity
        db.pocketMoneyDao().upsertAccount(PocketMoneyAccountEntity(mainBalanceRupees = 4_000L, updatedAtMillis = now))
        val pmActId = db.pocketMoneyDao().insertActivity(
            PocketMoneyActivityEntity(
                activityType = PocketMoneyActivityType.SPENDING,
                amountRupees = 500L,
                categoryId = oldExpCatId,
                categoryName = "Cafe Coffee",
                activityDateMillis = now,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )

        val walletBalanceBefore = db.walletDao().getWalletById(walletId)!!.balanceMinor
        assertEquals(48_500_00L, walletBalanceBefore)

        // First call requires decision
        val requireConfirm = bundle.catRepo.deleteCategorySafely(oldExpCatId, SafeDeleteDisposition.RequireDecisionIfLinked)
        assertTrue(requireConfirm is SafeDeleteResult.RequiresConfirmation)
        val preview = (requireConfirm as SafeDeleteResult.RequiresConfirmation).preview
        assertEquals(1, preview.usage.transactionCount)
        assertEquals(1, preview.usage.recurringCount)
        assertEquals(1, preview.usage.budgetCount)
        assertEquals(1, preview.usage.pocketMoneyCount)

        // Execute reassign & delete
        val deleted = bundle.catRepo.deleteCategorySafely(oldExpCatId, SafeDeleteDisposition.ReassignTo(replacementExpCatId))
        assertTrue(deleted is SafeDeleteResult.Deleted)

        assertNull(db.categoryDao().getCategoryById(oldExpCatId))
        assertEquals(replacementExpCatId, db.transactionDao().getTransactionById(txId)?.categoryId)
        assertEquals("Dining & Tea", db.transactionDao().getTransactionById(txId)?.categoryName)
        assertEquals(1_500L, db.transactionDao().getTransactionById(txId)?.amountRupees)
        assertEquals(replacementExpCatId, db.recurringDao().getScheduleById(recId)?.categoryId)
        assertEquals("Dining & Tea", db.recurringDao().getScheduleById(recId)?.categoryNameSnapshot)
        assertEquals(replacementExpCatId.toString(), db.budgetDao().getBudgetById(budgetId)?.categoryIdsCsv)
        assertEquals(replacementExpCatId, db.pocketMoneyDao().getActivityById(pmActId)?.categoryId)
        assertEquals("Dining & Tea", db.pocketMoneyDao().getActivityById(pmActId)?.categoryName)

        // Zero balance mutation
        assertEquals(walletBalanceBefore, db.walletDao().getWalletById(walletId)!!.balanceMinor)
        assertEquals(4_000L, db.pocketMoneyDao().getAccount()!!.mainBalanceRupees)
    }

    @Test
    fun `safe deletion keeping snapshots and master rename preserve historical names`() = runTest {
        val bundle = buildRepos()
        bundle.catRepo.ensureDefaultsSeeded()
        val now = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis())

        val walletId = db.walletDao().insertWallet(
            WalletEntity(name = "Cash", walletType = WalletType.CASH_IN_HAND, openingBalanceMinor = 0L, balanceMinor = 0L)
        )
        val srcId = (bundle.catRepo.createIncomeSource("Consultancy Alpha", "briefcase", WalletColor.TEAL) as CatalogSaveResult.Success).id
        val catId = (bundle.catRepo.createCategory("Consulting", TransactionType.INCOME, "briefcase", WalletColor.EMERALD) as CatalogSaveResult.Success).id

        val txId = (bundle.txRepo.addTransaction(
            type = TransactionType.INCOME,
            amountRupees = 30_000L,
            walletId = walletId,
            categoryId = catId,
            incomeSourceId = srcId,
            transactionDateMillis = now,
            description = "Sprint invoice"
        ) as TransactionSaveResult.Success).transactionId

        // Rename master category & source -> historical snapshot stays intact
        assertTrue(bundle.catRepo.updateCategory(catId, "Advisory Renamed", "work", WalletColor.EMERALD, true) is CatalogSaveResult.Success)
        assertTrue(bundle.catRepo.updateIncomeSource(srcId, "Consultancy Beta", "work", WalletColor.TEAL, null, true) is CatalogSaveResult.Success)

        val afterRenameTx = db.transactionDao().getTransactionById(txId)!!
        assertEquals("Consulting", afterRenameTx.categoryName)
        assertEquals("Consultancy Alpha", afterRenameTx.incomeSourceName)

        // Delete income source keeping historical snapshots -> FK becomes null, snapshot preserved
        val srcDel = bundle.catRepo.deleteIncomeSourceSafely(srcId, SafeDeleteDisposition.KeepHistoricalSnapshotOnly)
        assertTrue(srcDel is SafeDeleteResult.Deleted)
        assertNull(db.incomeSourceDao().getIncomeSourceById(srcId))
        val afterDeleteTx = db.transactionDao().getTransactionById(txId)!!
        assertNull(afterDeleteTx.incomeSourceId)
        assertEquals("Consultancy Alpha", afterDeleteTx.incomeSourceName)
        assertEquals(30_000_00L, db.walletDao().getWalletById(walletId)!!.balanceMinor)

        // Delete category keeping historical snapshots
        val catDel = bundle.catRepo.deleteCategorySafely(catId, SafeDeleteDisposition.KeepHistoricalSnapshotOnly)
        assertTrue(catDel is SafeDeleteResult.Deleted)
        val finalTx = db.transactionDao().getTransactionById(txId)!!
        assertNull(finalTx.categoryId)
        assertEquals("Consulting", finalTx.categoryName)
    }

    @Test
    fun `recurring income schedule propagates income source onto generated transaction and undo preserves it`() = runTest {
        val bundle = buildRepos()
        bundle.catRepo.ensureDefaultsSeeded()
        val today = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis())

        val walletId = db.walletDao().insertWallet(
            WalletEntity(name = "Salary Bank", walletType = WalletType.BANK_ACCOUNT, openingBalanceMinor = 0L, balanceMinor = 0L)
        )
        val todayCal = java.util.Calendar.getInstance().apply { timeInMillis = today }
        val createScheduleRes = bundle.recurringRepo.createRecurringTransaction(
            title = "Monthly Retainer",
            type = TransactionType.INCOME,
            amountRupees = 80_000L,
            walletId = walletId,
            categoryId = 2L,
            incomeSourceId = 2L, // Freelance Client
            description = "Client retainer",
            frequency = RecurringFrequency.MONTHLY,
            dayOfMonth = todayCal.get(java.util.Calendar.DAY_OF_MONTH),
            startDateMillis = today,
            recordingMethod = RecurringRecordingMethod.AUTOMATIC,
            reminderEnabled = false
        )
        assertTrue(createScheduleRes is com.hisabkitab.app.repositories.RecurringSaveResult.Success)

        val summary = bundle.recurringRepo.reconcileDueSchedules(today)
        assertEquals(1, summary.autoRecordedCount)

        val generatedTx = db.transactionDao().getAllActiveTransactionsOnce().single()
        assertEquals(TransactionType.INCOME, generatedTx.type)
        assertEquals(80_000L, generatedTx.amountRupees)
        assertEquals(2L, generatedTx.incomeSourceId)
        assertEquals("Freelance Client", generatedTx.incomeSourceName)
        assertEquals(80_000_00L, db.walletDao().getWalletById(walletId)!!.balanceMinor)

        // Soft delete + undo restores incomeSourceId & incomeSourceName
        val deleted = bundle.txRepo.softDeleteTransaction(generatedTx.id)
        assertTrue(deleted is TransactionDeleteResult.SoftDeleted)
        assertEquals(0L, db.walletDao().getWalletById(walletId)!!.balanceMinor)

        val restored = bundle.txRepo.undoDeleteTransaction(generatedTx.id)
        assertTrue(restored is TransactionUndoResult.Restored)
        val restoredTx = db.transactionDao().getTransactionById(generatedTx.id)!!
        assertEquals(2L, restoredTx.incomeSourceId)
        assertEquals("Freelance Client", restoredTx.incomeSourceName)
        assertEquals(80_000_00L, db.walletDao().getWalletById(walletId)!!.balanceMinor)
    }

    @Test
    fun `reports calculate income by source filter accurately and export pdf and excel`() = runTest {
        val bundle = buildRepos()
        bundle.catRepo.ensureDefaultsSeeded()
        val now = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis())

        val walletId = db.walletDao().insertWallet(
            WalletEntity(name = "Bank", walletType = WalletType.BANK_ACCOUNT, openingBalanceMinor = 0L, balanceMinor = 0L)
        )
        val customSourceId = (bundle.catRepo.createIncomeSource("SaaS App", "store", WalletColor.CHAMPAGNE_GOLD) as CatalogSaveResult.Success).id

        bundle.txRepo.addTransaction(TransactionType.INCOME, 60_000L, walletId, 1L, now, "Payday", incomeSourceId = 1L)
        bundle.txRepo.addTransaction(TransactionType.INCOME, 40_000L, walletId, 2L, now, "App sales", incomeSourceId = customSourceId)
        bundle.txRepo.addTransaction(TransactionType.EXPENSE, 10_000L, walletId, 6L, now, "Food")
        // Transfer/allocation description excluded from income source totals (no double counting)
        bundle.txRepo.addTransaction(TransactionType.EXPENSE, 5_000L, walletId, 14L, now, "Savings Allocation transfer")

        val allTxs = db.transactionDao().getAllActiveTransactionsOnce()
        val wallets = db.walletDao().getAllWalletsOnce()
        val cats = db.categoryDao().getAllCategoriesOnce()
        val sources = db.incomeSourceDao().getAllIncomeSourcesOnce()

        val fullReport = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(periodType = ReportPeriodType.MONTHLY, referenceMillis = now),
            financialYearStartMonth = 1,
            transactions = allTxs,
            wallets = wallets,
            savingsGoals = emptyList(),
            savingsSettings = SavingsSettingsEntity(),
            savingsActivities = emptyList(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = PocketMoneyLedgerSnapshot(),
            categories = cats,
            incomeSources = sources
        )

        assertEquals(100_000L, fullReport.overview.incomeComparison.currentRupees)
        assertEquals(2, fullReport.incomeReport.byIncomeSource.size)
        val saasSlice = fullReport.incomeReport.byIncomeSource.first { it.sourceId == customSourceId }
        assertEquals("SaaS App", saasSlice.sourceName)
        assertEquals(40_000L, saasSlice.amountRupees)
        assertEquals("store", saasSlice.iconKey)
        assertEquals(WalletColor.CHAMPAGNE_GOLD, saasSlice.color)

        // Filtered by income source
        val filteredReport = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(
                periodType = ReportPeriodType.MONTHLY,
                referenceMillis = now,
                selectedIncomeSourceIds = setOf(customSourceId)
            ),
            financialYearStartMonth = 1,
            transactions = allTxs,
            wallets = wallets,
            savingsGoals = emptyList(),
            savingsSettings = SavingsSettingsEntity(),
            savingsActivities = emptyList(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = PocketMoneyLedgerSnapshot(),
            categories = cats,
            incomeSources = sources
        )
        assertEquals(40_000L, filteredReport.overview.incomeComparison.currentRupees)
        assertEquals(1, filteredReport.incomeReport.byIncomeSource.size)

        // Excel & PDF export succeed in Urdu RTL and English
        val xlsxFile = File(tempFolder.root, "sources_report.xlsx")
        ReportExcelExporter.exportToFile(
            outputFile = xlsxFile,
            bundle = fullReport,
            options = ReportExportOptions(
                title = "HisabKitab Statement",
                personalName = "Haroon",
                showPersonalDetails = true,
                customLogoFilePath = null,
                sections = setOf(ReportSection.OVERVIEW, ReportSection.INCOME, ReportSection.EXPENSES),
                language = ReportLanguage.ENGLISH,
                currency = CurrencyOption.PKR
            )
        )
        assertTrue(xlsxFile.exists() && xlsxFile.length() > 0L)
        ZipFile(xlsxFile).use { zip ->
            val workbookXml = zip.getEntry("xl/workbook.xml")?.let { entry ->
                zip.getInputStream(entry).bufferedReader().readText()
            }.orEmpty()
            val sheetsXml = zip.entries().toList()
                .filter { it.name.startsWith("xl/worksheets/sheet") && it.name.endsWith(".xml") }
                .joinToString("\n") { entry -> zip.getInputStream(entry).bufferedReader().readText() }
            assertTrue(workbookXml.contains("IncomeSources"))
            assertTrue(sheetsXml.contains("Income Source"))
            assertTrue(sheetsXml.contains("SaaS App"))
        }

        val urduPdf = File(tempFolder.root, "sources_urdu.pdf")
        var renderedPages = 0
        ReportPdfExporter.exportToFile(
            outputFile = urduPdf,
            bundle = fullReport,
            options = ReportExportOptions(
                title = "حساب کتاب",
                personalName = "",
                showPersonalDetails = false,
                customLogoFilePath = null,
                sections = setOf(ReportSection.OVERVIEW, ReportSection.INCOME),
                language = ReportLanguage.URDU,
                currency = CurrencyOption.PKR
            ),
            targetFactory = {
                object : PdfDocumentTarget {
                    private var active: PdfPageHandle? = null
                    private var closed = false
                    override fun startPage(width: Int, height: Int, pageNumber: Int): PdfPageHandle {
                        check(!closed)
                        check(active == null)
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        val c = Canvas(bmp)
                        return object : PdfPageHandle { override val canvas: Canvas = c }.also { active = it }
                    }
                    override fun finishPage(page: PdfPageHandle) {
                        check(!closed)
                        active = null
                        renderedPages++
                    }
                    override fun writeTo(outputStream: java.io.OutputStream) {
                        check(!closed && active == null)
                        outputStream.write("%PDF-1.4\n%%EOF\n".toByteArray(Charsets.US_ASCII))
                    }
                    override fun close() { closed = true }
                }
            }
        )
        assertTrue(urduPdf.exists() && urduPdf.length() > 0L)
        assertTrue(renderedPages >= 2)
    }

    @Test
    fun `categories viewmodel search status filter urdu rtl and empty state work cleanly`() = runTest {
        val bundle = buildRepos()
        val vm = CategoriesViewModel(
            initialTabIndex = 1,
            repository = bundle.catRepo,
            settingsRepository = settingsRepo
        )
        val collectJob = launch { vm.uiState.collect { } }
        advanceUntilIdle()

        assertEquals(CatalogSectionKind.INCOME_SOURCE, vm.uiState.value.selectedTab)
        assertEquals(6, vm.uiState.value.overviewStats.incomeSourceTotal)

        vm.onSearchQueryChanged("nonexistent_query_xyz")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.incomeSources.isEmpty())

        vm.onSearchQueryChanged("")
        vm.selectStatusFilter(CatalogStatusFilter.INACTIVE)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.incomeSources.isEmpty())

        vm.selectStatusFilter(CatalogStatusFilter.ACTIVE)
        vm.setLanguage(ReportLanguage.URDU)
        advanceUntilIdle()
        assertEquals(ReportLanguage.URDU, vm.uiState.value.language)
        assertEquals(6, vm.uiState.value.incomeSources.size)

        val urLabels = CategoriesStrings.forLanguage(ReportLanguage.URDU)
        val urReportLabels = ReportStrings.forLanguage(ReportLanguage.URDU)
        assertTrue(urLabels.screenTitle.isNotBlank())
        assertTrue(urLabels.incomeSourcesTab.isNotBlank())
        assertTrue(urReportLabels.incomeBySourceSection.isNotBlank())

        collectJob.cancel()
    }

    @Test
    fun `migration 8 to 9 upgrades real v8 sqlite database non destructively`() = runTest {
        val dbFile = File(tempFolder.root, "hisabkitab_v8_to_v9.db")
        val v8Helper = SQLiteOpenHelperFactoryHelper.createV8Helper(context, dbFile)
        v8Helper.writableDatabase
        v8Helper.close()

        val migratedDb = Room.databaseBuilder(context, HisabKitabDatabase::class.java, dbFile.absolutePath)
            .addMigrations(HisabKitabDatabase.MIGRATION_8_9)
            .allowMainThreadQueries()
            .build()
        try {
            val wallets = migratedDb.walletDao().getAllWalletsOnce()
            assertEquals(1, wallets.size)
            assertEquals("Meezan Checking", wallets.single().name)

            val txs = migratedDb.transactionDao().getAllActiveTransactionsOnce()
            assertEquals(1, txs.size)
            assertEquals(55_000L, txs.single().amountRupees)
            assertNull(txs.single().incomeSourceId)

            val cats = migratedDb.categoryDao().getAllCategoriesOnce()
            assertEquals(18, cats.size)
            assertTrue(cats.all { it.isActive })

            val sources = migratedDb.incomeSourceDao().getAllIncomeSourcesOnce()
            assertEquals(6, sources.size)
            assertTrue(sources.any { it.name == "Monthly Salary" })
        } finally {
            migratedDb.close()
        }
    }

    private object SQLiteOpenHelperFactoryHelper {
        fun createV8Helper(context: Context, dbFile: File): SQLiteOpenHelper {
            return object : SQLiteOpenHelper(context, dbFile.absolutePath, null, 8) {
                override fun onCreate(db: SQLiteDatabase) {
                    val supportDb = wrapSqlite(db)
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS wallets (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, walletType TEXT NOT NULL, openingBalanceMinor INTEGER NOT NULL, balanceMinor INTEGER NOT NULL, icon TEXT NOT NULL, color TEXT NOT NULL, createdAtMillis INTEGER NOT NULL, isActive INTEGER NOT NULL DEFAULT 1)"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS categories (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, type TEXT NOT NULL, iconKey TEXT NOT NULL DEFAULT 'category', isDefault INTEGER NOT NULL DEFAULT 0)"
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_categories_type ON categories(type)")
                    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_categories_name_type ON categories(name, type)")
                    db.execSQL("INSERT INTO categories (id, name, type, iconKey, isDefault) VALUES (1, 'Salary', 'INCOME', 'work', 1)")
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
                            isDeleted INTEGER NOT NULL DEFAULT 0,
                            deletedAtMillis INTEGER,
                            FOREIGN KEY(walletId) REFERENCES wallets(id) ON UPDATE NO ACTION ON DELETE RESTRICT,
                            FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE SET NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS savings_goals (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            name TEXT NOT NULL, targetAmountRupees INTEGER NOT NULL, savedAmountRupees INTEGER NOT NULL DEFAULT 0,
                            deadlineMillis INTEGER, icon TEXT NOT NULL DEFAULT 'SAVINGS', color TEXT NOT NULL DEFAULT 'EMERALD',
                            createdAtMillis INTEGER NOT NULL, updatedAtMillis INTEGER NOT NULL, status TEXT NOT NULL DEFAULT 'ACTIVE', description TEXT
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_savings_goals_status ON savings_goals(status)")
                    HisabKitabDatabase.createSavingsSettingsAndActivitiesTables(supportDb)
                    db.execSQL("CREATE TABLE IF NOT EXISTS budgets (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, budgetType TEXT NOT NULL, amountRupees INTEGER NOT NULL, periodType TEXT NOT NULL, startDateMillis INTEGER NOT NULL, endDateMillis INTEGER, categoryIdsCsv TEXT NOT NULL, excludedWalletIdsCsv TEXT NOT NULL, rolloverMode TEXT NOT NULL, overlapMode TEXT NOT NULL, useFinancialYearForYearly INTEGER NOT NULL, priorityOrder INTEGER NOT NULL, icon TEXT NOT NULL, color TEXT NOT NULL, description TEXT, status TEXT NOT NULL, createdAtMillis INTEGER NOT NULL, updatedAtMillis INTEGER NOT NULL)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_budgets_status ON budgets(status)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_budgets_budgetType ON budgets(budgetType)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_budgets_periodType ON budgets(periodType)")
                    HisabKitabDatabase.createBudgetSupportTables(supportDb)
                    HisabKitabDatabase.createReportTables(supportDb)
                    db.execSQL("DROP TABLE IF EXISTS generated_report_history")
                    db.execSQL("DROP TABLE IF EXISTS saved_report_configurations")
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS saved_report_configurations (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            name TEXT NOT NULL,
                            sectionsCsv TEXT NOT NULL,
                            categoryIdsCsv TEXT NOT NULL,
                            walletIdsCsv TEXT NOT NULL,
                            periodType TEXT NOT NULL,
                            customStartMillis INTEGER,
                            customEndMillis INTEGER,
                            comparisonMode TEXT NOT NULL,
                            customCompareStartMillis INTEGER,
                            customCompareEndMillis INTEGER,
                            exportFormat TEXT NOT NULL,
                            reportLanguage TEXT NOT NULL,
                            includePersonalDetails INTEGER NOT NULL,
                            statementTitle TEXT,
                            createdAtMillis INTEGER NOT NULL,
                            updatedAtMillis INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_saved_report_configurations_updatedAtMillis ON saved_report_configurations(updatedAtMillis)")
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS generated_report_history (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            configurationId INTEGER,
                            title TEXT NOT NULL,
                            reportLanguage TEXT NOT NULL,
                            exportFormat TEXT NOT NULL,
                            sectionsCsv TEXT NOT NULL,
                            periodLabel TEXT NOT NULL,
                            periodKey TEXT NOT NULL,
                            periodStartMillis INTEGER NOT NULL,
                            periodEndMillis INTEGER NOT NULL,
                            scheduleFrequency TEXT NOT NULL,
                            isAutoGenerated INTEGER NOT NULL,
                            filePath TEXT,
                            fileSizeBytes INTEGER NOT NULL,
                            totalIncomeRupees INTEGER NOT NULL,
                            totalExpenseRupees INTEGER NOT NULL,
                            netSavingsRupees INTEGER NOT NULL,
                            healthScore INTEGER,
                            summaryNote TEXT NOT NULL,
                            generatedAtMillis INTEGER NOT NULL,
                            FOREIGN KEY(configurationId) REFERENCES saved_report_configurations(id) ON UPDATE NO ACTION ON DELETE SET NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_generated_report_history_configurationId ON generated_report_history(configurationId)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_generated_report_history_generatedAtMillis ON generated_report_history(generatedAtMillis)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_generated_report_history_scheduleFrequency ON generated_report_history(scheduleFrequency)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_generated_report_history_periodKey ON generated_report_history(periodKey)")
                    HisabKitabDatabase.createPocketMoneyTablesAndSeed(supportDb)
                    HisabKitabDatabase.createRecurringTablesAndSeed(supportDb, includeIncomeSourceColumns = false)

                    db.execSQL("INSERT INTO wallets (id, name, walletType, openingBalanceMinor, balanceMinor, icon, color, createdAtMillis, isActive) VALUES (1, 'Meezan Checking', 'BANK_ACCOUNT', 1000000, 6500000, 'BANK', 'EMERALD', 1700000000000, 1)")
                    db.execSQL("INSERT INTO transactions (id, type, amountRupees, walletId, categoryId, categoryName, transactionDateMillis, description, createdAtMillis, updatedAtMillis, isDeleted, deletedAtMillis) VALUES (1, 'INCOME', 55000, 1, 1, 'Salary', 1700000100000, 'V8 Salary', 1700000100000, 1700000100000, 0, NULL)")
                }

                override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
        }

        private fun wrapSqlite(raw: SQLiteDatabase): SupportSQLiteDatabase {
            return java.lang.reflect.Proxy.newProxyInstance(
                SupportSQLiteDatabase::class.java.classLoader,
                arrayOf(SupportSQLiteDatabase::class.java)
            ) { _, method, args ->
                when (method.name) {
                    "execSQL" -> {
                        if (args != null && args.size == 1) raw.execSQL(args[0] as String)
                        else if (args != null && args.size == 2) raw.execSQL(args[0] as String, args[1] as Array<*>)
                        null
                    }
                    "query" -> {
                        if (args != null && args.isNotEmpty() && args[0] is String) raw.rawQuery(args[0] as String, null)
                        else null
                    }
                    else -> when (method.returnType) {
                        Boolean::class.javaPrimitiveType -> false
                        Int::class.javaPrimitiveType -> 0
                        Long::class.javaPrimitiveType -> 0L
                        else -> null
                    }
                }
            } as SupportSQLiteDatabase
        }
    }
}
