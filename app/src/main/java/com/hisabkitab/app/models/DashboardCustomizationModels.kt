package com.hisabkitab.app.models

enum class DashboardCardType(val storageKey: String) {
    TOTAL_NET_BALANCE("total_net_balance"),
    AVAILABLE_BALANCE("available_balance"),
    SAVINGS_BALANCE("savings_balance"),
    POCKET_MONEY_BALANCE("pocket_money_balance"),
    INCOME_SUMMARY("income_summary"),
    EXPENSE_SUMMARY("expense_summary"),
    SAVINGS_GOALS("savings_goals"),
    BUDGET_OVERVIEW("budget_overview"),
    BUDGET_ALERTS("budget_alerts"),
    RECENT_TRANSACTIONS("recent_transactions"),
    SPENDING_CHARTS("spending_charts"),
    INCOME_CHARTS("income_charts"),
    FINANCIAL_HEALTH_SCORE("financial_health_score"),
    WALLET_OVERVIEW("wallet_overview"),
    RECURRING_TRANSACTIONS("recurring_transactions"),
    UPCOMING_FINANCIAL_REMINDERS("upcoming_financial_reminders"),
    QUICK_ACTIONS("quick_actions");

    companion object {
        fun fromStorageKey(key: String?): DashboardCardType? {
            if (key.isNullOrBlank()) return null
            return entries.firstOrNull {
                it.storageKey.equals(key, ignoreCase = true) ||
                    it.name.equals(key, ignoreCase = true)
            }
        }
    }
}

enum class DashboardQuickActionType(val storageKey: String) {
    ADD_INCOME("add_income"),
    ADD_EXPENSE("add_expense"),
    TRANSFER_MONEY("transfer_money"),
    ADD_SAVINGS("add_savings"),
    ADD_POCKET_MONEY("add_pocket_money"),
    VIEW_REPORTS("view_reports"),
    ADD_FINANCIAL_REMINDER("add_financial_reminder"),
    VIEW_WALLETS("view_wallets");

    companion object {
        fun fromStorageKey(key: String?): DashboardQuickActionType? {
            if (key.isNullOrBlank()) return null
            return entries.firstOrNull {
                it.storageKey.equals(key, ignoreCase = true) ||
                    it.name.equals(key, ignoreCase = true)
            }
        }
    }
}

data class DashboardLayoutConfig(
    val id: String,
    val name: String,
    val cardOrder: List<DashboardCardType>,
    val hiddenCards: Set<DashboardCardType>,
    val quickActionOrder: List<DashboardQuickActionType>,
    val hiddenQuickActions: Set<DashboardQuickActionType>,
    val isDefault: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    val visibleCardsInOrder: List<DashboardCardType>
        get() = cardOrder.filterNot { it in hiddenCards }

    val visibleQuickActionsInOrder: List<DashboardQuickActionType>
        get() = quickActionOrder.filterNot { it in hiddenQuickActions }

    fun isCardVisible(card: DashboardCardType): Boolean = card !in hiddenCards

    fun isQuickActionVisible(action: DashboardQuickActionType): Boolean = action !in hiddenQuickActions
}

data class DashboardCustomizationSnapshot(
    val activeLayoutId: String,
    val preferredLanguage: ReportLanguage = ReportLanguage.ENGLISH,
    val layouts: List<DashboardLayoutConfig>
) {
    val activeLayout: DashboardLayoutConfig
        get() = layouts.firstOrNull { it.id == activeLayoutId }
            ?: layouts.firstOrNull { it.isDefault }
            ?: layouts.first()
}

object DashboardLayoutDefaults {
    const val MAX_SAVED_LAYOUTS = 12
    const val MAX_LAYOUT_NAME_LENGTH = 40
    const val DEFAULT_LAYOUT_ID = "default_overview"
    const val DEFAULT_LAYOUT_NAME = "Essential Overview"

    val defaultCardOrder: List<DashboardCardType> = listOf(
        DashboardCardType.TOTAL_NET_BALANCE,
        DashboardCardType.QUICK_ACTIONS,
        DashboardCardType.INCOME_SUMMARY,
        DashboardCardType.EXPENSE_SUMMARY,
        DashboardCardType.WALLET_OVERVIEW,
        DashboardCardType.BUDGET_OVERVIEW,
        DashboardCardType.BUDGET_ALERTS,
        DashboardCardType.SAVINGS_GOALS,
        DashboardCardType.RECENT_TRANSACTIONS,
        DashboardCardType.UPCOMING_FINANCIAL_REMINDERS,
        DashboardCardType.RECURRING_TRANSACTIONS,
        DashboardCardType.SPENDING_CHARTS,
        DashboardCardType.INCOME_CHARTS,
        DashboardCardType.FINANCIAL_HEALTH_SCORE,
        DashboardCardType.AVAILABLE_BALANCE,
        DashboardCardType.SAVINGS_BALANCE,
        DashboardCardType.POCKET_MONEY_BALANCE
    )

    // Individual balance breakdowns stay available to toggle on anytime;
    // by default the hero net balance card already displays them cleanly.
    val defaultHiddenCards: Set<DashboardCardType> = setOf(
        DashboardCardType.AVAILABLE_BALANCE,
        DashboardCardType.SAVINGS_BALANCE,
        DashboardCardType.POCKET_MONEY_BALANCE
    )

    val defaultQuickActionOrder: List<DashboardQuickActionType> = listOf(
        DashboardQuickActionType.ADD_INCOME,
        DashboardQuickActionType.ADD_EXPENSE,
        DashboardQuickActionType.TRANSFER_MONEY,
        DashboardQuickActionType.ADD_SAVINGS,
        DashboardQuickActionType.ADD_POCKET_MONEY,
        DashboardQuickActionType.VIEW_REPORTS,
        DashboardQuickActionType.ADD_FINANCIAL_REMINDER,
        DashboardQuickActionType.VIEW_WALLETS
    )

    val defaultHiddenQuickActions: Set<DashboardQuickActionType> = setOf(
        DashboardQuickActionType.ADD_FINANCIAL_REMINDER,
        DashboardQuickActionType.VIEW_WALLETS
    )

    fun createDefaultLayout(
        id: String = DEFAULT_LAYOUT_ID,
        name: String = DEFAULT_LAYOUT_NAME,
        isDefault: Boolean = true,
        nowMillis: Long = System.currentTimeMillis()
    ): DashboardLayoutConfig {
        return DashboardLayoutConfig(
            id = id,
            name = name,
            cardOrder = defaultCardOrder,
            hiddenCards = defaultHiddenCards,
            quickActionOrder = defaultQuickActionOrder,
            hiddenQuickActions = defaultHiddenQuickActions,
            isDefault = isDefault,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        )
    }

    fun createDefaultSnapshot(nowMillis: Long = System.currentTimeMillis()): DashboardCustomizationSnapshot {
        val defaultLayout = createDefaultLayout(nowMillis = nowMillis)
        return DashboardCustomizationSnapshot(
            activeLayoutId = defaultLayout.id,
            preferredLanguage = ReportLanguage.ENGLISH,
            layouts = listOf(defaultLayout)
        )
    }

    fun sanitizeCardOrder(raw: List<DashboardCardType>): List<DashboardCardType> {
        val distinct = raw.distinct()
        val missing = defaultCardOrder.filterNot { it in distinct }
        return distinct + missing
    }

    fun sanitizeQuickActionOrder(raw: List<DashboardQuickActionType>): List<DashboardQuickActionType> {
        val distinct = raw.distinct()
        val missing = defaultQuickActionOrder.filterNot { it in distinct }
        return distinct + missing
    }

    fun sanitizeSnapshot(
        snapshot: DashboardCustomizationSnapshot,
        nowMillis: Long = System.currentTimeMillis()
    ): DashboardCustomizationSnapshot {
        val seenIds = mutableSetOf<String>()
        val sanitizedLayouts = snapshot.layouts
            .take(MAX_SAVED_LAYOUTS)
            .mapIndexed { idx, layout ->
                val candidateId = layout.id.trim().ifBlank { "layout_${idx + 1}" }
                var uniqueId = candidateId
                var suffix = 2
                while (!seenIds.add(uniqueId)) {
                    uniqueId = "${candidateId}_$suffix"
                    suffix++
                }
                val cleanName = layout.name.trim()
                    .take(MAX_LAYOUT_NAME_LENGTH)
                    .ifBlank { "Layout ${idx + 1}" }

                layout.copy(
                    id = uniqueId,
                    name = cleanName,
                    cardOrder = sanitizeCardOrder(layout.cardOrder),
                    hiddenCards = layout.hiddenCards.filter { it in DashboardCardType.entries }.toSet(),
                    quickActionOrder = sanitizeQuickActionOrder(layout.quickActionOrder),
                    hiddenQuickActions = layout.hiddenQuickActions.filter { it in DashboardQuickActionType.entries }.toSet(),
                    createdAtMillis = layout.createdAtMillis.takeIf { it > 0L } ?: nowMillis,
                    updatedAtMillis = layout.updatedAtMillis.takeIf { it > 0L } ?: nowMillis
                )
            }
            .ifEmpty {
                listOf(createDefaultLayout(nowMillis = nowMillis))
            }

        val defaultIndex = sanitizedLayouts.indexOfFirst { it.isDefault }.let { if (it >= 0) it else 0 }
        val normalizedDefaults = sanitizedLayouts.mapIndexed { index, layout ->
            layout.copy(isDefault = index == defaultIndex)
        }

        val resolvedActiveId = normalizedDefaults
            .firstOrNull { it.id == snapshot.activeLayoutId }
            ?.id
            ?: normalizedDefaults[defaultIndex].id

        return DashboardCustomizationSnapshot(
            activeLayoutId = resolvedActiveId,
            preferredLanguage = snapshot.preferredLanguage,
            layouts = normalizedDefaults
        )
    }
}

sealed interface DashboardLayoutResult {
    data class Success(val layout: DashboardLayoutConfig, val message: String) : DashboardLayoutResult
    data class ValidationError(val message: String) : DashboardLayoutResult
    data object NotFound : DashboardLayoutResult
}
