package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.PocketMoneyActivityType
import com.hisabkitab.app.models.PocketMoneyAllocationMode
import com.hisabkitab.app.models.PocketMoneyCalculationMethod
import com.hisabkitab.app.models.PocketMoneyTargetScope
import com.hisabkitab.app.models.ReportLanguage

data class PocketMoneyLocalizedLabels(
    val language: ReportLanguage,
    val title: String,
    val subtitle: String,
    val mainPocketMoney: String,
    val totalPocketMoney: String,
    val allocatedToSubWallets: String,
    val totalSpent: String,
    val remainingBalance: String,
    val monthlySummaryTitle: String,
    val monthlyAllocated: String,
    val monthlySpent: String,
    val monthlyReturned: String,
    val monthlyTransferred: String,
    val subWalletsSection: String,
    val spendingBySubWalletTitle: String,
    val recentActivitiesTitle: String,
    val seeAllLabel: String,
    val quickActionsTitle: String,
    val allocateAction: String,
    val spendAction: String,
    val transferAction: String,
    val returnAction: String,
    val historyAction: String,
    val autoRulesAction: String,
    val addSubWalletLabel: String,
    val editSubWalletLabel: String,
    val deleteSubWalletLabel: String,
    val activeLabel: String,
    val inactiveLabel: String,
    val defaultBadge: String,
    val customBadge: String,
    val amountLabel: String,
    val wholeUnitsHelper: String,
    val sourceLabel: String,
    val destinationLabel: String,
    val categoryLabel: String,
    val dateLabel: String,
    val descriptionOptionalLabel: String,
    val quickEntryLabel: String,
    val detailedEntryLabel: String,
    val reviewAndConfirmLabel: String,
    val recordSpendingLabel: String,
    val confirmTitle: String,
    val confirmButtonLabel: String,
    val cancelButtonLabel: String,
    val saveButtonLabel: String,
    val deleteButtonLabel: String,
    val editButtonLabel: String,
    val closeButtonLabel: String,
    val searchPlaceholder: String,
    val filterTitle: String,
    val allTypesLabel: String,
    val allSubWalletsLabel: String,
    val allDatesLabel: String,
    val todayLabel: String,
    val thisWeekLabel: String,
    val thisMonthLabel: String,
    val customRangeLabel: String,
    val resetFiltersLabel: String,
    val applyFiltersLabel: String,
    val noActivitiesTitle: String,
    val noActivitiesBody: String,
    val noSpendingYetLabel: String,
    val autoAllocationTitle: String,
    val autoAllocationSubtitle: String,
    val enableAutoAllocationLabel: String,
    val allocationModeLabel: String,
    val calculationMethodLabel: String,
    val targetDestinationLabel: String,
    val beforeBalanceLabel: String,
    val afterBalanceLabel: String,
    val backContentDescription: String,
    val internalMovementNote: String,
    val spendingExpenseNote: String
) {
    fun activityTypeLabel(type: PocketMoneyActivityType): String = when (language) {
        ReportLanguage.ENGLISH -> type.label
        ReportLanguage.URDU -> when (type) {
            PocketMoneyActivityType.ALLOCATION -> "پاکٹ منی مختص"
            PocketMoneyActivityType.INCOME_ALLOCATION -> "آمدنی سے مختص"
            PocketMoneyActivityType.ALLOCATION_REVERSAL -> "مختص واپسی"
            PocketMoneyActivityType.TRANSFER_MAIN_TO_SUB -> "مین سے ذیلی والٹ منتقلی"
            PocketMoneyActivityType.TRANSFER_SUB_TO_SUB -> "ذیلی والٹ منتقلی"
            PocketMoneyActivityType.TRANSFER_SUB_TO_MAIN -> "ذیلی سے مین والٹ منتقلی"
            PocketMoneyActivityType.SPENDING -> "پاکٹ منی خرچ"
            PocketMoneyActivityType.RETURN_MAIN_TO_AVAILABLE -> "دستیاب بیلنس میں واپسی"
            PocketMoneyActivityType.RETURN_SUB_TO_MAIN -> "مین پاکٹ منی میں واپسی"
            PocketMoneyActivityType.RETURN_SUB_TO_AVAILABLE -> "دستیاب بیلنس میں واپسی"
        }
    }

    fun subWalletDisplayName(name: String, defaultKey: String?): String = when (language) {
        ReportLanguage.ENGLISH -> name
        ReportLanguage.URDU -> when (defaultKey) {
            "MAIN_POCKET_MONEY" -> mainPocketMoney
            "DAILY_SPENDING" -> "روزمرہ اخراجات"
            "FOOD" -> "خوراک"
            "SHOPPING" -> "خریداری"
            "TRANSPORT" -> "سفر و آمدورفت"
            "PERSONAL_USE" -> "ذاتی استعمال"
            else -> name
        }
    }

    fun allocationModeLabel(mode: PocketMoneyAllocationMode): String = when (language) {
        ReportLanguage.ENGLISH -> mode.label
        ReportLanguage.URDU -> when (mode) {
            PocketMoneyAllocationMode.AUTOMATIC -> "خودکار"
            PocketMoneyAllocationMode.CONFIRMATION -> "تصدیق کے ساتھ"
        }
    }

    fun calculationMethodLabel(method: PocketMoneyCalculationMethod): String = when (language) {
        ReportLanguage.ENGLISH -> method.label
        ReportLanguage.URDU -> when (method) {
            PocketMoneyCalculationMethod.FIXED_AMOUNT -> "مقررہ رقم"
            PocketMoneyCalculationMethod.PERCENTAGE -> "فیصد (%)"
        }
    }

    fun targetScopeLabel(scope: PocketMoneyTargetScope): String = when (language) {
        ReportLanguage.ENGLISH -> scope.label
        ReportLanguage.URDU -> when (scope) {
            PocketMoneyTargetScope.MAIN -> mainPocketMoney
            PocketMoneyTargetScope.SUB_WALLET -> "مخصوص ذیلی والٹ"
        }
    }
}

object PocketMoneyStrings {
    private val english = PocketMoneyLocalizedLabels(
        language = ReportLanguage.ENGLISH,
        title = "Pocket Money",
        subtitle = "Personal allowances, sub-wallets & daily spending",
        mainPocketMoney = "Main Pocket Money",
        totalPocketMoney = "Total Pocket Money",
        allocatedToSubWallets = "Allocated to Sub-Wallets",
        totalSpent = "Total Spent",
        remainingBalance = "Remaining Balance",
        monthlySummaryTitle = "This Month Summary",
        monthlyAllocated = "Allocated",
        monthlySpent = "Spent",
        monthlyReturned = "Returned",
        monthlyTransferred = "To Sub-Wallets",
        subWalletsSection = "Pocket Money Sub-Wallets",
        spendingBySubWalletTitle = "Spending Breakdown by Sub-Wallet",
        recentActivitiesTitle = "Recent Pocket Money Activity",
        seeAllLabel = "See All",
        quickActionsTitle = "Quick Actions",
        allocateAction = "Allocate",
        spendAction = "Spend",
        transferAction = "Transfer",
        returnAction = "Return",
        historyAction = "History",
        autoRulesAction = "Auto Rules",
        addSubWalletLabel = "New Sub-Wallet",
        editSubWalletLabel = "Edit Sub-Wallet",
        deleteSubWalletLabel = "Delete Sub-Wallet",
        activeLabel = "Active",
        inactiveLabel = "Inactive",
        defaultBadge = "Default",
        customBadge = "Custom",
        amountLabel = "Amount",
        wholeUnitsHelper = "Whole currency units only (no decimals or paisa)",
        sourceLabel = "Source",
        destinationLabel = "Destination",
        categoryLabel = "Expense Category",
        dateLabel = "Date",
        descriptionOptionalLabel = "Description (Optional)",
        quickEntryLabel = "Quick Entry",
        detailedEntryLabel = "Detailed Entry",
        reviewAndConfirmLabel = "Review & Confirm",
        recordSpendingLabel = "Record Spending",
        confirmTitle = "Confirm Pocket Money Action",
        confirmButtonLabel = "Confirm",
        cancelButtonLabel = "Cancel",
        saveButtonLabel = "Save",
        deleteButtonLabel = "Delete",
        editButtonLabel = "Edit",
        closeButtonLabel = "Close",
        searchPlaceholder = "Search description, category, or wallet...",
        filterTitle = "Filter Pocket Money Activity",
        allTypesLabel = "All Types",
        allSubWalletsLabel = "All Wallets",
        allDatesLabel = "All Dates",
        todayLabel = "Today",
        thisWeekLabel = "This Week",
        thisMonthLabel = "This Month",
        customRangeLabel = "Custom Range",
        resetFiltersLabel = "Reset",
        applyFiltersLabel = "Apply Filters",
        noActivitiesTitle = "No Pocket Money Activity Yet",
        noActivitiesBody = "Allocate funds from an available wallet, organize sub-wallets, or record daily spending.",
        noSpendingYetLabel = "No pocket money spending recorded yet.",
        autoAllocationTitle = "Income Pocket Money Rules",
        autoAllocationSubtitle = "Automatically set aside part of new income for Pocket Money",
        enableAutoAllocationLabel = "Enable Income Auto-Allocation",
        allocationModeLabel = "Allocation Mode",
        calculationMethodLabel = "Calculation Method",
        targetDestinationLabel = "Default Pocket Money Target",
        beforeBalanceLabel = "Before",
        afterBalanceLabel = "After",
        backContentDescription = "Back",
        internalMovementNote = "Internal transfer only — does not count as Income or Expense and keeps Total Net Balance unchanged.",
        spendingExpenseNote = "Deducts from selected Pocket Money balance and counts once toward Expenses."
    )

    private val urdu = PocketMoneyLocalizedLabels(
        language = ReportLanguage.URDU,
        title = "پاکٹ منی",
        subtitle = "ذاتی جیب خرچ، ذیلی والٹس اور روزمرہ اخراجات",
        mainPocketMoney = "مین پاکٹ منی",
        totalPocketMoney = "کل پاکٹ منی",
        allocatedToSubWallets = "ذیلی والٹس میں مختص",
        totalSpent = "کل خرچ",
        remainingBalance = "باقی بیلنس",
        monthlySummaryTitle = "اس مہینے کا خلاصہ",
        monthlyAllocated = "مختص رقم",
        monthlySpent = "خرچ شدہ",
        monthlyReturned = "واپس شدہ",
        monthlyTransferred = "ذیلی والٹس کو",
        subWalletsSection = "پاکٹ منی ذیلی والٹس",
        spendingBySubWalletTitle = "ذیلی والٹ کے لحاظ سے اخراجات",
        recentActivitiesTitle = "حالیہ پاکٹ منی سرگرمیاں",
        seeAllLabel = "سب دیکھیں",
        quickActionsTitle = "فوری اقدامات",
        allocateAction = "رقم مختص کریں",
        spendAction = "خرچ درج کریں",
        transferAction = "منتقلی",
        returnAction = "واپسی",
        historyAction = "تاریخ",
        autoRulesAction = "خودکار اصول",
        addSubWalletLabel = "نیا ذیلی والٹ",
        editSubWalletLabel = "ذیلی والٹ میں ترمیم",
        deleteSubWalletLabel = "ذیلی والٹ حذف کریں",
        activeLabel = "فعال",
        inactiveLabel = "غیر فعال",
        defaultBadge = "بنیادی",
        customBadge = "مخصوص",
        amountLabel = "رقم",
        wholeUnitsHelper = "صرف مکمل روپے درج کریں (اعشاریہ کے بغیر)",
        sourceLabel = "ذریعہ",
        destinationLabel = "منزل",
        categoryLabel = "خرچ کا زمرہ",
        dateLabel = "تاریخ",
        descriptionOptionalLabel = "تفصیل (اختیاری)",
        quickEntryLabel = "فوری اندراج",
        detailedEntryLabel = "تفصیلی اندراج",
        reviewAndConfirmLabel = "جائزہ لیں اور تصدیق کریں",
        recordSpendingLabel = "خرچ محفوظ کریں",
        confirmTitle = "پاکٹ منی کارروائی کی تصدیق",
        confirmButtonLabel = "تصدیق کریں",
        cancelButtonLabel = "منسوخ کریں",
        saveButtonLabel = "محفوظ کریں",
        deleteButtonLabel = "حذف کریں",
        editButtonLabel = "ترمیم",
        closeButtonLabel = "بند کریں",
        searchPlaceholder = "تفصیل، زمرہ یا والٹ تلاش کریں...",
        filterTitle = "پاکٹ منی سرگرمیاں فلٹر کریں",
        allTypesLabel = "تمام اقسام",
        allSubWalletsLabel = "تمام والٹس",
        allDatesLabel = "تمام تاریخیں",
        todayLabel = "آج",
        thisWeekLabel = "اس ہفتے",
        thisMonthLabel = "اس مہینے",
        customRangeLabel = "مخصوص مدت",
        resetFiltersLabel = "صاف کریں",
        applyFiltersLabel = "فلٹر لاگو کریں",
        noActivitiesTitle = "ابھی تک کوئی پاکٹ منی سرگرمی نہیں",
        noActivitiesBody = "دستیاب والٹ سے رقم مختص کریں، ذیلی والٹس ترتیب دیں یا روزمرہ خرچ درج کریں۔",
        noSpendingYetLabel = "ابھی تک پاکٹ منی سے کوئی خرچ درج نہیں ہوا۔",
        autoAllocationTitle = "آمدنی سے پاکٹ منی کے اصول",
        autoAllocationSubtitle = "نئی آمدنی کا ایک حصہ خودکار طریقے سے پاکٹ منی میں منتقل کریں",
        enableAutoAllocationLabel = "آمدنی پر خودکار مختص فعال کریں",
        allocationModeLabel = "مختص کرنے کا طریقہ",
        calculationMethodLabel = "حساب کا طریقہ",
        targetDestinationLabel = "بنیادی پاکٹ منی منزل",
        beforeBalanceLabel = "پہلے",
        afterBalanceLabel = "بعد میں",
        backContentDescription = "واپس",
        internalMovementNote = "یہ صرف اندرونی منتقلی ہے — آمدنی یا خرچ شمار نہیں ہوتی اور کل خالص بیلنس یکساں رہتا ہے۔",
        spendingExpenseNote = "منتخب پاکٹ منی بیلنس سے رقم کٹتی ہے اور اخراجات میں صرف ایک بار شمار ہوتی ہے۔"
    )

    fun forLanguage(language: ReportLanguage): PocketMoneyLocalizedLabels = when (language) {
        ReportLanguage.ENGLISH -> english
        ReportLanguage.URDU -> urdu
    }

    fun formatRupees(
        amountRupees: Long,
        currency: CurrencyOption = CurrencyOption.PKR,
        language: ReportLanguage = ReportLanguage.ENGLISH
    ): String = ReportStrings.formatRupees(amountRupees, currency, language)
}
