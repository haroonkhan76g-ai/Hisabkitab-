package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.hisabkitab.app.data.AppContainer
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.TransactionType

class AppViewModelFactory(
    private val appContainer: AppContainer
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(MainViewModel::class.java) -> {
                MainViewModel(
                    settingsRepository = appContainer.settingsRepository,
                    transactionRepository = appContainer.transactionRepository,
                    recurringRepository = appContainer.recurringRepository,
                    recurringWorkScheduler = appContainer.recurringWorkScheduler,
                    financialReminderRepository = appContainer.financialReminderRepository,
                    financialReminderWorkScheduler = appContainer.financialReminderWorkScheduler,
                    notificationCenter = appContainer.notificationCenter
                ) as T
            }
            modelClass.isAssignableFrom(WelcomeViewModel::class.java) -> {
                WelcomeViewModel(appContainer.settingsRepository) as T
            }
            modelClass.isAssignableFrom(OnboardingViewModel::class.java) -> {
                OnboardingViewModel(
                    settingsRepository = appContainer.settingsRepository,
                    financeRepository = appContainer.financeRepository,
                    savingsRepository = appContainer.savingsRepository,
                    budgetRepository = appContainer.budgetRepository,
                    securityRepository = appContainer.securityRepository,
                    dashboardCustomizationRepository = appContainer.dashboardCustomizationRepository,
                    notificationPreferencesSource = appContainer.notificationPreferencesStore,
                    biometricChecker = appContainer.biometricHelper,
                    onboardingProgressStore = appContainer.onboardingProgressStore
                ) as T
            }
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> {
                HomeViewModel(
                    financeRepository = appContainer.financeRepository,
                    transactionRepository = appContainer.transactionRepository,
                    settingsRepository = appContainer.settingsRepository,
                    biometricHelper = appContainer.biometricHelper,
                    budgetRepository = appContainer.budgetRepository,
                    savingsRepository = appContainer.savingsRepository,
                    pocketMoneyRepository = appContainer.pocketMoneyRepository,
                    recurringRepository = appContainer.recurringRepository,
                    financialReminderRepository = appContainer.financialReminderRepository,
                    reportRepository = appContainer.reportRepository,
                    dashboardCustomizationRepository = appContainer.dashboardCustomizationRepository
                ) as T
            }
            modelClass.isAssignableFrom(DashboardCustomizationViewModel::class.java) -> {
                DashboardCustomizationViewModel(
                    repository = appContainer.dashboardCustomizationRepository,
                    settingsRepository = appContainer.settingsRepository,
                    financeRepository = appContainer.financeRepository
                ) as T
            }
            modelClass.isAssignableFrom(WalletsViewModel::class.java) -> {
                WalletsViewModel(
                    financeRepository = appContainer.financeRepository,
                    settingsRepository = appContainer.settingsRepository
                ) as T
            }
            modelClass.isAssignableFrom(TransactionsViewModel::class.java) -> {
                TransactionsViewModel(
                    transactionRepository = appContainer.transactionRepository,
                    financeRepository = appContainer.financeRepository,
                    settingsRepository = appContainer.settingsRepository
                ) as T
            }
            modelClass.isAssignableFrom(SavingsViewModel::class.java) -> {
                SavingsViewModel(
                    savingsRepository = appContainer.savingsRepository,
                    settingsRepository = appContainer.settingsRepository
                ) as T
            }
            modelClass.isAssignableFrom(SavingsHistoryViewModel::class.java) -> {
                SavingsHistoryViewModel(
                    savingsRepository = appContainer.savingsRepository,
                    settingsRepository = appContainer.settingsRepository
                ) as T
            }
            modelClass.isAssignableFrom(BudgetsDashboardViewModel::class.java) -> {
                BudgetsDashboardViewModel(
                    budgetRepository = appContainer.budgetRepository,
                    settingsRepository = appContainer.settingsRepository
                ) as T
            }
            modelClass.isAssignableFrom(BudgetListViewModel::class.java) -> {
                BudgetListViewModel(
                    budgetRepository = appContainer.budgetRepository,
                    settingsRepository = appContainer.settingsRepository
                ) as T
            }
            modelClass.isAssignableFrom(BudgetSettingsViewModel::class.java) -> {
                BudgetSettingsViewModel(
                    budgetRepository = appContainer.budgetRepository,
                    settingsRepository = appContainer.settingsRepository,
                    notificationPreferencesSource = appContainer.notificationPreferencesStore
                ) as T
            }
            modelClass.isAssignableFrom(ReportsViewModel::class.java) -> {
                ReportsViewModel(
                    reportRepository = appContainer.reportRepository
                ) as T
            }
            modelClass.isAssignableFrom(ReportHistoryViewModel::class.java) -> {
                ReportHistoryViewModel(
                    reportRepository = appContainer.reportRepository,
                    scheduleManager = appContainer.reportScheduleManager
                ) as T
            }
            modelClass.isAssignableFrom(PocketMoneyDashboardViewModel::class.java) -> {
                PocketMoneyDashboardViewModel(
                    repository = appContainer.pocketMoneyRepository,
                    settingsRepository = appContainer.settingsRepository
                ) as T
            }
            modelClass.isAssignableFrom(PocketMoneyHistoryViewModel::class.java) -> {
                PocketMoneyHistoryViewModel(
                    repository = appContainer.pocketMoneyRepository,
                    settingsRepository = appContainer.settingsRepository
                ) as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(
                    settingsRepository = appContainer.settingsRepository,
                    biometricHelper = appContainer.biometricHelper,
                    savingsRepository = appContainer.savingsRepository,
                    pocketMoneyRepository = appContainer.pocketMoneyRepository,
                    recurringRepository = appContainer.recurringRepository,
                    notificationPreferencesSource = appContainer.notificationPreferencesStore,
                    notificationCenter = appContainer.notificationCenter,
                    budgetRepository = appContainer.budgetRepository
                ) as T
            }
            modelClass.isAssignableFrom(NotificationSettingsViewModel::class.java) -> {
                NotificationSettingsViewModel(
                    preferencesSource = appContainer.notificationPreferencesStore,
                    financialReminderRepository = appContainer.financialReminderRepository,
                    notificationCenter = appContainer.notificationCenter,
                    budgetRepository = appContainer.budgetRepository,
                    recurringRepository = appContainer.recurringRepository
                ) as T
            }
            modelClass.isAssignableFrom(FinancialRemindersViewModel::class.java) -> {
                FinancialRemindersViewModel(
                    repository = appContainer.financialReminderRepository,
                    preferencesSource = appContainer.notificationPreferencesStore
                ) as T
            }
            modelClass.isAssignableFrom(RecurringTransactionsViewModel::class.java) -> {
                RecurringTransactionsViewModel(
                    recurringRepository = appContainer.recurringRepository,
                    settingsRepository = appContainer.settingsRepository
                ) as T
            }
            modelClass.isAssignableFrom(BackupRestoreViewModel::class.java) -> {
                BackupRestoreViewModel(
                    repository = appContainer.backupRestoreRepository
                ) as T
            }
            modelClass.isAssignableFrom(SecurityViewModel::class.java) -> {
                SecurityViewModel(
                    securityRepository = appContainer.securityRepository,
                    biometricChecker = appContainer.biometricHelper
                ) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    fun financialRemindersFactory(initialReminderId: Long? = null): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(FinancialRemindersViewModel::class.java)) {
                    return FinancialRemindersViewModel(
                        repository = appContainer.financialReminderRepository,
                        preferencesSource = appContainer.notificationPreferencesStore,
                        initialReminderId = initialReminderId
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }

    fun pocketMoneyActionFactory(
        mode: PocketMoneyActionMode,
        initialSubWalletId: Long? = null
    ): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(PocketMoneyActionViewModel::class.java)) {
                    return PocketMoneyActionViewModel(
                        mode = mode,
                        initialSubWalletId = initialSubWalletId,
                        repository = appContainer.pocketMoneyRepository,
                        settingsRepository = appContainer.settingsRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }

    fun customReportBuilderFactory(configId: Long?): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(CustomReportBuilderViewModel::class.java)) {
                    return CustomReportBuilderViewModel(
                        initialConfigId = configId,
                        reportRepository = appContainer.reportRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }

    fun walletDetailsFactory(walletId: Long): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(WalletDetailsViewModel::class.java)) {
                    return WalletDetailsViewModel(
                        walletId = walletId,
                        financeRepository = appContainer.financeRepository,
                        settingsRepository = appContainer.settingsRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }

    fun walletEditorFactory(walletId: Long?): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(WalletEditorViewModel::class.java)) {
                    return WalletEditorViewModel(
                        editingWalletId = walletId,
                        financeRepository = appContainer.financeRepository,
                        settingsRepository = appContainer.settingsRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }

    fun transactionEditorFactory(
        transactionId: Long?,
        initialType: TransactionType = TransactionType.EXPENSE
    ): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AddEditTransactionViewModel::class.java)) {
                    return AddEditTransactionViewModel(
                        editingTransactionId = transactionId,
                        initialType = initialType,
                        transactionRepository = appContainer.transactionRepository,
                        financeRepository = appContainer.financeRepository,
                        settingsRepository = appContainer.settingsRepository,
                        savingsRepository = appContainer.savingsRepository,
                        budgetRepository = appContainer.budgetRepository,
                        pocketMoneyRepository = appContainer.pocketMoneyRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }

    fun savingsGoalEditorFactory(goalId: Long?): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(SavingsGoalEditorViewModel::class.java)) {
                    return SavingsGoalEditorViewModel(
                        editingGoalId = goalId,
                        savingsRepository = appContainer.savingsRepository,
                        settingsRepository = appContainer.settingsRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }

    fun savingsGoalDetailsFactory(goalId: Long): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(SavingsGoalDetailsViewModel::class.java)) {
                    return SavingsGoalDetailsViewModel(
                        goalId = goalId,
                        savingsRepository = appContainer.savingsRepository,
                        settingsRepository = appContainer.settingsRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }

    fun savingsTransferFactory(
        mode: SavingsTransferMode,
        goalId: Long? = null
    ): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(SavingsTransferViewModel::class.java)) {
                    return SavingsTransferViewModel(
                        mode = mode,
                        initialGoalId = goalId,
                        savingsRepository = appContainer.savingsRepository,
                        settingsRepository = appContainer.settingsRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }

    fun budgetDetailsFactory(budgetId: Long): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(BudgetDetailsViewModel::class.java)) {
                    return BudgetDetailsViewModel(
                        budgetId = budgetId,
                        budgetRepository = appContainer.budgetRepository,
                        settingsRepository = appContainer.settingsRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }

    fun budgetEditorFactory(
        budgetId: Long?,
        initialBudgetType: BudgetType = BudgetType.CATEGORY
    ): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AddEditBudgetViewModel::class.java)) {
                    return AddEditBudgetViewModel(
                        editingBudgetId = budgetId,
                        initialBudgetType = initialBudgetType,
                        budgetRepository = appContainer.budgetRepository,
                        settingsRepository = appContainer.settingsRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }

    fun recurringDashboardFactory(initialExecutionId: Long? = null): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(RecurringTransactionsViewModel::class.java)) {
                    return RecurringTransactionsViewModel(
                        recurringRepository = appContainer.recurringRepository,
                        settingsRepository = appContainer.settingsRepository,
                        initialExecutionId = initialExecutionId
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }

    fun recurringEditorFactory(
        recurringId: Long?,
        initialType: TransactionType = TransactionType.EXPENSE
    ): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AddEditRecurringViewModel::class.java)) {
                    return AddEditRecurringViewModel(
                        editingRecurringId = recurringId,
                        initialType = initialType,
                        recurringRepository = appContainer.recurringRepository,
                        settingsRepository = appContainer.settingsRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }

    fun categoriesFactory(initialTabIndex: Int = 0): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(CategoriesViewModel::class.java)) {
                    return CategoriesViewModel(
                        initialTabIndex = initialTabIndex,
                        repository = appContainer.categoryAndSourceRepository,
                        settingsRepository = appContainer.settingsRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
}
