package com.hisabkitab.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class HisabKitabDestination(val route: String) {
    data object Welcome : HisabKitabDestination("welcome")
    data object HomeDashboard : HisabKitabDestination("home_dashboard")
    data object Transactions : HisabKitabDestination("transactions")
    data object TransactionEditor : HisabKitabDestination("transaction_editor?transactionId={transactionId}&type={type}") {
        const val ARG_TRANSACTION_ID = "transactionId"
        const val ARG_TYPE = "type"
        const val NO_TRANSACTION_ID = -1L
        fun createAddRoute(type: com.hisabkitab.app.models.TransactionType = com.hisabkitab.app.models.TransactionType.EXPENSE): String =
            "transaction_editor?transactionId=$NO_TRANSACTION_ID&type=${type.name}"
        fun createEditRoute(transactionId: Long): String =
            "transaction_editor?transactionId=$transactionId&type=${com.hisabkitab.app.models.TransactionType.EXPENSE.name}"
    }
    data object Income : HisabKitabDestination("income")
    data object Expenses : HisabKitabDestination("expenses")
    data object Savings : HisabKitabDestination("savings")
    data object SavingsGoalDetails : HisabKitabDestination("savings_goal_details/{goalId}") {
        const val ARG_GOAL_ID = "goalId"
        fun createRoute(goalId: Long): String = "savings_goal_details/$goalId"
    }
    data object SavingsGoalEditor : HisabKitabDestination("savings_goal_editor?goalId={goalId}") {
        const val ARG_GOAL_ID = "goalId"
        const val NO_GOAL_ID = -1L
        fun createAddRoute(): String = "savings_goal_editor?goalId=$NO_GOAL_ID"
        fun createEditRoute(goalId: Long): String = "savings_goal_editor?goalId=$goalId"
    }
    data object SavingsContribution : HisabKitabDestination("savings_contribution?goalId={goalId}") {
        const val ARG_GOAL_ID = "goalId"
        const val NO_GOAL_ID = -1L
        fun createRoute(goalId: Long? = null): String =
            "savings_contribution?goalId=${goalId ?: NO_GOAL_ID}"
    }
    data object SavingsWithdrawal : HisabKitabDestination("savings_withdrawal?goalId={goalId}") {
        const val ARG_GOAL_ID = "goalId"
        const val NO_GOAL_ID = -1L
        fun createRoute(goalId: Long? = null): String =
            "savings_withdrawal?goalId=${goalId ?: NO_GOAL_ID}"
    }
    data object SavingsHistory : HisabKitabDestination("savings_history")
    data object PocketMoney : HisabKitabDestination("pocket_money")
    data object PocketMoneyAction : HisabKitabDestination("pocket_money_action?mode={mode}&subWalletId={subWalletId}") {
        const val ARG_MODE = "mode"
        const val ARG_SUB_WALLET_ID = "subWalletId"
        const val NO_SUB_WALLET_ID = -1L
        fun createRoute(mode: String, subWalletId: Long? = null): String =
            "pocket_money_action?mode=$mode&subWalletId=${subWalletId ?: NO_SUB_WALLET_ID}"
    }
    data object PocketMoneyHistory : HisabKitabDestination("pocket_money_history")
    data object Budgets : HisabKitabDestination("budgets")
    data object BudgetList : HisabKitabDestination("budget_list")
    data object BudgetDetails : HisabKitabDestination("budget_details/{budgetId}") {
        const val ARG_BUDGET_ID = "budgetId"
        fun createRoute(budgetId: Long): String = "budget_details/$budgetId"
    }
    data object BudgetEditor : HisabKitabDestination("budget_editor?budgetId={budgetId}&type={type}") {
        const val ARG_BUDGET_ID = "budgetId"
        const val ARG_TYPE = "type"
        const val NO_BUDGET_ID = -1L
        fun createAddRoute(type: com.hisabkitab.app.models.BudgetType = com.hisabkitab.app.models.BudgetType.CATEGORY): String =
            "budget_editor?budgetId=$NO_BUDGET_ID&type=${type.name}"
        fun createEditRoute(budgetId: Long): String =
            "budget_editor?budgetId=$budgetId&type=${com.hisabkitab.app.models.BudgetType.CATEGORY.name}"
    }
    data object BudgetSettings : HisabKitabDestination("budget_settings")
    data object Wallets : HisabKitabDestination("wallets")
    data object WalletDetails : HisabKitabDestination("wallet_details/{walletId}") {
        const val ARG_WALLET_ID = "walletId"
        fun createRoute(walletId: Long): String = "wallet_details/$walletId"
    }
    data object WalletEditor : HisabKitabDestination("wallet_editor?walletId={walletId}") {
        const val ARG_WALLET_ID = "walletId"
        const val NO_WALLET_ID = -1L
        fun createAddRoute(): String = "wallet_editor?walletId=$NO_WALLET_ID"
        fun createEditRoute(walletId: Long): String = "wallet_editor?walletId=$walletId"
    }
    data object Reports : HisabKitabDestination("reports")
    data object ReportSectionDetail : HisabKitabDestination("report_detail/{section}") {
        const val ARG_SECTION = "section"
        fun createRoute(section: com.hisabkitab.app.models.ReportSection): String =
            "report_detail/${section.name}"
    }
    data object CustomReportBuilder : HisabKitabDestination("report_builder?configId={configId}") {
        const val ARG_CONFIG_ID = "configId"
        const val NO_CONFIG_ID = -1L
        fun createNewRoute(): String = "report_builder?configId=$NO_CONFIG_ID"
        fun createEditRoute(configId: Long): String = "report_builder?configId=$configId"
    }
    data object ReportHistory : HisabKitabDestination("report_history")
    data object RecurringTransactions : HisabKitabDestination("recurring_transactions?executionId={executionId}") {
        const val ARG_EXECUTION_ID = "executionId"
        const val NO_EXECUTION_ID = -1L
        fun createRoute(executionId: Long? = null): String =
            "recurring_transactions?executionId=${executionId ?: NO_EXECUTION_ID}"
    }
    data object RecurringEditor : HisabKitabDestination("recurring_editor?recurringId={recurringId}&type={type}") {
        const val ARG_RECURRING_ID = "recurringId"
        const val ARG_TYPE = "type"
        const val NO_RECURRING_ID = -1L
        fun createAddRoute(type: com.hisabkitab.app.models.TransactionType = com.hisabkitab.app.models.TransactionType.EXPENSE): String =
            "recurring_editor?recurringId=$NO_RECURRING_ID&type=${type.name}"
        fun createEditRoute(recurringId: Long): String =
            "recurring_editor?recurringId=$recurringId&type=${com.hisabkitab.app.models.TransactionType.EXPENSE.name}"
    }
    data object CategoriesAndSources : HisabKitabDestination("categories_and_sources?tab={tab}") {
        const val ARG_TAB = "tab"
        fun createRoute(tabIndex: Int = 0): String = "categories_and_sources?tab=$tabIndex"
    }
    data object BackupRestore : HisabKitabDestination("backup_restore")
    data object BackupHistory : HisabKitabDestination("backup_history")
    data object SecuritySettings : HisabKitabDestination("security_settings")
    data object PinFlow : HisabKitabDestination("pin_flow?mode={mode}") {
        const val ARG_MODE = "mode"
        fun createRoute(mode: String): String = "pin_flow?mode=$mode"
    }
    data object FinancialReminders : HisabKitabDestination("financial_reminders?reminderId={reminderId}") {
        const val ARG_REMINDER_ID = "reminderId"
        const val NO_REMINDER_ID = -1L
        fun createRoute(reminderId: Long? = null): String =
            "financial_reminders?reminderId=${reminderId ?: NO_REMINDER_ID}"
    }
    data object NotificationSettings : HisabKitabDestination("notification_settings")
    data object DashboardCustomization : HisabKitabDestination("dashboard_customization")
    data object Settings : HisabKitabDestination("settings")
}

data class TopLevelNavItem(
    val destination: HisabKitabDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

val topLevelNavItems = listOf(
    TopLevelNavItem(
        destination = HisabKitabDestination.HomeDashboard,
        label = "Home",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TopLevelNavItem(
        destination = HisabKitabDestination.Transactions,
        label = "Ledger",
        selectedIcon = Icons.AutoMirrored.Rounded.ReceiptLong,
        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
        testTag = "nav_transactions"
    ),
    TopLevelNavItem(
        destination = HisabKitabDestination.Wallets,
        label = "Wallets",
        selectedIcon = Icons.Rounded.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        testTag = "nav_wallets"
    ),
    TopLevelNavItem(
        destination = HisabKitabDestination.Reports,
        label = "Reports",
        selectedIcon = Icons.Rounded.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        testTag = "nav_reports"
    ),
    TopLevelNavItem(
        destination = HisabKitabDestination.Settings,
        label = "Settings",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)
