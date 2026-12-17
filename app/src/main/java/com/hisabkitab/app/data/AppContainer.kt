package com.hisabkitab.app.data

import android.content.Context
import com.hisabkitab.app.database.DatabaseTransactionRunner
import com.hisabkitab.app.database.HisabKitabDatabase
import com.hisabkitab.app.database.RoomTransactionRunner
import com.hisabkitab.app.repositories.AndroidBackupDocumentGateway
import com.hisabkitab.app.repositories.BackupRestoreRepository
import com.hisabkitab.app.repositories.BudgetRepository
import com.hisabkitab.app.repositories.CategoryAndSourceRepository
import com.hisabkitab.app.repositories.CompositeIncomeAllocationCoordinator
import com.hisabkitab.app.repositories.DashboardCustomizationRepository
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.FinancialReminderRepository
import com.hisabkitab.app.repositories.PocketMoneyRepository
import com.hisabkitab.app.repositories.RecurringIncomeAllocationHook
import com.hisabkitab.app.repositories.RecurringRepository
import com.hisabkitab.app.repositories.ReportRepository
import com.hisabkitab.app.repositories.RoomBackupDatabaseIntegrityChecker
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.SecurityRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.security.AndroidKeystoreSecurityStorage
import com.hisabkitab.app.security.AndroidSecurityClock
import com.hisabkitab.app.security.SecurityClock
import com.hisabkitab.app.security.SecurityCredentialStore
import com.hisabkitab.app.security.SecurityStorageBackend
import com.hisabkitab.app.settings.BackupHistoryDataStore
import com.hisabkitab.app.settings.DataStoreDashboardCustomizationStore
import com.hisabkitab.app.settings.DataStoreOnboardingProgressStore
import com.hisabkitab.app.settings.FileFinancialReminderStore
import com.hisabkitab.app.settings.NotificationPreferencesStore
import com.hisabkitab.app.settings.SettingsDataStore
import com.hisabkitab.app.utilities.AndroidBudgetNotificationDispatcher
import com.hisabkitab.app.utilities.AndroidFinancialReminderDispatcher
import com.hisabkitab.app.utilities.AndroidRecurringNotificationDispatcher
import com.hisabkitab.app.utilities.AndroidReportNotificationDispatcher
import com.hisabkitab.app.utilities.AndroidSecurityNotificationDispatcher
import com.hisabkitab.app.utilities.BiometricHelper
import com.hisabkitab.app.utilities.BudgetAlertDispatcher
import com.hisabkitab.app.utilities.FinancialReminderDispatcher
import com.hisabkitab.app.utilities.HisabKitabNotificationCenter
import com.hisabkitab.app.utilities.PocketMoneyLedgerProvider
import com.hisabkitab.app.utilities.RecurringReminderDispatcher
import com.hisabkitab.app.utilities.ReportSummaryDispatcher
import com.hisabkitab.app.utilities.RoomPocketMoneyLedgerProvider
import com.hisabkitab.app.utilities.SecurityNotificationDispatcher
import com.hisabkitab.app.workers.FinancialReminderWorkScheduler
import com.hisabkitab.app.workers.RecurringWorkScheduler
import com.hisabkitab.app.workers.ReportScheduleManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(
    context: Context,
    private val securityStorageBackendOverride: SecurityStorageBackend? = null
) {
    private val appContext = context.applicationContext
    private val schedulerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: HisabKitabDatabase by lazy {
        HisabKitabDatabase.getInstance(appContext)
    }

    val transactionRunner: DatabaseTransactionRunner by lazy {
        RoomTransactionRunner(database)
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(settingsDataStore)
    }

    val dashboardCustomizationStore: DataStoreDashboardCustomizationStore by lazy {
        DataStoreDashboardCustomizationStore(appContext)
    }

    val onboardingProgressStore: DataStoreOnboardingProgressStore by lazy {
        DataStoreOnboardingProgressStore(appContext)
    }

    val dashboardCustomizationRepository: DashboardCustomizationRepository by lazy {
        DashboardCustomizationRepository(dashboardCustomizationStore)
    }

    val notificationPreferencesStore: NotificationPreferencesStore by lazy {
        NotificationPreferencesStore(appContext)
    }

    val financialReminderStore: FileFinancialReminderStore by lazy {
        FileFinancialReminderStore(appContext)
    }

    val notificationCenter: HisabKitabNotificationCenter by lazy {
        HisabKitabNotificationCenter(
            context = appContext,
            preferencesSource = notificationPreferencesStore,
            historyStorage = financialReminderStore,
            isAppLockActiveProvider = { securityRepository.securityState.value.appLockEnabled },
            isAppCurrentlyLockedProvider = { securityRepository.securityState.value.isLocked }
        )
    }

    val budgetAlertDispatcher: BudgetAlertDispatcher by lazy {
        AndroidBudgetNotificationDispatcher(appContext, notificationCenter)
    }

    val budgetRepository: BudgetRepository by lazy {
        BudgetRepository(
            budgetDao = database.budgetDao(),
            transactionDao = database.transactionDao(),
            walletDao = database.walletDao(),
            categoryDao = database.categoryDao(),
            settingsRepository = settingsRepository,
            transactionRunner = transactionRunner,
            alertDispatcher = budgetAlertDispatcher
        )
    }

    val savingsRepository: SavingsRepository by lazy {
        SavingsRepository(
            savingsGoalDao = database.savingsGoalDao(),
            savingsDao = database.savingsDao(),
            walletDao = database.walletDao(),
            transactionRunner = transactionRunner
        ).apply {
            attachTransactionLookup { txId -> database.transactionDao().getTransactionById(txId) }
        }
    }

    val pocketMoneyRepository: PocketMoneyRepository by lazy {
        PocketMoneyRepository(
            pocketMoneyDao = database.pocketMoneyDao(),
            walletDao = database.walletDao(),
            categoryDao = database.categoryDao(),
            transactionRunner = transactionRunner
        ).apply {
            attachTransactionLookup { txId -> database.transactionDao().getTransactionById(txId) }
        }
    }

    val financeRepository: FinanceRepository by lazy {
        FinanceRepository(
            transactionDao = database.transactionDao(),
            walletDao = database.walletDao(),
            budgetDao = database.budgetDao(),
            savingsGoalDao = database.savingsGoalDao(),
            savingsDao = database.savingsDao(),
            pocketMoneyDao = database.pocketMoneyDao()
        )
    }

    val categoryAndSourceRepository: CategoryAndSourceRepository by lazy {
        CategoryAndSourceRepository(
            categoryDao = database.categoryDao(),
            incomeSourceDao = database.incomeSourceDao(),
            transactionDao = database.transactionDao(),
            recurringDao = database.recurringDao(),
            budgetDao = database.budgetDao(),
            pocketMoneyDao = database.pocketMoneyDao(),
            transactionRunner = transactionRunner
        )
    }

    val transactionRepository: TransactionRepository by lazy {
        TransactionRepository(
            transactionDao = database.transactionDao(),
            walletDao = database.walletDao(),
            categoryDao = database.categoryDao(),
            transactionRunner = transactionRunner,
            allocationCoordinator = CompositeIncomeAllocationCoordinator(
                listOf(savingsRepository, pocketMoneyRepository)
            ),
            budgetAlertCoordinator = budgetRepository,
            incomeSourceDao = database.incomeSourceDao()
        )
    }

    val pocketMoneyLedgerProvider: PocketMoneyLedgerProvider by lazy {
        RoomPocketMoneyLedgerProvider(
            transactionDao = database.transactionDao(),
            walletDao = database.walletDao(),
            pocketMoneyDao = database.pocketMoneyDao()
        )
    }

    val reportSummaryDispatcher: ReportSummaryDispatcher by lazy {
        AndroidReportNotificationDispatcher(appContext, notificationCenter)
    }

    val reportRepository: ReportRepository by lazy {
        ReportRepository(
            transactionDao = database.transactionDao(),
            walletDao = database.walletDao(),
            categoryDao = database.categoryDao(),
            budgetDao = database.budgetDao(),
            budgetRepository = budgetRepository,
            savingsGoalDao = database.savingsGoalDao(),
            savingsDao = database.savingsDao(),
            settingsRepository = settingsRepository,
            reportDao = database.reportDao(),
            pocketMoneyLedgerProvider = pocketMoneyLedgerProvider,
            summaryDispatcher = reportSummaryDispatcher,
            filesDir = appContext.filesDir,
            incomeSourceDao = database.incomeSourceDao()
        )
    }

    val reportScheduleManager: ReportScheduleManager by lazy {
        ReportScheduleManager(appContext)
    }

    val recurringReminderDispatcher: RecurringReminderDispatcher by lazy {
        AndroidRecurringNotificationDispatcher(appContext, notificationCenter)
    }

    val recurringWorkScheduler: RecurringWorkScheduler by lazy {
        RecurringWorkScheduler(appContext)
    }

    val recurringRepository: RecurringRepository by lazy {
        RecurringRepository(
            recurringDao = database.recurringDao(),
            transactionRepository = transactionRepository,
            walletDao = database.walletDao(),
            categoryDao = database.categoryDao(),
            reminderDispatcher = recurringReminderDispatcher,
            incomeAllocationHook = object : RecurringIncomeAllocationHook {
                override suspend fun evaluateIncomeOnAutoRecord(transactionId: Long) {
                    savingsRepository.evaluateIncomeAllocation(transactionId)
                    pocketMoneyRepository.evaluateIncomeAllocation(transactionId)
                }
            },
            onSchedulesMutated = {
                schedulerScope.launch {
                    val nextDelay = recurringRepository.computeNextWakeupDelayMillis()
                    recurringWorkScheduler.syncNextTrigger(nextDelay)
                }
            },
            incomeSourceDao = database.incomeSourceDao()
        )
    }

    val financialReminderDispatcher: FinancialReminderDispatcher by lazy {
        AndroidFinancialReminderDispatcher(appContext, notificationCenter)
    }

    val financialReminderWorkScheduler: FinancialReminderWorkScheduler by lazy {
        FinancialReminderWorkScheduler(appContext)
    }

    val financialReminderRepository: FinancialReminderRepository by lazy {
        FinancialReminderRepository(
            storage = financialReminderStore,
            preferencesSource = notificationPreferencesStore,
            dispatcher = financialReminderDispatcher,
            onSchedulesMutated = {
                schedulerScope.launch {
                    val nextDelay = financialReminderRepository.computeNextWakeupDelayMillis()
                    financialReminderWorkScheduler.syncNextTrigger(nextDelay)
                }
            },
            shouldRedactProvider = { notificationCenter.shouldRedactSensitiveContent() }
        )
    }

    val biometricHelper: BiometricHelper by lazy {
        BiometricHelper(appContext)
    }

    val securityClock: SecurityClock by lazy {
        AndroidSecurityClock(appContext)
    }

    val securityStorageBackend: SecurityStorageBackend by lazy {
        securityStorageBackendOverride ?: AndroidKeystoreSecurityStorage(appContext)
    }

    val securityCredentialStore: SecurityCredentialStore by lazy {
        SecurityCredentialStore(securityStorageBackend)
    }

    val securityNotificationDispatcher: SecurityNotificationDispatcher by lazy {
        AndroidSecurityNotificationDispatcher(appContext, notificationCenter)
    }

    val securityRepository: SecurityRepository by lazy {
        SecurityRepository(
            credentialStore = securityCredentialStore,
            biometricChecker = biometricHelper,
            clock = securityClock,
            settingsRepository = settingsRepository,
            securityNotificationDispatcher = securityNotificationDispatcher
        )
    }

    val backupHistoryStore: BackupHistoryDataStore by lazy {
        BackupHistoryDataStore(appContext)
    }

    val backupRestoreRepository: BackupRestoreRepository by lazy {
        BackupRestoreRepository(
            transactionRunner = transactionRunner,
            walletDao = database.walletDao(),
            categoryDao = database.categoryDao(),
            incomeSourceDao = database.incomeSourceDao(),
            transactionDao = database.transactionDao(),
            savingsGoalDao = database.savingsGoalDao(),
            savingsDao = database.savingsDao(),
            budgetDao = database.budgetDao(),
            pocketMoneyDao = database.pocketMoneyDao(),
            recurringDao = database.recurringDao(),
            reportDao = database.reportDao(),
            settingsRepository = settingsRepository,
            historyStore = backupHistoryStore,
            documentGateway = AndroidBackupDocumentGateway(appContext),
            stagingCacheDir = appContext.cacheDir,
            integrityChecker = RoomBackupDatabaseIntegrityChecker(database),
            recurringRepository = recurringRepository,
            recurringWorkScheduler = recurringWorkScheduler,
            reportScheduleManager = reportScheduleManager,
            financialReminderStorage = financialReminderStore,
            financialReminderRepository = financialReminderRepository,
            financialReminderWorkScheduler = financialReminderWorkScheduler,
            notificationPreferencesSource = notificationPreferencesStore,
            notificationCenter = notificationCenter
        )
    }

    companion object {
        @Volatile
        private var INSTANCE: AppContainer? = null

        fun getInstance(context: Context): AppContainer {
            val targetAppContext = context.applicationContext
            val existing = INSTANCE
            if (existing != null && existing.appContext === targetAppContext) {
                return existing
            }
            return synchronized(this) {
                val current = INSTANCE
                if (current != null && current.appContext === targetAppContext) {
                    current
                } else {
                    AppContainer(targetAppContext).also { INSTANCE = it }
                }
            }
        }
    }
}
