package com.hisabkitab.app

import com.hisabkitab.app.data.DefaultCategories
import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.BudgetPeriodType
import com.hisabkitab.app.models.BudgetStatus
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.ReportComparisonMode
import com.hisabkitab.app.models.ReportExportFormat
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.ReportRetentionPolicy
import com.hisabkitab.app.models.ReportScheduleFrequency
import com.hisabkitab.app.models.ReportSection
import com.hisabkitab.app.models.SavedReportConfigurationEntity
import com.hisabkitab.app.models.SavingsActivityEntity
import com.hisabkitab.app.models.SavingsActivityType
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.BudgetRepository
import com.hisabkitab.app.repositories.ReportRepository
import com.hisabkitab.app.repositories.ScheduledGenerationResult
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.utilities.BudgetProgressSnapshot
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.HealthScoreAvailability
import com.hisabkitab.app.utilities.NoOpReportSummaryDispatcher
import com.hisabkitab.app.utilities.PocketMoneyEventKind
import com.hisabkitab.app.utilities.PocketMoneyEventRecord
import com.hisabkitab.app.utilities.PocketMoneyLedgerProvider
import com.hisabkitab.app.utilities.PocketMoneyLedgerSnapshot
import com.hisabkitab.app.utilities.PocketMoneySubWalletBreakdown
import com.hisabkitab.app.utilities.ReportExcelExporter
import com.hisabkitab.app.utilities.ReportExportOptions
import com.hisabkitab.app.utilities.ReportFilterState
import com.hisabkitab.app.utilities.ReportStrings
import com.hisabkitab.app.utilities.ReportsAnalyticsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Calendar
import java.util.TimeZone
import java.util.zip.ZipFile

class ReportsAnalyticsAndExportTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private class FakeSettingsSource(
        initial: UserPreferences = UserPreferences(financialYearStartMonth = 7)
    ) : SettingsPreferencesSource {
        val flow = MutableStateFlow(initial)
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

    private fun localMillis(year: Int, monthZero: Int, day: Int, hour: Int = 12): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, monthZero, day, hour, 0, 0)
        }.timeInMillis
    }

    @Test
    fun `analytics excludes opening balance savings transfers deleted tx and prevents double counting net balance`() {
        val jan15 = localMillis(2026, Calendar.JANUARY, 15)
        val dec15 = localMillis(2025, Calendar.DECEMBER, 15)

        val wallets = listOf(
            WalletEntity(
                id = 1L,
                name = "Cash",
                walletType = WalletType.CASH_IN_HAND,
                openingBalanceMinor = 50_000_00L, // Rs 50,000 opening balance
                balanceMinor = 70_000_00L
            ),
            WalletEntity(
                id = 2L,
                name = "Reserve Vault",
                walletType = WalletType.SAVINGS_WALLET,
                openingBalanceMinor = 10_000_00L,
                balanceMinor = 25_000_00L
            )
        )

        val transactions = listOf(
            TransactionEntity(
                id = 10L,
                type = TransactionType.INCOME,
                amountRupees = 40_000L,
                walletId = 1L,
                categoryId = 1L,
                categoryName = "Salary",
                transactionDateMillis = jan15
            ),
            TransactionEntity(
                id = 11L,
                type = TransactionType.EXPENSE,
                amountRupees = 12_000L,
                walletId = 1L,
                categoryId = 6L,
                categoryName = "Food & Groceries",
                transactionDateMillis = jan15
            ),
            // Soft-deleted expense must be excluded
            TransactionEntity(
                id = 12L,
                type = TransactionType.EXPENSE,
                amountRupees = 99_000L,
                walletId = 1L,
                categoryId = 6L,
                categoryName = "Food & Groceries",
                transactionDateMillis = jan15,
                isDeleted = true
            ),
            // Savings contribution row must NOT be treated as expense
            TransactionEntity(
                id = 13L,
                type = TransactionType.SAVINGS_CONTRIBUTION,
                amountRupees = 15_000L,
                walletId = 2L,
                categoryName = "Savings Transfer",
                transactionDateMillis = jan15
            ),
            // Previous month records for comparison
            TransactionEntity(
                id = 14L,
                type = TransactionType.INCOME,
                amountRupees = 20_000L,
                walletId = 1L,
                categoryId = 1L,
                categoryName = "Salary",
                transactionDateMillis = dec15
            ),
            TransactionEntity(
                id = 15L,
                type = TransactionType.EXPENSE,
                amountRupees = 10_000L,
                walletId = 1L,
                categoryId = 6L,
                categoryName = "Food & Groceries",
                transactionDateMillis = dec15
            )
        )

        val savingsActivities = listOf(
            SavingsActivityEntity(
                id = 1L,
                activityType = SavingsActivityType.MANUAL_CONTRIBUTION,
                amountRupees = 15_000L,
                sourceWalletId = 1L,
                destinationWalletId = 2L,
                sourceWalletName = "Cash",
                destinationWalletName = "Reserve Vault",
                activityDateMillis = jan15
            ),
            SavingsActivityEntity(
                id = 2L,
                activityType = SavingsActivityType.WITHDRAWAL,
                amountRupees = 2_000L,
                sourceWalletId = 2L,
                destinationWalletId = 1L,
                sourceWalletName = "Reserve Vault",
                destinationWalletName = "Cash",
                activityDateMillis = jan15
            )
        )

        val pmSnapshot = PocketMoneyLedgerSnapshot(
            isModuleImplemented = true,
            totalAllocatedRupees = 5_000L,
            totalSpentRupees = 2_000L,
            totalReturnedRupees = 500L,
            remainingBalanceRupees = 2_500L,
            subWallets = listOf(PocketMoneySubWalletBreakdown(1L, "Allowance", 5_000L, 2_000L, 2_500L)),
            events = listOf(
                PocketMoneyEventRecord(1L, PocketMoneyEventKind.ALLOCATION, 5_000L, "Allowance", "Pocket Money", jan15, null),
                PocketMoneyEventRecord(2L, PocketMoneyEventKind.SPENDING, 2_000L, "Allowance", "Snacks", jan15, null),
                PocketMoneyEventRecord(3L, PocketMoneyEventKind.RETURN_UNUSED, 500L, "Allowance", "Return", jan15, null)
            )
        )

        val bundle = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(
                periodType = ReportPeriodType.MONTHLY,
                referenceMillis = jan15,
                comparisonMode = ReportComparisonMode.PREVIOUS_PERIOD
            ),
            financialYearStartMonth = 7,
            transactions = transactions,
            wallets = wallets,
            savingsGoals = listOf(SavingsGoalEntity(id = 1L, name = "Emergency", targetAmountRupees = 50_000L, savedAmountRupees = 25_000L)),
            savingsSettings = SavingsSettingsEntity(),
            savingsActivities = savingsActivities,
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = pmSnapshot
        )

        // Opening balance (50k + 10k) and savings withdrawal (2k) NOT counted as income
        assertEquals(40_000L, bundle.incomeReport.totalIncomeRupees)
        assertEquals(100, bundle.incomeReport.comparison.deltaPercent) // 20k -> 40k (+100%)
        // Deleted tx (99k) and savings allocation (15k) NOT counted as expense
        assertEquals(12_000L, bundle.expenseReport.totalExpenseRupees)
        assertEquals(20, bundle.expenseReport.comparison.deltaPercent) // 10k -> 12k (+20%)
        // Savings growth: 15,000 - 2,000 = 13,000
        assertEquals(13_000L, bundle.savingsReport.periodNetGrowthRupees)
        // Net Balance = Available (70,000) + Savings (25,000) + Pocket Money (2,500) = 97,500
        assertEquals(70_000L, bundle.walletReport.availableBalanceRupees)
        assertEquals(25_000L, bundle.walletReport.savingsBalanceRupees)
        assertEquals(2_500L, bundle.walletReport.pocketMoneyBalanceRupees)
        assertEquals(97_500L, bundle.walletReport.totalNetBalanceRupees)
        // Pocket Money report
        assertEquals(5_000L, bundle.pocketMoneyReport.periodAllocatedRupees)
        assertEquals(2_000L, bundle.pocketMoneyReport.periodSpentRupees)
        assertEquals(500L, bundle.pocketMoneyReport.periodReturnedRupees)
    }

    @Test
    fun `financial health score distinguishes insufficient data provisional and full states`() {
        val now = localMillis(2026, Calendar.APRIL, 10)
        // 1. Empty records -> INSUFFICIENT_DATA
        val emptyBundle = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(referenceMillis = now),
            financialYearStartMonth = 1,
            transactions = emptyList(),
            wallets = emptyList(),
            savingsGoals = emptyList(),
            savingsSettings = SavingsSettingsEntity(),
            savingsActivities = emptyList(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = PocketMoneyLedgerSnapshot()
        )
        assertEquals(HealthScoreAvailability.INSUFFICIENT_DATA, emptyBundle.financialHealth.scoreResult.availability)
        assertNull(emptyBundle.financialHealth.scoreResult.score)
        assertTrue(emptyBundle.financialHealth.scoreResult.disclaimer.contains("not a credit score", ignoreCase = true))

        // 2. Partial data (only income & expense, no budgets or savings) -> PROVISIONAL
        val wallets = listOf(WalletEntity(id = 1L, name = "Cash", balanceMinor = 20_000_00L))
        val partialTxs = listOf(
            TransactionEntity(1L, TransactionType.INCOME, 50_000L, 1L, 1L, "Salary", now),
            TransactionEntity(2L, TransactionType.EXPENSE, 25_000L, 1L, 6L, "Food", now)
        )
        val provisionalBundle = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(referenceMillis = now),
            financialYearStartMonth = 1,
            transactions = partialTxs,
            wallets = wallets,
            savingsGoals = emptyList(),
            savingsSettings = SavingsSettingsEntity(),
            savingsActivities = emptyList(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = PocketMoneyLedgerSnapshot()
        )
        assertEquals(HealthScoreAvailability.PROVISIONAL, provisionalBundle.financialHealth.scoreResult.availability)
        assertNotNull(provisionalBundle.financialHealth.scoreResult.score)
        assertTrue(provisionalBundle.financialHealth.scoreResult.score in 0..100)
        assertTrue(provisionalBundle.financialHealth.scoreResult.missingDimensions.isNotEmpty())

        // 3. Full data (3+ months + budgets + savings) -> FULL
        val fullTxs = listOf(
            TransactionEntity(1L, TransactionType.INCOME, 60_000L, 1L, 1L, "Salary", localMillis(2026, Calendar.FEBRUARY, 5)),
            TransactionEntity(2L, TransactionType.INCOME, 60_000L, 1L, 1L, "Salary", localMillis(2026, Calendar.MARCH, 5)),
            TransactionEntity(3L, TransactionType.INCOME, 60_000L, 1L, 1L, "Salary", now),
            TransactionEntity(4L, TransactionType.EXPENSE, 20_000L, 1L, 6L, "Food", now)
        )
        val budget = BudgetEntity(id = 1L, name = "Overall", budgetType = BudgetType.OVERALL, amountRupees = 30_000L, periodType = BudgetPeriodType.MONTHLY, startDateMillis = now)
        val window = ReportsAnalyticsCalculator.resolvePeriodWindow(ReportPeriodType.MONTHLY, now)
        val budgetSnapshot = BudgetProgressSnapshot(
            budget = budget,
            periodWindow = com.hisabkitab.app.utilities.BudgetPeriodWindow(window.periodKey, window.periodLabel, window.startMillis, window.endMillis),
            baseBudgetRupees = 30_000L,
            carriedForwardRupees = 0L,
            effectiveLimitRupees = 30_000L,
            spentRupees = 20_000L,
            remainingRupees = 10_000L,
            overspentRupees = 0L,
            percentageUsed = 67,
            isApproachingLimit = false,
            isExceeded = false,
            matchingTransactions = listOf(fullTxs[3]),
            overlappingTransactions = emptySet()
        )
        val fullBundle = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(referenceMillis = now),
            financialYearStartMonth = 1,
            transactions = fullTxs,
            wallets = listOf(WalletEntity(1L, "Cash", balanceMinor = 40_000_00L), WalletEntity(2L, "Vault", WalletType.SAVINGS_WALLET, balanceMinor = 50_000_00L)),
            savingsGoals = listOf(SavingsGoalEntity(1L, "Emergency", 100_000L, 50_000L)),
            savingsSettings = SavingsSettingsEntity(),
            savingsActivities = listOf(SavingsActivityEntity(1L, SavingsActivityType.MANUAL_CONTRIBUTION, 15_000L, 1L, 2L, "Cash", "Vault", activityDateMillis = now)),
            budgetSnapshots = listOf(budgetSnapshot),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = PocketMoneyLedgerSnapshot()
        )
        assertEquals(HealthScoreAvailability.FULL, fullBundle.financialHealth.scoreResult.availability)
        assertEquals(100, fullBundle.financialHealth.scoreResult.dataAvailabilityPercent)
    }

    @Test
    fun `annual financial summary respects july financial year and picks best and worst months`() {
        val aug2025 = localMillis(2025, Calendar.AUGUST, 10)
        val nov2025 = localMillis(2025, Calendar.NOVEMBER, 10)
        val feb2026 = localMillis(2026, Calendar.FEBRUARY, 10)

        val txs = listOf(
            TransactionEntity(1L, TransactionType.INCOME, 100_000L, 1L, 1L, "Salary", aug2025),
            TransactionEntity(2L, TransactionType.EXPENSE, 20_000L, 1L, 6L, "Food", aug2025),
            TransactionEntity(3L, TransactionType.INCOME, 15_000L, 1L, 1L, "Freelance", nov2025),
            TransactionEntity(4L, TransactionType.EXPENSE, 45_000L, 1L, 6L, "Rent", nov2025)
        )
        val bundle = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(periodType = ReportPeriodType.YEARLY, referenceMillis = feb2026),
            financialYearStartMonth = 7,
            transactions = txs,
            wallets = listOf(WalletEntity(1L, "Cash", balanceMinor = 50_000_00L)),
            savingsGoals = emptyList(),
            savingsSettings = SavingsSettingsEntity(),
            savingsActivities = emptyList(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = PocketMoneyLedgerSnapshot()
        )
        assertTrue(bundle.window.periodKey.startsWith("FY:2025-2026-M7"))
        assertEquals(115_000L, bundle.annualSummary.annualIncomeRupees)
        assertEquals(65_000L, bundle.annualSummary.annualExpenseRupees)
        assertEquals(50_000L, bundle.annualSummary.annualNetSurplusRupees)
        assertEquals(12, bundle.annualSummary.monthlyBreakdown.size)
        assertEquals(80_000L, bundle.annualSummary.bestMonth?.netSurplusRupees)
        assertEquals(-30_000L, bundle.annualSummary.worstMonth?.netSurplusRupees)
    }

    @Test
    fun `excel exporter creates valid ooxml workbook in english and urdu rtl`() {
        val now = localMillis(2026, Calendar.MAY, 12)
        val bundle = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(referenceMillis = now),
            financialYearStartMonth = 7,
            transactions = listOf(TransactionEntity(1L, TransactionType.INCOME, 25_000L, 1L, 1L, "Salary", now)),
            wallets = listOf(WalletEntity(1L, "Cash", balanceMinor = 25_000_00L)),
            savingsGoals = emptyList(),
            savingsSettings = SavingsSettingsEntity(),
            savingsActivities = emptyList(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = PocketMoneyLedgerSnapshot()
        )

        val enFile = File(tempFolder.root, "report_en.xlsx")
        ReportExcelExporter.exportToFile(
            outputFile = enFile,
            bundle = bundle,
            options = ReportExportOptions("My Statement", "Bilal", true, null, ReportSection.entries.toSet(), ReportLanguage.ENGLISH, CurrencyOption.PKR)
        )
        assertTrue(enFile.exists() && enFile.length() > 500L)
        ZipFile(enFile).use { zip ->
            assertNotNull(zip.getEntry("[Content_Types].xml"))
            assertNotNull(zip.getEntry("xl/workbook.xml"))
            assertNotNull(zip.getEntry("xl/styles.xml"))
            assertNotNull(zip.getEntry("xl/worksheets/sheet1.xml"))
            val sheet1Xml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml")).bufferedReader().readText()
            assertTrue(sheet1Xml.contains("Bilal"))
            assertFalse(sheet1Xml.contains("rightToLeft=\"1\""))
        }

        val urFile = File(tempFolder.root, "report_ur.xlsx")
        ReportExcelExporter.exportToFile(
            outputFile = urFile,
            bundle = bundle,
            options = ReportExportOptions("بیان", "بلال", true, null, ReportSection.entries.toSet(), ReportLanguage.URDU, CurrencyOption.PKR)
        )
        ZipFile(urFile).use { zip ->
            val sheet1Xml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml")).bufferedReader().readText()
            assertTrue(sheet1Xml.contains("rightToLeft=\"1\""))
            assertTrue(sheet1Xml.contains(ReportStrings.forLanguage(ReportLanguage.URDU).totalIncome))
        }
    }

    @Test
    fun `report repository supports saved configs safe delete retention cleanup and scheduled deduplication`() = runTest {
        var nowMillis = localMillis(2026, Calendar.MAY, 15, hour = 21)
        val txDao = FakeTransactionDao(
            listOf(TransactionEntity(1L, TransactionType.INCOME, 35_000L, 1L, 1L, "Salary", nowMillis))
        )
        val walletDao = FakeWalletDao(listOf(WalletEntity(1L, "Cash", balanceMinor = 35_000_00L)))
        val catDao = FakeCategoryDao(DefaultCategories.predefined)
        val budgetDao = FakeBudgetDao()
        val savingsGoalDao = FakeSavingsGoalDao()
        val savingsDao = FakeSavingsDao()
        val settingsRepo = SettingsRepository(FakeSettingsSource())
        val budgetRepo = BudgetRepository(budgetDao, txDao, walletDao, catDao, settingsRepo, FakeTransactionRunner())
        val reportDao = FakeReportDao()
        val repo = ReportRepository(
            transactionDao = txDao,
            walletDao = walletDao,
            categoryDao = catDao,
            budgetDao = budgetDao,
            budgetRepository = budgetRepo,
            savingsGoalDao = savingsGoalDao,
            savingsDao = savingsDao,
            settingsRepository = settingsRepo,
            reportDao = reportDao,
            pocketMoneyLedgerProvider = object : PocketMoneyLedgerProvider {
                override fun observePocketMoneySnapshot() = MutableStateFlow(PocketMoneyLedgerSnapshot())
                override suspend fun getPocketMoneySnapshotOnce() = PocketMoneyLedgerSnapshot()
            },
            summaryDispatcher = NoOpReportSummaryDispatcher,
            filesDir = tempFolder.root,
            clock = { nowMillis }
        )

        // 1. Saved configuration CRUD
        val cfgId = repo.saveConfiguration(SavedReportConfigurationEntity(name = "Monthly Executive", exportFormat = ReportExportFormat.EXCEL))
        assertTrue(cfgId > 0L)
        assertEquals(1, repo.savedConfigurations.first().size)

        // 2. Manual Excel report + safe delete preserves transactions
        val generated = repo.generateManualReport(
            filter = ReportFilterState(referenceMillis = nowMillis),
            format = ReportExportFormat.EXCEL,
            language = ReportLanguage.ENGLISH,
            sections = ReportSection.entries.toSet(),
            title = "May Report",
            personalName = "Ayesha",
            showPersonalDetails = true,
            configurationId = cfgId
        )
        assertTrue(File(generated.filePath!!).exists())
        assertTrue(repo.deleteHistoryEntry(generated.id))
        assertFalse(File(generated.filePath!!).exists())
        assertEquals(1, txDao.getAllActiveTransactionsOnce().size) // Financial records untouched!

        // 3. Scheduled summary deduplication for same daily periodKey
        repo.updateReportPreferences { it.copy(dailySummaryEnabled = true, dailyHour = 20, dailyMinute = 0) }
        val firstRun = repo.generateScheduledSummaryIfNeeded(ReportScheduleFrequency.DAILY, nowMillis)
        assertTrue(firstRun is ScheduledGenerationResult.Generated)
        val duplicateRun = repo.generateScheduledSummaryIfNeeded(ReportScheduleFrequency.DAILY, nowMillis + 60_000L)
        assertTrue(duplicateRun is ScheduledGenerationResult.AlreadyGenerated)

        // 4. Retention policy cleanup removes expired report (> 90 days) while keeping recent
        val oldTime = nowMillis - 120L * 86_400_000L
        nowMillis = oldTime
        val oldEntry = repo.generateManualReport(
            filter = ReportFilterState(referenceMillis = oldTime),
            format = ReportExportFormat.EXCEL,
            language = ReportLanguage.ENGLISH,
            sections = setOf(ReportSection.OVERVIEW),
            title = "Old Export",
            personalName = "",
            showPersonalDetails = false
        )
        assertTrue(File(oldEntry.filePath!!).exists())

        nowMillis = localMillis(2026, Calendar.MAY, 15, hour = 21)
        val cleaned = repo.updateRetentionPolicy(ReportRetentionPolicy.THREE_MONTHS)
        assertEquals(1, cleaned)
        assertFalse(File(oldEntry.filePath!!).exists())
        assertEquals(1, repo.reportHistory.first().size) // Only recent auto summary remains
    }

    @Test
    fun `historical wallet balance trend reverses post-period and category-excluded transactions`() {
        val jan10 = localMillis(2026, Calendar.JANUARY, 10)
        val jan15 = localMillis(2026, Calendar.JANUARY, 15)
        val jan20 = localMillis(2026, Calendar.JANUARY, 20)
        val feb10 = localMillis(2026, Calendar.FEBRUARY, 10)

        // Current balance = 80,000; Feb 10 +30,000 happened AFTER Jan; end of Jan was 50,000.
        val wallets = listOf(
            WalletEntity(
                id = 1L,
                name = "Cash",
                walletType = WalletType.CASH_IN_HAND,
                openingBalanceMinor = 35_000_00L,
                balanceMinor = 80_000_00L
            )
        )
        val txs = listOf(
            TransactionEntity(1L, TransactionType.INCOME, 20_000L, 1L, 1L, "Salary", jan10),
            TransactionEntity(2L, TransactionType.EXPENSE, 5_000L, 1L, 6L, "Food", jan20),
            TransactionEntity(3L, TransactionType.INCOME, 30_000L, 1L, 1L, "Salary", feb10)
        )

        val bundle = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(
                periodType = ReportPeriodType.MONTHLY,
                referenceMillis = jan15,
                selectedCategoryIds = setOf(6L) // Only Food category selected; Jan 10 +20k excluded from period filter
            ),
            financialYearStartMonth = 7,
            transactions = txs,
            wallets = wallets,
            savingsGoals = emptyList(),
            savingsSettings = SavingsSettingsEntity(),
            savingsActivities = emptyList(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = PocketMoneyLedgerSnapshot()
        )

        val walletItem = bundle.walletReport.walletItems.single()
        assertEquals(50_000L, walletItem.balanceTrend.last().primaryValueRupees)
    }

    @Test
    fun `dst fall back one day custom range resolves previous period as one calendar day`() {
        val previousTz = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
            val nov1Noon = localMillis(2026, Calendar.NOVEMBER, 1, hour = 12) // 25-hour DST fall-back day
            val oct31Noon = localMillis(2026, Calendar.OCTOBER, 31, hour = 12)

            val primary = ReportsAnalyticsCalculator.resolvePeriodWindow(
                periodType = ReportPeriodType.CUSTOM_RANGE,
                referenceMillis = nov1Noon,
                customStartMillis = nov1Noon,
                customEndMillis = nov1Noon
            )
            val comparison = ReportsAnalyticsCalculator.resolveComparisonWindow(
                primaryWindow = primary,
                periodType = ReportPeriodType.CUSTOM_RANGE,
                comparisonMode = ReportComparisonMode.PREVIOUS_PERIOD
            )

            assertNotNull(comparison)
            assertEquals(DateTimeFormatter.startOfDayLocal(oct31Noon), comparison!!.startMillis)
            assertEquals(DateTimeFormatter.endOfDayLocal(oct31Noon), comparison.endMillis)
        } finally {
            TimeZone.setDefault(previousTz)
        }
    }

    @Test
    fun `empty viewed period returns insufficient data despite prior periods and urdu health strings are localized`() {
        val jan15 = localMillis(2026, Calendar.JANUARY, 15)
        val mar15 = localMillis(2026, Calendar.MARCH, 15)
        val wallets = listOf(WalletEntity(id = 1L, name = "Cash", balanceMinor = 50_000_00L))
        val priorTxs = listOf(
            TransactionEntity(1L, TransactionType.INCOME, 50_000L, 1L, 1L, "Salary", jan15),
            TransactionEntity(2L, TransactionType.EXPENSE, 20_000L, 1L, 6L, "Food", jan15)
        )

        // Viewed period is March (empty), even though January has income/expenses
        val emptyPeriodBundle = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(periodType = ReportPeriodType.MONTHLY, referenceMillis = mar15),
            financialYearStartMonth = 1,
            transactions = priorTxs,
            wallets = wallets,
            savingsGoals = listOf(SavingsGoalEntity(1L, "Emergency", 100_000L, 50_000L)),
            savingsSettings = SavingsSettingsEntity(),
            savingsActivities = emptyList(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = PocketMoneyLedgerSnapshot()
        )
        assertEquals(HealthScoreAvailability.INSUFFICIENT_DATA, emptyPeriodBundle.financialHealth.scoreResult.availability)
        assertNull(emptyPeriodBundle.financialHealth.scoreResult.score)

        // Full Urdu localization check across Health Score and Excel headers
        val marchTxs = priorTxs + listOf(
            TransactionEntity(3L, TransactionType.INCOME, 60_000L, 1L, 1L, "Salary", mar15),
            TransactionEntity(4L, TransactionType.EXPENSE, 25_000L, 1L, 6L, "Food", mar15)
        )
        val urduBundle = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(
                periodType = ReportPeriodType.MONTHLY,
                referenceMillis = mar15,
                reportLanguage = ReportLanguage.URDU
            ),
            financialYearStartMonth = 1,
            transactions = marchTxs,
            wallets = wallets,
            savingsGoals = listOf(SavingsGoalEntity(1L, "Emergency", 100_000L, 50_000L)),
            savingsSettings = SavingsSettingsEntity(),
            savingsActivities = emptyList(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = PocketMoneyLedgerSnapshot()
        )
        val urduHealth = urduBundle.financialHealth.scoreResult
        val urduCharRegex = Regex("[\\u0600-\\u06FF]")
        assertTrue(urduHealth.pillarScores.all { urduCharRegex.containsMatchIn(it.title) && urduCharRegex.containsMatchIn(it.summary) })
        assertTrue(urduHealth.methodologySteps.all { urduCharRegex.containsMatchIn(it) })
        assertTrue(urduHealth.suggestions.all { urduCharRegex.containsMatchIn(it) })

        val sheets = ReportExcelExporter.buildSheets(
            bundle = urduBundle,
            options = ReportExportOptions("بیان", "بلال", true, null, ReportSection.entries.toSet(), ReportLanguage.URDU, CurrencyOption.PKR)
        )
        val allHeaders = sheets.flatMap { it.headers }
        assertFalse(allHeaders.contains("Metric"))
        assertFalse(allHeaders.contains("Pillar"))
        assertFalse(allHeaders.contains("Score"))
        assertFalse(allHeaders.contains("Opening"))
    }

    @Test
    fun `concurrent scheduled summary generation deduplicates via mutex and inserts single report`() = runTest {
        val nowMillis = localMillis(2026, Calendar.MAY, 15, hour = 21)
        val txDao = FakeTransactionDao(
            listOf(TransactionEntity(1L, TransactionType.INCOME, 35_000L, 1L, 1L, "Salary", nowMillis))
        )
        val walletDao = FakeWalletDao(listOf(WalletEntity(1L, "Cash", balanceMinor = 35_000_00L)))
        val catDao = FakeCategoryDao(DefaultCategories.predefined)
        val budgetDao = FakeBudgetDao()
        val settingsRepo = SettingsRepository(FakeSettingsSource())
        val budgetRepo = BudgetRepository(budgetDao, txDao, walletDao, catDao, settingsRepo, FakeTransactionRunner())
        val reportDao = FakeReportDao()
        val repo = ReportRepository(
            transactionDao = txDao,
            walletDao = walletDao,
            categoryDao = catDao,
            budgetDao = budgetDao,
            budgetRepository = budgetRepo,
            savingsGoalDao = FakeSavingsGoalDao(),
            savingsDao = FakeSavingsDao(),
            settingsRepository = settingsRepo,
            reportDao = reportDao,
            pocketMoneyLedgerProvider = object : PocketMoneyLedgerProvider {
                override fun observePocketMoneySnapshot() = MutableStateFlow(PocketMoneyLedgerSnapshot())
                override suspend fun getPocketMoneySnapshotOnce() = PocketMoneyLedgerSnapshot()
            },
            summaryDispatcher = NoOpReportSummaryDispatcher,
            filesDir = tempFolder.root,
            clock = { nowMillis }
        )
        repo.updateReportPreferences { it.copy(dailySummaryEnabled = true, dailyHour = 20, dailyMinute = 0) }

        val results = (1..4).map {
            async(Dispatchers.Default) {
                repo.generateScheduledSummaryIfNeeded(ReportScheduleFrequency.DAILY, nowMillis)
            }
        }.awaitAll()

        assertEquals(1, results.count { it is ScheduledGenerationResult.Generated })
        assertEquals(3, results.count { it is ScheduledGenerationResult.AlreadyGenerated })
        assertEquals(1, repo.reportHistory.first().size)
    }
}
