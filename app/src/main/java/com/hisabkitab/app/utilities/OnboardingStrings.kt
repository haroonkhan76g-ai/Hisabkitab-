package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.SavingsAllocationMode
import com.hisabkitab.app.models.SavingsCalculationMethod
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.settings.ThemePreference

data class OnboardingPillarCopy(
    val key: String,
    val title: String,
    val description: String
)

data class OnboardingLocalizedStrings(
    val stepCounterLabel: (Int, Int) -> String,
    val backLabel: String,
    val skipLabel: String,
    val continueLabel: String,
    val saveAndContinueLabel: String,
    val offlineBadgeLabel: String,

    // Screen 1 — Welcome
    val welcomeHeadline: String,
    val welcomeSubtitle: String,
    val welcomeGetStarted: String,
    val welcomePillars: List<OnboardingPillarCopy>,

    // Screen 2 — Language
    val languageTitle: String,
    val languageSubtitle: String,
    val englishTitle: String,
    val englishSubtitle: String,
    val urduTitle: String,
    val urduSubtitle: String,
    val languagePreviewHeading: String,
    val languagePreviewSampleTitle: String,
    val languagePreviewSampleBody: String,
    val languageRtlBadge: String,

    // Screen 3 — Theme
    val themeTitle: String,
    val themeSubtitle: String,
    val themePreviewBalanceLabel: String,
    val themePreviewIncomeLabel: String,
    val themePreviewExpenseLabel: String,

    // Screen 4 — Currency & Date Format
    val currencyDateTitle: String,
    val currencyDateSubtitle: String,
    val currencySectionTitle: String,
    val currencyDefaultBadge: String,
    val dateFormatSectionTitle: String,
    val dateFormatPreviewTitle: String,

    // Screen 5 — Wallet Setup
    val walletTitle: String,
    val walletSubtitle: String,
    val walletTypeLabel: String,
    val walletNameLabel: String,
    val walletOpeningBalanceLabel: String,
    val walletOpeningBalanceHint: String,
    val walletNotIncomeNoticeTitle: String,
    val walletNotIncomeNoticeBody: String,
    val walletExistingNotice: (Int) -> String,

    // Screen 6 — Savings Setup
    val savingsTitle: String,
    val savingsSubtitle: String,
    val savingsGoalNameLabel: String,
    val savingsGoalTargetLabel: String,
    val savingsGoalDeadlineLabel: String,
    val savingsGoalNoDeadline: String,
    val savingsChooseDateLabel: String,
    val savingsClearDateLabel: String,
    val savingsAutoRuleToggle: String,
    val savingsAutoRuleSubtitle: String,
    val savingsModeLabel: String,
    val savingsModeAutomatic: String,
    val savingsModeConfirmation: String,
    val savingsMethodLabel: String,
    val savingsMethodPercentage: String,
    val savingsMethodFixed: String,
    val savingsPercentageLabel: String,
    val savingsFixedLabel: String,
    val savingsNotContributionNotice: String,

    // Screen 7 — Budget Setup
    val budgetTitle: String,
    val budgetSubtitle: String,
    val budgetMonthlyAmountLabel: String,
    val budgetMonthlyHint: String,
    val budgetCategoryToggle: String,
    val budgetCategoryNameLabel: String,
    val budgetCategoryAmountLabel: String,
    val budgetCategoryPickerLabel: String,
    val budgetAlertsLabel: String,
    val budgetExceededAlertsToggle: String,
    val budgetNotExpenseNotice: String,

    // Screen 8 — Security Setup
    val securityTitle: String,
    val securitySubtitle: String,
    val securityAlreadyConfiguredTitle: String,
    val securityAlreadyConfiguredBody: String,
    val securityPinLengthLabel: String,
    val securityPinDigitsLabel: (Int) -> String,
    val securityPinLabel: String,
    val securityConfirmPinLabel: String,
    val securityShowPin: String,
    val securityHidePin: String,
    val securityFingerprintToggle: String,
    val securityFingerprintHardwareAvailable: String,
    val securityFingerprintUnavailable: String,
    val securityPinFallbackExplanation: String,

    // Screen 9 — Dashboard Setup
    val dashboardTitle: String,
    val dashboardSubtitle: String,
    val dashboardLayoutsLabel: String,
    val dashboardCustomizeLaterNotice: String,
    val dashboardDefaultBadge: String,

    // Screen 10 — Completion
    val completionTitle: String,
    val completionSubtitle: String,
    val completionFinishButton: String,
    val completionSummaryHeading: String,
    val summaryLanguageLabel: String,
    val summaryThemeLabel: String,
    val summaryCurrencyDateLabel: String,
    val summaryWalletLabel: String,
    val summarySavingsLabel: String,
    val summaryBudgetLabel: String,
    val summarySecurityLabel: String,
    val summaryDashboardLabel: String,
    val summarySkippedValue: String,
    val summaryExistingLockKept: String,
    val summaryPinAndBiometricValue: String,
    val summaryPinOnlyValue: String,

    // Errors
    val errEmptyWalletName: String,
    val errNegativeOpeningBalance: String,
    val errGoalNameRequired: String,
    val errGoalTargetPositive: String,
    val errSavingsPercentageRange: String,
    val errSavingsFixedPositive: String,
    val errBudgetAmountPositive: String,
    val errCategoryBudgetIncomplete: String,
    val errCategorySelectionRequired: String,
    val errPinLengthMismatch: (Int) -> String,
    val errPinConfirmMismatch: String
) {
    fun themeName(theme: ThemePreference): String =
        SecurityStrings.forLanguage(
            if (backLabel == "Back") ReportLanguage.ENGLISH else ReportLanguage.URDU
        ).themeNameLabel(theme)

    fun themeDescription(theme: ThemePreference): String = when (theme) {
        ThemePreference.EMERALD_FINANCE -> if (backLabel == "Back") {
            "Warm ivory ledger paired with emerald wealth accents"
        } else {
            "زمردی مالی رنگوں کے ساتھ آرام دہ روشن انٹرفیس"
        }
        ThemePreference.ROYAL_BANKING -> if (backLabel == "Back") {
            "Deep institutional navy paired with brushed silver accents"
        } else {
            "گہرے شاہی نیلے اور سلور رنگ کا پروفیشنل انداز"
        }
        ThemePreference.BLACK_LUXE -> if (backLabel == "Back") {
            "Charcoal black vault with champagne gold highlights"
        } else {
            "چارکول سیاہ لگژری ڈارک تھیم اور شیمپین گولڈ جھلک"
        }
        ThemePreference.MODERN_MINIMAL -> if (backLabel == "Back") {
            "Warm beige surfaces paired with muted sage green clarity"
        } else {
            "گرم بیج اور سیج گرین کے ساتھ صاف سادہ ڈیزائن"
        }
        ThemePreference.DIGITAL_WEALTH -> if (backLabel == "Back") {
            "Deep indigo canvas with electric violet wealth accents"
        } else {
            "گہرے انڈیگو اور وائلٹ رنگوں کا جدید فنانس انداز"
        }
        else -> ""
    }

    fun walletTypeLabel(type: WalletType): String = if (backLabel == "Back") {
        type.displayName
    } else {
        when (type) {
            WalletType.CASH_IN_HAND -> "نقد رقم"
            WalletType.BANK_ACCOUNT -> "بینک اکاؤنٹ"
            WalletType.JAZZCASH -> "جاز کیش"
            WalletType.EASYPAISA -> "ایزی پیسہ"
            WalletType.SAVINGS_WALLET -> "بچت والٹ"
            WalletType.CUSTOM_WALLET -> "کسٹم والٹ"
        }
    }

    fun savingsRuleSummary(
        enabled: Boolean,
        mode: SavingsAllocationMode,
        method: SavingsCalculationMethod,
        percentage: Int,
        fixedRupees: Long,
        currencySymbol: String
    ): String {
        if (!enabled) return if (backLabel == "Back") "Manual savings only" else "صرف دستی بچت"
        val valuePart = if (method == SavingsCalculationMethod.PERCENTAGE) {
            "$percentage%"
        } else {
            "$currencySymbol $fixedRupees"
        }
        val modePart = if (backLabel == "Back") mode.label else {
            if (mode == SavingsAllocationMode.AUTOMATIC) "خودکار" else "تصدیق کے ساتھ"
        }
        return if (backLabel == "Back") {
            "$valuePart on new income ($modePart)"
        } else {
            "نئی آمدنی پر $valuePart ($modePart)"
        }
    }
}

object OnboardingStrings {
    fun forLanguage(language: ReportLanguage): OnboardingLocalizedStrings = when (language) {
        ReportLanguage.ENGLISH -> english()
        ReportLanguage.URDU -> urdu()
    }

    private fun english() = OnboardingLocalizedStrings(
        stepCounterLabel = { step, total -> "Step $step of $total" },
        backLabel = "Back",
        skipLabel = "Skip",
        continueLabel = "Continue",
        saveAndContinueLabel = "Save & Continue",
        offlineBadgeLabel = "100% Offline",

        welcomeHeadline = "Private Offline Personal Finance",
        welcomeSubtitle = "HisabKitab keeps every rupee, wallet, goal, and budget locally on your phone with zero cloud accounts.",
        welcomeGetStarted = "Get Started",
        welcomePillars = listOf(
            OnboardingPillarCopy("income", "Income", "Record salaries, freelance projects, business earnings, and custom income sources."),
            OnboardingPillarCopy("expenses", "Expenses", "Track daily spending across categories with clear history and filters."),
            OnboardingPillarCopy("savings", "Savings", "Build dedicated savings goals and reserve part of new income automatically."),
            OnboardingPillarCopy("budgets", "Budgets", "Control monthly and category spending limits with proactive threshold alerts."),
            OnboardingPillarCopy("wallets", "Wallets", "Organize Cash in Hand, Bank Accounts, JazzCash, Easypaisa, and Savings vaults."),
            OnboardingPillarCopy("pocket_money", "Pocket Money", "Ring-fence personal allowance and sub-wallets separately from main bills.")
        ),

        languageTitle = "Choose Your Language",
        languageSubtitle = "Switch between English (LTR) and Urdu (RTL). Layout direction updates immediately.",
        englishTitle = "English",
        englishSubtitle = "Left-to-Right (LTR) financial labels",
        urduTitle = "اردو (Urdu)",
        urduSubtitle = "Right-to-Left (RTL) مکمل اردو تجربہ",
        languagePreviewHeading = "Live Interface Preview",
        languagePreviewSampleTitle = "Monthly Cash Flow",
        languagePreviewSampleBody = "All balances, reports, and reminders stay private on your device.",
        languageRtlBadge = "LTR Active",

        themeTitle = "Select Your Theme",
        themeSubtitle = "Pick an executive palette crafted for daytime clarity or dark-room focus.",
        themePreviewBalanceLabel = "Net Worth",
        themePreviewIncomeLabel = "Income",
        themePreviewExpenseLabel = "Expenses",

        currencyDateTitle = "Currency & Date Format",
        currencyDateSubtitle = "Pakistani Rupee (PKR) is ready by default. Choose your preferred date style.",
        currencySectionTitle = "Ledger Currency",
        currencyDefaultBadge = "PKR Default",
        dateFormatSectionTitle = "Date Display Format",
        dateFormatPreviewTitle = "Formatted Sample",

        walletTitle = "Set Up Your First Wallet",
        walletSubtitle = "Create a starting wallet or skip and add wallets anytime later.",
        walletTypeLabel = "Wallet Type",
        walletNameLabel = "Wallet Name",
        walletOpeningBalanceLabel = "Opening Balance (Optional)",
        walletOpeningBalanceHint = "0",
        walletNotIncomeNoticeTitle = "Opening balance is NOT recorded as income",
        walletNotIncomeNoticeBody = "Opening balance reflects money you already hold today, keeping your monthly income totals accurate.",
        walletExistingNotice = { count ->
            "You already have $count wallet(s). Saving here adds or updates your setup wallet without deleting existing ones."
        },

        savingsTitle = "Plan Your Savings",
        savingsSubtitle = "Optional: define a savings goal or income allocation rule. No money is transferred yet.",
        savingsGoalNameLabel = "Goal Name (e.g., Emergency Fund)",
        savingsGoalTargetLabel = "Target Amount",
        savingsGoalDeadlineLabel = "Target Date (Optional)",
        savingsGoalNoDeadline = "No deadline selected",
        savingsChooseDateLabel = "Pick Date",
        savingsClearDateLabel = "Clear",
        savingsAutoRuleToggle = "Set Aside Part of New Income",
        savingsAutoRuleSubtitle = "Applies only when you record future income transactions.",
        savingsModeLabel = "Allocation Mode",
        savingsModeAutomatic = "Automatic",
        savingsModeConfirmation = "Ask First",
        savingsMethodLabel = "Calculation Method",
        savingsMethodPercentage = "Percentage (%)",
        savingsMethodFixed = "Fixed Amount",
        savingsPercentageLabel = "Percentage of Income (1–100%)",
        savingsFixedLabel = "Fixed Savings Amount",
        savingsNotContributionNotice = "Creating a goal sets your target only — zero savings contributions are recorded.",

        budgetTitle = "Set Monthly Budgets",
        budgetSubtitle = "Optional: set a monthly overall spending cap, category budget, and threshold alerts.",
        budgetMonthlyAmountLabel = "Monthly Overall Budget (Optional)",
        budgetMonthlyHint = "Leave blank to skip overall cap",
        budgetCategoryToggle = "Also create a Category Budget",
        budgetCategoryNameLabel = "Category Budget Name",
        budgetCategoryAmountLabel = "Monthly Category Limit",
        budgetCategoryPickerLabel = "Expense Categories",
        budgetAlertsLabel = "Alert Thresholds",
        budgetExceededAlertsToggle = "Alert when budget exceeds 100%",
        budgetNotExpenseNotice = "Setting a budget creates spending limits only — zero expense records are created.",

        securityTitle = "Protect With App Lock",
        securitySubtitle = "Optional: set a 4–8 digit PIN with PBKDF2 hashing stored exclusively in local security storage.",
        securityAlreadyConfiguredTitle = "App Lock PIN Already Active",
        securityAlreadyConfiguredBody = "Your existing device PIN stays untouched. Manage PIN changes anytime in Security Settings.",
        securityPinLengthLabel = "PIN Length",
        securityPinDigitsLabel = { digits -> "$digits Digits" },
        securityPinLabel = "Enter PIN",
        securityConfirmPinLabel = "Confirm PIN",
        securityShowPin = "Show",
        securityHidePin = "Hide",
        securityFingerprintToggle = "Enable Fingerprint Unlock",
        securityFingerprintHardwareAvailable = "Fingerprint hardware & enrollment detected on this device.",
        securityFingerprintUnavailable = "Fingerprint sensor unavailable or not enrolled on this device.",
        securityPinFallbackExplanation = "Biometric unlock always uses your PIN as secure fallback if hardware fails or reboots.",

        dashboardTitle = "Choose Dashboard Layout",
        dashboardSubtitle = "Select an existing saved layout. You can reorder cards, hide metrics, or create new layouts later.",
        dashboardLayoutsLabel = "Saved Dashboard Layouts",
        dashboardCustomizeLaterNotice = "You can customize visible cards and order anytime from Dashboard Customization or Home.",
        dashboardDefaultBadge = "Default",

        completionTitle = "You Are All Set!",
        completionSubtitle = "Review your local setup below. Every financial record stays private on this Android device.",
        completionFinishButton = "Finish Setup",
        completionSummaryHeading = "Setup Summary",
        summaryLanguageLabel = "Language",
        summaryThemeLabel = "Theme",
        summaryCurrencyDateLabel = "Currency & Date",
        summaryWalletLabel = "Wallet",
        summarySavingsLabel = "Savings",
        summaryBudgetLabel = "Budgets",
        summarySecurityLabel = "Security",
        summaryDashboardLabel = "Dashboard Layout",
        summarySkippedValue = "Skipped (Configure anytime in app)",
        summaryExistingLockKept = "Existing App Lock kept",
        summaryPinAndBiometricValue = "PIN + Fingerprint Unlock enabled",
        summaryPinOnlyValue = "PIN App Lock enabled",

        errEmptyWalletName = "Enter a wallet name or tap Skip to continue without creating one.",
        errNegativeOpeningBalance = "Opening balance cannot be negative.",
        errGoalNameRequired = "Enter a name for your savings goal.",
        errGoalTargetPositive = "Goal target amount must be greater than zero.",
        errSavingsPercentageRange = "Savings percentage must be between 1% and 100%.",
        errSavingsFixedPositive = "Fixed savings amount must be greater than zero.",
        errBudgetAmountPositive = "Budget amount must be greater than zero.",
        errCategoryBudgetIncomplete = "Enter a name and positive limit for your category budget.",
        errCategorySelectionRequired = "Select at least one expense category.",
        errPinLengthMismatch = { len -> "Enter a valid $len-digit numeric PIN." },
        errPinConfirmMismatch = "PIN confirmation does not match."
    )

    private fun urdu() = OnboardingLocalizedStrings(
        stepCounterLabel = { step, total -> "مرحلہ $step از $total" },
        backLabel = "واپس",
        skipLabel = "چھوڑیں",
        continueLabel = "جاری رکھیں",
        saveAndContinueLabel = "محفوظ کریں اور آگے بڑھیں",
        offlineBadgeLabel = "100% آف لائن",

        welcomeHeadline = "آپ کا نجی آف لائن مالیاتی ریکارڈ",
        welcomeSubtitle = "حساب کتاب آپ کے تمام روپے، والٹس، بچت اور بجٹ صرف آپ کے فون پر محفوظ رکھتا ہے — بغیر کسی کلاؤڈ یا لاگ ان کے۔",
        welcomeGetStarted = "شروع کریں",
        welcomePillars = listOf(
            OnboardingPillarCopy("income", "آمدنی (Income)", "تنخواہ، فری لانسنگ، کاروبار اور ذاتی آمدنی کے ذرائع درج کریں۔"),
            OnboardingPillarCopy("expenses", "اخراجات (Expenses)", "روزمرہ اخراجات کو کیٹیگری کے مطابق واضح ریکارڈ کے ساتھ ٹریک کریں۔"),
            OnboardingPillarCopy("savings", "بچت (Savings)", "بچت کے اہداف بنائیں اور نئی آمدنی کا ایک حصہ خودکار یا تصدیق سے محفوظ کریں۔"),
            OnboardingPillarCopy("budgets", "بجٹ (Budgets)", "ماہانہ اور کیٹیگری بجٹ طے کریں اور حد کے قریب پہنچنے پر الرٹ پائیں۔"),
            OnboardingPillarCopy("wallets", "والٹس (Wallets)", "نقد رقم، بینک اکاؤنٹ، جاز کیش، ایزی پیسہ اور بچت والٹس منظم کریں۔"),
            OnboardingPillarCopy("pocket_money", "پاکٹ منی (Pocket Money)", "ذاتی جیب خرچ اور ذیلی والٹس کو مرکزی اخراجات سے الگ رکھیں۔")
        ),

        languageTitle = "اپنی زبان منتخب کریں",
        languageSubtitle = "انگریزی (LTR) یا اردو (RTL) منتخب کریں۔ لے آؤٹ کی سمت فوری تبدیل ہوگی۔",
        englishTitle = "English",
        englishSubtitle = "بائیں سے دائیں (LTR) انگریزی انٹرفیس",
        urduTitle = "اردو (Urdu)",
        urduSubtitle = "دائیں سے بائیں (RTL) مکمل اردو انٹرفیس",
        languagePreviewHeading = "لائیو انٹرفیس پیش نظارہ",
        languagePreviewSampleTitle = "ماہانہ کیش فلو",
        languagePreviewSampleBody = "آپ کا تمام مالی ریکارڈ، رپورٹس اور یاددہانیاں صرف آپ کے فون پر رہتی ہیں۔",
        languageRtlBadge = "RTL فعال",

        themeTitle = "تھیم منتخب کریں",
        themeSubtitle = "دن کی روشنی یا ڈارک موڈ کے لیے موزوں پیشہ ورانہ رنگ منتخب کریں۔",
        themePreviewBalanceLabel = "کل اثاثہ",
        themePreviewIncomeLabel = "آمدنی",
        themePreviewExpenseLabel = "اخراجات",

        currencyDateTitle = "کرنسی اور تاریخ کا انداز",
        currencyDateSubtitle = "پاکستانی روپیہ (PKR) بطور ڈیفالٹ فعال ہے۔ اپنا پسندیدہ تاریخ فارمیٹ منتخب کریں۔",
        currencySectionTitle = "بنیادی کرنسی",
        currencyDefaultBadge = "PKR ڈیفالٹ",
        dateFormatSectionTitle = "تاریخ دکھانے کا انداز",
        dateFormatPreviewTitle = "نمونہ تاریخ",

        walletTitle = "اپنا پہلا والٹ بنائیں",
        walletSubtitle = "ابتدائی والٹ شامل کریں یا چھوڑیں اور بعد میں کسی بھی وقت بنائیں۔",
        walletTypeLabel = "والٹ کی قسم",
        walletNameLabel = "والٹ کا نام",
        walletOpeningBalanceLabel = "ابتدائی بیلنس (اختیاری)",
        walletOpeningBalanceHint = "0",
        walletNotIncomeNoticeTitle = "ابتدائی بیلنس کو آمدنی شمار نہیں کیا جاتا",
        walletNotIncomeNoticeBody = "ابتدائی بیلنس صرف وہ رقم ہے جو آپ کے پاس پہلے سے موجود ہے تاکہ ماہانہ آمدنی درست رہے۔",
        walletExistingNotice = { count ->
            "آپ کے پاس پہلے سے $count والٹ موجود ہیں۔ یہاں محفوظ کرنے سے پرانے والٹس متاثر نہیں ہوں گے۔"
        },

        savingsTitle = "بچت کی منصوبہ بندی",
        savingsSubtitle = "اختیاری: بچت کا ہدف یا آمدنی سے بچت کا اصول طے کریں۔ ابھی کوئی رقم منتقل نہیں ہوگی۔",
        savingsGoalNameLabel = "ہدف کا نام (مثلاً ایمرجنسی فنڈ)",
        savingsGoalTargetLabel = "ہدف کی رقم",
        savingsGoalDeadlineLabel = "مطلوبہ تاریخ (اختیاری)",
        savingsGoalNoDeadline = "کوئی تاریخ منتخب نہیں",
        savingsChooseDateLabel = "تاریخ چنیں",
        savingsClearDateLabel = "صاف کریں",
        savingsAutoRuleToggle = "نئی آمدنی سے بچت الگ کریں",
        savingsAutoRuleSubtitle = "صرف آئندہ درج کی جانے والی آمدنی پر لاگو ہوگا۔",
        savingsModeLabel = "طریقہ کار",
        savingsModeAutomatic = "خودکار",
        savingsModeConfirmation = "پہلے پوچھیں",
        savingsMethodLabel = "حساب کا طریقہ",
        savingsMethodPercentage = "فیصد (%)",
        savingsMethodFixed = "مقررہ رقم",
        savingsPercentageLabel = "آمدنی کا فیصد (1–100%)",
        savingsFixedLabel = "مقررہ بچت رقم",
        savingsNotContributionNotice = "ہدف بنانے سے کوئی لین دین یا بچت کٹوتی خود بخود درج نہیں ہوتی۔",

        budgetTitle = "ماہانہ بجٹ مقرر کریں",
        budgetSubtitle = "اختیاری: ماہانہ مجموعی بجٹ، کیٹیگری بجٹ اور الرٹ فیصد منتخب کریں۔",
        budgetMonthlyAmountLabel = "ماہانہ مجموعی بجٹ (اختیاری)",
        budgetMonthlyHint = "خالی چھوڑیں اگر مجموعی حد نہیں رکھنی",
        budgetCategoryToggle = "کیٹیگری بجٹ بھی بنائیں",
        budgetCategoryNameLabel = "کیٹیگری بجٹ کا نام",
        budgetCategoryAmountLabel = "ماہانہ کیٹیگری حد",
        budgetCategoryPickerLabel = "اخراجات کی کیٹیگریز",
        budgetAlertsLabel = "الرٹ کی حدود",
        budgetExceededAlertsToggle = "100% سے تجاوز پر الرٹ دیں",
        budgetNotExpenseNotice = "بجٹ بنانے سے صرف حد مقرر ہوتی ہے — کوئی خرچ درج نہیں ہوتا۔",

        securityTitle = "ایپ لاک سے محفوظ بنائیں",
        securitySubtitle = "اختیاری: 4 سے 8 ہندسوں کا PIN سیٹ کریں جو PBKDF2 ہیشنگ کے ساتھ محفوظ رہتا ہے۔",
        securityAlreadyConfiguredTitle = "ایپ لاک PIN پہلے سے فعال ہے",
        securityAlreadyConfiguredBody = "آپ کا موجودہ PIN محفوظ ہے۔ تبدیلی کے لیے سیکیورٹی سیٹنگز استعمال کریں۔",
        securityPinLengthLabel = "PIN کی لمبائی",
        securityPinDigitsLabel = { digits -> "$digits ہندسے" },
        securityPinLabel = "PIN درج کریں",
        securityConfirmPinLabel = "PIN کی تصدیق کریں",
        securityShowPin = "دکھائیں",
        securityHidePin = "چھپائیں",
        securityFingerprintToggle = "فنگر پرنٹ ان لاک فعال کریں",
        securityFingerprintHardwareAvailable = "اس ڈیوائس پر فنگر پرنٹ سینسر دستیاب اور فعال ہے۔",
        securityFingerprintUnavailable = "اس ڈیوائس پر فنگر پرنٹ دستیاب یا رجسٹرڈ نہیں ہے۔",
        securityPinFallbackExplanation = "بایومیٹرک ناکامی یا فون ری اسٹارٹ پر آپ کا PIN ہمیشہ محفوظ متبادل کے طور پر کام کرے گا۔",

        dashboardTitle = "ڈیش بورڈ لے آؤٹ منتخب کریں",
        dashboardSubtitle = "موجودہ محفوظ لے آؤٹ میں سے منتخب کریں۔ آپ بعد میں کارڈز ترتیب یا ترمیم کر سکتے ہیں۔",
        dashboardLayoutsLabel = "محفوظ ڈیش بورڈ لے آؤٹس",
        dashboardCustomizeLaterNotice = "آپ کسی بھی وقت ڈیش بورڈ کسٹمائزیشن سے کارڈز چھپا یا ترتیب بدل سکتے ہیں۔",
        dashboardDefaultBadge = "ڈیفالٹ",

        completionTitle = "سیٹ اپ مکمل ہو گیا!",
        completionSubtitle = "نیچے اپنے انتخاب کا خلاصہ دیکھیں۔ آپ کا تمام مالی ریکارڈ صرف اسی ڈیوائس پر محفوظ رہے گا۔",
        completionFinishButton = "سیٹ اپ مکمل کریں",
        completionSummaryHeading = "سیٹ اپ کا خلاصہ",
        summaryLanguageLabel = "زبان",
        summaryThemeLabel = "تھیم",
        summaryCurrencyDateLabel = "کرنسی اور تاریخ",
        summaryWalletLabel = "والٹ",
        summarySavingsLabel = "بچت",
        summaryBudgetLabel = "بجٹ",
        summarySecurityLabel = "سیکیورٹی",
        summaryDashboardLabel = "ڈیش بورڈ لے آؤٹ",
        summarySkippedValue = "چھوڑ دیا گیا (بعد میں ترتیب دیں)",
        summaryExistingLockKept = "موجودہ ایپ لاک برقرار رکھا گیا",
        summaryPinAndBiometricValue = "PIN اور فنگر پرنٹ لاک فعال",
        summaryPinOnlyValue = "PIN ایپ لاک فعال",

        errEmptyWalletName = "والٹ کا نام درج کریں یا بغیر والٹ بنائے آگے بڑھنے کے لیے چھوڑیں دبائیں۔",
        errNegativeOpeningBalance = "ابتدائی بیلنس منفی نہیں ہو سکتا۔",
        errGoalNameRequired = "بچت کے ہدف کا نام درج کریں۔",
        errGoalTargetPositive = "ہدف کی رقم صفر سے زیادہ ہونی چاہیے۔",
        errSavingsPercentageRange = "بچت کا فیصد 1% سے 100% کے درمیان ہونا چاہیے۔",
        errSavingsFixedPositive = "مقررہ بچت رقم صفر سے زیادہ ہونی چاہیے۔",
        errBudgetAmountPositive = "بجٹ کی رقم صفر سے زیادہ ہونی چاہیے۔",
        errCategoryBudgetIncomplete = "کیٹیگری بجٹ کا نام اور درست رقم درج کریں۔",
        errCategorySelectionRequired = "کم از کم ایک اخراجاتی کیٹیگری منتخب کریں۔",
        errPinLengthMismatch = { len -> "براہ کرم $len ہندسوں کا درست عددی PIN درج کریں۔" },
        errPinConfirmMismatch = "PIN کی تصدیق میل نہیں کھاتی۔"
    )
}
