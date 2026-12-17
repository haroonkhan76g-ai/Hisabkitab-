package com.hisabkitab.app.models

import com.hisabkitab.app.settings.DateFormatPreference
import com.hisabkitab.app.settings.ThemePreference

enum class OnboardingStep(
    val stepNumber: Int,
    val isOptional: Boolean
) {
    WELCOME(stepNumber = 1, isOptional = false),
    LANGUAGE(stepNumber = 2, isOptional = false),
    THEME(stepNumber = 3, isOptional = false),
    CURRENCY_DATE(stepNumber = 4, isOptional = false),
    WALLET(stepNumber = 5, isOptional = true),
    SAVINGS(stepNumber = 6, isOptional = true),
    BUDGET(stepNumber = 7, isOptional = true),
    SECURITY(stepNumber = 8, isOptional = true),
    DASHBOARD(stepNumber = 9, isOptional = true),
    COMPLETION(stepNumber = 10, isOptional = false);

    fun previous(): OnboardingStep? =
        entries.getOrNull(ordinal - 1)

    fun next(): OnboardingStep? =
        entries.getOrNull(ordinal + 1)

    companion object {
        val TOTAL_STEPS: Int = entries.size

        fun fromOrdinal(ordinal: Int): OnboardingStep =
            entries.getOrElse(ordinal.coerceIn(0, entries.lastIndex)) { WELCOME }
    }
}

/**
 * Persists non-sensitive onboarding draft inputs and created Room entity IDs so that
 * interrupted onboarding can resume cleanly without duplicating wallets, goals, budgets,
 * or dashboard layouts. Raw PIN digits are intentionally excluded and held only in memory.
 */
data class OnboardingProgressDraft(
    val currentStep: OnboardingStep = OnboardingStep.WELCOME,
    val hasStarted: Boolean = false,
    val createdWalletId: Long? = null,
    val walletName: String = "",
    val walletNameUserEdited: Boolean = false,
    val walletType: WalletType = WalletType.CASH_IN_HAND,
    val walletOpeningBalanceRupees: String = "",
    val walletSkipped: Boolean = false,
    val createdGoalId: Long? = null,
    val savingsGoalName: String = "",
    val savingsGoalTargetRupees: String = "",
    val savingsGoalDeadlineMillis: Long? = null,
    val savingsAutoAllocationEnabled: Boolean = false,
    val savingsAllocationMode: SavingsAllocationMode = SavingsAllocationMode.CONFIRMATION,
    val savingsCalculationMethod: SavingsCalculationMethod = SavingsCalculationMethod.PERCENTAGE,
    val savingsPercentage: String = "10",
    val savingsFixedRupees: String = "5000",
    val savingsConfiguredInOnboarding: Boolean = false,
    val savingsSkipped: Boolean = false,
    val createdOverallBudgetId: Long? = null,
    val createdCategoryBudgetId: Long? = null,
    val monthlyBudgetAmountRupees: String = "",
    val enableCategoryBudget: Boolean = false,
    val categoryBudgetName: String = "",
    val categoryBudgetAmountRupees: String = "",
    val selectedBudgetCategoryIds: Set<Long> = emptySet(),
    val budgetAlertThresholds: List<Int> = listOf(50, 75, 90, 100),
    val budgetExceededAlertsEnabled: Boolean = true,
    val budgetAlertsCustomizedInOnboarding: Boolean = false,
    val budgetSkipped: Boolean = false,
    val securityConfiguredInOnboarding: Boolean = false,
    val securitySkipped: Boolean = false,
    val selectedDashboardLayoutId: String? = null,
    val dashboardSkipped: Boolean = false
)

data class OnboardingSummarySnapshot(
    val language: ReportLanguage,
    val themePreference: ThemePreference,
    val currency: CurrencyOption,
    val dateFormatPreference: DateFormatPreference,
    val configuredWalletName: String?,
    val configuredWalletOpeningBalanceRupees: Long?,
    val configuredGoalName: String?,
    val configuredGoalTargetRupees: Long?,
    val savingsAutoAllocationSummary: String?,
    val configuredOverallBudgetRupees: Long?,
    val configuredCategoryBudgetName: String?,
    val configuredCategoryBudgetRupees: Long?,
    val appLockConfigured: Boolean,
    val fingerprintEnabled: Boolean,
    val selectedLayoutName: String
)
