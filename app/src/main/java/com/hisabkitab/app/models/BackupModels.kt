package com.hisabkitab.app.models

import com.hisabkitab.app.settings.ThemePreference

object BackupConstants {
    const val APP_ID = "com.hisabkitab.app"
    const val FORMAT_IDENTIFIER = "HISABKITAB_BACKUP"
    const val CURRENT_FORMAT_VERSION = 1
    const val MIN_SUPPORTED_FORMAT_VERSION = 1
    const val CURRENT_DATABASE_VERSION = 9
    const val MIN_SUPPORTED_DATABASE_VERSION = 1
    const val MANIFEST_ENTRY_NAME = "manifest.json"
    const val BACKUP_FILE_EXTENSION = "zip"
    const val MAX_ENTRY_BYTES = 64L * 1024L * 1024L
    const val MAX_TOTAL_DECOMPRESSED_BYTES = 256L * 1024L * 1024L

    const val SECTION_SETTINGS = "payload/settings.json"
    const val SECTION_WALLETS = "payload/wallets.json"
    const val SECTION_CATEGORIES = "payload/categories.json"
    const val SECTION_INCOME_SOURCES = "payload/income_sources.json"
    const val SECTION_TRANSACTIONS = "payload/transactions.json"
    const val SECTION_SAVINGS_GOALS = "payload/savings_goals.json"
    const val SECTION_SAVINGS_SETTINGS = "payload/savings_settings.json"
    const val SECTION_SAVINGS_ACTIVITIES = "payload/savings_activities.json"
    const val SECTION_BUDGETS = "payload/budgets.json"
    const val SECTION_BUDGET_PERIODS = "payload/budget_periods.json"
    const val SECTION_BUDGET_SETTINGS = "payload/budget_settings.json"
    const val SECTION_BUDGET_ALERT_LOGS = "payload/budget_alert_logs.json"
    const val SECTION_BUDGET_EXPENSE_ASSIGNMENTS = "payload/budget_expense_assignments.json"
    const val SECTION_POCKET_MONEY_ACCOUNT = "payload/pocket_money_account.json"
    const val SECTION_POCKET_MONEY_SUB_WALLETS = "payload/pocket_money_sub_wallets.json"
    const val SECTION_POCKET_MONEY_SETTINGS = "payload/pocket_money_settings.json"
    const val SECTION_POCKET_MONEY_ACTIVITIES = "payload/pocket_money_activities.json"
    const val SECTION_RECURRING_SCHEDULES = "payload/recurring_transactions.json"
    const val SECTION_RECURRING_EXECUTIONS = "payload/recurring_executions.json"
    const val SECTION_RECURRING_SETTINGS = "payload/recurring_settings.json"
    const val SECTION_SAVED_REPORT_CONFIGS = "payload/saved_report_configurations.json"
    const val SECTION_GENERATED_REPORT_HISTORY = "payload/generated_report_history.json"
    const val SECTION_REPORT_PREFERENCES = "payload/report_preferences.json"
    const val SECTION_FINANCIAL_REMINDERS = "payload/financial_reminders.json"
    const val SECTION_NOTIFICATION_PREFERENCES = "payload/notification_preferences.json"

    val REQUIRED_SECTIONS: List<String> = listOf(
        SECTION_SETTINGS,
        SECTION_WALLETS,
        SECTION_CATEGORIES,
        SECTION_INCOME_SOURCES,
        SECTION_TRANSACTIONS,
        SECTION_SAVINGS_GOALS,
        SECTION_SAVINGS_SETTINGS,
        SECTION_SAVINGS_ACTIVITIES,
        SECTION_BUDGETS,
        SECTION_BUDGET_PERIODS,
        SECTION_BUDGET_SETTINGS,
        SECTION_BUDGET_ALERT_LOGS,
        SECTION_BUDGET_EXPENSE_ASSIGNMENTS,
        SECTION_POCKET_MONEY_ACCOUNT,
        SECTION_POCKET_MONEY_SUB_WALLETS,
        SECTION_POCKET_MONEY_SETTINGS,
        SECTION_POCKET_MONEY_ACTIVITIES,
        SECTION_RECURRING_SCHEDULES,
        SECTION_RECURRING_EXECUTIONS,
        SECTION_RECURRING_SETTINGS,
        SECTION_SAVED_REPORT_CONFIGS,
        SECTION_GENERATED_REPORT_HISTORY,
        SECTION_REPORT_PREFERENCES
    )

    val OPTIONAL_SECTIONS: List<String> = listOf(
        SECTION_FINANCIAL_REMINDERS,
        SECTION_NOTIFICATION_PREFERENCES
    )
}

enum class BackupVerificationStatus(val label: String) {
    VERIFIED("Verified"),
    CORRUPTED("Corrupted"),
    UNSUPPORTED_VERSION("Unsupported Version"),
    UNAVAILABLE("File Unavailable"),
    FAILED("Verification Failed")
}

enum class BackupErrorReason {
    FILE_UNREADABLE,
    INVALID_ARCHIVE,
    MISSING_MANIFEST,
    CORRUPTED_CHECKSUM,
    INCOMPLETE_BACKUP,
    UNSUPPORTED_VERSION,
    SCHEMA_MISMATCH,
    INVALID_DATA_OR_FOREIGN_KEY,
    DATABASE_FAILURE,
    WRITE_FAILED
}

data class BackupSectionMetadata(
    val path: String,
    val recordCount: Int,
    val sha256: String
)

data class BackupManifest(
    val appId: String = BackupConstants.APP_ID,
    val format: String = BackupConstants.FORMAT_IDENTIFIER,
    val backupFormatVersion: Int = BackupConstants.CURRENT_FORMAT_VERSION,
    val appVersionName: String,
    val appVersionCode: Int,
    val sourceDatabaseVersion: Int = BackupConstants.CURRENT_DATABASE_VERSION,
    val createdAtMillis: Long,
    val encrypted: Boolean = false,
    val securityNote: String = "Unencrypted ZIP archive protected with SHA-256 integrity verification. No PINs or biometric templates are included.",
    val hadBiometricPreferenceEnabled: Boolean = false,
    val payloadAggregateSha256: String,
    val sections: List<BackupSectionMetadata>
) {
    val totalRecordCount: Int
        get() = sections.sumOf { it.recordCount }
}

data class BackupUserSettingsSnapshot(
    val hasCompletedOnboarding: Boolean,
    val themePreference: ThemePreference,
    val currencyCode: String,
    val financialYearStartMonth: Int,
    val biometricPreferenceExcluded: Boolean = true,
    val dateFormatPreference: com.hisabkitab.app.settings.DateFormatPreference =
        com.hisabkitab.app.settings.DateFormatPreference.DD_MMM_YYYY,
    val appearanceMode: com.hisabkitab.app.settings.AppearanceMode =
        com.hisabkitab.app.settings.AppearanceMode.SYSTEM,
    val textSizePreference: com.hisabkitab.app.settings.TextSizePreference =
        com.hisabkitab.app.settings.TextSizePreference.DEFAULT,
    val interfaceDensity: com.hisabkitab.app.settings.InterfaceDensityPreference =
        com.hisabkitab.app.settings.InterfaceDensityPreference.COMFORTABLE,
    val reducedAnimations: Boolean = false
)

data class BackupPayload(
    val userSettings: BackupUserSettingsSnapshot,
    val wallets: List<WalletEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val incomeSources: List<IncomeSourceEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val savingsSettings: SavingsSettingsEntity? = null,
    val savingsActivities: List<SavingsActivityEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val budgetPeriods: List<BudgetPeriodEntity> = emptyList(),
    val budgetSettings: BudgetSettingsEntity? = null,
    val budgetAlertLogs: List<BudgetAlertLogEntity> = emptyList(),
    val budgetExpenseAssignments: List<BudgetExpenseAssignmentEntity> = emptyList(),
    val pocketMoneyAccount: PocketMoneyAccountEntity? = null,
    val pocketMoneySubWallets: List<PocketMoneySubWalletEntity> = emptyList(),
    val pocketMoneySettings: PocketMoneySettingsEntity? = null,
    val pocketMoneyActivities: List<PocketMoneyActivityEntity> = emptyList(),
    val recurringSchedules: List<RecurringTransactionEntity> = emptyList(),
    val recurringExecutions: List<RecurringExecutionEntity> = emptyList(),
    val recurringSettings: RecurringSettingsEntity? = null,
    val savedReportConfigurations: List<SavedReportConfigurationEntity> = emptyList(),
    val generatedReportHistory: List<GeneratedReportHistoryEntity> = emptyList(),
    val reportPreferences: ReportPreferencesEntity? = null,
    val financialReminders: List<FinancialReminderRecord>? = null,
    val notificationPreferences: NotificationPreferences? = null
) {
    fun totalRecordCount(): Int =
        1 + // userSettings
            wallets.size +
            categories.size +
            incomeSources.size +
            transactions.size +
            savingsGoals.size +
            (if (savingsSettings != null) 1 else 0) +
            savingsActivities.size +
            budgets.size +
            budgetPeriods.size +
            (if (budgetSettings != null) 1 else 0) +
            budgetAlertLogs.size +
            budgetExpenseAssignments.size +
            (if (pocketMoneyAccount != null) 1 else 0) +
            pocketMoneySubWallets.size +
            (if (pocketMoneySettings != null) 1 else 0) +
            pocketMoneyActivities.size +
            recurringSchedules.size +
            recurringExecutions.size +
            (if (recurringSettings != null) 1 else 0) +
            savedReportConfigurations.size +
            generatedReportHistory.size +
            (if (reportPreferences != null) 1 else 0) +
            (financialReminders?.size ?: 0) +
            (if (notificationPreferences != null) 1 else 0)
}

data class BackupHistoryEntry(
    val id: String,
    val fileName: String,
    val destinationUri: String,
    val destinationLabel: String,
    val createdAtMillis: Long,
    val fileSizeBytes: Long,
    val backupFormatVersion: Int,
    val sourceDatabaseVersion: Int,
    val appVersionName: String,
    val payloadAggregateSha256: String,
    val totalRecordCount: Int,
    val walletCount: Int,
    val transactionCount: Int,
    val savingsGoalCount: Int,
    val budgetCount: Int,
    val recurringScheduleCount: Int,
    val financialReminderCount: Int = 0,
    val encrypted: Boolean = false,
    val verificationStatus: BackupVerificationStatus = BackupVerificationStatus.VERIFIED,
    val lastVerifiedAtMillis: Long = createdAtMillis,
    val statusMessage: String? = null
)

sealed interface BackupInspectionResult {
    data class Valid(
        val manifest: BackupManifest,
        val payload: BackupPayload,
        val fileSizeBytes: Long,
        val warnings: List<String>
    ) : BackupInspectionResult

    data class Invalid(
        val reason: BackupErrorReason,
        val verificationStatus: BackupVerificationStatus,
        val userMessage: String
    ) : BackupInspectionResult
}

sealed interface BackupCreateOutcome {
    data class Success(
        val entry: BackupHistoryEntry,
        val manifest: BackupManifest
    ) : BackupCreateOutcome

    data class Failure(
        val reason: BackupErrorReason,
        val userMessage: String
    ) : BackupCreateOutcome
}

sealed interface BackupRestoreOutcome {
    data class Success(
        val manifest: BackupManifest,
        val restoredRecordsCount: Int,
        val warnings: List<String>,
        val securityReconfigurationNotice: Boolean
    ) : BackupRestoreOutcome

    data class Failure(
        val reason: BackupErrorReason,
        val userMessage: String
    ) : BackupRestoreOutcome
}
