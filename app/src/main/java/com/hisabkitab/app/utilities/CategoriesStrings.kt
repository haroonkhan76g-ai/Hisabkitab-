package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.repositories.CatalogSectionKind

data class CategoriesLocalizedLabels(
    val screenTitle: String,
    val subtitle: String,
    val backLabel: String,
    val toggleLanguageLabel: String,
    val overviewTitle: String,
    val activeCountSummary: (Int, Int) -> String,
    val incomeCategoriesTab: String,
    val incomeSourcesTab: String,
    val expenseCategoriesTab: String,
    val searchPlaceholder: String,
    val clearSearchLabel: String,
    val filterAllLabel: String,
    val filterActiveLabel: String,
    val filterInactiveLabel: String,
    val predefinedBadge: String,
    val customBadge: String,
    val activeBadge: String,
    val inactiveBadge: String,
    val transactionsMetric: (Int) -> String,
    val recurringMetric: (Int) -> String,
    val budgetsMetric: (Int) -> String,
    val pocketMoneyMetric: (Int) -> String,
    val addItemLabel: (CatalogSectionKind) -> String,
    val editItemLabel: (CatalogSectionKind) -> String,
    val nameFieldLabel: String,
    val descriptionFieldLabel: String,
    val descriptionHint: String,
    val selectIconLabel: String,
    val selectColorLabel: String,
    val activeSwitchLabel: String,
    val activeSwitchHint: String,
    val saveLabel: String,
    val cancelLabel: String,
    val editActionDesc: String,
    val deleteActionDesc: String,
    val emptyTitle: String,
    val emptyBody: String,
    val safeDeleteTitle: String,
    val linkedUsageSummaryHeader: String,
    val noLinkedRecordsNote: String,
    val linkedWarningNote: String,
    val deactivateInsteadLabel: String,
    val reassignSectionTitle: String,
    val reassignHint: String,
    val reassignAndDeleteLabel: String,
    val keepSnapshotsDeleteLabel: String,
    val confirmDeleteNoLinksLabel: String,
    val snapshotNote: String
)

object CategoriesStrings {
    fun forLanguage(language: ReportLanguage): CategoriesLocalizedLabels = when (language) {
        ReportLanguage.ENGLISH -> CategoriesLocalizedLabels(
            screenTitle = "Categories & Sources",
            subtitle = "Manage income categories, income sources, and expense categories",
            backLabel = "Back",
            toggleLanguageLabel = "Toggle English / Urdu",
            overviewTitle = "Catalog Overview",
            activeCountSummary = { active, total -> "$active/$total active" },
            incomeCategoriesTab = "Income Categories",
            incomeSourcesTab = "Income Sources",
            expenseCategoriesTab = "Expense Categories",
            searchPlaceholder = "Search by name or note...",
            clearSearchLabel = "Clear search",
            filterAllLabel = "All",
            filterActiveLabel = "Active",
            filterInactiveLabel = "Inactive",
            predefinedBadge = "Predefined",
            customBadge = "Custom",
            activeBadge = "Active",
            inactiveBadge = "Inactive",
            transactionsMetric = { count -> if (count == 1) "1 transaction" else "$count transactions" },
            recurringMetric = { count -> "$count recurring" },
            budgetsMetric = { count -> "$count budgets" },
            pocketMoneyMetric = { count -> "$count pocket money" },
            addItemLabel = { kind ->
                when (kind) {
                    CatalogSectionKind.INCOME_CATEGORY -> "Add Income Category"
                    CatalogSectionKind.INCOME_SOURCE -> "Add Income Source"
                    CatalogSectionKind.EXPENSE_CATEGORY -> "Add Expense Category"
                }
            },
            editItemLabel = { kind ->
                when (kind) {
                    CatalogSectionKind.INCOME_CATEGORY -> "Edit Income Category"
                    CatalogSectionKind.INCOME_SOURCE -> "Edit Income Source"
                    CatalogSectionKind.EXPENSE_CATEGORY -> "Edit Expense Category"
                }
            },
            nameFieldLabel = "Name",
            descriptionFieldLabel = "Description (Optional)",
            descriptionHint = "e.g., Client consulting, monthly rent, employer name",
            selectIconLabel = "Icon",
            selectColorLabel = "Color",
            activeSwitchLabel = "Active in new entries",
            activeSwitchHint = "Inactive items are hidden from new forms while preserving past history & reports.",
            saveLabel = "Save",
            cancelLabel = "Cancel",
            editActionDesc = "Edit item",
            deleteActionDesc = "Delete item safely",
            emptyTitle = "No matching items",
            emptyBody = "Adjust your search or status filter, or add a custom item below.",
            safeDeleteTitle = "Safe Delete Options",
            linkedUsageSummaryHeader = "Linked Financial Records",
            noLinkedRecordsNote = "No transactions, budgets, or recurring schedules reference this item. Deleting will cleanly remove it.",
            linkedWarningNote = "This item is linked to existing financial history. Past amounts and wallet balances will never be altered.",
            deactivateInsteadLabel = "Deactivate Instead (Recommended)",
            reassignSectionTitle = "Reassign Linked Records & Delete",
            reassignHint = "Select an active replacement in the same section:",
            reassignAndDeleteLabel = "Reassign & Delete",
            keepSnapshotsDeleteLabel = "Delete (Keep Historical Names)",
            confirmDeleteNoLinksLabel = "Delete Item",
            snapshotNote = "Past transactions keep their recorded historical label intact even if this item is deleted."
        )

        ReportLanguage.URDU -> CategoriesLocalizedLabels(
            screenTitle = "زمرے اور آمدنی کے ذرائع",
            subtitle = "آمدنی کے زمرے، ذرائع اور اخراجات کے زمرے ترتیب دیں",
            backLabel = "واپس",
            toggleLanguageLabel = "انگریزی / اردو تبدیل کریں",
            overviewTitle = "مجموعی جائزہ",
            activeCountSummary = { active, total -> "$active/$total فعال" },
            incomeCategoriesTab = "آمدنی کے زمرے",
            incomeSourcesTab = "آمدنی کے ذرائع",
            expenseCategoriesTab = "اخراجات کے زمرے",
            searchPlaceholder = "نام یا تفصیل تلاش کریں...",
            clearSearchLabel = "تلاش صاف کریں",
            filterAllLabel = "تمام",
            filterActiveLabel = "فعال",
            filterInactiveLabel = "غیر فعال",
            predefinedBadge = "پہلے سے طے شدہ",
            customBadge = "ذاتی",
            activeBadge = "فعال",
            inactiveBadge = "غیر فعال",
            transactionsMetric = { count -> "$count لین دین" },
            recurringMetric = { count -> "$count بار بار" },
            budgetsMetric = { count -> "$count بجٹ" },
            pocketMoneyMetric = { count -> "$count جیب خرچ" },
            addItemLabel = { kind ->
                when (kind) {
                    CatalogSectionKind.INCOME_CATEGORY -> "آمدنی کا زمرہ شامل کریں"
                    CatalogSectionKind.INCOME_SOURCE -> "آمدنی کا ذریعہ شامل کریں"
                    CatalogSectionKind.EXPENSE_CATEGORY -> "خرچ کا زمرہ شامل کریں"
                }
            },
            editItemLabel = { kind ->
                when (kind) {
                    CatalogSectionKind.INCOME_CATEGORY -> "آمدنی کا زمرہ ترمیم کریں"
                    CatalogSectionKind.INCOME_SOURCE -> "آمدنی کا ذریعہ ترمیم کریں"
                    CatalogSectionKind.EXPENSE_CATEGORY -> "خرچ کا زمرہ ترمیم کریں"
                }
            },
            nameFieldLabel = "نام",
            descriptionFieldLabel = "تفصیل (اختیاری)",
            descriptionHint = "مثلاً کلائنٹ، کرایہ، ملازمت یا کاروباری تفصیل",
            selectIconLabel = "آئیکن",
            selectColorLabel = "رنگ",
            activeSwitchLabel = "نئے اندراجات میں فعال",
            activeSwitchHint = "غیر فعال کرنے سے پرانا ریکارڈ اور رپورٹس محفوظ رہتی ہیں۔",
            saveLabel = "محفوظ کریں",
            cancelLabel = "منسوخ",
            editActionDesc = "ترمیم کریں",
            deleteActionDesc = "محفوظ حذف کریں",
            emptyTitle = "کوئی نتیجہ نہیں ملا",
            emptyBody = "تلاش یا فلٹر تبدیل کریں یا نیا آئٹم شامل کریں۔",
            safeDeleteTitle = "محفوظ حذف کرنے کے اختیارات",
            linkedUsageSummaryHeader = "منسلک مالی ریکارڈ",
            noLinkedRecordsNote = "اس سے کوئی لین دین یا بجٹ منسلک نہیں ہے۔ اسے آسانی سے حذف کیا جا سکتا ہے۔",
            linkedWarningNote = "یہ آئٹم ماضی کے ریکارڈ سے منسلک ہے۔ رقم اور والٹ بیلنس تبدیل نہیں ہوں گے۔",
            deactivateInsteadLabel = "حذف کے بجائے غیر فعال کریں (بہتر)",
            reassignSectionTitle = "متبادل منتخب کر کے حذف کریں",
            reassignHint = "اسی حصے میں ایک فعال متبادل منتخب کریں:",
            reassignAndDeleteLabel = "منتقل اور حذف کریں",
            keepSnapshotsDeleteLabel = "حذف کریں (پرانے نام محفوظ رہیں)",
            confirmDeleteNoLinksLabel = "حذف کریں",
            snapshotNote = "حذف کرنے کے بعد بھی پرانے لین دین پر تاریخی نام برقرار رہتا ہے۔"
        )
    }
}
