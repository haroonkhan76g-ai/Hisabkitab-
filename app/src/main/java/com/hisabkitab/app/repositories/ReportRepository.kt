package com.hisabkitab.app.repositories

import android.content.Context
import android.net.Uri
import com.hisabkitab.app.database.dao.BudgetDao
import com.hisabkitab.app.database.dao.CategoryDao
import com.hisabkitab.app.database.dao.IncomeSourceDao
import com.hisabkitab.app.database.dao.ReportDao
import com.hisabkitab.app.database.dao.SavingsDao
import com.hisabkitab.app.database.dao.SavingsGoalDao
import com.hisabkitab.app.database.dao.TransactionDao
import com.hisabkitab.app.database.dao.WalletDao
import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.BudgetExpenseAssignmentEntity
import com.hisabkitab.app.models.BudgetPeriodEntity
import com.hisabkitab.app.models.BudgetSettingsEntity
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.GeneratedReportHistoryEntity
import com.hisabkitab.app.models.IncomeSourceEntity
import com.hisabkitab.app.models.ReportComparisonMode
import com.hisabkitab.app.models.ReportExportFormat
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.ReportPreferencesEntity
import com.hisabkitab.app.models.ReportRetentionPolicy
import com.hisabkitab.app.models.ReportScheduleFrequency
import com.hisabkitab.app.models.ReportSection
import com.hisabkitab.app.models.SavedReportConfigurationEntity
import com.hisabkitab.app.models.SavingsActivityEntity
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.utilities.BudgetCalculator
import com.hisabkitab.app.utilities.CompleteReportBundle
import com.hisabkitab.app.utilities.NoOpReportSummaryDispatcher
import com.hisabkitab.app.utilities.PocketMoneyLedgerProvider
import com.hisabkitab.app.utilities.PocketMoneyLedgerSnapshot
import com.hisabkitab.app.utilities.ReportExcelExporter
import com.hisabkitab.app.utilities.ReportExportOptions
import com.hisabkitab.app.utilities.ReportFilterState
import com.hisabkitab.app.utilities.ReportPdfExporter
import com.hisabkitab.app.utilities.ReportStrings
import com.hisabkitab.app.utilities.ReportSummaryDispatcher
import com.hisabkitab.app.utilities.ReportsAnalyticsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface ScheduledGenerationResult {
    data class Generated(val historyEntry: GeneratedReportHistoryEntity) : ScheduledGenerationResult
    data class AlreadyGenerated(val existingEntry: GeneratedReportHistoryEntity) : ScheduledGenerationResult
    data object SkippedDisabled : ScheduledGenerationResult
    data object SkippedScheduleNotDue : ScheduledGenerationResult
}

class ReportRepository(
    private val transactionDao: TransactionDao,
    private val walletDao: WalletDao,
    private val categoryDao: CategoryDao,
    private val budgetDao: BudgetDao,
    private val budgetRepository: BudgetRepository,
    private val savingsGoalDao: SavingsGoalDao,
    private val savingsDao: SavingsDao,
    private val settingsRepository: SettingsRepository,
    private val reportDao: ReportDao,
    private val pocketMoneyLedgerProvider: PocketMoneyLedgerProvider,
    private val summaryDispatcher: ReportSummaryDispatcher = NoOpReportSummaryDispatcher,
    private val filesDir: File,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val incomeSourceDao: IncomeSourceDao? = null
) {
    private val scheduledGenerationMutex = Mutex()

    val reportPreferences: Flow<ReportPreferencesEntity> = reportDao.observeReportPreferences()
        .map { it ?: ReportPreferencesEntity() }

    val savedConfigurations: Flow<List<SavedReportConfigurationEntity>> =
        reportDao.observeSavedConfigurations()

    val reportHistory: Flow<List<GeneratedReportHistoryEntity>> =
        reportDao.observeReportHistory()

    val allWallets: Flow<List<WalletEntity>> = walletDao.observeAllWallets()

    val allCategories: Flow<List<CategoryEntity>> = categoryDao.observeAllCategories()

    val allIncomeSources: Flow<List<IncomeSourceEntity>> =
        incomeSourceDao?.observeAllIncomeSources() ?: flowOf(emptyList())

    val userPreferences: Flow<UserPreferences> = settingsRepository.userPreferences

    private data class LedgerInputs(
        val transactions: List<TransactionEntity>,
        val wallets: List<WalletEntity>,
        val goals: List<SavingsGoalEntity>,
        val savingsSettings: SavingsSettingsEntity,
        val savingsActivities: List<SavingsActivityEntity>
    )

    private data class BudgetInputs(
        val budgets: List<BudgetEntity>,
        val periods: List<BudgetPeriodEntity>,
        val settings: BudgetSettingsEntity,
        val assignments: List<BudgetExpenseAssignmentEntity>
    )

    private data class CatalogInputs(
        val categories: List<CategoryEntity>,
        val incomeSources: List<IncomeSourceEntity>
    )

    fun observeReportBundle(filterFlow: Flow<ReportFilterState>): Flow<CompleteReportBundle> {
        val ledgerFlow = combine(
            transactionDao.observeAllTransactions(),
            walletDao.observeAllWallets(),
            savingsGoalDao.observeAllSavingsGoals(),
            savingsDao.observeSavingsSettings().map { it ?: SavingsSettingsEntity() },
            savingsDao.observeAllSavingsActivities()
        ) { txs, wallets, goals, savSettings, savActs ->
            LedgerInputs(txs, wallets, goals, savSettings, savActs)
        }

        val budgetFlow = combine(
            budgetDao.observeAllBudgets(),
            budgetRepository.allPeriods,
            budgetDao.observeBudgetSettings().map { it ?: BudgetSettingsEntity() },
            budgetRepository.allExpenseAssignments
        ) { budgets, periods, bSettings, assignments ->
            BudgetInputs(budgets, periods, bSettings, assignments)
        }

        val catalogAndPocketMoneyFlow = combine(
            allCategories,
            allIncomeSources,
            pocketMoneyLedgerProvider.observePocketMoneySnapshot()
        ) { categories, incomeSources, pocketMoney ->
            CatalogInputs(categories, incomeSources) to pocketMoney
        }

        return combine(
            filterFlow,
            ledgerFlow,
            budgetFlow,
            catalogAndPocketMoneyFlow,
            settingsRepository.userPreferences
        ) { filter, ledger, budgets, (catalog, pocketMoney), prefs ->
            computeBundle(
                filter = filter,
                ledger = ledger,
                budgets = budgets,
                catalog = catalog,
                pocketMoney = pocketMoney,
                prefs = prefs
            )
        }
    }

    suspend fun buildBundleOnce(filter: ReportFilterState): CompleteReportBundle {
        val ledger = LedgerInputs(
            transactions = transactionDao.getAllActiveTransactionsOnce(),
            wallets = walletDao.getAllWalletsOnce(),
            goals = savingsGoalDao.getAllGoalsOnce(),
            savingsSettings = savingsDao.getSavingsSettings() ?: SavingsSettingsEntity(),
            savingsActivities = savingsDao.getAllSavingsActivitiesOnce()
        )
        val budgets = BudgetInputs(
            budgets = budgetDao.getAllBudgetsOnce(),
            periods = budgetRepository.allPeriods.first(),
            settings = budgetRepository.getBudgetSettingsOnce(),
            assignments = budgetRepository.allExpenseAssignments.first()
        )
        val catalog = CatalogInputs(
            categories = categoryDao.getAllCategoriesOnce(),
            incomeSources = incomeSourceDao?.getAllIncomeSourcesOnce().orEmpty()
        )
        val pocketMoney = pocketMoneyLedgerProvider.getPocketMoneySnapshotOnce()
        val prefs = settingsRepository.userPreferences.first()
        return computeBundle(
            filter = filter,
            ledger = ledger,
            budgets = budgets,
            catalog = catalog,
            pocketMoney = pocketMoney,
            prefs = prefs
        )
    }

    private fun computeBundle(
        filter: ReportFilterState,
        ledger: LedgerInputs,
        budgets: BudgetInputs,
        catalog: CatalogInputs,
        pocketMoney: PocketMoneyLedgerSnapshot,
        prefs: UserPreferences
    ): CompleteReportBundle {
        val snapshots = budgetRepository.computeSnapshotsForAnalytics(
            budgets = budgets.budgets,
            savedPeriods = budgets.periods,
            settings = budgets.settings,
            assignments = budgets.assignments,
            transactions = ledger.transactions,
            financialYearStartMonth = prefs.financialYearStartMonth,
            referenceMillis = filter.referenceMillis
        )
        return ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = filter,
            financialYearStartMonth = prefs.financialYearStartMonth,
            transactions = ledger.transactions,
            wallets = ledger.wallets,
            savingsGoals = ledger.goals,
            savingsSettings = ledger.savingsSettings,
            savingsActivities = ledger.savingsActivities,
            budgetSnapshots = snapshots,
            budgetPeriods = budgets.periods,
            pocketMoneySnapshot = pocketMoney,
            currency = CurrencyOption.fromCode(prefs.currencyCode),
            categories = catalog.categories,
            incomeSources = catalog.incomeSources
        )
    }

    suspend fun getSavedConfiguration(id: Long): SavedReportConfigurationEntity? =
        reportDao.getConfigurationById(id)

    suspend fun saveConfiguration(config: SavedReportConfigurationEntity): Long {
        val now = clock()
        return if (config.id > 0L) {
            val updated = config.copy(updatedAtMillis = now)
            reportDao.updateConfiguration(updated)
            updated.id
        } else {
            reportDao.insertConfiguration(config.copy(createdAtMillis = now, updatedAtMillis = now))
        }
    }

    suspend fun deleteConfiguration(id: Long): Boolean =
        reportDao.deleteConfigurationById(id) > 0

    suspend fun getReportPreferencesOnce(): ReportPreferencesEntity =
        reportDao.getReportPreferences() ?: ReportPreferencesEntity()

    suspend fun updateReportPreferences(
        transform: (ReportPreferencesEntity) -> ReportPreferencesEntity
    ): ReportPreferencesEntity {
        val current = getReportPreferencesOnce()
        val updated = transform(current).copy(
            id = ReportPreferencesEntity.SINGLETON_ID,
            updatedAtMillis = clock()
        )
        reportDao.upsertReportPreferences(updated)
        return updated
    }

    suspend fun updateRetentionPolicy(policy: ReportRetentionPolicy): Int {
        updateReportPreferences { it.copy(retentionPolicy = policy) }
        return applyRetentionCleanup()
    }

    suspend fun generateManualReport(
        filter: ReportFilterState,
        format: ReportExportFormat,
        language: ReportLanguage,
        sections: Set<ReportSection>,
        title: String,
        personalName: String,
        showPersonalDetails: Boolean,
        configurationId: Long? = null
    ): GeneratedReportHistoryEntity = withContext(Dispatchers.IO) {
        val effectiveFilter = filter.copy(reportLanguage = language)
        val bundle = buildBundleOnce(effectiveFilter)
        val prefs = getReportPreferencesOnce()
        val userPrefs = settingsRepository.userPreferences.first()
        val currency = CurrencyOption.fromCode(userPrefs.currencyCode)
        val effectiveSections = sections.ifEmpty { ReportSection.entries.toSet() }
        val resolvedTitle = title.trim().ifEmpty { prefs.defaultStatementTitle }

        val exportOptions = ReportExportOptions(
            title = resolvedTitle,
            personalName = personalName.trim(),
            showPersonalDetails = showPersonalDetails,
            customLogoFilePath = prefs.customLogoUri,
            sections = effectiveSections,
            language = language,
            currency = currency
        )

        val now = clock()
        val outputFile = createReportOutputFile(
            prefix = "hisabkitab_report",
            extension = format.extension,
            timestampMillis = now
        )

        try {
            when (format) {
                ReportExportFormat.PDF -> ReportPdfExporter.exportToFile(outputFile, bundle, exportOptions)
                ReportExportFormat.EXCEL -> ReportExcelExporter.exportToFile(outputFile, bundle, exportOptions)
            }
        } catch (t: Throwable) {
            runCatching { outputFile.delete() }
            throw t
        }

        val labels = ReportStrings.forLanguage(language)
        val summaryNote = buildSummaryNote(bundle, currency, language, labels)
        val historyEntry = GeneratedReportHistoryEntity(
            configurationId = configurationId,
            title = resolvedTitle,
            reportLanguage = language,
            exportFormat = format,
            sectionsCsv = ReportSection.toCsv(effectiveSections),
            periodLabel = bundle.window.periodLabel,
            periodKey = bundle.window.periodKey,
            periodStartMillis = bundle.window.startMillis,
            periodEndMillis = bundle.window.endMillis,
            scheduleFrequency = ReportScheduleFrequency.MANUAL,
            isAutoGenerated = false,
            filePath = outputFile.absolutePath,
            fileSizeBytes = outputFile.length(),
            totalIncomeRupees = bundle.overview.incomeComparison.currentRupees,
            totalExpenseRupees = bundle.overview.expenseComparison.currentRupees,
            netSavingsRupees = bundle.savingsReport.periodNetGrowthRupees,
            healthScore = bundle.financialHealth.scoreResult.score,
            summaryNote = summaryNote,
            generatedAtMillis = now
        )
        val insertedId = reportDao.insertReportHistory(historyEntry)
        applyRetentionCleanup(now)
        historyEntry.copy(id = insertedId)
    }

    suspend fun reExportHistoryEntry(
        historyId: Long,
        format: ReportExportFormat,
        language: ReportLanguage
    ): GeneratedReportHistoryEntity? {
        val existing = reportDao.getReportHistoryById(historyId) ?: return null
        val prefs = getReportPreferencesOnce()
        val savedConfig = existing.configurationId?.let { reportDao.getConfigurationById(it) }
        val periodType = parsePeriodTypeFromKey(existing.periodKey)
        val filter = ReportFilterState(
            periodType = periodType,
            referenceMillis = existing.periodStartMillis,
            customStartMillis = existing.periodStartMillis,
            customEndMillis = existing.periodEndMillis,
            comparisonMode = savedConfig?.comparisonMode ?: ReportComparisonMode.PREVIOUS_PERIOD,
            selectedWalletIds = savedConfig?.let { BudgetCalculator.parseIdCsv(it.walletIdsCsv) }.orEmpty(),
            selectedCategoryIds = savedConfig?.let { BudgetCalculator.parseIdCsv(it.categoryIdsCsv) }.orEmpty(),
            selectedIncomeSourceIds = savedConfig?.let { BudgetCalculator.parseIdCsv(it.incomeSourceIdsCsv) }.orEmpty(),
            reportLanguage = language
        )
        return generateManualReport(
            filter = filter,
            format = format,
            language = language,
            sections = ReportSection.parseCsv(existing.sectionsCsv),
            title = existing.title,
            personalName = prefs.personalName,
            showPersonalDetails = prefs.showPersonalDetailsByDefault,
            configurationId = existing.configurationId
        )
    }

    suspend fun deleteHistoryEntry(historyId: Long): Boolean = withContext(Dispatchers.IO) {
        val existing = reportDao.getReportHistoryById(historyId) ?: return@withContext false
        existing.filePath?.let { path ->
            runCatching {
                val file = File(path)
                val reportsRoot = File(filesDir, "reports").canonicalFile
                if (file.exists() && file.canonicalFile.parentFile == reportsRoot) {
                    file.delete()
                }
            }
        }
        reportDao.deleteReportHistoryById(historyId) > 0
    }

    suspend fun applyRetentionCleanup(nowMillis: Long = clock()): Int = withContext(Dispatchers.IO) {
        val prefs = getReportPreferencesOnce()
        val maxAgeDays = prefs.retentionPolicy.maxAgeDays ?: return@withContext 0
        val cutoffMillis = nowMillis - maxAgeDays * 24L * 60L * 60L * 1000L
        val expired = reportDao.getExpiredReportHistory(cutoffMillis)
        if (expired.isEmpty()) return@withContext 0

        val reportsRoot = File(filesDir, "reports").canonicalFile
        expired.forEach { entry ->
            entry.filePath?.let { path ->
                runCatching {
                    val file = File(path)
                    if (file.exists() && file.canonicalFile.parentFile == reportsRoot) {
                        file.delete()
                    }
                }
            }
        }
        reportDao.deleteExpiredReportHistory(cutoffMillis)
    }

    suspend fun generateScheduledSummaryIfNeeded(
        frequency: ReportScheduleFrequency,
        referenceMillis: Long = clock(),
        forceGenerate: Boolean = false
    ): ScheduledGenerationResult = withContext(Dispatchers.IO) {
        scheduledGenerationMutex.withLock {
            if (frequency == ReportScheduleFrequency.MANUAL) {
                return@withLock ScheduledGenerationResult.SkippedDisabled
            }

            val prefs = getReportPreferencesOnce()
            val isEnabled = when (frequency) {
                ReportScheduleFrequency.DAILY -> prefs.dailySummaryEnabled
                ReportScheduleFrequency.WEEKLY -> prefs.weeklySummaryEnabled
                ReportScheduleFrequency.MONTHLY -> prefs.monthlySummaryEnabled
                ReportScheduleFrequency.YEARLY -> prefs.yearlySummaryEnabled
                ReportScheduleFrequency.MANUAL -> false
            }
            if (!forceGenerate && !isEnabled) {
                return@withLock ScheduledGenerationResult.SkippedDisabled
            }

            if (!forceGenerate && !isScheduleWindowDue(prefs, frequency, referenceMillis)) {
                return@withLock ScheduledGenerationResult.SkippedScheduleNotDue
            }

            val periodType = when (frequency) {
                ReportScheduleFrequency.DAILY -> ReportPeriodType.DAILY
                ReportScheduleFrequency.WEEKLY -> ReportPeriodType.WEEKLY
                ReportScheduleFrequency.MONTHLY -> ReportPeriodType.MONTHLY
                ReportScheduleFrequency.YEARLY -> ReportPeriodType.YEARLY
                ReportScheduleFrequency.MANUAL -> ReportPeriodType.MONTHLY
            }
            val userPrefs = settingsRepository.userPreferences.first()
            val fyMonth = userPrefs.financialYearStartMonth
            val window = ReportsAnalyticsCalculator.resolvePeriodWindow(
                periodType = periodType,
                referenceMillis = referenceMillis,
                financialYearStartMonth = fyMonth
            )

            val existing = reportDao.findAutoGeneratedReportForPeriod(frequency, window.periodKey)
            if (existing != null) {
                return@withLock ScheduledGenerationResult.AlreadyGenerated(existing)
            }

            val language = prefs.defaultLanguage
            val filter = ReportFilterState(
                periodType = periodType,
                referenceMillis = referenceMillis,
                comparisonMode = ReportComparisonMode.PREVIOUS_PERIOD,
                reportLanguage = language
            )
            val bundle = buildBundleOnce(filter)
            val currency = CurrencyOption.fromCode(userPrefs.currencyCode)
            val labels = ReportStrings.forLanguage(language)
            val title = "${labels.scheduleLabel(frequency)} ${labels.appTitle} — ${bundle.window.periodLabel}"

            val autoFormat = prefs.autoExportFormat
            val exportedFile = autoFormat?.let { fmt ->
                val file = createReportOutputFile(
                    prefix = "auto_${frequency.name.lowercase()}",
                    extension = fmt.extension,
                    timestampMillis = referenceMillis
                )
                val exportOptions = ReportExportOptions(
                    title = title,
                    personalName = prefs.personalName,
                    showPersonalDetails = prefs.showPersonalDetailsByDefault,
                    customLogoFilePath = prefs.customLogoUri,
                    sections = ReportSection.entries.toSet(),
                    language = language,
                    currency = currency
                )
                try {
                    when (fmt) {
                        ReportExportFormat.PDF -> ReportPdfExporter.exportToFile(file, bundle, exportOptions)
                        ReportExportFormat.EXCEL -> ReportExcelExporter.exportToFile(file, bundle, exportOptions)
                    }
                } catch (t: Throwable) {
                    runCatching { file.delete() }
                    throw t
                }
                file
            }

            val summaryNote = buildSummaryNote(bundle, currency, language, labels)
            val entry = GeneratedReportHistoryEntity(
                configurationId = null,
                title = title,
                reportLanguage = language,
                exportFormat = autoFormat ?: ReportExportFormat.PDF,
                sectionsCsv = ReportSection.toCsv(ReportSection.entries),
                periodLabel = bundle.window.periodLabel,
                periodKey = bundle.window.periodKey,
                periodStartMillis = bundle.window.startMillis,
                periodEndMillis = bundle.window.endMillis,
                scheduleFrequency = frequency,
                isAutoGenerated = true,
                filePath = exportedFile?.absolutePath,
                fileSizeBytes = exportedFile?.length() ?: 0L,
                totalIncomeRupees = bundle.overview.incomeComparison.currentRupees,
                totalExpenseRupees = bundle.overview.expenseComparison.currentRupees,
                netSavingsRupees = bundle.savingsReport.periodNetGrowthRupees,
                healthScore = bundle.financialHealth.scoreResult.score,
                summaryNote = summaryNote,
                generatedAtMillis = referenceMillis
            )
            val id = reportDao.insertReportHistory(entry)
            val persisted = entry.copy(id = id)
            summaryDispatcher.dispatchReportSummaryNotification(persisted)
            applyRetentionCleanup(referenceMillis)
            ScheduledGenerationResult.Generated(persisted)
        }
    }

    suspend fun importCustomLogoFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        val assetDir = File(filesDir, "report_assets").apply { mkdirs() }
        val target = File(assetDir, "custom_logo_${clock()}.png")
        val copied = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output)
                }
            }
            target.exists() && target.length() > 0L
        }.getOrDefault(false)

        if (copied) {
            updateReportPreferences { it.copy(customLogoUri = target.absolutePath) }
            target.absolutePath
        } else {
            null
        }
    }

    suspend fun clearCustomLogo() {
        val current = getReportPreferencesOnce()
        current.customLogoUri?.let { path ->
            runCatching { File(path).delete() }
        }
        updateReportPreferences { it.copy(customLogoUri = null) }
    }

    private fun isScheduleWindowDue(
        prefs: ReportPreferencesEntity,
        frequency: ReportScheduleFrequency,
        referenceMillis: Long
    ): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = referenceMillis }
        val hourNow = cal.get(Calendar.HOUR_OF_DAY)
        val minNow = cal.get(Calendar.MINUTE)
        return when (frequency) {
            ReportScheduleFrequency.DAILY -> {
                hourNow > prefs.dailyHour || (hourNow == prefs.dailyHour && minNow >= prefs.dailyMinute)
            }
            ReportScheduleFrequency.WEEKLY -> {
                val dow = cal.get(Calendar.DAY_OF_WEEK)
                dow == prefs.weeklyDayOfWeek &&
                    (hourNow > prefs.weeklyHour || (hourNow == prefs.weeklyHour && minNow >= prefs.weeklyMinute))
            }
            ReportScheduleFrequency.MONTHLY -> {
                val dom = cal.get(Calendar.DAY_OF_MONTH)
                val maxDom = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val effectiveTarget = prefs.monthlyDayOfMonth.coerceIn(1, maxDom)
                dom >= effectiveTarget
            }
            ReportScheduleFrequency.YEARLY -> {
                hourNow > prefs.yearlyHour || (hourNow == prefs.yearlyHour && minNow >= prefs.yearlyMinute)
            }
            ReportScheduleFrequency.MANUAL -> false
        }
    }

    private fun createReportOutputFile(
        prefix: String,
        extension: String,
        timestampMillis: Long
    ): File {
        val dir = File(filesDir, "reports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestampMillis))
        var candidate = File(dir, "${prefix}_$stamp.$extension")
        var counter = 1
        while (candidate.exists()) {
            candidate = File(dir, "${prefix}_${stamp}_${counter++}.$extension")
        }
        return candidate
    }

    private fun parsePeriodTypeFromKey(periodKey: String): ReportPeriodType = when {
        periodKey.startsWith("DAILY:") -> ReportPeriodType.DAILY
        periodKey.startsWith("WEEKLY:") -> ReportPeriodType.WEEKLY
        periodKey.startsWith("MONTHLY:") -> ReportPeriodType.MONTHLY
        periodKey.startsWith("YEARLY:") || periodKey.startsWith("FY:") -> ReportPeriodType.YEARLY
        else -> ReportPeriodType.CUSTOM_RANGE
    }

    private fun buildSummaryNote(
        bundle: CompleteReportBundle,
        currency: CurrencyOption,
        language: ReportLanguage,
        labels: com.hisabkitab.app.utilities.ReportLocalizedLabels
    ): String {
        val inc = ReportStrings.formatRupees(bundle.overview.incomeComparison.currentRupees, currency, language)
        val exp = ReportStrings.formatRupees(bundle.overview.expenseComparison.currentRupees, currency, language)
        val sav = ReportStrings.formatRupees(bundle.savingsReport.periodNetGrowthRupees, currency, language)
        val scoreText = bundle.financialHealth.scoreResult.score?.let { " • ${labels.financialHealthScoreTitle}: $it/100" }
            ?: ""
        return "${labels.totalIncome}: $inc • ${labels.totalExpenses}: $exp • ${labels.savingsGrowthSection}: $sav$scoreText"
    }
}
