package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.BudgetAlertLogEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.DashboardCardType
import com.hisabkitab.app.models.DashboardCustomizationSnapshot
import com.hisabkitab.app.models.DashboardLayoutConfig
import com.hisabkitab.app.models.DashboardLayoutDefaults
import com.hisabkitab.app.models.DashboardLayoutResult
import com.hisabkitab.app.models.FinancialReminderRecord
import com.hisabkitab.app.models.FinancialReminderStatus
import com.hisabkitab.app.models.FoundationOverview
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import com.hisabkitab.app.models.RecurringScheduleOverview
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.ReportComparisonMode
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsGoalStatus
import com.hisabkitab.app.models.TransactionWithWallet
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.repositories.BudgetDashboardData
import com.hisabkitab.app.repositories.BudgetRepository
import com.hisabkitab.app.repositories.DashboardCustomizationRepository
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.FinancialReminderRepository
import com.hisabkitab.app.repositories.PocketMoneyRepository
import com.hisabkitab.app.repositories.RecurringRepository
import com.hisabkitab.app.repositories.ReportRepository
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.utilities.BiometricCapabilityChecker
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.CategoryReportItem
import com.hisabkitab.app.utilities.CompleteReportBundle
import com.hisabkitab.app.utilities.FinancialHealthScoreResult
import com.hisabkitab.app.utilities.HealthScoreAvailability
import com.hisabkitab.app.utilities.IncomeSourceReportItem
import com.hisabkitab.app.utilities.MetricComparison
import com.hisabkitab.app.utilities.PocketMoneyDashboardSummary
import com.hisabkitab.app.utilities.ReportFilterState
import com.hisabkitab.app.utilities.SavingsOverviewSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeDashboardUiState(
    val currency: CurrencyOption = CurrencyOption.PKR,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val overview: FoundationOverview = FoundationOverview(),
    val wallets: List<WalletEntity> = emptyList(),
    val recentTransactions: List<TransactionWithWallet> = emptyList(),
    val biometricLockEnabled: Boolean = false,
    val biometricStatus: BiometricCapabilityStatus = BiometricCapabilityStatus.UNAVAILABLE,
    // Module 12 Dashboard Customization
    val customizationSnapshot: DashboardCustomizationSnapshot = DashboardLayoutDefaults.createDefaultSnapshot(),
    val activeLayout: DashboardLayoutConfig = DashboardLayoutDefaults.createDefaultLayout(),
    val language: ReportLanguage = ReportLanguage.ENGLISH,
    val isReorderMode: Boolean = false,
    val feedbackMessage: String? = null,
    // Monthly income/expense summaries & charts
    val monthlyIncomeRupees: Long = 0L,
    val monthlyExpenseRupees: Long = 0L,
    val monthlyIncomeComparison: MetricComparison? = null,
    val monthlyExpenseComparison: MetricComparison? = null,
    val spendingCategories: List<CategoryReportItem> = emptyList(),
    val incomeSources: List<IncomeSourceReportItem> = emptyList(),
    val incomeCategories: List<CategoryReportItem> = emptyList(),
    val selectedSpendingCategoryName: String? = null,
    val selectedIncomeSourceName: String? = null,
    val financialHealthScore: FinancialHealthScoreResult? = null,
    // Savings & Pocket Money
    val savingsOverview: SavingsOverviewSummary = SavingsOverviewSummary(),
    val activeSavingsGoals: List<SavingsGoalEntity> = emptyList(),
    val pocketMoneySummary: PocketMoneyDashboardSummary = PocketMoneyDashboardSummary(),
    val activePocketMoneySubWallets: List<PocketMoneySubWalletEntity> = emptyList(),
    // Budgets & Alerts
    val budgetDashboardData: BudgetDashboardData = BudgetDashboardData(),
    val unreadBudgetAlerts: List<BudgetAlertLogEntity> = emptyList(),
    // Recurring & Financial Reminders
    val activeRecurringSchedules: List<RecurringScheduleOverview> = emptyList(),
    val upcomingReminders: List<FinancialReminderRecord> = emptyList()
)

private data class HomeCoreInputs(
    val overview: FoundationOverview,
    val wallets: List<WalletEntity>,
    val recentTx: List<TransactionWithWallet>,
    val currency: CurrencyOption,
    val themePreference: ThemePreference,
    val biometricLockEnabled: Boolean
)

private data class HomeModulesInputs(
    val budgetData: BudgetDashboardData,
    val savingsOverview: SavingsOverviewSummary,
    val goals: List<SavingsGoalEntity>,
    val pocketMoneySummary: PocketMoneyDashboardSummary,
    val subWallets: List<PocketMoneySubWalletEntity>,
    val recurringOverviews: List<RecurringScheduleOverview>,
    val reminders: List<FinancialReminderRecord>
)

private data class HomeUiInteractionState(
    val isReorderMode: Boolean = false,
    val selectedSpendingCategory: String? = null,
    val selectedIncomeSource: String? = null,
    val feedbackMessage: String? = null
)

class HomeViewModel(
    financeRepository: FinanceRepository,
    transactionRepository: TransactionRepository,
    settingsRepository: SettingsRepository,
    private val biometricHelper: BiometricCapabilityChecker,
    budgetRepository: BudgetRepository? = null,
    savingsRepository: SavingsRepository? = null,
    pocketMoneyRepository: PocketMoneyRepository? = null,
    recurringRepository: RecurringRepository? = null,
    financialReminderRepository: FinancialReminderRepository? = null,
    reportRepository: ReportRepository? = null,
    private val dashboardCustomizationRepository: DashboardCustomizationRepository? = null
) : ViewModel() {

    private val _isReorderMode = MutableStateFlow(false)
    private val _selectedSpendingCategory = MutableStateFlow<String?>(null)
    private val _selectedIncomeSource = MutableStateFlow<String?>(null)
    private val _feedbackMessage = MutableStateFlow<String?>(null)

    private val layoutFlow = dashboardCustomizationRepository?.snapshot
        ?: flowOf(DashboardLayoutDefaults.createDefaultSnapshot())

    private val reportFilterFlow = layoutFlow
        .map { it.preferredLanguage }
        .distinctUntilChanged()
        .map { lang ->
            ReportFilterState(
                periodType = ReportPeriodType.MONTHLY,
                comparisonMode = ReportComparisonMode.PREVIOUS_PERIOD,
                reportLanguage = lang
            )
        }

    private val reportBundleFlow = (
        reportRepository?.observeReportBundle(reportFilterFlow)
            ?: flowOf<CompleteReportBundle?>(null)
        ).flowOn(Dispatchers.Default)

    private val coreFlow = combine(
        financeRepository.foundationOverview,
        financeRepository.wallets,
        transactionRepository.observeRecentTransactionsWithWallets(limit = 5),
        settingsRepository.userPreferences
    ) { overview, wallets, recentTx, prefs ->
        HomeCoreInputs(
            overview = overview,
            wallets = wallets,
            recentTx = recentTx,
            currency = CurrencyOption.fromCode(prefs.currencyCode),
            themePreference = prefs.themePreference,
            biometricLockEnabled = prefs.biometricLockEnabled
        )
    }

    private val modulesFlow = combine(
        budgetRepository?.dashboardData ?: flowOf(BudgetDashboardData()),
        savingsRepository?.overviewSummary ?: flowOf(SavingsOverviewSummary()),
        savingsRepository?.goals ?: financeRepository.savingsGoals,
        pocketMoneyRepository?.dashboardSummary ?: flowOf(PocketMoneyDashboardSummary()),
        pocketMoneyRepository?.activeSubWallets ?: flowOf(emptyList())
    ) { budgetData, savOverview, goals, pmSummary, subWallets ->
        HomeModulesPartial(
            budgetData = budgetData,
            savingsOverview = savOverview,
            goals = goals,
            pocketMoneySummary = pmSummary,
            subWallets = subWallets
        )
    }.combine(
        combine(
            recurringRepository?.scheduleOverviews ?: flowOf(emptyList()),
            financialReminderRepository?.reminders ?: flowOf(emptyList())
        ) { rec, rem -> rec to rem }
    ) { partial, (rec, rem) ->
        HomeModulesInputs(
            budgetData = partial.budgetData,
            savingsOverview = partial.savingsOverview,
            goals = partial.goals,
            pocketMoneySummary = partial.pocketMoneySummary,
            subWallets = partial.subWallets,
            recurringOverviews = rec,
            reminders = rem
        )
    }

    private val interactionFlow = combine(
        _isReorderMode,
        _selectedSpendingCategory,
        _selectedIncomeSource,
        _feedbackMessage
    ) { reorder, selSpending, selIncome, feedback ->
        HomeUiInteractionState(
            isReorderMode = reorder,
            selectedSpendingCategory = selSpending,
            selectedIncomeSource = selIncome,
            feedbackMessage = feedback
        )
    }

    val uiState: StateFlow<HomeDashboardUiState> = combine(
        coreFlow,
        modulesFlow,
        reportBundleFlow,
        layoutFlow,
        interactionFlow
    ) { core, modules, bundle, customization, interaction ->
        val activeGoals = modules.goals.filter { it.status == SavingsGoalStatus.ACTIVE }
        val activeRecurring = modules.recurringOverviews
            .filter { it.schedule.status == RecurringStatus.ACTIVE }
            .sortedBy { it.schedule.nextDueDateMillis ?: Long.MAX_VALUE }
        val upcomingReminders = modules.reminders
            .filter {
                it.status == FinancialReminderStatus.PENDING ||
                    it.status == FinancialReminderStatus.SNOOZED
            }
            .sortedBy { it.effectiveTriggerAtMillis() ?: Long.MAX_VALUE }

        val defaultHealthScore = bundle?.financialHealth?.scoreResult ?: FinancialHealthScoreResult(
            score = null,
            availability = HealthScoreAvailability.INSUFFICIENT_DATA,
            dataAvailabilityPercent = 0,
            missingDimensions = emptyList(),
            pillarScores = emptyList(),
            methodologySteps = emptyList(),
            strengths = emptyList(),
            attentionAreas = emptyList(),
            suggestions = emptyList(),
            disclaimer = ""
        )

        val unreadAlerts = modules.budgetData.recentAlerts.filter { !it.isRead }

        HomeDashboardUiState(
            currency = core.currency,
            themePreference = core.themePreference,
            overview = core.overview,
            wallets = core.wallets,
            recentTransactions = core.recentTx,
            biometricLockEnabled = core.biometricLockEnabled,
            biometricStatus = biometricHelper.checkCapability(),
            customizationSnapshot = customization,
            activeLayout = customization.activeLayout,
            language = customization.preferredLanguage,
            isReorderMode = interaction.isReorderMode,
            feedbackMessage = interaction.feedbackMessage,
            monthlyIncomeRupees = bundle?.incomeReport?.totalIncomeRupees ?: core.overview.totalIncomeRupees,
            monthlyExpenseRupees = bundle?.expenseReport?.totalExpenseRupees ?: core.overview.totalExpenseRupees,
            monthlyIncomeComparison = bundle?.incomeReport?.comparison,
            monthlyExpenseComparison = bundle?.expenseReport?.comparison,
            spendingCategories = bundle?.expenseReport?.byCategory.orEmpty(),
            incomeSources = bundle?.incomeReport?.byIncomeSource.orEmpty(),
            incomeCategories = bundle?.incomeReport?.byCategory.orEmpty(),
            selectedSpendingCategoryName = interaction.selectedSpendingCategory,
            selectedIncomeSourceName = interaction.selectedIncomeSource,
            financialHealthScore = defaultHealthScore,
            savingsOverview = modules.savingsOverview,
            activeSavingsGoals = activeGoals,
            pocketMoneySummary = modules.pocketMoneySummary,
            activePocketMoneySubWallets = modules.subWallets,
            budgetDashboardData = modules.budgetData,
            unreadBudgetAlerts = unreadAlerts,
            activeRecurringSchedules = activeRecurring,
            upcomingReminders = upcomingReminders
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeDashboardUiState(
            biometricStatus = biometricHelper.checkCapability()
        )
    )

    fun switchActiveLayout(layoutId: String) {
        val repo = dashboardCustomizationRepository ?: return
        viewModelScope.launch {
            when (val res = repo.switchActiveLayout(layoutId)) {
                is DashboardLayoutResult.Success -> _feedbackMessage.value = null
                is DashboardLayoutResult.ValidationError -> _feedbackMessage.value = res.message
                DashboardLayoutResult.NotFound -> Unit
            }
        }
    }

    fun toggleLanguage() {
        val repo = dashboardCustomizationRepository ?: return
        viewModelScope.launch {
            repo.toggleLanguage()
        }
    }

    fun setLanguage(language: ReportLanguage) {
        val repo = dashboardCustomizationRepository ?: return
        viewModelScope.launch {
            repo.setLanguage(language)
        }
    }

    fun toggleReorderMode() {
        _isReorderMode.value = !_isReorderMode.value
    }

    fun setReorderMode(enabled: Boolean) {
        _isReorderMode.value = enabled
    }

    fun reorderVisibleCards(reorderedVisibleCards: List<DashboardCardType>) {
        val repo = dashboardCustomizationRepository ?: return
        val activeId = uiState.value.activeLayout.id
        viewModelScope.launch {
            repo.reorderVisibleCardsOnHome(activeId, reorderedVisibleCards)
        }
    }

    fun moveVisibleCardByOffset(card: DashboardCardType, delta: Int) {
        val visible = uiState.value.activeLayout.visibleCardsInOrder.toMutableList()
        val index = visible.indexOf(card)
        if (index < 0) return
        val targetIndex = (index + delta).coerceIn(0, visible.lastIndex)
        if (targetIndex == index) return
        val moved = visible.removeAt(index)
        visible.add(targetIndex, moved)
        reorderVisibleCards(visible)
    }

    fun hideCard(card: DashboardCardType) {
        val repo = dashboardCustomizationRepository ?: return
        val activeId = uiState.value.activeLayout.id
        viewModelScope.launch {
            when (val res = repo.setCardVisibility(activeId, card, visible = false)) {
                is DashboardLayoutResult.ValidationError -> _feedbackMessage.value = res.message
                is DashboardLayoutResult.Success -> _feedbackMessage.value = null
                DashboardLayoutResult.NotFound -> Unit
            }
        }
    }

    fun selectSpendingCategory(categoryName: String?) {
        _selectedSpendingCategory.value = if (_selectedSpendingCategory.value == categoryName) {
            null
        } else {
            categoryName
        }
    }

    fun selectIncomeSource(sourceName: String?) {
        _selectedIncomeSource.value = if (_selectedIncomeSource.value == sourceName) {
            null
        } else {
            sourceName
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private data class HomeModulesPartial(
        val budgetData: BudgetDashboardData,
        val savingsOverview: SavingsOverviewSummary,
        val goals: List<SavingsGoalEntity>,
        val pocketMoneySummary: PocketMoneyDashboardSummary,
        val subWallets: List<PocketMoneySubWalletEntity>
    )
}
