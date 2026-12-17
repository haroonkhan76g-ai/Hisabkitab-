package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.DashboardCardType
import com.hisabkitab.app.models.DashboardQuickActionType
import com.hisabkitab.app.models.ReportLanguage

data class DashboardLocalizedStrings(
    val appTitle: String,
    val localVaultLabel: String,
    val customizeAction: String,
    val reorderAction: String,
    val doneReorderingAction: String,
    val switchLayoutLabel: String,
    val activeLayoutBadge: String,
    val defaultBadge: String,
    val customizationTitle: String,
    val savedLayoutsSection: String,
    val createLayoutAction: String,
    val renameAction: String,
    val duplicateAction: String,
    val deleteAction: String,
    val setDefaultAction: String,
    val resetLayoutAction: String,
    val cardsSectionTitle: String,
    val cardsSectionHint: String,
    val quickActionsSectionTitle: String,
    val quickActionsSectionHint: String,
    val livePreviewSectionTitle: String,
    val livePreviewHint: String,
    val layoutNameLabel: String,
    val layoutNamePlaceholder: String,
    val createLayoutTitle: String,
    val renameLayoutTitle: String,
    val duplicateLayoutTitle: String,
    val deleteLayoutTitle: String,
    val deleteLayoutMessage: String,
    val resetLayoutTitle: String,
    val resetLayoutMessage: String,
    val cancelAction: String,
    val saveAction: String,
    val confirmDeleteAction: String,
    val confirmResetAction: String,
    val moveUpDescription: String,
    val moveDownDescription: String,
    val dragHandleDescription: String,
    val visibleLabel: String,
    val hiddenLabel: String,
    val languageLabel: String,
    val transferSheetTitle: String,
    val transferToSavingsLabel: String,
    val transferToSavingsSubtitle: String,
    val transferToPocketMoneyLabel: String,
    val transferToPocketMoneySubtitle: String,
    val transferBetweenPocketWalletsLabel: String,
    val transferBetweenPocketWalletsSubtitle: String,
    val financeModulesTitle: String,
    val financeModulesSubtitle: String,
    val seeAllAction: String,
    val manageAction: String,
    val viewDetailsAction: String,
    val noTransactionsTitle: String,
    val noTransactionsSubtitle: String,
    val noWalletsPrompt: String,
    val noBudgetsMessage: String,
    val noAlertsMessage: String,
    val noSavingsGoalsMessage: String,
    val noRecurringMessage: String,
    val noRemindersMessage: String,
    val thisMonthIncomeSubtitle: String,
    val thisMonthExpenseSubtitle: String,
    val activeGoalsLabel: String,
    val activeBudgetsLabel: String,
    val unreadAlertsLabel: String,
    val activeSchedulesLabel: String,
    val pendingRemindersLabel: String,
    val ledgerFoundationLabel: String,
    val onDeviceOnlyLabel: String,
    val availableShortLabel: String,
    val savingsShortLabel: String,
    val pocketMoneyShortLabel: String,
    val totalIncomeLabel: String,
    val totalExpensesLabel: String,
    val transactionsLabel: String,
    val walletsLabel: String,
    val activeLabel: String,
    val dueLabel: String,
    val autoRecordBadge: String,
    val reminderOnlyBadge: String,
    val snoozedBadge: String
) {
    fun cardTitle(card: DashboardCardType): String = when (card) {
        DashboardCardType.TOTAL_NET_BALANCE -> if (isUrdu) "کل خالص بیلنس" else "Total Net Balance"
        DashboardCardType.AVAILABLE_BALANCE -> if (isUrdu) "دستیاب بیلنس" else "Available Balance"
        DashboardCardType.SAVINGS_BALANCE -> if (isUrdu) "بچت بیلنس" else "Savings Balance"
        DashboardCardType.POCKET_MONEY_BALANCE -> if (isUrdu) "پاکٹ منی بیلنس" else "Pocket Money Balance"
        DashboardCardType.INCOME_SUMMARY -> if (isUrdu) "آمدنی کا خلاصہ" else "Income Summary"
        DashboardCardType.EXPENSE_SUMMARY -> if (isUrdu) "اخراجات کا خلاصہ" else "Expense Summary"
        DashboardCardType.SAVINGS_GOALS -> if (isUrdu) "بچت کے اہداف" else "Savings Goals"
        DashboardCardType.BUDGET_OVERVIEW -> if (isUrdu) "بجٹ کا جائزہ" else "Budget Overview"
        DashboardCardType.BUDGET_ALERTS -> if (isUrdu) "بجٹ الرٹس" else "Budget Alerts"
        DashboardCardType.RECENT_TRANSACTIONS -> if (isUrdu) "حالیہ لین دین" else "Recent Transactions"
        DashboardCardType.SPENDING_CHARTS -> if (isUrdu) "اخراجات کے چارٹس" else "Spending Charts"
        DashboardCardType.INCOME_CHARTS -> if (isUrdu) "آمدنی کے چارٹس" else "Income Charts"
        DashboardCardType.FINANCIAL_HEALTH_SCORE -> if (isUrdu) "مالی صحت کا اسکور" else "Financial Health Score"
        DashboardCardType.WALLET_OVERVIEW -> if (isUrdu) "والٹس کا جائزہ" else "Wallet Overview"
        DashboardCardType.RECURRING_TRANSACTIONS -> if (isUrdu) "تکراری لین دین" else "Recurring Transactions"
        DashboardCardType.UPCOMING_FINANCIAL_REMINDERS -> if (isUrdu) "آنے والی مالی یاددہانیاں" else "Upcoming Financial Reminders"
        DashboardCardType.QUICK_ACTIONS -> if (isUrdu) "فوری اقدامات" else "Quick Actions"
    }

    fun cardDescription(card: DashboardCardType): String = when (card) {
        DashboardCardType.TOTAL_NET_BALANCE ->
            if (isUrdu) "دستیاب، بچت اور پاکٹ منی کا مکمل مجموعہ"
            else "Combined Available, Savings & Pocket Money balance hero card"
        DashboardCardType.AVAILABLE_BALANCE ->
            if (isUrdu) "خرچ کے لیے دستیاب رقم اور فعال والٹس"
            else "Spendable cash and bank balance across active wallets"
        DashboardCardType.SAVINGS_BALANCE ->
            if (isUrdu) "محفوظ شدہ بچت اور مجموعی ہدف کی پیش رفت"
            else "Dedicated savings reserves and overall target progress"
        DashboardCardType.POCKET_MONEY_BALANCE ->
            if (isUrdu) "مین اور ذیلی والٹس میں دستیاب پاکٹ منی"
            else "Available allowance across main and sub-wallets"
        DashboardCardType.INCOME_SUMMARY ->
            if (isUrdu) "رواں ماہ اور مجموعی آمدنی کا موازنہ"
            else "Current month inflow totals and previous period comparison"
        DashboardCardType.EXPENSE_SUMMARY ->
            if (isUrdu) "رواں ماہ کے اخراجات اور سرِ فہرست کیٹیگری"
            else "Current month spending totals and top expense category"
        DashboardCardType.SAVINGS_GOALS ->
            if (isUrdu) "فعال بچت اہداف اور تکمیل کا تناسب"
            else "Active savings goals with real progress indicators"
        DashboardCardType.BUDGET_OVERVIEW ->
            if (isUrdu) "فعال بجٹ کی حدود اور باقی رقم"
            else "Active monthly budget limits, spent and remaining capacity"
        DashboardCardType.BUDGET_ALERTS ->
            if (isUrdu) "بجٹ کی حد کے قریب یا تجاوز کرنے والے الرٹس"
            else "Threshold warnings and exceeded budget alerts"
        DashboardCardType.RECENT_TRANSACTIONS ->
            if (isUrdu) "تازہ ترین اندراجات اور فوری ترمیم"
            else "Latest recorded income and expense entries"
        DashboardCardType.SPENDING_CHARTS ->
            if (isUrdu) "انٹرایکٹو اخراجات کی کیٹیگری ڈونٹ چارٹ"
            else "Interactive expense breakdown by category"
        DashboardCardType.INCOME_CHARTS ->
            if (isUrdu) "انٹرایکٹو آمدنی کے ذرائع کا چارٹ"
            else "Interactive income breakdown by source and category"
        DashboardCardType.FINANCIAL_HEALTH_SCORE ->
            if (isUrdu) "آپ کے حقیقی ریکارڈز پر مبنی مالی صحت کی درجہ بندی"
            else "Evidence-based financial health rating from local data"
        DashboardCardType.WALLET_OVERVIEW ->
            if (isUrdu) "تمام والٹس کا موجودہ بیلنس"
            else "Current balance tiles across cash, bank and mobile wallets"
        DashboardCardType.RECURRING_TRANSACTIONS ->
            if (isUrdu) "فعال تکراری شیڈول اور اگلی تاریخ"
            else "Active recurring schedules and upcoming execution dates"
        DashboardCardType.UPCOMING_FINANCIAL_REMINDERS ->
            if (isUrdu) "بلز اور قرض کی آنے والی یاددہانیاں"
            else "Scheduled standalone financial reminders and status"
        DashboardCardType.QUICK_ACTIONS ->
            if (isUrdu) "آمدنی، اخراجات، ٹرانسفر اور رپورٹس کے شارٹ کٹس"
            else "Customizable shortcuts for common finance actions"
    }

    fun quickActionLabel(action: DashboardQuickActionType): String = when (action) {
        DashboardQuickActionType.ADD_INCOME -> if (isUrdu) "آمدنی شامل کریں" else "Add Income"
        DashboardQuickActionType.ADD_EXPENSE -> if (isUrdu) "خرچ شامل کریں" else "Add Expense"
        DashboardQuickActionType.TRANSFER_MONEY -> if (isUrdu) "رقم منتقل کریں" else "Transfer Money"
        DashboardQuickActionType.ADD_SAVINGS -> if (isUrdu) "بچت شامل کریں" else "Add Savings"
        DashboardQuickActionType.ADD_POCKET_MONEY -> if (isUrdu) "پاکٹ منی شامل کریں" else "Add Pocket Money"
        DashboardQuickActionType.VIEW_REPORTS -> if (isUrdu) "رپورٹس دیکھیں" else "View Reports"
        DashboardQuickActionType.ADD_FINANCIAL_REMINDER -> if (isUrdu) "مالی یاددہانی شامل کریں" else "Add Reminder"
        DashboardQuickActionType.VIEW_WALLETS -> if (isUrdu) "والٹس دیکھیں" else "View Wallets"
    }

    private val isUrdu: Boolean
        get() = appTitle != "HisabKitab"
}

object DashboardStrings {
    private val english = DashboardLocalizedStrings(
        appTitle = "HisabKitab",
        localVaultLabel = "Local Vault",
        customizeAction = "Customize",
        reorderAction = "Reorder",
        doneReorderingAction = "Done",
        switchLayoutLabel = "Layout",
        activeLayoutBadge = "Active",
        defaultBadge = "Default",
        customizationTitle = "Customize Dashboard",
        savedLayoutsSection = "Saved Dashboard Layouts",
        createLayoutAction = "New Layout",
        renameAction = "Rename",
        duplicateAction = "Duplicate",
        deleteAction = "Delete",
        setDefaultAction = "Set Default",
        resetLayoutAction = "Reset Layout",
        cardsSectionTitle = "Dashboard Cards",
        cardsSectionHint = "Toggle card visibility or drag the handle to arrange cards.",
        quickActionsSectionTitle = "Quick Actions",
        quickActionsSectionHint = "Show, hide, and arrange your quick dashboard shortcuts.",
        livePreviewSectionTitle = "Live Layout Preview",
        livePreviewHint = "Reflects your current theme, language, card order, and quick actions.",
        layoutNameLabel = "Layout Name",
        layoutNamePlaceholder = "e.g. Monthly Focus",
        createLayoutTitle = "Create Dashboard Layout",
        renameLayoutTitle = "Rename Dashboard Layout",
        duplicateLayoutTitle = "Duplicate Dashboard Layout",
        deleteLayoutTitle = "Delete Layout?",
        deleteLayoutMessage = "Are you sure you want to delete this dashboard layout? Financial records will not be affected.",
        resetLayoutTitle = "Restore Default Layout?",
        resetLayoutMessage = "This will reset visible cards, card order, and quick actions for this layout to their default arrangement.",
        cancelAction = "Cancel",
        saveAction = "Save",
        confirmDeleteAction = "Delete",
        confirmResetAction = "Restore Defaults",
        moveUpDescription = "Move up",
        moveDownDescription = "Move down",
        dragHandleDescription = "Drag to reorder",
        visibleLabel = "Visible",
        hiddenLabel = "Hidden",
        languageLabel = "Language",
        transferSheetTitle = "Choose Transfer Type",
        transferToSavingsLabel = "Transfer to Savings",
        transferToSavingsSubtitle = "Move funds from an available wallet to Savings",
        transferToPocketMoneyLabel = "Allocate to Pocket Money",
        transferToPocketMoneySubtitle = "Assign allowance from an available wallet",
        transferBetweenPocketWalletsLabel = "Pocket Money Transfer",
        transferBetweenPocketWalletsSubtitle = "Transfer between Main and Sub-Wallets",
        financeModulesTitle = "Finance Modules",
        financeModulesSubtitle = "Explore all offline tools and ledgers.",
        seeAllAction = "See All",
        manageAction = "Manage",
        viewDetailsAction = "Details",
        noTransactionsTitle = "No transactions recorded yet",
        noTransactionsSubtitle = "Add an income or expense entry to track your cashflow and wallet balances.",
        noWalletsPrompt = "No wallets yet. Tap to add your first wallet.",
        noBudgetsMessage = "No active budgets configured yet.",
        noAlertsMessage = "No unread budget alerts. Spending is within configured thresholds.",
        noSavingsGoalsMessage = "No savings goals created yet. Set a goal to track progress.",
        noRecurringMessage = "No active recurring schedules configured yet.",
        noRemindersMessage = "No upcoming financial reminders scheduled.",
        thisMonthIncomeSubtitle = "This Month Income",
        thisMonthExpenseSubtitle = "This Month Expenses",
        activeGoalsLabel = "Active Goals",
        activeBudgetsLabel = "Active Budgets",
        unreadAlertsLabel = "Budget Alerts",
        activeSchedulesLabel = "Active Schedules",
        pendingRemindersLabel = "Upcoming Reminders",
        ledgerFoundationLabel = "Ledger Foundation",
        onDeviceOnlyLabel = "On-Device Only",
        availableShortLabel = "Available",
        savingsShortLabel = "Savings",
        pocketMoneyShortLabel = "Pocket Money",
        totalIncomeLabel = "Total Income",
        totalExpensesLabel = "Total Expenses",
        transactionsLabel = "Transactions",
        walletsLabel = "Wallets",
        activeLabel = "Active",
        dueLabel = "Next",
        autoRecordBadge = "Auto",
        reminderOnlyBadge = "Confirm",
        snoozedBadge = "Snoozed"
    )

    private val urdu = DashboardLocalizedStrings(
        appTitle = "حساب کتاب",
        localVaultLabel = "مقامی والٹ",
        customizeAction = "ترتیب دیں",
        reorderAction = "ترتیب بدلیں",
        doneReorderingAction = "مکمل",
        switchLayoutLabel = "لے آؤٹ",
        activeLayoutBadge = "فعال",
        defaultBadge = "بنیادی",
        customizationTitle = "ڈیش بورڈ کی ترتیب",
        savedLayoutsSection = "محفوظ ڈیش بورڈ لے آؤٹس",
        createLayoutAction = "نیا لے آؤٹ",
        renameAction = "نام بدلیں",
        duplicateAction = "کاپی بنائیں",
        deleteAction = "حذف کریں",
        setDefaultAction = "بنیادی بنائیں",
        resetLayoutAction = "ڈیفالٹ بحال کریں",
        cardsSectionTitle = "ڈیش بورڈ کارڈز",
        cardsSectionHint = "کارڈز دکھائیں یا چھپائیں، یا ہینڈل کھینچ کر ترتیب بدلیں۔",
        quickActionsSectionTitle = "فوری اقدامات",
        quickActionsSectionHint = "فوری شارٹ کٹس دکھائیں، چھپائیں اور ترتیب دیں۔",
        livePreviewSectionTitle = "لائیو لے آؤٹ پیش نظارہ",
        livePreviewHint = "موجودہ تھیم، زبان، کارڈز اور فوری اقدامات کی عکاسی کرتا ہے۔",
        layoutNameLabel = "لے آؤٹ کا نام",
        layoutNamePlaceholder = "مثلاً ماہانہ جائزہ",
        createLayoutTitle = "نیا ڈیش بورڈ لے آؤٹ بنائیں",
        renameLayoutTitle = "لے آؤٹ کا نام تبدیل کریں",
        duplicateLayoutTitle = "لے آؤٹ کی کاپی بنائیں",
        deleteLayoutTitle = "لے آؤٹ حذف کریں؟",
        deleteLayoutMessage = "کیا آپ واقعی اس ڈیش بورڈ لے آؤٹ کو حذف کرنا چاہتے ہیں؟ مالی ریکارڈ متاثر نہیں ہوں گے۔",
        resetLayoutTitle = "ڈیفالٹ ترتیب بحال کریں؟",
        resetLayoutMessage = "اس سے اس لے آؤٹ کے کارڈز اور فوری اقدامات اپنی اصل ترتیب پر بحال ہو جائیں گے۔",
        cancelAction = "منسوخ کریں",
        saveAction = "محفوظ کریں",
        confirmDeleteAction = "حذف کریں",
        confirmResetAction = "بحال کریں",
        moveUpDescription = "اوپر لے جائیں",
        moveDownDescription = "نیچے لے جائیں",
        dragHandleDescription = "ترتیب دینے کے لیے کھینچیں",
        visibleLabel = "ظاہر",
        hiddenLabel = "پوشیدہ",
        languageLabel = "زبان",
        transferSheetTitle = "ٹرانسفر کی قسم منتخب کریں",
        transferToSavingsLabel = "بچت میں منتقلی",
        transferToSavingsSubtitle = "دستیاب والٹ سے بچت میں رقم منتقل کریں",
        transferToPocketMoneyLabel = "پاکٹ منی میں منتقلی",
        transferToPocketMoneySubtitle = "دستیاب والٹ سے الاؤنس مختص کریں",
        transferBetweenPocketWalletsLabel = "پاکٹ منی ٹرانسفر",
        transferBetweenPocketWalletsSubtitle = "مین اور ذیلی والٹس کے درمیان منتقلی",
        financeModulesTitle = "مالیاتی ماڈیولز",
        financeModulesSubtitle = "تمام آف لائن ٹولز اور لیجر دیکھیں۔",
        seeAllAction = "سب دیکھیں",
        manageAction = "ترتیب",
        viewDetailsAction = "تفصیل",
        noTransactionsTitle = "ابھی تک کوئی لین دین درج نہیں",
        noTransactionsSubtitle = "کیش فلو اور والٹ بیلنس ٹریک کرنے کے لیے آمدنی یا خرچ درج کریں۔",
        noWalletsPrompt = "ابھی کوئی والٹ نہیں۔ اپنا پہلا والٹ شامل کرنے کے لیے ٹیپ کریں۔",
        noBudgetsMessage = "ابھی کوئی فعال بجٹ مقرر نہیں ہے۔",
        noAlertsMessage = "کوئی غیر پڑھا بجٹ الرٹ نہیں۔ اخراجات مقررہ حد میں ہیں۔",
        noSavingsGoalsMessage = "ابھی کوئی بچت ہدف نہیں بنایا گیا۔",
        noRecurringMessage = "ابھی کوئی فعال تکراری شیڈول نہیں ہے۔",
        noRemindersMessage = "ابھی کوئی آنے والی مالی یاددہانی نہیں ہے۔",
        thisMonthIncomeSubtitle = "اس ماہ کی آمدنی",
        thisMonthExpenseSubtitle = "اس ماہ کے اخراجات",
        activeGoalsLabel = "فعال اہداف",
        activeBudgetsLabel = "فعال بجٹ",
        unreadAlertsLabel = "بجٹ الرٹس",
        activeSchedulesLabel = "فعال شیڈولز",
        pendingRemindersLabel = "آنے والی یاددہانیاں",
        ledgerFoundationLabel = "لیجر فاؤنڈیشن",
        onDeviceOnlyLabel = "صرف ڈیوائس پر",
        availableShortLabel = "دستیاب",
        savingsShortLabel = "بچت",
        pocketMoneyShortLabel = "پاکٹ منی",
        totalIncomeLabel = "کل آمدنی",
        totalExpensesLabel = "کل اخراجات",
        transactionsLabel = "لین دین",
        walletsLabel = "والٹس",
        activeLabel = "فعال",
        dueLabel = "اگلی تاریخ",
        autoRecordBadge = "خودکار",
        reminderOnlyBadge = "تصدیق",
        snoozedBadge = "موخر"
    )

    fun forLanguage(language: ReportLanguage): DashboardLocalizedStrings = when (language) {
        ReportLanguage.ENGLISH -> english
        ReportLanguage.URDU -> urdu
    }
}
