package com.hisabkitab.app.models

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TransactionType {
    INCOME,
    EXPENSE,
    SAVINGS_CONTRIBUTION,
    POCKET_MONEY
}

enum class WalletIcon(val label: String) {
    WALLET("Wallet"),
    CASH("Cash"),
    BANK("Bank"),
    MOBILE_WALLET("Mobile"),
    SAVINGS("Savings"),
    CARD("Card"),
    VAULT("Vault"),
    BRIEFCASE("Business")
}

enum class WalletColor(val label: String) {
    EMERALD("Emerald"),
    TEAL("Forest Teal"),
    CHAMPAGNE_GOLD("Champagne Gold"),
    MINT_JADE("Mint Jade"),
    CRIMSON_ROSE("Crimson"),
    SLATE_NAVY("Slate Navy"),
    WARM_BRONZE("Warm Bronze")
}

enum class WalletType(
    val displayName: String,
    val defaultIcon: WalletIcon,
    val defaultColor: WalletColor
) {
    CASH_IN_HAND("Cash in Hand", WalletIcon.CASH, WalletColor.EMERALD),
    BANK_ACCOUNT("Bank Account", WalletIcon.BANK, WalletColor.TEAL),
    JAZZCASH("JazzCash", WalletIcon.MOBILE_WALLET, WalletColor.CRIMSON_ROSE),
    EASYPAISA("Easypaisa", WalletIcon.MOBILE_WALLET, WalletColor.MINT_JADE),
    SAVINGS_WALLET("Savings Wallet", WalletIcon.SAVINGS, WalletColor.CHAMPAGNE_GOLD),
    CUSTOM_WALLET("Custom Wallet", WalletIcon.WALLET, WalletColor.SLATE_NAVY)
}

enum class CurrencyOption(
    val code: String,
    val symbol: String,
    val displayName: String
) {
    PKR("PKR", "Rs.", "Pakistani Rupee"),
    USD("USD", "$", "US Dollar"),
    EUR("EUR", "€", "Euro"),
    GBP("GBP", "£", "British Pound"),
    AED("AED", "AED", "UAE Dirham"),
    INR("INR", "₹", "Indian Rupee");

    companion object {
        fun fromCode(code: String): CurrencyOption =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PKR
    }
}

enum class SavingsGoalStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed")
}

enum class SavingsGoalIcon(val label: String) {
    SAVINGS("Savings"),
    PHONE("Phone"),
    LAPTOP("Laptop"),
    EDUCATION("Education"),
    EMERGENCY("Emergency"),
    TRAVEL("Travel"),
    SHOPPING("Purchase"),
    HOME("Home"),
    VEHICLE("Vehicle")
}

enum class SavingsAllocationMode(val label: String) {
    AUTOMATIC("Automatic"),
    CONFIRMATION("Confirmation")
}

enum class SavingsCalculationMethod(val label: String) {
    FIXED_AMOUNT("Fixed Amount"),
    PERCENTAGE("Percentage")
}

enum class SavingsTargetScope(val label: String) {
    GENERAL("General Savings"),
    GOAL("Specific Goal")
}

enum class SavingsActivityType(val label: String) {
    MANUAL_CONTRIBUTION("Savings Contribution"),
    AUTO_ALLOCATION("Auto Allocation"),
    GOAL_ALLOCATION("Goal Allocation"),
    GOAL_RELEASE("Goal Allocation Released"),
    WITHDRAWAL("Savings Withdrawal"),
    ALLOCATION_REVERSAL("Allocation Reversal")
}

enum class BudgetType(val label: String) {
    OVERALL("Overall Budget"),
    CATEGORY("Category Budget"),
    CUSTOM("Custom Budget")
}

enum class BudgetPeriodType(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CUSTOM_RANGE("Custom Date Range")
}

enum class BudgetRolloverMode(val label: String) {
    RESET("Reset"),
    CARRY_FORWARD("Carry Forward")
}

enum class BudgetOverlapMode(val label: String) {
    COUNT_EVERY_MATCHING("Count in Every Matching Budget"),
    COUNT_SINGLE_SELECTED("Count in One Selected Budget")
}

enum class BudgetStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed")
}

enum class BudgetIcon(val label: String) {
    PIE_CHART("Budget"),
    WALLET("Overall"),
    GROCERIES("Food"),
    BILLS("Bills"),
    TRANSPORT("Transport"),
    HOME("Housing"),
    HEALTH("Health"),
    SHOPPING("Shopping"),
    EDUCATION("Education"),
    DINING("Dining"),
    ENTERTAINMENT("Leisure"),
    PERSONAL_CARE("Personal"),
    STAR("Custom")
}

data class BudgetAlertThreshold(
    val percentage: Int,
    val isEnabled: Boolean = true
) {
    companion object {
        val DEFAULT_THRESHOLDS: List<BudgetAlertThreshold> = listOf(
            BudgetAlertThreshold(50, true),
            BudgetAlertThreshold(75, true),
            BudgetAlertThreshold(90, true),
            BudgetAlertThreshold(100, true)
        )

        fun parseCsv(raw: String): List<BudgetAlertThreshold> {
            val parsed = raw.split(",")
                .mapNotNull { token ->
                    val parts = token.trim().split(":")
                    val pct = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
                    if (pct !in 1..500) return@mapNotNull null
                    val enabled = parts.getOrNull(1)?.let { it == "1" || it.equals("true", true) } ?: true
                    BudgetAlertThreshold(percentage = pct, isEnabled = enabled)
                }
                .distinctBy { it.percentage }
                .sortedBy { it.percentage }
            return if (parsed.isEmpty()) DEFAULT_THRESHOLDS else parsed
        }

        fun toCsv(levels: List<BudgetAlertThreshold>): String =
            levels
                .filter { it.percentage in 1..500 }
                .distinctBy { it.percentage }
                .sortedBy { it.percentage }
                .joinToString(",") { "${it.percentage}:${if (it.isEnabled) 1 else 0}" }
    }
}

enum class ReportPeriodType(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CUSTOM_RANGE("Custom Range")
}

enum class ReportComparisonMode(val label: String) {
    NONE("No Comparison"),
    PREVIOUS_PERIOD("Previous Period"),
    CUSTOM_RANGE("Custom Comparison")
}

enum class ReportExportFormat(val label: String, val extension: String, val mimeType: String) {
    PDF("PDF Statement", "pdf", "application/pdf"),
    EXCEL("Excel Workbook", "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
}

enum class ReportLanguage(val label: String, val nativeLabel: String, val isRtl: Boolean) {
    ENGLISH("English", "English", false),
    URDU("Urdu", "اردو", true)
}

enum class ReportSection(val label: String) {
    OVERVIEW("Dashboard Overview"),
    INCOME("Income Reports"),
    EXPENSES("Expense Reports"),
    SAVINGS("Savings Reports"),
    BUDGETS("Budget Reports"),
    WALLETS("Wallet Reports"),
    POCKET_MONEY("Pocket Money Reports"),
    FINANCIAL_HEALTH("Financial Health & Score"),
    ANNUAL_SUMMARY("Annual Summary");

    companion object {
        fun parseCsv(csv: String): Set<ReportSection> {
            if (csv.isBlank()) return entries.toSet()
            val parsed = csv.split(",")
                .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
                .toSet()
            return parsed.ifEmpty { entries.toSet() }
        }

        fun toCsv(sections: Collection<ReportSection>): String =
            sections.distinct().joinToString(",") { it.name }
    }
}

enum class ReportScheduleFrequency(val label: String) {
    MANUAL("Manual"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

enum class ReportRetentionPolicy(val label: String, val maxAgeDays: Long?) {
    THREE_MONTHS("3 Months", 90L),
    SIX_MONTHS("6 Months", 180L),
    ONE_YEAR("1 Year", 365L),
    KEEP_FOREVER("Keep Forever", null)
}

@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["type"]),
        Index(value = ["name", "type"], unique = true),
        Index(value = ["isActive"])
    ]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val type: TransactionType,
    val iconKey: String = "category",
    val color: WalletColor = WalletColor.EMERALD,
    val isDefault: Boolean = false,
    val isPredefined: Boolean = false,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "income_sources",
    indices = [
        Index(value = ["name"], unique = true),
        Index(value = ["isActive"])
    ]
)
data class IncomeSourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val iconKey: String = "payments",
    val color: WalletColor = WalletColor.EMERALD,
    val description: String? = null,
    val isDefault: Boolean = false,
    val isPredefined: Boolean = false,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = WalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["walletId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = IncomeSourceEntity::class,
            parentColumns = ["id"],
            childColumns = ["incomeSourceId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["walletId"]),
        Index(value = ["categoryId"]),
        Index(value = ["incomeSourceId"]),
        Index(value = ["transactionDateMillis"]),
        Index(value = ["type"]),
        Index(value = ["isDeleted"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: TransactionType,
    val amountRupees: Long,
    val walletId: Long,
    val categoryId: Long? = null,
    val categoryName: String,
    val transactionDateMillis: Long,
    val description: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val deletedAtMillis: Long? = null,
    val incomeSourceId: Long? = null,
    val incomeSourceName: String? = null
)

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val walletType: WalletType = WalletType.CUSTOM_WALLET,
    val openingBalanceMinor: Long = 0L,
    val balanceMinor: Long = 0L,
    val icon: WalletIcon = WalletIcon.WALLET,
    val color: WalletColor = WalletColor.EMERALD,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isActive: Boolean = true
)

@Entity(
    tableName = "budgets",
    indices = [
        Index(value = ["status"]),
        Index(value = ["budgetType"]),
        Index(value = ["periodType"])
    ]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val budgetType: BudgetType,
    val amountRupees: Long,
    val periodType: BudgetPeriodType = BudgetPeriodType.MONTHLY,
    val startDateMillis: Long,
    val endDateMillis: Long? = null,
    val categoryIdsCsv: String = "",
    val excludedWalletIdsCsv: String = "",
    val rolloverMode: BudgetRolloverMode = BudgetRolloverMode.RESET,
    val overlapMode: BudgetOverlapMode = BudgetOverlapMode.COUNT_EVERY_MATCHING,
    val useFinancialYearForYearly: Boolean = true,
    val priorityOrder: Int = 0,
    val icon: BudgetIcon = BudgetIcon.PIE_CHART,
    val color: WalletColor = WalletColor.EMERALD,
    val description: String? = null,
    val status: BudgetStatus = BudgetStatus.ACTIVE,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "budget_periods",
    foreignKeys = [
        ForeignKey(
            entity = BudgetEntity::class,
            parentColumns = ["id"],
            childColumns = ["budgetId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["budgetId"]),
        Index(value = ["budgetId", "periodKey"], unique = true),
        Index(value = ["periodStartMillis"])
    ]
)
data class BudgetPeriodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val budgetId: Long,
    val periodKey: String,
    val periodLabel: String,
    val periodStartMillis: Long,
    val periodEndMillis: Long,
    val baseBudgetRupees: Long,
    val carriedForwardRupees: Long = 0L,
    val effectiveBudgetRupees: Long,
    val closedSpentRupees: Long? = null,
    val isClosed: Boolean = false,
    val closedAtMillis: Long? = null
)

@Entity(tableName = "budget_settings")
data class BudgetSettingsEntity(
    @PrimaryKey val id: Long = SINGLETON_ID,
    val defaultRolloverMode: BudgetRolloverMode = BudgetRolloverMode.RESET,
    val defaultOverlapMode: BudgetOverlapMode = BudgetOverlapMode.COUNT_EVERY_MATCHING,
    val defaultPeriodType: BudgetPeriodType = BudgetPeriodType.MONTHLY,
    val defaultExcludedWalletIdsCsv: String = "",
    val alertLevelsCsv: String = "50:1,75:1,90:1,100:1",
    val exceededAlertsEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    companion object {
        const val SINGLETON_ID = 1L
    }
}

@Entity(
    tableName = "budget_alert_logs",
    foreignKeys = [
        ForeignKey(
            entity = BudgetEntity::class,
            parentColumns = ["id"],
            childColumns = ["budgetId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["budgetId", "periodKey", "thresholdPercent"], unique = true),
        Index(value = ["budgetId"]),
        Index(value = ["triggeredAtMillis"])
    ]
)
data class BudgetAlertLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val budgetId: Long,
    val budgetName: String,
    val periodKey: String,
    val thresholdPercent: Int,
    val spentRupees: Long,
    val effectiveLimitRupees: Long,
    val actualPercent: Int,
    val message: String,
    val isRead: Boolean = false,
    val triggeredAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "budget_expense_assignments",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BudgetEntity::class,
            parentColumns = ["id"],
            childColumns = ["budgetId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["budgetId"])
    ]
)
data class BudgetExpenseAssignmentEntity(
    @PrimaryKey val transactionId: Long,
    val budgetId: Long,
    val assignedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "savings_goals",
    indices = [Index(value = ["status"])]
)
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val targetAmountRupees: Long,
    val savedAmountRupees: Long = 0L,
    val deadlineMillis: Long? = null,
    val icon: SavingsGoalIcon = SavingsGoalIcon.SAVINGS,
    val color: WalletColor = WalletColor.EMERALD,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val status: SavingsGoalStatus = SavingsGoalStatus.ACTIVE,
    val description: String? = null
)

@Entity(
    tableName = "savings_settings",
    foreignKeys = [
        ForeignKey(
            entity = SavingsGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["defaultGoalId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["defaultGoalId"])]
)
data class SavingsSettingsEntity(
    @PrimaryKey val id: Long = SINGLETON_ID,
    val overallTargetRupees: Long = 0L,
    val autoAllocationEnabled: Boolean = false,
    val allocationMode: SavingsAllocationMode = SavingsAllocationMode.CONFIRMATION,
    val calculationMethod: SavingsCalculationMethod = SavingsCalculationMethod.PERCENTAGE,
    val fixedAmountRupees: Long = 1000L,
    val percentage: Int = 10,
    val defaultTargetType: SavingsTargetScope = SavingsTargetScope.GENERAL,
    val defaultGoalId: Long? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    companion object {
        const val SINGLETON_ID = 1L
    }
}

@Entity(
    tableName = "savings_activities",
    foreignKeys = [
        ForeignKey(
            entity = WalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceWalletId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = WalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["destinationWalletId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = SavingsGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceTransactionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["activityType"]),
        Index(value = ["goalId"]),
        Index(value = ["activityDateMillis"]),
        Index(value = ["sourceWalletId"]),
        Index(value = ["destinationWalletId"]),
        Index(value = ["sourceTransactionId"])
    ]
)
data class SavingsActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val activityType: SavingsActivityType,
    val amountRupees: Long,
    val sourceWalletId: Long? = null,
    val destinationWalletId: Long? = null,
    val sourceWalletName: String? = null,
    val destinationWalletName: String? = null,
    val goalId: Long? = null,
    val goalName: String? = null,
    val sourceTransactionId: Long? = null,
    val activityDateMillis: Long,
    val description: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class FoundationOverview(
    val transactionCount: Int = 0,
    val walletCount: Int = 0,
    val activeWalletCount: Int = 0,
    val totalWalletBalanceMinor: Long = 0L,
    val availableBalanceRupees: Long = 0L,
    val savingsBalanceRupees: Long = 0L,
    val pocketMoneyBalanceRupees: Long = 0L,
    val totalIncomeRupees: Long = 0L,
    val totalExpenseRupees: Long = 0L,
    val budgetCount: Int = 0,
    val savingsGoalCount: Int = 0
) {
    val totalNetBalanceMinor: Long
        get() = totalWalletBalanceMinor + (pocketMoneyBalanceRupees * 100L)
}

data class TransactionWithWallet(
    val transaction: TransactionEntity,
    val walletName: String,
    val walletIcon: WalletIcon,
    val walletColor: WalletColor
)

@Entity(
    tableName = "saved_report_configurations",
    indices = [
        Index(value = ["updatedAtMillis"])
    ]
)
data class SavedReportConfigurationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sectionsCsv: String = ReportSection.toCsv(ReportSection.entries),
    val categoryIdsCsv: String = "",
    val incomeSourceIdsCsv: String = "",
    val walletIdsCsv: String = "",
    val periodType: ReportPeriodType = ReportPeriodType.MONTHLY,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null,
    val comparisonMode: ReportComparisonMode = ReportComparisonMode.PREVIOUS_PERIOD,
    val customCompareStartMillis: Long? = null,
    val customCompareEndMillis: Long? = null,
    val exportFormat: ReportExportFormat = ReportExportFormat.PDF,
    val reportLanguage: ReportLanguage = ReportLanguage.ENGLISH,
    val includePersonalDetails: Boolean = true,
    val statementTitle: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "generated_report_history",
    foreignKeys = [
        ForeignKey(
            entity = SavedReportConfigurationEntity::class,
            parentColumns = ["id"],
            childColumns = ["configurationId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["configurationId"]),
        Index(value = ["generatedAtMillis"]),
        Index(value = ["scheduleFrequency"]),
        Index(value = ["periodKey"])
    ]
)
data class GeneratedReportHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val configurationId: Long? = null,
    val title: String,
    val reportLanguage: ReportLanguage = ReportLanguage.ENGLISH,
    val exportFormat: ReportExportFormat = ReportExportFormat.PDF,
    val sectionsCsv: String = ReportSection.toCsv(ReportSection.entries),
    val periodLabel: String,
    val periodKey: String,
    val periodStartMillis: Long,
    val periodEndMillis: Long,
    val scheduleFrequency: ReportScheduleFrequency = ReportScheduleFrequency.MANUAL,
    val isAutoGenerated: Boolean = false,
    val filePath: String? = null,
    val fileSizeBytes: Long = 0L,
    val totalIncomeRupees: Long = 0L,
    val totalExpenseRupees: Long = 0L,
    val netSavingsRupees: Long = 0L,
    val healthScore: Int? = null,
    val summaryNote: String = "",
    val generatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "report_preferences")
data class ReportPreferencesEntity(
    @PrimaryKey val id: Long = SINGLETON_ID,
    val defaultLanguage: ReportLanguage = ReportLanguage.ENGLISH,
    val personalName: String = "",
    val defaultStatementTitle: String = "HisabKitab Financial Statement",
    val customLogoUri: String? = null,
    val showPersonalDetailsByDefault: Boolean = true,
    val retentionPolicy: ReportRetentionPolicy = ReportRetentionPolicy.ONE_YEAR,
    val dailySummaryEnabled: Boolean = false,
    val dailyHour: Int = 20,
    val dailyMinute: Int = 0,
    val weeklySummaryEnabled: Boolean = false,
    val weeklyDayOfWeek: Int = 1,
    val weeklyHour: Int = 20,
    val weeklyMinute: Int = 0,
    val monthlySummaryEnabled: Boolean = false,
    val monthlyDayOfMonth: Int = 1,
    val monthlyHour: Int = 9,
    val monthlyMinute: Int = 0,
    val yearlySummaryEnabled: Boolean = false,
    val yearlyHour: Int = 9,
    val yearlyMinute: Int = 0,
    val autoExportFormat: ReportExportFormat? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    companion object {
        const val SINGLETON_ID = 1L
    }
}
