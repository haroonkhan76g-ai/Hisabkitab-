package com.hisabkitab.app.utilities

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
import com.hisabkitab.app.models.SavingsActivityType
import com.hisabkitab.app.models.SavingsGoalStatus
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletType
import java.text.NumberFormat
import java.util.Locale

data class ReportLocalizedLabels(
    val language: ReportLanguage,
    val appTitle: String,
    val reportsDashboardTitle: String,
    val analyticsSubtitle: String,
    val periodLabel: String,
    val compareLabel: String,
    val reportLanguageLabel: String,
    val customBuilderLabel: String,
    val reportHistoryLabel: String,
    val exportPdfLabel: String,
    val exportExcelLabel: String,
    val shareLabel: String,
    val previewLabel: String,
    val saveCopyLabel: String,
    val totalIncome: String,
    val totalExpenses: String,
    val netCashflow: String,
    val totalSavings: String,
    val availableBalance: String,
    val totalNetBalance: String,
    val pocketMoneyBalance: String,
    val savingsRate: String,
    val expenseToIncomeRatio: String,
    val budgetLimit: String,
    val budgetSpent: String,
    val budgetRemaining: String,
    val activeBudgets: String,
    val exceededBudgets: String,
    val approachingBudgets: String,
    val incomeVsExpensesSection: String,
    val savingsGrowthSection: String,
    val budgetPerformanceSection: String,
    val walletBalancesSection: String,
    val pocketMoneySection: String,
    val financialHealthSection: String,
    val annualSummarySection: String,
    val financialHealthScoreTitle: String,
    val provisionalBadge: String,
    val insufficientDataBadge: String,
    val fullScoreBadge: String,
    val dataAvailabilityLabel: String,
    val notCreditScoreDisclaimer: String,
    val scoringMethodologyTitle: String,
    val strengthsTitle: String,
    val attentionAreasTitle: String,
    val suggestionsTitle: String,
    val highestIncomeSources: String,
    val highestSpendingCategories: String,
    val transactionDetails: String,
    val contributionsHistory: String,
    val withdrawalsHistory: String,
    val walletTransfersHistory: String,
    val allocationHistory: String,
    val internalTransfers: String,
    val returnedUnused: String,
    val rolloverAnalysis: String,
    val bestMonthLabel: String,
    val worstMonthLabel: String,
    val yearOverYearLabel: String,
    val categoryHeader: String,
    val walletHeader: String,
    val dateHeader: String,
    val amountHeader: String,
    val descriptionHeader: String,
    val typeHeader: String,
    val statusHeader: String,
    val pageWord: String,
    val ofWord: String,
    val generatedOnLabel: String,
    val preparedForLabel: String,
    val noRecordsMessage: String,
    val viewDetailedReport: String,
    val filtersLabel: String,
    val allWallets: String,
    val allCategories: String,
    val allIncomeSources: String,
    val incomeSourceHeader: String,
    val incomeBySourceSection: String,
    val incomeByCategorySection: String,
    val unspecifiedSourceLabel: String,
    val clearFilters: String,
    val previousPeriodChange: String,
    // Action / navigation / dialog labels
    val backAction: String,
    val closeAction: String,
    val applyAction: String,
    val cancelAction: String,
    val changeAction: String,
    val deleteAction: String,
    val removeAction: String,
    val previousPeriodAction: String,
    val nextPeriodAction: String,
    val closePreviewDescription: String,
    val saveCopySuccess: String,
    val saveCopyFailed: String,
    val shareUnavailable: String,
    val missingSignalsPrefix: String,
    // Excel column & sheet headers
    val metricHeader: String,
    val deltaHeader: String,
    val countHeader: String,
    val shareHeader: String,
    val budgetHeader: String,
    val baseHeader: String,
    val carryForwardHeader: String,
    val goalHeader: String,
    val targetHeader: String,
    val savedHeader: String,
    val remainingHeader: String,
    val progressHeader: String,
    val periodAddedHeader: String,
    val periodWithdrawnHeader: String,
    val openingHeader: String,
    val balanceHeader: String,
    val pillarHeader: String,
    val scoreHeader: String,
    val maxHeader: String,
    val monthHeader: String,
    // Builder & History labels
    val savedTemplatesTitle: String,
    val brandingTemplateTitle: String,
    val templateNameLabel: String,
    val statementTitleLabel: String,
    val personalNameLabel: String,
    val includePersonalDetailsLabel: String,
    val addCustomLogoLabel: String,
    val changeLogoLabel: String,
    val formatAndLanguageTitle: String,
    val includedSectionsTitle: String,
    val optionalFiltersLabel: String,
    val saveTemplateButton: String,
    val generateButton: String,
    val automaticSummariesTitle: String,
    val dailySummaryLabel: String,
    val weeklySummaryLabel: String,
    val monthlySummaryLabel: String,
    val yearlySummaryLabel: String,
    val dayWord: String,
    val autoExportFormatLabel: String,
    val summaryOnlyLabel: String,
    val retentionPolicyTitle: String,
    val generatedReportsWord: String,
    val noGeneratedReportsTitle: String,
    val noGeneratedReportsBody: String,
    val removeHistoryDialogTitle: String,
    val autoBadgeWord: String
) {
    fun sectionTitle(section: ReportSection): String = when (language) {
        ReportLanguage.ENGLISH -> section.label
        ReportLanguage.URDU -> when (section) {
            ReportSection.OVERVIEW -> "مجموعی جائزہ"
            ReportSection.INCOME -> "آمدنی کی رپورٹس"
            ReportSection.EXPENSES -> "اخراجات کی رپورٹس"
            ReportSection.SAVINGS -> "بچت کی رپورٹس"
            ReportSection.BUDGETS -> "بجٹ کی رپورٹس"
            ReportSection.WALLETS -> "والٹس کی رپورٹس"
            ReportSection.POCKET_MONEY -> "پاکٹ منی تجزیات"
            ReportSection.FINANCIAL_HEALTH -> "مالی صحت اور اسکور"
            ReportSection.ANNUAL_SUMMARY -> "سالانہ مالی خلاصہ"
        }
    }

    fun periodTypeTitle(type: ReportPeriodType): String = when (language) {
        ReportLanguage.ENGLISH -> type.label
        ReportLanguage.URDU -> when (type) {
            ReportPeriodType.DAILY -> "روزانہ"
            ReportPeriodType.WEEKLY -> "ہفتہ وار"
            ReportPeriodType.MONTHLY -> "ماہانہ"
            ReportPeriodType.YEARLY -> "سالانہ"
            ReportPeriodType.CUSTOM_RANGE -> "مخصوص مدت"
        }
    }

    fun comparisonModeTitle(mode: ReportComparisonMode): String = when (language) {
        ReportLanguage.ENGLISH -> mode.label
        ReportLanguage.URDU -> when (mode) {
            ReportComparisonMode.NONE -> "موازنہ نہیں"
            ReportComparisonMode.PREVIOUS_PERIOD -> "پچھلی مدت سے موازنہ"
            ReportComparisonMode.CUSTOM_RANGE -> "مخصوص موازنہ"
        }
    }

    fun formatLabel(format: ReportExportFormat): String = when (language) {
        ReportLanguage.ENGLISH -> format.label
        ReportLanguage.URDU -> when (format) {
            ReportExportFormat.PDF -> "پی ڈی ایف بیان"
            ReportExportFormat.EXCEL -> "ایکسل ورک بک"
        }
    }

    fun retentionLabel(policy: ReportRetentionPolicy): String = when (language) {
        ReportLanguage.ENGLISH -> policy.label
        ReportLanguage.URDU -> when (policy) {
            ReportRetentionPolicy.THREE_MONTHS -> "3 ماہ"
            ReportRetentionPolicy.SIX_MONTHS -> "6 ماہ"
            ReportRetentionPolicy.ONE_YEAR -> "1 سال"
            ReportRetentionPolicy.KEEP_FOREVER -> "ہمیشہ محفوظ رکھیں"
        }
    }

    fun scheduleLabel(freq: ReportScheduleFrequency): String = when (language) {
        ReportLanguage.ENGLISH -> freq.label
        ReportLanguage.URDU -> when (freq) {
            ReportScheduleFrequency.MANUAL -> "دستی"
            ReportScheduleFrequency.DAILY -> "روزانہ"
            ReportScheduleFrequency.WEEKLY -> "ہفتہ وار"
            ReportScheduleFrequency.MONTHLY -> "ماہانہ"
            ReportScheduleFrequency.YEARLY -> "سالانہ"
        }
    }

    fun walletTypeLabel(type: WalletType): String = when (language) {
        ReportLanguage.ENGLISH -> type.displayName
        ReportLanguage.URDU -> when (type) {
            WalletType.CASH_IN_HAND -> "نقد رقم"
            WalletType.BANK_ACCOUNT -> "بینک اکاؤنٹ"
            WalletType.JAZZCASH -> "جاز کیش"
            WalletType.EASYPAISA -> "ایزی پیسہ"
            WalletType.SAVINGS_WALLET -> "بچت والٹ"
            WalletType.CUSTOM_WALLET -> "مخصوص والٹ"
        }
    }

    fun budgetTypeLabel(type: BudgetType): String = when (language) {
        ReportLanguage.ENGLISH -> type.label
        ReportLanguage.URDU -> when (type) {
            BudgetType.OVERALL -> "مجموعی بجٹ"
            BudgetType.CATEGORY -> "زمرہ جاتی بجٹ"
            BudgetType.CUSTOM -> "مخصوص بجٹ"
        }
    }

    fun budgetStatusLabel(status: BudgetStatus): String = when (language) {
        ReportLanguage.ENGLISH -> status.label
        ReportLanguage.URDU -> when (status) {
            BudgetStatus.ACTIVE -> "فعال"
            BudgetStatus.PAUSED -> "موقوف"
            BudgetStatus.COMPLETED -> "مکمل"
        }
    }

    fun savingsGoalStatusLabel(status: SavingsGoalStatus): String = when (language) {
        ReportLanguage.ENGLISH -> status.label
        ReportLanguage.URDU -> when (status) {
            SavingsGoalStatus.ACTIVE -> "فعال"
            SavingsGoalStatus.PAUSED -> "موقوف"
            SavingsGoalStatus.COMPLETED -> "مکمل"
        }
    }

    fun savingsActivityLabel(type: SavingsActivityType): String = when (language) {
        ReportLanguage.ENGLISH -> type.label
        ReportLanguage.URDU -> when (type) {
            SavingsActivityType.MANUAL_CONTRIBUTION -> "دستی جمع"
            SavingsActivityType.AUTO_ALLOCATION -> "خودکار بچت"
            SavingsActivityType.WITHDRAWAL -> "رقم نکلوانا"
            SavingsActivityType.GOAL_ALLOCATION -> "ہدف میں منتقلی"
            SavingsActivityType.GOAL_RELEASE -> "ہدف سے واپسی"
            SavingsActivityType.ALLOCATION_REVERSAL -> "بچت واپسی"
        }
    }

    fun pocketMoneyKindLabel(kind: PocketMoneyEventKind): String = when (language) {
        ReportLanguage.ENGLISH -> kind.label
        ReportLanguage.URDU -> when (kind) {
            PocketMoneyEventKind.ALLOCATION -> "الاٹمنٹ"
            PocketMoneyEventKind.SPENDING -> "خرچ"
            PocketMoneyEventKind.INTERNAL_TRANSFER -> "اندرونی منتقلی"
            PocketMoneyEventKind.RETURN_UNUSED -> "واپس شدہ رقم"
        }
    }

    fun transactionTypeLabel(type: TransactionType): String = when (language) {
        ReportLanguage.ENGLISH -> type.name
        ReportLanguage.URDU -> when (type) {
            TransactionType.INCOME -> "آمدنی"
            TransactionType.EXPENSE -> "اخراجات"
            TransactionType.SAVINGS_CONTRIBUTION -> "بچت منتقلی"
            TransactionType.POCKET_MONEY -> "پاکٹ منی"
        }
    }

    fun removeHistoryDialogBody(title: String): String = when (language) {
        ReportLanguage.ENGLISH ->
            "\"$title\" and its exported file will be deleted. Your financial transactions, budgets, wallets, and savings remain untouched."
        ReportLanguage.URDU ->
            "\"$title\" اور اس کی برآمد شدہ فائل حذف ہو جائے گی۔ آپ کے لین دین، بجٹ، والٹس اور بچت محفوظ رہیں گے۔"
    }

    // Financial Health Score Localized Strings
    fun healthPillarTitle(key: String): String = when (language) {
        ReportLanguage.ENGLISH -> when (key) {
            "savings" -> "Savings Performance"
            "spending" -> "Spending Control"
            "budgets" -> "Budget Management"
            "balance" -> "Income & Expense Balance"
            else -> key
        }
        ReportLanguage.URDU -> when (key) {
            "savings" -> "بچت کی کارکردگی"
            "spending" -> "اخراجات پر قابو"
            "budgets" -> "بجٹ کا انتظام"
            "balance" -> "آمدنی اور اخراجات کا توازن"
            else -> key
        }
    }

    fun healthMethodologySteps(): List<String> = when (language) {
        ReportLanguage.ENGLISH -> listOf(
            "Savings Performance (25 pts): Measures net savings rate and reserve progress.",
            "Spending Control (25 pts): Evaluates expense discipline relative to income and category concentration.",
            "Budget Management (25 pts): Tracks adherence to active budgets without overspending.",
            "Income & Expense Balance (25 pts): Evaluates monthly cashflow surplus and expense-to-income ratio."
        )
        ReportLanguage.URDU -> listOf(
            "بچت کی کارکردگی (25 نمبر): خالص بچت کی شرح اور محفوظ رقم کی پیش رفت جانچتا ہے۔",
            "اخراجات پر قابو (25 نمبر): آمدنی کے مقابلے میں اخراجات کے نظم و ضبط کا جائزہ لیتا ہے۔",
            "بجٹ کا انتظام (25 نمبر): فعال بجٹس کی پابندی اور حد سے بچاؤ کو دیکھتا ہے۔",
            "آمدنی اور اخراجات کا توازن (25 نمبر): نقد بہاؤ کی بچت اور آمدنی و اخراجات کے تناسب کا تجزیہ کرتا ہے۔"
        )
    }

    fun missingDimensionIncome(): String =
        if (language == ReportLanguage.URDU) "آمدنی کے لین دین" else "Income transactions"

    fun missingDimensionExpenses(): String =
        if (language == ReportLanguage.URDU) "اخراجات کے لین دین" else "Expense transactions"

    fun missingDimensionBudgets(): String =
        if (language == ReportLanguage.URDU) "فعال بجٹس" else "Active budgets"

    fun missingDimensionSavings(): String =
        if (language == ReportLanguage.URDU) "بچت والٹ بیلنس یا اہداف" else "Savings wallet balance, goals, or deposits"

    fun missingDimensionTrendCount(): String =
        if (language == ReportLanguage.URDU) "کم از کم 3 آمدنی یا اخراجات کے ریکارڈ" else "At least 3 income/expense records for reliable trend analysis"

    fun healthAttentionNoRecords(): String =
        if (language == ReportLanguage.URDU) "مالی صحت جانچنے کے لیے ابھی کوئی مقامی مالی ریکارڈ موجود نہیں ہے۔"
        else "No local financial records are available yet to evaluate financial health."

    fun healthSuggestionStartRecording(): List<String> = when (language) {
        ReportLanguage.ENGLISH -> listOf(
            "Record your income and daily expenses in Wallets & Transactions.",
            "Set at least one monthly budget and a savings reserve target."
        )
        ReportLanguage.URDU -> listOf(
            "والٹس اور لین دین میں اپنی آمدنی اور روزانہ کے اخراجات درج کریں۔",
            "کم از کم ایک ماہانہ بجٹ اور بچت کا ہدف مقرر کریں۔"
        )
    }

    fun healthAttentionNoCashflow(): String =
        if (language == ReportLanguage.URDU) "اس مدت کے لیے آمدنی اور اخراجات کا ریکارڈ موجود نہیں، اس لیے نقد توازن اسکور نہیں کیا جا سکتا۔"
        else "Income and expense records are missing for this period, so cashflow balance cannot be scored fairly yet."

    fun healthSuggestionAddPrimary(): String =
        if (language == ReportLanguage.URDU) "مالی صحت اسکور دیکھنے کے لیے آمدنی اور باقاعدہ اخراجات شامل کریں۔"
        else "Add your primary income and regular expenses to unlock your Financial Health Score."

    fun healthStrengthSurplus(formattedSurplus: String, ratePercent: Int): String = when (language) {
        ReportLanguage.ENGLISH -> "Positive cashflow surplus of $formattedSurplus ($ratePercent% net retention)."
        ReportLanguage.URDU -> "$formattedSurplus کا مثبت نقد بہاؤ ($ratePercent% خالص بچت)۔"
    }

    fun healthAttentionOverspend(formattedOverspend: String): String = when (language) {
        ReportLanguage.ENGLISH -> "Expenses exceeded income by $formattedOverspend in this period."
        ReportLanguage.URDU -> "اس مدت میں اخراجات آمدنی سے $formattedOverspend زیادہ رہے۔"
    }

    fun healthSuggestionTrimSpending(): String = when (language) {
        ReportLanguage.ENGLISH -> "Review your highest spending categories and trim non-essential outflows."
        ReportLanguage.URDU -> "سب سے زیادہ اخراجات والی اقسام کا جائزہ لیں اور غیر ضروری خرچ کم کریں۔"
    }

    fun healthStrengthSavingsReserve(formattedSavings: String): String = when (language) {
        ReportLanguage.ENGLISH -> "Maintained $formattedSavings in dedicated Savings reserves."
        ReportLanguage.URDU -> "بچت فنڈ میں $formattedSavings محفوظ رکھے گئے ہیں۔"
    }

    fun healthSuggestionAutoSavings(): String = when (language) {
        ReportLanguage.ENGLISH -> "Consider enabling or increasing automatic income-to-savings allocations."
        ReportLanguage.URDU -> "آمدنی سے خودکار بچت کی شرح بڑھانے یا فعال کرنے پر غور کریں۔"
    }

    fun healthAttentionNoSavings(): String = when (language) {
        ReportLanguage.ENGLISH -> "No dedicated savings reserve or active savings goal balance recorded yet."
        ReportLanguage.URDU -> "ابھی کوئی بچت بیلنس یا فعال بچت ہدف درج نہیں ہے۔"
    }

    fun healthSuggestionCreateGoal(): String = when (language) {
        ReportLanguage.ENGLISH -> "Create an emergency fund goal and transfer a small fixed percentage from income."
        ReportLanguage.URDU -> "ہنگامی بچت کا ہدف بنائیں اور آمدنی کا ایک چھوٹا حصہ اس میں منتقل کریں۔"
    }

    fun healthStrengthBudgetsHealthy(count: Int): String = when (language) {
        ReportLanguage.ENGLISH -> "All $count active budgets are safely within limits."
        ReportLanguage.URDU -> "تمام $count فعال بجٹس محفوظ حد کے اندر ہیں۔"
    }

    fun healthAttentionExceededBudgets(count: Int): String = when (language) {
        ReportLanguage.ENGLISH -> "$count active budget(s) exceeded their spending limit."
        ReportLanguage.URDU -> "$count فعال بجٹ اپنی حد سے تجاوز کر چکے ہیں۔"
    }

    fun healthSuggestionAdjustBudgets(): String = when (language) {
        ReportLanguage.ENGLISH -> "Reallocate or adjust limits for exceeded budgets to regain monthly control."
        ReportLanguage.URDU -> "حد سے بڑھے ہوئے بجٹس کی حد ایڈجسٹ کریں یا اخراجات پر قابو پائیں۔"
    }

    fun healthAttentionApproachingBudgets(count: Int): String = when (language) {
        ReportLanguage.ENGLISH -> "$count budget(s) are approaching their upper threshold."
        ReportLanguage.URDU -> "$count بجٹ اپنی بالائی حد کے قریب پہنچ رہے ہیں۔"
    }

    fun healthAttentionNoBudgets(): String = when (language) {
        ReportLanguage.ENGLISH -> "No active budgets configured to guard category spending."
        ReportLanguage.URDU -> "اخراجات کی نگرانی کے لیے کوئی فعال بجٹ مقرر نہیں ہے۔"
    }

    fun healthSuggestionCreateBudget(): String = when (language) {
        ReportLanguage.ENGLISH -> "Create an Overall or Category budget for top recurring expenses."
        ReportLanguage.URDU -> "اہم اخراجات کے لیے مجموعی یا زمرہ جاتی بجٹ بنائیں۔"
    }

    fun healthProvisionalMissingSuggestion(missingJoined: String): String = when (language) {
        ReportLanguage.ENGLISH -> "Missing records ($missingJoined) keep this score provisional."
        ReportLanguage.URDU -> "نامکمل ڈیٹا ($missingJoined) کی وجہ سے یہ اسکور عارضی ہے۔"
    }

    fun pillarSavingsNoData(): String =
        if (language == ReportLanguage.URDU) "ابھی بچت یا آمدنی کا ڈیٹا موجود نہیں۔" else "No savings or income data yet."

    fun pillarSavingsReserveSummary(formattedReserve: String): String = when (language) {
        ReportLanguage.ENGLISH -> "Reserve: $formattedReserve"
        ReportLanguage.URDU -> "محفوظ رقم: $formattedReserve"
    }

    fun pillarSavingsRetentionSummary(): String =
        if (language == ReportLanguage.URDU) "خالص آمدنی کی بچت پر مبنی" else "Based on net income retention"

    fun pillarSpendingNoData(): String =
        if (language == ReportLanguage.URDU) "اس مدت میں اخراجات کا کوئی ریکارڈ نہیں۔" else "No expense records for this period."

    fun pillarSpendingRatioSummary(ratioPercent: Int): String = when (language) {
        ReportLanguage.ENGLISH -> "Expense-to-income ratio: $ratioPercent%"
        ReportLanguage.URDU -> "آمدنی کے مقابلے میں خرچ: $ratioPercent%"
    }

    fun pillarSpendingCountSummary(count: Int): String = when (language) {
        ReportLanguage.ENGLISH -> "$count expense record(s) analyzed"
        ReportLanguage.URDU -> "$count اخراجات کے ریکارڈ کا تجزیہ"
    }

    fun pillarBudgetsNoData(): String =
        if (language == ReportLanguage.URDU) "کوئی فعال بجٹ مقرر نہیں۔" else "No active budgets configured."

    fun pillarBudgetsSummary(healthy: Int, total: Int): String = when (language) {
        ReportLanguage.ENGLISH -> "$healthy/$total active budgets well within limits"
        ReportLanguage.URDU -> "$healthy/$total فعال بجٹس محفوظ حد میں"
    }

    fun pillarBalanceMissingIncome(): String =
        if (language == ReportLanguage.URDU) "آمدنی کے ریکارڈ درکار ہیں" else "Needs period income records"

    fun pillarBalanceMissingExpenses(): String =
        if (language == ReportLanguage.URDU) "اخراجات کے ریکارڈ درکار ہیں" else "Needs period expense records"

    fun pillarBalanceSummary(formattedNet: String): String = when (language) {
        ReportLanguage.ENGLISH -> "Net cashflow: $formattedNet"
        ReportLanguage.URDU -> "خالص نقد بہاؤ: $formattedNet"
    }
}

object ReportStrings {

    private val englishLabels = ReportLocalizedLabels(
        language = ReportLanguage.ENGLISH,
        appTitle = "HisabKitab",
        reportsDashboardTitle = "Reports & Analytics",
        analyticsSubtitle = "Offline financial insights from local ledger records",
        periodLabel = "Period",
        compareLabel = "Compare",
        reportLanguageLabel = "Report Language",
        customBuilderLabel = "Custom Report Builder",
        reportHistoryLabel = "Report History",
        exportPdfLabel = "Export PDF",
        exportExcelLabel = "Export Excel",
        shareLabel = "Share",
        previewLabel = "Preview",
        saveCopyLabel = "Save Copy",
        totalIncome = "Total Income",
        totalExpenses = "Total Expenses",
        netCashflow = "Net Cashflow",
        totalSavings = "Total Savings",
        availableBalance = "Available Balance",
        totalNetBalance = "Total Net Balance",
        pocketMoneyBalance = "Pocket Money",
        savingsRate = "Savings Rate",
        expenseToIncomeRatio = "Expense Ratio",
        budgetLimit = "Budget Limit",
        budgetSpent = "Budget Spent",
        budgetRemaining = "Remaining Budget",
        activeBudgets = "Active Budgets",
        exceededBudgets = "Exceeded",
        approachingBudgets = "Approaching",
        incomeVsExpensesSection = "Income vs Expenses",
        savingsGrowthSection = "Savings Growth",
        budgetPerformanceSection = "Budget Performance",
        walletBalancesSection = "Wallet Balances",
        pocketMoneySection = "Pocket Money Analytics",
        financialHealthSection = "Financial Health Summary",
        annualSummarySection = "Annual Financial Summary",
        financialHealthScoreTitle = "Financial Health Score",
        provisionalBadge = "Provisional",
        insufficientDataBadge = "Insufficient Data",
        fullScoreBadge = "Full Assessment",
        dataAvailabilityLabel = "Data Availability",
        notCreditScoreDisclaimer = "Internal personal finance health indicator from local records only — not a credit score.",
        scoringMethodologyTitle = "Scoring Methodology (0–100)",
        strengthsTitle = "Strengths",
        attentionAreasTitle = "Areas Needing Attention",
        suggestionsTitle = "Practical Next Steps",
        highestIncomeSources = "Highest Income Sources",
        highestSpendingCategories = "Highest Spending Categories",
        transactionDetails = "Transaction Details",
        contributionsHistory = "Contributions History",
        withdrawalsHistory = "Withdrawal History",
        walletTransfersHistory = "Wallet-to-Wallet Transfers",
        allocationHistory = "Allocation History",
        internalTransfers = "Internal Transfers",
        returnedUnused = "Returned Unused",
        rolloverAnalysis = "Rollover & Carry-Forward Analysis",
        bestMonthLabel = "Best Financial Month",
        worstMonthLabel = "Challenging Month",
        yearOverYearLabel = "Year-over-Year Comparison",
        categoryHeader = "Category",
        walletHeader = "Wallet",
        dateHeader = "Date",
        amountHeader = "Amount",
        descriptionHeader = "Notes",
        typeHeader = "Type",
        statusHeader = "Status",
        pageWord = "Page",
        ofWord = "of",
        generatedOnLabel = "Generated on",
        preparedForLabel = "Prepared for",
        noRecordsMessage = "No matching local records found for this reporting period.",
        viewDetailedReport = "Detailed Report",
        filtersLabel = "Filters",
        allWallets = "All Wallets",
        allCategories = "All Categories",
        allIncomeSources = "All Sources",
        incomeSourceHeader = "Income Source",
        incomeBySourceSection = "Income by Source",
        incomeByCategorySection = "Income by Category",
        unspecifiedSourceLabel = "Unspecified Source",
        clearFilters = "Clear Filters",
        previousPeriodChange = "vs comparison period",
        backAction = "Back",
        closeAction = "Close",
        applyAction = "Apply",
        cancelAction = "Cancel",
        changeAction = "Change",
        deleteAction = "Delete",
        removeAction = "Remove",
        previousPeriodAction = "Previous period",
        nextPeriodAction = "Next period",
        closePreviewDescription = "Close preview",
        saveCopySuccess = "Copy saved successfully.",
        saveCopyFailed = "Could not save copy.",
        shareUnavailable = "No app found to share this report.",
        missingSignalsPrefix = "Missing signals",
        metricHeader = "Metric",
        deltaHeader = "Delta",
        countHeader = "Count",
        shareHeader = "Share",
        budgetHeader = "Budget",
        baseHeader = "Base",
        carryForwardHeader = "Carry Fwd",
        goalHeader = "Goal",
        targetHeader = "Target",
        savedHeader = "Saved",
        remainingHeader = "Remaining",
        progressHeader = "Progress",
        periodAddedHeader = "Period Added",
        periodWithdrawnHeader = "Period Withdrawn",
        openingHeader = "Opening",
        balanceHeader = "Balance",
        pillarHeader = "Pillar",
        scoreHeader = "Score",
        maxHeader = "Max",
        monthHeader = "Month",
        savedTemplatesTitle = "Saved Report Templates",
        brandingTemplateTitle = "Branding & Template",
        templateNameLabel = "Template Name (for saving)",
        statementTitleLabel = "Statement Title",
        personalNameLabel = "Account Holder / Personal Name",
        includePersonalDetailsLabel = "Include Personal Details on Export",
        addCustomLogoLabel = "Add Custom Logo",
        changeLogoLabel = "Change Logo",
        formatAndLanguageTitle = "Format & Language",
        includedSectionsTitle = "Included Report Sections",
        optionalFiltersLabel = "Filters (Optional)",
        saveTemplateButton = "Save Template",
        generateButton = "Generate",
        automaticSummariesTitle = "Automatic Summaries & Notifications",
        dailySummaryLabel = "Daily Summary",
        weeklySummaryLabel = "Weekly Summary",
        monthlySummaryLabel = "Monthly Summary",
        yearlySummaryLabel = "Yearly Financial Summary",
        dayWord = "Day",
        autoExportFormatLabel = "Optional Auto-Export File Format",
        summaryOnlyLabel = "Summary Only",
        retentionPolicyTitle = "Report History Retention Policy",
        generatedReportsWord = "Generated Reports",
        noGeneratedReportsTitle = "No generated reports yet",
        noGeneratedReportsBody = "Export a PDF or Excel report from Analytics or trigger a summary above.",
        removeHistoryDialogTitle = "Remove Report History?",
        autoBadgeWord = "Auto"
    )

    private val urduLabels = ReportLocalizedLabels(
        language = ReportLanguage.URDU,
        appTitle = "حساب کتاب",
        reportsDashboardTitle = "رپورٹس اور تجزیات",
        analyticsSubtitle = "آف لائن مالی ریکارڈ پر مبنی بصیرت",
        periodLabel = "مدت",
        compareLabel = "موازنہ",
        reportLanguageLabel = "رپورٹ کی زبان",
        customBuilderLabel = "حسب ضرورت رپورٹ",
        reportHistoryLabel = "رپورٹس کی تاریخ",
        exportPdfLabel = "پی ڈی ایف بنائیں",
        exportExcelLabel = "ایکسل بنائیں",
        shareLabel = "شیئر کریں",
        previewLabel = "پیش نظارہ",
        saveCopyLabel = "کاپی محفوظ کریں",
        totalIncome = "کل آمدنی",
        totalExpenses = "کل اخراجات",
        netCashflow = "خالص نقد بہاؤ",
        totalSavings = "کل بچت",
        availableBalance = "دستیاب بیلنس",
        totalNetBalance = "کل خالص بیلنس",
        pocketMoneyBalance = "پاکٹ منی",
        savingsRate = "بچت کی شرح",
        expenseToIncomeRatio = "اخراجات کا تناسب",
        budgetLimit = "بجٹ کی حد",
        budgetSpent = "خرچ شدہ بجٹ",
        budgetRemaining = "باقی بجٹ",
        activeBudgets = "فعال بجٹ",
        exceededBudgets = "حد سے تجاوز",
        approachingBudgets = "حد کے قریب",
        incomeVsExpensesSection = "آمدنی بمقابلہ اخراجات",
        savingsGrowthSection = "بچت میں اضافہ",
        budgetPerformanceSection = "بجٹ کی کارکردگی",
        walletBalancesSection = "والٹس کا بیلنس",
        pocketMoneySection = "پاکٹ منی تجزیات",
        financialHealthSection = "مالی صحت کا خلاصہ",
        annualSummarySection = "سالانہ مالی خلاصہ",
        financialHealthScoreTitle = "مالی صحت اسکور",
        provisionalBadge = "عارضی",
        insufficientDataBadge = "ناکافی ڈیٹا",
        fullScoreBadge = "مکمل جائزہ",
        dataAvailabilityLabel = "ڈیٹا کی دستیابی",
        notCreditScoreDisclaimer = "یہ صرف آپ کے مقامی ریکارڈ پر مبنی اندرونی مالی اشارہ ہے — کریڈٹ اسکور نہیں ہے۔",
        scoringMethodologyTitle = "اسکورنگ کا طریقہ کار (0–100)",
        strengthsTitle = "مضبوط پہلو",
        attentionAreasTitle = "توجہ طلب امور",
        suggestionsTitle = "عملی تجاویز",
        highestIncomeSources = "اہم آمدنی کے ذرائع",
        highestSpendingCategories = "سب سے زیادہ اخراجات کی اقسام",
        transactionDetails = "لین دین کی تفصیلات",
        contributionsHistory = "بچت میں اضافے کی تاریخ",
        withdrawalsHistory = "نکالنے کی تاریخ",
        walletTransfersHistory = "والٹ سے والٹ منتقلی",
        allocationHistory = "الاٹمنٹ کی تاریخ",
        internalTransfers = "اندرونی منتقلی",
        returnedUnused = "واپس شدہ غیر استعمال رقم",
        rolloverAnalysis = "رول اوور اور کیری فارورڈ تجزیہ",
        bestMonthLabel = "بہترین مالی مہینہ",
        worstMonthLabel = "چیلنجنگ مہینہ",
        yearOverYearLabel = "سال بہ سال موازنہ",
        categoryHeader = "زمرہ",
        walletHeader = "والٹ",
        dateHeader = "تاریخ",
        amountHeader = "رقم",
        descriptionHeader = "تفصیل",
        typeHeader = "قسم",
        statusHeader = "حیثیت",
        pageWord = "صفحہ",
        ofWord = "از",
        generatedOnLabel = "تیار کردہ بتاریخ",
        preparedForLabel = "برائے",
        noRecordsMessage = "اس مدت کے لیے کوئی مقامی مالی ریکارڈ نہیں ملا۔",
        viewDetailedReport = "تفصیلی رپورٹ",
        filtersLabel = "فلٹرز",
        allWallets = "تمام والٹس",
        allCategories = "تمام زمرے",
        allIncomeSources = "تمام ذرائع",
        incomeSourceHeader = "آمدنی کا ذریعہ",
        incomeBySourceSection = "ذریعہ کے لحاظ سے آمدنی",
        incomeByCategorySection = "زمرے کے لحاظ سے آمدنی",
        unspecifiedSourceLabel = "غیر متعین ذریعہ",
        clearFilters = "فلٹر صاف کریں",
        previousPeriodChange = "پچھلی مدت کے مقابلے میں",
        backAction = "واپس",
        closeAction = "بند کریں",
        applyAction = "لاگو کریں",
        cancelAction = "منسوخ کریں",
        changeAction = "تبدیل کریں",
        deleteAction = "حذف کریں",
        removeAction = "ہٹائیں",
        previousPeriodAction = "پچھلی مدت",
        nextPeriodAction = "اگلی مدت",
        closePreviewDescription = "پیش نظارہ بند کریں",
        saveCopySuccess = "کاپی کامیابی سے محفوظ ہو گئی۔",
        saveCopyFailed = "کاپی محفوظ نہیں ہو سکی۔",
        shareUnavailable = "رپورٹ شیئر کرنے کے لیے کوئی ایپ دستیاب نہیں۔",
        missingSignalsPrefix = "نامکمل معلومات",
        metricHeader = "تفصیل",
        deltaHeader = "فرق",
        countHeader = "تعداد",
        shareHeader = "حصہ",
        budgetHeader = "بجٹ",
        baseHeader = "بنیادی بجٹ",
        carryForwardHeader = "پچھلا بقایا",
        goalHeader = "ہدف",
        targetHeader = "مطلوبہ رقم",
        savedHeader = "جمع شدہ",
        remainingHeader = "باقی",
        progressHeader = "پیش رفت",
        periodAddedHeader = "مدت میں جمع",
        periodWithdrawnHeader = "مدت میں نکلوائی",
        openingHeader = "ابتدائی بیلنس",
        balanceHeader = "موجودہ بیلنس",
        pillarHeader = "شعبہ",
        scoreHeader = "اسکور",
        maxHeader = "زیادہ سے زیادہ",
        monthHeader = "مہینہ",
        savedTemplatesTitle = "محفوظ شدہ رپورٹ ٹیمپلیٹس",
        brandingTemplateTitle = "عنوان اور ذاتی تفصیلات",
        templateNameLabel = "ٹیمپلیٹ کا نام",
        statementTitleLabel = "رپورٹ کا عنوان",
        personalNameLabel = "اکاؤنٹ ہولڈر کا نام",
        includePersonalDetailsLabel = "برآمد میں ذاتی تفصیلات شامل کریں",
        addCustomLogoLabel = "اپنا لوگو شامل کریں",
        changeLogoLabel = "لوگو تبدیل کریں",
        formatAndLanguageTitle = "فارمیٹ اور زبان",
        includedSectionsTitle = "شامل رپورٹ حصے",
        optionalFiltersLabel = "فلٹرز (اختیاری)",
        saveTemplateButton = "ٹیمپلیٹ محفوظ کریں",
        generateButton = "تیار کریں",
        automaticSummariesTitle = "خودکار خلاصے اور اطلاعات",
        dailySummaryLabel = "روزانہ خلاصہ",
        weeklySummaryLabel = "ہفتہ وار خلاصہ",
        monthlySummaryLabel = "ماہانہ خلاصہ",
        yearlySummaryLabel = "سالانہ مالی خلاصہ",
        dayWord = "دن",
        autoExportFormatLabel = "خودکار برآمد کا فارمیٹ",
        summaryOnlyLabel = "صرف خلاصہ",
        retentionPolicyTitle = "رپورٹس محفوظ رکھنے کی مدت",
        generatedReportsWord = "تیار کردہ رپورٹس",
        noGeneratedReportsTitle = "ابھی کوئی رپورٹ تیار نہیں ہوئی",
        noGeneratedReportsBody = "تجزیات سے پی ڈی ایف یا ایکسل رپورٹ بنائیں یا اوپر سے خلاصہ چلائیں۔",
        removeHistoryDialogTitle = "رپورٹ تاریخ سے ہٹائیں؟",
        autoBadgeWord = "خودکار"
    )

    fun forLanguage(language: ReportLanguage): ReportLocalizedLabels = when (language) {
        ReportLanguage.ENGLISH -> englishLabels
        ReportLanguage.URDU -> urduLabels
    }

    fun formatRupees(
        amountRupees: Long,
        currency: CurrencyOption = CurrencyOption.PKR,
        language: ReportLanguage = ReportLanguage.ENGLISH
    ): String {
        val numberFormat = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }
        val isNegative = amountRupees < 0L
        val formattedAbs = numberFormat.format(kotlin.math.abs(amountRupees))
        val unit = if (language == ReportLanguage.URDU && currency == CurrencyOption.PKR) {
            "روپے"
        } else {
            currency.symbol
        }
        return if (language == ReportLanguage.URDU && currency == CurrencyOption.PKR) {
            if (isNegative) "-$formattedAbs $unit" else "$formattedAbs $unit"
        } else {
            val sign = if (isNegative) "-" else ""
            "$sign$unit $formattedAbs"
        }
    }

    fun formatSignedDelta(
        deltaRupees: Long,
        deltaPercent: Int?,
        currency: CurrencyOption = CurrencyOption.PKR,
        language: ReportLanguage = ReportLanguage.ENGLISH
    ): String {
        val prefix = when {
            deltaRupees > 0L -> "+"
            deltaRupees < 0L -> "-"
            else -> ""
        }
        val absText = formatRupees(kotlin.math.abs(deltaRupees), currency, language)
        val pctSuffix = deltaPercent?.let { pct ->
            val pctSign = if (pct > 0) "+" else ""
            " ($pctSign$pct%)"
        }.orEmpty()
        return "$prefix$absText$pctSuffix"
    }
}
